package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParseException;
import java.util.List;
import java.util.Map;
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
    void expectsDrops() {
        assertEquals(0.005, LearnedDrops.share("0.5%"), 1e-9);
        assertEquals(0.0005, LearnedDrops.share("1/2,000"), 1e-9);
        assertEquals(0.005, LearnedDrops.share("1 in 200"), 1e-9);
        assertEquals(-1, LearnedDrops.share("Guaranteed"));
        assertEquals(-1, LearnedDrops.share("0%"));
        assertEquals("1.7 expected in 340 kills at 0.5%", Trackers.expected(Trackers.Kind.ZEALOTS, 340, Map.of("Zealot", "0.5%")));
        assertEquals("", Trackers.expected(Trackers.Kind.ZEALOTS, 340, Map.of("Voidgloom Seraph", "0.5%")));
        assertEquals("", Trackers.expected(Trackers.Kind.REVENANT, 340, Map.of("Revenant Horror", "100%")));
        assertEquals("1.0 expected in 20 kills at 5%", Trackers.expected(Trackers.Kind.DISTURBED, 20, Map.of("The Disturbed", "5%")));
    }

    @Test
    void suggestsWhatBeginsWithItFirst() {
        assertEquals(List.of("Zoom", "Fast zoom"), Suggestions.found(List.of("Fast zoom", "Aura", "Zoom"), "zo").toList());
        assertEquals(2, Suggestions.found(List.of("Aura", "Zoom"), "").count());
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
        assertTrue(AutoAfk.isMenu("AFK Rewards · 14:57"));
        assertFalse(AutoAfk.isMenu("Chest"));
    }
}
