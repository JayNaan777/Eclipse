package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TooltipScrollTest {
    @Test
    void staysWhereYouCanReadIt() {
        // One that fits stops at the edges.
        assertEquals(120, TooltipScroll.moved(100, 20, 50, 400));
        assertEquals(5, TooltipScroll.moved(100, -200, 50, 400));
        assertEquals(345, TooltipScroll.moved(100, 900, 50, 400));
        // Of a longer one you see the start, the end, or what is between.
        assertEquals(5, TooltipScroll.moved(-103, 200, 500, 400));
        assertEquals(-105, TooltipScroll.moved(-103, -50, 500, 400));
        assertEquals(-53, TooltipScroll.moved(-103, 50, 500, 400));
    }
}
