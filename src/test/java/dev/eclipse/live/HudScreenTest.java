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
}
