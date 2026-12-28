package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Tells you once when your arrows run low, or a buff is about to end. */
final class Supplies {
    private static final Pattern LEFT = Pattern.compile("(?:\\d{1,6} ?[dhms]\\s*)+$");
    private static final long SOON = 60_000;
    private static final int EVERY = 20;

    private final ChatAlerts alerts;
    private final Set<String> told = new HashSet<>();
    private final Set<String> lasting = new HashSet<>();
    private long played = -1;
    private int before;
    private int ticks;

    Supplies(ChatAlerts alerts) {
        this.alerts = alerts;
    }

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        remind(mc, System.nanoTime() / 1_000_000);
        if (!Eclipse.CONFIG.on("supplies", true)) return;
        int arrows = Widget.INFO.arrows();
        int few = (int) Settings.number("supplies.arrows", 64);
        // Only on the way down, so a bow you just started to use says nothing.
        if (arrows < before && arrows <= few && before > few) warn(mc, arrows == 0 ? "No arrows left" : arrows + " arrows left");
        before = arrows;
        ending(mc, "Carrot buff", Widget.INFO.carrot());
        ending(mc, "Booster", Widget.INFO.booster());
        if (mc.player == null || !Eclipse.CONFIG.get("supplies.effects", "").equals("On")) return;
        for (var effect : mc.player.getActiveEffects()) {
            String name = Component.translatable(effect.getDescriptionId()).getString();
            if (ends(name, effect.isInfiniteDuration() ? Long.MAX_VALUE : effect.getDuration() * 50L)) warn(mc, name + " ends in a minute");
        }
    }

    /** Only once, and not for effects that are short from the start. */
    boolean ends(String effect, long left) {
        if (left <= SOON) return lasting.remove(effect);
        lasting.add(effect);
        return false;
    }

    private void remind(Minecraft mc, long now) {
        if (played < 0 || !Eclipse.CONFIG.on("break_reminder", false)) played = now;
        long every = (long) (Settings.number("break_reminder.every", 60) * 60_000);
        if (now - played < every || mc.player == null) return;
        played = now;
        alerts.show(Component.literal("You played for " + SkillXp.time(every / 3_600_000.0) + ", take a break").withColor(0x55FFFF));
        ChatAlerts.play(mc, "break_reminder.sound", "Bell");
    }

    private void ending(Minecraft mc, String what, String shown) {
        long left = left(shown);
        if (left == -1 || left > SOON) told.remove(what);
        else if (told.add(what)) warn(mc, what + " ends in a minute");
    }

    private void warn(Minecraft mc, String text) {
        alerts.show(Component.literal(text).withColor(0xFFC46B));
        ChatAlerts.play(mc, "supplies.sound", "Bell");
    }

    /** Milliseconds at the end of a text such as "Coin Booster 1h 20m", or -1. */
    static long left(String text) {
        Matcher found = LEFT.matcher(text.strip());
        return found.find() ? ForgeTimers.millis(found.group()) : -1;
    }
}
