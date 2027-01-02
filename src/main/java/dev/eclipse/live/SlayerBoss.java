package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Outlines the slayer boss you spawned, and marks the beacons and the radiation of a Voidgloom. */
final class SlayerBoss {
    private static final int EVERY = 4;
    private static final int SIDE = 12;
    private static final int UP = 6;

    private final ChatAlerts alerts;
    private static final Pattern HEALTH = Pattern.compile("[\\d.,]+[kKMBT]?\\s*/\\s*[\\d.,]+[kKMBT]?|[\\d.,]+[kKMBT]?\\s*❤");

    /** What a Seraph's shield still takes. */
    private static final Pattern HITS = Pattern.compile("\\d+ Hits?\\b");

    private Entity boss;
    /** The same one, but only while you could see it yourself. */
    private Entity outlined;
    private final List<Guardian> beams = new ArrayList<>();
    /** How far the radiation lets you go from the boss. */
    private static final float SAFE = 15;
    /** What its tag says, such as "7.5B/15B". */
    private String health = "";
    private final Pace pace = new Pace();
    /** The most it had, for a tag that does not say how much that is. */
    private double most;
    private List<BlockPos> beacons = List.of();
    private int ticks;
    private final SlayerSpawn spawn = new SlayerSpawn();
    /** How long the box takes from where the boss appears to the boss, in milliseconds. */
    private static final float GLIDE = 600;
    /** Where the box came from, or null, and since when it is on its way. */
    private AABB from;
    private long left;

    SlayerBoss(ChatAlerts alerts) {
        this.alerts = alerts;
    }

    void tick(Minecraft mc) {
        spawn.tick(mc);
        if (mc.level == null || mc.player == null || !Widget.SLAYER_TIMER.fighting()) {
            boss = outlined = null;
            beams.clear();
            beacons = List.of();
            health = "";
            pace.clear();
            most = 0;
            from = null;
            HealthBars.boss = List.of();
            return;
        }
        if (ticks++ % EVERY != 0) return;
        boss = find(mc);
        health = boss == null ? "" : health(boss);
        HealthBars.boss = health.isEmpty() ? List.of() : List.of(bar(mc, System.nanoTime() / 1_000_000));
        // The outline shows through walls.
        outlined = boss != null && Eclipse.CONFIG.on("slayer_outline", true) && MobBoxes.sees(mc, boss) ? boss : null;
        if (outlined != null && spawn.take() instanceof AABB box) {
            from = box;
            left = System.nanoTime() / 1_000_000;
        }
        beams.clear();
        if (boss != null && Eclipse.CONFIG.on("slayer_beams", true)) for (Entity entity : mc.level.entitiesForRendering()) if (entity instanceof Guardian guardian && isBeam(guardian, boss)) beams.add(guardian);
        List<BlockPos> now = Eclipse.CONFIG.on("slayer_beacons", true) && Widget.INFO.sidebar().contains("seraph") ? beacons(mc) : List.of();
        if (!now.isEmpty() && beacons.isEmpty()) {
            alerts.show(Component.literal("Yang Glyph!").withColor(0xFF5555));
            ChatAlerts.play(mc, "slayer_beacons.sound", "Bell");
        }
        beacons = now;
    }

