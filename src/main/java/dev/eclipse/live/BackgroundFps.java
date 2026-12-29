package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;

/** Fewer frames while another window is in front. The game itself only saves them when it is minimized or nobody touched it for a while. */
final class BackgroundFps {
    static final String KEY = "background_fps";
    static final Range RANGE = new Range(5, 60, 1);
    static final String USUAL = "15";

    /** Always set again, because a change in the options sets it too, and a live update can come while the game is in the background. */
    static void tick(Minecraft mc) {
        int own = mc.options.framerateLimit().get();
        boolean saves = Eclipse.CONFIG.on(KEY, false) && !mc.isWindowActive();
        mc.getFramerateLimitTracker().setFramerateLimit(saves ? Math.min(own, (int) Math.clamp(Settings.number(KEY + ".limit", 15), 5, 60)) : own);
    }
}
