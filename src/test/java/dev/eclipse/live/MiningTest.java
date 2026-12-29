package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Predicate;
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

    /** A floor at height 63 with a wall, which has a gap, and a hole behind it. */
    @Test
    void walksAroundWallsAndHoles() {
        Predicate<BlockPos> solid = at -> at.getY() <= 63 && !(at.getX() == 8 && at.getZ() < 3) || at.getX() == 5 && at.getY() < 70 && at.getZ() != 4;
        List<BlockPos> way = Footpath.find(solid, new BlockPos(0, 65, 0), new BlockPos(14, 64, 0));
        assertEquals(new BlockPos(0, 64, 0), way.getFirst());
        assertTrue(way.getLast().closerThan(new BlockPos(14, 64, 0), 3));
        assertTrue(way.stream().anyMatch(at -> at.getZ() >= 3) && way.size() < 9);
        assertTrue(way.stream().noneMatch(at -> solid.test(at) || at.getX() == 8 && at.getZ() < 3));
        // Up a step, and not into the void.
        assertEquals(new BlockPos(2, 65, 0), Footpath.find(at -> at.getX() <= 2 && at.getY() <= (at.getX() == 2 ? 64 : 63), new BlockPos(0, 64, 0), new BlockPos(20, 65, 0)).getLast());
        assertEquals(List.of(), Footpath.find(at -> false, new BlockPos(0, 64, 0), new BlockPos(9, 64, 0)));
    }

    @Test
    void readsTheMiningAbility() {
        var drill = MiningAbility.read(List.of("Drill Ability: Refuel", "Cooldown: 5s", "Pickaxe Ability: Mining Speed Boost RIGHT CLICK", "+300% for 30s", "Cooldown: 1m 40s"));
        assertEquals(new Cooldowns.Ability("mining speed boost", 100_000), drill);
        assertNull(MiningAbility.read(List.of("Fuel: 5/10")));
        MiningAbility ability = new MiningAbility();
        assertEquals("§aready", ability.text(0));
        ability.chat("Alex: You used your Pickobulus Pickaxe Ability!", 0, drill, true);
        ability.chat("You used your Aspect of the Void!", 0, drill, true);
        assertEquals(0, ability.left(0));
        ability.chat("You used your Mining Speed Boost Pickaxe Ability!", 0, drill, true);
        assertEquals("§61m 40s", ability.text(0));
        // Another click while it runs, and what the server knows better.
        ability.chat("Wait for your active drill ability to end!", 50_000, drill, true);
        assertEquals(50_000, ability.left(50_000));
        ability.chat("Your Mining Speed Boost is on cooldown for 42s.", 50_000, drill, true);
        assertEquals("§642s", ability.text(50_000));
        ability.chat("Your Mining Speed Boost has worn off!", 60_000, drill, true);
        assertFalse(ability.done(60_000));
        assertTrue(ability.done(92_000));
        assertFalse(ability.done(93_000));
        ability.chat("You used Pickobulus! It hits for 30s", 100_000, null, false);
        assertEquals("§6~1m 48s", ability.text(100_000));
        ability.chat("Pickobulus is now available!", 101_000, null, false);
        assertTrue(ability.done(101_000));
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
