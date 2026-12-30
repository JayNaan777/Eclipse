package dev.eclipse.live;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import dev.eclipse.Eclipse;
import java.time.Duration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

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
        if (colour != 0) g.fill(x, y, x + 16, y + 16, 0x70000000 | colour);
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
