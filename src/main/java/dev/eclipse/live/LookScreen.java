package dev.eclipse.live;

import com.google.common.base.Suppliers;
import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Your inventory on the left. Click an item there, and beside it what it should look like: another item, a dye, a head's skin or a weapon, or which rune it gets. You on the right wear what the mouse is on. */
final class LookScreen extends Screen {
    /** What Looks calls it. Its stack has no name of its own, so no look changes it. A dye has a colour in place of a stack. */
    private record Choice(String id, String name, Supplier<ItemStack> stack, Dyes.Dye dye) {}

    private enum Page {
        ITEMS("Item", "Click your item", 0), DYES("Dye", "Click your armour", 72), SKINS("Skin", "Click your helmet", 44), RUNES("Rune", "Click any item", 12),
        WEAPONS("Weapon", "Click your weapon", 12), PAINTS("Paint", "Click your weapon", 12), CHARMS("Charm", "Click your weapon", 12);

        final String name;
        final String first;
        /** How much room it needs below its choices. */
        final int below;

        Page(String name, String first, int below) {
            this.name = name;
            this.first = first;
            this.below = below;
        }

        List<Choice> choices() {
            return switch (this) {
                case ITEMS -> all;
                case DYES -> Dyes.ALL.entrySet().stream().map(dye -> new Choice(Looks.DYE + dye.getKey(), dye.getKey() + " Dye" + (dye.getValue().colours().length > 1 ? " (animated)" : ""), null, dye.getValue())).toList();
                case SKINS -> Skins.all().stream().map(skin -> new Choice(Looks.SKIN + skin.text(), skin.name() + (skin.pictures().size() > 1 ? " (animated)" : ""), Suppliers.memoize(() -> unnamed(Skins.head(Skins.profile(Skins.value(skin.pictures().getFirst()))))), null)).toList();
                case CHARMS -> Stream.concat(SKINS.choices().stream(), all.stream()).toList();
                case WEAPONS -> Stream.concat(Stream.of(new Choice(Looks.WEAPON + Weapons.NONE, "No weapon", Suppliers.ofInstance(unnamed(new ItemStack(Items.BARRIER))), null)), Arrays.stream(Weapon.values()).map(weapon -> weapon(new Weapons.Arm(weapon, arm.finish()), weapon.label))).toList();
                case PAINTS -> Arrays.stream(Finish.values()).map(finish -> weapon(new Weapons.Arm(arm.weapon(), finish), finish.label + (finish.moves() ? " (animated)" : ""))).toList();
                case RUNES -> Arrays.stream(Runes.Rune.values()).map(rune -> new Choice(rune.label, rune.label + " Rune (" + rune.places() + ") - " + rune.about, Suppliers.memoize(() -> unnamed(new ItemStack(Looks.find(BuiltInRegistries.ITEM, rune.icon).orElse(Items.NAME_TAG)))), null)).toList();
            };
        }

        private static Choice weapon(Weapons.Arm arm, String name) {
            return new Choice(Looks.WEAPON + arm.text(), name, Suppliers.memoize(() -> Weapons.picture(arm)), null);
        }

        boolean fits(ItemStack stack) {
            return switch (this) {
                case ITEMS, RUNES, WEAPONS, PAINTS -> true;
                case DYES -> !Looks.leather(stack).isEmpty();
                case SKINS -> Looks.isHelmet(stack);
                case CHARMS -> Runes.Kind.of(stack) instanceof Runes.Kind kind ? !kind.isWorn() : Looks.slot(stack) == null;
            };
        }
    }

    private static final int CELL = 18;
    private static final int OWN = 9 * CELL;
    private static final int TOP = 52;
    /** Where you stand, with the gap before it. */
    private static final int STAGE = 82;

    private static final String OWN_DYE = "item_looks.own_dye";
    private static final int MOST_COLOURS = 8;
    private static final Range SECONDS = new Range(0.1, 10, 0.1);

