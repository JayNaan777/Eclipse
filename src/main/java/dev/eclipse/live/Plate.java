package dev.eclipse.live;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;

/** How everything looks that can be clicked: a rounded plate that lights up softly under the mouse. */
final class Plate {
    private static final long FADE = 140;
    /** Longer without a picture means that it was not on the screen. */
    private static final long GONE = 300;
    private static final int MOST = 400;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;

    private static final class Glow {
        float share;
        long at;
    }

    /** By place, because the menu makes new buttons on every click. */
    private static final Map<Long, Glow> GLOWS = new HashMap<>();

    private Plate() {}

    static long key(int x, int y, int width, int height) {
        return (((long) x * 4099 + y) * 4099 + width) * 4099 + height;
    }

    /** From 0 to 1 while the mouse is on it, and back again. */
    static float glow(long key, boolean hot) {
        return glow(key, hot, System.nanoTime() / 1_000_000);
    }

    static float glow(long key, boolean hot, long now) {
        if (GLOWS.size() > MOST) GLOWS.values().removeIf(old -> now - old.at > GONE);
        Glow glow = GLOWS.computeIfAbsent(key, made -> new Glow());
        long passed = now - glow.at;
        // What just came onto the screen is as it is. Only a change while you look fades, or every new page would flicker.
        if (passed > GONE) glow.share = hot ? 1 : 0;
        else glow.share = Math.clamp(glow.share + (hot ? passed : -passed) / (float) FADE, 0, 1);
        glow.at = now;
        return glow.share;
    }

    static void under(GuiGraphicsExtractor g, AbstractWidget widget, Scheme scheme, int colour, boolean chosen) {
        draw(g, widget.getX(), widget.getY(), widget.getRight(), widget.getBottom(), scheme, colour, glow(widget), chosen);
    }

    static float glow(AbstractWidget widget) {
        return glow(key(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight()), isHot(widget));
    }

    /** The last one clicked keeps the focus, but only somebody with the keyboard has to see that. */
    static boolean isHot(AbstractWidget widget) {
        return widget.isHovered() || widget.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
    }

    static void draw(GuiGraphicsExtractor g, int x, int y, int right, int bottom, Scheme scheme, int colour, float glow, boolean chosen) {
        int accent = scheme.accent();
        int base = Stage.blend(colour, scheme.over, glow);
        if (chosen) base = Stage.blend(base, accent, 0.18f);
        int edge = chosen ? accent : Stage.blend(Stage.blend(colour, scheme.track, 0.7f), accent, glow);
        // Without its corners it looks round.
        g.fill(x + 1, y, right - 1, y + 1, edge);
        g.fill(x + 1, bottom - 1, right - 1, bottom, edge);
        g.fill(x, y + 1, x + 1, bottom - 1, edge);
        g.fill(right - 1, y + 1, right, bottom - 1, edge);
        g.fillGradient(x + 1, y + 1, right - 1, bottom - 1, Stage.blend(base, WHITE, 0.08f), Stage.blend(base, BLACK, 0.1f));
        if (chosen) g.fill(x + 2, bottom - 2, right - 2, bottom - 1, accent);
    }

    /** A switch whose knob slides over when it is clicked. Known by its name, because another one is in its place on the next page. */
    static void toggle(GuiGraphicsExtractor g, int x, int y, Scheme scheme, String name, boolean on) {
        // Below zero, where no place is.
        float share = Stage.smooth(glow(Long.MIN_VALUE + (name.hashCode() & 0xFFFFFFFFL), on), 0, 1);
        g.fill(x + 1, y, x + 21, y + 10, Stage.blend(scheme.track, scheme.accent(), share));
        g.fill(x, y + 1, x + 22, y + 9, Stage.blend(scheme.track, scheme.accent(), share));
        int knob = x + 1 + Math.round(12 * share);
        g.fill(knob, y + 1, knob + 8, y + 9, Stage.blend(scheme.faint, 0xFF000000 | scheme.panel, share));
    }
}
