package dev.eclipse.live;

import com.google.common.base.Supplier;
import com.google.common.base.Suppliers;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import dev.eclipse.Eclipse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntBinaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** An item's SkyBlock rarity: what DragSim stamps on it, or what its description says, or the colour of its name. */
enum Rarity {
    COMMON(0xFFFFFF), UNCOMMON(0x55FF55), RARE(0x5555FF), EPIC(0xAA00AA), LEGENDARY(0xFFAA00), MYTHIC(0xFF55FF), DIVINE(0x55FFFF), SUPREME(0xAA0000), SPECIAL(0xFF5555);

    // Capitals only, because the same words appear in normal sentences.
    private static final Pattern NAME = Pattern.compile("\\b(UNCOMMON|COMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|SUPREME|SPECIAL)\\b");
    /** A line about nothing else, such as "a VERY SPECIAL DUNGEON SWORD a", where the letters at both ends flicker. */
    private static final Pattern LINE = Pattern.compile("(?:\\S )?[A-Z' &/-]+(?: \\S)?");
    /** Weak keys are told apart by being the same object. Looked up again now and then, because the list of items comes later than the first ones. */
    private static final LoadingCache<ItemStack, Integer> KNOWN = CacheBuilder.newBuilder().weakKeys().expireAfterWrite(Duration.ofSeconds(3)).build(CacheLoader.from(stack -> {
        Rarity rarity = read(stack);
        return rarity == null ? 0 : rarity.colour;
    }));

    static final String LOOK = "rarity.look";
    static final String OPACITY = "rarity.opacity";
    static final Range OPACITIES = new Range(5, 100, 5);
    // Not before it is needed, because tests have no items.
    private static final Supplier<ItemStack> SAMPLE = Suppliers.memoize(() -> new ItemStack(Items.DIAMOND_SWORD));

    final int colour;

    Rarity(int colour) {
        this.colour = colour;
    }

    /** Its colour, or 0 when the item has no rarity. */
    static int colour(ItemStack stack) {
        return stack.isEmpty() ? 0 : KNOWN.getUnchecked(stack);
    }

    /** Behind an item in a menu, when that is wanted. */
    static void draw(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
        int colour = Eclipse.CONFIG.on("rarity", true) ? colour(stack) : 0;
        if (colour != 0) paint(g, colour, x, y);
    }

    private static void paint(GuiGraphicsExtractor g, int colour, int x, int y) {
        double opacity = OPACITIES.fit(Settings.number(OPACITY, 45));
        for (Look.Patch patch : Look.named(Eclipse.CONFIG.get(LOOK, "")).patches) {
            int alpha = (int) Math.round(opacity * patch.strength * 255 / 10_000);
            g.fill(x + patch.x, y + patch.y, x + patch.right, y + patch.bottom, alpha << 24 | colour);
        }
    }

    /** What the colour looks like behind an item. Each tells how much of it is on a pixel, in percent. */
    enum Look {
        FULL("Full", (x, y) -> 100),
        ROUNDED("Rounded", (x, y) -> Math.min(x, 15 - x) + Math.min(y, 15 - y) < 2 ? 0 : 100),
        CIRCLE("Circle", (x, y) -> Math.hypot(x - 7.5, y - 7.5) < 8 ? 100 : 0),
        DIAMOND("Diamond", (x, y) -> Math.abs(x - 7.5) + Math.abs(y - 7.5) < 9 ? 100 : 0),
        RISING("Fades to the top", (x, y) -> y / 2 * 100 / 7),
        FALLING("Fades to the bottom", (x, y) -> 100 - y / 2 * 100 / 7),
        GLOW("Glow from the middle", (x, y) -> Math.max(0, 100 - 14 * (Math.max(Math.abs(2 * x - 15), Math.abs(2 * y - 15)) / 2))),
        FRAME("Outline", (x, y) -> edge(x, y) < 1 ? 100 : 0),
        THICK("Thick outline", (x, y) -> edge(x, y) < 2 ? 100 : 0),
        FILLED_FRAME("Outline and light inside", (x, y) -> edge(x, y) < 1 ? 100 : 40),
        CORNERS("Corners", (x, y) -> edge(x, y) < 1 && Math.min(x, 15 - x) < 5 && Math.min(y, 15 - y) < 5 ? 100 : 0),
        LINE("Line below", (x, y) -> y > 13 ? 100 : 0),
        SIDE("Line on the left", (x, y) -> x < 2 ? 100 : 0),
        TAG("Tag in the corner", (x, y) -> x + y < 7 ? 100 : 0);

        static final List<String> LABELS = Stream.of(values()).map(look -> look.label).toList();

        record Patch(int x, int y, int right, int bottom, int strength) {}

        final String label;
        /** As few as possible, because a menu has up to 90 slots. */
        final List<Patch> patches = new ArrayList<>();

        Look(String label, IntBinaryOperator strength) {
            this.label = label;
            for (int y = 0; y < 16; y++) {
                for (int x = 0, end; x < 16; x = end) {
                    int here = strength.applyAsInt(x, y);
                    for (end = x + 1; end < 16 && strength.applyAsInt(end, y) == here; ) end++;
                    if (here == 0) continue;
                    Patch above = null;
                    for (Patch patch : patches) if (patch.x == x && patch.right == end && patch.bottom == y && patch.strength == here) above = patch;
                    patches.remove(above);
                    patches.add(new Patch(x, above == null ? y : above.y, end, y + 1, here));
                }
            }
        }

        private static int edge(int x, int y) {
            return Math.min(Math.min(x, 15 - x), Math.min(y, 15 - y));
        }

        static Look named(String label) {
            return Stream.of(values()).filter(look -> look.label.equals(label)).findFirst().orElse(FULL);
        }
    }

    /** One slot of each rarity, for the menu. */
    static void sample(GuiGraphicsExtractor g, Minecraft mc, int x, int y, int columns) {
        for (Rarity rarity : values()) {
            int left = x + rarity.ordinal() % columns * 20;
            int top = y + rarity.ordinal() / columns * 20;
            g.fill(left - 1, top - 1, left + 17, top + 17, 0xFF373737);
            g.fill(left, top, left + 17, top + 17, 0xFF8B8B8B);
            paint(g, rarity.colour, left, top);
            g.item(SAMPLE.get(), left, top);
        }
    }

    private static Rarity read(ItemStack stack) {
        Rarity stamped = of(List.of(Upgrades.rarity(stack)));
        Rarity told = stamped == null ? of(Lore.of(stack)) : stamped;
        if (told != null) return told;
        String name = Text.uncoloured(stack.getHoverName().getString()).strip();
        // Only for items, because the buttons of menus have coloured names too.
        if (!Widget.CATALOG.knows(Prices.name(name))) return null;
        int colour = DropScenes.colour(stack.getHoverName(), name.replaceFirst("^\\[Lvl \\d+] *", ""), "");
        return Stream.of(values()).filter(rarity -> rarity.colour == colour).findFirst().orElse(null);
    }

    static Rarity of(List<String> lore) {
        // The auction house writes many lines below it, and other menus one or two, such as "Click to equip".
        for (int i = lore.size() - 1; i >= 0; i--) {
            Matcher found = NAME.matcher(lore.get(i));
            if (found.find() && (i >= lore.size() - 5 || LINE.matcher(lore.get(i)).matches())) return valueOf(found.group(1));
        }
        return null;
    }
}
