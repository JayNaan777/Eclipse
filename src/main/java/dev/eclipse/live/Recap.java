package dev.eclipse.live;

import dev.eclipse.Eclipse;
import dev.eclipse.live.Trackers.Kind;
import dev.eclipse.live.Trackers.Stats;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/** What you did since the game started. */
final class Recap {
    private static final String START = "recap.start";
    private static final String PURSE = "recap.purse";

    private final long start = ManagementFactory.getRuntimeMXBean().getStartTime();
    private int ticks;

    /** Remembers the first purse of this start of the game. It is saved, because a live update must not begin again. */
    void tick() {
        if (ticks++ % 20 != 0 || isKnown()) return;
        double purse = Text.amount(Widget.INFO.purse());
        if (purse < 0) return;
        Eclipse.CONFIG.set(START, String.valueOf(start));
        Eclipse.CONFIG.set(PURSE, String.valueOf(Math.round(purse)));
        Settings.save();
    }

    private boolean isKnown() {
        return Eclipse.CONFIG.get(START, "").equals(String.valueOf(start));
    }

    /** The profit is that of all rows. The purse is empty while it is not known. */
    record Card(String played, double profit, String purse, List<Row> rows, List<String> drops) {}

    record Row(String name, String about, double profit) {}

    Card card(DropLog drops) {
        return card(System.currentTimeMillis() - start, isKnown() ? Text.amount(Eclipse.CONFIG.get(PURSE, "")) : -1, Text.amount(Widget.INFO.purse()), Widget.TRACKERS.since(start), drops.since(start), Trackers::price);
    }

    /** A purse is less than 0 while it is not known. */
    static Card card(long played, double before, double now, Map<Kind, List<Stats>> done, List<String> drops, ToDoubleFunction<String> price) {
        List<Row> rows = new ArrayList<>();
        done.forEach((kind, parts) -> {
            Stats stats = sum(parts);
            if (stats.isEmpty()) return;
            double profit = stats.profit(price);
            String hourly = stats.hourly(profit);
            String kills = kind == Kind.MINING || stats.kills == 0 ? "" : "%,d ".formatted(stats.kills) + kind.counted(stats.kills);
            rows.add(new Row(kind.label, kills + (kills.isEmpty() || hourly.isEmpty() ? "" : ", ") + hourly, profit));
        });
        rows.sort(Comparator.comparingDouble(row -> -row.profit));
        return new Card(SkillXp.time(played / 3_600_000.0), rows.stream().mapToDouble(Row::profit).sum(), before >= 0 && now >= 0 ? Trackers.signed(now - before) : "", rows, drops);
    }

    /** One of each reset, together. */
    private static Stats sum(List<Stats> parts) {
        Stats all = new Stats();
        for (Stats part : parts) {
            all.kills += part.kills;
            all.fees += part.fees;
            all.active += part.active;
            part.drops.forEach((item, count) -> all.drops.merge(item, count, Long::sum));
            part.costs.forEach((item, count) -> all.costs.merge(item, count, Long::sum));
        }
        return all;
    }
}
