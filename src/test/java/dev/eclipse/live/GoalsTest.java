package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.eclipse.live.Recipes.Recipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

final class GoalsTest {
    @Test
    void listsWhatIsMissing() {
        Map<String, Long> have = Map.of("arrow", 1L, "stick", 9L, "flint", 1L, "null ovoid", 600L);
        Map<String, Recipe> recipes = Map.of("arrow", new Recipe(4, new TreeMap<>(Map.of("flint", 1L, "stick", 1L))), "null ovoid", new Recipe(1, Map.of("stick", 1L)));
        // Eight more arrows take two crafts.
        assertEquals(List.of("§farrow 1/9", "  §fflint 1/2", "  §astick 9/2"), Goals.lines(Map.of("arrow", "9"), item -> have.getOrDefault(item, 0L), recipes::get, (item, count) -> -1));
        assertEquals(List.of("§anull ovoid 600/500"), Goals.lines(Map.of("null ovoid", "500"), item -> have.getOrDefault(item, 0L), recipes::get, (item, count) -> -1));
        assertEquals(List.of("§fgoop 0/1.5k", "§farrow 1/9", "  §fflint 1/2", "  §astick 9/2", "§7The rest costs 3k"), Goals.lines(new java.util.LinkedHashMap<>(Map.of("goop", "1.5k")) {{ put("arrow", "9"); }}, item -> have.getOrDefault(item, 0L), recipes::get, (item, count) -> count * (item.equals("goop") ? 2 : 10)));
        assertEquals(List.of("§fgoop 0/1.5k"), Goals.lines(Map.of("goop", "1.5k"), item -> 0, recipes::get, (item, count) -> -1));
    }

    @Test
    void keepsTheName() {
        assertEquals(0, TooltipScroll.most(5, 5));
        assertEquals(2, TooltipScroll.most(5, 4));
        assertEquals(List.of("name", "a", "b", "Scroll for 2 more"), cut(0));
        assertEquals(List.of("name", "c", "d", "Scroll up for the start"), cut(2));
    }

    private static List<String> cut(int first) {
        List<Component> lines = new ArrayList<>(Stream.of("name", "a", "b", "c", "d").<Component>map(Component::literal).toList());
        TooltipScroll.cut(lines, first, 4);
        return lines.stream().map(Component::getString).toList();
    }

    @Test
    void knowsWhenYouDied() {
        assertTrue(LastDeath.died(" You were killed by Zealot.", "Alex"));
        assertTrue(LastDeath.died("You died!", "Alex"));
        assertFalse(LastDeath.died("Alex: You died!", "Alex"));
        assertFalse(LastDeath.died("You received 5 coins", "Alex"));
        assertTrue(LastDeath.died(Text.plain("§c ☠ §b[MVP§c+§b] Alex§7 was killed by the void§7."), "Alex"));
        assertFalse(LastDeath.died(Text.plain("§c ☠ §4[PRIME] Steve§7 was killed by Alex§7."), "Alex"));
    }
}
