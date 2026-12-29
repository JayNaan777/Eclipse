package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RangeTest {
    @Test
    void slidesInStepsAndTakesExactNumbers() {
        var blocks = new Range(0.5, 50, 0.5);
        assertEquals(0.5, blocks.at(0));
        assertEquals(50, blocks.at(1));
        assertEquals(25.5, blocks.at(0.505));
        assertEquals(2.37, blocks.fit(2.37));
        assertEquals(50, blocks.fit(999));
        var seconds = new Range(1, 600, 5);
        assertEquals(1, seconds.at(0));
        assertEquals(300, seconds.at(0.5));
        assertEquals(63, seconds.fit(63));
        assertEquals(63, seconds.fit(63.4));
        for (var range : new Range[] {blocks, seconds}) assertEquals(20, range.at(range.share(20)));
        assertEquals(0, blocks.share(0.1));
    }

    @Test
    void spreadsOutBigNumbers() {
        var coins = new Range(1, 10_000_000, 0);
        assertEquals(1, coins.at(0));
        assertEquals(10_000_000, coins.at(1));
        assertEquals(3200, coins.at(0.5));
        assertEquals(100_000, coins.at(coins.share(100_000)));
        assertEquals(123_456, coins.fit(123_456));
    }

    @Test
    void goesDownToTinyNumbers() {
        var close = new Range(0.00001, 100, 0);
        assertEquals(0.00001, close.at(0));
        assertEquals(100, close.at(1));
        assertEquals(0.032, close.at(0.5));
        assertEquals("0.00001", Range.text(close.fit(0)));
        // Every number you type stays as it is.
        for (String typed : new String[] {"0.00001", "0.00032", "0.1", "2.5", "3", "100"}) assertEquals(typed, Range.text(close.fit(Range.read(typed))));
        assertEquals(0.00001, Range.read("0,00001"));
        assertEquals(0.125, Range.read("0,125"));
    }

    @Test
    void readsWhatIsTyped() {
        assertEquals(2.5, Range.read("2,5"));
        assertEquals(2.5, Range.read(" 2.5 "));
        assertEquals(1500, Range.read("1,5k"));
        assertEquals(100_000, Range.read("100,000"));
        assertEquals(Double.NaN, Range.read(""));
        assertEquals(-3, Range.read("-3"));
        assertEquals(-2.5, new Range(-10, 10, 0.5).fit(Range.read("-2,5")));
        assertEquals(Double.NaN, Range.read("-"));
        assertEquals(Double.NaN, Range.read("Off"));
        assertEquals("2.5", Range.text(2.5));
        assertEquals("100000", Range.text(100_000));
    }
}
