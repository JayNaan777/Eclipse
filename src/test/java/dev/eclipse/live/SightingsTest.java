package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SightingsTest {
    @Test
    void knowsWhenYouLeaveTheWormhole() {
        Sightings sightings = new Sightings(null, null);
        for (String area : new String[] {"The End", "The End", "Wormhole Cave", "", "", "", "Wormhole Cave", "The End"}) assertFalse(sightings.left(area), area);
        assertTrue(sightings.left("The End"));
        assertFalse(sightings.left("The End"));
    }

    @Test
    void readsNameTags() {
        assertTrue(Sightings.isWaiting("§eRIGHT-CLICK to search"));
        assertFalse(Sightings.isWaiting("Umber Corpse (searched)"));
        assertEquals("Umber Corpse", Sightings.corpse("right-click to search\n☠ Umber Corpse"));
        assertTrue(Sightings.isCore("§d§lWORMHOLE CORE"));
        assertFalse(Sightings.isCore("Wormhole"));
        assertTrue(Sightings.isTendril("[Lv25] lirdneT etaG 10/10") && Sightings.isTendril("[Lv25] Gate Tendril 3/10"));
        assertTrue(Sightings.isOpen("Wormhole\nStep in! Closes in 20s"));
        assertEquals("Star 3/7", Sightings.star("§d✦ Fallen Star §73/7\n§7Mine it with your §dOrion pick".replaceAll("§.", "")));
        assertEquals("", Sightings.star("Alex's ✦ Fallen Star 3/7"));
        assertEquals("", Sightings.star("✦ Fallen Star"));
        assertTrue(OrionTexts.isTitle("§d§lCONSTELLATION COMPLETE"));
        assertFalse(OrionTexts.isTitle("LEVEL UP"));
        assertTrue(OrionTexts.isBoss("§7has woken from the stars"));
        for (String dash : new String[] {"-", "–", "—"}) assertTrue(OrionTexts.isBoss("§7Asterion, the Starborn Minotaur " + dash + " Phase II of III"));
        assertFalse(OrionTexts.isBoss("Right-click your pick to read the sky again"));
        assertFalse(OrionTexts.isBoss(""));
        var lines = java.util.Map.of(".cracks", "§d✦ §7The star cracks open: §aSpartoi Hoplite§7! x3", ".held", "✦ The star held 2x Ariadne's Thread and 1,012x Stardust.", ".bonus", "✦ BONUS! Talos, the Bronze Sentinel also dropped 2x Talos Ichor.");
        lines.forEach((which, line) -> lines.keySet().forEach(other -> assertEquals(which.equals(other), OrionTexts.hides(java.util.Set.of(other), line), line)));
        for (String line : new String[] {"✦ Star 1/8 - 11m away", "CRAZY RARE DROP! Antares", "Sam: ✦ The star held 9x Storm Core and 9x Stardust.", "BONUS! You received 2x Stardust!"}) assertFalse(OrionTexts.hides(lines.keySet(), line), line);
        assertTrue(Sightings.isProtector("[Lv100] Endstone Protector 5M❤"));
        assertFalse(Sightings.isProtector("[Lvl 100] Endstone Protector"));
        assertFalse(Sightings.isProtector("Alex's Endstone Protector"));
    }
}
