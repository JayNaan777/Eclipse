package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class LongChatTest {
    /** As the game does it. */
    private static void add(List<Integer> chat, int message) {
        chat.addFirst(message);
        while (chat.size() > 100) chat.removeLast();
    }

    private static LongChat<Integer> chat(int limit, int messages) {
        LongChat<Integer> chat = new LongChat<>(List.of(), () -> limit);
        for (int i = 0; i < messages; i++) add(chat, i);
        return chat;
    }

    @Test
    void keepsMoreThanTheGameWants() {
        LongChat<Integer> chat = chat(300, 250);
        assertEquals(250, chat.size());
        assertEquals(List.of(249, 0), List.of(chat.getFirst(), chat.getLast()));
        for (int i = 250; i < 400; i++) add(chat, i);
        assertEquals(300, chat.size());
        assertEquals(List.of(399, 100), List.of(chat.getFirst(), chat.getLast()));
        assertEquals(100, chat(100, 250).size());
    }

    @Test
    void givesTheGameOnlyTheNewest() {
        List<Integer> seen = new ArrayList<>();
        for (int message : Lists.reverse(chat(300, 250))) seen.add(message);
        assertEquals(100, seen.size());
        assertEquals(List.of(150, 249), List.of(seen.getFirst(), seen.getLast()));
        seen.clear();
        for (int message : Lists.reverse(chat(300, 50))) seen.add(message);
        assertEquals(50, seen.size());
    }

    @Test
    void tellsOnceThatItWasCleared() {
        LongChat<Integer> chat = chat(300, 5);
        assertFalse(chat.wasCleared());
        chat.clear();
        assertTrue(chat.wasCleared());
        assertFalse(chat.wasCleared());
    }
}
