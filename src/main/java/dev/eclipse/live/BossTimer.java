package dev.eclipse.live;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.world.BossEvent;

/** Times a boss fight for as long as its boss bar is up, then shows how long ago it ended. */
final class BossTimer {
    // shortcut: servers also use boss bars for other text, so only these and the names added in the menu count
    private static final Pattern LEVEL = Pattern.compile("^\\[[^]]*]\\s*");
    private static final Pattern HEALTH = Pattern.compile("\\s*[\\d(\\[].*$");
    private static final Pattern BOSS = Pattern.compile("(?i)dragon|wither|golem|boss|protector|warden|disturbed|rift slime");
    /** A bar can vanish for a moment when the server rebuilds it. */
    private static final long GONE_AFTER = 3000;
    // Reflection, because a mixin accessor could not be updated live.
    private static final Field BARS;

    static {
        try {
            BARS = BossHealthOverlay.class.getDeclaredField("events");
            BARS.setAccessible(true);
        } catch (NoSuchFieldException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /** A bar that goes with more health left than this is a boss you walked away from. */
    private static final float KILLED_BELOW = 0.1f;

    private final PhraseList more;
    /** Takes the boss and how long it took, gives back a word for the tile. */
    private final BiFunction<String, Long, String> killed;
    private float lastHealth;
    private String record = "";
    private String boss = "";
    private boolean fighting;
    private long started;
    private long lastSeen;

    BossTimer(PhraseList more, BiFunction<String, Long, String> killed) {
        this.more = more;
        this.killed = killed;
    }

    String update(Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        for (BossEvent event : bars(mc)) {
            String name = name(event.getName().getString());
            if (!name.isEmpty()) return update(name, event.getProgress(), now);
        }
        return update("", 0, now);
    }

    @SuppressWarnings("unchecked")
    static Collection<BossEvent> bars(Minecraft mc) {
        try {
            return ((Map<?, BossEvent>) BARS.get(mc.gui.getBossOverlay())).values();
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    String update(String seen, float health, long now) {
        if (!seen.isEmpty()) {
            if (!fighting || !seen.equals(boss) || now - lastSeen > GONE_AFTER) started = now;
            fighting = true;
            boss = seen;
            lastSeen = now;
            lastHealth = health;
            record = "";
            return boss + " " + SlayerTimer.time(now - started) + ", " + Math.max(1, Math.round(health * 100)) + "%";
        }
        if (boss.isEmpty()) return "-";
        if (fighting && now - lastSeen > GONE_AFTER) {
            fighting = false;
            if (lastHealth <= KILLED_BELOW) record = killed.apply(boss, lastSeen - started);
        }
        long ago = (now - lastSeen) / 1000;
        return boss + " " + SlayerTimer.time(lastSeen - started) + (fighting ? "" : (record.isEmpty() ? "" : ", " + record) + ", %d:%02d ago".formatted(ago / 60, ago % 60));
    }

    /** The boss without level or health, which may change during the fight. Empty when it is not a boss. */
    String name(String bar) {
        String name = HEALTH.matcher(LEVEL.matcher(Text.plain(bar)).replaceFirst("")).replaceFirst("").strip();
        return BOSS.matcher(name).find() || more.in(name) ? name : "";
    }
}
