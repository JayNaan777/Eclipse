package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.eclipse.live.ProfilePage.Skill;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class CatalogTest {
    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void readsItems() {
        var data = Catalog.parse("""
            {"items": {
                "a": {"name": "Null Ovoid", "tier": "RARE", "category": "ITEM", "npc_sell_price": 5, "material": "monster_egg", "icon": null, "skin": {"value": "abc"}},
                "b": {"name": "§4Goop Boots", "material": "leather_boots", "color": "255,0,1", "category": "BOOTS", "tier": "EPIC", "stats": {"CRITICAL_DAMAGE": 50}, "description": ["§7Sticky."], "glowing": true},
                "c": {"name": "Null Ovoid", "material": "stick", "category": null, "npc_sell_price": null},
                "d": {"name": "Boost"}, "e": {"name": "Boost", "npc_sell_price": 7.5}, "f": {"name": "Necron's Aegis", "npc_sell_price": 9}
            }, "pets": {"scatha": {"display": "Scatha", "npc_sell_price": {"legendary": 1000, "epic": 500}}, "x": {"display": "Null Ovoid", "npc_sell_price": {"epic": 900}}}, "progression": {"default": [50, 150]}}""");
        var items = data.items();
        assertEquals(List.of("boost", "goop boots", "necron's aegis", "null ovoid"), List.copyOf(items.keySet()));
        assertEquals(7.5, Catalog.shop(data, "boost"));
        assertEquals(9, Catalog.shop(data, "necron aegis"));
        assertEquals(500, Catalog.shop(data, "scatha"));
        assertEquals(1000, Catalog.shop(data, "legendary scatha"));
        assertEquals(5, Catalog.shop(data, "null ovoid"));
        assertEquals(-1, Catalog.shop(data, "goop boots"));
        assertEquals(new Catalog.Entry("§9Null Ovoid", "monster_egg", "abc", -1, false, List.of("§9§lRARE"), 5), items.get("null ovoid"));
        assertEquals(new Catalog.Entry("§5Goop Boots", "leather_boots", "", 0xFF0001, true, List.of("§7Critical Damage: §a+50", "", "§7Sticky.", "", "§5§lEPIC BOOTS"), 0), items.get("goop boots"));
    }

    @Test
    void tellsItemsWithOneNameApart() {
        var data = Catalog.parse("""
            {"items": {
                "golden_frag": {"name": "Dragon Fragments", "material": "skull_item"}, "young_frag": {"name": "§5Dragon Fragments", "material": "skull_item"},
                "old_helmet": {"name": "Old Helmet", "material": "skull_item"}, "old_dragon_helmet": {"name": "Old Helmet", "material": "skull_item", "skin": {"value": "abc"}}
            }}""");
        assertEquals(List.of("golden fragment", "old helmet", "young fragment"), List.copyOf(data.items().keySet()));
        assertEquals("golden fragment", data.names().get("golden_frag"));
        assertEquals("abc", data.items().get("old helmet").skin());
    }

    @Test
    void guessesWhatTheListDoesNotHave() {
        assertEquals(Items.ENDER_PEARL, Catalog.like("ender pearl"));
        assertEquals(Items.ENDER_PEARL, Catalog.like("enchanted ender pearl"));
        for (String unknown : List.of("revenant flesh", "air", "necron's aegis")) assertEquals(Items.PAPER, Catalog.like(unknown));
    }

    @Test
    void readsProfiles() {
        assertEquals(new Skill("Mining", 1, 2, 0.5, 100), ProfilePage.skill("Mining", 100, new double[] {50, 150, 400}, 2));
        assertEquals(new Skill("Mining", 2, 2, 1, 900), ProfilePage.skill("Mining", 900, new double[] {50, 150, 400}, 2));
        assertEquals(new Skill("Mining", 0, 0, 1, 900), ProfilePage.skill("Mining", 900, new double[0], 50));
        JsonObject profile = JsonParser.parseString("""
            {"coins": 5000, "skills": {"combat": 60}, "slayer": {"zombie_level": 9, "zombie_xp": 5}, "storage": {"0": {"items": {"3": {"entry": "a"}}}, "1": [null, {"entry": "b"}]}}""").getAsJsonObject();
        assertEquals(List.of(new ProfilePage.Line("Coins", "5k"), new ProfilePage.Line("Revenant", "9")), ProfilePage.facts(profile));
        JsonObject kills = JsonParser.parseString("{\"bestiary\":{\"GOOP\":{\"kills\":3},\"REVENANT_HORROR_MOB\":{\"kills\":2526},\"NIHIL\":{\"kills\":0}},\"collections\":{\"obsidian\":2405924}}").getAsJsonObject();
        assertEquals("Kills , Revenant Horror 2,526, Goop 3, Collections , Obsidian 2,405,924", ProfilePage.lines(kills).stream().map(line -> line.name() + " " + line.number()).collect(java.util.stream.Collectors.joining(", ")));
        assertEquals(List.of(), ProfilePage.lines(new JsonObject()));
        assertEquals(55, ProfilePage.skills(profile, name -> new double[100]).getFirst().max());
        assertEquals(2, ProfilePage.items(profile.get("storage")).size());
    }

    @Test
    void keepsItemsWhereTheyAre() {
        JsonObject profile = JsonParser.parseString("""
            {"inventory": {"0": {"entry": "a"}, "9": {"entry": "b"}, "41": {"entry": "c"}}, "storage": {"0": {}, "2": {"40": {"entry": "d"}}, "3": [null, {"entry": "e"}]},
             "wardrobe": {"equipped": 11, "slots": {"2": {"boots": {"entry": "f"}}, "11": {"helmet": {"entry": "g"}}}}}""").getAsJsonObject();
        assertEquals("Armor [0] / Inventory 4 [0, 27]", "Armor " + ProfilePage.grids(profile, "Inventory").get(0).slots().keySet() + " / Inventory " + ProfilePage.grids(profile, "Inventory").get(1).rows() + " " + ProfilePage.grids(profile, "Inventory").get(1).slots().keySet());
        assertEquals(List.of("Page 3 5 [40]", "Page 4 3 [0]"), ProfilePage.grids(profile, "Storage").stream().map(grid -> grid.title() + " " + grid.rows() + " " + grid.slots().keySet()).toList());
        assertEquals(List.of("Page 1 -1 [28]", "Page 2 1 [1]"), ProfilePage.grids(profile, "Wardrobe").stream().map(grid -> grid.title() + " " + grid.marked() + " " + grid.slots().keySet()).toList());
        assertEquals(List.of(), ProfilePage.grids(new JsonObject(), "Storage"));
        assertEquals(" \u00a76\u272a\u272a\u272a\u272a\u272a\u00a7c\u278a", ProfilePage.stars(6));
        assertEquals(List.of("\u00a77Sticky.", ""), Catalog.about(List.of("\u00a77Critical Damage: \u00a7a+50", "", "\u00a77Sticky.", "", "\u00a75\u00a7lEPIC BOOTS")));
    }

    @Test
    void knowsNewNames() {
        assertEquals("golden_helmet", Catalog.modern("gold_helmet"));
        assertEquals("gold_ingot", Catalog.modern("gold_ingot"));
        assertEquals("diamond_shovel", Catalog.modern("diamond_spade"));
        assertEquals("wooden_pickaxe", Catalog.modern("wood_pickaxe"));
        assertEquals("oak_planks", Catalog.modern("wood"));
    }

    @Test
    void aPlayerCanHaveSeveralProfiles() {
        var answer = com.google.gson.JsonParser.parseString("{\"profiles\":[{\"id\":\"a-1\",\"name\":\"\u00a75Chaotic\",\"mode\":\"NORMAL\"},{\"id\":\"b\",\"name\":\"Protector\",\"mode\":\"IRONMAN\"},{\"id\":\"../x\",\"name\":\"Bad\"},5]}").getAsJsonObject();
        assertEquals(List.of(new ProfilePage.Choice("a-1", "Chaotic"), new ProfilePage.Choice("b", "Protector (Ironman)")), ProfilePage.choices(answer));
        assertEquals(List.of(), ProfilePage.choices(new com.google.gson.JsonObject()));
    }
}
