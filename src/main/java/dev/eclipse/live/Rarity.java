package dev.eclipse.live;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** An item's SkyBlock rarity, read from the last lines of its description. */
enum Rarity {
    COMMON(0xFFFFFF), UNCOMMON(0x55FF55), RARE(0x5555FF), EPIC(0xAA00AA), LEGENDARY(0xFFAA00), MYTHIC(0xFF55FF), DIVINE(0x55FFFF), SUPREME(0xAA0000), SPECIAL(0xFF5555);

    // Capitals only, because the same words appear in normal sentences.
    private static final Pattern NAME = Pattern.compile("\\b(UNCOMMON|COMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|SUPREME|SPECIAL)\\b");
    /** The server replaces a stack when it changes, so what was read stays right. */
    private static final Map<ItemStack, Integer> KNOWN = new WeakHashMap<>();

    final int colour;

    Rarity(int colour) {
        this.colour = colour;
    }

    /** Its colour, or 0 when the item has no rarity. */
    static int colour(ItemStack stack) {
        return KNOWN.computeIfAbsent(stack, item -> {
            var lore = item.get(DataComponents.LORE);
            Rarity rarity = lore == null ? null : of(lore.lines().stream().map(line -> Text.plain(line.getString())).toList());
            return rarity == null ? 0 : rarity.colour;
        });
    }

    static Rarity of(List<String> lore) {
        // A menu can add a line or two below, such as "Click to equip".
        for (int i = lore.size() - 1; i >= Math.max(0, lore.size() - 5); i--) {
            Matcher found = NAME.matcher(lore.get(i));
            if (found.find()) return valueOf(found.group(1));
        }
        return null;
    }
}
