package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class CompareTest {
    @Test
    void listsWhatChanges() {
        var now = Compare.stats(List.of("Health: +1,200 (+30)", "Crit Damage: +50%", "Speed: +5", "Defense: +10", "Stored: 5/10", "Ability: Blink"));
        var other = Compare.stats(List.of("Health: +1,250.5", "Crit Damage: +40%", "Strength: +20", "Speed: +5", "Defense: -10"));
        assertEquals(List.of("+50.5 Health", "-10% Crit Damage", "+20 Strength", "-20 Defense"), Compare.changes(now, other));
        assertEquals(List.of(), Compare.changes(now, now));
    }

    @Test
    void opensTasksAgainTheNextDay() {
        List<String> done = List.of("2026-12-26", "visit the hub");
        assertEquals(List.of("visit the hub"), Checklist.today(done, "2026-12-26"));
        assertEquals(List.of(), Checklist.today(done, "2026-12-27"));
        assertEquals(List.of(), Checklist.today(List.of(), "2026-12-27"));
    }
}
