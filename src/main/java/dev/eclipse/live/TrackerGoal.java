package dev.eclipse.live;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** What you want to reach with a profit tracker in this session: so many kills, or so many coins. */
final class TrackerGoal {
    private static final int EVERY = 10;
    private static final long SOON = 60_000;

    private final ChatAlerts alerts;
    private final Set<String> reached = new HashSet<>();
    private int ticks;

    TrackerGoal(ChatAlerts alerts) {
        this.alerts = alerts;
    }

    record Goal(String key, double done, double wanted, String unit) {
        boolean isReached() {
            return done >= wanted;
        }

        private String amount(double of) {
            return unit.isEmpty() ? Market.coins(of) : "%,d".formatted(Math.round(of));
        }

        /** "Goal 62/100 kills, 1h 12m left". The time is not worth much in the first minute. */
        String line(long active) {
            String all = amount(wanted) + (unit.isEmpty() ? "" : " " + unit);
            if (isReached()) return "§aGoal reached, " + all;
            return "§7Goal §f" + (done < 0 ? "-" : "") + amount(Math.abs(done)) + "/" + all + (done <= 0 || active < SOON ? "" : "§7, " + SkillXp.time(active * (wanted - done) / done / 3_600_000) + " left");
        }
    }

    static List<MenuScreen.Option> options(Trackers.Kind kind) {
        List<MenuScreen.Option> options = new ArrayList<>();
        if (kind != Trackers.Kind.MINING) options.add(new MenuScreen.Option("Goal: " + kind.counted(2) + ", 0 for none", kind.key() + ".goal_kills", "", "0", new Range(0, 1000, 5)));
        options.add(new MenuScreen.Option("Goal: profit, 0 for none", kind.key() + ".goal_profit", "M", "0", new Range(0, 10_000, 50)));
        return options;
    }

    private static List<Goal> of(Trackers.Kind kind, Trackers.Stats stats, ToDoubleFunction<String> price) {
        List<Goal> goals = new ArrayList<>();
        float kills = kind == Trackers.Kind.MINING ? 0 : Settings.number(kind.key() + ".goal_kills", 0);
        float profit = Settings.number(kind.key() + ".goal_profit", 0);
        if (kills > 0) goals.add(new Goal(kind + " kills " + kills, stats.kills, kills, kind.counted(Math.round(kills))));
        if (profit > 0) goals.add(new Goal(kind + " profit " + profit, stats.profit(price), profit * 1e6, ""));
        return goals;
    }

    /** Above what the tile says, each with an end of its line. */
    static String text(Trackers.Kind kind, Trackers.Stats session, ToDoubleFunction<String> price) {
        return of(kind, session, price).stream().map(goal -> goal.line(session.active) + "\n").collect(Collectors.joining());
    }

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        for (Trackers.Kind kind : Trackers.Kind.values()) {
            if (!kind.shown()) continue;
            for (Goal goal : of(kind, Widget.TRACKERS.stats(kind, false), Trackers::price)) {
                if (!goal.isReached()) {
                    // Prices go up and down, but a goal is only reached once, until you start over.
                    if (goal.done <= 0) reached.remove(goal.key);
                } else if (reached.add(goal.key)) {
                    alerts.show(Component.literal(kind.label + " goal reached: " + goal.amount(goal.wanted) + (goal.unit.isEmpty() ? " profit" : " " + goal.unit)).withStyle(ChatFormatting.GREEN));
                    ChatAlerts.play(mc, "goals.sound", "Level up");
                }
            }
        }
    }
}
