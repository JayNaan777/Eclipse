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

    private SlayerLevels() {}

    /** After this line of chat, or null when it does not say. What one boss gives is the step since the last one. */
    static State after(String line, State before) {
        Matcher found = LEVEL.matcher(line);
        if (!found.matches()) return null;
        String slayer = found.group(1);
        int level = Integer.parseInt(found.group(2));
        long left = Long.parseLong(found.group(3).replace(",", ""));
        long step = before == null || before.level != level ? 0 : before.left - left;
        return new State(slayer, level, left, step > 0 ? step : before == null ? 0 : before.each);
    }

    static String text(State state) {
        if (state.each <= 0) return "";
        long bosses = Math.ceilDiv(state.left, state.each);
        return "%,d".formatted(bosses) + (bosses == 1 ? " more boss like this to " : " more bosses like this to ") + state.slayer + " Slayer LVL " + (state.level + 1);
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
        Eclipse.CONFIG.save();
        if (!text(now).isEmpty() && Eclipse.CONFIG.on("slayer_levels", true)) PriceCheck.say(mc, text(now));
    }
}
