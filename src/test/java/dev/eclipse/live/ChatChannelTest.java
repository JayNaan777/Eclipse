package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ChatChannelTest {
    private final ChatChannel channel = new ChatChannel();

    @Test
    void readsTheChat() {
        assertEquals("global", ChatChannel.named("You are now chatting in GLOBAL."));
        assertEquals("party", ChatChannel.named("You are now in the PARTY channel"));
        assertEquals("guild", ChatChannel.named("Guild chat enabled. Type /gc to leave it."));
        assertEquals("", ChatChannel.named("[VIP] Alex: You are now chatting in GLOBAL."));
    }

    @Test
    void switchesOnce() {
        channel.want("party");
        assertEquals("party", channel.next(0));
        assertEquals("", channel.next(100));
        assertTrue(channel.isPublic());
        channel.chat("You are now chatting in PARTY.");
        assertEquals("", channel.next(200));
        assertFalse(channel.isPublic());
        channel.want("party");
        assertEquals("", channel.next(300));
        assertEquals("", channel.failed());
    }

    @Test
    void switchesAgainWhenItWasOnAlready() {
        channel.want("party");
        assertEquals("party", channel.next(0));
        channel.chat("You are now chatting in GLOBAL.");
        assertEquals("party", channel.next(50));
        channel.chat("You are now chatting in GLOBAL.");
        assertEquals("", channel.next(100));
        assertEquals("party", channel.failed());
        assertEquals("", channel.failed());
    }

    @Test
    void saysWhenTheServerDoesNotSwitch() {
        channel.want("party");
        assertEquals("party", channel.next(0));
        assertEquals("", channel.next(3000));
        assertEquals("party", channel.failed());
        assertTrue(channel.isPublic());
    }

    @Test
    void followsTheLastTab() {
        channel.want("party");
        assertEquals("party", channel.next(0));
        channel.want("guild");
        assertEquals("", channel.next(100));
        channel.chat("You are now chatting in PARTY.");
        assertEquals("guild", channel.next(200));
    }
}
