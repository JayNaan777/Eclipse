package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import dev.eclipse.live.Recipes.Placed;
import dev.eclipse.live.Recipes.Recipe;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class RecipesTest {
    private static final Map<String, Recipe> KNOWN = Map.of(
        "helmet", new Recipe(1, Map.of("umbrite", 5L, "coagulant", 8L)),
        "coagulant", new Recipe(2, Map.of("goo", 4L)),
        "umbrite", new Recipe(1, Map.of("block", 1L)),
        "block", new Recipe(1, Map.of("umbrite", 1L)));

    @Test
    void readsTheMenu() {
        assertTrue(Recipes.isList("(5/6) Combat Recipes"));
        assertTrue(Recipes.isList("Recipes (1/6)"));
        assertFalse(Recipes.isList("Recipe Book"));
        assertFalse(Recipes.isList("Storage Page (8/18)"));
        List<Placed> menu = List.of(new Placed(10, "umbrite", 2), new Placed(11, "umbrite", 3), new Placed(20, "coagulant", 8), new Placed(23, "crafting table", 1), new Placed(25, "helmet", 1), new Placed(48, "go back", 1), new Placed(49, "close", 1));
        assertEquals(Map.entry("helmet", KNOWN.get("helmet")), Recipes.read(menu, Set.of("helmet", "boots")));
        assertNull(Recipes.read(menu, Set.of("boots")));
        assertNull(Recipes.read(List.of(new Placed(25, "helmet", 1)), Set.of("helmet")));
    }

    @Test
    void takesTheCheapestWay() {
        Map<String, Double> prices = Map.of("umbrite", 10.0, "coagulant", 100.0, "goo", 3.0);
        // Five umbrite for 50 and eight coagulant for 6 each.
        assertEquals(98, Recipes.cost("helmet", KNOWN, (name, count) -> count * prices.getOrDefault(name, -1.0), new HashSet<>()));
        assertEquals(-1, Recipes.cost("helmet", KNOWN, (name, count) -> -1, new HashSet<>()));
        assertEquals(-1, Recipes.cost("stick", KNOWN, (name, count) -> 1, new HashSet<>()));
    }

    @Test
    void knowsWhatPays() {
        assertEquals(50, Recipes.profit(150, 100));
        assertEquals(0, Recipes.profit(-1, 100));
        assertEquals(0, Recipes.profit(150, -1));
    }

    @Test
    void knowsRecipesFromTheStart() {
        Map<String, Recipe> list = Recipes.list(RecipeList.ALL);
        assertEquals(521, list.size());
        assertEquals(new Recipe(1, Map.of("fine umbrite", 5L, "rift coagulant", 8L)), list.get("abyssalwalker helmet"));
        assertEquals(450_000_000, list.get("wormhole drill").from().get("coins"));
        assertEquals(5_000_000_000L, list.get("void drill").from().get("coins"));
        for (String item : list.keySet()) assertTrue(Recipes.cost(item, list, (name, count) -> count, new HashSet<>()) > 0, item);
    }

    @Test
    void findsTheRecipesItDoesNotKnow() {
        Map<String, String> crafted = RecipeLearner.crafted("""
            {"entries":[{"kind":"recipe","id":"awakened_sanctifier-9edbaea3c1","title":"Dawnbreaker","summary":"craft"},{"kind":"recipe","id":"zombie_heart-f50a28d00e","title":"Heart","summary":"craft"},
            {"kind":"recipe","id":"forge-seraphs_notebook","title":"Seraph’s Notebook","summary":"FORGING"},{"kind":"recipe","id":"prismatic_omelette-forge","title":"Prismatic Omelette","summary":"forge"},
            {"kind":"recipe","id":"necron_helmet-b0045663f5","title":"Necron Helmet","summary":"conversion"},{"kind":"recipe","id":"odd id; stop","title":"Odd","summary":"craft"},{"kind":"item","id":"null_ovoid","title":"Null Ovoid"}]}""");
        assertEquals(Map.of("awakened_sanctifier", "Dawnbreaker", "zombie_heart", "Heart", "seraphs_notebook", "Seraph’s Notebook", "prismatic_omelette", "Prismatic Omelette"), crafted);
        assertEquals(Map.of("awakened_sanctifier", "Dawnbreaker"), RecipeLearner.missing(crafted, Set.of("zombie heart", "seraph's notebook", "prismatic omelette")::contains));
    }

    @Test
    void readsWhatItSaves() {
        assertEquals(KNOWN, Recipes.parse(new Gson().toJson(KNOWN)));
        for (String broken : new String[] {"", "{\"a\":null}", "{\"a\":{\"makes\":0,\"from\":{}}}", "{\"a\":{\"makes\":1}}"}) assertThrows(JsonParseException.class, () -> Recipes.parse(broken), broken);
    }

    @Test
    void followsTheDisturbed() {
        Disturbed disturbed = new Disturbed();
        assertEquals("", disturbed.text(5000));
        assertFalse(disturbed.chat("Alex: It stops moving.", 5000));
        disturbed.chat("[MVP] Alex squeezes the goop into the altar.", 5000);
        assertEquals("Rift Slime in 0:31.3", disturbed.text(5000));
        disturbed.chat("It stops moving.", 50_000);
        assertEquals("The Disturbed in 0:02.0", disturbed.text(55_000));
        assertEquals("", disturbed.text(57_000));
        disturbed.chat("The rift falls silent.", 100_000);
        assertEquals("place goop now", disturbed.text(106_000));
        assertEquals("", disturbed.text(116_000));
    }

    @Test
    void findsWhatYouCanCraft() {
        var known = Recipes.list("""
            Golden Gun=1=2 Goop,100 Coins
            Rag=4=1 String
            Null Sphere=1=128 Null Ovoid
            Odd Thing=1=1 Goop
            Rope=1=2 String""");
        var prices = Map.of("golden gun", 5_000.0, "goop", 1_000.0, "coins", 1.0, "rag", 10.0, "string", 50.0, "null sphere", 1.0, "null ovoid", 1.0, "rope", 300.0);
        assertEquals(List.of("golden gun: 2 of them, +5.8k over the parts", "rope: 1 of them, +200 over the parts", "rag: 12 of them, -30 under the parts", "odd thing: 5 of them"),
            Recipes.craftable(known, Map.of("goop", 5L, "coins", 1_000L, "string", 3L, "null ovoid", 127L), item -> prices.getOrDefault(item, -1.0)));
    }
}
