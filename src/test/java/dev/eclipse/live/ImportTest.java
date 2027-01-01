package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class ImportTest {
    private static Import read(String name, String text) {
        Import found = new Import();
        found.read(name, text);
        return found;
    }

    @Test
    void readsTotalsOfOtherMods() {
        Import slayer = read("slayer.json", """
            {"REVENANT":{"quests":9,"bosses":1741,"fees":500,"activeMs":60000,"drops":{"Scythe Blade":2,"[Lvl 1] Scatha (Legendary)":1}},
             "VOIDGLOOM":{"bosses":277,"drops":{"Null Ovoid":30}},"tiers":{"REVENANT:5":{"bosses":1000,"drops":{"Scythe Blade":2}}}}""");
        assertEquals(Set.of(Trackers.Kind.REVENANT, Trackers.Kind.VOIDGLOOM), slayer.totals.keySet());
        Trackers.Stats revenant = slayer.totals.get(Trackers.Kind.REVENANT);
        assertEquals(1741, revenant.kills);
        assertEquals(500, revenant.fees);
        assertEquals(60_000, revenant.active);
        assertEquals(Map.of("scythe blade", 2L, "scatha", 1L), revenant.drops);

        Import caches = read("", "{\"opened\":12,\"drops\":{\"Flesh Fang\":3}}");
        assertEquals(12, caches.totals.get(Trackers.Kind.CACHES).kills);
        assertEquals(Map.of("crypt cache", 12L), caches.totals.get(Trackers.Kind.CACHES).costs);

        Import dragons = read("dragon-profit.json", "{\"counts\":{\"kills\":7,\"eyes\":20},\"drops\":{\"Dragon Claw\":1},\"activeMs\":5}");
        assertEquals(7, dragons.totals.get(Trackers.Kind.DRAGONS).kills);
        assertEquals(Map.of("summoning eye", 20L), dragons.totals.get(Trackers.Kind.DRAGONS).costs);

        Import tabs = read("boss-drops.txt", "# v1\nkill\tRevenant Horror\t5\ndrop\tRevenant Horror\tScythe Blade\t1\ncost\tRevenant Horror\t5\t2500\nkill\tEndstone Protector\t3\nkill\tWarden\t4\nbroken");
        assertEquals(2500, tabs.totals.get(Trackers.Kind.REVENANT).fees);
        assertEquals(7, tabs.totals.get(Trackers.Kind.WARDENS).kills);
    }

    @Test
    void readsListsOfAnyMod() {
        Import unknown = read("tracker.json", "{\"version\":3,\"data\":{\"total\":{\"Null Ovoid\":{\"count\":4},\"Judgement Core\":{\"count\":1}},\"lastSession\":{\"Null Ovoid\":9}}}");
        assertEquals(Map.of("null ovoid", 4L, "judgement core", 1L), unknown.totals.get(Trackers.Kind.VOIDGLOOM).drops);

        Import typed = read("", "Voidgloom kills: 1,214\n- Null Ovoid x3\n2x Judgement Core\nRevenant Horror\nScythe Blade: 5");
        assertEquals(1214, typed.totals.get(Trackers.Kind.VOIDGLOOM).kills);
        assertEquals(Map.of("null ovoid", 3L, "judgement core", 2L), typed.totals.get(Trackers.Kind.VOIDGLOOM).drops);
        assertEquals(Map.of("scythe blade", 5L), typed.totals.get(Trackers.Kind.REVENANT).drops);

        assertTrue(read("", "I will be there at 5").isEmpty());
        assertTrue(read("", "{\"a\":[1,2,{\"b\":null}]}").isEmpty());
        assertTrue(read("", "{ not json 3").isEmpty());
    }

    @Test
    void readsSettings() {
        Import all = read("zenith.json", """
            {"fullbright":true,"damageNumbers":false,"chatFilters":["is holding","two\\nlines"],"commandBinds":[{"key":75,"command":"/warp hub"},{"key":-1,"command":"/x"},{"key":76,"command":"hello"}],
             "aliases":[{"from":"w","to":"warp"}],"petBinds":[{"key":49,"command":"1"}],"inventoryButtons":{"3":{"name":"Hub","command":"warp hub","icon":"a"}},
             "customCommands":[{"name":"!hi","reply":"a > b"}],"savedWaypoints":[{"name":"Home","where":"dragsim.co|ResourceKey[minecraft:dimension / minecraft:overworld]","x":1,"y":2,"z":-3}]}""");
        assertEquals(Map.of("fullbright", "Fullbright"), all.switches);
        assertEquals(Map.of(Import.HIDDEN, Set.of("is holding", "two lines"), Import.KEYS, Set.of("k /warp hub"), Import.SHORT, Set.of("w > warp"), Import.BUTTONS, Set.of("Hub > /warp hub")), all.lists);
        assertEquals(List.of(new Import.Spot("dragsim.co|minecraft:overworld", "Home", 1, 2, -3)), all.spots);
        assertEquals(2, all.skipped.size());
        assertEquals(List.of(new Import.Spot("", "Chest", 4, 5, 6)), read("", "[{\"x\":4,\"y\":5,\"z\":6,\"options\":{\"name\":\"Chest\"}}]").spots);
    }

    @Test
    void keepsWhatYouHave() {
        assertTrue(ImportScreen.isTaken(List.of("k /warp home"), "K /warp hub"));
        assertTrue(ImportScreen.isTaken(List.of("/w > /warp"), "w > warp hub"));
        assertFalse(ImportScreen.isTaken(List.of("is holding"), "is holding a"));

        Trackers.Stats mine = new Trackers.Stats();
        mine.kills = 10;
        mine.drops.put("null ovoid", 2L);
        mine.dropped.put("null ovoid", 8);
        Trackers.Stats other = new Trackers.Stats();
        other.kills = 100;
        other.drops.putAll(Map.of("null ovoid", 1L, "judgement core", 1L));
        mine.take(other, false);
        mine.take(other, false);
        assertEquals(100, mine.kills);
        assertEquals(2, mine.since("null ovoid"));
        assertEquals(Map.of("null ovoid", 2L, "judgement core", 1L), mine.drops);
        mine.take(other, true);
        assertEquals(200, mine.kills);
        assertEquals(2, mine.since("null ovoid"));
        assertEquals(3L, mine.drops.get("null ovoid"));
    }

    @Test
    void readsTheFilesOfZenith() {
        Import zenith = read("boss-drops.json", """
            {"Golem":{"kills":4,"drops":{"Livid Dagger":3}},"Revenant":{"kills":11,"drops":{"Rose of Lies":1}},"Old Dragon":{"kills":9,"drops":{"Dragon Claw":1}},"Wise Dragon":{"kills":1,"drops":{}}}""");
        zenith.read("slayer.json", "{\"REVENANT\":{\"bosses\":32,\"drops\":{\"Rose of Lies\":5}}}");
        zenith.read("dragon-profit.json", "{\"counts\":{\"kills\":6,\"goldenKills\":2},\"drops\":{\"Dragon Claw\":7}}");
        zenith.read("warden-profit.json", "{\"counts\":{\"kills\":5},\"drops\":{\"Livid Dagger\":1}}");
        zenith.read("orion-profit.json", "{\"counts\":{\"stars\":1,\"kills\":2},\"drops\":{\"Storm Core\":4}}");
        zenith.read("starfall.json", "{\"total\":{\"runs\":1,\"stars\":3,\"slain\":{\"Khalkotauros\":1}},\"guide\":{},\"pinned\":\"\"}");
        zenith.read("caches.json", "{\"counts\":{\"opened\":8},\"drops\":{\"Black Cat\":3,\"SLAYER QUEST STARTED!\":1,\"» Slay 13,750 Combat XP worth of Zombies.\":1}}");
        zenith.read("zealots.json", "{\"counts\":{\"kills\":190,\"since\":13},\"drops\":{\"Summoning Eye\":2}}");

        // Zenith put the slayers of its first file into the second, but not the other bosses.
        assertEquals(32, zenith.totals.get(Trackers.Kind.REVENANT).kills);
        assertEquals(Map.of("rose of lies", 5L), zenith.totals.get(Trackers.Kind.REVENANT).drops);
        assertEquals(16, zenith.totals.get(Trackers.Kind.DRAGONS).kills);
        assertEquals(Map.of("dragon claw", 8L), zenith.totals.get(Trackers.Kind.DRAGONS).drops);
        assertEquals(9, zenith.totals.get(Trackers.Kind.WARDENS).kills);
        assertEquals(3, zenith.totals.get(Trackers.Kind.ORION).kills);
        assertEquals(Map.of("black cat", 3L), zenith.totals.get(Trackers.Kind.CACHES).drops);
        assertEquals(13, zenith.totals.get(Trackers.Kind.ZEALOTS).since("summoning eye"));

        Trackers mine = new Trackers(null, List::of);
        mine.stats(Trackers.Kind.DRAGONS, true).kills = 40;
        mine.stats(Trackers.Kind.DRAGONS, true).drops.put("dragon claw", 50L);
        assertEquals(Set.of(Trackers.Kind.REVENANT, Trackers.Kind.WARDENS, Trackers.Kind.ORION, Trackers.Kind.CACHES, Trackers.Kind.ZEALOTS), mine.catchUp(zenith.totals));
        assertEquals(40, mine.stats(Trackers.Kind.DRAGONS, true).kills);
        assertEquals(13, mine.stats(Trackers.Kind.ZEALOTS, true).since("summoning eye"));
        assertEquals(Set.of(), mine.catchUp(zenith.totals));
    }

    @Test
    void twoModsCountedTheSame() {
        Import both = read("slayer.json", "{\"REVENANT\":{\"bosses\":10,\"drops\":{\"Scythe Blade\":2}}}");
        both.join(read("boss-drops.txt", "kill\tRevenant\t8\ndrop\tRevenant\tScythe Blade\t3"));
        assertEquals(10, both.totals.get(Trackers.Kind.REVENANT).kills);
        assertEquals(3L, both.totals.get(Trackers.Kind.REVENANT).drops.get("scythe blade"));
    }
}
