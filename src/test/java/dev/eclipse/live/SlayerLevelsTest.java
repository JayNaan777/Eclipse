package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

final class SlayerLevelsTest {
    @Test
    void countsTheBossesLeft() {
        var first = SlayerLevels.after("   Enderman Slayer LVL 7 - Next LVL in 15,500 XP!", null);
        assertEquals("", SlayerLevels.text(first, 0));
        var second = SlayerLevels.after("Enderman Slayer LVL 7 - Next LVL in 15,000 XP!", first);
        assertEquals("30 more bosses like this to Enderman Slayer LVL 8", SlayerLevels.text(second, 0));
        // The step to a new level says nothing, so the last one counts on.
        var third = SlayerLevels.after("Enderman Slayer LVL 8 - Next LVL in 500 XP!", SlayerLevels.read("Enderman", "7 100 500"));
        assertEquals("1 more boss like this to Enderman Slayer LVL 9", SlayerLevels.text(third, 0));
        assertNull(SlayerLevels.after("Enderman Slayer LVL 9 - LVL MAXED OUT!", second));
        assertNull(SlayerLevels.read("Enderman", ""));
    }

    @Test
    void tellsHowLongItTakes() {
        var speed = SlayerLevels.after(new SlayerLevels.Speed("", 0, 0), "Wolf", 5_000);
        assertEquals(0, speed.each());
        speed = SlayerLevels.after(speed, "Wolf", 125_000);
        assertEquals("30 more bosses like this to Wolf Slayer LVL 8, about " + SkillXp.time(1), SlayerLevels.text(new SlayerLevels.State("Wolf", 7, 15_000, 500), speed.each()));
        // A faster one counts a quarter, and a break not at all.
        speed = SlayerLevels.after(speed, "Wolf", 165_000);
        assertEquals(100_000, speed.each());
        assertEquals(100_000, SlayerLevels.after(speed, "Wolf", 9_000_000).each());
        assertEquals(0, SlayerLevels.after(speed, "Enderman", 200_000).each());
    }
}
