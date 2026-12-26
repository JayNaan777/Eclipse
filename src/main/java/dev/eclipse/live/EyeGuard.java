package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Ignores clicks on an altar for a moment after you put an eye in, so a second click does not take it out again. */
final class EyeGuard {
    private static final long GUARDED = 900;

    private BlockPos placed;
    private long until;

    void beforeKeys(Minecraft mc, long now) {
        if (mc.player == null || mc.screen != null || !Eclipse.CONFIG.on("eye_guard", true)) return;
        BlockPos at = target(mc.hitResult);
        if (at == null) return;
        KeyMapping use = mc.options.keyUse;
        if (now < until && same(at, placed)) {
            // Both, so nothing is left out by a short circuit.
            if (ignore(use) | ignore(mc.options.keyAttack)) until = now + GUARDED;
        } else if (pressed(use) && Text.plain(mc.player.getMainHandItem().getHoverName().getString()).endsWith(" Eye")) {
            placed = at;
            until = now + GUARDED;
        }
    }

    private static BlockPos target(HitResult hit) {
        if (hit instanceof EntityHitResult entity) return entity.getEntity().blockPosition();
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block.getBlockPos().immutable() : null;
    }

    /** The altar, or what sits on it. */
    static boolean same(BlockPos a, BlockPos b) {
        return a.getX() == b.getX() && a.getZ() == b.getZ() && Math.abs(a.getY() - b.getY()) <= 1;
    }

    private static boolean pressed(KeyMapping key) {
        return key.isDown() || (int) ServerText.read(KeyMapping.class, "clickCount", key) > 0;
    }

    /** Whether there was a click to ignore. */
    private static boolean ignore(KeyMapping key) {
        boolean pressed = pressed(key);
        while (key.consumeClick()) {}
        // Holding the button clicks again and again.
        key.setDown(false);
        return pressed;
    }
}
