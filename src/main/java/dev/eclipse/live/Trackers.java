package dev.eclipse.live;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import dev.eclipse.Eclipse;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/** What each boss, the Zealots, the stars of Orion and mining bring you after costs: for this session, and for all time. */
final class Trackers {
    /** The bosses come before the Zealots, because a drop that both have is the boss's right after it died. */
    enum Kind {
        REVENANT("Revenant", 10_000, List.of(25_000, 125_000, 500_000, 2_500_000, 5_000_000), """
            revenant viscera, revenant flesh, revenant catalyst, undead catalyst, beheaded horror, crypt cache, flesh fang, shard of the shredded, scythe blade, rose of lies, warden heart"""),
        VOIDGLOOM("Voidgloom", 10_000, List.of(25_000, 125_000, 500_000, 5_000_000, 10_000_000), """
            summoning eye, golden eye, null ovoid, null atom, void talisman, crypt cache, transmission tuner, etherwarp conduit, etherwarp merger, soulflow pile, high class archfiend dice, void fang,
            void upgrade stone, judgement core, twilight arrow poison, seraph plating, voidgloom fragment, riftstring, whetstone, streak anchor, flesh fang, seraph's tally, ender artifact, seraph's halo,
            magical scroll, black hole fragment, seraph quill, the art of war, shadow warp scroll"""),
        VOIDBOUND("Voidbound", 10_000, List.of(25_000, 125_000, 500_000, 2_500_000, 5_000_000), """
            rift coagulant, cystblob, riftspirit, end sludgestone, worldshard, mana soulstone, enquickening, voidbound wormhole cell, voidstalker cell, slimy engraving, rune-etched blade,
            voidstalker carapace, soul of the forgotten, rift apex, void knight skin, empyrean, eye of nihility, singularity core, crown of the eclipsed, peak of the void, eclipsed knight skin"""),
        // shortcut: DragSim's site does not tell what this quest costs yet, so it has the prices of the others. Correct them when somebody knows
        SVEN("Sven", 10_000, List.of(25_000, 125_000, 500_000, 2_500_000, 5_000_000), """
            howl rune i, gleipnir link, red claw egg, moonbitten fang, grizzly salmon, high class archfiend dice"""),
        DRAGONS("Dragons", 8_000, List.of(), """
            ender dragon, mysterious handle, mythic carrot, dragon scale, dragon claw, aspect of the dragons, crystal fragment, frozen fragment, frozen core, crypt cache, dwarf turtle shelmet, pure seeds,
            hardened scales, hot potato book, fierce feather, maxor's wand, suspicious vial, travel scroll to dragon's nest, travel scroll to dragon nest, spirit stone, optical lens, rapid cannon, necron aegis, necron's aegis, iron claws,
            sharpened claws, tiger, heroic stone, storm's wand, sheep, textbook, crown of greed, necromancer's brooch, golden gun, lucky clover, black cat, dragon horn, golden fragment, golden egg,
            golden droplet, midas jewel, recombobulator 3000, golden hot potato book, draconic talisman, swallowed pickaxe, ancestral scale, null ovoid, summoning eye, magical wool coat, arcane heart,
            enderman, enderman cortex rewriter, chaotic stinger, canned cat food, berserk fang"""),
        WARDENS("Wardens", 8_000, List.of(), """
            hot potato book, endstone rose bush, end stone rose, livid dagger, precursor gear, golem, defender talisman, mysterious handle, giant's core, tier boost core, golem upgrader, lament, warden,
            warden core, wither shield scroll"""),
        DISTURBED("Disturbed", 8_000, List.of(), """
            rift goo, gelatinous membrane, crypt cache, goop, spicy wart, training weights, rift shard, primordial ooze, heart of the disturbed, rift hourglass, corrupted core, the art of war,
            implosion scroll, necron's handle, habanero pepper"""),
        /** What was in one is always listed in chat. */
        CACHES("Caches", 0, List.of(), ""),
        /** Between a star and what its monster drops is a fight. Nothing else drops these. */
        ORION("Orion", 300_000, List.of(), """
            stardust, dragon's tooth, starhound fang, bronze horn, earthborn sinew, talos ichor, nemean pelt, ariadne's thread, scorpius stinger, lernaean scale, chimeric flame, pythian laurel, storm core,
            heart of draco, fallen star, aspis of the sown, sirius collar, colchian ember, gegenes bracer, talos' nail, nemean claw, daedalus blade, antares, immortal head, chimera i, ultimate wise i,
            eye of typhon, hesperian apple, bough of the hesperides, thunderbolt of zeus, delphic tribute, pegasus feather, fang of lerna, nebula dye, oracle dye, chimera dye, hydra dye, antares dye, labyrinth dye, lionheart dye, bronze dye, starfall dye"""),
        ZEALOTS("Zealots", 5_000, List.of(), """
            summoning eye, golden eye, divine golden eye, warden catalyst, rift pass, lustrous orb, null ovoid, enderman, warped stone, infinieye, goop, spicy wart, wolf, crypt cache"""),
        MINING("Mining", 0, List.of(), """
            stone, cobblestone, end stone, enchanted end stone, refined end stone, obsidian, enchanted obsidian, refined obsidian, crying obsidian, enchanted crying obsidian, refined crying obsidian,
            rough amethyst, flawed amethyst, fine amethyst, flawless amethyst, perfect amethyst, wormhole core, void core, soul of the void, scatha, bal, jolly pink rock""");

        final String label;
        /** How long after a kill its loot may take. */
        private final long looting;
        /** What a quest costs, by tier. */
        private final List<Integer> fees;
        private final Set<String> loot;

        Kind(String label, long looting, List<Integer> fees, String loot) {
            this.label = label;
            this.looting = looting;
            this.fees = fees;
            this.loot = Set.of(loot.strip().split(",\\s+"));
        }

