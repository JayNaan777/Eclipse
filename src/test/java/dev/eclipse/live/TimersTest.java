package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.eclipse.live.Timers.Timer;
import java.util.List;
import org.junit.jupiter.api.Test;

final class TimersTest {
    @Test
    void readsWhatPlayersType() {
        assertEquals(new Timer(1_200_000, "Forge"), Timers.parse("20m Forge", 0));
        assertEquals(new Timer(1_200_000, "Forge"), Timers.parse("20 Forge", 0));
        assertEquals(new Timer(1_200_000, "5 minions"), Timers.parse("20m 5 minions", 0));
        assertEquals(new Timer(5_400_000, "Timer"), Timers.parse(" 1h 30m ", 0));
        assertEquals(new Timer(5_445_000, "a b"), Timers.parse("1h30m45s a b", 0));
        assertEquals(new Timer(45_500, "Timer"), Timers.parse("45s", 500));
        assertEquals(new Timer(45_000, "Tea"), Timers.parse("45 s Tea", 0));
        assertEquals(new Timer(300_000, "minions"), Timers.parse("5 minions", 0));
        for (String odd : new String[] {"", "Forge", "0m Forge", "m", "99999999999m x"}) assertNull(Timers.parse(odd, 0), odd);
    }

    @Test
    void showsAndSaves() {
        assertEquals("Forge 0:01", new Timer(1000, "Forge").left(1));
        assertEquals("Forge 59:59", new Timer(3_599_000, "Forge").left(0));
        assertEquals("Forge 2h 05m", new Timer(7_500_000, "Forge").left(0));
        assertEquals(List.of(new Timer(5, "b c"), new Timer(9, "a")), Timers.load("9 a\nbroken\n5 b c\n7"));
    }
}
