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
        List<String> lines = Recap.lines(5_400_000, 20_000_000, 15_000_000, done, List.of("1 Jan 12:00  Null Atom, 2M"), item -> item.equals("null atom") ? 2_000_000 : 1_000_000);
        assertEquals(List.of("Played 1h 30m", "Purse -5M, now 15M", "Profit +9M from all of these:", "Zealots +5M, 100 kills", "Voidgloom +4M, 30 kills, +4M/h", "Rare drops: 1", "1 Jan 12:00  Null Atom, 2M"), lines.stream().map(Text::uncoloured).toList());
    }

    @Test
    void leavesOutWhatIsNotKnown() {
        assertEquals(List.of("Played 1m", "No rare drops yet"), Recap.lines(60_000, -1, 5, Map.of(), List.of(), item -> 1).stream().map(Text::uncoloured).toList());
    }
}
