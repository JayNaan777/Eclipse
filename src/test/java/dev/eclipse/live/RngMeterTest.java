package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.eclipse.live.RngMeter.Asking;
import dev.eclipse.live.RngMeter.Pick;
import dev.eclipse.live.RngMeter.Worth;
import dev.eclipse.live.RngTargets.Activity;
import dev.eclipse.live.RngTargets.Target;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

final class RngMeterTest {
    private static final Activity VOIDGLOOM = RngTargets.slayer("Voidgloom Seraph IV");

    private static Target target(Activity activity, String name) {
        return activity.targets().stream().filter(target -> target.name().equals(name)).findFirst().orElseThrow();
    }

    private static Market.Best bazaar(double bid, double ask) {
        return new Market.Best(bid, ask, List.of(), List.of(), 1);
    }

    @Test
    void knowsWhatEachSlayerDrops() {
        assertEquals("Voidgloom Seraph", VOIDGLOOM.name());
        assertEquals(4, RngTargets.tier("Voidgloom Seraph IV"));
        assertEquals("Revenant Horror", RngTargets.slayer("Atoned Horror").name());
        assertEquals(5, RngTargets.tier("Atoned Horror"));
        assertEquals("Riftborn Seraph", RngTargets.slayer("Riftborn Seraph").name());
        assertEquals("Nihil", RngTargets.slayer("Nihil").name());
        assertNull(RngTargets.slayer("Umbral Wyrmling"));
        assertEquals(1 / 5000.0, RngMeter.chance(target(VOIDGLOOM, "Judgement Core"), 4, 1), 1e-9);
        assertEquals(0, RngMeter.chance(target(VOIDGLOOM, "Judgement Core"), 3, 1));
        assertTrue(RngTargets.ALL.stream().allMatch(activity -> !activity.targets().isEmpty()));
    }

    @Test
    void learnsTheDropsOfSvenAndFenrirFromTheirMenu() {
        assertEquals("sven_packmaster", RngTargets.slayer("Sven Packmaster IV").id());
        assertEquals("fenrir", RngTargets.slayer("Sven Packmaster V").id());
        assertEquals("fenrir", RngTargets.slayer("Fenrir").id());
        assertNull(RngTargets.slayer("Sven Packmaster III"));
        assertEquals(1 / 250.0, RngMeter.chance(target(RngTargets.slayer("Fenrir"), "Red Claw Egg"), 5, 1), 1e-9);
        assertEquals(2, RngTargets.learned("Sven and Fenrir RNG Meter").size());
        assertEquals(List.of(RngTargets.slayer("Fenrir")), RngTargets.learned("Fenrir RNG Meter"));
        assertEquals(List.of(), RngTargets.learned("Voidgloom Seraph RNG Meter"));
        Target fang = RngTargets.read("moonbitten_fang", "Moonbitten Fang", List.of("Odds: 1/285.71 (0.35%)", "Progress: -------------------- 0%", "Kills: 0/286", "Click to select!"));
        assertEquals(new Target("moonbitten_fang", "Moonbitten Fang", 286, List.of(286), false, 1), fang);
        assertEquals(1_500_000, RngTargets.read("a", "A", List.of("Odds: 1/1.5M (0%)", "Kills: 3/1,500,000")).required());
        assertNull(RngTargets.read("barrier", "None", List.of("Click to select!")));
        assertEquals(List.of(fang), RngTargets.load(RngTargets.save(List.of(fang)) + ";half|;x|y|0|0;"));
        assertEquals(List.of(), RngTargets.load(""));
    }

    @Test
    void waitsForTheMeter() {
        Target core = target(VOIDGLOOM, "Judgement Core");
        // Without the meter 5,000. The bonus alone would be 4,255, and the full meter ends the long waits.
        assertEquals(2960, RngMeter.wait(core, 1 / 5000.0, 0), 40);
        // With so much Magic Find it nearly always drops before the meter is full, at a tenth more.
        assertEquals(448, RngMeter.wait(core, 1 / 500.0, 0), 8);
        // Only the meter gives these.
        assertEquals(20, RngMeter.wait(target(RngTargets.ALL.getLast(), "Dusk Shiv"), 0, 0), 1e-9);
        // It drops every time, so the meter is wasted on it.
        assertEquals(1, RngMeter.wait(target(RngTargets.slayer("Revenant Horror V"), "Revenant Viscera"), 1, 0), 1e-9);
    }

