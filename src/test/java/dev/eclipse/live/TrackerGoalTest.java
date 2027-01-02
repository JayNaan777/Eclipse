package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TrackerGoalTest {
    private static String line(double done, double wanted, String unit, long active) {
        return Text.uncoloured(new TrackerGoal.Goal("", done, wanted, unit).line(active));
    }

    @Test
    void tellsHowFarYouAre() {
        assertEquals("Goal 0/100 kills", line(0, 100, "kills", 600_000));
        assertEquals("Goal 25/100 kills", line(25, 100, "kills", 30_000));
        assertEquals("Goal 25/100 kills, 1h 30m left", line(25, 100, "kills", 1_800_000));
        assertEquals("Goal reached, 100 kills", line(120, 100, "kills", 1_800_000));
        assertEquals("Goal 500M/2B, 3h 0m left", line(5e8, 2e9, "", 3_600_000));
        assertEquals("Goal -5M/2B", line(-5e6, 2e9, "", 3_600_000));
    }
}
