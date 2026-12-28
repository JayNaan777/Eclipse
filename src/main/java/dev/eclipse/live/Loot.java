package dev.eclipse.live;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/** Everything you picked up since it was switched on, and what that is worth. */
final class Loot implements TextList {
    /** Before this, a single drop would look like a fortune per hour. */
    private static final long RATE_AFTER = 60_000;

    /** The price of one item, or less than 0 when unknown. */
    private final ToDoubleFunction<String> price;
    private final Map<String, Integer> items = new HashMap<>();
    private long since = -1;

    Loot(ToDoubleFunction<String> price) {
        this.price = price;
    }

    void restart() {
        items.clear();
        since = -1;
    }

    void add(String item, int count) {
        items.merge(item, count, Integer::sum);
    }

    String text(long now) {
        if (items.isEmpty()) return "";
        if (since < 0) since = now;
        double worth = items.keySet().stream().mapToDouble(this::worth).sum();
        int count = items.values().stream().mapToInt(Integer::intValue).sum();
        return count + " items" + (worth == 0 ? "" : ", " + DamageNumbers.compact(Math.round(worth))
            + (now - since < RATE_AFTER ? "" : ", " + DamageNumbers.compact(Math.round(worth * 3_600_000 / (now - since))) + "/h"));
    }

    private double worth(String item) {
        return Math.max(0, price.applyAsDouble(item)) * items.get(item);
    }

    /** The most valuable first. */
    @Override
    public List<String> phrases() {
        return items.keySet().stream().sorted(Comparator.comparingDouble(this::worth).reversed().thenComparing(Comparator.naturalOrder())).map(this::line).toList();
    }

    private String line(String item) {
        return items.get(item) + "x " + item + (worth(item) == 0 ? "" : ", " + DamageNumbers.compact(Math.round(worth(item))));
    }

    /** Only pickups add items. */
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
        items.keySet().removeIf(item -> line(item).equals(line));
    }
}
