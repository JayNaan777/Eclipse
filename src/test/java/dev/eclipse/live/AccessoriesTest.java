package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class AccessoriesTest {
    private static final Map<String, String> ALL = Map.of("ender_talisman", "ender talisman", "ender_ring", "ender ring", "ender_artifact", "ender artifact", "rose_talisman", "rose talisman", "rose_ring", "rose ring", "seal", "the seal");
    private static final Map<String, Set<String>> PARTS = Map.of("ender ring", Set.of("ender talisman", "null ovoid"), "ender artifact", Set.of("ender ring"), "rose ring", Set.of("rose talisman"));

    private static List<String> lines(Set<String> owned) {
        Map<String, Double> coins = Map.of("ender artifact", 9.0, "rose ring", 5.0, "rose talisman", 7.0, "ender talisman", 1.0);
        return Accessories.lines(ALL, owned, item -> PARTS.getOrDefault(item, Set.of()), (item, have) -> new Accessories.Way(coins.containsKey(item) ? "buy" : "?", coins.getOrDefault(item, Double.MAX_VALUE)), item -> item);
    }

    @Test
    void listsTheNextOnes() {
        assertEquals(List.of("ender talisman: buy", "rose talisman: buy", "the seal: ?"), lines(Set.of()));
        // The ring was made out of the talisman.
        assertEquals(List.of("rose ring: buy", "ender artifact: buy", "the seal: ?"), lines(Set.of("ender_ring", "rose_talisman", "stick")));
        assertEquals(List.of(), lines(Set.of("ender_artifact", "rose_ring", "seal")));
    }

    @Test
    void readsYourItems() {
        assertEquals(Set.of("ender_ring", "stick"), Accessories.ids(JsonParser.parseString("{\"accessory_bag\": {\"0\": {\"entry\": \"ENDER_RING\"}}, \"storage\": [{\"a\": {\"entry\": \"stick\"}}], \"coins\": 5}").getAsJsonObject()));
    }
}
