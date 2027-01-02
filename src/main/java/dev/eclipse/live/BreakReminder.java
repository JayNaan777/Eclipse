package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Tells you to rest after you played for a while. */
final class BreakReminder {
    private final ChatAlerts alerts;
    private long played = -1;

    BreakReminder(ChatAlerts alerts) {
        this.alerts = alerts;
    }

    void tick(Minecraft mc, long now) {
        if (played < 0 || !Eclipse.CONFIG.on("break_reminder", false)) played = now;
        long every = (long) (Settings.number("break_reminder.every", 60) * 60_000);
        if (now - played < every || mc.player == null) return;
        played = now;
        alerts.show(Component.literal("You played for " + SkillXp.time(every / 3_600_000.0) + ", take a break").withColor(0x55FFFF));
        ChatAlerts.play(mc, "break_reminder.sound", "Bell");
    }
}
