package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.eclipse.live.Bazaar.Order;
import dev.eclipse.live.Market.Best;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BazaarTest {
    private static Order buy(String price) {
        return new Order(true, "Null Ovoid", price, "null_ovoid");
    }

    private static Order sell(String price) {
        return new Order(false, "Null Ovoid", price, "null_ovoid");
    }

    /** With orders of everyone at these prices. */
    private static Best best(double bid, double ask) {
        return new Best(bid, ask, List.of(bid, 12.1), List.of(ask, 12.1), 10);
    }

    @Test
    void readsOrders() {
        assertEquals(buy("1,250.5"), Bazaar.order("BUY Null Ovoid", List.of("Order amount: 64x", "Price per unit: 1,250.5 coins"), ""));
        assertEquals(new Order(false, "Porier's Present", "3M", "crypt_cache_item"), Bazaar.order("Porier's Present", List.of("Sell Offer", "Price per unit: 3M coins"), "crypt_cache"));
        assertNull(Bazaar.order("BUY Null Ovoid", List.of("Filled: 64/64 100%!", "Price per unit: 5 coins"), ""));
        assertNull(Bazaar.order("Sell Inventory Now", List.of("Click to sell"), ""));
        assertEquals("crypt_cache_item", Market.id("Porier's Present"));
        assertEquals("ender_stone", Market.id("End Stone"));
        assertEquals("enchanted_end_stone", Market.id("Enchanted End Stone"));
        assertEquals("500,003", Bazaar.each("5,000,030", "10"));
        assertEquals("", Bazaar.each("5,000,031", "10"));
        assertEquals(sell("1,250.5"), Order.parse(sell("1,250.5").toString()));
        assertNull(Order.parse("something else"));
        assertTrue(Bazaar.isOrders("Your Bazaar Orders"));
        assertTrue(Bazaar.isOrders("Bazaar > Orders"));
        // Other ways to word the same.
        assertEquals(buy("1,250.5"), Bazaar.order("Buy Order", List.of("Item: Null Ovoid", "Total price: 80,032", "Price: 1,250.5 coins"), ""));
        assertEquals(sell("5"), Bazaar.order("[SELL] Null Ovoid (x64)", List.of("64x at 5 coins each"), ""));
        assertEquals(sell("5"), Bazaar.order("Null Ovoid", List.of("Type: Sell", "Unit price: 5"), ""));
        assertNull(Bazaar.order("Null Ovoid", List.of("Price: 5"), ""));
        assertEquals("No DragSim player found by that name.", Market.refusal(404, "{\"error\":\"No DragSim player found by that name.\",\"status\":404}"));
        assertEquals("it answered 502", Market.refusal(502, "<html>"));
        assertFalse(Bazaar.isOrders("Order options"));
        assertTrue(Bazaar.isPrice("How much do you want to sell for?"));
        assertFalse(Bazaar.isPrice("How many do you want?"));
    }

    @Test
    void readsOrdersInOtherWords() {
        Map<String, Best> market = Map.of("null_ovoid", new Best(250, 300, List.of(250.0, 249.5), List.of(300.0, 301.0), 5), "goop", best(5, 9));
        assertEquals(new Order(false, "Null Ovoid", "301", "null_ovoid"), Bazaar.guess("64x Null Ovoid", List.of("You sell 64 of them", "Worth 19,264 coins", "Listed at 301"), "", market));
        assertEquals(new Order(true, "Null Ovoid", "249.5", "null_ovoid"), Bazaar.guess("Null Ovoid", List.of("Amount: 0/64", "249.5 coins"), "", market));
        assertNull(Bazaar.guess("Null Ovoid", List.of("You sell 64 of them", "250 coins"), "", market));
        assertNull(Bazaar.guess("Go Back", List.of("To the bazaar"), "", market));
        assertNull(Bazaar.guess("Null Ovoid", List.of("Filled: 100%", "301 coins"), "", market));
    }

    @Test
    void knowsWhoIsBeaten() {
        assertTrue(buy("12.1").isBeatenBy(best(12.2, 20)));
        assertFalse(buy("12.1").isBeatenBy(best(12.1, 20)));
        assertTrue(sell("12.1").isBeatenBy(best(5, 12)));
        assertFalse(sell("12.1").isBeatenBy(best(5, 0)));
        // 1.2M can be anything up to 1.3M.
        assertFalse(buy("1.2M").isBeatenBy(best(1_234_567, 0)));
        assertTrue(buy("1.2M").isBeatenBy(best(1_310_000, 0)));
    }

    @Test
    void readsTheConfirmation() {
        assertEquals("250", Bazaar.confirmed(List.of("Quantity: 64", "Total price: 16,000 coins")));
        assertEquals("250.5", Bazaar.confirmed(List.of("Amount: 64x", "Price per unit: 250.5", "Total: 16,032")));
        assertEquals("16,000", Bazaar.confirmed(List.of("Price: 16,000 coins")));
        assertEquals("", Bazaar.confirmed(List.of("Click to confirm")));
        for (String buy : List.of("Create Buy Order", "Buy Order", "Place a buy order")) assertEquals(true, Bazaar.side(buy), buy);
        assertEquals(false, Bazaar.side("Create Sell Offer"));
        for (String other : List.of("Manage Orders", "Your buy orders", "Cancel Buy Order", "Buy Instantly", "Top Buy Order")) assertNull(Bazaar.side(other), other);
    }

    @Test
    void noticesFilledOrders() {
        Map<Order, Integer> missing = new java.util.HashMap<>();
        List<Order> orders = List.of(buy("12.1"));
        Map<String, Best> there = Map.of("null_ovoid", best(12.2, 0));
        Map<String, Best> gone = Map.of("null_ovoid", new Best(11, 0, List.of(11.0), List.of(), 10));
        // Not in the market yet, so not filled.
        for (int i = 0; i < 3; i++) assertEquals(List.of(), Bazaar.gone(orders, gone, missing));
        assertEquals(List.of(), Bazaar.gone(orders, there, missing));
        assertEquals(List.of(), Bazaar.gone(orders, gone, missing));
        assertEquals(List.of(), Bazaar.gone(orders, Map.of(), missing));
        assertEquals(orders, Bazaar.gone(orders, gone, missing));
        assertEquals(List.of(), Bazaar.gone(orders, gone, missing));
    }

    @Test
    void tellsOnce() {
        Set<Order> told = new HashSet<>();
        Map<String, Best> better = Market.parse("{\"products\":[{\"id\":\"null_ovoid\",\"best_bid\":12.2,\"best_ask\":null,\"buys\":[{\"price\":12.2},{\"price\":12.1}],\"sells\":[]}]}").bazaar();
        assertEquals(List.of(buy("12.1")), Bazaar.beaten(List.of(buy("12.1")), better, told));
        assertEquals(List.of(), Bazaar.beaten(List.of(buy("12.1")), better, told));
        assertEquals(List.of(), Bazaar.beaten(List.of(buy("12.1")), Map.of("null_ovoid", best(12.1, 0)), told));
        assertEquals(List.of(buy("12.1")), Bazaar.beaten(List.of(buy("12.1")), better, told));
        // Filled or cancelled meanwhile, or too new.
        assertEquals(List.of(), Bazaar.beaten(List.of(buy("11")), better, new HashSet<>()));
        // Your own better order does not count.
        assertEquals(List.of(), Bazaar.beaten(List.of(buy("12.1"), buy("12.2")), better, new HashSet<>()));
    }

    private static String sale(String name, int price, String more) {
        return "{\"bin\":true,\"unit_price\":" + price + ",\"item\":{\"item_data\":{\"item_name\":\"" + name + "\",\"reforge\":\"\"},\"item_modifiers\":{" + more + "}}}";
    }

    @Test
    void readsTheMarket() {
        String list = String.join(",", sale("Dragon Sword", 60, "\"star_level\":0,\"kills\":7"), sale("Dragon Sword", 50, "\"star_level\":5"), sale("[Lvl 1] Wolf", 5, ""));
        String sales = String.join(",", sale("Dragon Sword", 100, ""), sale("Dragon Sword", 90, ""), sale("Dragon Sword", 900, ""));
        Market.Data data = Market.parse("{\"products\":[],\"auctions\":[" + list + "],\"sales\":[" + sales + "]}");
        assertEquals(Map.of("dragon sword", 60.0), data.lowest());
        assertEquals(List.of(), Market.deals(data));
        assertEquals(List.of("immortal head: 800M, sells for 1.4B, +550.9M"), Market.deals(new Market.Data(Map.of(), Map.of("immortal head", 800e6), Map.of("immortal head", 1.4e9))));
        assertEquals(300_350, Market.auctionFees(10_000_000));
        assertEquals(List.of("Null Ovoid: 1k > 2k (+100%), 10 traded"), Market.flips(Map.of("null_ovoid", best(1000, 2000), "obsidian", best(3, 999_991), "goop", best(5, 0)), 0));
        // The fee is taken from what you sell for, and what no longer pays is left out.
        assertEquals(List.of("Null Ovoid: 1k > 2k (+80%), 10 traded"), Market.flips(Map.of("null_ovoid", best(1000, 2000), "goop", best(95, 100)), 0.1));
    }

    @Test
    void findsTheBestPrice() {
        Map<String, Best> market = Map.of("obsidian", best(3, 9), "enchanted_obsidian", best(7, 90), "crypt_cache_item", best(5, 0));
        assertEquals("enchanted_obsidian", Bazaar.product("Mining > Enchanted Obsidian", List.of(), market));
        assertEquals("crypt_cache_item", Bazaar.product("Bazaar", List.of("go back", "crypt cache"), market));
        assertEquals("", Bazaar.product("Bazaar", List.of("go back"), market));
        assertEquals(8, Bazaar.better(best(7, 90), true));
        assertEquals(89, Bazaar.better(best(7, 90), false));
        assertEquals(0, Bazaar.better(best(7, 0), false));
        // Parts cost what sellers ask, not what buyers offer.
        Market.Data data = new Market.Data(market, Map.of("golden gun", 700.0), Map.of());
        assertEquals(9, Market.cost(data, "obsidian"));
        assertEquals(700, Market.cost(data, "golden gun"));
        assertEquals(-1, Market.cost(data, "crypt cache"));
        assertEquals("Crypt Cache", Market.name("crypt_cache_item"));
        assertEquals("Golden Hot Potato Book", Market.name("golden_hot_potato_book"));
    }

    @Test
    void waitsForPrices() {
        Market.Data data = new Market.Data(Map.of("null_ovoid", best(200, 280)), Map.of("golden gun", 700.0), Map.of());
        Set<String> told = new HashSet<>();
        List<String> wishes = List.of("Null Ovoid < 300", "null ovoid > 250", "golden gun<1k", "unknown < 5", "nonsense");
        assertEquals(List.of("null ovoid costs 280", "golden gun costs 700"), Market.watch(wishes, data, told));
        assertEquals(List.of(), Market.watch(wishes, data, told));
        assertEquals(List.of("null ovoid sells for 260"), Market.watch(wishes, new Market.Data(Map.of("null_ovoid", best(260, 280)), Map.of("golden gun", 700.0), Map.of()), told));
    }

    @Test
    void readsNetworth() {
        assertEquals("Alex has 9k, most of it: Null Ovoid 5k, Goop 1k.", Market.networth("Alex", "{\"total\":9000,\"rows\":[{\"name\":\"\u00a75Null Ovoid\",\"value\":2000},{\"name\":\"Null Ovoid\",\"value\":3000},{\"name\":\"Goop\",\"value\":1000},{\"name\":\"Dirt\",\"value\":null}]}"));
        assertEquals("Alex hides their networth.", Market.networth("Alex", "{\"hidden\":true}"));
        assertEquals("No networth for Alex.", Market.networth("Alex", "{\"total\":null}"));
    }

    private static Map<String, Best> goop(List<Double> bids, List<Double> wanted, List<Double> buyers) {
        return Map.of("goop", new Best(12, 20, bids, List.of(20.0), 5, wanted, List.of(1.0), buyers, List.of(1.0)));
    }

    @Test
    void findsNewOrdersOfYoursInTheMarket() {
        Map<String, Best> before = goop(List.of(12.0, 10.0), List.of(5.0, 30.0), List.of(1.0, 2.0));
        Map<String, Best> higher = goop(List.of(13.0, 12.0, 10.0), List.of(64.0, 5.0, 30.0), List.of(1.0, 1.0, 2.0));
        Map<String, Best> same = goop(List.of(12.0, 10.0), List.of(5.0, 94.0), List.of(1.0, 3.0));
        Order yours = new Order(true, "Goop", "13", "goop");
        // DragSim's confirmation has the quantity and what it costs, and on signs you type the amount and the price.
        assertEquals(List.of(yours), Bazaar.yours(before, higher, Set.of("goop"), Set.of(Bazaar.numbers("Quantity: 64x\nTotal price: 832 coins"))));
        assertEquals(List.of(yours), Bazaar.yours(before, higher, Set.of("goop", ""), Set.of(Set.of(64.0, 13.0))));
        assertEquals(List.of(new Order(true, "Goop", "10", "goop")), Bazaar.yours(before, same, Set.of("goop"), Set.of(Set.of(64.0, 10.0))));
        // Somebody else's: you never saw both numbers together, or looked at something else.
        assertEquals(List.of(), Bazaar.yours(before, higher, Set.of("goop"), Set.of(Set.of(64.0), Set.of(13.0))));
        assertEquals(List.of(), Bazaar.yours(before, higher, Set.of("null_ovoid"), Set.of(Set.of(64.0, 13.0))));
        assertEquals(List.of(), Bazaar.yours(higher, higher, Set.of("goop"), Set.of(Set.of(64.0, 13.0))));
        assertEquals(64, higher.get("goop").left(yours));
        assertEquals(0, same.get("goop").left(new Order(true, "Goop", "10", "goop")));
    }

    @Test
    void countsWhatIsAhead() {
        Best market = new Best(12, 20, List.of(12.0, 11.0, 10.0, 9.0), List.of(20.0, 21.0, 22.0), 5, List.of(5.0, 60.0, 700.0, 8.0), List.of(1.0, 2.0, 4.0));
        Order buy = new Order(true, "Goop", "10", "goop");
        assertEquals(65, market.ahead(buy, List.of(buy)));
        assertEquals(5, market.ahead(buy, List.of(buy, new Order(true, "Goop", "11", "goop"), new Order(false, "Goop", "12", "goop"))));
        assertEquals(3, market.ahead(new Order(false, "Goop", "22", "goop"), List.of()));
        assertEquals(0, market.ahead(new Order(false, "Goop", "20", "goop"), List.of()));
    }
}