    private static List<Choice> all;
    /** The weapon picked last, which the paints are shown on. */
    private static Weapons.Arm arm = new Weapons.Arm(Weapon.ASSAULT_RIFLE, Finish.NORMAL);

    private final Looks looks;
    private Page page = Page.ITEMS;
    private List<Choice> choices;
    private List<Choice> found;
    /** The skins come from the internet, so they can be there later than the page. */
    private int skins;
    private final List<Integer> colours = new ArrayList<>();
    private int ticks;
    private int colour;
    private EditBox hex;
    private String pasted = "";
    private String hint = "";
    private String search = "";
    private String chosen;
    private ItemStack chosenStack = ItemStack.EMPTY;
    private Runes.Kind kind;
    private Button reset;
    /** Goes from the one item to all like it. */
    private Button target;
    private int left;
    private int right;
    private int columns;
    private int rows;
    private int first;

    LookScreen(Looks looks) {
        this(looks, Page.ITEMS);
    }

    static LookScreen weapons(Looks looks) {
        return new LookScreen(looks, Page.WEAPONS);
    }

    static LookScreen charms(Looks looks) {
        return new LookScreen(looks, Page.CHARMS);
    }

    private LookScreen(Looks looks, Page start) {
        super(Component.literal("Item looks"));
        this.looks = looks;
        if (all == null) {
            all = new ArrayList<>();
            for (var item : BuiltInRegistries.ITEM) {
                if (item == Items.AIR) continue;
                ItemStack stack = new ItemStack(item);
                String name = stack.getHoverName().getString();
                all.add(new Choice(BuiltInRegistries.ITEM.getKey(item).getPath(), name, Suppliers.ofInstance(unnamed(stack)), null));
            }
        }
        Dyes.Dye own = Dyes.read(Eclipse.CONFIG.get(OWN_DYE, "#FF7800 #A020F0/20"));
        if (own == null) own = new Dyes.Dye(new int[] {0xFFFF7800}, 20);
        Arrays.stream(own.colours()).limit(MOST_COLOURS).forEach(colours::add);
        ticks = own.ticks();
        open(start);
    }

