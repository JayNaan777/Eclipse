package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class ServerTextCopyTest {
    @Test
    void leavesPlayerChatOut() {
        assertTrue(ServerText.fromServer("RARE DROP! Core (+250% Magic Find)"));
        assertFalse(ServerText.fromServer("From [MVP+] Alex: hi"));
        assertFalse(ServerText.fromServer("Party > Alex: hi"));
        assertFalse(ServerText.fromServer("Alex » hi"));
        assertTrue(ServerText.fromServer(" » Alex placed a Summoning Eye! (5/8)"));
        assertFalse(ServerText.fromServer("<Alex> hi"));
        assertEquals("== Chat ==\na\n", ServerText.write(Map.of("Chat", List.of("a", " "))));
    }
}
