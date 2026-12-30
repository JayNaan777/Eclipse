package dev.eclipse.live;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** What DragSim's site tells about a player: skills, slayers, coins, networth, items and pets. */
final class ProfilePage extends Screen {
    /** A maximum of 0 means that the levels are not known. */
    record Skill(String name, int level, int max, double progress, double xp) {}

    private static final String KILLS = "Kills";
    private static final Map<String, String> TABS = Map.of("Inventory", "inventory", "Wardrobe", "wardrobe", "Ender chest", "ender_chest", "Storage", "storage", "Accessories", "accessory_bag", "Pets", "pets");
    private static final List<String> ORDER = List.of("Inventory", "Wardrobe", "Ender chest", "Storage", "Accessories", "Pets", KILLS);
    private static final int TOP = 50;
    private static final int CELL = 18;
    private static final int COLUMNS = 9;
    private static final int LINE = 12;

    /** A line of the Kills tab. A heading has no number. */
    record Line(String name, String number) {}

    /** One of the profiles a player has. */
    record Choice(String id, String name) {}

    private final String player;
    private List<Choice> choices = List.of();
    /** Who the site is asked about: the name, or your id when it does not know your name. */
    private String who;
    /** The profile that was asked for, or nothing for the one in use. */
    private String wanted = "";
    private JsonObject profile;
    private String told = "Loading...";
    private String networth = "";
    private List<String> facts = List.of();
    private List<Skill> skills = List.of();
    private String tab = "Inventory";
    private List<ItemStack> items = List.of();
    private List<FormattedCharSequence> worth = List.of();
    private List<Line> lines = List.of();
    private int firstRow;
    private boolean levelled;

    ProfilePage(String player) {
        super(Component.literal(player));
        this.player = player;
        who = player;
        Widget.CATALOG.want();
        if (!player.matches("\\w{1,16}")) {
            told = "Not a player's name";
            return;
        }
        load("");
    }

    private void load(String id) {
        Minecraft mc = Minecraft.getInstance();
        String ask = id.isEmpty() ? "" : "?profile=" + id;
        wanted = id;
        profile = null;
        levelled = false;
        networth = "";
        told = "Loading...";
        Market.get("player/" + who + ask).thenApply(answer -> JsonParser.parseString(answer).getAsJsonObject()).whenComplete((answer, error) -> mc.execute(() -> {
            // You have switched to another one since.
            if (!wanted.equals(id)) return;
            JsonObject found = error == null ? object(answer, "profile") : new JsonObject();
            if (error != null && who.equals(player) && player.equalsIgnoreCase(mc.getUser().getName())) {
                who = mc.getUser().getProfileId().toString();
                load(id);
                return;
            }
            if (error == null) choices = choices(answer);
            if (error != null) told = "Could not load dragsim.co/api/player/" + player + ": " + Market.why(error);
            else if (found.isEmpty() && id.isEmpty() && !choices.isEmpty()) load(choices.getFirst().id);
            else if (found.isEmpty()) told = "DragSim's site has no saved profile for " + player;
            else {
                profile = found;
                read(() -> {
                    facts = facts(profile);
                    show(tab);
                });
            }
        }));
        Market.get("networth/" + who + ask).thenApply(answer -> Market.networth(player, answer)).exceptionally(error -> "").thenAccept(line -> mc.execute(() -> {
            if (!wanted.equals(id)) return;
            networth = line;
            rebuildWidgets();
        }));
    }

    /** A profile with something unexpected in it must not take the game down. */
    private void read(Runnable part) {
        try {
            part.run();
        } catch (RuntimeException e) {
            Eclipse.LOG.warn("Could not read the profile of {}", player, e);
            profile = null;
            told = "Eclipse cannot read this profile";
            rebuildWidgets();
        }
    }

