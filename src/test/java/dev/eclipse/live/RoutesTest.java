package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParseException;
import java.util.List;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

final class RoutesTest {
    @Test
    void goesRoundAndRound() {
        assertEquals(2, Routes.nearest(new double[] {9, 8, 1, 7}));
        assertEquals(1, Routes.advance(new double[] {9, 8, 9, 9, 9}, 1, 4));
        assertEquals(2, Routes.advance(new double[] {9, 3, 9, 9, 9}, 1, 4));
        assertEquals(0, Routes.advance(new double[] {9, 9, 9, 9, 3}, 4, 4));
        // One left out is fine, a spot much further on is only passing by.
        assertEquals(3, Routes.advance(new double[] {9, 9, 3, 9, 9}, 1, 4));
        assertEquals(1, Routes.advance(new double[] {9, 9, 9, 9, 3}, 1, 4));
        assertEquals(0, Routes.advance(new double[] {3}, 0, 4));
    }

    @Test
    void sharesRoutes() {
        List<int[]> spots = Routes.read("[{\"x\":1,\"y\":2,\"z\":-3,\"r\":0,\"options\":{\"name\":1}},{\"x\":4.5,\"y\":5,\"z\":-6.5}]");
        assertArrayEquals(new int[] {4, 5, -7}, spots.get(1));
        assertArrayEquals(spots.toArray(), Routes.read(Routes.write(spots)).toArray());
        for (String wrong : List.of("", "hello", "{}", "[1]", "[{\"x\":1}]", "[{\"x\":\"a\",\"y\":1,\"z\":1}]", "null")) assertTrue(Routes.read(wrong).isEmpty(), wrong);
        assertThrows(JsonParseException.class, () -> Routes.parse("{\"a\":{\"place\":\"b\",\"spots\":[[1,2]]}}"));
    }

    @Test
    void keepsAWeekOfPrices() {
        TreeMap<Long, Double> days = new TreeMap<>();
        assertTrue(PriceHistory.add(days, 1000, 20_000));
        assertFalse(PriceHistory.add(days, 1100, 20_000));
        assertTrue(PriceHistory.add(days, 1500, 20_002));
        assertEquals(List.of("6 Oct  1.5k (+50%)", "4 Oct  1k"), PriceHistory.lines(days));
        for (int day = 0; day < 9; day++) PriceHistory.add(days, 1, 20_010 + day);
        assertEquals(7, days.size());
        assertThrows(JsonParseException.class, () -> PriceHistory.parse("{\"a\":{\"1\":0}}"));
    }
}
