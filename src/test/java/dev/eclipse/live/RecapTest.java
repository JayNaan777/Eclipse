package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.eclipse.live.Trackers.Kind;
import dev.eclipse.live.Trackers.Stats;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class RecapTest {
    private static Stats stats(int kills, long fees, long active, Map<String, Long> drops) {
        Stats stats = new Stats();
        stats.kills = kills;
        stats.fees = fees;
        stats.active = active;
        stats.drops.putAll(drops);
        return stats;
    }

    @Test
    void sumsUpWhatYouDid() {
        // Reset once in between, which must not lose the first part.
        Map<Kind, List<Stats>> done = Map.of(
            Kind.VOIDGLOOM, List.of(stats(10, 1_000_000, 1_800_000, Map.of("null atom", 1L)), stats(20, 1_000_000, 1_800_000, Map.of("null atom", 2L))),
            Kind.ZEALOTS, List.of(stats(100, 0, 0, Map.of("summoning eye", 5L))),
            Kind.DRAGONS, List.of(new Stats()));
        Recap.Card card = Recap.card(5_400_000, 20_000_000, 15_000_000, done, List.of("1 Jan 12:00  Null Atom, 2M"), item -> item.equals("null atom") ? 2_000_000 : 1_000_000);
        assertEquals(new Recap.Card("1h 30m", 9_000_000, "-5M", List.of(new Recap.Row("Zealots", "100 kills", 5_000_000), new Recap.Row("Voidgloom", "30 kills, +4M/h", 4_000_000)), List.of("1 Jan 12:00  Null Atom, 2M")), card);
    }

    @Test
    void leavesOutWhatIsNotKnown() {
        assertEquals(new Recap.Card("1m", 0, "", List.of(), List.of()), Recap.card(60_000, -1, 5, Map.of(), List.of(), item -> 1));
    }
}
