package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StorageViewTest {
    @Test
    void knowsThePages() {
        assertEquals(-1, StorageView.number("§8Storage"));
        assertEquals(0, StorageView.number("Ender Chest"));
        assertEquals(3, StorageView.number("Storage Page (3/7)"));
        assertEquals(12, StorageView.number("§aStorage Page 12"));
        assertEquals(-2, StorageView.number("Bazaar"));
    }

    @Test
    void startsANewRow() {
        for (int[] each : new int[][] {{0, 0, 0}, {1, 0, 1}, {4, 3, 1}, {5, 0, 2}}) {
            assertEquals(each[1], StorageView.column(each[0], 4));
            assertEquals(each[2], StorageView.row(each[0], 4));
        }
    }
}
