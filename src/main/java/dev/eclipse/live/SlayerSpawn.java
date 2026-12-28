package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Marks where your slayer boss is about to appear. DragSim throws enchant, portal and witch particles there right after its warning. */
final class SlayerSpawn {
    /** Ticks from the warning until the particles are there, and until the boss is. */
    private static final int LOOK = 4;
    private static final int THERE = 30;
    private static final double RANGE = 30;
    private static final double CLOSE = 2;

    private int ticks = THERE;
    private boolean fighting;
    private Vec3 spot;

    void tick(Minecraft mc) {
        boolean now = mc.player != null && Widget.SLAYER_TIMER.fighting();
        if (now && !fighting) ticks = 0;
        fighting = now;
        if (!now || ticks >= THERE) {
            spot = null;
            return;
        }
        if (++ticks != LOOK || !Eclipse.CONFIG.on("slayer_spawn", true)) return;
        Vec3 found = thickest(NewParticles.of(mc, LOOK + 2).stream().filter(mote -> mote.at().closerThan(mc.player.position(), RANGE)).toList());
        if (found == null) return;
        // The particles float, the boss stands.
        spot = mc.level.clip(new ClipContext(found, found.subtract(0, 10, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)).getLocation();
    }

    /** The middle of the place with the most particles of all three kinds, or null. */
    static Vec3 thickest(List<NewParticles.Mote> motes) {
        Vec3 best = null;
        int most = 2;
        for (NewParticles.Mote centre : motes) {
            var near = motes.stream().filter(mote -> mote.at().closerThan(centre.at(), CLOSE)).toList();
            // Endermen and enchanting tables have only one of them.
            int score = Arrays.stream(NewParticles.Kind.values()).mapToInt(kind -> (int) near.stream().filter(mote -> mote.kind() == kind).count()).min().orElse(0);
            if (score <= most) continue;
            most = score;
            best = near.stream().map(NewParticles.Mote::at).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / near.size());
        }
        return best;
    }

    void draw(Minecraft mc) {
        if (spot == null) return;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            Gizmos.cuboid(new AABB(spot, spot).inflate(0.7, 0, 0.7).expandTowards(0, 3, 0), GizmoStyle.strokeAndFill(0xFF55FFFF, 3, 0x3055FFFF));
        }
    }
}
