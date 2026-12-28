package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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

    @Test
    void findsTheToken() {
        String token = "github_pat_" + "a1B2_".repeat(8);
        assertEquals(token, Text.token(" " + token + "\n"));
        assertEquals(token, Text.token("github_token=" + token));
        for (String other : new String[] {"", "github_pat_", "/warp hub", token + " and more", "see " + token}) assertEquals("", Text.token(other), other);
    }

    @Test
    void savesWhatTheScreenShows() {
        assertArrayEquals(new String[] {"k", "/warp hub"}, KeyScreen.split(" k  /warp hub", " "));
        assertArrayEquals(new String[] {"k", "golden dragon"}, KeyScreen.split("k > golden dragon", " > "));
        assertEquals("k > golden dragon", KeyScreen.join("k", "golden dragon", " > "));
        assertEquals(new Bind(GLFW.GLFW_KEY_LEFT_ALT, "warp hub"), CommandKeys.parse(KeyScreen.join("Left Alt", "warp hub", " ")));
        assertEquals("", KeyScreen.join("", "/is", " "));
        assertEquals("", KeyScreen.join("k", " ", " "));
    }
}
