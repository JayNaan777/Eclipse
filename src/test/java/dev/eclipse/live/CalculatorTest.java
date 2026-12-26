package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

final class CalculatorTest {
    @Test
    void worksOutSums() {
        String[][] sums = {{"=1.5m*3", "4500000"}, {"= 2 + 3 * 4", "14"}, {"=(2+3)*4", "20"}, {"=0.1+0.2", "0.3"}, {"=10/3", "3.33"}, {"=-5+2", "-3"},
            {"=1,000,000/64", "15625"}, {"=64x12", "768"}, {"=2b-500K", "1999500000"}, {"=7-7", "0"}, {"=10-2-3", "5"}};
        for (String[] sum : sums) assertEquals(sum[1], Calculator.result(sum[0]).toPlainString(), sum[0]);
    }

    @Test
    void leavesEverythingElse() {
        for (String text : new String[] {"", "1+1", "=", "=)", "=1+", "=(1", "=1/0", "=1.2.3", "=abc", "=2 pets", "=9b*9b*9b", "=" + "(".repeat(255)}) assertNull(Calculator.result(text), text);
    }
}
