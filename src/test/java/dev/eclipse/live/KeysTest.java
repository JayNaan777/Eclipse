package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.junit.jupiter.api.Test;

final class KeysTest {
    @Test
    void mouseButtonsAreKeysToo() {
        assertEquals("mouse.4", Keys.name(new MouseButtonEvent(0, 0, new MouseButtonInfo(3, 0))));
        assertEquals("mouse.middle", Keys.name(new MouseButtonEvent(0, 0, new MouseButtonInfo(2, 0))));
        assertEquals("", Keys.name(new MouseButtonEvent(0, 0, new MouseButtonInfo(0, 0))));
        assertEquals(-103, Keys.code("mouse.4"));
        assertEquals(-102, Keys.code("Mouse Middle"));
        assertEquals(75, Keys.code("K"));
        assertEquals(-1, Keys.code("nonsense"));
        assertNotEquals(-1, Keys.code("mouse.8"));
    }
}
