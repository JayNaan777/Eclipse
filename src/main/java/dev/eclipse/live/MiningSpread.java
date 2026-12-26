package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Learns which blocks break together with the one you mine, and outlines them on the next one. */
final class MiningSpread {
    private static final int REACH = 2;
    /** Blocks that go with it can follow a moment later. */
    private static final int WAIT = 4;

    /** How often a neighbour was there, and how often it went too. */
    static final class Seen {
        int there;
        int went;

        void add(boolean gone) {
            // Half of what is old, so new gear shows after a few blocks.
            if (there >= 8) {
                there /= 2;
                went /= 2;
            }
            there++;
            if (gone) went++;
        }

        boolean usual() {
            return there >= 3 && went * 2 >= there;
        }
    }

    /** For the side you mine from, by how far away the neighbour is. */
    private final Map<Direction, Map<BlockPos, Seen>> learned = new EnumMap<>(Direction.class);
    /** Kinds of blocks that were seen breaking. Others around them do not count. */
    private final Set<Block> minable = new HashSet<>();
    private final Map<BlockPos, Block> before = new HashMap<>();
    private BlockPos mined;
    private Direction side;
    private int broken;

    void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null || !Eclipse.CONFIG.on("mining_spread", true)) {
            mined = null;
            return;
        }
        if (mined != null && gone(mc.level.getBlockState(mined)) && ++broken > WAIT) {
            learn(mc);
            mined = null;
        }
        BlockHitResult aimed = aimed(mc);
        // While the last one is still settling, its neighbours must stay as they were noted.
        if (broken > 0 && mined != null || aimed == null || !mc.options.keyAttack.isDown() || aimed.getBlockPos().equals(mined) && aimed.getDirection() == side) return;
        mined = aimed.getBlockPos().immutable();
        side = aimed.getDirection();
        broken = 0;
        before.clear();
        for (BlockPos near : BlockPos.withinManhattan(mined, REACH, REACH, REACH)) {
            BlockState state = mc.level.getBlockState(near);
            if (!gone(state)) before.put(near.immutable(), state.getBlock());
        }
    }

    private void learn(Minecraft mc) {
        before.forEach((at, block) -> {
            if (gone(mc.level.getBlockState(at))) minable.add(block);
        });
        var neighbours = learned.computeIfAbsent(side, any -> new HashMap<>());
        before.forEach((at, block) -> {
            if (!at.equals(mined) && minable.contains(block)) neighbours.computeIfAbsent(at.subtract(mined), any -> new Seen()).add(gone(mc.level.getBlockState(at)));
        });
    }

    /** DragSim puts bedrock where a block was mined. */
    private static boolean gone(BlockState state) {
        return state.isAir() || state.is(Blocks.BEDROCK);
    }

    /** What you point at with a mining tool, or null. */
    private static BlockHitResult aimed(Minecraft mc) {
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK || gone(mc.level.getBlockState(hit.getBlockPos()))) return null;
        var held = mc.player.getMainHandItem();
        String name = Text.clean(held.getHoverName().getString());
        return held.is(ItemTags.PICKAXES) || name.contains("drill") || name.contains("pickaxe") ? hit : null;
    }

    /** What would break together with the block you point at. */
    private List<BlockPos> spread(Minecraft mc) {
        BlockHitResult aimed = mc.player == null || mc.screen != null || !Eclipse.CONFIG.on("mining_spread", true) ? null : aimed(mc);
        if (aimed == null) return List.of();
        return learned.getOrDefault(aimed.getDirection(), Map.of()).entrySet().stream().filter(entry -> entry.getValue().usual()).map(entry -> aimed.getBlockPos().offset(entry.getKey()))
            .filter(at -> minable.contains(mc.level.getBlockState(at).getBlock())).toList();
    }

    void draw(Minecraft mc) {
        var spread = learned.isEmpty() ? List.<BlockPos>of() : spread(mc);
        if (spread.isEmpty()) return;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            for (BlockPos at : spread) Gizmos.cuboid(at, 0.002f, GizmoStyle.stroke(0xFF55FF88, 2));
        }
    }
}
