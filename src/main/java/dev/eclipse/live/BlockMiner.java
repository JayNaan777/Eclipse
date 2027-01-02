package dev.eclipse.live;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Click a block to mine it, and buy a crew that mines on its own while the game runs. Each layer you break through gives a
 * gem for the tools, starting over gives stars that make everything faster, and a rebirth trades those for souls and a
 * bigger factor. Gold veins sometimes hold a relic. Whoever looks closely hits the weak spot, and jobs and skills are for those who
 * do not only watch. A guardian stands on every 25th layer, and may leave an egg with a pet in it. Trials are new starts with a rule.
 */
final class BlockMiner extends MiniGame {
    private record Helper(String name, Item item, double cost, double perSecond) {}

    /** Bought with gems or souls. The next level costs its price once more. */
    private record Tool(String name, Item item, int price, int most, String about) {}

    /** So many percent on everything for each one you have, and how many of a hundred finds are one. */
    private record Relic(String name, Item item, int percent, int chance) {}

    /** What it does with each of its levels, and how many of a hundred eggs hold one. */
    private record Pet(String name, Item item, String about, int chance) {}

    /** A new start with a rule, and stars do not count in it. The layer it ends at, and how many more the next time. */
    private record Trial(String name, Item item, String rule, int layer, int more) {}

    /** You can use it from a layer on, and then again after so many seconds. */
    private record Power(String name, Item item, int seconds, int layer) {}

    /** What a job can ask for. The least of it, and how much more it can be. */
    private enum Work {
        CLICKS("Hit %d times", Items.IRON_PICKAXE, 100, 200), SPOTS("Hit %d weak spots", Items.AMETHYST_SHARD, 15, 30), VEINS("Catch %d gold veins", Items.RAW_GOLD, 2, 3), LAYERS("Break %d layers", Items.OBSIDIAN, 4, 8), HIRE("Hire %d times", Items.EMERALD, 15, 30), POWERS("Use %d skills", Items.TNT, 2, 4);

        final String label;
        final Item item;
        final int least;
        final int more;

        Work(String label, Item item, int least, int more) {
            this.label = label;
            this.item = item;
            this.least = least;
            this.more = more;
        }
    }

    /** One with a hint is a secret until you did it. */
    private record Goal(String name, Item item, double target, ToDoubleFunction<BlockMiner> now, String hint) {
        Goal(String name, Item item, double target, ToDoubleFunction<BlockMiner> now) {
            this(name, item, target, now, null);
        }

        Goal(String name, Item item, String hint, Predicate<BlockMiner> done) {
            this(name, item, 1, game -> done.test(game) ? 1 : 0, hint);
        }
    }

    private record Row(Item item, String name, String under, String right, String rightUnder, boolean can, boolean done, Runnable action) {}

    /** A number that flies up from the block, so far beside it. */
    private record Pop(long born, int x, String text, boolean crit) {}

    private enum Page {
        CREW("Crew", Items.IRON_PICKAXE), TOOLS("Tools", Items.ENCHANTED_BOOK), GOALS("Goals", Items.WRITABLE_BOOK), JOBS("Jobs", Items.PAPER), RELICS("Relics", Items.CHEST), STARS("Stars", Items.NETHER_STAR), REBIRTH("Perks", Items.TOTEM_OF_UNDYING), PETS("Pets", Items.BONE), TRIALS("Trials", Items.TRIAL_KEY);

        final String label;
        final Item icon;

        Page(String label, Item icon) {
            this.label = label;
            this.icon = icon;
        }
    }

    private static final List<Helper> HELPERS = List.of(new Helper("Pickaxe", Items.IRON_PICKAXE, 50, 0), new Helper("Endermite", Items.ENDERMITE_SPAWN_EGG, 15, 0.2), new Helper("Miner", Items.EMERALD, 100, 1), new Helper("Enderman", Items.ENDER_PEARL, 1100, 8),
        new Helper("Guardian", Items.IRON_BLOCK, 12_000, 47), new Helper("TNT cart", Items.TNT_MINECART, 130_000, 260), new Helper("Shulker", Items.SHULKER_SHELL, 1.4e6, 1400), new Helper("Dragon", Items.DRAGON_HEAD, 20e6, 7800),
        new Helper("Voidling", Items.ENDER_EYE, 330e6, 44_000), new Helper("Warden", Items.SCULK_SHRIEKER, 5.1e9, 260_000), new Helper("Devourer", Items.MAGMA_CREAM, 75e9, 1.6e6), new Helper("Crystal", Items.END_CRYSTAL, 1e12, 10e6),
        new Helper("Creeper", Items.CREEPER_HEAD, 14e12, 65e6), new Helper("Bone lord", Items.WITHER_SKELETON_SKULL, 180e12, 430e6), new Helper("Rift slime", Items.SLIME_BLOCK, 2.4e15, 2.9e9), new Helper("Void golem", Items.NETHERITE_BLOCK, 32e15, 20e9),
        new Helper("Wither", Items.WITHER_ROSE, 430e15, 140e9), new Helper("Ender king", Items.END_PORTAL_FRAME, 6e18, 1e12), new Helper("Titan", Items.ECHO_SHARD, 85e18, 7.5e12), new Helper("Star dragon", Items.DRAGON_EGG, 1.2e21, 56e12));
    private static final int FORTUNE = 0;
    private static final int BLAST = 1;
    private static final int SWING = 2;
    private static final int NOSE = 3;
    private static final int RUSH = 4;
    private static final int NIGHT = 5;
    private static final int DRILL = 6;
    private static final int HANDS = 7;
    private static final int RICH = 8;
    private static final int CHEST = 9;
    private static final int ECHO = 10;
    private static final int MAP = 11;
    private static final int HOURS = 12;
    /** As good as it gets. Each one in a row adds a tenth. */
    private static final int COMBO = 25;
    private static final List<Tool> TOOLS = List.of(new Tool("Fortune", Items.LAPIS_LAZULI, 1, 10, "+2% crits"), new Tool("Blast", Items.GUNPOWDER, 1, 10, "crits +1x"), new Tool("Auto swing", Items.CLOCK, 1, 10, "+1 click/s"),
        new Tool("Gold veins", Items.RAW_GOLD, 2, 5, "sooner"), new Tool("Long rush", Items.SUGAR, 2, 5, "rush +5s"), new Tool("Night shift", Items.RED_BED, 1, 8, "+1h asleep"),
        new Tool("Drills", Items.PISTON, 3, 10, "crew +20%"), new Tool("Heavy hands", Items.MACE, 3, 10, "clicks +50%"), new Tool("Rich veins", Items.GOLD_BLOCK, 4, 5, "veins +50%"), new Tool("Deep chests", Items.ENDER_CHEST, 5, 5, "+5 gems in tens"),
        new Tool("Echo", Items.BELL, 8, 5, "crits +1s of crew"), new Tool("Star map", Items.MAP, 10, 10, "+5% stars"),
        new Tool("Hourglass", Items.RECOVERY_COMPASS, 6, 10, "skills -6% wait"));
    static final int FOREMAN = 0;
    private static final int BARGAIN = 1;
    static final int FRIENDS = 2;
    private static final int SHINE = 3;
    private static final int SENSE = 4;
    private static final int LUCK = 5;
    private static final int SLEEP = 6;
    private static final int FURY = 7;
    static final int TOOLBOX = 8;
    /** Bought with souls. */
    private static final List<Tool> PERKS = List.of(new Tool("Foreman", Items.VILLAGER_SPAWN_EGG, 1, 1, "hires by himself"), new Tool("Bargain", Items.PAPER, 1, 10, "crew costs -5%"), new Tool("Old friends", Items.LEAD, 1, 5, "start with 10"),
        new Tool("Star shine", Items.GLOWSTONE_DUST, 1, 10, "stars +2%"), new Tool("Gem sense", Items.EMERALD, 2, 5, "+1 gem a layer"), new Tool("Relic luck", Items.RABBIT_FOOT, 2, 5, "+8% relics"), new Tool("Deep sleep", Items.PHANTOM_MEMBRANE, 1, 5, "asleep +10%"),
        new Tool("Fury", Items.BLAZE_POWDER, 2, 5, "rush +3x"), new Tool("Toolbox", Items.BUNDLE, 4, 1, "tools, gems stay"));
    private static final List<Relic> RELICS = List.of(new Relic("Old coin", Items.GOLD_NUGGET, 2, 15), new Relic("Fossil", Items.BONE, 2, 15), new Relic("Odd fruit", Items.CHORUS_FRUIT, 2, 15), new Relic("Lost pearl", Items.ENDER_PEARL, 2, 15),
        new Relic("Broken clock", Items.CLOCK, 5, 7), new Relic("Silent horn", Items.GOAT_HORN, 5, 7), new Relic("Sea heart", Items.HEART_OF_THE_SEA, 5, 7), new Relic("Black rose", Items.WITHER_ROSE, 5, 7),
        new Relic("Warden's echo", Items.ECHO_SHARD, 15, 3), new Relic("Heavy core", Items.HEAVY_CORE, 15, 3), new Relic("Elytra", Items.ELYTRA, 15, 3), new Relic("Dragon egg", Items.DRAGON_EGG, 50, 3));
    /** What only happens once in a while. The secret for it is given in the next tick. */
    private enum Deed { SLIPPED, FAST, OVERKILL, IGNORED, POKED, IMPATIENT, SLEPT, ROBBED }

