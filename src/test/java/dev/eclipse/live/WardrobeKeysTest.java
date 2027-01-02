package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class WardrobeKeysTest {
    @Test
    void findsTheButton() {
        assertEquals(3, WardrobeKeys.number("§aSlot 3 · Equipped"));
        assertEquals(0, WardrobeKeys.number("Slot 3 Helmet"));
        assertTrue(WardrobeKeys.isWorn("§aSlot 3 · Equipped"));
        assertFalse(WardrobeKeys.isWorn("§7Slot 3 · Ready"));
    }

    @Test
    void onlyInTheWardrobe() {
        assertTrue(WardrobeKeys.isWardrobe("Wardrobe (1/2)"));
        assertTrue(WardrobeKeys.isWardrobe("§8Wardrobe"));
        for (String other : new String[] {"Ender Chest (1/9)", "SkyBlock Menu", "Crafting", ""}) assertFalse(WardrobeKeys.isWardrobe(other), other);
    }

    @Test
    void showsWholeRows() {
        for (int[] each : new int[][] {{0, 1}, {1, 1}, {9, 1}, {10, 2}, {18, 2}, {19, 3}}) assertEquals(each[1], WardrobeView.rows(each[0]));
    }
}
