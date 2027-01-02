package dev.eclipse.live;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Countdowns the server announces in chat. */
record ChatTimers(String name, long millis) {
    static final String GOOP = "Goop Bait";
    private static final Pattern BAIT = Pattern.compile("The bait sinks in\\..*for\\s+(\\d{1,3}) minutes?\\.");
    private static final Pattern EGG = Pattern.compile("(?:The )?Dragon Egg is respawning in (\\d{1,4}) (second|minute)s?\\.");

    /** The countdown in a line, or null. */
    static ChatTimers of(String line) {
        Matcher bait = BAIT.matcher(line);
        Matcher egg = EGG.matcher(line);
        if (bait.lookingAt()) return new ChatTimers(GOOP, Integer.parseInt(bait.group(1)) * 60_000L);
        return egg.lookingAt() ? new ChatTimers("Dragon Egg", Integer.parseInt(egg.group(1)) * (egg.group(2).equals("minute") ? 60_000L : 1000)) : null;
    }
}
