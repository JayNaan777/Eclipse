package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Lines in your colour around the block you point at. */
final class BlockOutline {
    private BlockOutline() {}

    static void draw(Minecraft mc) {
        if (!Eclipse.CONFIG.on("block_outline", false) || mc.level == null || mc.player == null || mc.options.hideGui || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        var shape = mc.level.getBlockState(hit.getBlockPos()).getShape(mc.level, hit.getBlockPos(), CollisionContext.of(mc.player));
        if (shape.isEmpty()) return;
        int colour = Shade.named(Eclipse.CONFIG.get("block_outline.colour", "")).from;
        int fill = Math.round(Settings.number("block_outline.fill", 15) * 2.55f) << 24 | colour;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            float width = Settings.number("block_outline.width", 3);
            Vec3 at = Vec3.atLowerCornerOf(hit.getBlockPos());
            Vec3 middle = shape.bounds().getCenter();
            shape.forAllEdges((x, y, z, toX, toY, toZ) -> Gizmos.line(at.add(outside(x, y, z, middle)), at.add(outside(toX, toY, toZ, middle)), 0xFF000000 | colour, width));
            for (var box : shape.toAabbs()) Gizmos.cuboid(box.move(at).inflate(0.003), GizmoStyle.fill(fill));
        }
    }

    /** A little away from the block, so the lines do not sink into it. */
    private static Vec3 outside(double x, double y, double z, Vec3 middle) {
        return new Vec3(x, y, z).subtract(middle).scale(1.006).add(middle);
    }
}
