package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class OutfitsTest {
    @Test
    void neverLosesWhatYouWear() {
        Map<String, Map<String, String>> saved = new TreeMap<>(Map.of("Ice", Map.of("looks", "a > b", "runes", "")));
        Outfits.keep(saved, Map.of("looks", "a > b", "runes", ""));
        Outfits.keep(saved, Map.of("looks", "", "runes", ""));
        assertEquals(Set.of("Ice"), saved.keySet());
        Outfits.keep(saved, Map.of("looks", "a > c", "runes", ""));
        Outfits.keep(saved, Map.of("looks", "a > b", "runes", "a > Hot"));
        Outfits.keep(saved, Map.of("looks", "a > c", "runes", ""));
        assertEquals(Set.of("Ice", "Before", "Before 2"), saved.keySet());
        assertEquals("a > c", saved.get("Before").get("looks"));
    }
}
