package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Holds the sprint key for you. The game still decides when you can sprint. */
final class AutoSprint {
    private boolean holding;

    void tick(Minecraft mc) {
        KeyMapping key = mc.options.keySprint;
        if (Eclipse.CONFIG.on("auto_sprint", true)) {
            // Only when it is up, because with Sprint: Toggle a second press would switch it off.
            if (mc.player != null && mc.screen == null && !key.isDown()) key.setDown(true);
            holding = true;
        } else if (holding) {
            holding = false;
            key.setDown(false);
            // With Sprint: Toggle, letting go changes nothing but a press does.
            if (key.isDown()) key.setDown(true);
        }
    }
}
