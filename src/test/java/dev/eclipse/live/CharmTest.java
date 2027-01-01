package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CharmTest {
    @Test
    void swingsAgainstThePushAndComesToRest() {
        Charm.Swing swing = new Charm.Swing();
        swing.move(2, 0.05f);
        assertTrue(swing.at < -0.02f);
        for (int i = 0; i < 600; i++) swing.move(0, 1 / 60f);
        assertEquals(0, swing.at, 1e-3f);
        // However hard the push is and however long a picture takes.
        for (int i = 0; i < 200; i++) {
            swing.move(i % 3 * 100, i % 7);
            assertTrue(Math.abs(swing.at) <= 1.3f);
        }
    }
}
