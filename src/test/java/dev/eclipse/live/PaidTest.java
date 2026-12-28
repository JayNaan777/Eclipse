package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

final class PaidTest {
    private static Sales.Sale read(String text) {
        return Paid.read(text, 5, item -> item.equals("Null Ovoid") ? 6_500_003 : -1);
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
    void tellsTheNewestPrice() {
        var last = Paid.last(List.of(new Sales.Sale(86_400_000, "chat", 300, "3x Goop"), new Sales.Sale(1, "chat", 50, "Goop"), new Sales.Sale(1, "chat", 50, "Rag")));
        assertEquals(new Paid.Last(100, 86_400_000), last.get("goop"));
        assertEquals(2, last.size());
        assertEquals("You paid 100 each on 2 Jan, §a+50%", Paid.line(last.get("goop"), 150, true, ZoneOffset.UTC));
        assertEquals("You paid 100 on 2 Jan, §c-25%", Paid.line(last.get("goop"), 75, false, ZoneOffset.UTC));
        assertEquals("You paid 100 on 2 Jan", Paid.line(last.get("goop"), -1, false, ZoneOffset.UTC));
    }
}
