package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** When your slayer boss spawns: a banner, and the hotbar slot you chose for it. */
final class SlayerSwap {
    private final ChatAlerts alerts;
    private boolean fighting;

    SlayerSwap(ChatAlerts alerts) {
        this.alerts = alerts;
    }

    void tick(Minecraft mc) {
        boolean now = Widget.SLAYER_TIMER.fighting();
        if (now == fighting) return;
        fighting = now;
        if (mc.player == null || !Eclipse.CONFIG.on("slayer_alert", true)) return;
        if (now) {
            alerts.show(Component.literal("Slayer boss spawned").withColor(0xFFC46B));
            ChatAlerts.play(mc, "slayer_alert.sound", "Pling");
        }
        // Off is not a number.
        int slot = (int) Eclipse.CONFIG.number(now ? "slayer_alert.boss_slot" : "slayer_alert.quest_slot", 0);
        if (slot >= 1 && slot <= 9) mc.player.getInventory().setSelectedSlot(slot - 1);
    }
}
