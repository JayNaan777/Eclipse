package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

final class RiftNamesTest {
    @Test
    void turnsNamesAround() {
        assertEquals("[Lv55] Zealot 3000/3000", RiftNames.turn(Component.literal("0003/0003 tolaeZ ]55vL[")).getString());
        assertEquals("😀 [Lv55] Obsidian Defender 10/20", RiftNames.turn(Component.literal("😀 [Lv55] rednefeD naidisbO 10/20")).getString());
        assertNull(RiftNames.turn(Component.literal("[Lv55] Zealot 3000/3000")));
        assertEquals("[Lv25] Gate Tendril 10/10", RiftNames.turn(Component.literal("[Lv25] lirdneT etaG 10/10")).getString());
        assertNull(RiftNames.turn(Component.literal("Alex")));
    }

    @Test
    void keepsTheColours() {
        Component name = Component.literal("5 ").withStyle(ChatFormatting.RED).append(Component.literal("namrednE").withStyle(ChatFormatting.GREEN));
        Component turned = RiftNames.turn(name);
        assertEquals("5 Enderman", turned.getString());
        assertEquals(ChatFormatting.RED.getColor(), turned.toFlatList().getFirst().getStyle().getColor().getValue());
        assertEquals(ChatFormatting.GREEN.getColor(), turned.toFlatList().getLast().getStyle().getColor().getValue());
    }

    @Test
    void knowsSouls() {
        assertTrue(Souls.isSoul("Zealot (Alex's soul)"));
        assertTrue(Souls.isSoul(")luos s'xelA( tolaeZ"));
        assertFalse(Souls.isSoul("Soul Shop"));
    }

    @Test
    void findsTheDrop() {
        assertTrue(DropPopup.names("rare drop! (null ovoid) (+50% magic find)", "null ovoid"));
        assertFalse(DropPopup.names("rare drop! null ovoids", "null ovoid"));
        assertFalse(DropPopup.names("rare drop! null ovoid", "rare drop"));
    }

    @Test
    void sellsForALittleLess() {
        assertEquals(1_499_999, SellPrice.price(1_500_000, 1));
        assertEquals(1, SellPrice.price(500, 1000));
        assertEquals(0, SellPrice.price(-1, 1));
    }
}