    private static ItemStack unnamed(ItemStack stack) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(" "));
        return stack;
    }

    private void open(Page next) {
        page = next;
        if (next == Page.SKINS) Skins.load();
        skins = Skins.all().size();
        choices = next.choices();
        search = "";
        hint = "";
        find();
    }

    private void find() {
        first = 0;
        found = choices.stream().filter(choice -> Text.hasWords(choice.name, search) && fits(choice)).toList();
    }

    /** Once an item is chosen, only what goes on it is there: a bow has other runes than a sword, and only a helmet has skins. */
    private boolean fits(Choice choice) {
        if (chosen == null) return true;
        return switch (page) {
            case ITEMS, DYES, WEAPONS, PAINTS, CHARMS -> true;
            case SKINS -> page.fits(chosenStack);
            // The set does not take null.
            case RUNES -> kind != null && Runes.Rune.named(choice.id).on.contains(kind);
        };
    }

    @Override
    protected void init() {
        columns = Math.clamp((width - OWN - STAGE - 36) / CELL, 3, 14);
        rows = Math.max(1, (height - TOP - 10 - page.below) / CELL);
        left = Math.max(2, (width - OWN - 16 - columns * CELL - STAGE) / 2);
        right = left + OWN + 16;
        EditBox box = new EditBox(font, right, TOP - 20, columns * CELL, 16, Component.literal("Search items"));
        box.setHint(Component.literal("Search"));
        box.setValue(search);
        box.setResponder(text -> {
            search = text;
            find();
        });
        addRenderableWidget(box);
        reset = addRenderableWidget(Sleek.of(Component.literal(page == Page.RUNES ? "No rune" : page == Page.CHARMS ? "No charm" : "Its own look"), button -> clear()).bounds(left, TOP + 5 * CELL + 28, (OWN - 2) / 2, 20).build());
        target = addRenderableWidget(Sleek.of(Component.empty(), button -> {
            List<String> all = targets();
            chosen = all.get((all.indexOf(chosen) + 1) % all.size());
            retarget();
        }).bounds(left + OWN / 2 + 1, TOP + 5 * CELL + 28, (OWN - 2) / 2, 20).build());
        retarget();
        reset.active = look() != null;
        for (Page each : Page.values()) {
            // The long names are in the second row.
            int row = each.ordinal() / 4;
            int wide = row == 0 ? (OWN - 6) / 4 : (OWN - 4) / 3;
            Button button = addRenderableWidget(Sleek.of(Component.literal(each.name), pressed -> {
                open(each);
                rebuildWidgets();
            }).bounds(left + each.ordinal() % 4 * (wide + 2), TOP + 5 * CELL + 52 + row * 22, wide, 20).build());
            Sleek.choose(button, each == page);
        }
        // Below you.
        if (stageX() + STAGE - 12 <= width) addRenderableWidget(Sleek.of(Component.literal("Outfits"), button -> minecraft.setScreen(Outfits.screen(looks))).bounds(stageX(), TOP + stageHigh() + 4, STAGE - 12, 20).build());
        if (page == Page.DYES) mixer();
        if (page == Page.SKINS) paste();
    }

    /** What the next look can be for: the item, or all of its kind. Runes only go by the name. */
    private List<String> targets() {
        List<String> all = new ArrayList<>(List.of(name(chosenStack)));
        if (page != Page.RUNES) all.addAll(Looks.every(chosenStack, kind));
        return all;
    }

    private void retarget() {
        if (chosen != null && !targets().contains(chosen)) chosen = name(chosenStack);
        boolean one = chosen == null || chosen.equals(name(chosenStack));
        target.setMessage(Component.literal(one ? "For this item" : "E" + chosen.substring(1)));
        target.active = chosen != null && targets().size() > 1;
        reset.active = look() != null;
    }

    private int below() {
        return TOP + rows * CELL + 6;
    }

    /** A dye of your own: up to eight colours, each picked with sliders or typed, and how long one takes to become the next. */
    private void mixer() {
        int y = below();
        int end = right + columns * CELL;
        colour = Math.min(colour, colours.size() - 1);
        addRenderableWidget(Sleek.of(Component.literal("Use"), button -> {
            if (apply(Looks.DYE + own().text())) saveOwn();
        }).bounds(end - 30, y, 30, 16).build());
        Button less = addRenderableWidget(Sleek.of(Component.literal("-"), button -> {
            colours.remove(colour);
            rebuildWidgets();
        }).bounds(end - 48, y, 16, 16).build());
        less.active = colours.size() > 1;
        Button more = addRenderableWidget(Sleek.of(Component.literal("+"), button -> {
            colours.add(++colour, colours.get(colour - 1));
            rebuildWidgets();
        }).bounds(end - 66, y, 16, 16).build());
        more.active = colours.size() < MOST_COLOURS;

        hex = new Field(right, y + 20, 54, "Colour");
        hex.setMaxLength(7);
        EditBox seconds = new Field(end - 32, y + 20, 32, "Seconds per colour");
        seconds.setMaxLength(5);
        Bar time = new Bar(right + 58, y + 20, end - right - 94, "s per colour", number -> seconds.setValue(Range.text(SECONDS.at(number))));
        seconds.setResponder(text -> {
            double number = Range.read(text);
            if (!(number >= SECONDS.least() && number <= SECONDS.most())) return;
            ticks = Math.max(1, (int) Math.round(number * 20));
            time.show(SECONDS.share(number), Range.text(number) + " s per colour");
        });
        seconds.setValue(Range.text(ticks / 20.0));
        int third = (end - right - 4) / 3;
        Bar[] parts = new Bar[3];
        for (int i = 0; i < 3; i++) {
            int shift = 16 - 8 * i;
            parts[i] = new Bar(right + i * (third + 2), y + 40, third, "RGB".substring(i, i + 1), number -> hex.setValue(Dyes.hex(colours.get(colour) & ~(255 << shift) | (int) Math.round(number * 255) << shift)));
        }
        hex.setResponder(text -> {
            Dyes.Dye typed = Dyes.read(text);
            if (typed == null || typed.colours().length != 1) return;
            colours.set(colour, typed.colours()[0]);
            for (int i = 0; i < 3; i++) {
                int part = typed.colours()[0] >> 16 - 8 * i & 255;
                parts[i].show(part / 255.0, "RGB".charAt(i) + " " + part);
            }
        });
        hex.setValue(Dyes.hex(colours.get(colour)));
        addRenderableWidget(hex);
        addRenderableWidget(time);
        addRenderableWidget(seconds);
        for (Bar part : parts) addRenderableWidget(part);
    }

    private Dyes.Dye own() {
        return new Dyes.Dye(colours.stream().mapToInt(each -> each).toArray(), ticks);
    }

    private void saveOwn() {
        Eclipse.CONFIG.set(OWN_DYE, own().text());
        Settings.save();
    }

    /** Any head there is, by what its page says under "Value". */
    private void paste() {
        int y = below();
        EditBox box = new EditBox(font, right, y, columns * CELL - 34, 16, Component.literal("Paste a head"));
        box.setHint(Component.literal("Paste a head's value"));
        box.setMaxLength(8000);
        box.setValue(pasted);
        box.setResponder(text -> pasted = text);
        addRenderableWidget(box);
        addRenderableWidget(Sleek.of(Component.literal("Use"), button -> {
            String picture = Skins.picture(pasted);
            if (picture == null) hint = "There is no head in that text";
            else apply(Looks.SKIN + picture);
        }).bounds(right + columns * CELL - 30, y, 30, 16).build());
    }

    /** Gives the chosen item this look, when there is one it fits. */
    private boolean apply(String look) {
        if (chosen == null || !page.fits(chosenStack)) {
            hint = page.first + " first";
            return false;
        }
        hint = "";
        swaps().add(chosen + " > " + look);
        reset.active = true;
        if (page != Page.WEAPONS && page != Page.PAINTS && page != Page.CHARMS) return true;
        if (page != Page.CHARMS && Weapons.read(look.substring(Looks.WEAPON.length())) instanceof Weapons.Arm picked) arm = picked;
        // One that is picked should be seen.
        if (Weapons.on()) return true;
        Eclipse.CONFIG.set(Weapons.KEY, "true");
        Settings.save();
        return true;
    }

    /** The first key replaces what was in it. */
    private final class Field extends EditBox {
        Field(int x, int y, int width, String name) {
            super(LookScreen.this.font, x, y, width, 16, Component.literal(name));
        }

        @Override
        public void setFocused(boolean focused) {
            super.setFocused(focused);
            if (!focused) return;
            moveCursorToEnd(false);
            setHighlightPos(0);
        }
    }

    private static final class Bar extends AbstractSliderButton {
        private final DoubleConsumer moved;

        Bar(int x, int y, int width, String name, DoubleConsumer moved) {
            super(x, y, width, 16, Component.literal(name), 0);
            this.moved = moved;
        }

        void show(double share, String text) {
            value = share;
            setMessage(Component.literal(text));
        }

        @Override
        protected void updateMessage() {}

        /** The box beside it says what it is then, and calls show(). */
        @Override
        protected void applyValue() {
            moved.accept(value);
        }
    }

    /** Which of your own colours is there, or -1. */
    private int ownColour(double x, double y) {
        if (page != Page.DYES || y < below() || y >= below() + 16 || x < right) return -1;
        int at = ((int) x - right) / chip();
        return at < colours.size() ? at : -1;
    }

    private int chip() {
        return Math.min(16, (columns * CELL - 68) / MOST_COLOURS);
    }

    private Swaps swaps() {
        return page == Page.RUNES ? looks.runes : page == Page.CHARMS ? looks.charms : looks.items;
    }

    /** The entry that changes the chosen item, or null. */
    private String look() {
        return chosen == null ? null : Looks.fits(chosen, swaps().pairs().keySet());
    }

    private void clear() {
        for (String words = look(); words != null; words = look()) {
            for (String line : List.copyOf(swaps().phrases())) if (Swaps.parse(line) instanceof String[] pair && pair[0].equals(words)) swaps().remove(line);
        }
        reset.active = false;
    }

    /** Your own slot there, or -1. The hotbar is the last row but one, and armour comes under it. */
    private int slot(double x, double y) {
        int column = Math.floorDiv((int) x - left, CELL);
        int row = Math.floorDiv((int) y - TOP, CELL);
        if (column < 0 || column > 8 || row < 0 || row > 4) return -1;
        if (row < 3) return 9 + row * 9 + column;
        if (row == 3) return column;
        return column < 5 ? Inventory.INVENTORY_SIZE + (column < 4 ? 3 - column : 4) : -1;
    }

    private Choice choice(double x, double y) {
        int column = Math.floorDiv((int) x - right, CELL);
        int row = Math.floorDiv((int) y - TOP, CELL);
        int index = (first + row) * columns + column;
        return column < 0 || column >= columns || row < 0 || row >= rows || index >= found.size() ? null : found.get(index);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 10, Scheme.title());
        if (page == Page.SKINS && skins != Skins.all().size()) {
            skins = Skins.all().size();
            choices = page.choices();
            int before = first;
            find();
            first = before;
        }
        g.text(font, chosen == null || !page.fits(chosenStack) ? "1. " + page.first : page == Page.RUNES ? "2. Click its new rune" : page == Page.CHARMS ? "2. Click its new charm" : "2. Click its new look", left, TOP - 16, 0xFFFFFFFF);
        g.fill(left, TOP, left + OWN, TOP + 5 * CELL, 0xB0101018);
        g.fill(right, TOP, right + columns * CELL, TOP + rows * CELL, 0xB0101018);
        if (minecraft.player == null) return;
        Inventory own = minecraft.player.getInventory();
        for (int y = TOP; y < TOP + 5 * CELL; y += CELL) for (int x = left; x < left + OWN; x += CELL) {
            int slot = slot(x, y);
            if (slot == -1) continue;
            ItemStack stack = own.getItem(slot);
            if (chosen != null && !stack.isEmpty() && name(stack).equals(name(chosenStack))) g.fill(x, y, x + CELL, y + CELL, 0x80000000 | Scheme.title() & 0xFFFFFF);
            g.item(stack, x + 1, y + 1);
        }
        if (chosen != null) g.text(font, font.plainSubstrByWidth(chosen, OWN), left, TOP + 5 * CELL + 10, Scheme.title());
        int lines = Math.ceilDiv(found.size(), columns);
        first = Math.clamp(first, 0, Math.max(0, lines - rows));
        FirstDraw pictures = new FirstDraw();
        for (int i = first * columns; i < Math.min(found.size(), (first + rows) * columns); i++) {
            int x = right + i % columns * CELL + 1;
            int y = TOP + (i / columns - first) * CELL + 1;
            if (found.get(i).dye != null) g.fill(x + 1, y + 1, x + 15, y + 15, found.get(i).dye.colour(Dyes.now()));
            else if (pictures.allows(found.get(i).stack.get())) g.item(found.get(i).stack.get(), x, y);
        }
        if (found.isEmpty()) g.text(font, !search.isEmpty() || chosen == null ? "Nothing found" : page == Page.SKINS ? "Only helmets have skins" : "No rune goes on this", right + 4, TOP + 5, 0xFF9A9AAE);
        if (page == Page.DYES) {
            int y = below();
            for (int i = 0; i < colours.size(); i++) {
                int x = right + i * chip();
                if (i == colour) g.fill(x, y, x + chip(), y + 16, 0xFFFFFFFF);
                g.fill(x + 1, y + 1, x + chip() - 1, y + 15, colours.get(i));
            }
            // How it will look.
            int from = right + MOST_COLOURS * chip() + 2;
            int to = right + columns * CELL - 68;
            if (to - from > 6) g.fill(from, y, to, y + 16, own().colour(Dyes.now()));
        }
        String below = page == Page.SKINS && hint.isEmpty() ? Skins.missing : hint;
        if (!below.isEmpty()) g.text(font, below, right, below() + page.below - 10, 0xFFFFB45C);
        if (lines > rows) {
            int bar = Math.max(6, rows * CELL * rows / lines);
            int y = TOP + (rows * CELL - bar) * first / (lines - rows);
            g.fill(right + columns * CELL, y, right + columns * CELL + 2, y + bar, Scheme.title());
        }
        Choice choice = choice(mouseX, mouseY);
        int slot = slot(mouseX, mouseY);
        stage(g, choice);
        if (choice != null) g.setTooltipForNextFrame(Component.literal(choice.name), mouseX, mouseY);
        else if (slot != -1 && !own.getItem(slot).isEmpty()) g.setTooltipForNextFrame(own.getItem(slot).getHoverName(), mouseX, mouseY);
    }

    private int stageX() {
        return right + columns * CELL + 12;
    }

    private int stageHigh() {
        return Math.min(rows * CELL, 130);
    }

    /** You, turning slowly, with the item you chose and the look under the mouse. */
    private void stage(GuiGraphicsExtractor g, Choice choice) {
        int x = stageX();
        int wide = STAGE - 12;
        int high = stageHigh();
        if (x + wide > width) return;
        g.fill(x, TOP, x + wide, TOP + high, 0xB0101018);
        if (!(minecraft.getEntityRenderDispatcher().getRenderer(minecraft.player).createRenderState(minecraft.player, 1) instanceof HumanoidRenderState you)) return;
        ItemStack look = choice != null && page != Page.RUNES && page != Page.CHARMS && page.fits(chosenStack) ? looks.tried(chosenStack, choice.id) : looks.look(chosenStack);
        if (choice != null && page == Page.CHARMS && Weapons.isDressed(look)) look = Weapons.hang(look, choice.id);
        if (!look.isEmpty()) Looks.hold(minecraft.player, you, chosenStack, look);
        figure(g, you, true, x, TOP, wide, high);
    }

    static void figure(GuiGraphicsExtractor g, HumanoidRenderState you, boolean turns, int x, int y, int wide, int high) {
        you.bodyRot = 180 + (turns ? Util.getMillis() / 40f % 360 : 20);
        you.yRot = 0;
        you.xRot = 0;
        you.nameTag = null;
        you.outlineColor = 0;
        you.shadowPieces.clear();
        you.lightCoords = LightCoordsUtil.FULL_BRIGHT;
        float size = you.boundingBoxHeight / you.scale;
        you.scale = 1;
        g.entity(you, Math.min(high / 2.7f, wide / 1.4f), new Vector3f(0, size / 2 + 0.1f, 0), new Quaternionf().rotateZ((float) Math.PI), null, x, y, x + wide, y + high);
    }

    /** How a look is saved, without what would split it. */
    private static String name(ItemStack stack) {
        return Text.uncoloured(stack.getHoverName().getString()).replace('>', ' ').strip();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int slot = slot(event.x(), event.y());
        Choice choice = choice(event.x(), event.y());
        if (slot != -1 && minecraft.player != null && !minecraft.player.getInventory().getItem(slot).isEmpty()) {
            chosenStack = minecraft.player.getInventory().getItem(slot);
            chosen = name(chosenStack);
            kind = Runes.Kind.of(chosenStack);
            if (Weapons.arm(looks.look(chosenStack)) instanceof Weapons.Arm worn) arm = worn;
            if (page == Page.WEAPONS || page == Page.PAINTS) choices = page.choices();
            int before = first;
            find();
            first = before;
            hint = "";
            retarget();
            return true;
        }
        int own = ownColour(event.x(), event.y());
        if (own != -1) {
            colour = own;
            hex.setValue(Dyes.hex(colours.get(colour)));
            return true;
        }
        if (choice == null) return super.mouseClicked(event, doubled);
        apply(choice.id);
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        first -= (int) Math.signum(scrollY);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
