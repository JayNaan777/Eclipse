package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class HudScreenTest {
    @Test
    void snapsToTheNearestPlace() {
        assertEquals(20, HudScreen.snap(18.5, List.of(15, 20, 90)));
        assertEquals(15, HudScreen.snap(16, List.of(15, 20)));
        assertEquals(50, HudScreen.snap(50, List.of(15, 20, 90)));
        assertEquals(7.5, HudScreen.snap(7.5, List.of()));
    }

    @Test
    void findsTheGrid() {
        // Lines at 13, 33, 53 and so on, because the middle is at 213.
        assertEquals(List.of(33, 23), HudScreen.onGrid(31, 30, 213, 20));
        assertEquals(List.of(13, 3), HudScreen.onGrid(6, 30, 213, 20));
    }

    @Test
    void knowsTheSchemes() {
        for (String name : Scheme.NAMES) assertEquals(name.toUpperCase(java.util.Locale.ROOT), Scheme.named(name).name());
        assertEquals(Scheme.LIGHT, Scheme.named("normal"));
    }
}
