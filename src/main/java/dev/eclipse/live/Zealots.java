package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;

/** Counts the Zealots you kill, and how many since a special one. */
final class Zealots {
    private static final String SINCE = "zealots.since";
    private static final int EVERY = 4;
    private static final double NEAR = 16;
    private static final long IDLE = 300_000;
    private static final long GUESSED = 1_500;
    private static final long SAVE_EVERY = 10_000;

    /** Living ones near you, and whether they are special. */
    private final Map<LivingEntity, Boolean> alive = new HashMap<>();
    private int kills;
    private int since = Math.round(Settings.number(SINCE, 0));
    private long last;
    private boolean unsaved;
    private long saved;
    private int ticks;
    /** Whether DragSim itself tells the kills, so nobody has to guess. */
    private boolean told;

    String update(Minecraft mc, long now) {
        if (mc.level == null || mc.player == null) alive.clear();
        else if (ticks++ % EVERY == 0) look(mc, now);
        return kills == 0 || now - last > IDLE ? "" : kills + ", " + since + " since special";
    }

    void toldNothing() {
        told = false;
    }

    /** DragSim says that you killed this one. */
    void told(String mob, long now) {
        if (!mob.contains("zealot")) return;
        boolean first = !told;
        told = true;
        // The first one could be counted already.
        if (first && kills > 0 && now - last < GUESSED) return;
        killed(mob.contains("special"), now);
        Widget.TRACKERS.killed(Trackers.Kind.ZEALOTS, 1, now);
    }

    private void killed(boolean special, long now) {
        kills++;
        since = special ? 0 : since + 1;
        last = now;
        Eclipse.CONFIG.set(SINCE, since);
        unsaved = true;
    }

    private void look(Minecraft mc, long now) {
        // shortcut: you get Combat XP and it died near you, so a Zealot someone else kills beside you counts too
        boolean fighting = SkillXp.actionBar(mc).contains(" Combat (");
        int before = kills;
        for (var each = alive.entrySet().iterator(); each.hasNext();) {
            var zealot = each.next();
            if (zealot.getKey().isDeadOrDying()) {
                each.remove();
                if (told || !fighting || zealot.getKey().distanceToSqr(mc.player) > NEAR * NEAR) continue;
                killed(zealot.getValue(), now);
            } else if (zealot.getKey().isRemoved()) {
                each.remove();
            }
        }
        if (kills > before) Widget.TRACKERS.killed(Trackers.Kind.ZEALOTS, kills - before, now);
        // Not at every kill, because the game waits for the disk.
        if (unsaved && now - saved > SAVE_EVERY) {
            unsaved = false;
            saved = now;
            Settings.save();
        }
        for (Entity tag : mc.level.entitiesForRendering()) {
            if (tag.distanceToSqr(mc.player) > 4 * NEAR * NEAR) continue;
            String name = NameTags.text(tag).toLowerCase(Locale.ROOT);
            // In the Rift names are written backwards.
            if (!name.contains("zealot") && !name.contains("tolaez")) continue;
            if (NameTags.mob(tag, EnderMan.class::isInstance) instanceof LivingEntity mob) alive.putIfAbsent(mob, name.contains("special") || name.contains("laiceps"));
        }
    }
}
