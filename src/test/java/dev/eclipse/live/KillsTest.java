package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

final class KillsTest {
    @Test
    void readsMobNames() {
        assertEquals("Zealot", Kills.name("[Lv55] Zealot 13k/13k❤"));
        assertEquals("Crypt Ghoul", Kills.name("[Lv30] Crypt Ghoul 2,000/2,000❤"));
        assertEquals("Superior Dragon", Kills.name("☬ Superior Dragon 12.5M/15M❤"));
        assertEquals("", Kills.name("12,000"));
        assertEquals("", Kills.name("Alex"));
    }

    @Test
    void countsPerHour() {
        Kills kills = new Kills();
        assertEquals("", kills.text(0));
        for (int i = 0; i <= 60; i++) kills.add("Zealot", i * 1_000);
        assertEquals("Zealot 61, 3.6k/h", kills.text(60_000));
        // After a break the clock starts again, the count does not.
        assertEquals("", kills.text(400_000));
        kills.add("Zealot", 400_000);
        assertEquals("Zealot 62", kills.text(400_000));
        kills.add("Ghast", 401_000);
        assertEquals(List.of("Zealot 62", "Ghast 1"), kills.phrases());
    }

    @Test
    void zoomsInAndOut() {
        float level = 1;
        for (int i = 0; i < 60; i++) level = Zoom.next(level, 4, 1 / 60.0);
        assertEquals(4, level);
        assertTrue(Zoom.next(1, 4, 0.05) > 1.5);
        assertEquals(1, Zoom.next(4, 1, 5));
    }

    @Test
    void knowsCheapOffers() {
        assertTrue(Prices.isCheap(700, 1000, 30));
        assertFalse(Prices.isCheap(701, 1000, 30));
        assertFalse(Prices.isCheap(1, -1, 30));
        assertEquals(LocalTime.of(23, 59, 30), ChatTimes.came(LocalTime.of(0, 0, 30), 1200));
    }
}
