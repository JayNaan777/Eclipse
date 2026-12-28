package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.client.ClientClockManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;

/** The weather and the time of day you see. The server does not notice either. */
final class Sky {
    private static final int DAY = 24_000;

    private ClientLevel level;
    /** What the server said last, for when this is switched off. */
    private float rain;
    private float thunder;
    private boolean dry;
    private long real;
    private long shown;
    private boolean fixed;

    void tick(Minecraft mc) {
        if (mc.level != level) {
            level = mc.level;
            dry = fixed = false;
            rain = thunder = 0;
        }
        if (level == null) return;
        weather(Eclipse.CONFIG.on("no_weather", false));
        if (fixed || Eclipse.CONFIG.on("sky_time", false)) time(Eclipse.CONFIG.on("sky_time", false));
    }

    private void weather(boolean clear) {
        if (!clear) {
            if (dry) {
                level.setRainLevel(rain);
                level.setThunderLevel(thunder);
            }
            dry = false;
            return;
        }
        // The server only tells changes, so what is there now is newer than what was kept.
        if (!dry || level.getRainLevel(1) > 0) rain = level.getRainLevel(1);
        if (!dry || level.getThunderLevel(1) > 0) thunder = level.getThunderLevel(1);
        dry = true;
        level.setRainLevel(0);
        level.setThunderLevel(0);
    }

    private void time(boolean wanted) {
        Object clock = ((Map<?, ?>) ServerText.read(ClientClockManager.class, "clocks", level.clockManager())).entrySet().stream()
            .filter(entry -> ((Holder<WorldClock>) entry.getKey()).is(WorldClocks.OVERWORLD)).map(Map.Entry::getValue).findFirst().orElse(null);
        if (clock == null) return;
        try {
            Field ticks = clock.getClass().getDeclaredField("totalTicks");
            ticks.setAccessible(true);
            long now = ticks.getLong(clock);
            real = fixed ? real(real, shown, now) : now;
            fixed = wanted;
            shown = wanted ? at(real, Settings.number("sky_time.hour", 12)) : real;
            ticks.setLong(clock, shown);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The server's time, from what the clock says after we had set it. A few ticks on is only the clock running. */
    static long real(long before, long shown, long now) {
        return now >= shown && now - shown <= 20 ? before + now - shown : now;
    }

    /** That hour on the same day. Minecraft's day starts at six. */
    static long at(long real, float hour) {
        return Math.floorDiv(real, DAY) * DAY + Math.floorMod(Math.round((hour - 6) * 1000), DAY);
    }
}
