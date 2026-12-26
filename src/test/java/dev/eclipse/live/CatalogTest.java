package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class CatalogTest {
    @Test
    void readsItems() {
        var items = Catalog.parse("""
            {"items": {
                "a": {"name": "Null Ovoid", "tier": "RARE", "category": "ITEM", "npc_sell_price": 5, "material": "monster_egg", "icon": null, "skin": {"value": "abc"}},
                "b": {"name": "§4Goop Boots", "material": "leather_boots", "color": "255,0,1", "category": "BOOTS", "tier": "EPIC", "stats": {"CRITICAL_DAMAGE": 50}, "description": ["§7Sticky."], "glowing": true},
                "c": {"name": "Null Ovoid", "material": "stick", "category": null, "npc_sell_price": null}
            }}""");
        assertEquals(List.of("goop boots", "null ovoid"), List.copyOf(items.keySet()));
        assertEquals(new Catalog.Entry("§9Null Ovoid", "monster_egg", "abc", -1, false, List.of("§9§lRARE"), 5), items.get("null ovoid"));
        assertEquals(new Catalog.Entry("§5Goop Boots", "leather_boots", "", 0xFF0001, true, List.of("§7Critical Damage: §a+50", "", "§7Sticky.", "", "§5§lEPIC BOOTS"), 0), items.get("goop boots"));
    }

    @Test
    void knowsNewNames() {
        assertEquals("golden_helmet", Catalog.modern("gold_helmet"));
        assertEquals("gold_ingot", Catalog.modern("gold_ingot"));
        assertEquals("diamond_shovel", Catalog.modern("diamond_spade"));
        assertEquals("wooden_pickaxe", Catalog.modern("wood_pickaxe"));
        assertEquals("oak_planks", Catalog.modern("wood"));
    }
}
