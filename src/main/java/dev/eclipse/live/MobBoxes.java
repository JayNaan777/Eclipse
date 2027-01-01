package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Boxes around the Nukekubi heads of a Voidgloom and the parts of a dragon. Walls hide them. */
final class MobBoxes {
    private static final int EVERY = 4;

    private List<Entity> heads = List.of();
    private List<EnderDragon> dragons = List.of();
    private int ticks;

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        heads = List.of();
        dragons = List.of();
        if (mc.level == null || mc.player == null) return;
        boolean seraph = Eclipse.CONFIG.on("nukekubi", true) && Widget.SLAYER_TIMER.fighting() && Widget.INFO.sidebar().contains("seraph");
        boolean hitboxes = Eclipse.CONFIG.on("dragon_hitboxes", false);
        if (!seraph && !hitboxes) return;
        heads = new ArrayList<>();
        dragons = new ArrayList<>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (seraph && isHead(entity)) heads.add(entity);
            if (hitboxes && entity instanceof EnderDragon dragon) dragons.add(dragon);
        }
    }

    private static boolean isHead(Entity entity) {
        String name = NameTags.text(entity).toLowerCase(Locale.ROOT);
        if (name.contains("nukekubi")) return true;
        if (!(entity instanceof ArmorStand stand)) return false;
        var worn = stand.getItemBySlot(EquipmentSlot.HEAD);
        return worn.is(Items.PLAYER_HEAD) && (name.isEmpty() || worn.getHoverName().getString().toLowerCase(Locale.ROOT).contains("kubi"));
    }

    void draw(Minecraft mc) {
        if (heads.isEmpty() && dragons.isEmpty()) return;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            for (Entity head : heads) box(mc, head, 0xFF55FF);
            // Its parts are what a hit counts on, the big box around all of them is not.
            for (EnderDragon dragon : dragons) if (!dragon.isRemoved()) for (Entity part : dragon.getSubEntities()) Gizmos.cuboid(shown(mc, part), GizmoStyle.stroke(0xFFFFFFFF, 2));
        }
    }

    /** The line and the hitbox a module has as options, for what it found. Both are only drawn where you could see it yourself. */
    static void mark(Minecraft mc, Entity entity, String key, int colour) {
        if (!entity.isRemoved()) mark(mc, shown(mc, entity), key, colour);
    }

    static void mark(Minecraft mc, AABB box, String key, int colour) {
        if (isOn(key + ".line")) {
            var camera = mc.gameRenderer.getMainCamera();
            Gizmos.line(camera.position().add(new Vec3(camera.forwardVector())), box.getCenter(), 0xFF000000 | colour, 3);
        }
        if (isOn(key + ".hitbox")) Gizmos.cuboid(box, GizmoStyle.stroke(0xFF000000 | colour, 3));
    }

    /** Whether you could see any part of it. Not LivingEntity.hasLineOfSight, which stops at barriers and only looks for its eyes. */
    static boolean sees(Minecraft mc, Entity entity) {
        Vec3 from = mc.gameRenderer.getMainCamera().position();
        AABB box = entity.getBoundingBox();
        return Stream.of(entity.getEyePosition(), box.getCenter(), box.getBottomCenter().add(0, 0.1, 0))
            .anyMatch(to -> !BlockGetter.traverseBlocks(from, to, mc.level, (level, at) -> hides(level, at, from, to) ? true : null, level -> false));
    }

    /** Barriers and glass do not. Leaves do, or whatever is behind a tree would be marked. */
    private static boolean hides(Level level, BlockPos at, Vec3 from, Vec3 to) {
        BlockState state = level.getBlockState(at);
        return (state.canOcclude() || state.getBlock() instanceof LeavesBlock) && state.getCollisionShape(level, at).clip(from, to, at) != null;
    }

    static boolean marks(String key) {
        return isOn(key + ".line") || isOn(key + ".hitbox");
    }

    private static boolean isOn(String key) {
        return Eclipse.CONFIG.get(key, "On").equals("On");
    }

    private static void box(Minecraft mc, Entity entity, int colour) {
        if (entity.isRemoved()) return;
        Gizmos.cuboid(shown(mc, entity).inflate(0.05), GizmoStyle.strokeAndFill(0xFF000000 | colour, 2, 0x40000000 | colour));
    }

    /** Where it is in this frame, between two ticks. */
    static AABB shown(Minecraft mc, Entity entity) {
        return entity.getBoundingBox().move(entity.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)).subtract(entity.position()));
    }
}