        /** The setting that shows its tile. Those of the tile begin with it. */
        String key() {
            return "hud." + name().toLowerCase(Locale.ROOT) + "_profit";
        }

        boolean shown() {
            return Eclipse.CONFIG.on(key(), true);
        }

        boolean isTotal() {
            return Eclipse.CONFIG.get(key() + ".time", TIMES.getFirst()).equals(TIMES.getLast());
        }

        boolean drops(String item) {
            return loot.contains(item) || this == DRAGONS && ARMOUR.matcher(item).matches();
        }

        /** Whether it is known what there is to find. What you mine is nothing you wait for. */
        boolean collects() {
            return this != CACHES && this != MINING;
        }

        /** What it counts: "kills" for 2 of most. */
        String counted(int count) {
            return (this == CACHES ? "cache" : this == ORION ? "star" : "kill") + (count == 1 ? "" : "s");
        }

        /** Whose drop it is when DragSim says "voidgloom_seraph_mob", or null for one that is not tracked. */
        static Kind of(String mob) {
            String name = mob.toLowerCase(Locale.ROOT).replace('_', ' ').replaceFirst(" mob$", "");
            if (name.contains("zealot")) return ZEALOTS;
            if (name.startsWith("starfall ")) return ORION;
            if (name.matches(".*(?:horror|seraph).*|sven packmaster.*|fenrir.*")) return slayer(name);
            if (name.matches("nihil.*|voidbound dragon|umbral wyrmling|dreadfang drake|abyssal harbinger|endermauler")) return VOIDBOUND;
            if (name.endsWith(" dragon")) return DRAGONS;
            return name.matches("warden|endstone protector") ? WARDENS : name.equals("the disturbed") ? DISTURBED : null;
        }

        /** The slayer a boss belongs to, such as "Atoned Horror". */
        static Kind slayer(String boss) {
            String name = boss.toLowerCase(Locale.ROOT);
            return name.contains("horror") ? REVENANT : name.contains("seraph") ? VOIDGLOOM : name.matches("sven packmaster.*|fenrir.*") ? SVEN : VOIDBOUND;
        }
    }

    /** Counted since it was last reset. The prices are looked up later, so they can be changed. */
    static final class Stats {
        int kills;
        /** Coins for slayer quests. */
        long fees;
        /** Milliseconds, without breaks. */
        long active;
        Map<String, Long> drops = new HashMap<>();
        /** How many kills there were when it last dropped. */
        Map<String, Integer> dropped = new HashMap<>();
        /** The most kills between two of them, or before the first. */
        Map<String, Integer> longest = new HashMap<>();
        /** Eyes and goop you placed. */
        Map<String, Long> costs = new HashMap<>();

        double earned(ToDoubleFunction<String> price) {
            return worth(drops, item -> isLeftOut(item) ? 0 : price.applyAsDouble(item));
        }

        double spent(ToDoubleFunction<String> price) {
            return fees + worth(costs, price);
        }

        double profit(ToDoubleFunction<String> price) {
            return earned(price) - spent(price);
        }

        private static double worth(Map<String, Long> items, ToDoubleFunction<String> price) {
            return items.entrySet().stream().mapToDouble(item -> Math.max(0, price.applyAsDouble(item.getKey())) * item.getValue()).sum();
        }

