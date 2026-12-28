package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import org.junit.jupiter.api.Test;

final class RetriesTest {
    @Test
    void restsBeforeItStops() {
        Retries retries = new Retries(new HashSet<>());
        assertTrue(retries.works("Zoom", 0));
        assertFalse(retries.failed("Zoom", 0));
        assertFalse(retries.works("Zoom", 4_999));
        assertTrue(retries.works("Waypoints", 0));
        assertTrue(retries.works("Zoom", 5_000));
        assertFalse(retries.failed("Zoom", 5_000));
        assertTrue(retries.failed("Zoom", 10_000));
        assertFalse(retries.works("Zoom", 99_000));
    }
}
