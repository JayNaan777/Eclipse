package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

final class SlayerLevelsTest {
    @Test
    void countsTheBossesLeft() {
        var first = SlayerLevels.after("   Enderman Slayer LVL 7 - Next LVL in 15,500 XP!", null);
        assertEquals("", SlayerLevels.text(first));
        var second = SlayerLevels.after("Enderman Slayer LVL 7 - Next LVL in 15,000 XP!", first);
        assertEquals("30 more bosses like this to Enderman Slayer LVL 8", SlayerLevels.text(second));
        // The step to a new level says nothing, so the last one counts on.
        var third = SlayerLevels.after("Enderman Slayer LVL 8 - Next LVL in 500 XP!", SlayerLevels.read("Enderman", "7 100 500"));
        assertEquals("1 more boss like this to Enderman Slayer LVL 9", SlayerLevels.text(third));
        assertNull(SlayerLevels.after("Enderman Slayer LVL 9 - LVL MAXED OUT!", second));
        assertNull(SlayerLevels.read("Enderman", ""));
    }
}
