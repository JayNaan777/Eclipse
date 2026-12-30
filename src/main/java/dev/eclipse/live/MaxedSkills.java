package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** Takes "+29,284.13 Combat (100.0%)" out of the text above the hotbar. The rest of it stays. */
final class MaxedSkills {
    static final String KEY = "maxed_skill_xp";
    private static final String CODES = "(?:§.)*";
    // shortcut: just before a level it says 100.0% too, ask for the levels on DragSim's site if that ever matters
    private static final Pattern MAXED = Pattern.compile("\\+[\\d,.]+" + CODES + " " + CODES + "[A-Z][a-z]+" + CODES + " " + CODES + "\\(" + CODES + "(?:100(?:\\.0+)?%|(?i:max(?:ed)?)|[\\d,.]+[kKmMbB]?/0)" + CODES + "\\)(?:§.|\\s)*");

    /** What the server sent, and what is there in its place. */
    private static Component whole;
    private static Component shown;

    private MaxedSkills() {}

    /** Every frame, so that it is never seen. */
    static void hide(Minecraft mc) {
        if (!Eclipse.CONFIG.on(KEY, false) || !(ServerText.read(Gui.class, "overlayMessageString", mc.gui) instanceof Component text) || text == shown) return;
        Component rest = without(text);
        if (rest == text) return;
        whole = text;
        shown = rest;
        ServerText.write(Gui.class, "overlayMessageString", mc.gui, rest);
    }

    /** What the server sent, for everything that reads it. */
    static Component whole(Component text) {
        return text == shown ? whole : text;
    }

    /** The same text when there is nothing to take out. */
    static Component without(Component text) {
        Matcher found = MAXED.matcher(text.getString());
        if (!found.find()) return text;
        MutableComponent rest = Component.empty();
        int[] at = {0};
        text.visit((style, part) -> {
            int from = Math.clamp(found.start() - at[0], 0, part.length());
            int to = Math.clamp(found.end() - at[0], 0, part.length());
            at[0] += part.length();
            // What comes after it keeps its colour.
            String codes = part.substring(from, to).replaceAll("(§.)|.", "$1");
            rest.append(Component.literal(part.substring(0, from) + codes + part.substring(to)).setStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return rest;
    }
}