    private static final int ANSWER = 42;
    /** Their place here is saved, so new ones go to the end. shortcut: no more than 53, because they are read as a double. */
    static final List<Goal> GOALS = List.of(new Goal("100 clicks", Items.WOODEN_PICKAXE, 100, game -> game.clicks), new Goal("1k clicks", Items.STONE_PICKAXE, 1000, game -> game.clicks), new Goal("10k clicks", Items.NETHERITE_PICKAXE, 10_000, game -> game.clicks),
        new Goal("Crew of 50", Items.LEATHER_HELMET, 50, BlockMiner::crew), new Goal("Crew of 200", Items.IRON_HELMET, 200, BlockMiner::crew), new Goal("Crew of 500", Items.DIAMOND_HELMET, 500, BlockMiner::crew),
        new Goal("1 gold vein", Items.GOLD_NUGGET, 1, game -> game.golds), new Goal("10 gold veins", Items.GOLD_INGOT, 10, game -> game.golds), new Goal("50 gold veins", Items.GOLD_BLOCK, 50, game -> game.golds),
        new Goal("Layer 25", Items.OBSIDIAN, 25, game -> game.depth), new Goal("Layer 50", Items.CRYING_OBSIDIAN, 50, game -> game.depth), new Goal("10 stars", Items.NETHER_STAR, 10, game -> game.stars),
        new Goal("100k clicks", Items.MACE, 100_000, game -> game.clicks), new Goal("Crew of 1k", Items.NETHERITE_HELMET, 1000, BlockMiner::crew), new Goal("Crew of 2.5k", Items.DRAGON_HEAD, 2500, BlockMiner::crew), new Goal("200 gold veins", Items.GOLDEN_APPLE, 200, game -> game.golds),
        new Goal("Layer 75", Items.GLOWSTONE, 75, game -> game.depth), new Goal("Layer 100", Items.NETHERITE_BLOCK, 100, game -> game.depth), new Goal("Layer 125", Items.BEDROCK, 125, game -> game.depth), new Goal("1k stars", Items.BEACON, 1000, game -> game.stars),
        new Goal("1 rebirth", Items.TOTEM_OF_UNDYING, 1, game -> game.rebirths), new Goal("5 rebirths", Items.EGG, 5, game -> game.rebirths), new Goal("10 rebirths", Items.TURTLE_EGG, 10, game -> game.rebirths),
        new Goal("Every relic", Items.CHEST, 12, game -> Arrays.stream(game.relics).filter(count -> count > 0).count()),
        new Goal("200 weak spots", Items.AMETHYST_SHARD, 200, game -> game.spots), new Goal("Combo of 25", Items.AMETHYST_CLUSTER, COMBO, game -> game.combo), new Goal("10 jobs", Items.PAPER, 10, game -> game.worked), new Goal("50 jobs", Items.WRITTEN_BOOK, 50, game -> game.worked),
        new Goal("250k clicks", Items.DIAMOND_PICKAXE, 250_000, game -> game.clicks), new Goal("500 gold veins", Items.GOLDEN_CARROT, 500, game -> game.golds), new Goal("Layer 150", Items.REINFORCED_DEEPSLATE, 150, game -> game.depth), new Goal("10k stars", Items.END_CRYSTAL, 10_000, game -> game.stars),
        new Goal("20 rebirths", Items.DRAGON_EGG, 20, game -> game.rebirths), new Goal("2k weak spots", Items.SPYGLASS, 2000, game -> game.spots), new Goal("200 jobs", Items.LECTERN, 200, game -> game.worked), new Goal("Every tool full", Items.ENCHANTED_BOOK, TOOLS.stream().mapToInt(Tool::most).sum(), game -> Arrays.stream(game.tools).sum()),
        new Goal("10 thieves", Items.LEAD, 10, game -> game.thieves), new Goal("50 thieves", Items.IRON_BARS, 50, game -> game.thieves),
        new Goal("Butterfingers", Items.SLIME_BALL, "So close!", game -> game.did.contains(Deed.SLIPPED)), new Goal("Fast hands", Items.RABBIT_FOOT, "Ten in a second", game -> game.did.contains(Deed.FAST)),
        new Goal("Hands off", Items.LEATHER, "Do nothing", game -> game.drawn - game.watched >= 300_000), new Goal("Overkill", Items.TNT, "All at once", game -> game.did.contains(Deed.OVERKILL)),
        new Goal("Night owl", Items.PHANTOM_MEMBRANE, "At 3 in the night", game -> game.looks() && LocalTime.now().getHour() == 3), new Goal("Not for gold", Items.DEAD_BUSH, "Too lazy for gold", game -> game.did.contains(Deed.IGNORED)),
        new Goal("Five of a kind", Items.BUNDLE, "The same again", game -> Arrays.stream(game.relics).anyMatch(count -> count >= 5)), new Goal("Curious", Items.FEATHER, "Poke its name", game -> game.did.contains(Deed.POKED)),
        new Goal("The answer", Items.TROPICAL_FISH, "Exactly " + ANSWER, game -> Arrays.stream(game.bought).anyMatch(count -> count == ANSWER)), new Goal("Miser", Items.EMERALD_BLOCK, "Spend no gems", game -> game.gems >= 500),
        new Goal("Impatient", Items.CLOCK, "Just one star", game -> game.did.contains(Deed.IMPATIENT)), new Goal("Beauty sleep", Items.RED_BED, "Sleep for 8 hours", game -> game.did.contains(Deed.SLEPT)), new Goal("Good heart", Items.POPPY, "Let them steal", game -> game.did.contains(Deed.ROBBED)),
        new Goal("5 guardians", Items.SHIELD, 5, game -> game.guards), new Goal("Every pet", Items.LEAD, 8, game -> Arrays.stream(game.pets).filter(level -> level > 0).count()));
    private static final long SECRETS = IntStream.range(0, GOALS.size()).filter(i -> GOALS.get(i).hint != null).mapToLong(i -> 1L << i).reduce(0, (a, b) -> a | b);
    private static final int BLASTS = 0;
    private static final int FRENZY = 1;
    private static final int DOWSE = 2;
    private static final List<Power> POWERS = List.of(new Power("Blast", Items.TNT, 90, 10), new Power("Frenzy", Items.BLAZE_POWDER, 120, 15), new Power("Dowsing rod", Items.LIGHTNING_ROD, 240, 20));
    private static final int SLIME = 0;
    private static final int EMBER = 1;
    private static final int GOLEM = 2;
    private static final int FUSE = 3;
    private static final int SHELL = 4;
    static final int BONES = 5;
    private static final int GLOOM = 6;
    static final int WYRM = 7;
    static final List<Pet> PETS = List.of(new Pet("Little slime", Items.SLIME_BALL, "clicks +5%", 18), new Pet("Ember", Items.MAGMA_CREAM, "+1% crits", 18), new Pet("Tiny golem", Items.IRON_INGOT, "crew +4%", 16), new Pet("Fuse", Items.CREEPER_HEAD, "skills -3% wait", 14),
        new Pet("Shell", Items.SHULKER_SHELL, "+3% relics", 12), new Pet("Bones", Items.WITHER_SKELETON_SKULL, "hits guards +10%", 10), new Pet("Gloom", Items.WITHER_ROSE, "weak spots +5%", 7), new Pet("Wyrmling", Items.DRAGON_HEAD, "all +3%", 5));
    private static final int PET_LEVELS = 10;
    static final int BARE = 0;
    static final int HANDS_OFF = 1;
    static final int FIRST_DAY = 2;
    static final int HARD = 3;
    static final int RACE = 4;
    static final List<Trial> TRIALS = List.of(new Trial("Bare hands", Items.WOODEN_PICKAXE, "No crew", 14, 3), new Trial("Hands off", Items.LEATHER, "No clicks", 20, 6), new Trial("First day", Items.COAL, "As you began", 24, 8),
        new Trial("Hard rock", Items.ANCIENT_DEBRIS, "All x10", 20, 8), new Trial("Race", Items.CLOCK, "15 min", 24, 7));
    private static final int TRIAL_LEVELS = 5;
    private static final int RACE_SECONDS = 900;
    static final int GUARDED = 25;
    private static final String[] GUARDIANS = {"Obsidian Golem", "Hole Warden", "Star Wither", "Lost King"};
    /** In seconds, for a crew that fights alone. */
    private static final double GUARD_LASTS = 300;
    private static final long BLOW_EVERY = 6000;
    private static final long BLOW_TAKES = 1800;
    private static final int JOBS = 3;
    private static final int ROW = 21;
    private static final long COMBO_STAYS = 3000;
    private static final long FRENZY_TIME = 10_000;
    private static final double FRENZY_TIMES = 5;
    private static final int MOST = 5000;
    /** Far more than anybody gets to, and still a number. */
    private static final int REBIRTHS = 100;
    private static final double TOP = 1e200;
    private static final double RUSH_TIMES = 7;
    private static final double REBIRTH_GROWS = 3;
    /** How much dearer and harder everything is after each rebirth, which makes you only three times as fast. */
    private static final double HARDER = 4;
    /** How many the foreman hires at most in a tick. */
    private static final int HIRES = 100;
    private static final double STARS_COUNT = 100;
    private static final long GOLD_STAYS = 12_000;
    private static final long THIEF_STAYS = 12_000;
    /** So often a thief has to be hit. */
    private static final int THIEF_HITS = 8;
    private static final long POP = 900;
    private static final long HOUR = 3_600_000;
    /** 0 stands for as many as you can pay. */
    private static final int[] AMOUNTS = {1, 10, 100, 0};

