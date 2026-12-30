package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PartyListTest {
    private static final String LIST = "§9-----------------\n§6Party Members (4)\n\n§eParty Leader: §b[MVP§c+§b] Steve §a●\n§eParty Moderators: §7Eve §c●\n§eParty Members: §a[VIP] Alex §a● §7Me §a●\n§9-----------------";
    private final PartyList party = new PartyList();

    @Test
    void readsTheList() {
        party.chat(LIST, "Me");
        assertEquals("Steve (leader)\nEve (moderator)\nAlex\nMe", party.lines());
        for (String line : LIST.split("\n")) party.chat(line, "Me");
        assertEquals("Steve (leader)\nEve (moderator)\nAlex\nMe", party.lines());
    }

    @Test
    void followsTheMessages() {
        party.chat(LIST, "Me");
        party.chat("[VIP] Bob joined the party.", "Me");
        party.chat("Eve has left the party.", "Me");
        party.chat("[VIP] Alex has been removed from the party.", "Me");
        party.chat("The party was transferred to Me by [MVP+] Steve", "Me");
        party.chat("[VIP] Alex: Alex joined the party.", "Me");
        assertEquals("Steve\nMe (leader)\nBob", party.lines());
        party.chat("[MVP+] Steve has disbanded the party!", "Me");
        assertEquals("", party.lines());
    }

    @Test
    void asksAgainWhenRanksChange() {
        party.chat(LIST, "Me");
        assertFalse(party.asks(10_000));
        party.chat("[MVP+] Steve has promoted Alex to Party Moderator", "Me");
        party.asks(20_000);
        assertTrue(party.asks(22_000));
        party.chat(LIST.replace("§7Eve §c●", "§7Eve §c● §a[VIP] Alex §a●").replace("Members: §a[VIP] Alex §a●", "Members:"), "Me");
        assertEquals("Moderator", party.rank("Alex"));
        assertTrue(party.isLeader("Steve") && !party.isLeader("Me"));
        assertTrue(party.mayInvite("Steve") && party.mayInvite("Alex") && !party.mayInvite("Me"));
        assertTrue(new PartyList().mayInvite("Me") && !new PartyList().isLeader("Me"));
    }

    @Test
    void asksOnlyWhenItHasTo() {
        assertFalse(party.asks(0));
        assertTrue(party.asks(2000));
        assertFalse(party.isAnswer("Steve: hi", 2100));
        assertTrue(party.isAnswer("§cYou are not in a party.", 2200));
        assertFalse(party.isAnswer("§cYou are not in a party.", 2300));
        party.chat("§cYou are not in a party.", "Me");
        assertFalse(party.asks(60_000));
        party.chat("[VIP] Me joined the party.", "Me");
        assertFalse(party.asks(61_000));
        assertTrue(party.asks(63_000));
        assertTrue(party.isAnswer(LIST, 63_100));
        party.chat(LIST, "Me");
        assertFalse(party.asks(70_000));
        assertEquals("Steve (leader)\nEve (moderator)\nAlex\nMe", party.lines());
    }
}
