package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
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

    @Test
    void keepsTheNetworthOfEachDay() {
        String saved = NetworthDays.add("", 20_000, 1_000_000);
        saved = NetworthDays.add(saved, 20_001, 5);
        saved = NetworthDays.add(saved, 20_001, 3_500_000.4);
        saved = NetworthDays.add(saved, 20_003, 3_000_000);
        assertEquals(List.of("7 Oct: 3M, -500k", "5 Oct: 3.5M, +2.5M", "4 Oct: 1M"), NetworthDays.lines(saved));
        assertEquals(List.of(), NetworthDays.lines("nonsense"));
        for (int day = 0; day < 100; day++) saved = NetworthDays.add(saved, day, 1);
        assertEquals(60, NetworthDays.lines(saved).size());
        assertEquals(12.5, NetworthDays.total("{\"total\":12.5,\"hidden\":false}"));
        assertEquals(0, NetworthDays.total("{\"total\":12.5,\"hidden\":true}"));
        assertEquals(0, NetworthDays.total("{\"total\":null}"));
    }
}
