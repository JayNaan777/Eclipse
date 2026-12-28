package dev.eclipse.live;

import java.util.ArrayDeque;

/** Counts how often a mouse button went down in the last second. */
final class Clicks {
    private final ArrayDeque<Long> times = new ArrayDeque<>();
    private boolean down;

    /** Call it every frame, because a click can be shorter than a tick. */
    void look(boolean pressed, long now) {
        if (pressed && !down) times.add(now);
        down = pressed;
    }

    int count(long now) {
        while (!times.isEmpty() && times.peek() <= now - 1000) times.remove();
        return times.size();
    }
}
