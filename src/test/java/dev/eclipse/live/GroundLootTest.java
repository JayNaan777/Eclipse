package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class GroundLootTest {
    @Test
    void marksWhatIsWorthIt() {
        assertTrue(GroundLoot.marks(100_000, 0, 100_000));
        assertFalse(GroundLoot.marks(99_999, Rarity.LEGENDARY.colour, 100_000));
        assertTrue(GroundLoot.marks(-1, Rarity.EPIC.colour, 100_000));
        assertFalse(GroundLoot.marks(-1, Rarity.RARE.colour, 100_000));
        assertFalse(GroundLoot.marks(-1, 0, 100_000));
    }
}
