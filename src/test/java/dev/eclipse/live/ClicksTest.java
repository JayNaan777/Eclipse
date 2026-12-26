package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ClicksTest {
    @Test
    void countsPressesOfTheLastSecond() {
        Clicks clicks = new Clicks();
        boolean[] frames = {true, true, false, true, false, false, true};
        for (int i = 0; i < frames.length; i++) clicks.look(frames[i], i * 100);
        assertEquals(3, clicks.count(700));
        assertEquals(2, clicks.count(1000));
        assertEquals(0, clicks.count(1600));
    }
}
