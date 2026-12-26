package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class BossProfitTest {
    @Test
    void readsWhatItSaved() {
        assertEquals(Map.of("Old Dragon", new BossProfit.Total(3, 3_600_000)), BossProfit.load("3 3600000 Old Dragon\nbroken\n0 5 Nothing"));
        assertEquals("1x Old Dragon, -900k each, -900k", new BossProfit(item -> 1, "1 -900000 Old Dragon").phrases().getFirst());
        BossProfit profit = new BossProfit(item -> 1, "3 3600000 Old Dragon\n1 2 Golem");
        assertEquals("3x Old Dragon, 1.2M each, 3.6M", profit.phrases().getFirst());
        assertEquals("1 2 Golem\n3 3600000 Old Dragon", profit.write());
    }

    @Test
    void knowsWhoDied() {
        assertEquals("Golden Dragon", BossProfit.defeated("GOLDEN DRAGON DOWN!"));
        assertEquals("Warden", BossProfit.defeated("  THE WARDEN DOWN!"));
        assertEquals("Disturbed", BossProfit.defeated("THE DISTURBED DROPPED (x2)"));
        assertEquals("Endstone Protector", BossProfit.defeated("The Endstone Protector has been defeated!"));
        assertEquals("", BossProfit.defeated("Alex: GOLDEN DRAGON DOWN!"));
    }

    @Test
    void readsNameTags() {
        assertTrue(Sightings.isWaiting("§eRIGHT-CLICK to search"));
        assertFalse(Sightings.isWaiting("Umber Corpse (searched)"));
        assertEquals("Umber Corpse", Sightings.corpse("right-click to search\n☠ Umber Corpse"));
        assertTrue(Sightings.isCore("§d§lWORMHOLE CORE"));
        assertFalse(Sightings.isCore("Wormhole"));
        assertTrue(Sightings.isProtector("[Lv100] Endstone Protector 5M❤"));
        assertFalse(Sightings.isProtector("[Lvl 100] Endstone Protector"));
        assertFalse(Sightings.isProtector("Alex's Endstone Protector"));
    }
}
