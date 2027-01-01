package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class KillCounterTest {
    @Test
    void countsAreReadAsTheyWereSaved() {
        Map<String, Integer> counts = Map.of("hyperion", 1_200);
        assertEquals("hyperion > 1200", KillCounter.write(counts));
        assertEquals(counts, KillCounter.read("hyperion > 1200\nbroken\nalso > broken"));
        assertEquals(Map.of(), KillCounter.read(""));
    }

    @Test
    void theNumberChangesItsColourWithItsMedal() {
        assertEquals(0xFFFFFFFF, KillCounter.colour(99));
        assertEquals(Achievements.COLOURS[0], KillCounter.colour(100));
        assertEquals(Achievements.COLOURS[4], KillCounter.colour(2_000_000));
    }
}
