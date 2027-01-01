package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.eclipse.live.Achievements.Medal;
import dev.eclipse.live.Trackers.Kind;
import dev.eclipse.live.Trackers.Stats;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class AchievementsTest {
    private final Map<Kind, Stats> stats = new EnumMap<>(Kind.class);
    private final Achievements.Source source = new Achievements.Source(kind -> stats.computeIfAbsent(kind, key -> new Stats()), key -> key.equals("rock.longest") ? 299_999 : 0, item -> item.equals("judgement core") ? 2e8 : 1000);

    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void countsWhatTheTrackersHave() {
        for (Medal medal : Medal.values()) if (medal != Medal.ROCK) assertEquals(0, medal.rank(medal.value(source)), medal.label);
        Stats seraph = source.stats().apply(Kind.VOIDGLOOM);
        seraph.kills = 250;
        seraph.active = 5 * 3_600_000L;
        seraph.drops.put("judgement core", 2L);
        seraph.drops.put("null ovoid", 40L);
        seraph.longest.put("judgement core", 199);
        source.stats().apply(Kind.ORION).drops.put("nebula dye", 1L);
        assertEquals(3, Medal.VOIDGLOOM.rank(Medal.VOIDGLOOM.value(source)));
        assertEquals(3, Medal.FOUND.value(source));
        assertEquals(1, Medal.DYES.value(source));
        assertEquals(2e8, Medal.JACKPOT.value(source));
        assertEquals(4e8 + 41_000, Medal.EARNED.value(source));
        assertEquals(1, Medal.PATIENCE.rank(Medal.PATIENCE.value(source)));
        assertEquals(1, Medal.HOURS.rank(Medal.HOURS.value(source)));
        // Nearly five minutes are four.
        assertEquals(4, Medal.ROCK.value(source));
        // All of them, one kind after the other.
        for (String item : List.of("rift goo", "gelatinous membrane", "crypt cache", "goop", "spicy wart", "training weights", "rift shard", "primordial ooze", "heart of the disturbed", "rift hourglass", "corrupted core", "the art of war", "implosion scroll", "necron's handle"))
            source.stats().apply(Kind.DISTURBED).drops.put(item, 1L);
        assertEquals(0, Medal.FULL.value(source));
        source.stats().apply(Kind.DISTURBED).drops.put("habanero pepper", 1L);
        assertEquals(1, Medal.FULL.value(source));
    }

    @Test
    void stepsGoUp() {
        for (Medal medal : Medal.values()) {
            assertEquals(Achievements.RANKS.size(), medal.steps.length, medal.label);
            for (int i = 1; i < medal.steps.length; i++) assertTrue(medal.steps[i] > medal.steps[i - 1], medal.label);
            assertEquals(5, medal.rank(medal.steps[4]));
        }
    }

    @Test
    void tellsWhatIsNew() {
        assertEquals("Gold medal: Zealous", Achievements.told(List.of("Gold medal: Zealous"), true));
        assertEquals("Gold medal: Zealous and 1 more", Achievements.told(List.of("Gold medal: Zealous", "Bronze medal: Jackpot"), false));
        assertEquals("You already have 2 achievements: /eclipse achievements", Achievements.told(List.of("Gold medal: Zealous", "Bronze medal: Jackpot"), true));
    }

    /** What a live update finds is the cover of the one before. */
    @Test
    void findsTheGameBehindACover() {
        HudElement game = (g, delta) -> {};
        assertSame(game, HudCover.real(game));
        HudElement cover = new HudCover(game, () -> true);
        assertTrue(cover instanceof Supplier<?>);
        assertSame(game, HudCover.real(cover));
    }
}
