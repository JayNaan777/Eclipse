package dev.eclipse.live;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Your health or mana, as the text above the hotbar says it. */
final class Vitals {
    private static final String OF = "([\\d,.]*\\d[kKmM]?)/([\\d,.]*\\d[kKmM]?)";
    static final Pattern HEALTH = Pattern.compile(OF + "\\s*❤");
    /** DragSim writes "✎ Mana 2,050/2,050", others "2,050/2,050✎ Mana". */
    static final Pattern MANA = Pattern.compile("(?i)mana:?\\s*" + OF + "|" + OF + "\\s*✎");
    /** Other messages take the place above the hotbar now and then. */
    private static final long LASTS = 8000;

    private final Pattern pattern;
    private String text = "";
    private float share;
    private long at;

    Vitals(Pattern pattern) {
        this.pattern = pattern;
    }

    /** "4,250/4,250", or an empty text when the server has not said it for a while. */
    String update(String actionBar, long now) {
        Matcher found = pattern.matcher(actionBar);
        if (found.find()) {
            int first = found.group(1) == null ? 3 : 1;
            double most = Text.amount(found.group(first + 1));
            text = found.group(first) + "/" + found.group(first + 1);
            // Absorption can bring you above the most.
            share = most <= 0 ? 0 : (float) Math.clamp(Text.amount(found.group(first)) / most, 0, 1);
            at = now;
        }
        if (now - at > LASTS) text = "";
        return text;
    }

    /** How full it is, from 0 to 1. */
    float share() {
        return share;
    }
}
