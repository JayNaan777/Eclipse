package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class SackFeedTest {
    private final Map<String, Long> stored = new HashMap<>(Map.of("goop", 4L));
    private final SackFeed feed = new SackFeed(0);

    private boolean chat(String line, long now) {
        assertTrue(feed.isAnswer(line, now), line);
        return feed.chat(line, now, stored, id -> id.replace('_', ' '));
    }

    @Test
    void asksOnceAndKeepsUpWithTheDrops() {
        assertEquals("", feed.next(1000));
        assertEquals("zenith on", feed.next(1500));
        assertEquals("", feed.next(1600));
        assertFalse(chat("[Zenith] status {\"on\":true,\"bossDrops\":true}", 1700));
        assertEquals("zenith sacks", feed.next(1700));
        assertTrue(chat("[Zenith] sacks {\"sacks\":{\"null_ovoid\":12,\"rotten_flesh\":0}}", 1800));
        assertEquals(Map.of("null ovoid", 12L, "rotten flesh", 0L), stored);
        assertTrue(chat("[Zenith] sack {\"item\":\"null_ovoid\",\"count\":3,\"source\":\"loot_drop\"}", 5000));
        assertEquals(15, stored.get("null ovoid"));
        assertEquals("", feed.next(60_000));
        assertFalse(chat("[Zenith] sack {\"item\":\"null_ovoid\",\"count\":3,\"source\":\"other\"}", 60_000));
        assertEquals(15, stored.get("null ovoid"));
        assertEquals("zenith sacks", feed.next(60_000));
        feed.ask();
        assertEquals("", feed.next(69_999));
        assertEquals("zenith sacks", feed.next(70_000));
    }

    @Test
    void leavesWhatItHasWhenAnAnswerIsBroken() {
        for (String broken : new String[] {"sacks {\"sacks\":{\"a", "sacks {}", "sacks [1]", "kill {\"name\":\"x\"}"}) assertFalse(chat("[Zenith] " + broken, 0), broken);
        assertEquals(Map.of("goop", 4L), stored);
        assertFalse(feed.isAnswer("Alex: [Zenith] sacks {\"sacks\":{}}", 0));
        assertFalse(feed.isAnswer("[Zenith] is a mod", 0));
    }

    @Test
    void stopsWhenTheServerDoesNotKnowIt() {
        assertFalse(feed.isAnswer("Unknown command", 1000));
        feed.next(1500);
        assertFalse(chat("Unknown command. Type \"/help\" for help.", 1600));
        assertEquals("", feed.next(100_000));
        SackFeed silent = new SackFeed(0);
        int asked = 0;
        for (long now = 0; now < 100_000; now += 50) if (!silent.next(now).isEmpty()) asked++;
        assertEquals(3, asked);
    }
}
