package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParseException;
import java.util.List;
import org.junit.jupiter.api.Test;

final class LearnedDropsTest {
    @Test
    void readsDropPages() {
        assertEquals("Crypt Ghoul", LearnedDrops.mob("Bestiary ➜ Crypt Ghoul Drops"));
        assertEquals("Revenant Horror", LearnedDrops.mob("Revenant Horror Drops"));
        assertEquals("", LearnedDrops.mob("Bestiary ➜ The Crypts"));
        assertEquals("0.5%", LearnedDrops.chance(List.of("RARE", "Drop Chance: 0.5%")));
        assertEquals("", LearnedDrops.chance(List.of("RARE")));
        assertThrows(JsonParseException.class, () -> LearnedDrops.parse("{\"a\":null}"));
    }

    @Test
    void breaksButtonsIntoRows() {
        assertEquals(List.of(), InventoryButtons.rows(List.of(), 100));
        // 40 + 3 + 40 fits, another 40 does not.
        assertEquals(List.of(2, 1), InventoryButtons.rows(List.of(40, 40, 40), 90));
        assertEquals(List.of(1, 1), InventoryButtons.rows(List.of(200, 40), 90));
    }

    @Test
    void knowsTheAfkMenu() {
        assertTrue(AfkRewards.isMenu("AFK Rewards · 14:57"));
        assertFalse(AfkRewards.isMenu("Chest"));
    }
}