    @Test
    void countsWhatIsOnTheMeter() {
        Target core = target(VOIDGLOOM, "Judgement Core");
        assertEquals(1, RngMeter.wait(core, 1 / 5000.0, 4999), 1e-9);
        assertEquals(1, RngMeter.wait(core, 1 / 5000.0, 9000));
        // Half of it is left, and the chance is higher there.
        assertEquals(1870, RngMeter.wait(core, 1 / 5000.0, 2500), 40);
        assertEquals(5, RngMeter.wait(target(RngTargets.ALL.getLast(), "Dusk Shiv"), 0, 15), 1e-9);
        // Only the first one has it, the meter is empty after that.
        Pick pick = RngMeter.ranked(VOIDGLOOM, 4, 4999, (activity, target) -> 1, target -> target == core ? new Worth(8e9, "auctions", true) : null).getFirst();
        assertEquals(1 + 2 * RngMeter.wait(core, 1 / 5000.0, 0), pick.kills(3), 1e-9);
        // It is about what the meter earns in the long run, so that does not change.
        assertEquals(1.1e6, pick.coins(), 5e4);
        assertEquals(Map.of("voidgloom", 277L, "mine_end_stone", 459_626L), RngMeter.filled("{\"profile\":{\"rng_meters\":{\"voidgloom\":{\"kills\":277},\"mine_end_stone\":{\"kills\":459626}}}}"));
        assertEquals(Map.of(), RngMeter.filled("{\"profile\":null}"));
        assertEquals("voidgloom", VOIDGLOOM.id());
        assertEquals(RngTargets.ALL.size(), RngTargets.ALL.stream().map(Activity::id).distinct().count());
    }

    @Test
    void addsMagicFindAndPetLuck() {
        Activity superior = RngTargets.ALL.stream().filter(activity -> activity.name().equals("Superior Dragon")).findFirst().orElseThrow();
        assertEquals(5.68, RngMeter.find(superior, target(superior, "Golden Gun"), 468, 60), 1e-9);
        assertEquals(8.68, RngMeter.find(superior, target(superior, "Epic Ender Dragon"), 468, 60), 1e-9);
        // An item for pets is no pet.
        assertEquals(5.68, RngMeter.find(superior, target(superior, "Lucky Clover"), 468, 60), 1e-9);
        Activity obsidian = RngTargets.ALL.stream().filter(activity -> activity.name().equals("Obsidian")).findFirst().orElseThrow();
        assertEquals(6, RngMeter.find(obsidian, obsidian.targets().getFirst(), 100, 60), 1e-9);
        assertEquals(1, RngMeter.find(RngTargets.ALL.getLast(), RngTargets.ALL.getLast().targets().getFirst(), 468, 60));
        assertEquals(120, RngMeter.petLuck("4,250/5,000❤   468✯ Magic Find   120♣ Pet Luck", Stream.of()));
        for (String line : List.of("§d♣ Pet Luck §f120", "§d♣ Pet Luck: 120", "§f120§d♣ Pet Luck")) assertEquals(120, RngMeter.petLuck("468✯ Magic Find", Stream.of("§7Magic Find 468", line)), line);
        assertEquals(-1, RngMeter.petLuck("468✯ Magic Find", Stream.of("§b+15 Pet Luck", "Pet Luck: +10", "§d+1♣ Pet Luck", "§7Grants Pet Luck 5")));
    }

    @Test
    void sellsTheWayYouPick() {
        List<String> ways = RngMeter.WAYS;
        Market.Best cache = bazaar(40, 100);
        assertEquals(new Worth(90, "sell offer", true), RngMeter.worth(ways.get(0), 5, cache, List.of(), List.of(), 0.1));
        assertEquals(new Worth(36, "insta sell", true), RngMeter.worth(ways.get(2), 5, cache, List.of(), List.of(), 0.1));
        assertEquals(new Worth(5, "shop", true), RngMeter.worth(ways.get(1), 5, cache, List.of(), List.of(), 0.1));
        // An offer nobody would ever take.
        assertEquals(10, RngMeter.worth(ways.get(3), 0, bazaar(10, 90), List.of(), List.of(), 0).coins());
        // Not in the bazaar, so the auction house: the usual price, or less when someone asks for less.
        assertEquals(new Worth(400, "auctions", true), RngMeter.worth(ways.get(2), 5, null, List.of(500.0), List.of(300.0, 400.0, 9000.0), 0));
        assertEquals(350, RngMeter.worth(ways.get(4), 5, null, List.of(350.0), List.of(300.0, 400.0, 9000.0), 0).coins());
        // A single sale can be a joke, so the shop is what counts.
        assertEquals(new Worth(5, "shop", true), RngMeter.worth(ways.get(0), 5, null, List.of(), List.of(1e9), 0));
        assertNull(RngMeter.worth(ways.get(0), -1, null, List.of(), List.of(), 0));
    }

