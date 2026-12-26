package dev.eclipse.live;

import java.util.HashSet;
import java.util.Set;

/** Adds up the damage numbers near you, from the first hit of a fight to the last. */
final class Dps {
    /** This long without a hit ends a fight. */
    private static final long PAUSE = 5_000;
    private static final long SHOWN_FOR = 30_000;

    /** Names of numbers can change while they float, so each counts once. */
    private final Set<Integer> counted = new HashSet<>();
    private long sum;
    private long best;
    private long start;
    private long last;

    // shortcut: a number does not tell who hit, so it includes players fighting next to you
    void hit(int id, long damage, long now) {
        if (best == 0 || now - last > PAUSE) {
            counted.clear();
            sum = 0;
            best = 0;
            start = now;
        }
        if (!counted.add(id)) return;
        sum += damage;
        best = Math.max(best, damage);
        last = now;
    }

    String text(long now) {
        if (best == 0 || now - last > SHOWN_FOR) return "";
        // One hit is not a second long.
        return DamageNumbers.compact(sum * 1000 / Math.max(1000, last - start)) + "/s, best " + DamageNumbers.compact(best);
    }
}
