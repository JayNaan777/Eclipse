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
    private int before;
    private int ticks;

    Supplies(ChatAlerts alerts) {
        this.alerts = alerts;
    }

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0 || !Eclipse.CONFIG.on("supplies", true)) return;
        int arrows = Widget.INFO.arrows();
        int few = (int) Eclipse.CONFIG.number("supplies.arrows", 64);
        // Only on the way down, so a bow you just started to use says nothing.
        if (arrows < before && arrows <= few && before > few) warn(mc, arrows == 0 ? "No arrows left" : arrows + " arrows left");
        before = arrows;
        ending(mc, "Carrot buff", Widget.INFO.carrot());
        ending(mc, "Booster", Widget.INFO.booster());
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
