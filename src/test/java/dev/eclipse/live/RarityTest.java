package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class RarityTest {
    @Test
    void everyLookStaysInItsSlotAndIsCheap() {
        for (Rarity.Look look : Rarity.Look.values()) {
            int[][] covered = new int[16][16];
            for (var patch : look.patches) for (int y = patch.y(); y < patch.bottom(); y++) for (int x = patch.x(); x < patch.right(); x++) assertEquals(1, ++covered[y][x], look.label);
            assertTrue(!look.patches.isEmpty() && look.patches.size() <= 32, look.label + " " + look.patches.size());
        }
        assertEquals(List.of(new Rarity.Look.Patch(0, 0, 16, 16, 100)), Rarity.Look.named("").patches);
    }

    @Test
    void readsTheRarity() {
        assertEquals(Rarity.LEGENDARY, Rarity.of(List.of("Damage: +100", "", "LEGENDARY DUNGEON SWORD")));
        assertEquals(Rarity.UNCOMMON, Rarity.of(List.of("UNCOMMON", "", "Click to equip!")));
        assertEquals(Rarity.SPECIAL, Rarity.of(List.of("VERY SPECIAL HELMET")));
        assertEquals(Rarity.MYTHIC, Rarity.of(List.of("Damage: +100", "a MYTHIC DUNGEON SWORD a", "", "Seller: Sam", "Buy it now: 5,000,000 coins", "", "Ends in: 2h", "", "Click to inspect!")));
        assertNull(Rarity.of(List.of("The RARE one of five", "1", "2", "3", "4", "5")));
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
