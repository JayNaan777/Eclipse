package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import org.junit.jupiter.api.Test;

final class DamageNumbersTest {
    @Test
    void compacts() {
        assertEquals("1.2k", DamageNumbers.compact(1_234));
        assertEquals("2k", DamageNumbers.compact(2_000));
        assertEquals("999.9k", DamageNumbers.compact(999_999));
        assertEquals("1.2M", DamageNumbers.compact(1_234_567));
        assertEquals("1000Q", DamageNumbers.compact(1_000_000_000_000_000_000L));
    }

    @Test
    void shortensOnlyHits() {
        assertEquals("✧1.2M✧", shorten("§f✧1§e,234,§6567✧"));
        assertEquals("12.3k", shorten("12,345"));
        assertEquals("4.5k", shorten("4500"));
        for (String other : new String[] {"999", "Zombie 1,234", "1,234/5,000❤", "5,000 Coins", "1.2M", "12:3456", "Steve", ""}) assertNull(shorten(other), other);
    }

    @Test
    void keepsTheServersColour() {
        Component fire = DamageNumbers.shorten(Component.empty().append(Component.literal("12,345").withStyle(ChatFormatting.GOLD)), Shade.AMBER);
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GOLD), fire.getStyle().getColor());
    }

    @Test
    void coloursCrits() {
        var crit = DamageNumbers.shorten(Component.literal("✧5,000✧"), Shade.named("blue")).toFlatList();
        assertEquals(TextColor.fromRgb(0x8CD8FF), crit.getFirst().getStyle().getColor());
        assertEquals(TextColor.fromRgb(0x2F6FE0), crit.getLast().getStyle().getColor());
        assertEquals(Shade.AMBER, Shade.named("no such colour"));
        for (String name : Shade.NAMES) assertEquals(name.toUpperCase(), Shade.named(name).name());
    }

    private static String shorten(String name) {
        Component shorter = DamageNumbers.shorten(Component.literal(name), Shade.AMBER);
        return shorter == null ? null : shorter.getString();
    }
}
