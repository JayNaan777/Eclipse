package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SightingsTest {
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