    private static Entity find(Minecraft mc) {
        String name = Pattern.quote(mc.getUser().getName());
        Pattern mine = Pattern.compile("(?i)(?<!\\w)(?:" + name + "'s slayer boss|spawned by: " + name + ")(?!\\w)");
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (mine.matcher(NameTags.text(entity)).find()) {
                Entity body = NameTags.body(mc, entity);
                // A boss made of something else than one mob is at least below its name.
                return body == null ? entity : body;
            }
        }
        return null;
    }

    /** From the texts above it. */
    static String health(Entity boss) {
        return boss.level().getEntities((Entity) null, boss.getBoundingBox().inflate(1, 4, 1), entity -> true).stream().map(entity -> health(NameTags.text(entity))).filter(text -> !text.isEmpty()).findFirst().orElse("");
    }

    static String health(String tag) {
        Matcher found = HEALTH.matcher(tag);
        if (!found.find()) return "";
        Matcher hits = HITS.matcher(tag);
        return found.group().replaceAll("\\s", "") + (hits.find() ? ", " + hits.group() : "");
    }

    /** "Boss 7.5B/15B, 30 Hits, 0:12 to go, 5m". */
    private HealthBars.Bar bar(Minecraft mc, long now) {
        String[] parts = health.split(", ", 2);
        double left = Text.amount(parts[0].split("/")[0].replace("\u2764", ""));
        most = Math.max(most, left);
        if (left >= 0) pace.add(left, now);
        return HealthBars.of("Boss", parts[0], most, (parts.length > 1 ? ", " + parts[1] : "") + pace.left(left, now) + ", " + Math.round(boss.distanceTo(mc.player)) + "m");
    }

    /** A radiation beam is an unseen guardian on top of the boss that aims at an unseen armor stand. */
    private static boolean isBeam(Guardian guardian, Entity boss) {
        if (!guardian.isInvisible() || !(guardian.getActiveAttackTarget() instanceof ArmorStand stand) || !stand.isInvisible()) return false;
        Vec3 away = guardian.position().subtract(boss.position());
        return away.horizontalDistance() < 1 && away.y > -1 && away.y < 5;
    }

    private static List<BlockPos> beacons(Minecraft mc) {
        List<BlockPos> found = new ArrayList<>();
        BlockPos at = mc.player.blockPosition();
        // The chunks have a list of their beacons, so not every block has to be looked at.
        for (int x = at.getX() - SIDE >> 4; x <= at.getX() + SIDE >> 4; x++) for (int z = at.getZ() - SIDE >> 4; z <= at.getZ() + SIDE >> 4; z++) {
            for (BlockEntity each : mc.level.getChunk(x, z).getBlockEntities().values()) {
                BlockPos away = each.getBlockPos().subtract(at);
                if (each instanceof BeaconBlockEntity && Math.abs(away.getX()) <= SIDE && Math.abs(away.getY()) <= UP && Math.abs(away.getZ()) <= SIDE) found.add(each.getBlockPos());
            }
        }
        return found;
    }

    void look(Entity entity, EntityRenderState state) {
        if (entity == outlined) state.outlineColor = 0xFFFFC46B;
    }

    /** Around the boss, and before that where it will appear. Null without either. */
    private AABB box(Minecraft mc) {
        if (!Eclipse.CONFIG.on("slayer_outline", true) || !MobBoxes.marks("slayer_outline")) return null;
        if (outlined == null || outlined.isRemoved()) return spawn.box();
        AABB there = MobBoxes.shown(mc, outlined);
        if (!(outlined instanceof LivingEntity) || outlined instanceof ArmorStand) there = AABB.ofSize(there.getCenter().subtract(0, 2, 0), 2, 3, 2);
        return from == null ? there : between(from, there, (System.nanoTime() / 1_000_000 - left) / GLIDE);
    }

    /** From one box at 0 to another at 1, slow at both ends. */
    static AABB between(AABB from, AABB to, float way) {
        double part = Mth.smoothstep(Math.clamp(way, 0, 1));
        return new AABB(from.getMinPosition().lerp(to.getMinPosition(), part), from.getMaxPosition().lerp(to.getMaxPosition(), part));
    }

    void draw(Minecraft mc) {
        AABB box = box(mc);
        if (beacons.isEmpty() && beams.isEmpty() && box == null) return;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            float part = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            if (box != null) MobBoxes.mark(mc, box, "slayer_outline", 0xFFC46B);
            for (Guardian beam : beams) {
                if (beam.isRemoved() || beam.getActiveAttackTarget() == null) continue;
                Entity target = beam.getActiveAttackTarget();
                Gizmos.line(beam.getEyePosition(part), target.getPosition(part).add(0, target.getBbHeight() / 2, 0), 0xFFFF26CB, 5);
            }
            if (!beams.isEmpty() && boss != null) Gizmos.circle(boss.getPosition(part).add(0, 0.05, 0), SAFE, GizmoStyle.stroke(0xFFFF26CB, 3));
            for (BlockPos beacon : beacons) Gizmos.cuboid(beacon, 0.01f, GizmoStyle.strokeAndFill(0xFFFF5555, 3, 0x60FF5555)).setAlwaysOnTop();
        }
    }
}
