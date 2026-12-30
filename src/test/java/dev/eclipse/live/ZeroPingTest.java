package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class ZeroPingTest {
    @Test
    void knowsWhichWarpWasAnswered() {
        List<Vec3> waiting = List.of(new Vec3(10.5, 65, 0.5), new Vec3(20.5, 70, 0.5), new Vec3(10.5, 65, 0.5));
        assertEquals(1, ZeroPing.done(waiting, new Vec3(10.5, 65.05, 0.5)));
        assertEquals(2, ZeroPing.done(waiting, new Vec3(20.5, 70, 0.5)));
        assertEquals(0, ZeroPing.done(waiting, new Vec3(0.5, 64, 0.5)));
        assertEquals(0, ZeroPing.done(List.of(), new Vec3(0.5, 64, 0.5)));
    }
}
