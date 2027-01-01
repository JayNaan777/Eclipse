package dev.eclipse.live;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The health of your slayer boss and of the minibosses you can see, for the tile with the bars. */
final class HealthBars {
    static final String MINIBOSSES = "hud.boss_health.minibosses";
    private static final int MOST = 4;

    /** The share goes from 0 to 1. */
    record Bar(String text, float share) {}

    static List<Bar> boss = List.of();
    static List<Bar> minibosses = List.of();

    private HealthBars() {}

    static List<Bar> all() {
        return Stream.concat(boss.stream(), minibosses.stream().limit(MOST)).toList();
    }

    static String text() {
        return all().stream().map(Bar::text).collect(Collectors.joining("\n"));
    }

    /** From "861886/2M", as the tag says it, and what else there is to say. Without the full health, it is as much as it had at most. */
    static Bar of(String name, String health, double most, String more) {
        String[] parts = health.replace("\u2764", "").split("/");
        double left = Text.amount(parts[0]);
        double full = parts.length > 1 ? Text.amount(parts[1]) : most;
        if (left < 0 || full <= 0) return new Bar(name + " " + health + more, 1);
        return new Bar(name + " " + DamageNumbers.compact((long) left) + (parts.length > 1 ? "/" + DamageNumbers.compact((long) full) : "") + more, (float) Math.clamp(left / full, 0, 1));
    }
}
