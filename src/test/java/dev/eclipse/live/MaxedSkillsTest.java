package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

final class MaxedSkillsTest {
    @Test
    void takesOutOnlyMaxedSkills() {
        assertEquals("4,591/4,591❤     ✎ Mana 2,268/2,268", without("4,591/4,591❤     +29,284.13 Combat (100.0%)     ✎ Mana 2,268/2,268"));
        assertEquals("§c10/10❤   §3§b✎ Mana 5/5", without("§c10/10❤   §3+12 Mining (100%)   §b✎ Mana 5/5"));
        assertEquals("", without("+5 Farming (1,234/0)"));
        assertEquals("", without("+5 Farming (MAX)"));
        for (String line : new String[] {"10/10❤ +29,284.13 Combat (99.9%) ✎ Mana 5/5", "+12 Combat (10.0%)", "+12 Combat (1,100/1,000)", "653✯ Magic Find", "Asterion, the Starborn Minotaur · 100%", ""}) {
            Component text = Component.literal(line);
            assertSame(text, MaxedSkills.without(text), line);
        }
    }

    @Test
    void keepsTheColours() {
        Component text = Component.literal("5/5❤  ").withStyle(ChatFormatting.RED).append(Component.literal("+1 Combat ").withStyle(ChatFormatting.DARK_AQUA)).append(Component.literal("(100.0%)  ").withStyle(ChatFormatting.GRAY)).append(Component.literal("✎ Mana 5/5").withStyle(ChatFormatting.AQUA));
        Component rest = MaxedSkills.without(text);
        assertEquals("5/5❤  ✎ Mana 5/5", rest.getString());
        assertEquals(ChatFormatting.RED.getColor(), rest.getSiblings().getFirst().getStyle().getColor().getValue());
        assertEquals(ChatFormatting.AQUA.getColor(), rest.getSiblings().getLast().getStyle().getColor().getValue());
    }

    private static String without(String line) {
        return MaxedSkills.without(Component.literal(line)).getString();
    }
}
