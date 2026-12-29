package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class VitalsTest {
    @Test
    void readsBothFromTheTextAboveTheHotbar() {
        String bar = "4,250/5,000❤   468✯ Magic Find   ✎ Mana 1,025/2,050";
        Vitals health = new Vitals(Vitals.HEALTH);
        Vitals mana = new Vitals(Vitals.MANA);
        assertEquals("4,250/5,000", health.update(bar, 0));
        assertEquals(0.85f, health.share(), 1e-6);
        assertEquals("1,025/2,050", mana.update(bar, 0));
        assertEquals(0.5f, mana.share(), 1e-6);
        assertEquals("300/400", mana.update("100/100❤     300/400✎ Mana", 0));
        assertEquals("6k/5k", health.update("6k/5k ❤", 0));
        assertEquals(1, health.share());
        // Another message is there for a moment.
        assertEquals("6k/5k", health.update("+20 Combat (1,200/5,000)", 5000));
        assertEquals("", health.update("", 9000));
    }
}
