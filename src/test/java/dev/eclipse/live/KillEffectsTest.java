package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class KillEffectsTest {
    @Test
    void neverPlaysTooManyAtOnce() {
        KillEffects effects = new KillEffects();
        for (int i = 0; i < 50; i++) effects.start(KillEffects.Effect.COINS, Vec3.ZERO, 2, 0.3);
        assertEquals(KillEffects.MOST, effects.running());
    }

    @Test
    void staysOnItsShapes() {
        for (int i = 0; i < 40; i++) {
            Vec3 edge = KillEffects.edge(i / 40.0, 0.5);
            assertEquals(0.5, Math.max(Math.abs(edge.x), Math.abs(edge.z)), 1e-9);
            assertEquals(1, KillEffects.ball(i, 40).length(), 1e-9);
        }
    }
}
