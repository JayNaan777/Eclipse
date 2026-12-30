package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ProfitTest {
    @Test
    void countsFromTheFirstPurse() {
        Profit profit = new Profit();
        assertEquals("-", profit.update("", 0));
        assertEquals("+0", profit.update("1,000,000.9", 1_000));
        assertEquals("+500k", profit.update("1,500,000", 31_000));
        assertEquals("+500k, +1M/h", profit.update("", 1_801_000));
        assertEquals("-250k, -250k/h", profit.update("750,000", 3_601_000));
        for (String odd : new String[] {".5", ",", "99999999999999999999"}) assertEquals("-250k, -250k/h", profit.update(odd, 3_601_000), odd);
        profit.restart();
        assertEquals("+0", profit.update("750,000", 3_700_000));
    }

}
