package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

final class PricesTest {
    @Test
    void readsAmounts() {
        assertEquals(1_250.5, Text.amount("1,250.5"));
        assertEquals(1_500_000, Text.amount(" 1.5m "));
        assertEquals(2e9, Text.amount("2B"));
        for (String wrong : new String[] {"", "m", "1.2.3", "ten", "-5"}) assertEquals(-1, Text.amount(wrong), wrong);
    }

    @Test
    void readsPrices() {
        assertEquals(1_200_000, Prices.read(List.of("Seller: Alex", "Buy it now: 1,200,000 coins")));
        assertEquals(1_500_000, Prices.read(List.of("Buy it now: 1.5 M coins")));
        assertEquals(1, Prices.read(List.of("Buy it now: 1 coin")));
        assertEquals(-1, Prices.read(List.of("Starting bid: 100 coins")));
        assertEquals("summoning eye", Prices.name("§5Summoning Eye §8x64"));
        assertEquals("summoning eye", Prices.name("3x Summoning Eye"));
    }

    @Test
    void keepsTheLowestOfTheDay() {
        Map<String, Prices.Seen> seen = new HashMap<>();
        assertTrue(Prices.remember(seen, "eye", 100, 0));
        assertFalse(Prices.remember(seen, "eye", 120, 1000));
        assertTrue(Prices.remember(seen, "eye", 90, 2000));
        assertTrue(Prices.remember(seen, "eye", 150, 100_000_000));
        assertEquals(seen, Prices.parse("{\"eye\":{\"price\":150.0,\"time\":100000000}}"));
        assertThrows(JsonParseException.class, () -> Prices.parse("{\"eye\":null}"));
    }

    @Test
    void learnsWhatShopsPay() {
        var shops = new HashMap<String, Prices.Seen>();
        assertTrue(Prices.learn(shops, "§5Null Ovoid x3", 5_000));
        assertFalse(Prices.learn(shops, "Null Ovoid", 5_000));
        assertFalse(Prices.learn(shops, "Null Ovoid", 0));
        assertFalse(Prices.learn(shops, "§7[Lvl 1] §5Ender Dragon", 9));
        assertTrue(Prices.learn(shops, "[Lvl 1] Epic Bal", 9));
        assertTrue(Prices.learn(shops, "Null Ovoid", 6_000));
        assertEquals(Map.of("null ovoid", new Prices.Seen(6_000, 0), "epic bal", new Prices.Seen(9, 0)), shops);
    }

    @Test
    void addsUpLoot() {
        Loot loot = new Loot(item -> item.equals("Eye") ? 1000 : -1);
        assertEquals("", loot.text(0));
        loot.add("Eye", 2);
        loot.add("Dirt", 5);
        loot.add("Eye", 1);
        assertEquals("8 items, 3k", loot.text(0));
        assertEquals("8 items, 3k, 90k/h", loot.text(120_000));
        assertEquals(List.of("3x Eye, 3k", "5x Dirt"), loot.phrases());
        loot.remove("3x Eye, 3k");
        assertEquals("5 items", loot.text(120_000));
    }

    @Test
    void readsForgeTimes() {
        assertEquals(16_202_000, ForgeTimers.left("Time Remaining: 4h 30m 2s"));
        assertEquals(86_400_000, ForgeTimers.left("Time left: 1d"));
        assertEquals(0, ForgeTimers.left("Time Remaining: Completed!"));
    }

    @Test
    void findsWhatMoved() {
        Map<String, TreeMap<Long, Double>> items = Map.of("rose", new TreeMap<>(Map.of(8L, 100.0, 10L, 150.0)), "fell", new TreeMap<>(Map.of(9L, 1000.0, 10L, 250.0)), "same", new TreeMap<>(Map.of(9L, 100.0, 10L, 103.0)), "old", new TreeMap<>(Map.of(8L, 1.0, 9L, 9.0)), "new", new TreeMap<>(Map.of(10L, 5.0)));
        assertEquals(List.of("fell: 1k > 250 (-75%)", "rose: 100 > 150 (+50%)"), PriceHistory.movers(items, 10));
    }

    @Test
    void sellsAStackToSeveralOrders() {
        Market.Best horn = new Market.Best(50_000_000, 149_000_000, List.of(50_000_000.0, 10_000_000.0), List.of(), 5, List.of(3.0, 7.0), List.of());
        assertEquals("", horn.selling(1));
        assertEquals("", horn.selling(3));
        assertEquals("Selling all now: 220M", horn.selling(10));
        assertEquals("Selling now: 220M, buyers want only 10", horn.selling(64));
        assertEquals("", new Market.Best(5, 6, List.of(5.0), List.of(6.0), 1).selling(64));
        assertEquals("", new Market.Best(100, 0, List.of(100.0, 99.0), List.of(), 1, List.of(1.0, 99.0), List.of()).selling(64));
    }

    @Test
    void buysTheCheapestOnesFirst() {
        Market.Best eye = new Market.Best(5, 10, List.of(), List.of(10.0, 20.0), 5, List.of(), List.of(3.0, 7.0));
        assertEquals(20, eye.buying(2));
        assertEquals(50, eye.buying(4));
        // Only ten are on offer.
        assertEquals(210, eye.buying(12));
        assertEquals(40, new Market.Best(5, 10, List.of(), List.of(10.0), 1).buying(4));
    }
}
