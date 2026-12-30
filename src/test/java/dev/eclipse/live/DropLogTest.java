package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.eclipse.live.DropLog.Drop;
import dev.eclipse.live.Timers.Timer;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class DropLogTest {
    @Test
    void readsTheItem() {
        assertEquals("Null Ovoid", DropLog.item("§6§lRARE DROP! §r§9Null Ovoid §b(+120% ✯ Magic Find)"));
        assertEquals("Null Ovoid", DropLog.item("VERY RARE DROP! (Null Ovoid)"));
        assertEquals("2x Goop Bait", DropLog.item("CRAZY RARE DROP!  (2x Goop Bait) (+5% Magic Find!)"));
        assertEquals("", DropLog.item("RARE DROP!"));
        assertEquals(List.of(new Drop(5, "Null Ovoid")), DropLog.parse("broken\n5 Null Ovoid\n7"));
    }

    @Test
    void findsTheDatesOfOneItem() {
        List<Drop> drops = DropLog.parse("9 2x Goop Bait\n8 Goop\n7 Legendary Ender Dragon\n6 Ender Dragon Pet\n5 Necron Aegis");
        assertEquals(List.of(8L), DropLog.of(drops, "goop").stream().map(Drop::time).toList());
        assertEquals(List.of(7L, 6L), DropLog.of(drops, "ender dragon").stream().map(Drop::time).toList());
        assertEquals(List.of(5L), DropLog.of(drops, "necron's aegis").stream().map(Drop::time).toList());
    }

    @Test
    void hidesDrops() {
        List<String> hidden = List.of("Goop");
        assertEquals(true, DropLog.hides(hidden, "§6§lRARE DROP! §r§9Goop §b(+120% ✯ Magic Find)"));
        assertEquals(false, DropLog.hides(hidden, "RARE DROP! (Goop Bait)"));
        assertEquals(false, DropLog.hides(hidden, "Alex: Goop"));
    }

    @Test
    void repeatsTimers() {
        Timer potion = new Timer(9, "every 20m Potion");
        assertEquals(new Timer(1_200_100, "every 20m Potion"), potion.again(100));
        assertEquals("Potion 20:00", new Timer(1_200_000, "every 20m Potion").left(0));
        assertNull(new Timer(9, "Forge").again(0));
        assertNull(new Timer(9, "every day").again(0));
        assertEquals("every day", new Timer(9, "every day").title());
    }

    @Test
    void letsOnlySettingsIn() {
        Set<String> keys = Set.of("prices", "aura", "no_fog");
        assertEquals(Map.of("prices", "true"), Profiles.read("{\"prices\":\"true\",\"github_token\":\"x\",\"command_keys\":\"k /pay\",\"aura\":null,\"no_fog\":\"a\\nb\"}", keys));
        for (String wrong : List.of("", "hello", "[]", "{\"prices\":{}}")) assertEquals(Map.of(), Profiles.read(wrong, keys), wrong);
    }
}
