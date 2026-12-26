package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Items;

/** Boxes around zombies in the Crypts and the Nukekubi heads of a Voidgloom. Walls hide them. */
final class MobBoxes {
    private static final int EVERY = 4;

    private List<Entity> zombies = List.of();
    private List<Entity> heads = List.of();
    private int ticks;

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        zombies = List.of();
        heads = List.of();
        if (mc.level == null || mc.player == null) return;
        boolean crypts = Eclipse.CONFIG.on("crypt_zombies", false) && Widget.INFO.area().toLowerCase(Locale.ROOT).startsWith("crypts");
        boolean seraph = Eclipse.CONFIG.on("nukekubi", true) && Widget.SLAYER_TIMER.fighting() && Widget.INFO.sidebar().contains("seraph");
        if (!crypts && !seraph) return;
        zombies = new ArrayList<>();
        heads = new ArrayList<>();
        float range = Eclipse.CONFIG.number("crypt_zombies.range", 30);
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (crypts && entity instanceof Zombie zombie && zombie.isAlive() && zombie.distanceToSqr(mc.player) < range * range) zombies.add(entity);
            if (seraph && isHead(entity)) heads.add(entity);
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
        if (zombies.isEmpty() && heads.isEmpty()) return;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            for (Entity zombie : zombies) box(mc, zombie, 0x55FF55);
            for (Entity head : heads) box(mc, head, 0xFF55FF);
        }
    }

    private static void box(Minecraft mc, Entity entity, int colour) {
        if (entity.isRemoved()) return;
        var moved = entity.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)).subtract(entity.position());
        Gizmos.cuboid(entity.getBoundingBox().move(moved).inflate(0.05), GizmoStyle.strokeAndFill(0xFF000000 | colour, 2, 0x40000000 | colour));
    }
}
