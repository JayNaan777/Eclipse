package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParseException;
import dev.eclipse.live.Trackers.Kind;
import dev.eclipse.live.Trackers.Piece;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class TrackersProfitTest {
    private Trackers trackers;

    @BeforeEach
    void start() {
        trackers = new Trackers(null, List::of);
    }

    private void chat(long now, String... lines) {
        for (String line : lines) trackers.chat(line, "Alex", "", 0, now);
    }

    private Map<String, Long> drops(Kind kind) {
        return trackers.stats(kind, false).drops;
    }

    @Test
    void countsASlayerWithItsFeeAndEachDropOnce() {
        chat(1_000, "» Slay 2,400 Combat XP worth of Zombies.");
        assertEquals(125_000, trackers.stats(Kind.REVENANT, true).fees);
        chat(59_000, "§5§lVERY RARE DROP! §7(§fBeheaded Horror§7) §b(+120% Magic Find)");
        chat(60_000, "  NICE! SLAYER BOSS SLAIN!", "41.2 → Revenant Viscera (✯ 349.3 | 1/1)", "RARE DROP! (2x Undead Catalyst) (✯ 20%)");
        trackers.pickedUp("Revenant Viscera", 1, 61_000);
        trackers.pickedUp("Undead Catalyst", 2, 61_000);
        trackers.pickedUp("Oak Log", 64, 61_000);
        assertEquals(Map.of("beheaded horror", 1L, "revenant viscera", 1L, "undead catalyst", 2L), drops(Kind.REVENANT));
        // Too late for this boss.
        trackers.pickedUp("Undead Catalyst", 1, 90_000);
        assertEquals(2, drops(Kind.REVENANT).get("undead catalyst"));
        assertEquals(1, trackers.stats(Kind.REVENANT, false).kills);
        assertEquals(60_000, trackers.stats(Kind.REVENANT, false).active);
        assertEquals(4 * 100_000 - 125_000, trackers.stats(Kind.REVENANT, false).profit(item -> 100_000));
    }

    @Test
    void tellsHowLongADropTook() {
        trackers.killed(Kind.ZEALOTS, 3, 1_000);
        chat(1_100, "RARE DROP! (Null Ovoid) (+20% ✯ Magic Find)");
        assertEquals("Null Ovoid, your first, after 3 kills", trackers.waited());
        assertEquals("", trackers.waited());
        trackers.killed(Kind.ZEALOTS, 1, 60_000);
        trackers.pickedUp("Summoning Eye", 1, 60_050);
        assertEquals("", trackers.waited());
        chat(60_100, "RARE DROP! (Null Ovoid) (+20% ✯ Magic Find)");
        assertEquals("Null Ovoid after 1 kill", trackers.waited());
    }

    @Test
    void knowsTheTierAndTheDiscount() {
        trackers.chat("» Slay 22,000 Combat XP worth of Endermen.", "Alex", "", 25, 0);
        assertEquals(3_750_000, trackers.stats(Kind.VOIDGLOOM, false).fees);
        chat(0, "» Earn 9,000 Quest XP by defeating mobs");
        assertEquals(5_000_000, trackers.stats(Kind.VOIDBOUND, false).fees);
    }

    @Test
    void aDragonNeedsYourDamageAndCostsItsEyes() {
        chat(0, "☬ You placed a Summoning Eye! (1/8)", "☬ You placed a Summoning Eye! (2/8)", "☬ Sam placed a Summoning Eye! (3/8)");
        chat(1_000, "  OLD DRAGON DOWN!", "  Your Damage: 0 (Position #9)");
        assertEquals(0, trackers.stats(Kind.DRAGONS, false).kills);
        chat(9_000, "WISE DRAGON DOWN!\n Sam dealt the final blow.\n Your Damage: 1,200,000 (Position #1)");
        trackers.pickedUp("Wise Dragon Helmet", 1, 10_000);
        trackers.pickedUp("[Lvl 1] Sheep", 1, 10_000);
        assertEquals(1, trackers.stats(Kind.DRAGONS, false).kills);
        assertEquals(Map.of("wise dragon helmet", 1L, "sheep", 1L), drops(Kind.DRAGONS));
        assertEquals(Map.of("summoning eye", 2L), trackers.stats(Kind.DRAGONS, false).costs);
    }

    @Test
    void petsKeepTheirRarity() {
        // Told and picked up is one, and each rarity is its own drop.
        chat(0, "PET DROP! ([Lvl 1] Scatha)");
        trackers.pickedUp("[Lvl 1] Legendary Scatha", 1, 500);
        trackers.pickedUp("[Lvl 1] Rare Scatha", 1, 60_000);
        trackers.pickedUp("[Lvl 1] Bal", 1, 70_000);
        assertEquals(Map.of("legendary scatha", 1L, "rare scatha", 1L, "bal", 1L), drops(Kind.MINING));
    }

    @Test
    void theGoldenDragonGivesALateListForEyesAlone() {
        chat(0, "You placed a Golden Eye!", "GOLDEN DRAGON DOWN!", "Your Damage: 0");
        chat(1_000, "LEGENDARY DROP! (Golden Droplet)");
        chat(30_000, "Here is your loot from the last dragon:", "- 3x Golden Droplet", "- Midas Jewel", "Sam: - Frozen Core");
        assertEquals(Map.of("golden droplet", 3L, "midas jewel", 1L), drops(Kind.DRAGONS));
    }

    @Test
    void wardensAndTheDisturbedReadTheirOwnLines() {
        chat(0, "THE WARDEN DOWN!", "Your Damage: 5", "LEGENDARY DROP! (Lament)");
        chat(1_000, "ENDSTONE PROTECTOR DOWN!", "Your Damage: 5");
        assertEquals(2, trackers.stats(Kind.WARDENS, false).kills);
        assertEquals(Map.of("lament", 1L), drops(Kind.WARDENS));

        chat(20_000, "✦ [MVP+] Alex squeezes the goop into the altar.", "[VIP] Sam squeezes the goop into the altar.");
        chat(80_000, "THE DISTURBED DROPPED (x2)", "   13x Rift Goo", "   Porier's Present", "   OOPS! You do not have enough mana!");
        chat(80_000, "+1 Crypt Cache, 3 Rift Goo and 2 Gelatinous Membranes (top three)", "Your Damage: 900 (12%)");
        assertEquals(Map.of("rift goo", 16L, "crypt cache", 2L, "gelatinous membrane", 2L), drops(Kind.DISTURBED));
        assertEquals(Map.of("goop", 1L), trackers.stats(Kind.DISTURBED, false).costs);
        assertEquals(1, trackers.stats(Kind.DISTURBED, false).kills);
    }

    @Test
    void zealotsAndMiningDoNotTakeWhatABossDropped() {
        trackers.killed(Kind.ZEALOTS, 2, 0);
        chat(500, "RARE DROP! (Summoning Eye)");
        chat(1_000, "SLAYER BOSS SLAIN!");
        trackers.chat("SLAYER BOSS SLAIN!", "Alex", "Voidgloom Seraph IV", 0, 20_000);
        // One without a tracker counts for no other, and neither when the sidebar is away.
        trackers.chat("SLAYER BOSS SLAIN!", "Alex", "Sven Packmaster IV", 0, 21_000);
        trackers.chat("SLAYER BOSS SLAIN!", "Alex", "", 0, 22_000);
        trackers.killed(Kind.ZEALOTS, 1, 20_100);
        chat(20_200, "RARE DROP! (Summoning Eye)");
        trackers.pickedUp("End Stone", 4, 21_000);
        trackers.pickedUp("End Stone", 8, 21_500);
        assertEquals(Map.of("summoning eye", 1L), drops(Kind.ZEALOTS));
        assertEquals(Map.of("summoning eye", 1L), drops(Kind.VOIDGLOOM));
        assertEquals(Map.of("end stone", 12L), drops(Kind.MINING));
        assertEquals(Kind.MINING, trackers.current(null, 22_000, 60_000));
        assertEquals(Kind.VOIDGLOOM, trackers.current(Kind.VOIDGLOOM, 22_000, 60_000));
        assertNull(trackers.current(null, 500_000, 60_000));
        assertFalse(trackers.isActive(Kind.ORION, 22_000, 60_000) || trackers.isActive(Kind.MINING, 500_000, 60_000));
    }

    @Test
    void aCacheCostsWhatItWouldHaveSoldFor() {
        trackers.killed(Kind.ZEALOTS, 1, 0);
        chat(1_000, "✦ Crypt Cache", "   3x Summoning Eye", "   Porier's Present (x2)", "✦ Porier's Present (x2)", "   Jolly Pink Rock", "[VIP] Sam: hi", "   Null Ovoid");
        // All of it lands in the inventory too, and is not the Zealot's or mined.
        trackers.pickedUp("Summoning Eye", 3, 1_500);
        trackers.pickedUp("Jolly Pink Rock", 1, 1_500);
        chat(9_000, "[VIP] Sam: ✦ Crypt Cache", "- Crypt Cache");
        Trackers.Stats caches = trackers.stats(Kind.CACHES, false);
        assertEquals(Map.of("summoning eye", 3L, "crypt cache", 1L, "jolly pink rock", 1L), caches.drops);
        assertEquals(2, caches.kills);
        assertEquals(5 - 2, caches.profit(item -> 1));
        assertTrue(drops(Kind.ZEALOTS).isEmpty());
        assertTrue(drops(Kind.MINING).isEmpty());
    }

    @Test
    void countsTheStarsOfOrionAndWhatTheyHeld() {
        chat(0, "§d✦ §7The star held §63x §6Talos Ichor §7and §61,012x Stardust§7.", "✦ BONUS! Talos, the Bronze Sentinel also dropped 2x Talos Ichor.");
        // The same ones land in the inventory.
        trackers.pickedUp("Talos Ichor", 5, 500);
        chat(20_000, "✦ The star cracks open: Asterion, the Starborn Minotaur!");
        // The monster takes a while.
        chat(140_000, "✦ Your share of the hoard: 1,000x Stardust, 1x Ariadne's Thread and 2x Storm Core.", "STARFALL DROP! Daedalus Blade (+120% ✯ Magic Find)");
        chat(200_000, "✦ Python of Delphi erupts from the star!");
        chat(600_000, "CRAZY RARE DROP! Antares (guaranteed)", "Sam: STARFALL DROP! Antares", "OPHION DROP! Sam found Antares", "Sam: ✦ The star held 9x Storm Core and 9x Stardust.");
        assertEquals(3, trackers.stats(Kind.ORION, false).kills);
        assertEquals(Map.of("talos ichor", 5L, "stardust", 2_012L, "ariadne's thread", 1L, "storm core", 2L, "daedalus blade", 1L, "antares", 1L), drops(Kind.ORION));
        assertEquals("Daedalus Blade, your first, after 2 stars\nAntares, your first, after 3 stars", trackers.waited());
        assertTrue(Trackers.line(new Trackers.Past(0, Kind.ORION, trackers.stats(Kind.ORION, false)), item -> 1).contains(", 3 stars,"));
    }

    @Test
    void whatRoseInASackIsLootUnlessYouPutItThere() {
        trackers.sack("Revenant Viscera", 100, 0);
        chat(10_000, "SLAYER BOSS SLAIN!", "41.2 → Revenant Viscera (✯ 349.3 | 1/1)");
        trackers.sack("Revenant Viscera", 105, 20_000);
        // Put in while it is open.
        trackers.sack("Revenant Viscera", 169, 20_250);
        assertEquals(5, drops(Kind.REVENANT).get("revenant viscera"));
        chat(30_000, "SLAYER BOSS SLAIN!", "Deposited 64 items");
        trackers.sack("Revenant Viscera", 300, 40_000);
        assertEquals(5, drops(Kind.REVENANT).get("revenant viscera"));
    }

    @Test
    void countsKillsSinceADrop() {
        trackers.killed(Kind.ZEALOTS, 1, 0);
        trackers.pickedUp("Summoning Eye", 1, 100);
        assertEquals(0, trackers.stats(Kind.ZEALOTS, true).since("summoning eye"));
        trackers.killed(Kind.ZEALOTS, 7, 20_000);
        assertEquals(7, trackers.stats(Kind.ZEALOTS, true).since("summoning eye"));
        assertEquals(-1, trackers.stats(Kind.ZEALOTS, true).since("golden eye"));
        // A file from before this was counted.
        assertEquals(-1, Trackers.parse("{'start':1,'session':{},'total':{'ZEALOTS':{'kills':3,'drops':{'golden eye':1}}}}", 1, 50).total().get(Kind.ZEALOTS).since("golden eye"));
    }

    @Test
    void listsWhatIsMissingAndTheLongestWait() {
        trackers.killed(Kind.ZEALOTS, 9, 0);
        trackers.pickedUp("Summoning Eye", 1, 100);
        trackers.killed(Kind.ZEALOTS, 3, 20_000);
        trackers.pickedUp("Summoning Eye", 1, 20_100);
        trackers.killed(Kind.ZEALOTS, 1, 40_000);
        List<Piece> pieces = Trackers.collection(Kind.ZEALOTS, trackers.stats(Kind.ZEALOTS, true));
        assertEquals(14, pieces.size());
        assertEquals(1, CollectionScreen.found(pieces));
        Piece eye = new Piece(Kind.ZEALOTS, "summoning eye", 2, 13, 9, 1);
        assertEquals(List.of(eye), CollectionScreen.shown(pieces, "Found", "Value", "", item -> 1, item -> 0));
        List<Piece> missing = CollectionScreen.shown(pieces, "Missing", "Value", "", item -> item.equals("wolf") ? 5 : 1, item -> 0);
        assertEquals(13, missing.size());
        assertEquals("wolf", missing.getFirst().item());
        for (String order : List.of("Newest", "Rarest")) assertEquals(eye, CollectionScreen.shown(pieces, "All", order, "", item -> 1, item -> 7).getFirst());
        assertEquals(List.of("golden eye", "divine golden eye"), CollectionScreen.shown(pieces, "Missing", "Value", "golden eye", item -> item.length() == 10 ? 2 : 1, item -> 0).stream().map(Piece::item).toList());
        assertEquals(List.of("✘ Not in 13 kills", "From Zealots", "Worth 5"), CollectionScreen.about(missing.getFirst(), 5, "", List.of("1 Jan 10:00")).stream().map(Text::uncoloured).toList());
        assertEquals(List.of("✔ 2x, every 7 kills", "Longest wait 9 kills", "Last one 1 kill ago", "From Zealots", "1 Jan 10:00"), CollectionScreen.about(eye, -1, "", List.of("1 Jan 10:00")).stream().map(Text::uncoloured).toList());
        assertEquals("HD", CollectionScreen.initials("heart of draco"));
        assertEquals("C", CollectionScreen.initials("chimera i"));
        // One wait that is longer than all before it, a pet by how rare it is, and a file from before waits were kept.
        var old = Trackers.parse("{'start':1,'session':{},'total':{'ZEALOTS':{'kills':30,'drops':{'epic wolf':1,'golden eye':1},'dropped':{'epic wolf':10}}}}", 1, 50).total().get(Kind.ZEALOTS);
        assertEquals(List.of(new Piece(Kind.ZEALOTS, "golden eye", 1, 30, 0, -1), new Piece(Kind.ZEALOTS, "wolf", 1, 30, 20, 20)), CollectionScreen.shown(Trackers.collection(Kind.ZEALOTS, old), "Found", "Name", "", item -> 1, item -> 0));
    }

    @Test
    void keepsPastSessions() {
        var saved = Trackers.parse("{'start':1,'session':{'ZEALOTS':{'kills':3,'active':3600000,'drops':{'null ovoid':2}},'MINING':{'kills':0}},'total':{}}", 2, 50);
        assertEquals(1, saved.past().size());
        assertEquals(50, saved.past().getFirst().ended());
        assertTrue(Trackers.line(saved.past().getFirst(), item -> 1_000_000).endsWith("  Zealots +2M, 3 kills, 1h 0m, +2M/h"), Trackers.line(saved.past().getFirst(), item -> 1_000_000));
        // The same start of the game is still the same session.
        assertEquals(0, Trackers.parse("{'start':1,'session':{'ZEALOTS':{'kills':3}},'total':{}}", 1, 50).past().size());
        trackers.killed(Kind.ZEALOTS, 4, 0);
        trackers.resetSession(Kind.ZEALOTS);
        trackers.resetSession(Kind.ZEALOTS);
        assertEquals(4, trackers.stats(Kind.ZEALOTS, true).kills);
    }

    @Test
    void comparesWhatPays() {
        for (Kind kind : new Kind[] {Kind.ZEALOTS, Kind.MINING}) for (int i = 0; i <= 60; i++) trackers.touch(kind, i * 60_000);
        trackers.pickedUp("Null Ovoid", 1, 60 * 60_000 + 1);
        trackers.killed(Kind.ZEALOTS, 1, 60 * 60_000 + 1);
        trackers.pickedUp("Null Ovoid", 2, 60 * 60_000 + 2);
        trackers.touch(Kind.DRAGONS, 0);
        var lines = trackers.compared(true, item -> 1_000_000);
        assertEquals(2, lines.size());
        assertTrue(lines.getFirst().startsWith("Zealots  +"), lines.toString());
        assertEquals("Mining  +0/h, +0 in 1h 0m", lines.getLast());
    }

    @Test
    void leavesDropsOut() {
        trackers.killed(Kind.ZEALOTS, 1, 0);
        trackers.pickedUp("Null Ovoid", 3, 100);
        trackers.pickedUp("Summoning Eye", 1, 100);
        try {
            Trackers.leftOut = java.util.Set.of("null ovoid");
            assertEquals(10, trackers.stats(Kind.ZEALOTS, true).profit(item -> 10));
            assertEquals("null ovoid", trackers.stats(Kind.ZEALOTS, true).best(item -> 10).getLast().getKey());
        } finally {
            Trackers.leftOut = java.util.Set.of();
        }
        assertEquals(40, trackers.stats(Kind.ZEALOTS, true).profit(item -> 10));
    }

    @Test
    void aNewSessionKeepsAllTime(@TempDir Path folder) {
        Path file = folder.resolve("profit.json");
        trackers = new Trackers(file, List::of);
        trackers.killed(Kind.ZEALOTS, 3, 0);
        trackers.resetSession(Kind.ZEALOTS);
        assertTrue(trackers.stats(Kind.ZEALOTS, false).isEmpty());
        assertEquals(3, trackers.stats(Kind.ZEALOTS, true).kills);
        trackers.killed(Kind.ZEALOTS, 1, 10_000);
        trackers.resetSession(Kind.MINING);
        CompletableFuture.runAsync(() -> { }, Disk.WRITER).join();
        // The same start of the game, as after a live update.
        assertEquals(1, new Trackers(file, List::of).stats(Kind.ZEALOTS, false).kills);
        assertEquals(4, Trackers.load(file, 1).total().get(Kind.ZEALOTS).kills);
        assertTrue(Trackers.load(file, 1).session().isEmpty());
        trackers.resetAll(Kind.ZEALOTS);
        assertTrue(trackers.stats(Kind.ZEALOTS, true).isEmpty());
        assertThrows(JsonParseException.class, () -> Trackers.parse("{half", 1, 50));
        assertThrows(JsonParseException.class, () -> Trackers.parse("{}", 1, 50));
        // The folder is deleted next, and nothing may write into it then.
        CompletableFuture.runAsync(() -> { }, Disk.WRITER).join();
    }

    private void told(long now, String type, String data) {
        trackers.told(SackFeed.read("[Zenith] " + type + " " + data), now);
    }

    private void drop(long now, String mob, String name, int count, String tier) {
        told(now, "drop", "{\"mob\":\"" + mob + "\",\"item\":\"x\",\"name\":\"" + name + "\",\"count\":" + count + ",\"drop\":\"" + tier + "\"}");
    }

    @Test
    void whatDragSimTellsCountsOnceAndNothingElseDoes() {
        chat(0, "  NICE! SLAYER BOSS SLAIN!", "RARE DROP! (2x Undead Catalyst) (✯ 20%)");
        drop(50, "revenant_horror_mob", "Undead Catalyst", 2, "RARE_DROP");
        drop(50, "revenant_horror_mob", "Rotten Flesh", 30, "NONE");
        trackers.pickedUp("Undead Catalyst", 2, 100);
        trackers.pickedUp("Rotten Flesh", 30, 100);
        assertEquals(Map.of("undead catalyst", 2L, "rotten flesh", 30L), drops(Kind.REVENANT));
        // Taken from a chest or a sack while its loot still counts.
        trackers.pickedUp("Undead Catalyst", 64, 200);
        trackers.pickedUp("Scythe Blade", 1, 200);
        trackers.sack("Beheaded Horror", 1, 0);
        trackers.sack("Beheaded Horror", 9, 9_000);
        // Picked up late.
        trackers.pickedUp("Undead Catalyst", 2, 9_000);
        assertEquals(Map.of("undead catalyst", 2L, "rotten flesh", 30L), drops(Kind.REVENANT));
        // On a server without the data it is as before.
        trackers.toldNothing();
        chat(60_000, "  NICE! SLAYER BOSS SLAIN!");
        trackers.pickedUp("Undead Catalyst", 1, 60_100);
        assertEquals(3, drops(Kind.REVENANT).get("undead catalyst"));
    }

    @Test
    void dragSimTellsWhoseItIs() {
        trackers.killed(Kind.ZEALOTS, 4, 0);
        drop(10, "special_zealot", "Summoning Eye", 1, "RARE_DROP");
        assertEquals("Summoning Eye, your first, after 4 kills", trackers.waited());
        drop(20, "enderman", "Null Ovoid", 1, "NONE");
        drop(20, "unknown", "Goop", 2, "NONE");
        drop(20, "zealot", "", 2, "NONE");
        assertEquals(Map.of("summoning eye", 1L, "goop", 2L), drops(Kind.ZEALOTS));
        told(30, "status", "{\"on\":true,\"bossDrops\":true}");
        drop(40, "the_disturbed", "Rift Goo", 14, "NONE");
        drop(40, "the_disturbed", "Rift Goo", 10, "NONE");
        chat(50, "+1 Crypt Cache, 10 Rift Goo and 5 Gelatinous Membranes (top three)");
        assertEquals(Map.of("rift goo", 24L), drops(Kind.DISTURBED));
        assertEquals(List.of(Kind.VOIDGLOOM, Kind.VOIDBOUND, Kind.VOIDBOUND, Kind.DRAGONS, Kind.WARDENS, Kind.ORION),
            java.util.stream.Stream.of("riftborn_seraph", "nihil_the_eclipsed_one", "voidbound_dragon", "superior_dragon", "endstone_protector", "starfall_typhon").map(Kind::of).toList());
        assertNull(Kind.of("enderman"));
    }

    @Test
    void keepsTheSettingsOfTheOneTile() {
        Map<String, String> used = new HashMap<>(Map.of("hud.tracker", "true", "tracker.drops", "20", "hud.tracker.colour", "Pink", "hud.tracker.y", "0.2"));
        assertTrue(Trackers.split(used));
        for (Kind kind : Kind.values()) assertEquals(List.of("true", "20", "Pink"), List.of(used.get(kind.key()), used.get(kind.key() + ".drops"), used.get(kind.key() + ".colour")));
        assertEquals("0.2", used.get("hud.tracker.y"));
        assertFalse(Trackers.split(used));
        Map<String, String> one = new HashMap<>(Map.of("tracker.shows", "Orion"));
        assertTrue(Trackers.split(one));
        assertEquals("Always", one.get(Kind.ORION.key() + ".when"));
        assertEquals("false", one.get(Kind.MINING.key()));
        assertNull(one.get(Kind.ORION.key()));
        Map<String, String> off = new HashMap<>(Map.of("hud.tracker", "false"));
        Trackers.split(off);
        assertEquals("false", off.get(Kind.ORION.key()));
        assertFalse(Trackers.split(new HashMap<String, String>()));
    }
}
