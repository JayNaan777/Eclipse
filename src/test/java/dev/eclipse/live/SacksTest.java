package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class SacksTest {
    private static final TypeToken<TreeMap<String, Long>> COUNTS = new TypeToken<>() {};

    @Test
    void readsTheCount() {
        assertEquals(12_345, Sacks.count(List.of("Dragon Sack", " Stored: 12,345/25,000", "")));
        assertEquals(0, Sacks.count(List.of("Stored: 0/25k")));
        assertEquals(-1, Sacks.count(List.of("Stored: Goop", "Buy it now: 5 coins")));
    }

    @Test
    void readsWhatItSaved() {
        assertEquals(Map.of("null ovoid", 9L), Sacks.parse("{\"null ovoid\":9}", COUNTS));
        for (String broken : new String[] {"", "{\"a\":null}", "{\"a\":\"many\"}"}) assertThrows(JsonParseException.class, () -> Sacks.parse(broken, COUNTS), broken);
    }

    @Test
    void knowsWhatFitsIntoASack() {
        for (String title : List.of("Slayer Sack", "Slayer Sack (1/2)", "Slayer Sack - Page 2/2", "§5Slayer Sack [2/3]")) assertEquals("slayer sack", Sacks.sack(title));
        assertEquals(List.of("null ovoid", "revenant viscera", "goop"), Sacks.told(List.of("Goes into your sacks", "", "Items: Null Ovoid, Revenant", "Viscera, Goop", "", "Capacity: 5")));
        assertEquals(List.of(), Sacks.told(List.of("Goes into your sacks")));
    }

    @Test
    void placesTheLights() {
        for (Runes.Rune shape : new Runes.Rune[] {Runes.Rune.HALO, Runes.Rune.ORBIT, Runes.Rune.HELIX}) {
            for (int i = 0; i < 24; i++) {
                Vec3 at = Aura.light(shape, i / 24.0, 0.4, 1.8);
                assertEquals(shape == Runes.Rune.HALO ? 0.35 : shape == Runes.Rune.ORBIT ? 0.9 : 0.7, Math.hypot(at.x, at.z), 0.001);
                assertEquals(1.05, at.y, 1.06, shape.label);
            }
        }
    }
}