    private final Random random = new Random();
    double blocks;
    /** Mined in all games together, and since the last new start. */
    private double all;
    double run;
    int depth;
    double gems;
    double stars;
    int rebirths;
    double souls;
    private double clicks;
    private double golds;
    private double spots;
    /** How many jobs are done, and the ones that wait: what, how much of it, and how much is done. */
    private double worked;
    final int[][] jobs = new int[JOBS][];
    /** One bit for each goal. */
    long goals;
    private double thieves;
    final int[] bought = new int[HELPERS.size()];
    final int[] tools = new int[TOOLS.size()];
    final int[] perks = new int[PERKS.size()];
    final int[] relics = new int[RELICS.size()];
    /** The level of each pet, which of them is with you or -1, and how many guardians fell in all. */
    final int[] pets = new int[PETS.size()];
    int pet = -1;
    double guards;
    /** How many guardians fell since the last new start, and what the one that stands there has left. */
    int beaten;
    double guardLife = guardFull();
    /** When the next blow lands. 0 while nobody looks. */
    private long blow;
    private float blowX;
    private float blowY;
    private long guardHit = -10_000;
    /** How often each trial is done, the one that runs or -1, and its seconds. */
    final int[] trials = new int[TRIALS.size()];
    int trial = -1;
    private double raced;
    private int asked = -1;

    private Page page = Page.CREW;
    private int sheet;
    int amount;
    private boolean sure;
    private long clicked;
    private long last;
    private long rushEnds;
    int combo;
    private long comboAt;
    /** Where the block is weak right now, and since when. */
    private float[] weak = {0, 1.24f, 0};
    private long weakSince;
    /** When each skill is there again. Only for as long as the game runs. */
    final long[] ready = new long[POWERS.size()];
    private long frenzyEnds;
    private long blasted = -10_000;
    private Pad pad;
    private long goldDue;
    private long goldFrom;
    private float goldTurn;
    private int missed;
    private final Set<Deed> did = EnumSet.noneOf(Deed.class);
    /** The last hits, one after the other in a ring. */
    private final long[] hits = new long[10];
    /** When somebody last saw the game, and since when they only watch. */
    private long drawn = -10_000;
    private long watched = -10_000;
    private int pokes;
    private long thiefDue;
    private long thiefFrom;
    private float thiefTurn;
    private int thiefLeft;
    private int robbed;
    private int broke;
    private long brokeAt;
    private boolean crit;
    private final MinerScene scene = new MinerScene();
    private final Diorama picture = new Diorama();
    /** How wide the picture is, beside the lists. */
    private int view;
    private String told = "";
    private long toldAt;
    private final List<Pop> pops = new ArrayList<>();

    BlockMiner() {
        super("Block Miner", Items.DIAMOND_PICKAXE, 0x6A3FA8);
        for (int i = 0; i < JOBS; i++) job(i);
    }

    @Override
    void load(Properties saved) {
        load(saved, System.currentTimeMillis());
    }

    void load(Properties saved, long clock) {
        blocks = Math.min(TOP, number(saved, "miner.blocks", 0));
        all = Math.max(blocks, number(saved, "miner.all", 0));
        // Before there were layers, everything was one run. Its layers give their gems now.
        run = number(saved, "miner.run", all);
        depth = (int) Math.min(MOST, number(saved, "miner.depth", 0));
        gems = number(saved, "miner.gems", 0);
        stars = number(saved, "miner.stars", 0);
        rebirths = (int) Math.min(REBIRTHS, number(saved, "miner.rebirths", 0));
        souls = number(saved, "miner.souls", 0);
        clicks = number(saved, "miner.clicks", 0);
        golds = number(saved, "miner.golds", 0);
        goals = (long) number(saved, "miner.goals", 0);
        thieves = number(saved, "miner.thieves", 0);
        spots = number(saved, "miner.spots", 0);
        worked = number(saved, "miner.worked", 0);
        for (int i = 0; i < JOBS; i++) {
            String job = saved.getProperty("miner.job" + i, "");
            if (!job.matches("[0-" + (Work.values().length - 1) + "]:\\d{1,4}:\\d{1,4}")) continue;
            jobs[i] = Arrays.stream(job.split(":")).mapToInt(Integer::parseInt).toArray();
        }
        for (int i = 0; i < bought.length; i++) bought[i] = (int) Math.min(MOST, number(saved, "miner.helper" + i, 0));
        for (int i = 0; i < tools.length; i++) tools[i] = (int) Math.min(TOOLS.get(i).most, number(saved, "miner.tool" + i, 0));
        for (int i = 0; i < perks.length; i++) perks[i] = (int) Math.min(PERKS.get(i).most, number(saved, "miner.perk" + i, 0));
        for (int i = 0; i < relics.length; i++) relics[i] = (int) Math.min(MOST, number(saved, "miner.relic" + i, 0));
        for (int i = 0; i < pets.length; i++) pets[i] = (int) Math.min(PET_LEVELS, number(saved, "miner.pet" + i, 0));
        for (int i = 0; i < trials.length; i++) trials[i] = (int) Math.min(TRIAL_LEVELS, number(saved, "miner.trial" + i, 0));
        pet = (int) Math.min(pets.length, number(saved, "miner.pet", 0)) - 1;
        trial = (int) Math.min(trials.length, number(saved, "miner.trial", 0)) - 1;
        raced = number(saved, "miner.raced", 0);
        guards = number(saved, "miner.guards", 0);
        beaten = (int) Math.min(MOST, number(saved, "miner.beaten", MOST));
        // A run from when the rock was softer. Its bar would stand still for hours.
        while (depth > 0 && run < through(depth)) depth--;
        if (beaten == MOST) {
            // From before there were guardians. They let you pass where you already are.
            mine(0);
            beaten = depth / GUARDED;
        }
        guardLife = guardFull();
        double away = Math.clamp(clock - number(saved, "miner.left", clock), 0, tools[NIGHT] * (double) HOUR);
        double slept = perSecond() * away / 1000 * (5 + perks[SLEEP]) / 10;
        if (slept >= 1) tell("Asleep +" + big(slept));
        if (away >= 8 * HOUR) did.add(Deed.SLEPT);
        mine(slept);
    }

    @Override
    void save(Properties saved) {
        save(saved, System.currentTimeMillis());
    }

