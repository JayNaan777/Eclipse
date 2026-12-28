package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class OverpriceGuardTest {
    @Test
    void onlyFarAboveTheUsualPrice() {
        assertEquals(3, OverpriceGuard.times(300, 100, 100));
        assertEquals(2, OverpriceGuard.times(200, 100, 100));
        assertEquals(0, OverpriceGuard.times(199, 100, 100));
        assertEquals(0, OverpriceGuard.times(300, -1, 100));
        assertEquals(0, OverpriceGuard.times(-1, 100, 100));
    }
}
