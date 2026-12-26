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
    void readsAreaPurseAndPet() {
        ServerInfo info = new ServerInfo();
        assertEquals(List.of(), info.parts(part -> true).toList());
        info.sidebar(List.of("Late Winter 3rd", " ⏣ Dragon's Nest", "Purse: 1,234,567.8 (+5)"));
        info.tab(Stream.of("[312] Steve", " [Lvl 100] Black Cat ✦"));
        assertEquals(List.of("Dragon's Nest", "§61,234,567.8 coins", "[Lvl 100] Black Cat"), info.parts(part -> true).toList());
        assertEquals(List.of("Dragon's Nest"), info.parts("area"::equals).toList());
        info.chat("Autopet equipped your [Lvl 80] Tiger! VIEW RULE");
        assertEquals("[Lvl 80] Tiger", info.parts(part -> true).toList().getLast());
        info.chat("You despawned your Tiger!");
        assertEquals(2, info.parts(part -> true).count());
        info.chat("You summoned your Bee!");
        assertEquals("Bee", info.parts(part -> true).toList().getLast());
    }

    @Test
    void readsWhatDragSimShows() {
        ServerInfo info = new ServerInfo();
        info.sidebar(List.of("dragsim.co", "The End", "Coins: 12.5m", "Gems: 1,250", "Protector: Rising (Tier 3/5, 120 kills left)"));
        info.tab(Stream.of("Pet: [Lvl 100] Goop ✦"));
        assertEquals(List.of("The End", "§612.5m coins", "§a1,250 gems", "[Lvl 100] Goop"), info.parts(part -> true).toList());
        assertEquals("Rising (Tier 3/5, 120 kills left)", info.protector());
        info.tab(Stream.of("Protector: Spawned!"));
        assertEquals("Spawned!", info.protector());
        info.chat("Activated [Lvl 5] Ender Dragon !");
        assertEquals("[Lvl 5] Ender Dragon", info.parts(part -> true).toList().getLast());
        info.chat("Deactivated Ender Dragon!");
        assertEquals(3, info.parts(part -> true).count());
    }

    @Test
    void readsThePetInTheSidebar() {
        ServerInfo info = new ServerInfo();
        info.sidebar(List.of("Pet: Goop ✦"));
        assertEquals(List.of("Goop"), info.parts(part -> true).toList());
        info.sidebar(List.of("Pet: [Lvl 100] Goop ✦"));
        assertEquals(List.of("[Lvl 100] Goop"), info.parts(part -> true).toList());
        info.sidebar(List.of("Pet: None"));
        assertEquals(List.of(), info.parts(part -> true).toList());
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
    void readsMagicFind() {
        ServerInfo info = new ServerInfo();
        info.tab(Stream.of("Stats:", " Speed: ✦400", " §bMagic Find: §b✯1,250.5"));
        assertEquals(List.of("§b1,250.5 MF"), info.parts(part -> true).toList());
        info.tab(Stream.of("Magic Find Potion", "Steve: Magic Find: 5"));
        assertEquals(List.of(), info.parts(part -> true).toList());
    }

    @Test
    void readsCooldowns() {
        assertEquals(new Ability("Ice Bolt", 1500), Cooldowns.parse(List.of("Damage: +10", "Ability: Ice Bolt RIGHT CLICK", "Throws ice.", "Mana Cost: 50", "Cooldown: 1.5s")));
        assertEquals(new Ability("Heal", 90_000), Cooldowns.parse(List.of("Item Ability: Heal  RIGHT CLICK", "Cooldown: 1m 30s")));
        assertNull(Cooldowns.parse(List.of("Ability: Odd RIGHT CLICK", "Cooldown: 99999999999m")));
        assertNull(Cooldowns.parse(List.of("Ability: Slam LEFT CLICK", "Cooldown: 5s")));
        assertNull(Cooldowns.parse(List.of("Ability: Hide SNEAK RIGHT CLICK", "Cooldown: 5s")));
        assertNull(Cooldowns.parse(List.of("Ability: Free RIGHT CLICK", "Mana Cost: 5")));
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
