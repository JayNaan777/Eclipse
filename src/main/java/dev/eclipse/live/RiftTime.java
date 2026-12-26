package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** How long you can stay in the Rift, from the boss bar, and a warning when it runs out. */
final class RiftTime {
    /** "THE RIFT closes in 39:53", "THE RIFT is fraying - 3:14", then "GET OUT - 0:38". */
    private static final Pattern LEFT = Pattern.compile("(?i)(?:the rift|get out)\\b\\D*(\\d{1,3}):(\\d\\d)");
    private static final long GONE_AFTER = 5000;

    private int seconds = -1;
    private long seen;
    private boolean warned;

    void tick(Minecraft mc, ChatAlerts alerts) {
        long now = System.nanoTime() / 1_000_000;
        int low = (int) Eclipse.CONFIG.number("rift_alert.seconds", 30);
        boolean news = false;
        for (var bar : BossTimer.bars(mc)) news |= read(Text.uncoloured(bar.getName().getString()), low, now);
        if (!news || !Eclipse.CONFIG.on("rift_alert", true)) return;
        alerts.show(Component.literal("Use your Phoenix!").withColor(0xFF5555));
        ChatAlerts.play(mc, "rift_alert.sound", "Pling");
    }

    /** Whether it just got low. */
    boolean read(String bar, int limit, long now) {
        Matcher found = LEFT.matcher(bar);
        if (!found.find()) return false;
        seconds = Integer.parseInt(found.group(1)) * 60 + Integer.parseInt(found.group(2));
        seen = now;
        boolean low = seconds <= limit;
        boolean news = low && !warned;
        warned = low;
        return news;
    }

    /** Whether you are in there. */
    boolean inside(long now) {
        return seconds >= 0 && now - seen <= GONE_AFTER;
    }

    String text(long now) {
        return !inside(now) ? "" : "%d:%02d".formatted(seconds / 60, seconds % 60);
    }
}
