package dev.eclipse.live;

import java.util.regex.Pattern;

/** Counts down to the next form of the Disturbed, then to when goop can be placed again, from what the server says. */
final class Disturbed {
    private static final Pattern PLACED = Pattern.compile("(?:\\[[^]]+] )?\\w{1,16} squeezes the goop into the altar\\.");
    private static final long AGAIN_AFTER = 6000;
    /** How long it says that goop can go in. */
    private static final long READY_FOR = 10_000;

    private String next = "";
    private long due;

    /** Whether the line was about it. */
    boolean chat(String line, long now) {
        if (PLACED.matcher(line).matches()) return in("Rift Slime", now + 31_300);
        return switch (line) {
            case "The ground is shaking..." -> in("Rift Slime", now + 15_500);
            case "??? ...under you..." -> in("Rift Corruptor", now + 12_000);
            case "It drags you under..." -> in("Rift Corruptor", now + 4000);
            case "It spits you back out." -> in("Rift Corruptor", now + 1000);
            case "It stops moving." -> in("The Disturbed", now + 7000);
            case "The rift swallows everything." -> in("The Disturbed", now + 2000);
            case "The rift falls silent." -> in("", now + AGAIN_AFTER);
            default -> false;
        };
    }

    private boolean in(String form, long at) {
        next = form;
        due = at;
        return true;
    }

    String text(long now) {
        long left = due - now;
        if (due == 0 || left <= (next.isEmpty() ? -READY_FOR : 0)) return "";
        if (left <= 0) return "place goop now";
        return (next.isEmpty() ? "goop" : next) + " in " + SlayerTimer.time(left);
    }
}
