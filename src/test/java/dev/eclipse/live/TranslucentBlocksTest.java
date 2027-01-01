package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.junit.jupiter.api.Test;

final class TranslucentBlocksTest {
    @Test
    void putsTheLinesOfAParagraphTogether() {
        // Two lines, a gap and a longer line on the left, then two on the right.
        var lines = List.of(new ScreenRectangle(1, 1, 60, 9), new ScreenRectangle(1, 10, 100, 9), new ScreenRectangle(1, 28, 200, 9), new ScreenRectangle(300, 1, 99, 9), new ScreenRectangle(250, 10, 149, 9));
        assertEquals(List.of(new ScreenRectangle(1, 1, 100, 18), new ScreenRectangle(1, 28, 200, 9), new ScreenRectangle(250, 1, 149, 18)), TranslucentBlocks.paragraphs(lines));
        assertEquals(List.of(), TranslucentBlocks.paragraphs(List.of()));
    }

    @Test
    void keepsTheColour() {
        assertEquals(0x80123456, TranslucentBlocks.fade(0xFF123456, 0.5f));
        assertEquals(0x03FFFFFF, TranslucentBlocks.fade(0xFFFFFFFF, 0.01f));
        assertEquals(0xB0101018, TranslucentBlocks.fade(0xB0101018, 1));
        assertEquals(0, TranslucentBlocks.fade(0, 0.3f));
    }
}
