package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class PickupsTest {
    private final Pickups pickups = new Pickups((item, count) -> {});

    @Test
    void addsUpWhatComesIn() {
        assertEquals("", pickups.update(Map.of("Dirt", 5), 0));
        assertEquals("+2 Dirt", pickups.update(Map.of("Dirt", 7), 1000));
        assertEquals("+1 Coal, +2 Dirt", pickups.update(Map.of("Dirt", 7, "Coal", 1), 2000));
        assertEquals("+3 Dirt, +1 Coal", pickups.update(Map.of("Dirt", 8, "Coal", 1), 3000));
        assertEquals("+3 Dirt", pickups.update(Map.of("Dirt", 8, "Coal", 1), 7000));
        assertEquals("", pickups.update(Map.of("Dirt", 8, "Coal", 1), 8000));
    }

    @Test
    void ignoresEverythingElse() {
        pickups.update(Map.of("Dirt", 5, "Sword (1)", 1), 0);
        assertEquals("", pickups.update(Map.of("Dirt", 5, "Sword (2)", 1), 1000), "renamed");
        assertEquals("", pickups.update(Map.of("Dirt", 2), 2000), "used up");
        pickups.update(null, 3000);
        assertEquals("", pickups.update(Map.of("Dirt", 64), 4000), "taken from a chest");
    }
}
