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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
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
    private List<BlockPos> beacons = List.of();
    private int ticks;

    SlayerBoss(ChatAlerts alerts) {
        this.alerts = alerts;
    }

    void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null || !Widget.SLAYER_TIMER.fighting()) {
            boss = outlined = null;
            beams.clear();
            beacons = List.of();
            health = "";
            return;
        }
        if (ticks++ % EVERY != 0) return;
        boss = find(mc);
        health = boss == null ? "" : health(boss);
        // The outline shows through walls.
        outlined = boss != null && Eclipse.CONFIG.on("slayer_outline", true) && mc.player.hasLineOfSight(boss) ? boss : null;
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
            if (mine.matcher(NameTags.text(entity)).find()) return NameTags.mob(entity, other -> other != mc.player);
        }
        return null;
    }

    /** From the texts above it. */
    private static String health(Entity boss) {
        return boss.level().getEntities((Entity) null, boss.getBoundingBox().inflate(1, 4, 1), entity -> true).stream().map(entity -> health(NameTags.text(entity))).filter(text -> !text.isEmpty()).findFirst().orElse("");
    }

    static String health(String tag) {
        Matcher found = HEALTH.matcher(tag);
        if (!found.find()) return "";
        Matcher hits = HITS.matcher(tag);
        return found.group().replaceAll("\\s", "") + (hits.find() ? ", " + hits.group() : "");
    }

    /** Its health and how far away it is, or an empty text. */
    String health(Minecraft mc) {
        return health.isEmpty() || boss == null || mc.player == null ? health : health + ", " + Math.round(boss.distanceTo(mc.player)) + "m";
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

    void draw(Minecraft mc) {
        boolean line = outlined != null && !outlined.isRemoved() && Eclipse.CONFIG.get("slayer_outline.line", "").equals("On");
        if (beacons.isEmpty() && beams.isEmpty() && !line) return;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            float part = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            if (line) {
                var camera = mc.gameRenderer.getMainCamera();
                Vec3 middle = outlined.getPosition(part).add(0, outlined.getBbHeight() / 2, 0);
                Gizmos.line(camera.position().add(new Vec3(camera.forwardVector())), middle, 0xFFFFC46B, 3);
            }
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