    void save(Properties saved, long clock) {
        saved.setProperty("miner.blocks", Double.toString(blocks));
        saved.setProperty("miner.all", Double.toString(all));
        saved.setProperty("miner.run", Double.toString(run));
        saved.setProperty("miner.depth", Integer.toString(depth));
        saved.setProperty("miner.gems", Double.toString(gems));
        saved.setProperty("miner.stars", Double.toString(stars));
        saved.setProperty("miner.rebirths", Integer.toString(rebirths));
        saved.setProperty("miner.souls", Double.toString(souls));
        saved.setProperty("miner.clicks", Double.toString(clicks));
        saved.setProperty("miner.golds", Double.toString(golds));
        saved.setProperty("miner.goals", Long.toString(goals));
        saved.setProperty("miner.thieves", Double.toString(thieves));
        saved.setProperty("miner.spots", Double.toString(spots));
        saved.setProperty("miner.worked", Double.toString(worked));
        saved.setProperty("miner.pet", Integer.toString(pet + 1));
        saved.setProperty("miner.trial", Integer.toString(trial + 1));
        saved.setProperty("miner.raced", Double.toString(raced));
        saved.setProperty("miner.guards", Double.toString(guards));
        saved.setProperty("miner.beaten", Integer.toString(beaten));
        for (int i = 0; i < pets.length; i++) saved.setProperty("miner.pet" + i, Integer.toString(pets[i]));
        for (int i = 0; i < trials.length; i++) saved.setProperty("miner.trial" + i, Integer.toString(trials[i]));
        for (int i = 0; i < JOBS; i++) saved.setProperty("miner.job" + i, jobs[i][0] + ":" + jobs[i][1] + ":" + jobs[i][2]);
        // Only when it counts, or the file would change all the time.
        if (tools[NIGHT] > 0) saved.setProperty("miner.left", Long.toString(clock));
        for (int i = 0; i < bought.length; i++) saved.setProperty("miner.helper" + i, Integer.toString(bought[i]));
        for (int i = 0; i < tools.length; i++) saved.setProperty("miner.tool" + i, Integer.toString(tools[i]));
        for (int i = 0; i < perks.length; i++) saved.setProperty("miner.perk" + i, Integer.toString(perks[i]));
        for (int i = 0; i < relics.length; i++) saved.setProperty("miner.relic" + i, Integer.toString(relics[i]));
    }

    /** How often a helper has doubled: with 10, 25, 50 and every hundred of them. */
    static int doubled(int count) {
        return count < 10 ? 0 : count < 25 ? 1 : count < 50 ? 2 : 3 + count / 100;
    }

    private static int nextDouble(int count) {
        return count < 10 ? 10 : count < 25 ? 25 : count < 50 ? 50 : (count / 100 + 1) * 100;
    }

    private double crew() {
        double sum = 0;
        for (int i = 1; i < bought.length; i++) sum += bought[i];
        return sum;
    }

    /** What the crew does with its drills, without anything else on top. */
    private double plain() {
        double sum = 0;
        for (int i = 0; i < bought.length; i++) sum += bought[i] * HELPERS.get(i).perSecond * Math.pow(2, doubled(bought[i]));
        return sum * (1 + 0.2 * tools[DRILL]) * (1 + 0.04 * with(GOLEM));
    }

    /** What the relics add, in percent. */
    private int found() {
        int sum = 0;
        for (int i = 0; i < relics.length; i++) sum += relics[i] * RELICS.get(i).percent;
        return sum;
    }

    private int starPercent() {
        return 10 + 2 * perks[SHINE];
    }

    /** What the stars add, in percent. After the first hundred each one counts less, or every rebirth would be quicker than the one before. */
    private double starBoost() {
        return starPercent() * (stars <= STARS_COUNT ? stars : STARS_COUNT * Math.pow(stars / STARS_COUNT, 0.3));
    }

    /** How many secrets are among the saved goals. */
    static int secrets(double goals) {
        return Long.bitCount((long) goals & SECRETS);
    }

    private boolean looks() {
        return last - drawn < 1000;
    }

    private double rushTimes() {
        return RUSH_TIMES + 3 * perks[FURY];
    }

    /** Stars, goals, relics, rebirths and the rush of a gold vein. */
    private double boost() {
        return (1 + 0.03 * Arrays.stream(trials).sum()) * (1 + 0.03 * with(WYRM)) * (trial >= 0 ? 1 : 1 + starBoost() / 100) * (1 + 0.05 * Long.bitCount(goals & ~SECRETS) + 0.02 * secrets(goals)) * (1 + found() / 100d) * Math.pow(3, rebirths) * (last < rushEnds ? rushTimes() : 1);
    }

    /** A pickaxe also digs with a little of what the crew does. */
    double perClick() {
        return trial == HANDS_OFF ? 0 : (1 + 0.05 * with(SLIME)) * (1 + bought[0] * (1 + plain() * 0.02)) * (1 + 0.5 * tools[HANDS]) * boost();
    }

    double perSecond() {
        return plain() * boost() + tools[SWING] * perClick();
    }

    /** What so many more cost together. Better pickaxes help every click, so they get dear faster. */
    double cost(int helper, int count) {
        double grows = helper == 0 ? 1.5 : 1.15;
        double one = HELPERS.get(helper).cost * tough() * Math.pow(grows, bought[helper]) * Math.pow(0.95, perks[BARGAIN]);
        return Math.ceil(count == 1 ? one : one * (Math.pow(grows, count) - 1) / (grows - 1));
    }

    /** How many one click buys, at least one so that there is a price to show. */
    int count(int helper) {
        int room = Math.max(1, MOST - bought[helper]);
        if (AMOUNTS[amount] > 0) return Math.min(room, AMOUNTS[amount]);
        double grows = helper == 0 ? 1.5 : 1.15;
        int count = (int) Math.clamp(Math.log(blocks * (grows - 1) / cost(helper, 1) + 1) / Math.log(grows), 1, room);
        while (count > 1 && cost(helper, count) > blocks) count--;
        return count;
    }

    boolean buy(int helper) {
        int count = count(helper);
        if (!buy(helper, count)) return false;
        work(Work.HIRE, count);
        return true;
    }

    private boolean buy(int helper, int count) {
        double cost = cost(helper, count);
        if (blocks < cost || bought[helper] >= MOST || barred(helper)) return false;
        int before = doubled(bought[helper]);
        blocks -= cost;
        bought[helper] += count;
        if (helper > 0 && doubled(bought[helper]) > before) tell(HELPERS.get(helper).name + " x2!");
        return true;
    }

    /** The foreman hires as many as he can pay, whoever brings the most for its price first. */
    private void hire() {
        for (int n = 0; n < HIRES; n++) {
            int best = -1;
            double most = 0;
            // What a better pickaxe adds to some clicks a second.
            double dug = 0.1 * (1 + plain());
            for (int i = 0; i < bought.length; i++) {
                double cost = cost(i, 1);
                if (bought[i] >= MOST || cost > blocks || barred(i)) continue;
                double brings = (i == 0 ? dug : HELPERS.get(i).perSecond * Math.pow(2, doubled(bought[i]))) / cost;
                if (brings <= most) continue;
                most = brings;
                best = i;
            }
            if (best < 0) return;
            blocks -= cost(best, 1);
            bought[best]++;
            work(Work.HIRE, 1);
        }
    }

    int toolCost(int tool) {
        return TOOLS.get(tool).price * (tools[tool] + 1) * (1 + rebirths);
    }

    boolean upgrade(int tool) {
        if (tools[tool] >= TOOLS.get(tool).most || gems < toolCost(tool)) return false;
        gems -= toolCost(tool);
        tools[tool]++;
        return true;
    }

    int perkCost(int perk) {
        return PERKS.get(perk).price * (perks[perk] + 1);
    }

    boolean learn(int perk) {
        if (perks[perk] >= PERKS.get(perk).most || souls < perkCost(perk)) return false;
        souls -= perkCost(perk);
        perks[perk]++;
        return true;
    }

    /** Every rebirth makes the rock harder and the crew dearer. */
    private double tough() {
        return Math.pow(HARDER, rebirths) * (trial == HARD ? 10 : 1);
    }

    /** How much has to be mined in this run to be through so many layers. */
    double through(int layers) {
        return layers == 0 ? 0 : 50 * Math.pow(1.6, layers) * tough();
    }

    void mine(double count) {
        blocks = Math.min(TOP, blocks + count);
        all = Math.min(TOP, all + count);
        run = Math.min(TOP, run + count);
        while (depth < MOST && run >= through(depth + 1) && !guarded()) {
            depth++;
            work(Work.LAYERS, 1);
            // A chest in every tenth layer.
            gems += perks[SENSE] + (depth % 10 == 0 ? 5 + 5 * tools[CHEST] : 1);
        }
    }

    /** The stars that a new start gives now, one more for much more every time. */
    double starsNow() {
        return Math.floor(Math.cbrt(run / 1e7 / tough()) * (1 + 0.05 * tools[MAP]) + 1e-9);
    }

    /** Everything from the start, but faster. Gems, tools and goals stay. */
    void startOver() {
        double more = starsNow();
        if (more < 1) return;
        if (more == 1) did.add(Deed.IMPATIENT);
        stars += more;
        clear();
        tell("+" + big(more) + (more == 1 ? " star" : " stars"));
    }

