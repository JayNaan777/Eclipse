package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
    void shortensInEveryStyle() {
        assertEquals(DamageNumbers.STYLES, DamageNumbers.STYLES.stream().map(style -> DamageNumbers.compact(12_345_678, style)).toList());
        assertEquals("1M", DamageNumbers.compact(1_000_999, "12M 345k"));
        assertEquals("1.05k", DamageNumbers.compact(1_050, "12.34M"));
        assertEquals("999", DamageNumbers.compact(999, "12M"));
        for (long value : new long[] {1_234, 2_000, 999_999, 1_234_567}) assertEquals(DamageNumbers.compact(value), DamageNumbers.compact(value, "12.3M"));
    }

    @Test
    void hidesHits() {
        for (String hit : new String[] {"523", "§f✧1§e,234✧", "12,345"}) assertTrue(DamageNumbers.hidden("Hidden", false, hit), hit);
        assertTrue(DamageNumbers.hidden("Short", true, "12,345"));
        assertFalse(DamageNumbers.hidden("Original", true, "✧12,345✧"));
        assertFalse(DamageNumbers.hidden("Short", false, "12,345"));
        for (String other : new String[] {"Zombie 1,234", "1,234/5,000❤", ""}) assertFalse(DamageNumbers.hidden("Hidden", true, other), other);
    }

    @Test
    void keepsTheServersColour() {
        Component fire = DamageNumbers.shorten(Component.empty().append(Component.literal("12,345").withStyle(ChatFormatting.GOLD)), Shade.AMBER, "12.3M");
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GOLD), fire.getStyle().getColor());
    }

    @Test
    void coloursCrits() {
        var crit = DamageNumbers.shorten(Component.literal("✧5,000✧"), Shade.named("blue"), "12.3M").toFlatList();
        assertEquals(TextColor.fromRgb(0x8CD8FF), crit.getFirst().getStyle().getColor());
        assertEquals(TextColor.fromRgb(0x2F6FE0), crit.getLast().getStyle().getColor());
        assertEquals(Shade.AMBER, Shade.named("no such colour"));
        for (String name : Shade.NAMES) assertEquals(name.toUpperCase(), Shade.named(name).name());
    }

    private static String shorten(String name) {
        Component shorter = DamageNumbers.shorten(Component.literal(name), Shade.AMBER, "12.3M");
        return shorter == null ? null : shorter.getString();
    }
}
