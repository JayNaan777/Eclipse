package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class MiningTest {
    @Test
    void findsTheNodeBesideAParticle() {
        BlockPos node = new BlockPos(-5, 60, 7);
        assertEquals(node, EndNodes.node(new Vec3(-4.4, 61.25, 7.6)));
        assertEquals(node, EndNodes.node(new Vec3(-4.4, 59.75, 7.6)));
        assertEquals(node, EndNodes.node(new Vec3(-3.75, 60.4, 7.6)));
        assertEquals(node, EndNodes.node(new Vec3(-5.25, 60.4, 7.6)));
        assertEquals(node, EndNodes.node(new Vec3(-4.4, 60.4, 8.25)));
        assertEquals(node, EndNodes.node(new Vec3(-4.4, 60.4, 6.75)));
        assertNull(EndNodes.node(new Vec3(0.4, 60.4, 0.6)));
    }

    @Test
    void findsTheNodeUnderACloud() {
        BlockPos node = new BlockPos(-563, 99, -278);
        assertEquals(node, EndNodes.under(new Vec3(-562.5, 100.1, -277.5)));
        assertEquals(node, EndNodes.under(new Vec3(-562.9, 100.5, -277.1)));
        assertEquals(node, EndNodes.under(new Vec3(-562.1, 99.7, -277.9)));
    }

    @Test
    void learnsAndForgets() {
        MiningSpread.Seen seen = new MiningSpread.Seen();
        seen.add(true);
        seen.add(true);
        assertFalse(seen.usual());
        for (int i = 0; i < 20; i++) seen.add(true);
        assertTrue(seen.usual());
        for (int i = 0; i < 8; i++) seen.add(false);
        assertFalse(seen.usual());
    }
}
