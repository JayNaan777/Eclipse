package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class WarningsTest {
    @Test
    void tellsOnceWhenAnEffectIsAboutToEnd() {
        assertEquals(List.of("Speed"), Warnings.ending(Map.of("Speed", 601, "Haste", 900), Map.of("Speed", 600, "Haste", 899), 600));
        assertEquals(List.of(), Warnings.ending(Map.of("Speed", 600), Map.of("Speed", 599), 600));
        // Drunk again, and then it gets there again.
        assertEquals(List.of(), Warnings.ending(Map.of("Speed", 20), Map.of("Speed", 3600), 600));
        // New, and too short from the start.
        assertEquals(List.of(), Warnings.ending(Map.of(), Map.of("Regeneration", 100), 600));
    }
}
