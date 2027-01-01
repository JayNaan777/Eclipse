package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;

/** How many bosses are left until the next slayer level. */
final class SlayerLevels {
    // shortcut: the words after the level are Hypixel's, adjust if DragSim says it differently
    private static final Pattern LEVEL = Pattern.compile("\\W*(\\w+) Slayer LVL (\\d{1,3}) - Next LVL in ([\\d,]{1,15}) XP.*");

    /** Where you are, as it is saved. */
    record State(String slayer, int level, long left, long each) {}

    /** A longer time between two bosses was a break. */
    private static final long BREAK = 600_000;
    /** The slayer, when its last boss fell, and how long one takes, in milliseconds. */
    record Speed(String slayer, long at, long each) {}

    private static Speed speed = new Speed("", 0, 0);

    private SlayerLevels() {}

    /** After another boss. The last ones count the most. */
    static Speed after(Speed before, String slayer, long now) {
        if (!before.slayer.equals(slayer)) return new Speed(slayer, now, 0);
        long took = now - before.at;
        return new Speed(slayer, now, took > BREAK ? before.each : before.each == 0 ? took : (3 * before.each + took) / 4);
    }

    /** After this line of chat, or null when it does not say. What one boss gives is the step since the last one. */
    static State after(String line, State before) {
        Matcher found = LEVEL.matcher(line);
        if (!found.matches()) return null;
        String slayer = found.group(1);
        int level = Integer.parseInt(found.group(2));
        long left = Text.whole(found.group(3));
        long step = before == null || before.level != level ? 0 : before.left - left;
        return new State(slayer, level, left, step > 0 ? step : before == null ? 0 : before.each);
    }

    static String text(State state, long took) {
        if (state.each <= 0) return "";
        long bosses = Math.ceilDiv(state.left, state.each);
        return "%,d".formatted(bosses) + (bosses == 1 ? " more boss like this to " : " more bosses like this to ") + state.slayer + " Slayer LVL " + (state.level + 1) + (took == 0 ? "" : ", about " + SkillXp.time(bosses * took / 3_600_000.0));
    }

    static State read(String slayer, String saved) {
        String[] parts = saved.split(" ");
        return parts.length != 3 ? null : new State(slayer, Integer.parseInt(parts[0]), Long.parseLong(parts[1]), Long.parseLong(parts[2]));
    }

    static void chat(Minecraft mc, String line) {
        if (!line.contains(" Slayer LVL ")) return;
        State now = after(line, null);
        if (now == null) return;
        String key = "slayer_level." + now.slayer.toLowerCase(Locale.ROOT);
        now = after(line, read(now.slayer, Eclipse.CONFIG.get(key, "")));
        Eclipse.CONFIG.set(key, now.level + " " + now.left + " " + now.each);
        Settings.save();
        speed = after(speed, now.slayer, System.nanoTime() / 1_000_000);
        String text = text(now, speed.each);
        if (!text.isEmpty() && Eclipse.CONFIG.on("slayer_levels", true)) PriceCheck.say(mc, text);
    }
}
