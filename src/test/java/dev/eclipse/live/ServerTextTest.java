package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.eclipse.live.Cooldowns.Ability;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

final class ServerTextTest {
    @Test
    void readsWhatDragSimShows() {
        ServerInfo info = new ServerInfo();
        assertEquals("", info.area());
        info.sidebar(List.of("dragsim.co", "The End", "Coins: 12.5m", "Gems: 1,250", "Protector: Rising (Tier 3/5, 120 kills left)"));
        info.tab(Stream.of("[312] Steve"));
        assertEquals("The End", info.area());
        assertEquals("12.5m", info.purse());
        assertEquals("Rising (Tier 3/5, 120 kills left)", info.protector());
        info.tab(Stream.of("Protector: Spawned!"));
        info.tab(Stream.of("  §fNext expiry: §a39m 09s ", " "));
        assertEquals(List.of("Next expiry: 39m 09s"), info.listed());
        info.tab(Stream.of("Protector: Spawned!"));
        assertEquals("Spawned!", info.protector());
        // Without a sidebar the tab list has to do.
        info.sidebar(List.of());
        info.tab(Stream.of("Coins123", "§b§lArea: §7Crypts", "§f Gems: §a2,000", "§f Coins: §633,766,722,081", "§a§l         Hub §r§f(62) §74/4", "Voidgloom Seraph IV"));
        assertEquals("Crypts", info.area());
        assertEquals("33,766,722,081", info.purse());
        assertEquals("voidgloom seraph iv", info.sidebar());
        info.sidebar(List.of("Late Winter 3rd", " ⏣ Dragon's Nest", "Purse: 1,234,567.8 (+5)"));
        assertEquals("Dragon's Nest", info.area());
        for (String cave : new String[] {" ⏣ Wormhole Cave", "◎ Wormhole Cave"}) {
            info.sidebar(List.of(cave, "Name: Alex"));
            assertEquals("Wormhole Cave", info.area());
        }
        info.sidebar(List.of(" ⏣ Dragon's Nest", "Purse: 1,234,567.8 (+5)"));
        assertEquals("1,234,567.8", info.purse());
    }

    @Test
    void readsDrillFuel() {
        assertEquals("25.0%", Drill.fuel(List.of("Fuel: 5,000 / 20,000"), -1));
        assertEquals("25.0%", Drill.fuel(List.of("Drill Fuel", "5,000/20,000"), -1));
        assertEquals("25.0%", Drill.fuel(List.of("Tank", "20,000 Fuel Capacity"), 5000));
        assertEquals("5,000", Drill.fuel(List.of("Mining Speed: +5"), 5000));
        assertEquals("", Drill.fuel(List.of("Fuel"), -1));
    }

    @Test
    void readsCooldowns() {
        assertEquals(new Ability("Ice Bolt", 1500), Cooldowns.parse(List.of("Damage: +10", "Ability: Ice Bolt RIGHT CLICK", "Throws ice.", "Mana Cost: 50", "Cooldown: 1.5s"), false));
        assertEquals(new Ability("Heal", 90_000), Cooldowns.parse(List.of("Item Ability: Heal  RIGHT CLICK", "Cooldown: 1m 30s"), false));
        assertNull(Cooldowns.parse(List.of("Ability: Odd RIGHT CLICK", "Cooldown: 99999999999m"), false));
        assertNull(Cooldowns.parse(List.of("Ability: Slam LEFT CLICK", "Cooldown: 5s"), false));
        assertNull(Cooldowns.parse(List.of("Ability: Hide SNEAK RIGHT CLICK", "Cooldown: 5s"), false));
        assertNull(Cooldowns.parse(List.of("Ability: Free RIGHT CLICK", "Mana Cost: 5"), false));
        var hype = List.of("Ability: Astral Rift SNEAK RIGHT CLICK", "Mana Cost: 600", "Cooldown: 5s", "", "Ability: Wither Impact  RIGHT CLICK", "Mana Cost: 200");
        assertEquals(new Ability("Astral Rift", 5000), Cooldowns.parse(hype, true));
        assertNull(Cooldowns.parse(hype, false));
        assertEquals(new Ability("Heal", 5000), Cooldowns.parse(List.of("Ability: Heal RIGHT CLICK", "Cooldown: 5s"), true));
    }

    @Test
    void spotsLootAndMentions() {
        assertTrue(ChatAlerts.isLoot("§6§lRARE DROP! §fHardened Scale"));
        assertTrue(ChatAlerts.isLoot("CRAZY RARE DROP! Core"));
        assertTrue(ChatAlerts.isLoot("EPIC DROP! (Summoning Eye) (✯ 239%)"));
        assertFalse(ChatAlerts.isLoot("Steve: RARE DROP! lol"));
        assertTrue(ChatAlerts.mentions("§bAlex§f: hey JayNaan, trade?", "JayNaan"));
        assertFalse(ChatAlerts.mentions("[MVP] JayNaan: hello", "JayNaan"));
        assertFalse(ChatAlerts.mentions("Alex: JayNaan777 is on", "JayNaan"));
        assertFalse(ChatAlerts.mentions("JayNaan joined the lobby", "JayNaan"));
    }
}
