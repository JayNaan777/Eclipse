package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class SuppliesTest {
    @Test
    void readsWhatIsLeft() {
        assertEquals(4_800_000, Supplies.left("Coin Booster 1h 20m"));
        assertEquals(270_000_000, Supplies.left("Coin Booster 3d 3h"));
        assertEquals(59_000, Supplies.left("59s"));
        assertEquals(-1, Supplies.left("Active"));
        assertEquals(-1, Supplies.left(""));
    }
}
