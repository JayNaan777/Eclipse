package dev.eclipse.live;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.eclipse.Eclipse;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;

/** Your networth on DragSim's site, the last one of each day you played. */
final class NetworthDays {
    private static final long EVERY = 30 * 60_000;
    private static final int DAYS = 60;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private long next = Long.MIN_VALUE;

    void tick(Minecraft mc, long now) {
        if (now < next || !Eclipse.CONFIG.on("networth_days", true) || !Market.isDragSim(mc)) return;
        next = now + EVERY;
        Market.get("networth/" + mc.getUser().getName() + "?mode=main").thenApply(NetworthDays::total).whenComplete((total, error) -> mc.execute(() -> {
            if (error != null) Eclipse.LOG.warn("Could not ask for your networth: {}", Market.why(error));
            else if (total > 0) {
                Eclipse.CONFIG.set(key(mc), add(saved(mc), LocalDate.now().toEpochDay(), total));
                Eclipse.CONFIG.save();
            }
        }));
    }

    /** Or 0 when the site does not tell. */
    static double total(String json) {
        JsonObject all = JsonParser.parseString(json).getAsJsonObject();
        return all.has("hidden") && all.get("hidden").getAsBoolean() ? 0 : Market.number(all, "total");
    }

    /** One for each account. */
    private static String key(Minecraft mc) {
        return "networth_days." + mc.getUser().getName();
    }

    static String saved(Minecraft mc) {
        return Eclipse.CONFIG.get(key(mc), "");
    }

    /** Saved as one "day=coins" per line. */
    static String add(String saved, long day, double total) {
        TreeMap<Long, Long> days = read(saved);
        days.put(day, Math.round(total));
        while (days.size() > DAYS) days.pollFirstEntry();
        return days.entrySet().stream().map(each -> each.getKey() + "=" + each.getValue()).collect(Collectors.joining("\n"));
    }

    private static TreeMap<Long, Long> read(String saved) {
        TreeMap<Long, Long> days = new TreeMap<>();
        saved.lines().filter(line -> line.matches("\\d{1,6}=\\d{1,18}")).map(line -> line.split("=")).forEach(line -> days.put(Long.parseLong(line[0]), Long.parseLong(line[1])));
        return days;
    }

    /** The newest day first, each with its change from the one before. */
    static List<String> lines(String saved) {
        TreeMap<Long, Long> days = read(saved);
        List<String> lines = new ArrayList<>();
        days.descendingMap().forEach((day, total) -> {
            var before = days.lowerEntry(day);
            lines.add(DAY.format(LocalDate.ofEpochDay(day)) + ": " + DamageNumbers.compact(total) + (before == null ? "" : ", " + Profit.signed(total - before.getValue())));
        });
        return lines;
    }
}
