package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Lines in your colour around the block you point at. */
final class BlockOutline {
    private BlockOutline() {}

    static void draw(Minecraft mc) {
        if (!Eclipse.CONFIG.on("block_outline", false) || mc.level == null || mc.player == null || mc.options.hideGui || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        // shortcut: one box around the whole block, also for stairs and fences
        var shape = mc.level.getBlockState(hit.getBlockPos()).getShape(mc.level, hit.getBlockPos(), CollisionContext.of(mc.player));
        if (shape.isEmpty()) return;
        int colour = Shade.named(Eclipse.CONFIG.get("block_outline.colour", "")).from;
        int fill = Math.round(Settings.number("block_outline.fill", 15) * 2.55f) << 24 | colour;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            Gizmos.cuboid(shape.bounds().move(hit.getBlockPos()).inflate(0.003), GizmoStyle.strokeAndFill(0xFF000000 | colour, Settings.number("block_outline.width", 3), fill));
        }
    }
}
