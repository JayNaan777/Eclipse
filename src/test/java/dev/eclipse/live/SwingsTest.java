package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

final class SwingsTest {
    @Test
    void keepsOldEntries() {
        assertArrayEquals(new String[] {"frozen scythe", "50", "Spin"}, Swings.old("frozen scythe > 50% Spin"));
        assertNull(Swings.old("frozen scythe"));
    }

    @Test
    void changesTheSpeed() {
        assertEquals(12, Swings.ticks(6, 50));
        assertEquals(2, Swings.ticks(6, 300));
        assertEquals(1, Swings.ticks(1, 300));
    }
}
