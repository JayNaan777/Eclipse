package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

final class SlayerTimerTest {
    private final SlayerTimer timer = new SlayerTimer();

    @Test
    void timesAWholeQuest() {
        assertEquals("-", timer.update("", 100_000));
        timer.update("slayer quest", 100_000);
        assertEquals("Spawning 1:05.2", timer.update("slayer quest", 165_200));
        timer.update("slayer quest\nslay the boss!", 170_000);
        assertEquals("Boss 0:12.3", timer.update("slayer quest\nslay the boss!", 182_300));
        String done = "Slain 0:20.0, spawn 1:10.0";
        assertEquals(done, timer.update("slayer quest\nboss slain!", 190_000));
        assertEquals(done, timer.update("", 900_000));
        assertEquals("Spawning 0:00.0", timer.update("slayer quest", 900_000));
    }

    @Test
    void survivesABlinkButNotAFailedQuest() {
        timer.update("slay the boss!", 100_000);
        assertEquals("Boss 0:03.0", timer.update("", 103_000));
        assertEquals("Boss 0:04.0", timer.update("slay the boss!", 104_000));
        assertEquals("-", timer.update("", 110_000));
    }

    @Test
    void believesTheChat() {
        String quest = "crypts\nrevenant horror v";
        timer.update(quest, 100_000);
        timer.chat("Alex: SLAYER BOSS SPAWNING", 110_000);
        assertFalse(timer.fighting());
        timer.chat(" SLAYER BOSS SPAWNING", 110_000);
        // The sidebar names the quest the whole time.
        assertEquals("Boss 0:20.0", timer.update(quest, 130_000));
        timer.chat("NICE! SLAYER BOSS SLAIN!", 130_000);
        assertEquals("Slain 0:20.0, spawn 0:10.0", timer.update(quest, 131_000));
        assertEquals("Revenant Horror V", timer.takeKill());
        assertEquals("", timer.takeKill());
        assertEquals("Spawning 0:00.0", timer.update(quest, 136_000));
        timer.chat("SLAYER BOSS SPAWNING", 140_000);
        timer.chat("SLAYER QUEST FAILED!", 150_000);
        assertEquals("-", timer.update("", 150_000));
        assertEquals("", timer.takeKill());
    }

    @Test
    void knowsTheBosses() {
        assertEquals("Voidgloom Seraph IV", SlayerTimer.name("slayer quest\nvoidgloom seraph iv\nboss slain!"));
        assertEquals("Nihil, The Eclipsed One", SlayerTimer.name("nihil, the eclipsed one"));
        assertEquals("Endermauler", SlayerTimer.name(" endermauler\npurse: 5"));
        assertEquals("Sven Packmaster IV", SlayerTimer.name("2h 32m left\nsven packmaster iv\nxp: 947/3,300"));
        assertEquals("", SlayerTimer.name("slayer quest"));
    }

    @Test
    void ignoresColourCodesAndIcons() {
        assertEquals("slay the boss!", Text.clean("§eSlay the §c\uD83D\uDC7Eboss!"));
    }
}
