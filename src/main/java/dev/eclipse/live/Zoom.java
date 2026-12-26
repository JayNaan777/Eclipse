package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;

/** Brings everything closer while its key is held. The mouse slows down with it. */
final class Zoom {
    /** Of the way to go, how much is left after a second. */
    private static final double LEFT = 1e-6;

    private float wanted = 1;
    private float level = 1;
    private long before;

    void tick(Minecraft mc) {
        boolean held = mc.player != null && mc.screen == null && Eclipse.CONFIG.on("zoom", false) && Keys.down(mc, "zoom.key", "C");
        wanted = held ? Math.clamp(Eclipse.CONFIG.number("zoom.times", 4), 1, 20) : 1;
    }

    /** Every frame. */
    float fov(float fov) {
        long now = System.nanoTime();
        level = next(level, wanted, (now - before) / 1e9);
        before = now;
        return fov / level;
    }

    static float next(float level, float wanted, double seconds) {
        float next = (float) (wanted + (level - wanted) * Math.pow(LEFT, seconds));
        return Math.abs(next - wanted) < 0.01f ? wanted : next;
    }

    /** False when it turned the player itself. */
    boolean turn(Minecraft mc, double x, double y) {
        if (level == 1) return true;
        mc.player.turn(x / level, y / level);
        return false;
    }
}
