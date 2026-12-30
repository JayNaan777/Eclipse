package dev.eclipse.live;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eclipse.Eclipse;
import java.lang.reflect.Field;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult;

/** Clicks for as long as you hold the button down. */
final class AutoClicker {
    /** Clicks per second DragSim's rules allow. */
    static final int MOST = 10;
    // Reflection, because a mixin accessor could not be updated live.
    private static final Field MISS_TIME;

    static {
        try {
            MISS_TIME = Minecraft.class.getDeclaredField("missTime");
            MISS_TIME.setAccessible(true);
        } catch (NoSuchFieldException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private float left;
    private float right;

    /** Once per tick, just before Minecraft handles the clicks. */
    void beforeKeys(Minecraft mc) {
        boolean on = Eclipse.CONFIG.on("auto_clicker", false);
        String button = Eclipse.CONFIG.get("auto_clicker.button", "Left");
        // Holding the button on a block mines it, and more clicks would start over.
        boolean mining = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK;
        left = click(mc.options.keyAttack, left, on && !mining && !button.equals("Right"));
        right = click(mc.options.keyUse, right, on && !button.equals("Left"));
        // While the button is down, Minecraft pauses for half a second after a miss. Letting go would end that.
        if (left > 0) {
            try {
                MISS_TIME.setInt(mc, 0);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private static float click(KeyMapping key, float due, boolean wanted) {
        if (!wanted || !key.isDown()) return 0;
        due += perTick(Settings.number("auto_clicker.cps", 8));
        for (; due >= 1; due--) KeyMapping.click(InputConstants.getKey(key.saveString()));
        // Never quite 0 while it is held.
        return Math.max(due, 0.001f);
    }

    /** Also for a setting from before the limit. */
    static float perTick(float perSecond) {
        return Math.clamp(perSecond, 0, MOST) / 20;
    }
}
