package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** A banner when your slayer boss spawns. */
final class SlayerAlert {
    private final ChatAlerts alerts;
    private boolean fighting;

    SlayerAlert(ChatAlerts alerts) {
        this.alerts = alerts;
    }

    void tick(Minecraft mc) {
        boolean now = Widget.SLAYER_TIMER.fighting();
        if (now == fighting) return;
        fighting = now;
        if (!now || mc.player == null || !Eclipse.CONFIG.on("slayer_alert", true)) return;
        alerts.show(Component.literal("Slayer boss spawned").withColor(0xFFC46B));
        ChatAlerts.play(mc, "slayer_alert.sound", "Pling");
    }
}
