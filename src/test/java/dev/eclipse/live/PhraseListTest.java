package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class PhraseListTest {
    @Test
    void findsPhrases() {
        PhraseList list = new PhraseList("", List.of("not enough MANA", "[Sale]"));
        assertTrue(list.in("§cNot enough §lmana! x3"));
        assertTrue(list.in("Steve: [sale] cheap swords"));
        assertFalse(list.in("Steve: sale over"));
        assertFalse(list.in(""));
    }

    @Test
    void neverMatchesEverything() {
        PhraseList list = new PhraseList("", List.of("", "  ", "❤", "§a"));
        assertEquals(List.of(), list.phrases());
        assertFalse(list.in("Alex: hi"));
    }
}
