package dev.eclipse.live;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;

/** The skill you are levelling, from the text above the hotbar: how far you are and how much you get per hour. */
final class SkillXp {
    // shortcut: matches the usual SkyBlock wording, adjust if DragSim words it differently
    private static final Pattern GAIN = Pattern.compile("\\+([\\d,.]*\\d) (Farming|Mining|Combat|Foraging|Fishing|Enchanting|Alchemy|Carpentry|Taming|Runecrafting|Hunting) \\(([^)]+)\\)");
    private static final Pattern OF = Pattern.compile("([\\d,.]*\\d[kKmM]?)/([\\d,.]*\\d[kKmM]?)");
    private static final long IDLE = 300_000;
    /** Before this, a single gain would look like a fortune per hour. */
    private static final long RATE_AFTER = 30_000;

    private String seen = "";
    private String skill = "";
    private String progress = "";
    private double gained;
    /** XP to the next level, or 0 when unknown. */
    private double left;
    private long since;
    private long last;

    String update(Minecraft mc) {
        return update(actionBar(mc), System.nanoTime() / 1_000_000);
    }

    /** The text above the hotbar, or an empty one. */
    static String actionBar(Minecraft mc) {
        Object text = (int) ServerText.read(Gui.class, "overlayMessageTime", mc.gui) > 0 ? ServerText.read(Gui.class, "overlayMessageString", mc.gui) : null;
        return text instanceof Component shown ? Text.uncoloured(MaxedSkills.whole(shown).getString()) : "";
    }

    String update(String actionBar, long now) {
        Matcher found = GAIN.matcher(actionBar);
        // The server repeats the same text for a while, and only a new one is a new gain.
        if (found.find() && !found.group().equals(seen)) {
            seen = found.group();
            if (!found.group(2).equals(skill) || now - last > IDLE) {
                skill = found.group(2);
                gained = 0;
                since = now;
            } else {
                // The first gain only starts the clock.
                gained += Math.max(0, Text.amount(found.group(1)));
            }
            last = now;
            progress = progress(found.group(3));
            Matcher of = OF.matcher(found.group(3));
            left = of.matches() ? Math.max(0, Text.amount(of.group(2)) - Text.amount(of.group(1))) : 0;
        }
        if (skill.isEmpty() || now - last > IDLE) return "";
        if (last - since < RATE_AFTER || gained == 0) return skill + " " + progress;
        double hourly = gained * 3_600_000 / (last - since);
        return skill + " " + progress + ", " + DamageNumbers.compact(Math.round(hourly)) + "/h" + (left == 0 ? "" : ", level in " + time(left / hourly));
    }

    static String time(double hours) {
        long minutes = (long) Math.ceil(hours * 60);
        return minutes < 60 ? minutes + "m" : minutes < 100 * 60 ? minutes / 60 + "h " + minutes % 60 + "m" : "100h+";
    }

    /** "250/1,000" becomes "25%". Anything else stays as it is. */
    static String progress(String text) {
        Matcher of = OF.matcher(text);
        if (!of.matches()) return text;
        double whole = Text.amount(of.group(2));
        // At the highest level the goal is 0.
        return whole == 0 ? "max" : "%.1f%%".formatted(100 * Text.amount(of.group(1)) / whole);
    }
}
