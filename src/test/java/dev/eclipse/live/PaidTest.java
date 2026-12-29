package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

final class PaidTest {
    private static Sales.Sale read(String text) {
        Paid.Trade trade = Paid.read(text, 5, (item, buys) -> item.equals("Null Ovoid") ? 6_500_003 : -1);
        return trade == null || !trade.bought() ? null : trade.sale();
    }

    @Test
    void readsWhatYouBought() {
        assertEquals(new Sales.Sale(5, "chat", 12_000_000, "Strange Heart"), read("You purchased Strange Heart for 12,000,000 coins!"));
        assertEquals(new Sales.Sale(5, "chat", 100_000, "64x Enchanted Coal"), read("[Bazaar] Bought 64x Enchanted Coal for 100,000.5 coins!"));
        assertEquals(new Sales.Sale(5, "chat", 16_000, "64x Superboom TNT"), read("You bought Superboom TNT x64 for 16,000 Coins!"));
        assertEquals(new Sales.Sale(5, "chat", 65_000_030, "10x Null Ovoid"), read("[Bazaar] Your Buy Order for 10x Null Ovoid was filled!"));
        assertNull(read("[Bazaar] Your Buy Order for 10x Goop was filled!"));
        assertNull(read("[Bazaar] Your Sell Offer for 3x Crypt Cache was filled!"));
        assertNull(read("[Bazaar] Buy Order Setup! 10x Null Ovoid for 65,000,030 coins."));
        assertNull(read("Party > Alex: You purchased Goop for 5 coins"));
        assertNull(read("You bought 0x Goop for 5 coins"));
    }

    @Test
    void readsWhatYouSold() {
        assertEquals(new Paid.Trade(false, new Sales.Sale(5, "chat", 300, "3x Crypt Cache")), Paid.read("[Bazaar] Your Sell Offer for 3x Crypt Cache was filled!", 5, (item, buys) -> buys ? -1 : 100));
        assertEquals(new Paid.Trade(false, new Sales.Sale(5, "chat", 100, "64x Goop")), Paid.read("[Bazaar] Sold 64x Goop for 100 coins!", 5, (item, buys) -> -1));
        assertNull(Paid.read("You sold Goop x64 for 100 Coins!", 5, (item, buys) -> -1));
        var bought = Paid.prices(List.of(new Sales.Sale(9, "chat", 900, "Goop"), new Sales.Sale(4, "chat", 300, "3x Goop")));
        assertEquals(50.0, Paid.won(new Sales.Sale(5, "a", 250, "2x Goop"), bought));
        assertEquals(-650.0, Paid.won(new Sales.Sale(9, "a", 250, "Goop"), bought));
        assertNull(Paid.won(new Sales.Sale(3, "a", 250, "Goop"), bought));
    }

    @Test
    void addsUpTrades() {
        assertEquals(1_500_000, AuctionTotal.coins("1.5M coins"));
        assertEquals(10_000, AuctionTotal.coins("10,000 Coins"));
        assertEquals(6_720_000_000L, AuctionTotal.coins("Coins: 6,720,000,000"));
        assertEquals(-1, AuctionTotal.coins("Coins transaction"));
        assertEquals("You give 12M, you get §c5M", AuctionTotal.trade(12e6, 5e6, 0));
        assertEquals("You give 0, you get §a5M§7, 2 without a price", AuctionTotal.trade(0, 5e6, 2));
        assertEquals("", AuctionTotal.trade(0, 0, 0));
    }

    @Test
    void shortensCooldowns() {
        assertEquals(List.of("0.4", "1", "2", "100", "2m", "60m"), java.util.stream.LongStream.of(420, 1_000, 1_001, 99_999, 100_000, 3_600_000).mapToObj(Cooldowns::left).toList());
    }

    @Test
    void tellsTheNewestPrice() {
        var last = Paid.prices(List.of(new Sales.Sale(86_400_000, "chat", 300, "3x Goop"), new Sales.Sale(1, "chat", 50, "Goop"), new Sales.Sale(1, "chat", 50, "Rag")));
        assertEquals(new Paid.Last(100, 86_400_000), last.get("goop").getFirst());
        assertEquals(2, last.size());
        assertEquals("You paid 100 each on 2 Jan, §a+50%", Paid.line(last.get("goop").getFirst(), 150, true, ZoneOffset.UTC));
        assertEquals("You paid 100 on 2 Jan, §c-25%", Paid.line(last.get("goop").getFirst(), 75, false, ZoneOffset.UTC));
        assertEquals("You paid 100 on 2 Jan", Paid.line(last.get("goop").getFirst(), -1, false, ZoneOffset.UTC));
    }
}
