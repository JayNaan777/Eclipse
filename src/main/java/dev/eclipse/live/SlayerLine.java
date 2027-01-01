package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** What a slayer says in the chat, each with its own switch. Only the chat hides them: timers, alerts, the hotbar swap and the trackers still read them. */
enum SlayerLine {
    SPAWNING("Boss spawning", "SLAYER BOSS SPAWNING!"),
    SLAIN("Boss slain", "(?:NICE! )?SLAYER BOSS SLAIN!"),
    STREAK("Streak", "(?:\\w+ )?Streak \\d+!? (?:The next Tier|Start another) "),
    STARTED("Quest started", "SLAYER QUEST STARTED!"),
    OBJECTIVE("What to kill", "Slay [\\d,]+ Combat XP worth of |Earn [\\d,]+ Quest XP "),
    MINIBOSS("Miniboss appeared", "(?:Deformed Revenant|(?:Revenant|Voidling|Voidcrazed|Duskfang|Voidscale|Pack|Sven) \\w+) has appeared!"),
    COMPLETE("Quest complete", "SLAYER QUEST COMPLETE!"),
    REWARD("Collecting reward", "Collecting reward"),
    LEVEL("Slayer level", "\\w+ Slayer LVL \\d+ - "),
    SERAPH("Seraph has spawned", "The Voidgloom Seraph.* has spawned!"),
    HITSHIELD("Malevolent Hitshield", "Malevolent Hitshield!"),
    SHATTERS("Hitshield shatters", "The hitshield shatters!"),
    HEAD("Nukekubi head destroyed", "Nukekubi heads? destroyed!"),
    HEADS("All heads destroyed", "All Nukekubi heads destroyed!"),
    /** The only one that can save your life, so it stays unless you hide it. */
    RADIATION("Broken heart radiation", "BROKEN HEART RADIATION!"),
    SOULCRY("Soulcry", "Soulcry! ");

    static final String KEY = "hide_slayer";
    private static final String HIDDEN = "Hidden";
    private static final String SHOWN = "Shown";

    private final String label;
    private final String key = KEY + "." + name().toLowerCase(Locale.ROOT);
    private final Pattern start;

    SlayerLine(String label, String start) {
        this.label = label;
        this.start = Pattern.compile(start);
    }

    MenuScreen.Option option() {
        return new MenuScreen.Option(label, key, "", fallback(), List.of(HIDDEN, SHOWN));
    }

    private String fallback() {
        return this == RADIATION ? SHOWN : HIDDEN;
    }

    /** What is hidden, as bits, so a change is easy to notice. */
    static int chosen() {
        int bits = 0;
        if (Eclipse.CONFIG.on(KEY, false)) for (SlayerLine line : values()) if (Eclipse.CONFIG.get(line.key, line.fallback()).equals(HIDDEN)) bits |= 1 << line.ordinal();
        return bits;
    }

    /** During a quest it is a miniboss, whatever its name is. Only the Protector belongs to no slayer. */
    private static final Pattern APPEARED = Pattern.compile("(?!Endstone )[A-Z][\\w']+(?: [A-Z][\\w']+){1,2} has appeared!");

    /** Which miniboss came, or an empty text. */
    static String miniboss(String line, boolean quest) {
        return MINIBOSS.start.matcher(line).lookingAt() || quest && APPEARED.matcher(line).lookingAt() ? line.substring(0, line.indexOf(" has appeared!")) : "";
    }

    /** A message with anything else in it stays. */
    static boolean hides(int chosen, String message) {
        List<String> lines = chosen == 0 ? List.of() : message.lines().map(Text::plain).filter(line -> !line.isEmpty()).toList();
        return !lines.isEmpty() && lines.stream().allMatch(line -> hidden(chosen, line));
    }

    private static boolean hidden(int chosen, String line) {
        for (SlayerLine each : values()) if ((chosen & 1 << each.ordinal()) != 0 && each.start.matcher(line).lookingAt()) return true;
        return false;
    }

    /** Hide server chatter had one switch for most of these. Keeps for everyone what they had, once. */
    static boolean move(Map<? super String, ? super String> settings) {
        if (settings.containsKey(KEY)) return false;
        boolean hidden = "true".equals(settings.get("hide_chatter")) && !SHOWN.equals(settings.get("hide_chatter.slayer"));
        settings.put(KEY, String.valueOf(hidden));
        if (hidden) for (SlayerLine line : List.of(SPAWNING, SLAIN, STREAK)) settings.put(line.key, SHOWN);
        settings.remove("hide_chatter.slayer");
        return true;
    }
}
