package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Your fastest kill of every boss. */
final class KillTimes implements TextList {
    private static final String KEY = "kill_times";
    /** Below this, the start of the fight was not seen. */
    static final long LEAST = 1000;

    private final Map<String, Long> best = load(Eclipse.CONFIG.get(KEY, ""));

    /** A word for the end of the tile: the best time, or that this was it. */
    String add(String boss, long took) {
        Long before = best.get(boss);
        if (before != null && before <= took) return "best " + SlayerTimer.time(before);
        best.put(boss, took);
        save();
        return before == null ? "" : "new best";
    }

    @Override
    public List<String> phrases() {
        return best.entrySet().stream().map(entry -> entry.getKey() + ", " + SlayerTimer.time(entry.getValue())).toList();
    }

    /** Only fights add times. */
    @Override
    public boolean canAdd() {
        return false;
    }

    @Override
    public boolean add(String text) {
        return false;
    }

    @Override
    public void remove(String line) {
        best.remove(line.substring(0, line.lastIndexOf(", ")));
        save();
    }

    private void save() {
        Eclipse.CONFIG.set(KEY, best.entrySet().stream().map(entry -> entry.getValue() + " " + entry.getKey()).collect(Collectors.joining("\n")));
        Eclipse.CONFIG.save();
    }

    /** One boss per line. Lines someone broke by hand are left out. */
    static Map<String, Long> load(String saved) {
        Map<String, Long> times = new TreeMap<>();
        saved.lines().filter(line -> line.matches("\\d{1,12} .+")).forEach(line -> times.put(line.substring(line.indexOf(' ') + 1), Long.parseLong(line.substring(0, line.indexOf(' ')))));
        times.values().removeIf(took -> took < LEAST);
        return times;
    }
}