    @Test
    void picksWhatEarnsTheMost() {
        Map<String, Worth> prices = Map.of("Judgement Core", new Worth(8e9, "auctions", true), "Null Atom", new Worth(2.8e6, "bazaar", true), "Soulflow Pile", new Worth(1.4e8, "auctions", true), "Void Fang", new Worth(1e12, "auctions", false));
        List<Pick> ranked = RngMeter.ranked(VOIDGLOOM, 4, 0, (activity, target) -> 1, target -> prices.get(target.name()));
        assertEquals(List.of("Void Fang", "Judgement Core", "Soulflow Pile", "Null Atom"), ranked.stream().map(pick -> pick.target().name()).toList());
        // Nobody knows whether the first one sells for that.
        assertEquals("Judgement Core", RngMeter.plan(ranked, 0, null).now().target().name());
        assertEquals(1.1e6, ranked.get(1).coins(), 5e4);
        assertEquals(new RngMeter.Row("Judgement Core", "+1M", "Auction house 8B"), RngMeter.row(ranked.get(1)));
        assertEquals("Judgement Core +1M, 6h 32m, 8B auctions", Text.uncoloured(RngMeter.line(ranked.get(1), "6h 32m")));
        // This tier drops neither of the two best.
        assertEquals("Null Atom", RngMeter.plan(RngMeter.ranked(VOIDGLOOM, 3, 0, (activity, target) -> 1, target -> prices.get(target.name())), 0, null).now().target().name());
    }

    /** Plays it, to see whether the plan earns what it says. */
    private static double play(List<Pick> ranked, long bosses) {
        Random random = new Random(7);
        double coins = 0;
        long filled = 0;
        Map<Long, Pick> plans = new HashMap<>();
        for (long i = 0; i < bosses; i++) {
            Pick now = plans.computeIfAbsent(filled, at -> RngMeter.plan(ranked, at, null).now());
            boolean drops = random.nextDouble() < now.chance(filled);
            // What it would have been without a meter does not count.
            coins += ((drops ? 1 : 0) - now.chance()) * now.value();
            filled = drops ? 0 : filled + 1;
        }
        return coins / bosses;
    }

    @Test
    void changesToWhatIsSure() {
        Target rare = new Target("rare", "Rare", 1000, List.of(1000), false, 1);
        Target sure = new Target("sure", "Sure", 40, List.of(40), false, 1);
        Activity activity = new Activity("Both", "boss", "both", List.of(rare, sure));
        Map<Target, Worth> prices = Map.of(rare, new Worth(100_000, "auctions", true), sure, new Worth(2000, "shop", true));
        // Without Magic Find a full meter for the rare one is worth more than that.
        RngMeter.Plan patient = RngMeter.plan(RngMeter.ranked(activity, 1, 0, (all, target) -> 1, prices::get), 0, null);
        assertEquals(rare, patient.now().target());
        assertNull(patient.then());
        List<Pick> ranked = RngMeter.ranked(activity, 1, 0, (all, target) -> 5, prices::get);
        RngMeter.Plan plan = RngMeter.plan(ranked, 0, null);
        assertEquals(rare, plan.now().target());
        assertEquals(sure, plan.then().target());
        assertEquals(39, plan.at());
        assertTrue(plan.coins() > ranked.getFirst().coins(), plan.coins() + " and " + ranked.getFirst().coins());
        assertEquals(plan.coins(), play(ranked, 4_000_000), 12);
        RngMeter.Plan full = RngMeter.plan(ranked, 39, null);
        assertEquals(sure, full.now().target());
        assertNull(full.then());
        // It does not wait for what you were told before.
        assertEquals(sure, RngMeter.plan(ranked, 39, rare).now().target());
        // To leave it on the cheap one would earn a lot less.
        assertEquals(rare, RngMeter.plan(ranked, 0, sure).now().target());
        // With the rare one nearly there, the cheap one would waste it.
        assertEquals(rare, RngMeter.plan(ranked, 998, null).now().target());
        assertNull(RngMeter.plan(List.of(), 0, null));
    }

