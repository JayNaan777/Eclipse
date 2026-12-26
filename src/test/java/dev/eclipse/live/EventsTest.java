package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class EventsTest {
    @Test
    void knowsTheEvents() {
        assertEquals("Special Zealot", EventAlerts.of("A special Zealot has spawned nearby!"));
        assertEquals("Protector is rising", EventAlerts.of("The ground begins to shake as an Endstone Protector rises from below!"));
        assertEquals("Server restarts soon", EventAlerts.of("[Important] This server will restart soon: Game Update"));
        assertEquals("", EventAlerts.of("Alex: a special zealot has spawned"));
        assertEquals("", EventAlerts.of("Party > [MVP+] Alex: fire sale"));
        assertEquals("", EventAlerts.of("<Alex> fire sale"));
        assertEquals("", EventAlerts.of("[DRAGON] Alex : fire sale"));
        assertEquals("", EventAlerts.of("You died."));
        assertEquals("OddlyToasty", EventAlerts.trade("You have received a trade request from OddlyToasty"));
        assertEquals("", EventAlerts.trade("The trade request from OddlyToasty has expired!"));
        assertEquals("", EventAlerts.trade("Alex: You have received a trade request from Steve"));
        assertEquals("First to find the staff member holding the Bo...", EventAlerts.broadcast("[Broadcast] First to find the staff member holding the Boosters in Hub 1"));
        assertEquals("", EventAlerts.broadcast("Alex: [Broadcast] free coins"));
        assertEquals(List.of("1. Alex: 57.1T", "2. Steve: 5"), Richest.lines("{\"rows\":[{\"username\":\"Alex\",\"value\":57122264067319.16},{\"username\":\"Steve\",\"value\":5}]}"));
        assertEquals("Fireball!", EventAlerts.of("[BOSS] Arcane Dragon: Taste my FIREBALL!"));
        assertEquals("Don't move!", EventAlerts.of("[BOSS] Golden Dragon: I will kill anyone who moves!"));
        assertEquals("Protector has risen", EventAlerts.of("The Endstone Protector has emerged from the ground!"));
    }

    @Test
    void looksItemsUp() {
        assertEquals("ahs Golden Dragon", MarketKey.command("[Lvl 100] Golden Dragon", ""));
        assertEquals("bazaar Enchanted Diamond", MarketKey.command("Enchanted Diamond x64", "Bazaar"));
    }

    @Test
    void readsTheRiftTime() {
        RiftTime rift = new RiftTime();
        assertEquals("", rift.text(0));
        assertFalse(rift.read("THE RIFT closes in 39:53", 30, 0));
        assertEquals("39:53", rift.text(0));
        assertFalse(rift.read("THE RIFT is coming apart - 1:15", 30, 50));
        assertTrue(rift.read("GET OUT - 0:29", 30, 100));
        assertFalse(rift.read("GET OUT - 0:28", 30, 200));
        assertEquals("0:28", rift.text(200));
        // More time puts the warning back.
        assertFalse(rift.read("THE RIFT is fraying - 3:14", 30, 300));
        assertTrue(rift.read("GET OUT - 0:30", 30, 400));
        assertFalse(rift.read("Ender Dragon 1:00", 90, 500));
        assertEquals("", rift.text(6000));
    }

    @Test
    void readsTheServersTimers() {
        assertEquals(new ChatTimers("Dragon Egg", 45_000), ChatTimers.of("The Dragon Egg is respawning in 45 seconds."));
        assertEquals(new ChatTimers("Dragon Egg", 60_000), ChatTimers.of("Dragon Egg is respawning in 1 minute."));
        assertEquals(new ChatTimers("Goop Bait", 300_000), ChatTimers.of("The bait sinks in. The altar calls for 5 minutes."));
        assertNull(ChatTimers.of("Alex: The Dragon Egg is respawning in 45 seconds."));
    }
}
