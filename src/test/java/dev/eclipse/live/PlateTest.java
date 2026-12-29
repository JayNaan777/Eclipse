package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class PlateTest {
    @Test
    void lightsUpAndFades() {
        long key = Plate.key(1, 2, 3, 4);
        assertEquals(0, Plate.glow(key, false, 10_000));
        assertEquals(0.5f, Plate.glow(key, true, 10_070), 0.01f);
        assertEquals(1, Plate.glow(key, true, 10_300));
        assertEquals(0.5f, Plate.glow(key, false, 10_370), 0.01f);
        // Another button is not touched by it. One that comes onto the screen does not fade, or a new page would flicker.
        assertEquals(0, Plate.glow(Plate.key(2, 1, 3, 4), false, 10_370));
        assertEquals(1, Plate.glow(Plate.key(5, 1, 3, 4), true, 10_370));
        assertEquals(1, Plate.glow(key, true, 20_000));
        assertEquals(0, Plate.glow(key, false, 30_000));
    }
}
