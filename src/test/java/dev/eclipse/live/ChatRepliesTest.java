package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.eclipse.live.ChatReplies.Question;
import org.junit.jupiter.api.Test;

final class ChatRepliesTest {
    @Test
    void findsQuestions() {
        assertEquals(new Question("ping", "pc", ""), ChatReplies.question("Party > [MVP+] Alex: !ping", "Party"));
        assertEquals(new Question("8ball", "guildchat", "will it drop?"), ChatReplies.question("Guild > Alex [Member]: !8BALL will it drop?", "Party and guild"));
        assertEquals(new Question("tps", "msg Alex", ""), ChatReplies.question("From [VIP] Alex: !tps", "All"));
        assertEquals(new Question("tps", "pc", ""), ChatReplies.question("Party > [DRAGON] Alex : !tps", "Party"));
        assertNull(ChatReplies.question("Guild > Alex: !ping", "Party"));
        assertNull(ChatReplies.question("From Alex: !ping", "Party and guild"));
        for (String other : new String[] {"Alex: !ping", "Party > Alex: hi !ping", "Party > Alex: ping", "To Alex: !ping"}) assertNull(ChatReplies.question(other, "All"), other);
    }

    @Test
    void replacesKnownCodes() {
        assertEquals("I ❤ you ★", Emojis.replace("I :heart: you :STAR:"));
        assertEquals("12:30:45 :nope: :", Emojis.replace("12:30:45 :nope: :"));
    }

    @Test
    void measuresTheServer() {
        ServerSpeed speed = new ServerSpeed();
        for (int i = 0; i < 400; i++) speed.tick(1000 + i, i * 50L);
        assertEquals(20, speed.tps());
        // Ten ticks a second: our clock runs ahead and is set back every two seconds.
        long real = 0;
        // Lag is forgotten soon, although nothing needs correcting afterwards.
        speed = new ServerSpeed();
        speed.tick(1000, 0);
        speed.tick(1010, 5_000);
        assertEquals(2, speed.tps(), 0.1);
        for (int i = 1; i <= 200; i++) speed.tick(1010 + i, 5_000 + i * 50L);
        assertEquals(14, speed.tps(), 0.1);
        for (int i = 201; i <= 400; i++) speed.tick(1010 + i, 5_000 + i * 50L);
        assertEquals(20, speed.tps(), 0.1);
        speed = new ServerSpeed();
        for (int packet = 0; packet < 10; packet++) for (int i = 0; i < 40; i++, real += 50) speed.tick(1000 + packet * 20L + i, real);
        assertEquals(10, speed.tps(), 0.5);
    }
}
