package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

final class PickupsTest {
    @Test
    void writesOutHowRareAPetIs() {
        assertEquals("[Lvl 1] Legendary Scatha", Pickups.name(Component.literal("§7[Lvl 1] §6Scatha")));
        assertEquals("[Lvl 100] Epic Ender Dragon", Pickups.name(Component.literal("[Lvl 100] ").append(Component.literal("Ender Dragon").withStyle(ChatFormatting.DARK_PURPLE))));
        assertEquals("[Lvl 1] Bal", Pickups.name(Component.literal("[Lvl 1] Bal")));
        assertEquals("Null Ovoid", Pickups.name(Component.literal("§5Null Ovoid")));
    }

    private final Pickups pickups = new Pickups((item, count) -> {});

    @Test
    void addsUpWhatComesIn() {
        assertEquals("", pickups.update(Map.of("Dirt", 5), 0));
        assertEquals("+2 Dirt", pickups.update(Map.of("Dirt", 7), 1000));
        assertEquals("+1 Coal, +2 Dirt", pickups.update(Map.of("Dirt", 7, "Coal", 1), 2000));
        assertEquals("+3 Dirt, +1 Coal", pickups.update(Map.of("Dirt", 8, "Coal", 1), 3000));
        assertEquals("+3 Dirt", pickups.update(Map.of("Dirt", 8, "Coal", 1), 7000));
        assertEquals("", pickups.update(Map.of("Dirt", 8, "Coal", 1), 8000));
    }

    @Test
    void ignoresEverythingElse() {
        pickups.update(Map.of("Dirt", 5, "Sword (1)", 1), 0);
        assertEquals("", pickups.update(Map.of("Dirt", 5, "Sword (2)", 1), 1000), "renamed");
        assertEquals("", pickups.update(Map.of("Dirt", 2), 2000), "used up");
        pickups.update(null, 3000);
        assertEquals("", pickups.update(Map.of("Dirt", 64), 4000), "taken from a chest");
    }
}
