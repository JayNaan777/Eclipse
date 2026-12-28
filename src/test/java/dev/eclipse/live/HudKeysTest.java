package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class HudKeysTest {
    @Test
    void compassTurnsTheShortWay() {
        assertEquals(0, HudKeys.away(180, -180));
        assertEquals(-10, HudKeys.away(0, 10));
        assertEquals(20, HudKeys.away(0, 340));
        assertEquals(45, HudKeys.away(315, -90));
        assertEquals(-45, HudKeys.away(270, 1035));
    }

    @Test
    void savesUp() {
        Profit saved = new Profit();
        assertEquals("-", saved.towards(1e8, 0));
        saved.update("50,000,000", 0);
        assertEquals("50M of 100M, 50%", saved.towards(1e8, 1_000));
        saved.update("60,000,000", 3_600_000);
        assertEquals("60M of 100M, 60%, 4h 0m left", saved.towards(1e8, 3_600_000));
        saved.update("40,000,000", 3_600_000);
        assertEquals("40M of 100M, 40%", saved.towards(1e8, 3_600_000));
        saved.update("100,000,000", 3_600_000);
        assertEquals("reached, 100M", saved.towards(1e8, 3_600_000));
    }

    @Test
    void tellsOncePerEffect() {
        Supplies supplies = new Supplies(null);
        assertFalse(supplies.ends("Speed", 5_000));
        assertFalse(supplies.ends("Speed", 90_000));
        assertTrue(supplies.ends("Speed", 60_000));
        assertFalse(supplies.ends("Speed", 59_000));
        assertFalse(supplies.ends("Haste", Long.MAX_VALUE));
    }
}
