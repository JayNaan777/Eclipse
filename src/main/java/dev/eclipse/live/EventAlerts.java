package dev.eclipse.live;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Server messages worth a banner, and what the banner says. */
final class EventAlerts {
    /** "Party > [VIP] Alex: ", so nobody can set off a banner by writing the words. */
    private static final Pattern PLAYER = Pattern.compile("(?:\\w+ > |from |to |<)?(?:\\[[^]]*] ?)*\\w{1,16}(?: ?\\[[^]]*])*(?: ?: |> )", Pattern.CASE_INSENSITIVE);
    private static final Pattern PHASE = Pattern.compile("(?i)\\W*(?:voidbound|umbral wyrmling|dreadfang drake|abyssal harbinger|endermauler|nihil)[^!]*? enters phase (\\d+)");
    private static final Pattern TRADE = Pattern.compile("You have received a trade request from (?:\\[[^]]*] ?)*(\\w{1,16})\\W*");
    private static final int BANNER = 45;
    private static final Map<Pattern, String> EVENTS = new LinkedHashMap<>();

    static {
        add("\\[BOSS] [\\w ]+ Dragon: .*\\bFIREBALL\\b", "Fireball!");
        add("\\[BOSS] Golden Dragon: .*kill anyone who moves", "Don't move!");
        add("broken heart radiation", "Radiation!");
        add("endstone protector has emerged from the ground", "Protector has risen");
        // shortcut: the next four are the usual SkyBlock messages, adjust them if DragSim has others
        add("special zealot has spawned", "Special Zealot");
        add("end ?stone protector (?:rises|is rising)|shake as an end ?stone protector", "Protector is rising");
        add("server (?:will|is) (?:be )?restart|restarting (?:soon|in)|scheduled reboot", "Server restarts soon");
        add("booster cookie.*(?:expire|ran out)", "Booster cookie runs out");
        add("fire sale", "Fire sale");
    }

    private EventAlerts() {}

    private static void add(String words, String banner) {
        EVENTS.put(Pattern.compile("(?i)" + words), banner);
    }

    /** Who wants to trade with you, or an empty text. */
    static String trade(String line) {
        Matcher asked = TRADE.matcher(line);
        return asked.matches() ? asked.group(1) : "";
    }

    /** What the staff told everyone, short enough for a banner, or an empty text. */
    static String broadcast(String line) {
        if (!line.startsWith("[Broadcast] ")) return "";
        String text = line.substring(12).strip();
        return text.length() <= BANNER ? text : text.substring(0, BANNER).strip() + "...";
    }

    /** What the banner should say, or an empty text. */
    static String of(String line) {
        if (PLAYER.matcher(line).lookingAt()) return "";
        Matcher phase = PHASE.matcher(line);
        if (phase.lookingAt()) return "Phase " + phase.group(1);
        return EVENTS.entrySet().stream().filter(event -> event.getKey().matcher(line).find()).map(Map.Entry::getValue).findFirst().orElse("");
    }
}
