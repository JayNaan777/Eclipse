package dev.eclipse.live;

import java.util.ArrayDeque;

/** How long something lives on when its health goes on falling as it did in the last seconds. */
final class Pace {
    /** How far back it looks, and how long it has to look at least. */
    private static final long WINDOW = 15_000;
    private static final long LEAST = 4000;
    /** Health and when it was that much, the oldest first. */
    private final ArrayDeque<double[]> fall = new ArrayDeque<>();

    void clear() {
        fall.clear();
    }

    void add(double health, long now) {
        if (fall.isEmpty() || now - fall.getLast()[0] >= 1000) fall.add(new double[] {now, health});
        while (now - fall.getFirst()[0] > WINDOW) fall.removeFirst();
    }

    /** ", 0:48 to go", or nothing when that is not known. */
    String left(double health, long now) {
        if (fall.isEmpty()) return "";
        double took = now - fall.getFirst()[0];
        double hit = fall.getFirst()[1] - health;
        long seconds = took < LEAST || hit <= 0 ? 0 : Math.round(health * took / hit / 1000);
        return seconds == 0 || seconds >= 3600 ? "" : ", %d:%02d to go".formatted(seconds / 60, seconds % 60);
    }
}
