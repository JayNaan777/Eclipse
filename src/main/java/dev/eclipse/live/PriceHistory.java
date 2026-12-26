package dev.eclipse.live;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.loader.api.FabricLoader;

/** The lowest price of every item on each of the last days you looked at the market. */
final class PriceHistory {
    private static final int DAYS = 7;
    /** Percent. */
    private static final int MOVED = 5;
    private static final int MOST = 50;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
    private static final Gson GSON = new Gson();

    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("eclipse-price-history.json");
    private final Map<String, TreeMap<Long, Double>> items = load();

    /** Whether that changed anything. */
    boolean add(String item, double price, long day) {
        return !item.isEmpty() && add(items.computeIfAbsent(item, name -> new TreeMap<>()), price, day);
    }

    static boolean add(TreeMap<Long, Double> days, double price, long day) {
        Double before = days.get(day);
        if (before != null && before <= price) return false;
        days.put(day, price);
        while (days.size() > DAYS) days.pollFirstEntry();
        return true;
    }

    /** What changed since the last day before today, the biggest change first. */
    List<String> movers(long today) {
        return movers(items, today);
    }

    static List<String> movers(Map<String, TreeMap<Long, Double>> items, long today) {
        record Move(String text, double times) {}
        List<Move> moves = new ArrayList<>();
        items.forEach((item, days) -> {
            Double now = days.get(today);
            var before = days.lowerEntry(today);
            if (now == null || before == null) return;
            double change = now / before.getValue();
            long percent = Math.round(100 * (change - 1));
            // Twice as much is as big a change as half as much.
            if (Math.abs(percent) >= MOVED) moves.add(new Move(item + ": " + DamageNumbers.compact(Math.round(before.getValue())) + " > " + DamageNumbers.compact(Math.round(now)) + " (%+d%%)".formatted(percent), Math.max(change, 1 / change)));
        });
        return moves.stream().sorted(Comparator.comparingDouble(move -> -move.times)).limit(MOST).map(Move::text).toList();
    }

    /** One line per day, the newest first, each with its change from the day before. */
    List<String> lines(String item) {
        return lines(items.getOrDefault(item, new TreeMap<>()));
    }

    static List<String> lines(TreeMap<Long, Double> days) {
        List<String> lines = new ArrayList<>();
        days.descendingMap().forEach((day, price) -> {
            var older = days.lowerEntry(day);
            long percent = older == null ? 0 : Math.round(100 * (price / older.getValue() - 1));
            lines.add(DAY.format(LocalDate.ofEpochDay(day)) + "  " + DamageNumbers.compact(Math.round(price)) + (percent == 0 ? "" : " (%+d%%)".formatted(percent)));
        });
        return lines;
    }

    void save() {
        try {
            Files.writeString(file, GSON.toJson(items));
        } catch (IOException e) {
            Eclipse.LOG.error("Could not save the price history", e);
        }
    }

    private Map<String, TreeMap<Long, Double>> load() {
        try {
            if (Files.exists(file)) return parse(Files.readString(file));
        } catch (IOException | JsonParseException e) {
            Eclipse.LOG.error("Could not read the price history, it fills again as you open the market", e);
        }
        return new HashMap<>();
    }

    static Map<String, TreeMap<Long, Double>> parse(String json) {
        Map<String, TreeMap<Long, Double>> read = GSON.fromJson(json, new TypeToken<HashMap<String, TreeMap<Long, Double>>>() {});
        if (read == null || read.values().stream().anyMatch(days -> days == null || days.containsValue(null) || days.values().stream().anyMatch(price -> !(price > 0)))) throw new JsonParseException("incomplete price history");
        return read;
    }
}
