package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.eclipse.live.Swings.Swing;
import org.junit.jupiter.api.Test;

final class SwingsTest {
    @Test
    void readsHowAnItemSwings() {
        assertEquals(new Swing(50, "Spin"), Swings.read("50% spin"));
        assertEquals(new Swing(50, "Spin"), Swings.read(" SPIN 50 "));
        assertEquals(new Swing(100, "None"), Swings.read("none"));
        assertEquals(new Swing(10, "Normal"), Swings.read("1"));
        for (String wrong : new String[] {"", "-50", "0", "fast", "50 iron_sword"}) assertNull(Swings.read(wrong), wrong);
        Swing swing = new Swing(75, "Push");
        assertEquals(swing, Swings.read(swing.shown()));
    }

    @Test
    void changesSpeedAndStyle() {
        assertEquals(12, new Swing(50, "Normal").ticks(6));
        assertEquals(3, new Swing(200, "Normal").ticks(6));
        assertEquals(1, new Swing(200, "Normal").ticks(1));
        Swing swing = new Swing(50, "Normal");
        for (int i = 0; i < Swings.STYLES.size(); i++) swing = swing.next();
        assertEquals(new Swing(50, "Normal"), swing);
    }
}
