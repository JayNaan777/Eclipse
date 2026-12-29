package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class NewsTest {
    @Test
    void tellsOnlyWhatIsNew() {
        List<String> lines = List.of("Snake: eat apples", "Two", "One");
        assertEquals("New in Eclipse: Snake", News.told(0, lines));
        assertEquals("New in Eclipse: Snake and 1 more", News.told(1, lines));
        assertEquals("New in Eclipse: Snake", News.told(2, lines));
        assertEquals("", News.told(3, lines));
        assertTrue(News.LINES.stream().allMatch(line -> line.length() <= 52));
    }
}
