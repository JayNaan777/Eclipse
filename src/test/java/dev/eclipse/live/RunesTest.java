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
