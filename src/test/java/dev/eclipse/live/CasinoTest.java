package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CasinoTest {
    @Test
    void readsWhatYouWon() {
        assertEquals(93_147_878, Casino.win(Text.plain("§6Huff N' Even More Puff §8» §a+93,147,878 Coins §7(0.75x)")));
        assertEquals(1_500_000, Casino.win("Huff N' Even More Puff  +1.5M Coins (3x)"));
        assertEquals(-1, Casino.win("[DRAGON] Alex: Huff N' Even More Puff  +93,147,878 Coins (0.75x)"));
        assertEquals(-1, Casino.win("Huff N' Even More Puff  Not enough coins!"));
        assertEquals(-1, Casino.win("Huff N' Even More Puff  -5 Coins"));
    }

    @Test
    void readsTheSpinButton() {
        assertEquals(124_197_171, Casino.price(List.of("Spin", "", "Bet: 124,197,171 Coins", "Win up to 5,000x", "Click to spin!")));
        assertEquals(500_000, Casino.price(List.of("SPIN", "500K")));
        assertEquals(500_000, Casino.price(List.of("Spin (500,000)")));
        assertEquals(2_000_000, Casino.price(List.of("Spin", "Credit: 38B Coins", "Page 1/144", "2M Coins")));
        assertEquals(0, Casino.price(List.of("Spin", "Bet: 500K Coins", "Free Spins: 7")));
        assertEquals(500_000, Casino.price(List.of("Spin", "3 hats give 10 free spins", "Costs", "500K Coins")));
        assertEquals(-1, Casino.price(List.of("Spin", "Returns 0.75x", "RTP 96%")));
        assertTrue(Casino.isSpin(List.of("SPIN")));
        assertFalse(Casino.isSpin(List.of("Auto Spin")));
        assertFalse(Casino.isSpin(List.of("Buy Free Spins")));
        assertFalse(Casino.isSpin(List.of("Spinning...")));
    }

    @Test
    void aSpinWithoutAMessageIsLost() {
        Casino casino = new Casino();
        assertEquals("", casino.text(1000, 0));
        casino.typed("casino", 33_766_722_081.0, true, 1);
        casino.spin(124_197_171);
        assertTrue(casino.text(33_642_524_910.0, 2).startsWith("§c-124,197,171\n1 spin for "));
        assertTrue(casino.text(33_642_524_910.0, 2).endsWith("\nPurse at start 33.7B\nPurse since then -124.1M"));
        casino.chat("Huff N' Even More Puff  +93,147,878 Coins (0.75x)", -1, 3);
        assertTrue(casino.text(-1, 4).startsWith("§c-31,049,293\n"));
        casino.chat("Huff N' Even More Puff  +93,147,879 Coins (0.75x)", -1, 5);
        assertTrue(casino.text(-1, 6).startsWith("§a+62,098,586\n"));
        casino.typed("casino", 5, false, 7);
        assertTrue(casino.text(-1, 7).startsWith("§a+62,098,586\n"));
        casino.typed("casino", 5, true, 7);
        assertTrue(casino.text(5, 8).startsWith("§a+0\n0 spins"));
        assertEquals("", casino.text(5, 700_000));
        assertTrue(casino.log().contains("3 chat 93147878: Huff N' Even More Puff  +93,147,878 Coins (0.75x)"));
        assertTrue(casino.log().contains("2 purse 33642524910"));
    }
}
