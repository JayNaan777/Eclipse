package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.eclipse.live.Recipes.Recipe;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class SlotBindsTest {
    @Test
    void readsBinds() {
        assertEquals(Map.of(12, 3, 35, 8), SlotBinds.parse("12>3\n35>8\n3>4\n40>1\n12>9\nbroken"));
    }

    @Test
    void takesTheBestLook() {
        assertEquals("heroic hyperion", Looks.fits("§6Heroic Hyperion ✪✪", List.of("hyperion", "heroic hyperion", "terminator")));
        assertEquals(null, Looks.fits("Aspect of the End", List.of("hyperion")));
    }

    @Test
    void followsAScythe() {
        ScytheBeam beam = new ScytheBeam();
        beam.add(new ScytheBeam.Look(1, new Vec3(0, 60, 0), new Vec3(1, 0, 0), 0));
        // Beside it, behind it and out of reach.
        for (Vec3 other : List.of(new Vec3(10, 63, 0), new Vec3(-5, 60, 0), new Vec3(90, 60, 0))) assertFalse(beam.take(other, 0));
        assertTrue(beam.take(new Vec3(1, 60, 0), 0));
        assertEquals(0, beam.beams.size());
        for (int x = 5; x < 30; x += 5) assertTrue(beam.take(new Vec3(x, 60.5, 0), x));
        assertEquals(1, beam.beams.size());
        assertEquals(25, beam.beams.getFirst().far, 1e-9);
        // Ten shots a second whose trail starts further away keep the line, however long you shoot.
        for (int now = 100; now < 6000; now += 100) {
            for (int x = 8; x < 25; x += 4) assertTrue(beam.take(new Vec3(x, 60, 0), now));
            assertEquals(now, beam.beams.getFirst().at);
        }
        beam.add(new ScytheBeam.Look(1, new Vec3(0, 60, 0), new Vec3(0, 0, 1), 0));
        assertTrue(beam.take(new Vec3(0, 60, 12), 40));
        assertEquals(2, beam.beams.size());
        // Your own is one line that goes where you look.
        beam.shoot(new ScytheBeam.Look(2, new Vec3(0, 60, 0), new Vec3(1, 0, 0), 0), 30, 0);
        beam.shoot(new ScytheBeam.Look(2, new Vec3(0, 60, 0), new Vec3(0, 0, 1), 100), 20, 100);
        assertEquals(3, beam.beams.size());
        assertEquals(20, beam.beams.getLast().far);
    }

    @Test
    void knowsWhereAfkIs() {
        assertTrue(AutoAfk.inVillage("Village"));
        assertTrue(AutoAfk.inVillage(""));
        assertFalse(AutoAfk.inVillage("Crypts"));
        assertTrue(AutoAfk.isMenu("AFK Rewards ➜ 14:00"));
        assertEquals(160_000, Reconnect.wait(12));
    }

    @Test
    void knowsSlayerQuests() {
        assertEquals(4, QuestSwap.tier("Voidgloom Seraph IV"));
        assertEquals(0, QuestSwap.tier("Close"));
        assertEquals("slayer enderman 4", QuestSwap.command("Slayer Voidgloom Seraph IV", 4));
        assertEquals("slayer 5", QuestSwap.command("Revenant Horror V", 5));
        assertEquals("", QuestSwap.command("Something else V", 5));
    }

    @Test
    void readsShieldHits() {
        assertEquals("5M/10M, 30 Hits", SlayerBoss.health("Voidgloom Seraph IV 5M/10M❤ 30 Hits"));
        assertEquals("5M/10M", SlayerBoss.health("Voidgloom Seraph IV 5M/10M❤"));
    }

    @Test
    void findsWhatAnItemIsUsedIn() {
        var known = Map.of("block", new Recipe(1, Map.of("ingot", 9L)), "axe", new Recipe(1, Map.of("ingot", 3L, "stick", 2L)), "chest", new Recipe(1, Map.of("plank", 8L)));
        assertEquals(List.of("axe", "block"), Recipes.uses("ingot", known));
    }

    @Test
    void readsBuffs() {
        ServerInfo info = new ServerInfo();
        info.sidebar(List.of("Carrot Buff: 12m 3s", "Booster: None"));
        info.tab(Stream.of("Alex"));
        assertEquals("12m 3s", info.carrot());
        assertEquals("", info.booster());
        info.sidebar(List.of("Booster: Coin Booster"));
        info.tab(Stream.of("Alex"));
        assertEquals("Coin Booster", info.booster());
        info.tab(Stream.of("✦ Coin Booster 1h 20m"));
        assertEquals("Coin Booster 1h 20m", info.booster());
    }
}
