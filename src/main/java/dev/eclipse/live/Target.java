package dev.eclipse.live;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** The mob you look at, and for a moment the last one. */
final class Target {
    private static final double FAR = 32;
    private static final long STAYS = 3000;

    static List<HealthBars.Bar> bars = List.of();
    private static LivingEntity mob;
    private static long seen;
    /** The most it had, for a tag that does not say how much that is. */
    private static double most;

    private Target() {}

    static String update(Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        LivingEntity at = mc.player == null || mc.level == null ? null : at(mc);
        if (at != null) {
            if (at != mob) most = 0;
            mob = at;
            seen = now;
        }
        if (mob != null && (mc.level != mob.level() || !mob.isAlive() || now - seen > STAYS)) mob = null;
        bars = mob == null ? List.of() : List.of(bar(mob));
        return mob == null ? "" : bars.getFirst().text();
    }

    /** Not through walls. */
    private static LivingEntity at(Minecraft mc) {
        Vec3 eye = mc.player.getEyePosition();
        Vec3 way = mc.player.getLookAngle().scale(FAR);
        Vec3 end = mc.level.clip(new ClipContext(eye, eye.add(way), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getLocation();
        var hit = ProjectileUtil.getEntityHitResult(mc.player, eye, end, mc.player.getBoundingBox().expandTowards(way).inflate(1), other -> other instanceof LivingEntity body && !(other instanceof ArmorStand) && body.isAlive(), eye.distanceToSqr(end));
        // Somebody who plays has no health above them.
        return hit == null || !(hit.getEntity() instanceof LivingEntity body) || body instanceof Player && SlayerBoss.health(body).isEmpty() ? null : body;
    }

    private static HealthBars.Bar bar(LivingEntity mob) {
        String said = SlayerBoss.health(mob);
        String[] parts = (said.isEmpty() ? Math.round(mob.getHealth()) + "/" + Math.round(mob.getMaxHealth()) : said).split(", ", 2);
        most = Math.max(most, Text.amount(parts[0].split("/")[0].replace("\u2764", "")));
        return HealthBars.of(name(mob), parts[0], most, parts.length > 1 ? ", " + parts[1] : "");
    }

    /** From the texts above it. */
    private static String name(LivingEntity mob) {
        return mob.level().getEntities((Entity) null, mob.getBoundingBox().inflate(1, 4, 1), other -> true).stream().map(other -> MarkedMobs.bare(NameTags.text(other))).filter(name -> !name.isEmpty()).findFirst()
            .orElseGet(() -> mob.getType().getDescription().getString());
    }
}
