package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class RarityTest {
    @Test
    void readsTheRarity() {
        assertEquals(Rarity.LEGENDARY, Rarity.of(List.of("Damage: +100", "", "LEGENDARY DUNGEON SWORD")));
        assertEquals(Rarity.UNCOMMON, Rarity.of(List.of("UNCOMMON", "", "Click to equip!")));
        assertEquals(Rarity.SPECIAL, Rarity.of(List.of("VERY SPECIAL HELMET")));
        assertNull(Rarity.of(List.of("Drops a rare item", "Common sense")));
        assertNull(Rarity.of(List.of()));
    }

    @Test
    void findsTheClickedChatLine() {
        assertEquals(0, CopyChat.lineAt(199, 240, 1, 9));
        assertEquals(1, CopyChat.lineAt(190, 240, 1, 9));
        assertEquals(-1, CopyChat.lineAt(205, 240, 1, 9));
        assertEquals(0, CopyChat.lineAt(197, 240, 0.5, 9));
    }

    @Test
    void knowsWhenToGiveUp() {
        for (String reason : new String[] {"You are temporarily banned", "You logged in from another location", "Outdated client!"}) assertTrue(Reconnect.isFinal(reason), reason);
        for (String reason : new String[] {"Timed out", "Connection reset", "Server closed", "Server is restarting"}) assertFalse(Reconnect.isFinal(reason), reason);
        assertEquals(40_000, Reconnect.wait(2));
    }
}
