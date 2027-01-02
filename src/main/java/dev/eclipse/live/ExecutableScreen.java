package dev.eclipse.live;

import dev.eclipse.live.Executables.Rule;
import dev.eclipse.live.Executables.When;
import dev.eclipse.live.PickScreen.Choice;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** One row for each: what has to happen, a word it is about, and the command, or the profile for it. Saved when you leave. */
final class ExecutableScreen extends Screen {
    private static final int ROW = 24;
    private static final int LIST_TOP = 48;
    private static final int WHEN = 108;
    private static final int PICK = 18;

    private static final class Row {
        When when;
        String what = "";
        String command = "";

        Row(When when) {
            this.when = when;
        }
    }

    private final PhraseList saved;
    private final List<When> whens;
    private final List<String> profiles;
    /** Or else a profile. */
    private final boolean commands;
    private final List<Row> all = new ArrayList<>();
    /** Clamped, so the empty one at the end is in view. */
    private int first = Integer.MAX_VALUE;
    private int rows;

    ExecutableScreen(boolean commands, PhraseList saved, List<String> profiles) {
        super(Component.literal(commands ? "Custom executables" : "Profiles by what you do"));
        this.commands = commands;
        this.saved = saved;
        whens = commands ? List.of(When.values()) : When.LASTING;
        this.profiles = profiles;
        Widget.CATALOG.want();
        for (String line : saved.phrases()) {
            Rule rule = Rule.parse(line);
            if (rule == null) continue;
            Row row = new Row(rule.when());
            row.what = rule.what();
            row.command = commands ? rule.typed() : rule.command();
            all.add(row);
        }
        all.add(new Row(whens.getFirst()));
    }

    @Override
    protected void init() {
        int half = Math.min(230, width / 2 - 10);
        rows = Math.max(1, (height - LIST_TOP - 34) / ROW);
        first = Math.clamp(first, 0, Math.max(0, all.size() - rows));
        int left = width / 2 - half;
        int box = (2 * half - WHEN - 35) / 2;
        for (int i = first; i < Math.min(all.size(), first + rows); i++) {
            Row row = all.get(i);
            int y = LIST_TOP + (i - first) * ROW;
            addRenderableWidget(Sleek.of(Component.literal(row.when.label), button -> {
                minecraft.setScreen(new PickScreen(this, "What has to happen", whens.stream().map(when -> new Choice(when.label, "such as " + when.example)).toList(), picked -> row.when = whens.stream().filter(when -> when.label.equals(picked.name())).findFirst().orElseThrow()));
            }).bounds(left, y, WHEN, 20).build());
            int more = hasChoices(row.when) ? PICK + 2 : 0;
            if (more > 0) pick(left + WHEN + 5 + box - PICK, y, row.when.label, () -> choices(row.when), name -> row.what = with(row, name));
            EditBox what = new EditBox(font, left + WHEN + 5, y, box - more, 20, Component.literal("What, in row " + (i + 1)));
            what.setMaxLength(100);
            what.setHint(Component.literal(row.when.example));
            what.setValue(row.what);
            what.setResponder(text -> row.what = text);
            addRenderableWidget(what);
            if (!commands) pick(left + WHEN + 10 + 2 * box - PICK, y, "The profile for it", () -> profiles.stream().map(name -> new Choice(name, "")).toList(), name -> row.command = name);
            EditBox command = new EditBox(font, left + WHEN + 10 + box, y, box - (commands ? 0 : PICK + 2), 20, Component.literal((commands ? "Command of row " : "Profile of row ") + (i + 1)));
            command.setMaxLength(200);
            command.setHint(Component.literal(commands ? "/warp hub or !Banner" : "mining"));
            command.setValue(row.command);
            command.setResponder(text -> row.command = text);
            addRenderableWidget(command);
            addRenderableWidget(Sleek.of(Component.literal("X"), button -> {
                all.remove(row);
                rebuildWidgets();
            }).bounds(width / 2 + half - 20, y, 20, 20).build());
        }
        addRenderableWidget(Sleek.of(Component.literal("Add another"), button -> {
            all.add(new Row(whens.getFirst()));
            first = Integer.MAX_VALUE;
            rebuildWidgets();
        }).bounds(width / 2 - 50, height - 28, 100, 20).build());
    }

    private void pick(int x, int y, String title, Supplier<List<Choice>> choices, Consumer<String> picked) {
        addRenderableWidget(Sleek.of(Component.literal("..."), button -> minecraft.setScreen(new PickScreen(this, title, choices.get(), choice -> picked.accept(choice.name())))).bounds(x, y, PICK, 20).build());
    }

