package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import dev.eclipse.live.Storage.Found;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class StorageTest {
    private final Map<String, Map<String, Integer>> storages = Map.of(
            "Ender Chest (1/9)", Map.of("Enchanted Diamond", 64, "Aspect of the End", 1),
            "Jumbo Backpack (Slot 3)", Map.of("Enchanted Diamond Block", 128));

    @Test
    void knowsTheCommands() {
        assertEquals("storage 3", StorageOverview.command(Storage.page("Storage Page (3/7)")));
        assertEquals("ec", StorageOverview.command("Ender Chest"));
        assertNull(StorageOverview.command("Chest at 1, 2, 3 (overworld)"));
    }

    @Test
    void findsEveryWord() {
        assertEquals(List.of(new Found("Enchanted Diamond Block", 128, "Jumbo Backpack (Slot 3)"), new Found("Enchanted Diamond", 64, "Ender Chest (1/9)")),
                Storage.search(storages, " diamond ENCH "));
        assertEquals(List.of(), Storage.search(storages, "diamond sword"));
        assertEquals(3, Storage.search(storages, "").size());
        assertTrue(Text.hasWords("Loot alerts Banner time", "  time LOOT"));
        assertFalse(Text.hasWords("Loot alerts", "loot x"));
    }

    @Test
    void tellsStoragesFromMenus() {
        for (String page : new String[] {"Ender Chest (1/9)", "Storage Page (3/7)", "Personal Vault"}) assertTrue(Storage.isPage(page), page);
        for (String menu : new String[] {"SkyBlock Menu", "Storage", "Auction House", "Chest"}) assertFalse(Storage.isPage(menu), menu);
    }

    @Test
    void readsWhatItSaves() {
        var saved = Map.of("play.example", storages);
        assertEquals(saved, Storage.parse(new Gson().toJson(saved)));
        for (String broken : new String[] {"", "{\"a\":", "{\"a\":null}", "{\"a\":{\"b\":null}}", "{\"a\":{\"b\":{\"c\":null}}}"}) {
            assertThrows(JsonParseException.class, () -> Storage.parse(broken), broken);
        }
    }

    @Test
    void tellsWhereMoreIs() {
        Map<String, Map<String, Integer>> storages = Map.of("Ender Chest", Map.of("Null Ovoid", 12), "Storage Page 3", Map.of("Null Ovoid", 1064, "Goop", 1), "Storage Page 4", Map.of("Goop", 5), "A", Map.of("Goop", 4), "B", Map.of("Goop", 3));
        assertEquals("1,064 in Storage Page 3, 12 in Ender Chest", Storage.elsewhere(storages, Prices.name("Null Ovoid"), null));
        assertEquals("12 in Ender Chest", Storage.elsewhere(storages, Prices.name("Null Ovoid"), "Storage Page 3"));
        assertEquals("5 in Storage Page 4, 4 in A, 3 in B and 1 more", Storage.elsewhere(storages, Prices.name("Goop"), null));
        assertEquals("", Storage.elsewhere(storages, "egg", null));
    }
}
