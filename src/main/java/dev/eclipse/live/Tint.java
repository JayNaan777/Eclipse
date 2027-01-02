package dev.eclipse.live;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.StringDecomposer;

/** A colour that can fade into another one, downwards or across. Saved as "#FFC46B", "#FFC46B > #E0572F" or, across, "#FFC46B >> #E0572F". */
record Tint(int from, int to, boolean across) {
    private static final Pattern WRITTEN = Pattern.compile("#([0-9a-fA-F]{6})(?: (>>?) #([0-9a-fA-F]{6}))?");

    static Tint flat(int rgb) {
        return new Tint(rgb & 0xFFFFFF, rgb & 0xFFFFFF, false);
    }

    /** Null when it is none. The colours of the menu have names. */
    static Tint read(String text) {
        for (Shade shade : Shade.values()) if (shade.name().equalsIgnoreCase(text)) return new Tint(shade.from, shade.to, false);
        Matcher found = WRITTEN.matcher(text);
        if (!found.matches()) return null;
        int from = Integer.parseInt(found.group(1), 16);
        return found.group(3) == null ? flat(from) : new Tint(from, Integer.parseInt(found.group(3), 16), found.group(2).equals(">>"));
    }

    boolean isFlat() {
        return from == to;
    }

    @Override
    public String toString() {
        return isFlat() ? "#%06X".formatted(from) : "#%06X %s #%06X".formatted(from, across ? ">>" : ">", to);
    }

    /** Somewhere between its two colours. */
    int at(float share) {
        return Stage.blend(0xFF000000 | from, 0xFF000000 | to, share) & 0xFFFFFF;
    }

    void fill(GuiGraphicsExtractor g, int left, int top, int right, int bottom, int opacity) {
        int first = opacity << 24 | from;
        int last = opacity << 24 | to;
        if (!across) {
            g.fillGradient(left, top, right, bottom, first, last);
            return;
        }
        // The game only knows downwards, so this is turned on its side.
        g.pose().pushMatrix();
        g.pose().translate(left, bottom).rotate((float) -Math.PI / 2);
        g.fillGradient(0, 0, bottom - top, right - left, first, last);
        g.pose().popMatrix();
    }

    void text(GuiGraphicsExtractor g, Font font, String text, int x, int y) {
        if (isFlat()) g.text(font, text, x, y, 0xFF000000 | from);
        else g.text(font, faded(sink -> StringDecomposer.iterateFormatted(text, Style.EMPTY, sink), Text.uncoloured(text).length()), x, y, 0xFFFFFFFF);
    }

    void text(GuiGraphicsExtractor g, Font font, Component text, int x, int y) {
        text(g, font, text.getVisualOrderText(), text.getString().length(), x, y);
    }

    void text(GuiGraphicsExtractor g, Font font, FormattedCharSequence text, int length, int x, int y) {
        g.text(font, isFlat() ? text : faded(text, length), x, y, 0xFF000000 | from);
    }

    /** Letter by letter from one colour into the other. Those with a colour of their own, such as a rare item, keep it. */
    FormattedCharSequence faded(FormattedCharSequence text, int length) {
        return sink -> {
            int[] letter = {0};
            return text.accept((index, style, code) -> sink.accept(index, style.getColor() == null ? style.withColor(at(Math.min(1, letter[0]++ / Math.max(1f, length - 1f)))) : also(letter, style), code));
        };
    }

    private static Style also(int[] letter, Style style) {
        letter[0]++;
        return style;
    }
}
