package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.eclipse.live.ChatReplies.Question;
import org.junit.jupiter.api.Test;

final class ChatRepliesTest {
    @Test
    void findsQuestions() {
        assertEquals(new Question("Alex", "ping", "pc", ""), ChatReplies.question("Party > [MVP+] Alex: !ping", "Party", "Me"));
        assertEquals(new Question("Alex", "8ball", "guildchat", "will it drop?"), ChatReplies.question("Guild > Alex [Member]: !8BALL will it drop?", "Party and guild", "Me"));
        assertEquals(new Question("Alex", "tps", "msg Alex", ""), ChatReplies.question("From [VIP] Alex: !tps", "All", "Me"));
        assertEquals(new Question("Alex", "tps", "pc", ""), ChatReplies.question("Party > [DRAGON] Alex : !tps", "Party", "Me"));
        assertNull(ChatReplies.question("Guild > Alex: !ping", "Party", "Me"));
        // Your own, wherever you type them.
        assertEquals(new Question("Me", "loc", "pc", ""), ChatReplies.question("Party > [DRAGON] Me: !loc", "Party", "Me"));
        assertEquals(new Question("Me", "loc", "", ""), ChatReplies.question("[DRAGON] Me: !loc", "Party", "Me"));
        assertEquals(new Question("Me", "loc", "guildchat", ""), ChatReplies.question("Guild > Me: !loc", "Party", "Me"));
        assertEquals(new Question("Me", "loc", "msg Alex", ""), ChatReplies.question("To [VIP] Alex: !loc", "Party", "Me"));
        assertNull(ChatReplies.question("From Alex: !ping", "Party and guild", "Me"));
        for (String other : new String[] {"Alex: !ping", "Party > Alex: hi !ping", "Party > Alex: ping"}) assertNull(ChatReplies.question(other, "All", "Me"), other);
    }

    @Test
    void invitesOnlyNames() {
        assertEquals("p invite Sam", invite("Party > [MVP+] Alex: !invite Sam please"));
        assertEquals("p invite Alex", invite("Guild > Alex: !inv"));
        assertEquals("p invite Alex", invite("From [VIP] Alex: !inv"));
        assertNull(invite("Party > Alex: !inv"));
        assertNull(ChatReplies.invite(ChatReplies.question("Party > Alex: !invite Sam", "All", "Me"), false));
        assertNull(invite("Party > Alex: !invite /kick"));
    }

    @Test
    void warpsOnlyTheParty() {
        for (String said : new String[] {"!w", "!warp"}) assertEquals("p warp", ChatReplies.warp(ChatReplies.question("Party > [VIP] Alex: " + said, "Party", "Me")));
        assertNull(ChatReplies.warp(ChatReplies.question("Guild > Alex: !warp", "All", "Me")));
    }

    private static String invite(String line) {
        return ChatReplies.invite(ChatReplies.question(line, "All", "Me"), true);
    }

    @Test
    void tellsWhoNeedsDowntimeAndWhy() {
        assertEquals("Alex needs downtime: brb, food: für 5 min", ChatReplies.downtime("§9Party §8> §b[MVP§c+§b] Alex§f: !dt brb, food: für 5 min"));
        assertEquals("Alex needs downtime: selling", ChatReplies.downtime("Party > [DRAGON] Alex ✦: !DOWNTIME selling"));
        assertEquals("Alex needs downtime", ChatReplies.downtime("Guild > Alex: !dt"));
        assertEquals("Alex needs downtime: " + "a".repeat(60) + "...", ChatReplies.downtime("Party > Alex: !dt " + "a".repeat(90)));
        for (String other : new String[] {"Alex: !dt", "Party > Alex: !dtx", "Party > Alex: no !dt", "Party > Alex: !ping"}) assertEquals("", ChatReplies.downtime(other), other);
    }

    @Test
    void givesYourOwnAnswers() {
        var answers = java.util.Map.of("discord", "Our Link", "!ping", "Fast", "long", "x".repeat(300));
        assertEquals("Our Link", ChatReplies.own("discord", answers));
        assertEquals("Fast", ChatReplies.own("ping", answers));
        assertEquals(200, ChatReplies.own("long", answers).length());
        assertEquals(null, ChatReplies.own("tps", answers));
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
