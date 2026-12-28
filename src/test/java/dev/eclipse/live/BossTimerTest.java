package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class BossTimerTest {
    private final BossTimer timer = new BossTimer(new PhraseList("", List.of("magma lord")), (boss, took) -> "best of " + boss);

    @Test
    void timesAFight() {
        assertEquals("-", timer.update("", 0, 1_000));
        for (long now = 10_000; now < 102_400; now += 50) timer.update("Superior Dragon", 1, now);
        assertEquals("Superior Dragon 1:32.4, 46%", timer.update("Superior Dragon", 0.455f, 102_400));
        // A short gap neither ends nor restarts the fight.
        assertEquals("Superior Dragon 1:32.4", timer.update("", 0, 104_000));
        assertEquals("Superior Dragon 1:35.0, 40%", timer.update("Superior Dragon", 0.4f, 105_000));
        assertEquals("Superior Dragon 1:35.0, 1:05 ago", timer.update("", 0, 170_000));
        assertEquals("Superior Dragon 0:00.0, 100%", timer.update("Superior Dragon", 1, 171_000));
        assertEquals("Wither 0:00.0, 60%", timer.update("Wither", 0.6f, 171_050));
        assertEquals("Wither 0:00.1, 1%", timer.update("Wither", 0.001f, 171_150));
    }

    @Test
    void readsBossNames() {
        assertEquals("Superior Dragon", timer.name("§c☬ Superior Dragon §a12.5M§7/§a15M❤"));
        assertEquals("Ender Dragon", timer.name("Ender Dragon"));
        assertEquals("Endstone Protector", timer.name("[Lv100] Endstone Protector (3/4)"));
        assertEquals("Magma Lord", timer.name("§4Magma Lord 5M/9M"));
        assertEquals("", timer.name("Objective: talk to the NPC"));
    }
}
