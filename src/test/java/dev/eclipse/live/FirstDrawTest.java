package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class FirstDrawTest {
    @Test
    void spreadsNewPicturesOverSeveralFrames() {
        List<Object> items = Stream.generate(Object::new).limit(30).toList();
        assertEquals(12, frame(items));
        assertEquals(24, frame(items));
        assertEquals(30, frame(items));
        assertEquals(30, frame(items));
    }

    private static long frame(List<Object> items) {
        FirstDraw pictures = new FirstDraw();
        return items.stream().filter(pictures::allows).count();
    }
}
