package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Boxes around the shiny nodes in the End. DragSim marks them with portal and witch particles a quarter of a block off their sides. */
final class EndNodes {
    private static final double OFF = 0.25;
    private static final double EXACT = 0.001;
    /** Of each kind, so that a passing Enderman is not enough. */
    private static final int ENOUGH = 3;
    private static final long LASTS = 5000;

    private static final class Node {
        private int portal;
        private int witch;
        private long last;
    }

    private final Map<BlockPos, Node> nodes = new HashMap<>();
    private Object level;

    void tick(Minecraft mc, long now) {
        if (level != mc.level || !Eclipse.CONFIG.on("end_nodes", true)) nodes.clear();
        level = mc.level;
        if (level == null || !Eclipse.CONFIG.on("end_nodes", true)) return;
        // New ones have not moved yet, so they are right where the server put them.
        for (NewParticles.Mote mote : NewParticles.of(mc, 0)) {
            BlockPos at = mote.kind() == NewParticles.Kind.ENCHANT ? null : node(mote.at());
            if (at == null || !minable(mc, at)) continue;
            Node node = nodes.computeIfAbsent(at, found -> new Node());
            if (mote.kind() == NewParticles.Kind.PORTAL) node.portal++;
            else node.witch++;
            node.last = now;
        }
        nodes.entrySet().removeIf(entry -> now - entry.getValue().last > LASTS || !minable(mc, entry.getKey()));
    }

    /** The block with a side a quarter of a block away from here, or null. */
    static BlockPos node(Vec3 at) {
        for (Direction side : Direction.values()) {
            double in = at.get(side.getAxis()) - Math.floor(at.get(side.getAxis()));
            double off = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? in : 1 - in;
            if (Math.abs(off - OFF) < EXACT) return BlockPos.containing(at).relative(side.getOpposite());
        }
        return null;
    }

    private static boolean minable(Minecraft mc, BlockPos at) {
        var state = mc.level.getBlockState(at);
        return state.is(Blocks.END_STONE) || state.is(Blocks.OBSIDIAN);
    }

    void draw(Minecraft mc) {
        if (nodes.isEmpty()) return;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            nodes.forEach((at, node) -> {
                if (node.portal >= ENOUGH && node.witch >= ENOUGH) Gizmos.cuboid(at, 0.01f, GizmoStyle.strokeAndFill(0xFFFF7A2F, 2, 0x40FF7A2F));
            });
        }
    }
}
