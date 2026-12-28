package dev.eclipse.live;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** One hiccup does not switch a module off: it rests for a moment and gets two more tries. */
final class Retries {
    private static final int TRIES = 3;
    private static final long REST = 5_000;

    private final Map<String, Integer> errors = new HashMap<>();
    private final Map<String, Long> resting = new HashMap<>();
    final Set<String> stopped;

    Retries(Set<String> stopped) {
        this.stopped = stopped;
    }

    boolean works(String module, long now) {
        if (errors.isEmpty()) return true;
        if (stopped.contains(module)) return false;
        Long until = resting.get(module);
        return until == null || now >= until;
    }

    /** Whether that was once too often. */
    boolean failed(String module, long now) {
        resting.put(module, now + REST);
        return errors.merge(module, 1, Integer::sum) >= TRIES && stopped.add(module);
    }
}
