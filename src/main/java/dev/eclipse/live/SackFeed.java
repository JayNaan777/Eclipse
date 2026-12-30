package dev.eclipse.live;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DragSim tells mods in chat what is in your sacks, after "/zenith on" and "/zenith sacks":
 * [Zenith] sacks {"sacks":{"null_ovoid":12}}, and then [Zenith] sack {"item":"null_ovoid","count":1,"source":"loot_drop"}.
 */
final class SackFeed {
    /** One line, such as "kill" and who died. */
    record Told(String type, JsonObject data) {}

    private static final Pattern DATA = Pattern.compile("\\[Zenith] (\\w+) ([{\\[].*)", Pattern.DOTALL);
    /** In ms, from joining a server to the first command. */
    private static final long SETTLE = 1500;
    private static final long ANSWER = 3000;
    private static final int TRIES = 3;
    /** Between two questions. */
    private static final long APART = 10_000;

    private long due;
    private int tries;
    private boolean on;
    private boolean old;

    /** One for each server you join, because each starts without it. */
    SackFeed(long now) {
        due = now + SETTLE;
    }

    /** The command to send now, or nothing. */
    String next(long now) {
        if (now < due) return "";
        if (on) {
            if (!old) return "";
            old = false;
            due = now + APART;
            return "zenith sacks";
        }
        if (tries == TRIES) return "";
        tries++;
        due = now + ANSWER;
        return "zenith on";
    }

    /** Something may have changed that it does not tell. */
    void ask() {
        old = true;
    }

    boolean isAnswer(String line, long now) {
        return DATA.matcher(line).matches() || !on && tries > 0 && now < due && line.startsWith("Unknown command");
    }

    /** Null when it is something else, or broken. */
    static Told read(String line) {
        Matcher found = DATA.matcher(line);
        try {
            return found.matches() && JsonParser.parseString(found.group(2)) instanceof JsonObject data ? new Told(found.group(1), data) : null;
        } catch (JsonParseException e) {
            return null;
        }
    }

    /** Brings what you have up to date. Whether anything changed. */
    boolean chat(String line, long now, Map<String, Long> stored, UnaryOperator<String> name) {
        if (!DATA.matcher(line).matches()) {
            // The server does not know the command.
            tries = TRIES;
            return false;
        }
        Told told = read(line);
        if (told == null) return false;
        JsonObject data = told.data;
        switch (told.type) {
            case "status" -> {
                boolean was = on;
                on = Market.text(data, "on").equals("true");
                // You switched it off yourself.
                if (!on) tries = TRIES;
                if (on && !was) {
                    old = true;
                    due = now;
                }
            }
            case "sacks" -> {
                if (!(data.get("sacks") instanceof JsonObject sacks)) return false;
                stored.clear();
                for (String id : sacks.keySet()) stored.merge(name.apply(id), Math.max(0, (long) Market.number(sacks, id)), Long::sum);
                return true;
            }
            case "sack" -> {
                long count = (long) Market.number(data, "count");
                // shortcut: only the count of a drop is known to be what came on top, add the others once someone has seen them
                if (count > 0 && Market.text(data, "source").equals("loot_drop")) {
                    stored.merge(name.apply(Market.text(data, "item")), count, Long::sum);
                    return true;
                }
                old = true;
            }
            default -> {}
        }
        return false;
    }
}