    @Test
    void takesThreeCatalystsBeforeOneHorror() {
        Map<String, Double> prices = Map.of("Revenant Catalyst", 45e6, "Beheaded Horror", 85e6, "Rose of Lies", 50e6, "Flesh Fang", 150e6, "Shard Of The Shredded", 375e6, "Scythe Blade", 500e6, "Warden Heart", 3.8e9);
        for (double find : new double[] {1, 2, 5.68}) {
            List<Pick> ranked = RngMeter.ranked(RngTargets.slayer("Atoned Horror"), 5, 0, (activity, target) -> find, target -> prices.containsKey(target.name()) ? new Worth(prices.get(target.name()), "auctions", true) : null);
            // 67 bosses for one and 200 for the other, and three of them are worth more.
            assertEquals("Revenant Catalyst", ranked.getFirst().target().name());
            RngMeter.Plan plan = RngMeter.plan(ranked, 0, null);
            assertEquals("Revenant Catalyst", plan.then().target().name());
            assertEquals(66, plan.at());
            assertTrue(plan.coins() > 1.2 * ranked.getFirst().coins(), plan.toString());
            assertTrue(!plan.sure());
            assertTrue(RngMeter.plan(ranked, 66, null).sure());
            assertEquals("Revenant Catalyst", RngMeter.plan(ranked, 66, null).now().target().name());
            // Close to a full meter for the Horror, that is worth the last few bosses.
            assertEquals("Beheaded Horror", RngMeter.plan(ranked, 199, null).now().target().name());
            // Both are nearly as good while it fills, so it stays what it was.
            for (String name : List.of("Shard Of The Shredded", "Warden Heart")) {
                RngMeter.Plan same = RngMeter.plan(ranked, 10, target(RngTargets.slayer("Atoned Horror"), name));
                assertEquals(name, same.now().target().name());
                assertEquals("Revenant Catalyst", same.then().target().name());
            }
        }
    }

    @Test
    void seesTheMeterStartOver() {
        assertEquals("Judgement Core", RngMeter.emptiedBy("   §5§lRNG METER §r§7- §dGuaranteed §fJudgement Core §dfrom the Voidgloom Seraph!"));
        assertEquals("Null Atom", RngMeter.emptiedBy("RNG METER - Null Atom dropped on its own, the meter starts over."));
        assertEquals("", RngMeter.emptiedBy("Alex: RNG METER - Guaranteed Null Atom from the Voidgloom Seraph!"));
    }

    @Test
    void tellsHowLongItTakes() {
        assertEquals(new Asking(5, "judgement core", 0), Asking.of("5 Judgement Core"));
        assertEquals(new Asking(5, "judgement core", 60), Asking.of("judgement core x5 at 60/h"));
        assertEquals(new Asking(1, "judgement core", 60), Asking.of("judgement core 60/h"));
        assertEquals(new Asking(1, "recombobulator 3000", 0), Asking.of("recombobulator 3000"));
        assertEquals(new Asking(2, "recombobulator 3000", 0), Asking.of("2x recombobulator 3000"));
        assertEquals("2,960 bosses, 24h 40m", RngMeter.takes(2960, "boss", 120));
        assertEquals("1 kill", RngMeter.takes(0.4, "kill", 0));
        assertEquals("30,000 bosses, 500 hours", RngMeter.takes(30_000, "boss", 60));
    }

    @Test
    void knowsWhichMeterAMenuShows() {
        Activity wise = RngTargets.ALL.stream().filter(activity -> activity.name().equals("Wise Dragon")).findFirst().orElseThrow();
        Set<String> names = wise.targets().stream().map(target -> target.name().toLowerCase().replace("'", "")).collect(Collectors.toSet());
        assertEquals("Wise Dragon", RngMeter.shown(names).name());
        assertNull(RngMeter.shown(Set.of("dragon claw", "close")));
    }

    @Test
    void readsTheLastSales() {
        String sale = "{\"id\":\"a\",\"item\":{\"entry\":\"tiger_pet_legendary\",\"count\":1,\"item_data\":{\"item_name\":\"%s\",\"reforge\":\"\"},\"item_modifiers\":{}},\"seller\":\"Alex\",\"price\":%d,\"unit_price\":%d,\"bin\":true,\"bids\":1,\"end_at\":%d}";
        String json = "{\"auctions\":[],\"sales\":[" + String.join(",", sale.formatted("§7[Lvl 1] §6Tiger", 5, 5, 1), sale.formatted("§7[Lvl 100] §6Tiger", 90, 90, 2), sale.formatted("§7[Lvl 1] §6Tiger", 7, 7, 3)) + "]}";
        assertEquals(List.of(7.0, 5.0), RngMeter.latest(Market.sold(json)));
    }
}
