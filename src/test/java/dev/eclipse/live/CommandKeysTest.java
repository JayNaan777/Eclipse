package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.eclipse.live.CommandKeys.Bind;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

final class CommandKeysTest {
    @Test
    void readsKeyAndCommand() {
        assertEquals(new Bind(GLFW.GLFW_KEY_K, "warp hub"), CommandKeys.parse(" K  /warp hub "));
        assertEquals(new Bind(GLFW.GLFW_KEY_F6, "is"), CommandKeys.parse("f6 /is"));
        for (String odd : new String[] {"", "k", "k hello", "k /", "k / is", "nokey /is", "/is"}) assertNull(CommandKeys.parse(odd), odd);
    }
}