    private void clear() {
        blocks = run = 0;
        depth = beaten = 0;
        guardLife = guardFull();
        trial = -1;
        rushEnds = 0;
        Arrays.fill(bought, 0);
        for (int i = 1; i <= perks[FRIENDS]; i++) bought[i] = 10;
    }

    /** How many stars the next rebirth needs. */
    double rebirthStars() {
        return 100 * Math.pow(REBIRTH_GROWS, rebirths);
    }

    /** One more with every rebirth. */
    double soulsNow() {
        return stars < rebirthStars() || rebirths >= REBIRTHS ? 0 : 3 + rebirths;
    }

    /** Takes the stars too, and the gems and tools without their box. Goals, relics and perks stay. */
    void rebirth() {
        double more = soulsNow();
        if (more < 1) return;
        souls += more;
        rebirths++;
        stars = 0;
        if (perks[TOOLBOX] == 0) {
            gems = 0;
            Arrays.fill(tools, 0);
        }
        clear();
        tell("Reborn: +" + big(more) + " souls");
    }

    /** One relic, rare ones less often. The roll goes from 0 to 99. */
    void find(int roll) {
        int relic = 0;
        while (roll >= RELICS.get(relic).chance) roll -= RELICS.get(relic++).chance;
        relics[relic] = Math.min(MOST, relics[relic] + 1);
        tell(RELICS.get(relic).name + " +" + RELICS.get(relic).percent + "%");
    }

    // Guardians, pets and trials.

    /** The layer does not break while one stands there. What you mine still counts, so behind it you fall through what is done. */
    boolean guarded() {
        return depth % GUARDED == GUARDED - 1 && beaten <= depth / GUARDED;
    }

    private double guardFull() {
        return 100 + 25 * beaten;
    }

    private String guardian() {
        return (beaten >= GUARDIANS.length ? "Old " : "") + GUARDIANS[beaten % GUARDIANS.length];
    }

