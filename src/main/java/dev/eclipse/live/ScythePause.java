package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.lang.reflect.Field;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Holds back right clicks with an ice scythe that come before it can shoot again. */
final class ScythePause {
    static final Range STEPS = new Range(0.05f, 1, 0.05f);

    // Reflection, because mixin accessors could not be updated live.
    private static final Field CLICKS;
    private static final Field DELAY;

    static {
        try {
            CLICKS = KeyMapping.class.getDeclaredField("clickCount");
            DELAY = Minecraft.class.getDeclaredField("rightClickDelay");
            CLICKS.setAccessible(true);
            DELAY.setAccessible(true);
        } catch (NoSuchFieldException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private int wait;
    private boolean queued;

    /** Once per tick, just before Minecraft handles the clicks. */
    void beforeKeys(Minecraft mc) {
        if (wait > 0) wait--;
        if (mc.player == null || mc.screen != null || !Eclipse.CONFIG.on("scythe_pause", true) || !ScytheBeam.isScythe(mc.player.getMainHandItem())) {
            queued = false;
            return;
        }
        KeyMapping use = mc.options.keyUse;
        try {
            // One click waits for its turn, so spamming still shoots as often as it can.
            queued |= CLICKS.getInt(use) > 0;
            CLICKS.setInt(use, queued && wait == 0 ? 1 : 0);
            // Holding the button shoots again when this is 0.
            if (wait > 0) DELAY.setInt(mc, Math.max(DELAY.getInt(mc), 1));
            else if (queued || use.isDown() && DELAY.getInt(mc) == 0) {
                queued = false;
                wait = ticks(Eclipse.CONFIG.number("scythe_pause.seconds", 0.1f));
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    static int ticks(float seconds) {
        return Math.max(1, Math.round(seconds * 20));
    }
}
