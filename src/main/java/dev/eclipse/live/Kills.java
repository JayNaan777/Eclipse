package dev.eclipse.live;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ObjLongConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Counts what you kill, by the name above the mob, and how many that makes per hour. */
final class Kills implements TextList {
    private static final class Count {
        int kills;
        /** Of the farming you are doing now, after the first kill. */
        int recent;
        long since;
        long last;
    }

    /** "[Lv55] Zealot 13k/13k❤". */
    private static final Pattern TAG = Pattern.compile("(?:.*\\[Lv ?\\d+] ?)?[^A-Za-z]*([A-Za-z][A-Za-z' -]*[A-Za-z]).*");
    private static final int EVERY = 4;
    private static final int NAMES_EVERY = 12;
    private static final double NEAR = 16;
    private static final long IDLE = 300_000;
    /** Before this, two quick kills would look like thousands per hour. */
    private static final long RATE_AFTER = 30_000;

    private final ObjLongConsumer<String> killed;
    private final Map<LivingEntity, String> alive = new HashMap<>();
    private final Map<String, Count> counts = new HashMap<>();
    private String current = "";
    private int ticks;

    Kills() {
        killed = this::add;
    }

    /** Only tells of each kill. */
    Kills(ObjLongConsumer<String> killed) {
        this.killed = killed;
    }

    void restart() {
        alive.clear();
        counts.clear();
        current = "";
    }

    void tick(Minecraft mc, long now) {
        if (mc.level == null || mc.player == null) {
            alive.clear();
            return;
        }
        if (ticks++ % EVERY != 0) return;
        // shortcut: you get Combat XP and it died near you, so what someone else kills beside you counts too
        boolean fighting = SkillXp.actionBar(mc).contains(" Combat (");
        alive.entrySet().removeIf(mob -> {
            if (mob.getKey().isDeadOrDying() && fighting && mob.getKey().distanceToSqr(mc.player) <= NEAR * NEAR) killed.accept(mob.getValue(), now);
            return mob.getKey().isDeadOrDying() || mob.getKey().isRemoved();
        });
        if (ticks % NAMES_EVERY != 1) return;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity.distanceToSqr(mc.player) > 4 * NEAR * NEAR) continue;
            if (entity instanceof Mob mob && mob.isAlive()) alive.putIfAbsent(mob, mob.getType().getDescription().getString());
            String name = name(NameTags.text(entity));
            if (!name.isEmpty() && NameTags.mob(entity, Mob.class::isInstance) instanceof LivingEntity mob) alive.put(mob, name);
        }
    }

    /** The mob in a text above it, or empty when the text is something else. */
    static String name(String tag) {
        if (!tag.contains("[Lv") && !tag.contains("❤")) return "";
        Matcher found = TAG.matcher(tag);
        return found.matches() ? found.group(1) : "";
    }

    void add(String mob, long now) {
        Count count = counts.computeIfAbsent(mob, name -> new Count());
        if (count.kills == 0 || now - count.last > IDLE) {
            count.since = now;
            count.recent = 0;
        } else {
            count.recent++;
        }
        count.kills++;
        count.last = now;
        current = mob;
    }

    String text(long now) {
        Count count = counts.get(current);
        return count == null || now - count.last > IDLE ? "" : line(current, count);
    }

    private static String line(String mob, Count count) {
        long time = count.last - count.since;
        return mob + " " + "%,d".formatted(count.kills) + (time < RATE_AFTER ? "" : ", " + DamageNumbers.compact(count.recent * 3_600_000L / time) + "/h");
    }

    @Override
    public List<String> phrases() {
        return counts.entrySet().stream().sorted(Comparator.comparingInt(entry -> -entry.getValue().kills)).map(entry -> line(entry.getKey(), entry.getValue())).toList();
    }

    /** Only kills add to it. */
    @Override
    public boolean canAdd() {
        return false;
    }

    @Override
    public boolean add(String text) {
        return false;
    }

    @Override
    public void remove(String line) {
        counts.entrySet().removeIf(entry -> line(entry.getKey(), entry.getValue()).equals(line));
    }
}
