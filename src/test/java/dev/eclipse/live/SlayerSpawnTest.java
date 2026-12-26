package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.eclipse.live.NewParticles.Kind;
import dev.eclipse.live.NewParticles.Mote;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class SlayerSpawnTest {
    @Test
    void findsTheSpot() {
        List<Mote> motes = new ArrayList<>();
        // An Enderman is all portal.
        for (int i = 0; i < 50; i++) motes.add(new Mote(Kind.PORTAL, new Vec3(20, 60, 0)));
        assertNull(SlayerSpawn.thickest(motes));
        for (Kind kind : Kind.values()) for (int i = 0; i < 4; i++) motes.add(new Mote(kind, new Vec3(5 + (i % 2) * 0.5, 61, -3)));
        assertEquals(new Vec3(5.25, 61, -3), SlayerSpawn.thickest(motes));
    }

    @Test
    void readsTheHealth() {
        assertEquals("7.5B/15B", SlayerBoss.health("4:28\nAlex's SLAYER BOSS\n7.5B/15B"));
        assertEquals("12.5M❤", SlayerBoss.health("Voidgloom Seraph 12.5M❤"));
        assertEquals("", SlayerBoss.health("4:28"));
    }

    @Test
    void knowsPhasesAndCaches() {
        assertEquals("Phase 2", EventAlerts.of("☠ Nihil, the Eclipsed One enters phase 2!"));
        assertEquals("", EventAlerts.of("Alex: Nihil enters phase 2"));
        assertTrue(BossProfit.isCache(Text.plain("§6✦ Crypt Cache (x2)")));
        assertFalse(BossProfit.isCache("Alex: Crypt Cache"));
    }
}
