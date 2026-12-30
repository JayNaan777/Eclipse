package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class HudKeysTest {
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
