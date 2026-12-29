package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class GlassInventoryTest {
    private static final int PANEL = 0x80101018;
    private static final int RING = 0xFFFFC46B;

    /** A black line around, then white, and a slot from 6 to 9 with a black pixel in the middle of the window. */
    private static int window(int x, int y) {
        if (x < 0 || y < 0 || x > 19 || y > 19) return 0;
        if (x == 0 || y == 0 || x == 19 || y == 19) return 0xFF000000;
        if (x == 1 || y == 1) return 0xFFFFFFFF;
        if (x == 12 && y == 12) return 0xFF000000;
        return x > 5 && x < 10 && y > 5 && y < 10 ? 0xFF8B8B8B : 0xFFC6C6C6;
    }

    private static int glass(int x, int y, boolean slots) {
        return GlassInventory.glass(GlassInventoryTest::window, x, y, PANEL, RING, slots);
    }

    @Test
    void makesGlass() {
        assertEquals(0, glass(25, 5, true));
        assertEquals(RING, glass(0, 5, true));
        assertEquals(PANEL, glass(1, 5, true));
        assertEquals(PANEL, glass(4, 5, true));
        assertEquals(PANEL, glass(7, 7, false));
        int slot = glass(7, 7, true);
        assertTrue((slot & 0xFF) > (PANEL & 0xFF) && slot >>> 24 > PANEL >>> 24 && slot >>> 24 < 255, Integer.toHexString(slot));
        int player = glass(12, 12, true);
        assertTrue((player & 0xFF) < (PANEL & 0xFF) && player >>> 24 < 255, Integer.toHexString(player));
    }
}
