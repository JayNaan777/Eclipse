package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class FriendsTest {
    private static final String LIST = "§9-----------------------------\n§6Friends (3)\n§732hz_ is currently offline\n§6[DRAGON] Steve is in the Village\n§c[DEV] Alex ♲ is in rift-1\n§9-----------------------------";
    private static final List<Friends.Friend> READ = List.of(new Friends.Friend("Steve", "the Village"), new Friends.Friend("Alex", "rift-1"), new Friends.Friend("32hz_", ""));
    private final Friends friends = new Friends();

    @Test
    void readsLineByLine() {
        friends.start(0);
        assertFalse(friends.isAnswer("Steve: hi", 10));
        for (String line : LIST.split("\n")) {
            assertNull(friends.all());
            assertTrue(friends.isAnswer(line, 20), line);
        }
        assertEquals(READ, friends.all());
        assertFalse(friends.isAnswer(LIST, 30));
    }

    @Test
    void readsAllAtOnce() {
        assertFalse(friends.isAnswer(LIST, 0));
        friends.start(0);
        assertTrue(friends.isAnswer(LIST, 10));
        assertEquals(READ, friends.all());
        friends.start(5000);
        assertFalse(friends.isAnswer(LIST, 9000));
    }
}