    private void show(String name) {
        tab = name;
        firstRow = 0;
        lines = name.equals(KILLS) ? lines(profile) : List.of();
        items = isHidden(profile) || name.equals(KILLS) ? List.of() : name.equals("Pets") ? pets(profile) : items(profile.get(TABS.get(name))).stream().map(ProfilePage::stack).toList();
        rebuildWidgets();
    }

    static boolean isHidden(JsonObject profile) {
        return Market.text(profile, "inventory_hidden").equals("true");
    }

    /** Never null. */
    static JsonObject object(JsonObject from, String key) {
        return from.get(key) instanceof JsonObject found ? found : new JsonObject();
    }

    static List<Choice> choices(JsonObject answer) {
        if (!(answer.get("profiles") instanceof JsonArray all)) return List.of();
        List<Choice> choices = new ArrayList<>();
        for (JsonElement each : all) {
            if (!(each instanceof JsonObject one) || !Market.text(one, "id").matches("[\\w-]{1,64}")) continue;
            String mode = Market.text(one, "mode");
            choices.add(new Choice(Market.text(one, "id"), Text.plain(Market.text(one, "name")) + (mode.isEmpty() || mode.equals("NORMAL") ? "" : " (" + Catalog.words(mode) + ")")));
        }
        return choices;
    }

    static List<String> facts(JsonObject profile) {
        List<String> facts = new ArrayList<>();
        for (String key : List.of("coins", "bank_balance", "bank", "bits", "motes")) if (Market.number(profile, key) > 0) facts.add(Catalog.words(key) + ": " + Market.coins(Market.number(profile, key)));
        if (Market.number(profile, "dragon_essence") > 0) facts.add("Essence: " + Market.coins(Market.number(profile, "dragon_essence")));
        JsonObject slayer = object(profile, "slayer");
        for (String key : slayer.keySet()) if (key.endsWith("_level")) facts.add(switch (key) {
            case "zombie_level" -> "Revenant Horror";
            case "enderman_level" -> "Voidgloom Seraph";
            default -> Catalog.words(key.substring(0, key.length() - 6));
        } + " " + (int) Market.number(slayer, key));
        int tier = (int) Market.number(object(profile, "hotd"), "tier");
        if (tier > 0) facts.add("Heart of the Dragon " + tier);
        return facts;
    }

    /** What a player killed and mined, the most first. */
    static List<Line> lines(JsonObject profile) {
        List<Line> lines = new ArrayList<>();
        JsonObject kills = object(profile, "bestiary");
        add(lines, "Kills", kills, mob -> Market.number(object(kills, mob), "kills"));
        JsonObject collections = object(profile, "collections");
        add(lines, "Collections", collections, item -> Market.number(collections, item));
        return lines;
    }

    private static void add(List<Line> lines, String heading, JsonObject all, ToDoubleFunction<String> number) {
        List<String> names = all.keySet().stream().filter(name -> number.applyAsDouble(name) > 0).sorted(Comparator.comparingDouble(number).reversed()).toList();
        if (names.isEmpty()) return;
        lines.add(new Line(heading, ""));
        for (String name : names) lines.add(new Line(Catalog.words(name.replaceFirst("_MOB$", "")), String.format(Locale.ROOT, "%,.0f", number.applyAsDouble(name))));
    }

    static List<Skill> skills(JsonObject profile, Function<String, double[]> levels) {
        JsonObject slayer = object(profile, "slayer");
        List<Skill> skills = new ArrayList<>();
        object(profile, "skills").asMap().forEach((name, value) -> {
            if (!value.isJsonPrimitive()) return;
            // Slayer levels above 4 raise the end of Combat, up to five each.
            int most = name.equals("combat") ? 50 + Math.clamp((int) Market.number(slayer, "zombie_level") - 4, 0, 5) + Math.clamp((int) Market.number(slayer, "enderman_level") - 4, 0, 5) : 50;
            skills.add(skill(Catalog.words(name), Market.number(object(profile, "skills"), name), levels.apply(name), most));
        });
        return skills;
    }

