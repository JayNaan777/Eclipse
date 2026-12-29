package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

final class InvitesTest {
    @Test
    void knowsWhoInvites() {
        assertEquals("Alex", Invites.party("[MVP+] Alex has invited you to join their party!"));
        assertEquals("Alex", Invites.party("-----------\nAlex has invited you to join their party!\nClick here"));
        assertEquals("", Invites.party("Steve: Alex has invited you to join their party!"));
        assertEquals("", Invites.party("Party > [VIP] Steve: Alex has invited you to join their party!"));
    }

    @Test
    void acceptsTheNewestOnce() {
        Invites invites = new Invites();
        invites.offer("Alex", "", 0);
        assertEquals("", invites.press(false, 1));
        assertEquals("p accept Alex", invites.press(true, 2));
        assertEquals("", invites.press(true, 3));
        assertEquals("", invites.press(false, 4));
        assertEquals("", invites.press(true, 5));
        invites.press(false, 6);

        Component trade = Component.literal("You have received a trade request from Steve");
        assertEquals("", Invites.click(trade));
        invites.offer("", Invites.click(trade.copy().append(Component.literal(" ").withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand("/trade accept Steve"))))), 10);
        assertEquals("trade accept Steve", invites.press(true, 11));
        invites.press(false, 12);
        invites.offer("", "", 20);
        assertEquals("", invites.press(true, 21));
        invites.press(false, 22);
        invites.offer("Alex", "", 30);
        assertEquals("", invites.press(true, 60_031));
    }
}