        /** The most valuable first. */
        List<Map.Entry<String, Long>> best(ToDoubleFunction<String> price) {
            Map<String, Double> worth = drops.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, item -> isLeftOut(item.getKey()) ? -Double.MAX_VALUE : price.applyAsDouble(item.getKey()) * item.getValue()));
            return drops.entrySet().stream().sorted(Comparator.comparingDouble((Map.Entry<String, Long> item) -> -worth.get(item.getKey())).thenComparing(Map.Entry.comparingByKey())).toList();
        }

        /** What another mod counted, on top of this or where it counted more. */
        void take(Stats other, boolean add) {
            int before = kills;
            kills = add ? (int) Math.min(Integer.MAX_VALUE, (long) kills + other.kills) : Math.max(kills, other.kills);
            // Those kills were earlier, so nothing you wait for takes longer.
            int more = kills - before;
            dropped.replaceAll((item, at) -> at + more);
            other.dropped.forEach(dropped::putIfAbsent);
            fees = add ? fees + other.fees : Math.max(fees, other.fees);
            active = add ? active + other.active : Math.max(active, other.active);
            other.drops.forEach((item, count) -> drops.merge(item, count, add ? Long::sum : Math::max));
            other.costs.forEach((item, count) -> costs.merge(item, count, add ? Long::sum : Math::max));
        }

        /** Kills since the last one, or -1 when that was not counted yet. */
        int since(String item) {
            return dropped.containsKey(item) ? kills - dropped.get(item) : -1;
        }

        /** Before a minute, one drop would look like a fortune per hour. */
        String hourly(double coins) {
            return active < 60_000 ? "" : signed(coins * 3_600_000 / active) + "/h";
        }

        boolean isEmpty() {
            return kills == 0 && fees == 0 && drops.isEmpty() && costs.isEmpty();
        }
    }

    /** A session that is over. */
    record Past(long ended, Kind kind, Stats stats) {}

    /** The session belongs to one start of the game, and a live update must not end it. */
    record Saved(long start, Map<Kind, Stats> session, Map<Kind, Stats> total, List<Past> past) {}

    /** The same drop can be announced, be in a list of rewards, land in your inventory and be told by DragSim for mods. */
    enum Source { ANNOUNCED, LISTED, INVENTORY, DRAGSIM }

    private static final class Seen {
        Kind kind;
        final long[] counts = new long[Source.values().length];
        long at;

        long most() {
            return LongStream.of(counts).max().getAsLong();
        }

        /** Those that did not reach your inventory, so they are in a sack. */
        long inSack() {
            return most() - counts[Source.INVENTORY.ordinal()];
        }
    }

    private record Early(String item, int count, Source source, long at) {}

    private record Reading(long count, long at) {}

    static final String PRICES = "tracker.prices";
    static final List<String> TIMES = List.of("Session", "All time");
    static final List<String> MARKETS = List.of("Bazaar", "Auctions", "NPC");
    static final List<String> WHEN = List.of("While you do it", "Always");
    /** Where the one tile for all of them was. Those you have not moved are there, one below the other. */
    static final String PLACE = "hud.tracker";

    private static final Pattern ARMOUR = Pattern.compile("(?:protector|old|unstable|young|strong|wise|superior|golden|arcane|chaotic|berserk) dragon (?:fragment|helmet|chestplate|leggings|boots)");
    private static final Pattern COUNTED = Pattern.compile("(?:([\\d,]{1,9})x? )?(.+?)(?: x([\\d,]{1,9}))?");
    private static final Pattern BONUS = Pattern.compile("BONUS! You received (.+?)!?");
    /** "41.2 → Revenant Viscera (✯ 349.3 | 1/1)", the only line that a drop you always get has. */
    private static final Pattern SURE = Pattern.compile("[\\d.]+ → ([^;(]+?)(?:;[^(]*)?(?: HIT)? \\([^|]*\\| (?:1/1|guaranteed)\\).*");
    private static final Pattern QUEST = Pattern.compile("\\W*Slay ([\\d,]{1,12}) Combat XP worth of (Zombies|Endermen|Enderlings|Wol\\w+)\\b.*");
    private static final Pattern VOIDBOUND_QUEST = Pattern.compile("\\W*Earn ([\\d,]{1,12}) Quest XP by defeating .*");
    private static final Pattern SPAWNING = Pattern.compile("\\W*SLAYER BOSS SPAWNING.*");
    private static final Pattern SLAIN = Pattern.compile("\\W*(?:NICE! )?SLAYER BOSS SLAIN.*");
    private static final Pattern DOWN = Pattern.compile("\\W*(?:THE )?(?:([A-Z]+) DRAGON|ENDSTONE PROTECTOR|WARDEN) DOWN!.*");
    private static final Pattern DAMAGE = Pattern.compile("\\W*Your Damage: ([\\d,.]+).*");
    private static final Pattern EYE = Pattern.compile("\\W*You placed an? ((?:\\w+ )?\\w+ Eye)\\b.*");
    private static final Pattern GOOP = Pattern.compile("\\W*(?:\\[[^]]+] ?)?(\\w{1,16}) squeezes the goop into the altar.*");
    private static final Pattern DISTURBED = Pattern.compile("\\W*THE DISTURBED DROPPED\\b.*");
    private static final Pattern TOP_THREE = Pattern.compile("\\+([\\d,]{1,9}) Crypt Cache, ([\\d,]{1,9}) Rift Goo and ([\\d,]{1,9}) Gelatinous Membranes?\\b.*");
    /** One of the three things a star can be: loot, a monster, or a bigger one. */
    static final Pattern STAR = Pattern.compile("✦ (?:The star held ([\\d,]{1,9}x .+?) and ([\\d,]{1,9}x Stardust)\\.|The star cracks open: .*|.+ erupts from the star!.*)");
    static final Pattern STAR_BONUS = Pattern.compile("✦ BONUS! .+ also dropped ([\\d,]{1,9}x .+?)\\.");
    static final Pattern HOARD = Pattern.compile("✦ Your share of the hoard: (.+?)\\.?");
    /** Not "Sam found ...", which is somebody else's. */
    static final Pattern STAR_DROP = Pattern.compile("(?:STARFALL|OPHION) DROP! (?!.* found ).+");
    private static final Pattern CACHE = Pattern.compile("[✦☠]\\s*(?:Crypt Cache|Porier's Present)(?: \\(x\\d+\\))?");
    private static final String GOLDEN_LOOT = "Here is your loot from the last dragon:";
    private static final Pattern OBTAINED = Pattern.compile("(?:\\[[^]]+]\\s*)*(\\w{1,16})\\W* has obtained (.+?)!?");
    /** Items that came or went another way. */
    private static final Pattern MOVED = Pattern.compile("(?:Deposited|Withdrew|You bought|You claimed|You purchased|Moved|\\[Bazaar]|Trade completed)\\b?.*");

    private static final long EARLY = 3_000;
    private static final long SAME = 5_000;
    private static final long GOLDEN = 60_000;
    private static final long TITLE = 2_000;
    private static final long FIGHT = 600_000;
    private static final long BREAK = 180_000;
    private static final long SAVE_EVERY = 5_000;
    private static final int LOG = 120;
    private static final Gson GSON = new Gson();

    /** Sessions that are kept, of all kinds together. */
    private static final int KEPT = 200;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.ENGLISH);
    /** Items that are not in the profit. */
    static Set<String> leftOut = Set.of();

    private final Path file;
    /** Items you added yourself, for what DragSim brings later. */
    private final Supplier<List<String>> moreMining;
    private Saved saved;
    private boolean changed;
    private long savedAt;
    private int ticks;
    private final Map<Kind, String> texts = new EnumMap<>(Kind.class);

    private final Map<Kind, Long> open = new EnumMap<>(Kind.class);
    private final Map<Kind, Long> last = new EnumMap<>(Kind.class);
    private final List<Early> early = new ArrayList<>();
    private final Map<String, Seen> seen = new HashMap<>();
    /** What a pet that just landed in your inventory is with its rarity. */
    private final Map<String, String> rarities = new HashMap<>();
    private final Map<String, Reading> sacks = new HashMap<>();
    private final Map<String, Long> sacked = new HashMap<>();
    /** The slayer whose quest you have, or null. */
    private Kind quest;
    /** The last one you fought. */
    private Kind slayer = Kind.REVENANT;
    private Kind title;
    private boolean golden;
    private long titled;
    private boolean placedEyes;
    private Kind reading;
    private String waited = "";
    private long awake = -FIGHT;
    private long fetched = -EARLY;
    /** Those whose drops DragSim tells one by one. What else you pick up is no loot of theirs. */
    private final Set<Kind> told = EnumSet.noneOf(Kind.class);
    private boolean rare;
    /** What was counted and why, for "Copy server text". */
    private final List<String> log = new ArrayList<>();

    /** The file can be null, then nothing is kept. */
    Trackers(Path file, Supplier<List<String>> moreMining) {
        this.file = file;
        this.moreMining = moreMining;
        saved = load(file, ManagementFactory.getRuntimeMXBean().getStartTime());
    }

    static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("eclipse-profit.json");
    }

    /** An item as Prices has it. A pet is only its name, and Crypt Caches have an old name. */
    static String item(String name) {
        String item = Prices.name(name).replaceFirst("^\\[lvl \\d+] ?", "");
        return item.matches("porier'?s present") ? "crypt cache" : item;
    }

    /** "scatha" for "legendary scatha". */
    static String species(String item) {
        return item.replaceFirst("^(?:common|uncommon|rare|epic|legendary|mythic) ", "");
    }

    static boolean isLeftOut(String item) {
        return leftOut.contains(item) || leftOut.contains(species(item));
    }

    /** One of its drops and how often it came. Longest and since are the most kills between two of them and those since the last, since is -1 when that is not known. */
    record Piece(Kind kind, String item, long count, int kills, int longest, int since) {}

    /** Every drop there is, also what you do not have yet. */
    static List<Piece> collection(Kind kind, Stats stats) {
        // Two names of the same item differ only by the 's.
        Map<String, String> all = new HashMap<>();
        for (String item : kind.loot) all.merge(item.replace("'s", ""), item, (a, b) -> a.length() > b.length() ? a : b);
        // By name first, as asking every drop for every item takes long with a few hundred of both.
        Map<String, Long> counts = new HashMap<>();
        Map<String, Integer> since = new HashMap<>();
        Map<String, Integer> longest = new HashMap<>();
        stats.drops.forEach((drop, count) -> names(drop).forEach(name -> counts.merge(name, count, Long::sum)));
        stats.dropped.keySet().forEach(drop -> names(drop).forEach(name -> {
            since.merge(name, stats.since(drop), Math::min);
            longest.merge(name, stats.since(drop), Math::max);
        }));
        stats.longest.forEach((drop, kills) -> names(drop).forEach(name -> longest.merge(name, kills, Math::max)));
        return all.entrySet().stream().map(item -> new Piece(kind, item.getValue(), counts.getOrDefault(item.getKey(), 0L), stats.kills, longest.getOrDefault(item.getKey(), 0), since.getOrDefault(item.getKey(), -1))).toList();
    }

    /** What a drop counts as. A pet is counted by how rare it is. */
    private static Set<String> names(String drop) {
        return new HashSet<>(List.of(drop.replace("'s", ""), species(drop)));
    }

    /** "1.7 expected in 340 kills at 0.5%", or empty when the chance is not known. Common drops come several at once, so they have none. */
    // shortcut: takes the tier whose drop page you opened last for all kills, and leaves out magic find
    static String expected(Kind kind, int kills, Map<String, String> chances) {
        // Dragons and Wardens are several bosses with their own chances.
        if (kills == 0 || kind == Kind.DRAGONS || kind == Kind.WARDENS) return "";
        String boss = kind.label.toLowerCase(Locale.ROOT).replaceFirst("s$", "");
        for (var drop : chances.entrySet()) {
            double share = LearnedDrops.share(drop.getValue());
            if (share <= 0 || share >= 0.1 || !drop.getKey().toLowerCase(Locale.ROOT).replaceFirst("^the ", "").startsWith(boss)) continue;
            return "%.1f expected in %,d kills at %s".formatted(share * kills, kills, drop.getValue());
        }
        return "";
    }

    /** What one is worth there. Most items are sold in only one of the two markets, so the other one fills the gap, and then the shops. What no shop buys has its market price. */
    static double price(String item) {
        String from = Eclipse.CONFIG.get(PRICES, MARKETS.getFirst());
        double shop = Widget.PRICES.shop(item);
        if (from.equals("NPC") && shop > 0) return shop;
        for (String name : List.of(item, species(item))) if (Widget.PRICES.own.pairs().containsKey(name)) return Widget.PRICES.of(name);
        Market.Best best = Widget.MARKET.bazaar().get(Market.id(item));
        double bazaar = best == null || best.bid() <= 0 ? -1 : best.bid();
        double auction = Widget.MARKET.data().lowest().getOrDefault(item, -1.0);
        return first(from.equals("Auctions") ? auction : bazaar, from.equals("Auctions") ? bazaar : auction, Widget.PRICES.of(item), shop);
    }

    private static double first(double... prices) {
        for (double price : prices) if (price > 0) return price;
        return -1;
    }

    /** There was one tile for all of them. Keeps for each one what you had set there, once. */
    static boolean split(Map<? super String, ? super String> settings) {
        Object only = settings.remove("tracker.shows");
        Object on = settings.remove(PLACE);
        Map<String, Object> before = new HashMap<>();
        for (String name : List.of(PLACE + ".size", PLACE + ".colour", PLACE + ".areas", "tracker.time", "tracker.drops", "tracker.quiet")) {
            if (settings.remove(name) instanceof Object value) before.put(name.substring(name.lastIndexOf('.')), value);
        }
        for (Kind kind : Kind.values()) {
            before.forEach((name, value) -> settings.put(kind.key() + name, value.toString()));
            boolean one = kind.label.equals(only);
            boolean wanted = only == null || only.equals("What you do now") || one;
            if (on != null || !wanted) settings.put(kind.key(), String.valueOf(wanted && !"false".equals(on)));
            if (one) settings.put(kind.key() + ".when", WHEN.getLast());
        }
        return only != null || on != null || !before.isEmpty();
    }

    Stats stats(Kind kind, boolean total) {
        return (total ? saved.total : saved.session).computeIfAbsent(kind, key -> new Stats());
    }

    private List<Stats> both(Kind kind) {
        return List.of(stats(kind, false), stats(kind, true));
    }

    /** All time stays as it is. */
    void resetSession(Kind kind) {
        end(saved.past, kind, saved.session.remove(kind), System.currentTimeMillis());
        changed = true;
        ticks = 0;
        save();
    }

    /** Into all time. How it was before stays in a file beside it. */
    void take(Map<Kind, Stats> counted, boolean add) {
        if (file != null) Disk.write(file.resolveSibling("eclipse-profit.before-import-" + System.currentTimeMillis() + ".json"), GSON.toJson(saved));
        counted.forEach((kind, stats) -> stats(kind, true).take(stats, add));
        save();
    }

    /** The same without anybody asked, so it keeps only how it was before the first time. Tells which were not up to date. */
    Set<Kind> catchUp(Map<Kind, Stats> counted) {
        String before = GSON.toJson(saved);
        Set<Kind> behind = EnumSet.noneOf(Kind.class);
        counted.forEach((kind, stats) -> {
            String was = GSON.toJson(stats(kind, true));
            stats(kind, true).take(stats, false);
            if (!was.equals(GSON.toJson(stats(kind, true)))) behind.add(kind);
        });
        if (behind.isEmpty()) return behind;
        Path copy = file == null ? null : file.resolveSibling("eclipse-profit.before-import.json");
        if (copy != null && Files.notExists(copy)) Disk.write(copy, before);
        save();
        return behind;
    }

    void resetAll(Kind kind) {
        saved.total.remove(kind);
        resetSession(kind);
        saved.past.removeIf(session -> session.kind == kind);
        save();
    }

    /** Everything counted since then, also what you reset in between. */
    Map<Kind, List<Stats>> since(long time) {
        Map<Kind, List<Stats>> all = new EnumMap<>(Kind.class);
        saved.session.forEach((kind, stats) -> all.computeIfAbsent(kind, key -> new ArrayList<>()).add(stats));
        saved.past.stream().filter(session -> session.ended >= time).forEach(session -> all.computeIfAbsent(session.kind, key -> new ArrayList<>()).add(session.stats));
        return all;
    }

    private static void end(List<Past> past, Kind kind, Stats stats, long now) {
        if (stats == null || stats.isEmpty()) return;
        past.addFirst(new Past(now, kind, stats));
        if (past.size() > KEPT) past.removeLast();
    }

    /** The newest first, with what the loot is worth today. */
    final TextList past = new TextList() {
        @Override
        public List<String> phrases() {
            return saved.past.stream().map(session -> line(session, Trackers::price)).toList();
        }

        @Override
        public boolean canAdd() {
            return false;
        }

        @Override
        public boolean add(String text) {
            return false;
        }

        @Override
        public void remove(String line) {
            int at = phrases().indexOf(line);
            // A price changed in between, and then it is not clear which one was meant.
            if (at < 0) return;
            saved.past.remove(at);
            save();
        }
    };

    /** What pays most per hour comes first. */
    List<String> compared(boolean total, ToDoubleFunction<String> price) {
        Map<Kind, Stats> all = total ? saved.total : saved.session;
        return all.entrySet().stream().filter(kind -> kind.getValue().active >= 60_000)
            .sorted(Comparator.comparingDouble(kind -> -kind.getValue().profit(price) / kind.getValue().active))
            .map(kind -> kind.getKey().label + "  " + kind.getValue().hourly(kind.getValue().profit(price)) + ", " + signed(kind.getValue().profit(price)) + " in " + SkillXp.time(kind.getValue().active / 3_600_000.0)).toList();
    }

    static String line(Past session, ToDoubleFunction<String> price) {
        Stats stats = session.stats;
        double profit = stats.profit(price);
        String hourly = stats.hourly(profit);
        return DAY.format(Instant.ofEpochMilli(session.ended).atZone(ZoneId.systemDefault())) + "  " + session.kind.label + " " + signed(profit) + (session.kind == Kind.MINING || stats.kills == 0 ? "" : ", " + "%,d ".formatted(stats.kills) + (session.kind == Kind.CACHES ? "opened" : session.kind.counted(stats.kills))) + (hourly.isEmpty() ? "" : ", " + SkillXp.time(stats.active / 3_600_000.0) + ", " + hourly);
    }

    List<String> log() {
        return log;
    }

    private void log(long now, String what) {
        log.add(now % 10_000_000 + " " + what);
        if (log.size() > LOG) log.removeFirst();
    }

    // What happens

    void chat(String message, String me, String boss, int discount, long now) {
        for (String line : Text.uncoloured(message).split("\\R")) line(line, me, boss, discount, now);
    }

    private void line(String raw, String me, String boss, int discount, long now) {
        String line = raw.strip();
        if (reading != null) {
            boolean listed = reading == Kind.DRAGONS ? line.startsWith("- ") : raw.startsWith("  ") && !line.matches("[✦☠].*|.*[.!?:].*");
            if (listed) {
                count(line.startsWith("- ") ? line.substring(2) : line, reading, Source.LISTED, now);
                return;
            }
            if (!line.isEmpty()) reading = null;
        }
        Matcher found;
        if (ChatAlerts.isLoot(line) || STAR_DROP.matcher(line).matches()) {
            String item = DropLog.item(line);
            count(item, STAR_DROP.matcher(line).matches() || Kind.ORION.drops(item(item)) ? Kind.ORION : null, Source.ANNOUNCED, now);
        } else if ((found = STAR.matcher(line)).matches()) {
            killed(Kind.ORION, 1, now);
            for (int i = 1; i <= 2; i++) if (found.group(i) != null) count(found.group(i), Kind.ORION, Source.LISTED, now);
        } else if ((found = STAR_BONUS.matcher(line)).matches()) {
            count(found.group(1), Kind.ORION, Source.LISTED, now);
        } else if ((found = HOARD.matcher(line)).matches()) {
            // Not at the commas in a number.
            for (String part : found.group(1).split(", (?:and )?| and (?=\\d)")) count(part, Kind.ORION, Source.LISTED, now);
        } else if ((found = BONUS.matcher(line)).matches()) {
            count(found.group(1), null, Source.ANNOUNCED, now);
        } else if ((found = SURE.matcher(line)).matches()) {
            count(found.group(1), null, Source.LISTED, now);
        } else if ((found = QUEST.matcher(line)).matches() && found.group(2).startsWith("Wol")) {
            slayer = quest = Kind.SVEN;
            touch(Kind.SVEN, now);
        } else if ((found = QUEST.matcher(line)).matches()) {
            quest(found.group(2).equals("Zombies") ? Kind.REVENANT : Kind.VOIDGLOOM, tier(Text.whole(found.group(1)), 300, 2_600, 8_000, 12_000, 22_000), discount, now);
        } else if ((found = VOIDBOUND_QUEST.matcher(line)).matches()) {
            quest(Kind.VOIDBOUND, tier(Text.whole(found.group(1)), 1_000, 2_250, 4_500, 7_500, -1), discount, now);
        } else if (SPAWNING.matcher(line).matches()) {
            if (!boss.isEmpty()) slayer = Kind.slayer(boss);
            touch(slayer, now);
            // How much XP which tier takes is not known, but the boss itself tells its tier.
            if (slayer == Kind.SVEN && !boss.isEmpty()) fee(slayer, RngTargets.tier(boss), discount, now);
        } else if (SLAIN.matcher(line).matches()) {
            if (!boss.isEmpty()) slayer = Kind.slayer(boss);
            killed(slayer, 1, now);
        } else if ((found = DOWN.matcher(line)).matches()) {
            title = found.group(1) == null ? Kind.WARDENS : Kind.DRAGONS;
            golden = "GOLDEN".equals(found.group(1));
            titled = now;
        } else if ((found = DAMAGE.matcher(line)).matches()) {
            damage(found.group(1).matches(".*[1-9].*"), now);
        } else if ((found = EYE.matcher(line)).matches()) {
            placedEyes = true;
            paid(Kind.DRAGONS, item(found.group(1)), now);
        } else if ((found = GOOP.matcher(line)).matches()) {
            awake = now;
            if (found.group(1).equalsIgnoreCase(me)) paid(Kind.DISTURBED, "goop", now);
        } else if (line.contains("has woken something under the altar")) {
            awake = now;
        } else if (DISTURBED.matcher(line).matches()) {
            reading = Kind.DISTURBED;
            looting(Kind.DISTURBED, now);
        } else if (CACHE.matcher(line).matches()) {
            reading = Kind.CACHES;
            killed(Kind.CACHES, 1, now);
            // You could have sold it instead.
            paid(Kind.CACHES, "crypt cache", now);
        } else if ((found = TOP_THREE.matcher(line)).matches()) {
            if (told.contains(Kind.DISTURBED)) return;
            // On top of what it dropped, so the same item twice is no repeat.
            add(Kind.DISTURBED, "crypt cache", Text.whole(found.group(1)));
            add(Kind.DISTURBED, "rift goo", Text.whole(found.group(2)));
            add(Kind.DISTURBED, "gelatinous membrane", Text.whole(found.group(3)));
            log(now, "top three: " + line);
        } else if (isGolden(now) && line.equals(GOLDEN_LOOT)) {
            reading = Kind.DRAGONS;
        } else if (isGolden(now) && (found = OBTAINED.matcher(line)).matches() && found.group(1).equalsIgnoreCase(me)) {
            count(found.group(2), Kind.DRAGONS, Source.ANNOUNCED, now);
        } else if (MOVED.matcher(line).matches()) {
            fetched = now;
            sacks.clear();
            sacked.clear();
        }
    }

    /** What DragSim itself tells mods, see SackFeed. */
    void told(SackFeed.Told line, long now) {
        if (line.type().equals("status") && Market.text(line.data(), "bossDrops").equals("true")) told.addAll(EnumSet.of(Kind.DRAGONS, Kind.WARDENS, Kind.DISTURBED, Kind.ORION));
        int count = (int) Market.number(line.data(), "count");
        String item = item(Market.text(line.data(), "name"));
        if (!line.type().equals("drop") || count <= 0 || item.isEmpty()) return;
        Kind kind = Kind.of(Market.text(line.data(), "mob"));
        if (kind != null) told.add(kind);
        else kind = owner(item, now);
        // An ordinary Enderman has Null Ovoids too. Only goop does not say that it is from a Zealot.
        if (kind == null || Kind.of(Market.text(line.data(), "mob")) == null && told.contains(kind) && !item.equals("goop")) return;
        rare = !Market.text(line.data(), "drop").matches("(?:NONE)?");
        gained(item, count, kind, Source.DRAGSIM, now);
        rare = false;
    }

    /** On another server, or when you switched it off. */
    void toldNothing() {
        told.clear();
    }

    private static int tier(long xp, long first, long second, long third, long fourth, long alsoFourth) {
        return xp <= first ? 1 : xp <= second ? 2 : xp <= third ? 3 : xp <= fourth || xp == alsoFourth ? 4 : 5;
    }

    private void quest(Kind kind, int tier, int discount, long now) {
        slayer = kind;
        quest = kind;
        touch(kind, now);
        fee(kind, tier, discount, now);
    }

    private void fee(Kind kind, int tier, int discount, long now) {
        long fee = kind.fees.get(tier - 1) * (100L - discount) / 100;
        both(kind).forEach(stats -> stats.fees += fee);
        log(now, kind + " quest " + tier + " for " + fee);
    }

    /** Every boss tells your damage, so the line before says which one it was. */
    private void damage(boolean any, long now) {
        if (title != null && now - titled < TITLE) {
            // The Golden Dragon gives loot for eyes too.
            if (any || golden && placedEyes) killed(title, 1, now);
            else log(now, "no damage to " + title);
            if (title == Kind.DRAGONS) placedEyes = false;
        } else if (now - awake < FIGHT && any) {
            awake = now - FIGHT;
            killed(Kind.DISTURBED, 1, now);
        }
        title = null;
    }

    void killed(Kind kind, int kills, long now) {
        both(kind).forEach(stats -> stats.kills += kills);
        if (kind != Kind.ZEALOTS) log(now, "killed " + kind);
        looting(kind, now);
    }

    /** From now on its loot counts, and what was told a moment before. */
    private void looting(Kind kind, long now) {
        touch(kind, now);
        open.put(kind, now + (kind == Kind.DRAGONS && golden ? GOLDEN : kind.looting));
        List<Early> mine = early.stream().filter(drop -> now - drop.at < EARLY && (kind.drops(drop.item) || isNews(kind, drop.source))).toList();
        early.removeAll(mine);
        for (Early drop : mine) add(kind, drop.item, drop.count, drop.source, now);
    }

    private boolean isGolden(long now) {
        return golden && now <= open.getOrDefault(Kind.DRAGONS, now - 1);
    }

    private void paid(Kind kind, String item, long now) {
        touch(kind, now);
        both(kind).forEach(stats -> stats.costs.merge(item, 1L, Long::sum));
        log(now, "paid " + item);
    }

    /** "2x Null Ovoid", "Null Ovoid x2" or "3 Rift Goo". The kind is null when the line does not say whose it is. */
    private void count(String text, Kind kind, Source source, long now) {
        // Some mods write how often a message came behind it.
        Matcher parts = COUNTED.matcher(text.strip().replaceFirst(" \\(x\\d+\\)$", ""));
        if (!parts.matches() || text.startsWith("RNG METER")) return;
        String count = parts.group(1) == null ? parts.group(3) : parts.group(1);
        String item = item(parts.group(2));
        if (!item.isEmpty()) gained(item, count == null ? 1 : (int) Text.whole(count), kind, source, now);
    }

    void pickedUp(String name, int count, long now) {
        if (now - fetched < EARLY) return;
        String item = item(name);
        // Chat does not always tell how rare a pet is, so that waits until it is counted.
        String pet = name.startsWith("[Lvl ") ? species(item) : item;
        if (!pet.equals(item)) rarities.put(pet, item);
        gained(pet, count, null, Source.INVENTORY, now);
    }

    private void gained(String item, int count, Kind known, Source source, long now) {
        Seen told = seen.get(item);
        // It lands in your inventory after chat told whose it is.
        boolean lands = source == Source.INVENTORY && told != null && now - told.at <= SAME && told.inSack() > 0;
        Kind kind = known != null ? known : lands ? told.kind : owner(item, now);
        if (kind == null && now <= open.getOrDefault(Kind.SVEN, now - 1) && isNews(Kind.SVEN, source)) kind = Kind.SVEN;
        if (kind != null) {
            add(kind, item, count, source, now);
            return;
        }
        early.removeIf(drop -> now - drop.at >= EARLY);
        early.add(new Early(item, count, source, now));
        if (source != Source.INVENTORY) log(now, "nobody's yet: " + count + " " + item);
    }

    /** DragSim's site does not have all that Sven drops, so what chat tells then is taken for his when nobody else has it. */
    private static boolean isNews(Kind kind, Source source) {
        return kind == Kind.SVEN && source != Source.INVENTORY;
    }

    private Kind owner(String item, long now) {
        for (Kind kind : Kind.values()) if (now <= open.getOrDefault(kind, now - 1) && kind.drops(item)) return kind;
        return isMined(item) ? Kind.MINING : null;
    }

    private boolean isMined(String item) {
        return Kind.MINING.drops(item) || moreMining.get().stream().anyMatch(more -> item(more).equals(item));
    }

    private void add(Kind kind, String item, int count, Source source, long now) {
        Seen drop = seen.get(item);
        if (drop == null || now - drop.at > (kind == Kind.DRAGONS && isGolden(now) ? GOLDEN : SAME)) seen.put(item, drop = new Seen());
        if (source == Source.INVENTORY && told.contains(kind)) {
            count = (int) Math.min(count, drop.inSack());
            if (count == 0) return;
        }
        long before = drop.most();
        long sack = drop.inSack();
        drop.kind = kind;
        drop.counts[source.ordinal()] += count;
        drop.at = now;
        sacked.merge(item, drop.inSack() - sack, Long::sum);
        touch(kind, now);
        if (drop.most() > before) {
            // Before it is counted, because that is when the next wait begins.
            if ((source == Source.ANNOUNCED || rare) && kind != Kind.MINING && kind != Kind.CACHES) waited(kind, item, stats(kind, true));
            add(kind, item, drop.most() - before);
        }
        String pet = source == Source.INVENTORY ? rarities.remove(item) : null;
        int landed = count;
        if (pet != null) both(kind).forEach(stats -> rename(stats, item, pet, landed));
        if (kind != Kind.MINING) log(now, kind + " " + source + " " + count + " " + item + (drop.most() > before ? "" : ", known"));
    }

    private static void rename(Stats stats, String pet, String rare, long count) {
        long left = stats.drops.getOrDefault(pet, 0L) - count;
        if (left < 0) return;
        if (left == 0) stats.drops.remove(pet);
        else stats.drops.put(pet, left);
        stats.drops.merge(rare, count, Long::sum);
        stats.dropped.put(rare, stats.kills);
    }

    /** "Null Ovoid after 214 kills", for all time. */
    private void waited(Kind kind, String item, Stats total) {
        boolean first = !total.dropped.containsKey(item);
        int kills = first ? total.kills : total.since(item);
        if (kills > 0) waited += (waited.isEmpty() ? "" : "\n") + Catalog.words(item) + (first ? ", your first, after " : " after ") + "%,d ".formatted(kills) + kind.counted(kills);
    }

    /** How long the rare drops just now took, once. Empty without one. */
    String waited() {
        String text = waited;
        waited = "";
        return text;
    }

    private void add(Kind kind, String item, long count) {
        both(kind).forEach(stats -> {
            // One from before that was counted has no beginning.
            if (stats.dropped.containsKey(item) || !stats.drops.containsKey(item)) stats.longest.merge(item, stats.dropped.containsKey(item) ? stats.since(item) : stats.kills, Math::max);
            stats.drops.merge(item, count, Long::sum);
            stats.dropped.put(item, stats.kills);
        });
        changed = true;
    }

    /** What you see when you open a sack. More than the last time is loot that no message told about. */
    void sack(String name, long count, long now) {
        String item = item(name);
        Reading before = sacks.put(item, new Reading(count, now));
        long told = sacked.getOrDefault(item, 0L);
        sacked.remove(item);
        // While it stays open, you put things in yourself.
        if (before == null || now - before.at < EARLY) return;
        long more = count - before.count - Math.max(0, told);
        Kind kind = Stream.of(Kind.values()).filter(each -> each != Kind.MINING && each.drops(item) && last.getOrDefault(each, before.at - 1) >= before.at).max(Comparator.comparing(last::get)).orElse(isMined(item) ? Kind.MINING : null);
        if (more <= 0 || kind == null || this.told.contains(kind)) return;
        add(kind, item, more);
        log(now, kind + " sack " + more + " " + item);
    }

    /** Adds the time since the last thing, unless that was a break. */
    void touch(Kind kind, long now) {
        Long before = last.put(kind, now);
        if (before != null && now - before < BREAK) both(kind).forEach(stats -> stats.active += now - before);
        changed = true;
    }

    // What you see

    /** What you did last, or null. */
    Kind current(long now) {
        return current(quest, now, Long.MAX_VALUE);
    }

    /** During a slayer quest that is the slayer, whatever else you kill for it. */
    Kind current(Kind quest, long now, long quiet) {
        if (quest != null && now - last.getOrDefault(quest, now - quiet) < quiet) return quest;
        return last.entrySet().stream().filter(kind -> now - kind.getValue() < quiet).max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
    }

    /** For its tile. Empty while you do something else. */
    String text(Kind kind) {
        return texts.getOrDefault(kind, "");
    }

    void update(Minecraft mc, long now) {
        if (ticks++ % 10 != 0) return;
        leftOut = Widget.LEFT_OUT.phrases().stream().map(Trackers::item).collect(Collectors.toSet());
        String boss = SlayerTimer.name(Widget.INFO.sidebar());
        quest = boss.isEmpty() ? null : Kind.slayer(boss);
        // Blocks can go straight into sacks, and then only this says that you mine.
        if (SkillXp.actionBar(mc).contains(" Mining (")) touch(Kind.MINING, now);
        if (changed && now - savedAt >= SAVE_EVERY) {
            savedAt = now;
            save();
        }
        for (Kind kind : Kind.values()) {
            boolean always = Eclipse.CONFIG.get(kind.key() + ".when", WHEN.getFirst()).equals(WHEN.getLast());
            boolean shows = kind.shown() && (always || isActive(kind, now, (long) (Settings.number(kind.key() + ".quiet", 5) * 60_000)));
            texts.put(kind, shows ? TrackerGoal.text(kind, stats(kind, false), Trackers::price) + text(kind, kind.isTotal(), Trackers::price, TrackerLook.of(kind)) : "");
        }
    }

    /** Whether you did it lately, and it brought or cost anything in this session. */
    boolean isActive(Kind kind, long now, long quiet) {
        return last.containsKey(kind) && now - last.get(kind) < quiet && !stats(kind, false).isEmpty();
    }

    String text(Kind kind, boolean total, ToDoubleFunction<String> price, TrackerLook look) {
        return look.text(kind, stats(kind, total), total, price, Widget.CATALOG::title);
    }

    static String signed(double coins) {
        return (coins < 0 ? "-" : "+") + Market.coins(Math.abs(coins));
    }

    // The file

    // shortcut: closing the game can lose the last five seconds, save on the way out when live code can hear that
    private void save() {
        changed = false;
        if (file == null) return;
        Disk.write(file, GSON.toJson(saved));
    }

    static Saved load(Path file, long start) {
        try {
            if (file != null && Files.exists(file)) return parse(Files.readString(file), start, Files.getLastModifiedTime(file).toMillis());
        } catch (IOException | JsonParseException e) {
            Eclipse.LOG.error("Could not read the profit trackers, the old file is kept as .broken", e);
            Disk.putAside(file);
        }
        return new Saved(start, new HashMap<>(), new HashMap<>(), new ArrayList<>());
    }

    static Saved parse(String json, long start, long written) {
        Saved before = GSON.fromJson(json, Saved.class);
        if (before == null || before.total == null || before.session == null || before.total.containsKey(null) || before.total.containsValue(null) || before.session.containsValue(null)) throw new JsonParseException("incomplete");
        // Files from before sessions were kept have no list of them.
        List<Past> past = before.past == null ? new ArrayList<>() : before.past.stream().filter(session -> session != null && session.kind != null && session.stats != null).collect(Collectors.toCollection(ArrayList::new));
        if (before.start != start) before.session.forEach((kind, stats) -> end(past, kind, stats, written));
        return new Saved(start, before.start == start ? new HashMap<>(before.session) : new HashMap<>(), new HashMap<>(before.total), past);
    }
}