    /** A blow on the guardian. The roll is for its egg. */
    void strike(double much, int roll) {
        guardLife -= much;
        if (guardLife > 0) return;
        gems += 5;
        guards++;
        tell(guardian() + " fell: +5 gems");
        beaten++;
        guardLife = guardFull();
        blow = 0;
        // The first one always has an egg.
        if (roll < 30 || Arrays.stream(pets).sum() == 0) hatch(random.nextInt(100));
        if (pad != null && looks()) pad.play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.5f, 0.8f);
        mine(0);
    }

    /** The level of a pet, or 0 when it is not the one with you. */
    private int with(int which) {
        return pet == which ? pets[which] : 0;
    }

    /** One pet, or a level for it. The roll goes from 0 to 99. */
    void hatch(int roll) {
        int found = 0;
        while (roll >= PETS.get(found).chance) roll -= PETS.get(found++).chance;
        // Whatever cannot grow any more makes room for the next.
        for (int i = 0; i < pets.length && pets[found] >= PET_LEVELS; i++) found = (found + 1) % pets.length;
        if (pets[found] >= PET_LEVELS) return;
        pets[found]++;
        if (pet < 0) pet = found;
        tell(pets[found] == 1 ? "An egg: " + PETS.get(found).name + "!" : PETS.get(found).name + " is level " + pets[found]);
    }

    int eggCost() {
        return 30 + 10 * Arrays.stream(pets).sum();
    }

    boolean egg() {
        if (gems < eggCost() || Arrays.stream(pets).sum() >= PET_LEVELS * pets.length) return false;
        gems -= eggCost();
        hatch(random.nextInt(100));
        return true;
    }

    private boolean barred(int helper) {
        return trial == BARE && helper > 0;
    }

    int ends(int which) {
        return TRIALS.get(which).layer + TRIALS.get(which).more * trials[which];
    }

    /** A new start, with the stars of the last run. */
    boolean dare(int which) {
        if (stars + starsNow() + rebirths < 1 || trials[which] >= TRIAL_LEVELS) return false;
        if (starsNow() >= 1) startOver();
        else clear();
        trial = which;
        raced = 0;
        if (which == BARE) Arrays.fill(bought, 1, bought.length, 0);
        // Somebody has to begin.
        if (which == HANDS_OFF) bought[1] = 10;
        tell(TRIALS.get(which).name + ": go!");
        return true;
    }

    private void judge(double seconds) {
        if (trial < 0) return;
        raced += seconds;
        if (depth >= ends(trial)) {
            tell(TRIALS.get(trial).name + " done: +3%");
            trials[trial]++;
            trial = -1;
            if (pad != null && looks()) pad.play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.5f, 1);
        } else if (trial == RACE && raced > RACE_SECONDS) {
            tell("Too slow!");
            trial = -1;
        }
    }

    // Jobs and skills.

    /** A new one, unlike the others. */
    private void job(int slot) {
        int work;
        // The foreman hires without you.
        do work = random.nextInt(Work.values().length); while (taken(work, slot) || work == Work.HIRE.ordinal() && perks[FOREMAN] > 0);
        Work kind = Work.values()[work];
        jobs[slot] = new int[] {work, kind.least + random.nextInt(kind.more + 1), 0};
    }

    private boolean taken(int work, int but) {
        for (int i = 0; i < JOBS; i++) if (i != but && jobs[i] != null && jobs[i][0] == work) return true;
        return false;
    }

    private void work(Work what, int count) {
        for (int[] job : jobs) if (job[0] == what.ordinal()) job[2] = Math.min(job[1], job[2] + count);
    }

    /** More for whoever did many of them, and with each rebirth, which makes the tools dearer. */
    int pay() {
        return 4 + (int) Math.min(6, worked / 10) + rebirths;
    }

    boolean collect(int slot) {
        if (jobs[slot][2] < jobs[slot][1]) return false;
        gems += pay();
        tell("Job done: +" + pay() + " gems");
        worked++;
        job(slot);
        return true;
    }

    /** Once you were that deep you know how, also after a new start. */
    private boolean knows(int power) {
        return depth >= POWERS.get(power).layer || stars > 0 || rebirths > 0;
    }

    boolean use(int power) {
        if (!knows(power) || last < ready[power] || power == DOWSE && goldFrom != 0) return false;
        ready[power] = last + Math.round(POWERS.get(power).seconds * 1000 * (1 - 0.06 * tools[HOURS]) * (1 - 0.03 * with(FUSE)));
        work(Work.POWERS, 1);
        if (last < rushEnds && last < frenzyEnds && power == BLASTS) did.add(Deed.OVERKILL);
        switch (power) {
            case BLASTS -> {
                double got = Math.max(perClick() * 50, perSecond() * 90);
                mine(got);
                blasted = last;
                tell("Blast +" + big(got));
            }
            case FRENZY -> frenzyEnds = last + FRENZY_TIME;
            default -> goldDue = last;
        }
        if (pad != null) pad.play(power == BLASTS ? SoundEvents.GENERIC_EXPLODE.value() : power == FRENZY ? SoundEvents.BLAZE_SHOOT : SoundEvents.AMETHYST_BLOCK_CHIME, 0.4f, 1);
        return true;
    }

    @Override
    void key(int key) {
        int power = key - org.lwjgl.glfw.GLFW.GLFW_KEY_1;
        if (power >= 0 && power < POWERS.size()) use(power);
    }

    private void tell(String text) {
        told = text;
        toldAt = 0;
    }

    @Override
    void tick(long now) {
        // A pause of the computer is not time to mine.
        double seconds = last == 0 ? 0 : Math.min(now - last, 1000) / 1000d;
        last = now;
        mine(perSecond() * seconds);
        if (guarded() && crew() > 0) strike(seconds * guardFull() / GUARD_LASTS, random.nextInt(100));
        judge(seconds);
        if (perks[FOREMAN] > 0) hire();
        for (int i = 0; i < GOALS.size(); i++) {
            Goal goal = GOALS.get(i);
            if ((goals & 1L << i) != 0 || goal.now.applyAsDouble(this) < goal.target) continue;
            goals |= 1L << i;
            tell((goal.hint == null ? "Goal: " : "Secret found: ") + goal.name);
            if (goal.hint != null && pad != null && looks()) pad.play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.5f, 1);
        }
    }

    /** The weak spot is always a crit, and better with every one in a row. */
    void hit(Pad pad, long now, boolean spot) {
        clicked = watched = now;
        int at = (int) (clicks++ % hits.length);
        hits[at] = now;
        long first = hits[(at + 1) % hits.length];
        if (first != 0 && now - first < 1000) did.add(Deed.FAST);
        if (!spot && combo >= 20) did.add(Deed.SLIPPED);
        work(Work.CLICKS, 1);
        combo = spot ? Math.min(COMBO, combo + 1) : 0;
        if (spot) {
            spots++;
            work(Work.SPOTS, 1);
            comboAt = now;
            move(now);
        }
        crit = spot || random.nextInt(100) < 3 + 2 * tools[FORTUNE] + with(EMBER);
        double got = perClick() * (crit ? 5 + tools[BLAST] : 1) + (crit ? plain() * boost() * tools[ECHO] : 0);
        got *= trial == HANDS_OFF ? 0 : (1 + 0.1 * combo) * (now < frenzyEnds ? FRENZY_TIMES : 1) * (spot ? 1 + 0.05 * with(GLOOM) : 1);
        if (guarded()) {
            guardHit = now;
            strike((spot ? 2 : crit ? 1 : 0.5) * (1 + 0.1 * with(BONES)), random.nextInt(100));
        }
        mine(got);
        if (pad == null) return;
        if (pops.size() > 12) pops.removeFirst();
        pops.add(new Pop(now, random.nextInt(61) - 30, "+" + big(got), crit));
        pad.play(crit ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.STONE_HIT, 0.4f, 0.9f + 0.2f * random.nextFloat());
    }

    /** To another place on one of the three sides that you see. */
    private void move(long now) {
        weakSince = now;
        float a = 0.8f * random.nextFloat() - 0.4f;
        float b = 0.8f * random.nextFloat() - 0.4f;
        weak = switch (random.nextInt(3)) {
            case 0 -> new float[] {a, 1.26f, b};
            case 1 -> new float[] {a, 0.62f + b, 0.64f};
            default -> new float[] {-0.64f, 0.62f + b, a};
        };
    }

    private void weakness(Pad pad, long now) {
        if (now - weakSince > 5000) move(now);
        if (now - comboAt > COMBO_STAYS) combo = 0;
        if (!picture.project(weak[0], weak[1], weak[2])) return;
        int x = Math.round(picture.x * view);
        int y = Math.round(picture.y * height);
        pad.spot(x - 11, y - 11, 22, 22, () -> hit(pad, now, true));
        if (combo > 1) pad.big("Combo " + combo, view / 2, 46, 1.2f, 0xFFD890FF);
    }

    private void powers(Pad pad, long now) {
        for (int i = 0; i < POWERS.size(); i++) {
            if (!knows(i)) continue;
            Power power = POWERS.get(i);
            int number = i;
            int y = 60 + i * 24;
            long waits = ready[i] - now;
            boolean active = waits <= 0;
            pad.plate(5, y, 21, 21, active ? pad.scheme.card : pad.scheme.inner, active, i == FRENZY && now < frenzyEnds);
            pad.item(power.item, 8, y + 3, 15);
            if (active) pad.spot(5, y, 21, 21, () -> use(number));
            pad.above();
            if (!active) {
                pad.fill(6, y + 1, 19, 19, 0xA0000000);
                pad.middle(String.valueOf((waits + 999) / 1000), 16, y + 7, 0xFFFFFFFF);
            } else {
                pad.text(String.valueOf(i + 1), 21, y + 13, 0xFFFFD040);
            }
            if (pad.over(5, y, 21, 21)) pad.text(power.name + (i == BLASTS ? ": 90s of work" : i == FRENZY ? ": clicks x5 for 10s" : ": calls a gold vein"), 30, y + 7, 0xFFFFFFFF);
        }
    }

    /** A gold vein comes once in a while, but waits until somebody looks. */
    private void gold(Pad pad, long now) {
        if (goldDue == 0 || goldFrom != 0 && now - goldFrom > GOLD_STAYS) {
            if (goldFrom != 0 && ++missed == 5) did.add(Deed.IGNORED);
            goldFrom = 0;
            goldDue = now + (long) ((60_000 + random.nextInt(60_000)) * (1 - 0.12 * tools[NOSE]));
        }
        if (now < goldDue) return;
        if (goldFrom == 0) {
            goldFrom = now;
            goldTurn = random.nextFloat() * 3;
            pad.play(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1);
        }
        float[] at = MinerScene.vein(goldTurn);
        if (!picture.project(at[0], at[1], at[2])) return;
        int x = Math.clamp(Math.round(picture.x * view), 16, view - 16);
        int y = Math.clamp(Math.round(picture.y * height), 16, height - 16);
        pad.outline(x - 16, y - 16, 32, 32, 0xFFFFD040);
        pad.spot(x - 16, y - 16, 32, 32, () -> {
            golds++;
            missed = 0;
            work(Work.VEINS, 1);
            goldDue = 0;
            goldFrom = 0;
            if (random.nextInt(100) < 30 + 8 * perks[LUCK] + 3 * with(SHELL)) {
                find(random.nextInt(100));
            } else if (random.nextBoolean()) {
                rushEnds = now + 15_000 + 5000L * tools[RUSH];
            } else {
                double got = Math.max(perClick() * 25, perSecond() * 120) * (1 + 0.5 * tools[RICH]);
                mine(got);
                tell("Vein +" + big(got));
            }
            pad.play(SoundEvents.PLAYER_LEVELUP, 0.4f, 1.4f);
        });
    }

    /** Its life, and the blow that you have to catch before it lands. */
    private void guard(Pad pad, long now) {
        if (!guarded()) {
            blow = 0;
            return;
        }
        int wide = view / 2;
        pad.middle(guardian(), view / 2, height - 68, 0xFFFFA890);
        pad.bar(view / 2 - wide / 2, height - 57, wide, guardLife / guardFull(), Pad.BAD);
        if (blow == 0 || now > blow + 1000) {
            blow = now + BLOW_EVERY;
            blowX = 0.25f + 0.5f * random.nextFloat();
            blowY = 0.35f + 0.35f * random.nextFloat();
        } else if (now >= blow) {
            guardLife = Math.min(guardFull(), guardLife + guardFull() * 0.1);
            combo = 0;
            blow = now + BLOW_EVERY;
            tell("It hit you and heals");
            pad.play(SoundEvents.PLAYER_HURT, 0.5f, 0.8f);
        }
        long left = blow - now;
        if (left > BLOW_TAKES) return;
        int x = Math.round(view * blowX);
        int y = Math.round(height * blowY);
        pad.above();
        pad.fill(x - 15, y - 15, 30, 30, 0xC0601010);
        pad.outline(x - 15, y - 15, 30, 30, 0xFFFF4030);
        pad.item(Items.SHIELD, x - 10, y - 12, 20);
        pad.bar(x - 13, y + 10, 26, left / (double) BLOW_TAKES, 0xFFFF4030);
        pad.spot(x - 15, y - 15, 30, 30, () -> {
            blow = now + BLOW_EVERY;
            blowX = 0.25f + 0.5f * random.nextFloat();
            blowY = 0.35f + 0.35f * random.nextFloat();
            watched = guardHit = now;
            strike(guardFull() * 0.05, random.nextInt(100));
            pad.play(SoundEvents.SHIELD_BLOCK.value(), 0.6f, 1);
        });
    }

    /** Runs around the block while you watch. Hit it until it drops its bag, or it is gone with a part of your blocks. */
    private void thief(Pad pad, long now) {
        if (thiefDue == 0) thiefDue = now + 120_000 + random.nextInt(120_000);
        if (now < thiefDue) return;
        if (thiefFrom == 0) {
            thiefFrom = now;
            thiefLeft = THIEF_HITS;
            thiefTurn = random.nextFloat();
            tell("A thief! Hit it!");
            pad.play(SoundEvents.VILLAGER_NO, 0.6f, 1.5f);
        }
        if (now - thiefFrom > THIEF_STAYS) {
            rob();
            pad.play(SoundEvents.WITCH_CELEBRATE, 0.6f, 1.4f);
            return;
        }
        float[] at = MinerScene.thief(thiefTurn);
        if (!picture.project(at[0], at[1] + 0.5f, at[2])) return;
        int x = Math.clamp(Math.round(picture.x * view), 18, view - 18);
        int y = Math.clamp(Math.round(picture.y * height), 30, height - 30);
        pad.bar(x - 16, y - 30, 32, thiefLeft / (double) THIEF_HITS, Pad.BAD);
        pad.spot(x - 18, y - 24, 36, 44, () -> {
            watched = now;
            // Far enough that the mouse has to follow.
            thiefTurn = (thiefTurn + 0.25f + 0.5f * random.nextFloat()) % 1;
            pad.play(SoundEvents.VILLAGER_HURT, 0.5f, 1.5f);
            if (--thiefLeft == 0) seize();
        });
    }

    void seize() {
        thieves++;
        gems += pay();
        thiefDue = thiefFrom = 0;
        tell("Thief caught: +" + pay() + " gems");
    }

    void rob() {
        double lost = Math.floor(blocks * 0.05);
        blocks -= lost;
        thiefDue = thiefFrom = 0;
        if (++robbed == 3) did.add(Deed.ROBBED);
        tell("The thief took " + big(lost));
    }

    /** How much of everything there is to get you have, in percent. */
    double done() {
        double goal = Long.bitCount(goals) / (double) GOALS.size();
        double tool = Arrays.stream(tools).sum() / (double) TOOLS.stream().mapToInt(Tool::most).sum();
        double perk = Arrays.stream(perks).sum() / (double) PERKS.stream().mapToInt(Tool::most).sum();
        double relic = Arrays.stream(relics).filter(count -> count > 0).count() / (double) relics.length;
        double pet = Arrays.stream(pets).sum() / (double) (PET_LEVELS * pets.length);
        double each = Arrays.stream(trials).sum() / (double) (TRIAL_LEVELS * trials.length);
        return 100 * (goal + tool + perk + relic + pet + each) / 6;
    }

    @Override
    List<Score> scores() {
        return List.of(new Score("miner.all", "Blocks", "Blocks mined in all", Kind.BIG, all), new Score("miner.done", "Done", "Goals, tools, relics and more", Kind.PERCENT, done()),
            new Score("miner.rebirths", "Reborn", "Rebirths", Kind.COUNT, rebirths), new Score("miner.guards", "Guards", "Guardians beaten", Kind.COUNT, guards));
    }

    @Override
    List<String> info() {
        return List.of(big(blocks) + " blocks, +" + big(perSecond()) + "/s", goldDue != 0 && goldFrom == 0 && last >= goldDue ? "A gold vein waits for you!" : "Layer " + depth + ", " + big(gems) + " gems");
    }

    @Override
    void fit(int wide, int high) {
        grow(wide, high);
    }

    @Override
    void draw(Pad pad, long now) {
        this.pad = pad;
        if (now - drawn > 1000) {
            watched = now;
            // Nobody is robbed behind their back.
            thiefDue = thiefFrom = 0;
            blow = 0;
        }
        drawn = now;
        view = width * 11 / 20;
        block(pad, now);
        Page[] pages = Page.values();
        int left = view + 4;
        int wide = width - view - 8;
        int tab = wide / pages.length;
        int icon = Math.min(14, tab);
        for (int i = 0; i < pages.length; i++) {
            Page each = pages[i];
            int x = left + i * tab;
            pad.plate(x, 4, tab - 2, 18, pad.scheme.card, true, each == page);
            pad.item(each.icon, x + (tab - 2) / 2f - icon / 2f, 13 - icon / 2f, icon);
            pad.spot(x, 4, tab - 2, 18, () -> {
                page = each;
                sheet = 0;
                sure = false;
                asked = -1;
                pad.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1.2f);
            });
        }
        if (page == Page.STARS) {
            stars(pad, left, wide);
            return;
        }
        List<Row> rows = switch (page) {
            case CREW -> crewRows();
            case TOOLS -> toolRows(TOOLS, tools, gems, "gem", this::upgrade);
            case JOBS -> jobRows();
            case RELICS -> relicRows();
            case PETS -> petRows();
            case TRIALS -> trialRows();
            case REBIRTH -> toolRows(PERKS, perks, souls, "soul", this::learn);
            default -> goalRows();
        };
        int top = page == Page.REBIRTH ? rebirth(pad, left, wide) : 25;
        int fits = (height - top - 21) / ROW;
        int sheets = (rows.size() + fits - 1) / fits;
        sheet = Math.min(sheet, sheets - 1);
        for (int i = 0; i < fits && sheet * fits + i < rows.size(); i++) row(pad, rows.get(sheet * fits + i), left, top + i * ROW, wide);
        int foot = height - 18;
        int free = page == Page.CREW ? wide - 40 : wide;
        if (sheets > 1) {
            pad.button("<", left, foot, 16, sheet > 0, () -> sheet--);
            pad.button(">", left + free - 16, foot, 16, sheet < sheets - 1, () -> sheet++);
        }
        pad.middle(page == Page.TOOLS ? "A gem each layer" : page == Page.JOBS ? big(worked) + " done" : page == Page.TRIALS ? "No stars here, +" + 3 * Arrays.stream(trials).sum() + "%" : page == Page.RELICS ? "+" + found() + "%, in veins" : page == Page.GOALS ? Long.bitCount(goals) + " of " + GOALS.size() + " done" : sheets > 1 ? page.label + " " + (sheet + 1) + "/" + sheets : page.label, left + free / 2, foot + 3, pad.scheme.faint);
        if (page == Page.CREW) pad.button(AMOUNTS[amount] == 0 ? "Max" : "x" + AMOUNTS[amount], left + wide - 34, foot, 34, true, () -> amount = (amount + 1) % AMOUNTS.length);
    }

    private void block(Pad pad, long now) {
        boolean rush = now < rushEnds;
        if (broke != depth) {
            // Not for the layers from before the game was opened.
            if (depth == broke + 1) {
                pad.play(SoundEvents.STONE_BREAK, 0.5f, 0.8f);
                scene.broken = broke;
                brokeAt = now;
            }
            broke = depth;
        }
        if (picture.due("miner", view, height, now)) {
            scene.depth = depth;
            scene.cracks = (float) ((run - through(depth)) / (through(depth + 1) - through(depth)));
            scene.sinceHit = now - clicked;
            scene.sinceBreak = now - brokeAt;
            scene.crit = crit;
            scene.rush = rush;
            scene.crew = bought;
            scene.vein = goldFrom != 0;
            scene.veinTurn = goldTurn;
            scene.weak = weak;
            scene.thief = thiefFrom == 0 ? -1 : thiefTurn;
            scene.frenzy = now < frenzyEnds;
            scene.sinceBlast = now - blasted;
            scene.guardian = guarded() ? beaten : -1;
            scene.sinceStruck = now - guardHit;
            scene.raises = blow == 0 ? 0 : Math.clamp(1 - (blow - now) / (float) BLOW_TAKES, 0, 1);
            scene.pet = pet;
            scene.build(picture, now % 10_000_000 / 1000f);
            picture.paintLater();
        }
        picture.draw(pad, 0, 0, view, height);
        pad.fill(view, 0, 1, height, pad.scheme.accent());
        pad.fade(0, 0, view, 34, 0xB0000000, 0);
        pad.fade(0, height - 44, view, 44, 0, 0xC0000000);
        pad.spot(0, 0, view, height, () -> hit(pad, now, false));
        int middle = view / 2;
        pad.big(big(Math.floor(blocks)) + " blocks", middle, 5, 1.4f, 0xFFFFFFFF);
        pad.middle(big(perSecond()) + " a second", middle, 20, rush ? 0xFFFFD040 : 0xFFB8B0C8);
        if (toldAt == 0 && !told.isEmpty()) toldAt = now;
        if (rush) pad.middle("Rush x" + big(rushTimes()) + ": " + (rushEnds - now + 999) / 1000 + "s", middle, 34, 0xFFFFD040);
        else if (!told.isEmpty() && now - toldAt < 4000) pad.middle(told, middle, 34, Pad.GOOD);
        pops.removeIf(pop -> now - pop.born > POP);
        for (Pop pop : pops) {
            float share = (now - pop.born) / (float) POP;
            int alpha = Math.round(255 * (1 - share * share)) << 24;
            // The game draws a text with almost no colour as a full one.
            if (alpha >>> 24 > 8) pad.big(pop.text, middle + pop.x, Math.round(height * 0.42f - 40 * share), pop.crit ? 1.7f : 1.2f, alpha | (pop.crit ? 0xFFD040 : 0xFFFFFF));
        }
        pad.text(MinerScene.isCore(depth) ? depth >= MinerScene.STAR ? "Star Core" : "Wormhole Core" : MinerScene.tier(depth).name(), 6, height - 34, 0xFFFFFFFF);
        pad.right("Layer " + (depth + 1), view - 6, height - 34, 0xFFB8B0C8);
        pad.bar(6, height - 23, view - 12, (run - through(depth)) / (through(depth + 1) - through(depth)), pad.scheme.accent());
        pad.item(Items.EMERALD, 6, height - 15, 11);
        pad.text(big(gems), 19, height - 13, 0xFFFFFFFF);
        if (stars > 0) {
            pad.item(Items.NETHER_STAR, 50, height - 15, 11);
            pad.text(big(stars), 63, height - 13, 0xFFFFFFFF);
        }
        pad.right("+" + big(perClick()) + " a click", view - 6, height - 13, 0xFFB8B0C8);
        if (trial >= 0) pad.middle(TRIALS.get(trial).name + ": layer " + ends(trial) + (trial == RACE ? " in " + (int) (RACE_SECONDS - raced) + "s" : ""), middle, height - 46, 0xFFFFB060);
        weakness(pad, now);
        guard(pad, now);
        gold(pad, now);
        thief(pad, now);
        powers(pad, now);
        pad.spot(4, height - 36, 70, 11, () -> {
            if (++pokes == 10) did.add(Deed.POKED);
        });
    }

    private List<Row> crewRows() {
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < HELPERS.size(); i++) {
            Helper helper = HELPERS.get(i);
            int number = i;
            int count = count(i);
            double cost = cost(i, count);
            rows.add(new Row(helper.item, helper.name, big(cost) + (count > 1 ? " for " + count : ""), String.valueOf(bought[i]), i == 0 || count > 1 ? "" : "x2 at " + nextDouble(bought[i]), blocks >= cost && !barred(i), false, () -> sound = buy(number)));
        }
        return rows;
    }

    private List<Row> toolRows(List<Tool> list, int[] levels, double money, String unit, IntPredicate buy) {
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            Tool tool = list.get(i);
            int number = i;
            boolean full = levels[i] >= tool.most;
            int cost = levels == tools ? toolCost(i) : perkCost(i);
            rows.add(new Row(tool.item, tool.name, tool.about, levels[i] + "/" + tool.most, full ? "" : cost + " " + unit + (cost == 1 ? "" : "s"), !full && money >= cost, full, () -> sound = buy.test(number)));
        }
        return rows;
    }

    private List<Row> goalRows() {
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < GOALS.size(); i++) {
            Goal goal = GOALS.get(i);
            boolean done = (goals & 1L << i) != 0;
            if (goal.hint != null) {
                rows.add(new Row(done ? goal.item : Items.GRAY_DYE, done ? goal.name : "???", done ? "Secret, +2%" : goal.hint, done ? "✔" : "", "", false, done, null));
                continue;
            }
            rows.add(new Row(goal.item, goal.name, done ? "+5% on everything" : big(goal.now.applyAsDouble(this)) + " of " + big(goal.target), done ? "✔" : "", "", false, done, null));
        }
        return rows;
    }

    private List<Row> jobRows() {
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < JOBS; i++) {
            int[] job = jobs[i];
            int slot = i;
            Work work = Work.values()[job[0]];
            boolean done = job[2] >= job[1];
            rows.add(new Row(work.item, work.label.formatted(job[1]), done ? "Click to collect" : job[2] + " of " + job[1], "", "+" + pay() + " gems", done, false, () -> sound = collect(slot)));
        }
        return rows;
    }

    private List<Row> relicRows() {
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < RELICS.size(); i++) {
            Relic relic = RELICS.get(i);
            boolean has = relics[i] > 0;
            rows.add(new Row(has ? relic.item : Items.GRAY_DYE, has ? relic.name : "???", "+" + relic.percent + "% each", has ? "x" + relics[i] : "", "", false, has, null));
        }
        return rows;
    }

    private List<Row> petRows() {
        List<Row> rows = new ArrayList<>();
        boolean full = Arrays.stream(pets).sum() >= PET_LEVELS * pets.length;
        rows.add(new Row(Items.EGG, "An egg", "Guardians have some too", "", full ? "" : eggCost() + " gems", !full && gems >= eggCost(), full, () -> sound = egg()));
        for (int i = 0; i < pets.length; i++) {
            Pet each = PETS.get(i);
            int number = i;
            boolean has = pets[i] > 0;
            rows.add(new Row(has ? each.item : Items.GRAY_DYE, has ? each.name : "???", each.about + " a level", has ? pets[i] + "/" + PET_LEVELS : "", pet == i ? "with you" : "", has && pet != i, pet == i, () -> {
                pet = number;
                sound = true;
            }));
        }
        return rows;
    }

    private List<Row> trialRows() {
        List<Row> rows = new ArrayList<>();
        if (stars + starsNow() + rebirths < 1) {
            rows.add(new Row(Items.TRIAL_KEY, "Trials", "From the first star on", "", "", false, false, null));
            return rows;
        }
        for (int i = 0; i < trials.length; i++) {
            Trial each = TRIALS.get(i);
            int number = i;
            boolean full = trials[i] >= TRIAL_LEVELS;
            String under = full ? each.rule : trial == i ? "Click to give up" : asked == i ? "Starts over! Sure?" : each.rule + ": layer " + ends(i);
            rows.add(new Row(each.item, each.name, under, trials[i] + "/" + TRIAL_LEVELS, full ? "" : "+3%", !full, full, () -> {
                sound = false;
                if (trial == number) {
                    trial = -1;
                } else if (asked == number) {
                    asked = -1;
                    sound = dare(number);
                } else {
                    asked = number;
                }
            }));
        }
        return rows;
    }

    /** What a rebirth gives and its button. Returns where there is room again. */
    private int rebirth(Pad pad, int left, int wide) {
        int middle = left + wide / 2;
        double more = soulsNow();
        pad.middle("Rebirth " + rebirths + ": x" + big(Math.pow(3, rebirths)) + ", rock x" + big(tough()), middle, 26, pad.scheme.accent());
        pad.middle(more > 0 ? "+" + big(more) + " souls, x3, rock x4" : big(stars) + " of " + big(rebirthStars()) + " stars", middle, 36, more > 0 ? Pad.GOOD : pad.scheme.text);
        pad.middle(perks[TOOLBOX] > 0 ? "Takes crew and stars," : "Takes crew, stars, tools", middle, 47, pad.scheme.faint);
        pad.middle(perks[TOOLBOX] > 0 ? "the rest stays" : "and gems, no more", middle, 57, pad.scheme.faint);
        pad.button(sure ? "Sure? Click again" : "Rebirth", left, 68, wide, more > 0, () -> {
            if (sure) rebirth();
            sure = !sure;
        });
        pad.middle(big(souls) + (souls == 1 ? " soul" : " souls"), middle, 88, pad.scheme.text);
        return 99;
    }

    /** Whether the last click on a row bought something. */
    private boolean sound;

    private void row(Pad pad, Row row, int x, int y, int wide) {
        pad.plate(x, y, wide, ROW - 1, row.can ? pad.scheme.card : pad.scheme.inner, row.can, false);
        pad.item(row.item, x + 3, y + 3, 14);
        pad.text(row.name, x + 21, y + 1, row.can || row.done ? pad.scheme.text : pad.scheme.faint);
        pad.text(row.under, x + 21, y + 11, row.can ? pad.scheme.accent() : pad.scheme.faint);
        pad.right(row.right, x + wide - 4, y + 1, row.done ? Pad.GOOD : pad.scheme.text);
        pad.right(row.rightUnder, x + wide - 4, y + 11, pad.scheme.faint);
        if (row.can) pad.spot(x, y, wide, ROW - 1, () -> {
            row.action.run();
            if (sound) pad.play(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.3f, 1.3f);
        });
    }

    private void stars(Pad pad, int left, int wide) {
        double more = starsNow();
        int middle = left + wide / 2;
        int top = 30 + (height - 190) / 3;
        pad.item(Items.NETHER_STAR, middle - 14, top, 28);
        pad.middle(big(stars) + (stars == 1 ? " star" : " stars"), middle, top + 32, pad.scheme.accent());
        pad.middle("+" + big(starBoost()) + "% on everything", middle, top + 43, pad.scheme.text);
        pad.middle("Start over for", middle, top + 62, pad.scheme.faint);
        pad.middle("+" + big(more) + (more == 1 ? " star" : " stars"), middle, top + 73, more > 0 ? Pad.GOOD : pad.scheme.faint);
        pad.middle("next with " + big(Math.pow((more + 1) / (1 + 0.05 * tools[MAP]), 3) * 1e7 * tough()), middle, top + 84, pad.scheme.faint);
        pad.middle("Gems, tools and", middle, top + 100, pad.scheme.faint);
        pad.middle("goals stay", middle, top + 110, pad.scheme.faint);
        pad.button(sure ? "Sure? Click again" : "Start over", left, height - 20, wide, more > 0, () -> {
            if (sure) startOver();
            sure = !sure;
        });
    }

    static String big(double number) {
        return number < 100 && number % 1 != 0 ? "%.1f".formatted(number) : number < 1e15 ? Market.coins(number) : far(number);
    }

    private static final String[] FAR = {"Qa", "Qi", "Sx", "Sp", "Oc", "No", "Dc"};

    /** Names for a thousand trillions and more, as far as there are short ones. */
    static String far(double number) {
        int step = (int) (Math.log10(number) / 3 + 1e-9) - 5;
        return step < FAR.length ? "%.1f%s".formatted(number / Math.pow(10, 15 + 3 * step), FAR[step]) : "%.1e".formatted(number).replace("+", "");
    }
}
