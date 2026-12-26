package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.eclipse.live.Market.Auction;
import dev.eclipse.live.PriceGraph.Point;
import java.util.List;
import java.util.Map;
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
    void addsUpWhatYouOwn() {
        assertEquals(List.of("goop: 50", "null ovoid: 30 for 3"), PriceCheck.owned(Map.of("null ovoid", 3L, "goop", 1L, "dirt", 9L), item -> switch (item) {
            case "goop" -> 50;
            case "null ovoid" -> 10;
            default -> -1;
        }));
    }
}
