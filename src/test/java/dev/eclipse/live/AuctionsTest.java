package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.eclipse.live.Market.Auction;
import dev.eclipse.live.PriceGraph.Point;
import java.util.List;
import java.util.Map;
import java.util.stream.DoubleStream;
import org.junit.jupiter.api.Test;

class AuctionsTest {
    private static Auction auction(String id, String seller, double price, boolean bin, int bids) {
        return new Auction(id, "golden_gun", "Golden Gun", "golden gun", 1, seller, price, price, bin, bids, 100, true);
    }

    private static Market.Data data(long time, List<Auction> auctions, List<Auction> sales) {
        return new Market.Data(Map.of(), Map.of(), Map.of(), auctions, sales, time);
    }

    @Test
    void tellsWhatHappened() {
        Auctions auctions = new Auctions();
        Auction mine = auction("a", "Me", 700, true, 0);
        Auction bid = auction("b", "Me", 50, false, 0);
        assertEquals(List.of(), auctions.news(data(0, List.of(mine, bid), List.of(auction("old", "Me", 5, true, 1))), "me"));
        List<Auction> cheaper = List.of(mine, auction("b", "Me", 60, false, 1), auction("c", "Alex", 650, true, 0));
        assertEquals(List.of("Someone bid 60 for Golden Gun", "Undercut: Golden Gun for 650, yours is 700"), auctions.news(data(1, cheaper, List.of()), "me").stream().sorted().toList());
        assertEquals(List.of(), auctions.news(data(2, cheaper, List.of()), "me"));
        assertEquals("Golden Gun: 700, ends in 1m, undercut at 650", Auctions.list(data(2, cheaper, List.of()), "me").getFirst());
        assertEquals(List.of("Sold Golden Gun for 700", "Nobody bought Golden Gun"), auctions.news(data(101, List.of(), List.of(mine)), "me"));
        // Taken back early.
        auctions.news(data(1, List.of(auction("d", "Me", 5, true, 0)), List.of()), "me");
        assertEquals(List.of(), auctions.news(data(2, List.of(), List.of()), "me"));
    }

    @Test
    void findsTheUndercutOnesInTheMenu() {
        Auctions auctions = new Auctions();
        auctions.news(data(0, List.of(auction("a", "Me", 1_503_000, true, 0), auction("b", "Me", 1_500_000, true, 0), auction("c", "Alex", 1_501_000, true, 0)), List.of()), "me");
        assertTrue(auctions.isUndercut("golden gun", List.of("Buy it now: 1,503,000 coins", "Status: Active")));
        assertFalse(auctions.isUndercut("golden gun", List.of("Buy it now: 1,500,000 coins", "Status: Active")));
        assertFalse(auctions.isUndercut("golden gun", List.of("Buy it now: 1,503,000 coins", "Status: Sold!")));
        assertFalse(auctions.isUndercut("golden gun", List.of("Buy it now: 9,000,000 coins")));
        assertFalse(auctions.isUndercut("goop", List.of("Buy it now: 1,503,000 coins")));
        assertFalse(auctions.isUndercut("golden gun", List.of("Click to go back")));
        // The cheaper one is gone.
        auctions.news(data(1, List.of(auction("a", "Me", 1_503_000, true, 0)), List.of()), "me");
        assertFalse(auctions.isUndercut("golden gun", List.of("Buy it now: 1,503,000 coins", "Status: Active")));
    }

    @Test
    void readsTheHistory() {
        assertEquals(List.of(new Point(5, 10, 20), new Point(6, 0, 20)), Market.history("{\"quotes\":[{\"ts\":5,\"bid\":10,\"ask\":20},{\"ts\":6,\"bid\":null,\"ask\":20}],\"sale_points\":[]}"));
        assertEquals(List.of(new Point(5, 10.5, 0)), Market.history("{\"quotes\":[],\"sale_points\":[{\"ts\":5,\"price\":10.5,\"count\":1}]}"));
        assertEquals(0, PriceGraph.y(20, 10, 20, 100));
        assertEquals(100, PriceGraph.y(10, 10, 20, 100));
        assertEquals(50, PriceGraph.y(10, 10, 10, 100));
        assertEquals(new Point(5, 1, 0), PriceGraph.at(List.of(new Point(5, 1, 0), new Point(9, 2, 0)), 8));
        assertNull(PriceGraph.at(List.of(new Point(5, 1, 0)), 4));
    }

    @Test
    void listsPurchasesByDay() {
        assertEquals(List.of("§6Fri 4 Oct: 503M from 2 purchases", "  02:00  Goop, 500M", "  01:00  2x Golden Gun, 3M"), Sales.lines(Sales.parse("1728007200000 chat 500000000 Goop\n1728003600000 chat 3000000 2x Golden Gun\nbroken"), java.time.ZoneOffset.UTC, "purchases"));
    }

    @Test
    void tellsOnlyNewDeals() {
        Auctions market = new Auctions();
        Map<String, Double> usual = Map.of("golden gun", 100e6);
        Auction old = new Auction("1", "golden_gun", "Golden Gun", "golden gun", 1, "Steve", 50e6, 50e6, true, 0, 100, true);
        assertEquals(List.of("Golden Gun for 50M, earns 46.9M"), market.bargains(new Market.Data(Map.of(), Map.of(), usual, List.of(old), List.of(), 1), 10_000_000, "Alex"));
        List<Auction> now = List.of(old,
            new Auction("2", "golden_gun", "Golden Gun", "golden gun", 2, "Steve", 120e6, 60e6, true, 0, 100, true),
            new Auction("3", "golden_gun", "Golden Gun", "golden gun", 1, "Alex", 10e6, 10e6, true, 0, 100, true),
            new Auction("4", "golden_gun", "Golden Gun", "golden gun", 1, "Steve", 95e6, 95e6, true, 0, 100, true),
            new Auction("5", "golden_gun", "Golden Gun", "golden gun", 1, "Steve", 10e6, 10e6, false, 0, 100, true));
        Market.Data data = new Market.Data(Map.of(), Map.of(), usual, now, List.of(), 2);
        assertEquals(List.of("2x Golden Gun for 120M, earns 73.9M"), market.bargains(data, 10_000_000, "Alex"));
        assertEquals(List.of(), market.bargains(data, 10_000_000, "Alex"));
        assertEquals(2, new Auctions().bargains(data, 10_000_000, "Alex").size());
    }

    @Test
    void knowsWhatOneUsuallyCosts() {
        List<Auction> listed = DoubleStream.of(90e6, 20e6, 80e6).mapToObj(price -> new Auction("" + price, "golden_gun", "Golden Gun", "golden gun", 1, "Steve", price, price, true, 0, 100, true)).toList();
        assertEquals(100e6, Market.usual(new Market.Data(Map.of(), Map.of(), Map.of("golden gun", 100e6), listed, List.of(), 1), "golden gun"));
        assertEquals(80e6, Market.usual(new Market.Data(Map.of(), Map.of(), Map.of(), listed, List.of(), 1), "golden gun"));
        assertEquals(-1, Market.usual(new Market.Data(Map.of(), Map.of(), Map.of(), listed.subList(0, 2), List.of(), 1), "golden gun"));
    }

}
