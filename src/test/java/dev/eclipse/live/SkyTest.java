package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class SkyTest {
    @Test
    void keepsTheServersTime() {
        assertEquals(24_000 + 6_000, Sky.at(24_000 + 100, 12));
        assertEquals(18_000, Sky.at(100, 0));
        assertEquals(0, Sky.at(100, 6));
        assertEquals(101, Sky.real(100, 6_000, 6_001));
        assertEquals(50_000, Sky.real(100, 6_000, 50_000));
        assertEquals(200, Sky.real(100, 6_000, 200));
    }

    @Test
    void crosshairIsInTheMiddle() {
        int[][] parts = Crosshair.parts(8, 4, 2, 2);
        assertEquals(5, parts.length);
        assertArrayEquals(new int[] {-13, -1, -5, 1}, parts[0]);
        assertArrayEquals(new int[] {5, -1, 13, 1}, parts[1]);
        assertEquals(1, Crosshair.parts(0, 4, 2, 3).length);
    }
}