    private static boolean hasChoices(When when) {
        return switch (when) {
            case CHAT, MENU, HEALTH, SIDEBAR, ENTER, LEAVE, PET -> false;
            default -> true;
        };
    }

    private List<Choice> choices(When when) {
        return switch (when) {
            case WARDROBE -> WardrobeSets.all().stream().map(set -> set.split(" ", 2)).map(set -> new Choice(set[0], set[1])).toList();
            case PROFILE -> Stream.concat(profiles.stream(), Stream.of(Profiles.ELSEWHERE)).distinct().map(name -> new Choice(name, "")).toList();
            case MINE -> Stream.concat(Stream.of(new Choice("any", "every block")), BlockScreen.all().stream().map(block -> new Choice(block.getHoverName().getString(), "", block))).toList();
            case HOLD, WEAR, HAVE -> items(when);
            default -> mobs();
        };
    }

    /** What you have first, and then everything DragSim has. */
    private List<Choice> items(When when) {
        Map<String, Choice> items = new LinkedHashMap<>();
        if (minecraft.player != null) for (int slot : when == When.WEAR ? new int[] {39, 38, 37, 36, 40} : IntStream.range(0, 36).toArray()) {
            ItemStack stack = minecraft.player.getInventory().getItem(slot);
            if (!stack.isEmpty()) items.putIfAbsent(Prices.name(stack), new Choice(Widget.CATALOG.title(Prices.name(stack)), when == When.WEAR ? "you wear it" : "you have it", stack));
        }
        for (String name : Widget.CATALOG.search("")) if (when != When.WEAR || isArmor(Widget.CATALOG.stack(name))) items.computeIfAbsent(name, key -> new Choice(Widget.CATALOG.title(key), "", Widget.CATALOG.stack(key)));
        return List.copyOf(items.values());
    }

    private static boolean isArmor(ItemStack stack) {
        Runes.Kind kind = Runes.Kind.of(stack);
        return kind != null && kind.compareTo(Runes.Kind.HELMET) >= 0;
    }

    /** Those around you first, and then the ones Eclipse knows. */
    private List<Choice> mobs() {
        Map<String, Choice> mobs = new LinkedHashMap<>();
        if (minecraft.level != null) for (Entity entity : minecraft.level.entitiesForRendering()) {
            String name = entity instanceof Player ? "" : MarkedMobs.bare(NameTags.text(entity));
            if (!name.isEmpty()) mobs.putIfAbsent(name, new Choice(name, "around you"));
        }
        Stream.concat(MarkedMobs.MINIBOSS_NAMES.stream(), RngTargets.ALL.stream().filter(activity -> activity.unit().equals("boss") || activity.unit().equals("kill")).map(RngTargets.Activity::name)).sorted()
            .forEach(name -> mobs.putIfAbsent(name, new Choice(name, "")));
        return List.copyOf(mobs.values());
    }

    /** Another piece of armor or item comes on top, and a mob keeps its number. */
    private static String with(Row row, String name) {
        if (row.what.isBlank()) return switch (row.when) {
            case MOB_HEALTH -> name + " 50%";
            case MOB_NEAR -> name + " 6 blocks";
            case MOB_SAYS -> name + ": ";
            default -> name;
        };
        return switch (row.when) {
            case WEAR, HAVE -> row.what + ", " + name;
            case MOB_HEALTH, MOB_NEAR -> name + row.what.replaceFirst(".*?(?= \\d|$)", "");
            case MOB_SAYS -> name + row.what.replaceFirst("[^:]*", "");
            default -> name;
        };
    }

    @Override
    public void removed() {
        List<String> wanted = all.stream().map(row -> Rule.of(row.when, row.what, row.command)).filter(Objects::nonNull).map(Rule::toString).distinct().toList();
        if (!wanted.equals(saved.phrases())) saved.replace(wanted);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 14, Scheme.title());
        boolean unfinished = all.stream().anyMatch(row -> !(row.what.isBlank() && row.command.isBlank()) && Rule.of(row.when, row.what, row.command) == null);
        g.centeredText(font, unfinished ? "Not saved yet: every row needs all three, like the grey examples" : !commands ? "The first one that is true wins, before the areas" : "A / sends a command. A ! shows the text as a banner, only to you", width / 2, 30, unfinished ? 0xFFFF7777 : 0xFF9A9AAE);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        first -= (int) Math.signum(scrollY);
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
