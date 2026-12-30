package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class RunesTest {
    @Test
    void everyRuneCanBeSavedAndRead() {
        for (Runes.Rune rune : Runes.Rune.values()) {
            String[] pair = Swaps.parse("Any Sword > " + rune.label);
            assertEquals(rune, Runes.on("§6Withered Any Sword §c✪✪", Map.of(pair[0], pair[1])), rune.label);
        }
        assertNull(Runes.on("Stick", Map.of("any sword", "End")));
        assertNull(Runes.on("Stick", Map.of()));
        assertNull(Runes.Rune.named("Nothing"));
    }

    @Test
    void theLastLineSaysWhatAnItemIs() {
        assertEquals(Runes.Kind.SWORD, Runes.Kind.of(List.of("A bow hunter's friend", "a LEGENDARY DUNGEON SWORD a")));
        assertEquals(Runes.Kind.BOW, Runes.Kind.of(List.of("RARE SHORTBOW", "Soulbound")));
        assertEquals(Runes.Kind.BOOTS, Runes.Kind.of(List.of("EPIC BOOTS")));
        assertNull(Runes.Kind.of(List.of("EPIC SWORD", "EPIC ACCESSORY")));
        assertNull(Runes.Kind.of(List.of("Wear BOOTS")));
        assertNull(Runes.Kind.of(List.of()));
        assertEquals(Runes.Kind.PICKAXE, Runes.Kind.of(List.of("RARE PICKAXE")));
        assertEquals(Runes.Kind.DRILL, Runes.Kind.of(List.of("LEGENDARY DRILL")));
        assertNull(Runes.Kind.of(List.of("RARE SHOVEL")));
    }

    @Test
    void aPlainRarityDoesNotHideArmour() {
        for (String line : List.of("LEGENDARY", "a LEGENDARY a", "VERY SPECIAL", "EPIC DUNGEON", "EPIC HELMET", "Wear it")) assertFalse(Runes.Kind.isSomethingElse(List.of(line, "Soulbound")), line);
        for (String line : List.of("EPIC ACCESSORY", "RARE PET ITEM", "EPIC DUNGEON ACCESSORY")) assertTrue(Runes.Kind.isSomethingElse(List.of(line)), line);
    }

    @Test
    void ourKillRunesHaveTheirAnimations() {
        for (KillEffects.Effect effect : KillEffects.Effect.values()) assertTrue(Runes.Rune.valueOf(effect.name()).on.contains(Runes.Kind.SWORD));
        assertEquals("sword, bow, wand", Runes.Rune.COINS.places());
        assertEquals("boots", Runes.Rune.ICE.places());
    }

    @Test
    void everyRuneHasItsOwnNameAndSomethingItGoesOn() {
        for (Runes.Rune rune : Runes.Rune.values()) {
            assertFalse(rune.on.isEmpty(), rune.label);
            assertEquals(rune, Runes.Rune.named(rune.label));
        }
        // All 69 of SkyBlock and 30 of our own.
        assertEquals(99, Runes.Rune.values().length);
    }

    @Test
    void shapesStayInTheirMeasures() {
        assertEquals(0.1, Aura.bone(0)[0], 1e-9);
        assertEquals(1.45, Aura.bone(1)[0], 1e-9);
        for (double part = 0; part <= 1; part += 0.05) {
            double[] heart = RuneShapes.heart(part);
            assertTrue(heart[0] >= -1e-9 && heart[0] <= 0.62 && Math.abs(heart[1]) <= 0.8, "heart " + part);
            double[] pumpkin = RuneShapes.pumpkin(part);
            assertTrue(pumpkin[0] >= 0 && pumpkin[0] <= 1.58 && pumpkin[1] > 0.3 && pumpkin[1] < 1.36, "pumpkin " + part);
        }
        Vec3 way = new Vec3(0, -1, 2);
        Vec3 at = new Vec3(3, 4, 5);
        assertEquals(0.3, Runes.around(at, way).distanceTo(at), 1e-6);
        assertEquals(at, Runes.around(at, Vec3.ZERO));
    }

    @Test
    void seesEachSwingOnce() {
        assertTrue(Runes.isFresh(false, 0, true, 0));
        assertFalse(Runes.isFresh(true, 0, true, 1));
        assertTrue(Runes.isFresh(true, 4, true, 0));
        // The shortest swing, clicked again at once.
        assertTrue(Runes.isFresh(true, 0, true, 0));
        assertFalse(Runes.isFresh(true, 5, false, 0));
    }

    @Test
    void aStrikeGoesDownInFrontOfYou() {
        Vec3 way = new Vec3(0, 0, 1);
        for (Vec3 right : List.of(new Vec3(1, 0, 0), new Vec3(-1, 0, 0))) {
            Vec3 start = Runes.arc(way, right, 0);
            Vec3 end = Runes.arc(way, right, 1);
            assertTrue(start.dot(right) > 0.9 && end.dot(right) < -0.9);
            assertTrue(start.y > 0.2 && end.y < -0.2);
            assertTrue(start.z > 0 && end.z > 0);
            assertEquals(1, Runes.arc(way, right, 0.5).z, 1e-9);
        }
    }

    @Test
    void aTrailHasNoGapsAndAnEnd() {
        List<Vec3> places = Runes.along(Vec3.ZERO, new Vec3(3, 0, 0), 0.3);
        assertEquals(10, places.size());
        assertEquals(new Vec3(3, 0, 0), places.getLast());
        assertEquals(1, Runes.along(Vec3.ZERO, Vec3.ZERO, 0.3).size());
        assertEquals(40, Runes.along(Vec3.ZERO, new Vec3(1000, 0, 0), 0.3).size());
    }
}
