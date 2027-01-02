package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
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

    private final List<String> gains = new ArrayList<>();
    private final Pickups pickups = new Pickups((item, count) -> gains.add(count + " " + item));

    @Test
    void tellsWhatComesIn() {
        for (var items : List.of(Map.of("Dirt", 5), Map.of("Dirt", 7), Map.of("Dirt", 7, "Coal", 1), Map.of("Dirt", 8, "Coal", 1), Map.of("Dirt", 8, "Coal", 1))) pickups.update(items);
        assertEquals(List.of("2 Dirt", "1 Coal", "1 Dirt"), gains);
    }

    @Test
    void ignoresEverythingElse() {
        pickups.update(Map.of("Dirt", 5, "Sword (1)", 1));
        pickups.update(Map.of("Dirt", 5, "Sword (2)", 1));
        pickups.update(Map.of("Dirt", 2));
        pickups.update(null);
        pickups.update(Map.of("Dirt", 64));
        assertEquals(List.of(), gains, "renamed, used up or taken from a chest");
    }
}
