package dev.eclipse.live;

import dev.eclipse.Eclipse;
import dev.eclipse.live.Trackers.Kind;
import dev.eclipse.live.Trackers.Stats;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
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

    PhraseScreen screen(DropLog drops) {
        return new PhraseScreen("Since the game started", "", new Finds(() -> lines(System.currentTimeMillis() - start, isKnown() ? Text.amount(Eclipse.CONFIG.get(PURSE, "")) : -1, Text.amount(Widget.INFO.purse()),
            Widget.TRACKERS.since(start), drops.since(start), Trackers::price), null));
    }

    /** A purse is less than 0 while it is not known. */
    static List<String> lines(long played, double before, double now, Map<Kind, List<Stats>> done, List<String> drops, ToDoubleFunction<String> price) {
        List<String> lines = new ArrayList<>();
        lines.add("§6Played §f" + SkillXp.time(played / 3_600_000.0));
        if (before >= 0 && now >= 0) lines.add("§6Purse " + coins(now - before) + "§7, now " + DamageNumbers.compact(Math.round(now)));
        Map<Kind, Stats> all = new EnumMap<>(Kind.class);
        done.forEach((kind, parts) -> all.put(kind, sum(parts)));
        all.values().removeIf(Stats::isEmpty);
        if (all.size() > 1) lines.add("§6Profit " + coins(all.values().stream().mapToDouble(stats -> stats.profit(price)).sum()) + "§7 from all of these:");
        all.entrySet().stream().sorted(Comparator.comparingDouble(each -> -each.getValue().profit(price))).forEach(each -> {
            Stats stats = each.getValue();
            double profit = stats.profit(price);
            String hourly = stats.hourly(profit);
            lines.add("§f" + each.getKey().label + " " + coins(profit) + (each.getKey() == Kind.MINING || stats.kills == 0 ? "" : "§7, %,d ".formatted(stats.kills) + each.getKey().counted(stats.kills)) + (hourly.isEmpty() ? "" : "§7, " + hourly));
        });
        lines.add(drops.isEmpty() ? "§6No rare drops yet" : "§6Rare drops: §f" + drops.size());
        drops.forEach(drop -> lines.add("§f" + drop));
        return lines;
    }

    private static String coins(double coins) {
        return (coins < 0 ? "§c" : "§a") + Trackers.signed(coins);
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
