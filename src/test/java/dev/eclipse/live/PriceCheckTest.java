package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

final class PriceCheckTest {
    @Test
    void findsTheClosestFirst() {
        assertEquals(List.of("null ovoid", "perfect null ovoid"), PriceCheck.find(Set.of("perfect null ovoid", "null ovoid", "bone"), "ovoid null"));
        assertEquals("You have 650k: purse 50k, sacks 600k.", PriceCheck.sum(new TreeMap<>(Map.of("purse", 50_000.0, "sacks", 600_000.0, "inventory", -1.0))));
        assertEquals("bone: 5", PriceCheck.line("bone", 5, -1, 0));
        assertEquals("null ovoid: no price, crafting costs 500k, 9,000 in your sacks", PriceCheck.line("null ovoid", -1, 500_000, 9000));
    }
}
