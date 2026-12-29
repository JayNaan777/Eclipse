package dev.eclipse.live;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;

/** A way you can walk: along the ground, a block up at a time, down a few, and around everything else. */
final class Footpath {
    private static final int DROP = 8;
    private static final double THERE = 3;
    private static final int FAR = 24;
    // shortcut: gives up after this many spots and ends at the closest one, raise it if far stars get only half a way
    private static final int MOST = 4000;

    private record Step(BlockPos at, double cost, double rank) {}

    private Footpath() {}

    /** From where you stand to beside the goal, or as close as it gets. */
    static List<BlockPos> find(Predicate<BlockPos> solid, BlockPos from, BlockPos to) {
        // Half a block, such as a slab, is in the spot you stand in.
        BlockPos start = land(solid, solid.test(from) ? from.above() : from);
        if (start == null) return List.of();
        Map<BlockPos, BlockPos> before = new HashMap<>();
        Map<BlockPos, Double> costs = new HashMap<>();
        PriorityQueue<Step> open = new PriorityQueue<>(Comparator.comparingDouble(Step::rank));
        costs.put(start, 0.0);
        open.add(new Step(start, 0, 0));
        BlockPos best = start;
        for (int looked = 0; looked < MOST && !open.isEmpty() && !best.closerThan(to, THERE); looked++) {
            Step step = open.poll();
            BlockPos at = step.at;
            if (step.cost > costs.get(at)) continue;
            if (at.distSqr(to) < best.distSqr(to)) best = at;
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && z == 0) continue;
                    boolean corner = x != 0 && z != 0;
                    if (corner && !(free(solid, at.offset(x, 0, 0)) && free(solid, at.offset(0, 0, z)))) continue;
                    BlockPos next = next(solid, at, at.offset(x, 0, z));
                    if (next == null) continue;
                    double cost = step.cost + (corner ? 1.41 : 1) + Math.abs(next.getY() - at.getY()) * 0.5;
                    if (cost >= costs.getOrDefault(next, Double.MAX_VALUE)) continue;
                    costs.put(next, cost);
                    before.put(next, at);
                    // Leaning towards the goal looks at far fewer spots for a way that is hardly longer.
                    open.add(new Step(next, cost, cost + 1.2 * Math.sqrt(next.distSqr(to))));
                }
            }
        }
        LinkedList<BlockPos> way = new LinkedList<>();
        for (BlockPos at = best; at != null; at = before.get(at)) way.addFirst(at);
        return straight(solid, way);
    }

    /** Without the corners you can walk past. */
    private static List<BlockPos> straight(Predicate<BlockPos> solid, List<BlockPos> way) {
        List<BlockPos> all = new ArrayList<>(way);
        List<BlockPos> turns = new ArrayList<>(List.of(all.getFirst()));
        for (int at = 0, next; at < all.size() - 1; at = next) {
            next = at + 1;
            while (next + 1 < all.size() && next - at < FAR && clear(solid, all.get(at), all.get(next + 1))) next++;
            turns.add(all.get(next));
        }
        return turns;
    }

    /** Flat ground and nothing in the way, also not beside your shoulders. */
    private static boolean clear(Predicate<BlockPos> solid, BlockPos from, BlockPos to) {
        if (from.getY() != to.getY()) return false;
        int steps = 2 * Math.max(Math.abs(to.getX() - from.getX()), Math.abs(to.getZ() - from.getZ()));
        for (int i = 1; i < steps; i++) {
            double x = from.getX() + 0.5 + (to.getX() - from.getX()) * (double) i / steps;
            double z = from.getZ() + 0.5 + (to.getZ() - from.getZ()) * (double) i / steps;
            for (int side = 0; side < 4; side++) {
                BlockPos at = BlockPos.containing(x + (side < 2 ? -0.3 : 0.3), from.getY(), z + (side % 2 == 0 ? -0.3 : 0.3));
                if (!free(solid, at) || !solid.test(at.below())) return false;
            }
        }
        return true;
    }

    /** Where you end up beside a spot, or null when you cannot go there. */
    private static BlockPos next(Predicate<BlockPos> solid, BlockPos at, BlockPos beside) {
        if (free(solid, beside)) return land(solid, beside);
        return solid.test(beside) && free(solid, beside.above()) && !solid.test(at.above(2)) ? beside.above() : null;
    }

    private static BlockPos land(Predicate<BlockPos> solid, BlockPos at) {
        for (int down = 0; down <= DROP; down++) if (solid.test(at.below(down + 1))) return at.below(down);
        return null;
    }

    /** Room for feet and head. */
    private static boolean free(Predicate<BlockPos> solid, BlockPos at) {
        return !solid.test(at) && !solid.test(at.above());
    }
}
