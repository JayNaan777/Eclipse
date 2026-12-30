package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

final class DarkAuctionTest {
    private static long at(String time) {
        return Instant.parse(time).toEpochMilli();
    }

    private static String next(String now) {
        return Instant.ofEpochMilli(DarkAuction.next(at(now))).toString();
    }

    @Test
    void startsOnEvenHoursInGermany() {
        assertEquals("2026-12-30T23:00:00Z", next("2026-12-30T21:00:00Z")); // 22:00, so midnight is next
        assertEquals("2026-12-30T21:00:00Z", next("2026-12-30T20:59:59Z"));
        assertEquals("2026-07-01T22:00:00Z", next("2026-07-01T20:30:00Z")); // midnight in summer
        // The clocks go from 2 to 3 in the night, and from 3 back to 2.
        assertEquals("2027-03-28T02:00:00Z", next("2027-03-28T00:30:00Z"));
        assertEquals("2027-10-31T00:00:00Z", next("2027-10-30T23:30:00Z"));
    }

    @Test
    void remindsOnce() {
        List<Integer> seen = new ArrayList<>();
        long start = at("2026-12-30T21:00:00Z");
        for (long now = start; now < start + 7_200_000; now += 50) DarkAuction.due(now - 50, now, minutes -> List.of(90, 60, 45, 5, 1).contains(minutes)).ifPresent(seen::add);
        assertEquals(List.of(90, 60, 45, 5, 1), seen);
        assertEquals(5, DarkAuction.due(at("2026-12-30T22:54:59Z"), at("2026-12-30T22:55:00Z"), minutes -> true).getAsInt());
        assertEquals(true, DarkAuction.due(0, start, minutes -> true).isEmpty());
        assertEquals(true, DarkAuction.due(at("2026-12-30T22:40:00Z"), at("2026-12-30T22:58:00Z"), minutes -> true).isEmpty());
    }

    @Test
    void readsYourOwnMinutes() {
        assertEquals(List.of(45, 45, 90, 119, 0, 0, 0, 0), List.of("45", " 45m", "1h 30m", "119", "120", "0", "soon", "20s").stream().map(DarkAuction::minutes).toList());
        assertEquals(List.of("1 minute", "45 minutes", "1 hour", "1 hour 1 minute", "1 hour 30 minutes"), List.of(1, 45, 60, 61, 90).stream().map(DarkAuction::before).toList());
    }
}