    static Skill skill(String name, double xp, double[] levels, int most) {
        int max = Math.min(most, levels.length);
        int level = 0;
        while (level < max && xp >= levels[level]) level++;
        double from = level == 0 ? 0 : levels[level - 1];
        return new Skill(name, level, max, level >= max ? 1 : (xp - from) / (levels[level] - from), xp);
    }

    /** All items in there, whatever they are sorted into. */
    static List<JsonObject> items(JsonElement in) {
        List<JsonObject> found = new ArrayList<>();
        if (in instanceof JsonObject item && item.has("entry")) found.add(item);
        else if (in instanceof JsonObject more) more.asMap().values().forEach(each -> found.addAll(items(each)));
        else if (in != null && in.isJsonArray()) in.getAsJsonArray().forEach(each -> found.addAll(items(each)));
        return found;
    }

    private static ItemStack stack(JsonObject item) {
        JsonObject about = object(item, "item_data");
        String name = Market.text(about, "item_name");
        ItemStack stack = Widget.CATALOG.stack(Prices.name(name.isEmpty() ? Market.name(Market.text(item, "entry").toLowerCase()) : name)).copyWithCount(Math.clamp((int) Market.number(item, "count"), 1, 99));
        // The stamps of the real one, so the prices know its upgrades.
        CompoundTag data = new CompoundTag();
        data.putDouble("npc_sell_price", Market.number(about, "npc_sell_price"));
        CompoundTag modifiers = new CompoundTag();
        object(item, "item_modifiers").asMap().forEach((key, value) -> {
            if (!(value instanceof JsonPrimitive plain)) return;
            if (plain.isBoolean()) modifiers.putBoolean(key, plain.getAsBoolean());
            else if (plain.isNumber()) modifiers.putInt(key, plain.getAsInt());
        });
        CompoundTag tag = new CompoundTag();
        tag.put("item_data", data);
        tag.put("item_modifiers", modifiers);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    private static List<ItemStack> pets(JsonObject profile) {
        List<ItemStack> pets = new ArrayList<>();
        if (profile.get("pets") != null && profile.get("pets").isJsonArray()) for (JsonElement each : profile.getAsJsonArray("pets")) {
            if (!(each instanceof JsonObject pet)) continue;
            ItemStack stack = Widget.CATALOG.pet(Market.text(pet, "type"), Market.text(pet, "rarity").toUpperCase());
            if (Market.text(pet, "active").equals("true")) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            pets.add(stack);
        }
        return pets;
    }

    @Override
    protected void init() {
        worth = font.split(Component.literal(networth), left() - 20);
        if (profile == null) return;
        String shown = Market.text(profile, "id");
        int at = 0;
        while (at < choices.size() && !choices.get(at).id.equals(shown)) at++;
        if (choices.size() > 1 && at < choices.size()) {
            Choice next = choices.get((at + 1) % choices.size());
            addRenderableWidget(Sleek.of(Component.literal("Profile: " + choices.get(at).name), pressed -> {
                load(next.id);
                rebuildWidgets();
            }).bounds(left(), 4, COLUMNS * CELL, 16).build());
        }
        int x = 10;
        // As wide as its name, and closer to it when they would not fit.
        int space = Math.clamp((width - 16 - ORDER.stream().mapToInt(font::width).sum()) / ORDER.size() - 4, 2, 14);
        for (String name : ORDER) {
            int wide = font.width(name) + space;
            Button button = Sleek.of(Component.literal(name), pressed -> read(() -> show(name))).bounds(x, 24, wide, 18).build();
            Sleek.choose(button, name.equals(tab));
            addRenderableWidget(button);
            x += wide + 4;
        }
    }

    /** Where the items start. */
    private int left() {
        return width - COLUMNS * CELL - 14;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.text(font, title, 10, 8, Scheme.title());
        if (profile == null) {
            int y = height / 2;
            for (FormattedCharSequence line : font.split(Component.literal(told), width - 20)) {
                g.centeredText(font, line, width / 2, y, 0xFF9A9AAE);
                y += LINE;
            }
            return;
        }
        // The list with the levels and the icons can come after the profile.
        if (!levelled && !Widget.CATALOG.isEmpty()) {
            levelled = true;
            read(() -> {
                skills = skills(profile, Widget.CATALOG::levels);
                show(tab);
            });
            if (profile == null) return;
        }
        drawStats(g);
        if (tab.equals(KILLS)) drawLines(g);
        else drawItems(g, mouseX, mouseY);
    }

    private void drawLines(GuiGraphicsExtractor g) {
        int x = left();
        int right = x + COLUMNS * CELL;
        int rows = Math.max(1, (height - TOP - 14) / LINE);
        firstRow = Math.clamp(firstRow, 0, Math.max(0, lines.size() - rows));
        g.fill(x, TOP, right, TOP + rows * LINE + 4, 0xB0101018);
        if (lines.isEmpty()) g.text(font, "Nothing in here", x + 4, TOP + 4, 0xFF9A9AAE);
        for (int i = firstRow; i < Math.min(lines.size(), firstRow + rows); i++) {
            Line line = lines.get(i);
            int y = TOP + 4 + (i - firstRow) * LINE;
            int start = right - 4 - font.width(line.number);
            g.text(font, font.plainSubstrByWidth(line.name, start - x - 8), x + 4, y, line.number.isEmpty() ? Scheme.title() : 0xFFFFFFFF);
            g.text(font, line.number, start, y, 0xFF9A9AAE);
        }
    }

    private void drawStats(GuiGraphicsExtractor g) {
        int y = TOP;
        for (FormattedCharSequence line : worth) {
            g.text(font, line, 10, y, Scheme.title());
            y += LINE;
        }
        int half = (left() - 24) / 2;
        for (int i = 0; i < facts.size(); i++) g.text(font, facts.get(i), 10 + i % 2 * half, y + 4 + i / 2 * LINE, 0xFFFFFFFF);
        y += 10 + Math.ceilDiv(facts.size(), 2) * LINE;
        for (int i = 0; i < skills.size(); i++) {
            Skill skill = skills.get(i);
            int x = 10 + i % 2 * half;
            int at = y + i / 2 * 18;
            g.text(font, skill.name + " " + (skill.max == 0 ? Market.coins(skill.xp) + " XP" : skill.level), x, at, 0xFFFFFFFF);
            g.fill(x, at + 10, x + half - 10, at + 12, 0xB0101018);
            g.fill(x, at + 10, x + (int) ((half - 10) * skill.progress), at + 12, skill.progress >= 1 ? Scheme.title() : 0xFF55FF55);
        }
    }

    private void drawItems(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int x = left();
        int rows = Math.max(1, (height - TOP - 10) / CELL);
        firstRow = Math.clamp(firstRow, 0, Math.max(0, Math.ceilDiv(items.size(), COLUMNS) - rows));
        g.fill(x, TOP, x + COLUMNS * CELL, TOP + rows * CELL, 0xB0101018);
        if (items.isEmpty()) g.text(font, isHidden(profile) ? "Hidden by this player" : "Nothing in here", x + 4, TOP + 5, 0xFF9A9AAE);
        FirstDraw pictures = new FirstDraw();
        for (int i = firstRow * COLUMNS; i < Math.min(items.size(), (firstRow + rows) * COLUMNS); i++) {
            int left = x + i % COLUMNS * CELL;
            int top = TOP + (i / COLUMNS - firstRow) * CELL;
            if (pictures.allows(items.get(i))) g.item(items.get(i), left + 1, top + 1);
            g.itemDecorations(font, items.get(i), left + 1, top + 1);
            if (mouseX >= left && mouseX < left + CELL && mouseY >= top && mouseY < top + CELL) g.setTooltipForNextFrame(font, items.get(i), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        firstRow -= (int) Math.signum(scrollY);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
