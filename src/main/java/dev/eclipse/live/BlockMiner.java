package dev.eclipse.live;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import java.util.function.ToDoubleFunction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/**
 * Click a block to mine it, and buy a crew that mines on its own while the game runs. Each layer you break through gives a
 * gem for the tools, and starting over gives stars that make everything faster.
 */
final class BlockMiner extends MiniGame {
    private record Helper(String name, Item item, double cost, double perSecond) {}

    /** Bought with gems. The next level costs its price once more. */
    private record Tool(String name, Item item, int price, int most, String about) {}

    private record Goal(String name, Item item, double target, ToDoubleFunction<BlockMiner> now) {}

    private record Row(Item item, String name, String under, String right, String rightUnder, boolean can, boolean done, Runnable action) {}

    /** A number that flies up from the block. */
    private record Pop(long born, int x, String text, boolean crit) {}

    private enum Page {
        CREW("Crew", Items.IRON_PICKAXE), TOOLS("Tools", Items.ENCHANTED_BOOK), GOALS("Goals", Items.WRITABLE_BOOK), STARS("Stars", Items.NETHER_STAR);

        final String label;
        final Item icon;

        Page(String label, Item icon) {
            this.label = label;
            this.icon = icon;
        }
    }

    private static final List<Helper> HELPERS = List.of(new Helper("Pickaxe", Items.IRON_PICKAXE, 50, 0), new Helper("Silverfish", Items.INFESTED_STONE, 15, 0.2), new Helper("Miner", Items.EMERALD, 100, 1), new Helper("Creeper", Items.CREEPER_HEAD, 1100, 8),
        new Helper("Golem", Items.IRON_BLOCK, 12_000, 47), new Helper("TNT cart", Items.TNT_MINECART, 130_000, 260), new Helper("Beacon", Items.BEACON, 1.4e6, 1400), new Helper("Dragon", Items.DRAGON_HEAD, 20e6, 7800),
        new Helper("Wither", Items.WITHER_SKELETON_SKULL, 330e6, 44_000), new Helper("Warden", Items.SCULK_SHRIEKER, 5.1e9, 260_000), new Helper("Guardian", Items.PRISMARINE_CRYSTALS, 75e9, 1.6e6), new Helper("Crystal", Items.END_CRYSTAL, 1e12, 10e6));
    private static final int FORTUNE = 0;
    private static final int BLAST = 1;
    private static final int SWING = 2;
    private static final int NOSE = 3;
    private static final int RUSH = 4;
    private static final int NIGHT = 5;
    private static final List<Tool> TOOLS = List.of(new Tool("Fortune", Items.LAPIS_LAZULI, 1, 10, "+2% crits"), new Tool("Blast", Items.GUNPOWDER, 1, 10, "crits +1x"), new Tool("Auto swing", Items.CLOCK, 1, 10, "+1 click/s"),
        new Tool("Gold veins", Items.RAW_GOLD, 2, 5, "sooner"), new Tool("Long rush", Items.SUGAR, 2, 5, "rush +5s"), new Tool("Night shift", Items.RED_BED, 1, 8, "+1h asleep"));
    private static final List<Goal> GOALS = List.of(new Goal("100 clicks", Items.WOODEN_PICKAXE, 100, game -> game.clicks), new Goal("1k clicks", Items.STONE_PICKAXE, 1000, game -> game.clicks), new Goal("10k clicks", Items.NETHERITE_PICKAXE, 10_000, game -> game.clicks),
        new Goal("Crew of 50", Items.LEATHER_HELMET, 50, BlockMiner::crew), new Goal("Crew of 200", Items.IRON_HELMET, 200, BlockMiner::crew), new Goal("Crew of 500", Items.DIAMOND_HELMET, 500, BlockMiner::crew),
        new Goal("1 gold vein", Items.GOLD_NUGGET, 1, game -> game.golds), new Goal("10 gold veins", Items.GOLD_INGOT, 10, game -> game.golds), new Goal("50 gold veins", Items.GOLD_BLOCK, 50, game -> game.golds),
        new Goal("Layer 25", Items.DEEPSLATE, 25, game -> game.depth), new Goal("Layer 50", Items.BEDROCK, 50, game -> game.depth), new Goal("10 stars", Items.NETHER_STAR, 10, game -> game.stars));
    /** One further every few layers. */
    private static final List<Item> BLOCKS = List.of(Items.STONE, Items.COAL_ORE, Items.COPPER_ORE, Items.IRON_ORE, Items.LAPIS_ORE, Items.REDSTONE_ORE, Items.GOLD_ORE, Items.DIAMOND_ORE, Items.EMERALD_ORE, Items.ANCIENT_DEBRIS, Items.CRYING_OBSIDIAN, Items.SCULK, Items.END_STONE);
    private static final int LAYERS_EACH = 5;
    private static final int ROWS = 6;
    private static final int MOST = 5000;
    private static final double TOP = 1e200;
    private static final double RUSH_TIMES = 7;
    private static final long GOLD_STAYS = 12_000;
    private static final long POP = 900;
    private static final long HOUR = 3_600_000;
    /** 0 stands for as many as you can pay. */
    private static final int[] AMOUNTS = {1, 10, 0};

    private final Random random = new Random();
    double blocks;
    /** Mined in all games together, and since the last new start. */
    private double all;
    double run;
    int depth;
    double gems;
    double stars;
    private double clicks;
    private double golds;
    /** One bit for each goal. */
    private int goals;
    final int[] bought = new int[HELPERS.size()];
    final int[] tools = new int[TOOLS.size()];

    private Page page = Page.CREW;
    private int sheet;
    int amount;
    private boolean sure;
    private long clicked;
    private long last;
    private long rushEnds;
    private long goldDue;
    private long goldFrom;
    private int goldX;
    private int goldY;
    private long broke;
    private String told = "";
    private long toldAt;
    private final List<Pop> pops = new ArrayList<>();

    BlockMiner() {
        super("Block Miner", Items.DIAMOND_PICKAXE, 0x5A7AA0);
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
        clicks = number(saved, "miner.clicks", 0);
        golds = number(saved, "miner.golds", 0);
        goals = (int) number(saved, "miner.goals", 0);
        for (int i = 0; i < bought.length; i++) bought[i] = (int) Math.min(MOST, number(saved, "miner.helper" + i, 0));
        for (int i = 0; i < tools.length; i++) tools[i] = (int) Math.min(TOOLS.get(i).most, number(saved, "miner.tool" + i, 0));
        double away = Math.clamp(clock - number(saved, "miner.left", clock), 0, tools[NIGHT] * (double) HOUR);
        double slept = perSecond() * away / 1000 / 2;
        if (slept >= 1) tell("Asleep +" + big(slept));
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
        saved.setProperty("miner.clicks", Double.toString(clicks));
        saved.setProperty("miner.golds", Double.toString(golds));
        saved.setProperty("miner.goals", Integer.toString(goals));
        // Only when it counts, or the file would change all the time.
        if (tools[NIGHT] > 0) saved.setProperty("miner.left", Long.toString(clock));
        for (int i = 0; i < bought.length; i++) saved.setProperty("miner.helper" + i, Integer.toString(bought[i]));
        for (int i = 0; i < tools.length; i++) saved.setProperty("miner.tool" + i, Integer.toString(tools[i]));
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

    /** What the crew does without anything on top. */
    private double plain() {
        double sum = 0;
        for (int i = 0; i < bought.length; i++) sum += bought[i] * HELPERS.get(i).perSecond * Math.pow(2, doubled(bought[i]));
        return sum;
    }

    /** Stars, goals and the rush of a gold vein. */
    private double boost() {
        return (1 + 0.1 * stars) * (1 + 0.05 * Integer.bitCount(goals)) * (last < rushEnds ? RUSH_TIMES : 1);
    }

    /** A pickaxe also digs with a little of what the crew does. */
    double perClick() {
        return (1 + bought[0] * (1 + plain() * 0.02)) * boost();
    }

    double perSecond() {
        return plain() * boost() + tools[SWING] * perClick();
    }

    /** What so many more cost together. Better pickaxes help every click, so they get dear faster. */
    double cost(int helper, int count) {
        double grows = helper == 0 ? 1.5 : 1.15;
        double one = HELPERS.get(helper).cost * Math.pow(grows, bought[helper]);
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
        double cost = cost(helper, count);
        if (blocks < cost || bought[helper] >= MOST) return false;
        int before = doubled(bought[helper]);
        blocks -= cost;
        bought[helper] += count;
        if (helper > 0 && doubled(bought[helper]) > before) tell(HELPERS.get(helper).name + " x2!");
        return true;
    }

    int toolCost(int tool) {
        return TOOLS.get(tool).price * (tools[tool] + 1);
    }

    boolean upgrade(int tool) {
        if (tools[tool] >= TOOLS.get(tool).most || gems < toolCost(tool)) return false;
        gems -= toolCost(tool);
        tools[tool]++;
        return true;
    }

    /** How much has to be mined in this run to be through so many layers. */
    static double through(int layers) {
        return layers == 0 ? 0 : 50 * Math.pow(1.6, layers);
    }

    void mine(double count) {
        blocks = Math.min(TOP, blocks + count);
        all = Math.min(TOP, all + count);
        run = Math.min(TOP, run + count);
        while (depth < MOST && run >= through(depth + 1)) {
            depth++;
            // A chest in every tenth layer.
            gems += depth % 10 == 0 ? 5 : 1;
        }
    }

    /** The stars that a new start gives now, one more for much more every time. */
    double starsNow() {
        return Math.floor(Math.cbrt(run / 1e7) + 1e-9);
    }

    /** Everything from the start, but faster. Gems, tools and goals stay. */
    void startOver() {
        double more = starsNow();
        if (more < 1) return;
        stars += more;
        blocks = run = 0;
        depth = 0;
        rushEnds = 0;
        Arrays.fill(bought, 0);
        tell("+" + big(more) + (more == 1 ? " star" : " stars"));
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
        for (int i = 0; i < GOALS.size(); i++) {
            Goal goal = GOALS.get(i);
            if ((goals & 1 << i) != 0 || goal.now.applyAsDouble(this) < goal.target) continue;
            goals |= 1 << i;
            tell("Goal: +5%");
        }
    }

    private void hit(Pad pad, long now) {
        clicked = now;
        clicks++;
        boolean crit = random.nextInt(100) < 3 + 2 * tools[FORTUNE];
        double got = perClick() * (crit ? 5 + tools[BLAST] : 1);
        mine(got);
        if (pops.size() > 12) pops.removeFirst();
        pops.add(new Pop(now, 28 + random.nextInt(25), "+" + big(got), crit));
        pad.play(crit ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.STONE_HIT, 0.4f, 0.9f + 0.2f * random.nextFloat());
    }

    /** A gold vein comes once in a while, but waits until somebody looks. */
    private void gold(Pad pad, long now) {
        if (goldDue == 0 || goldFrom != 0 && now - goldFrom > GOLD_STAYS) {
            goldFrom = 0;
            goldDue = now + (long) ((60_000 + random.nextInt(60_000)) * (1 - 0.12 * tools[NOSE]));
        }
        if (now < goldDue) return;
        if (goldFrom == 0) {
            goldFrom = now;
            goldX = 4 + random.nextInt(52);
            goldY = 34 + random.nextInt(52);
            pad.play(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1);
        }
        float size = 18 + 3 * (float) Math.sin(now / 150d);
        pad.above();
        pad.item(Items.RAW_GOLD_BLOCK, goldX + 10 - size / 2, goldY + 10 - size / 2, size);
        pad.outline(goldX - 1, goldY - 1, 22, 22, 0xFFFFD040);
        pad.spot(goldX - 1, goldY - 1, 22, 22, () -> {
            golds++;
            goldDue = 0;
            goldFrom = 0;
            if (random.nextBoolean()) {
                rushEnds = now + 15_000 + 5000L * tools[RUSH];
            } else {
                double got = Math.max(perClick() * 25, perSecond() * 120);
                mine(got);
                tell("Vein +" + big(got));
            }
            pad.play(SoundEvents.PLAYER_LEVELUP, 0.4f, 1.4f);
        });
    }

    @Override
    List<String> info() {
        return List.of(big(blocks) + " blocks, +" + big(perSecond()) + "/s", goldDue != 0 && goldFrom == 0 && last >= goldDue ? "A gold vein waits for you!" : "Layer " + depth + ", " + big(gems) + " gems");
    }

    @Override
    void draw(Pad pad, long now) {
        block(pad, now);
        Page[] pages = Page.values();
        for (int i = 0; i < pages.length; i++) {
            Page each = pages[i];
            int x = 82 + i * 29;
            pad.plate(x, 3, 27, 16, pad.scheme.card, true, each == page);
            pad.item(each.icon, x + 7, 4, 13);
            pad.spot(x, 3, 27, 16, () -> {
                page = each;
                sheet = 0;
                sure = false;
                pad.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1.2f);
            });
        }
        if (page == Page.STARS) {
            stars(pad);
            return;
        }
        List<Row> rows = page == Page.CREW ? crewRows() : page == Page.TOOLS ? toolRows() : goalRows();
        int sheets = (rows.size() + ROWS - 1) / ROWS;
        for (int i = 0; i < ROWS && sheet * ROWS + i < rows.size(); i++) row(pad, rows.get(sheet * ROWS + i), 21 + i * 20);
        int wide = page == Page.CREW ? 82 : 114;
        if (sheets > 1) {
            pad.button("<", 82, 143, 14, sheet > 0, () -> sheet--);
            pad.button(">", 82 + wide - 14, 143, 14, sheet < sheets - 1, () -> sheet++);
        }
        pad.middle(page == Page.TOOLS ? "A gem each layer" : page.label + " " + (sheet + 1) + "/" + sheets, 82 + wide / 2, 146, pad.scheme.faint);
        if (page == Page.CREW) pad.button(AMOUNTS[amount] == 0 ? "Max" : "x" + AMOUNTS[amount], 167, 143, 29, true, () -> amount = (amount + 1) % AMOUNTS.length);
    }

    private void block(Pad pad, long now) {
        boolean rush = now < rushEnds;
        pad.middle(big(Math.floor(blocks)) + " blocks", 40, 4, pad.scheme.text);
        pad.middle(big(perSecond()) + " a second", 40, 15, rush ? 0xFFFFD040 : pad.scheme.faint);
        Item item = BLOCKS.get(Math.min(BLOCKS.size() - 1, depth / LAYERS_EACH));
        if (broke != depth) {
            // Not for the layers from before the game was opened.
            if (depth == broke + 1) pad.play(SoundEvents.STONE_BREAK, 0.5f, 0.8f);
            broke = depth;
        }
        float size = now - clicked < 80 ? 48 : pad.over(8, 32, 64, 64) ? 60 : 56;
        pad.item(item, 40 - size / 2, 64 - size / 2, size);
        pad.spot(8, 32, 64, 64, () -> hit(pad, now));
        pad.above();
        pops.removeIf(pop -> now - pop.born > POP);
        int dust = Block.byItem(item).defaultMapColor().col;
        for (Pop pop : pops) {
            float share = (now - pop.born) / (float) POP;
            int alpha = Math.round(255 * (1 - share * share)) << 24;
            for (int i = 0; i < 7; i++) {
                float way = (Stage.hash(i, (int) pop.born, 3) - 0.5f) * 90 * share;
                float up = (30 + 30 * Stage.hash(i, (int) pop.born, 4)) * share - 90 * share * share;
                pad.fill(Math.clamp(Math.round(40 + way), 0, 78), Math.round(60 - up), 2, 2, alpha | (pop.crit ? 0xFFD040 : dust));
            }
            // The game draws a text with almost no colour as a full one.
            if (alpha >>> 24 > 8) pad.big(pop.text, pop.x, Math.round(56 - 34 * share), pop.crit ? 1.4f : 1, alpha | (pop.crit ? 0xFFD040 : 0xFFFFFF));
        }
        pad.middle("+" + big(perClick()) + " a click", 40, 98, pad.scheme.faint);
        pad.middle("Layer " + (depth + 1), 40, 111, pad.scheme.text);
        pad.bar(6, 122, 68, (run - through(depth)) / (through(depth + 1) - through(depth)), pad.scheme.accent());
        pad.item(Items.EMERALD, 6, 130, 11);
        pad.text(big(gems), 19, 132, pad.scheme.text);
        if (stars > 0) {
            pad.item(Items.NETHER_STAR, 43, 130, 11);
            pad.text(big(stars), 56, 132, pad.scheme.text);
        }
        if (toldAt == 0 && !told.isEmpty()) toldAt = now;
        if (rush) pad.middle("Rush x7: " + (rushEnds - now + 999) / 1000 + "s", 40, 147, 0xFFFFD040);
        else if (!told.isEmpty() && now - toldAt < 4000) pad.middle(told, 40, 147, Pad.GOOD);
        gold(pad, now);
    }

    private List<Row> crewRows() {
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < HELPERS.size(); i++) {
            Helper helper = HELPERS.get(i);
            int number = i;
            int count = count(i);
            double cost = cost(i, count);
            rows.add(new Row(helper.item, helper.name, big(cost) + (count > 1 ? " for " + count : ""), String.valueOf(bought[i]), i == 0 || count > 1 ? "" : "x2 at " + nextDouble(bought[i]), blocks >= cost, false, () -> sound = buy(number)));
        }
        return rows;
    }

    private List<Row> toolRows() {
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < TOOLS.size(); i++) {
            Tool tool = TOOLS.get(i);
            int number = i;
            boolean full = tools[i] >= tool.most;
            rows.add(new Row(tool.item, tool.name, tool.about, tools[i] + "/" + tool.most, full ? "" : toolCost(i) + (toolCost(i) == 1 ? " gem" : " gems"), !full && gems >= toolCost(i), full, () -> sound = upgrade(number)));
        }
        return rows;
    }

    private List<Row> goalRows() {
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < GOALS.size(); i++) {
            Goal goal = GOALS.get(i);
            boolean done = (goals & 1 << i) != 0;
            rows.add(new Row(goal.item, goal.name, done ? "+5% on everything" : big(goal.now.applyAsDouble(this)) + " of " + big(goal.target), done ? "✔" : "", "", false, done, null));
        }
        return rows;
    }

    /** Whether the last click on a row bought something. */
    private boolean sound;

    private void row(Pad pad, Row row, int y) {
        pad.plate(82, y, 114, 19, row.can ? pad.scheme.card : pad.scheme.inner, row.can, false);
        pad.item(row.item, 84, y + 3, 13);
        pad.text(row.name, 100, y + 1, row.can || row.done ? pad.scheme.text : pad.scheme.faint);
        pad.text(row.under, 100, y + 10, row.can ? pad.scheme.accent() : pad.scheme.faint);
        pad.right(row.right, 193, y + 1, row.done ? Pad.GOOD : pad.scheme.text);
        pad.right(row.rightUnder, 193, y + 10, pad.scheme.faint);
        if (row.can) pad.spot(82, y, 114, 19, () -> {
            row.action.run();
            if (sound) pad.play(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.3f, 1.3f);
        });
    }

    private void stars(Pad pad) {
        double more = starsNow();
        pad.item(Items.NETHER_STAR, 127, 24, 24);
        pad.middle(big(stars) + (stars == 1 ? " star" : " stars"), 139, 52, pad.scheme.accent());
        pad.middle("+" + big(stars * 10) + "% on everything", 139, 63, pad.scheme.text);
        pad.middle("Start over for", 139, 80, pad.scheme.faint);
        pad.middle("+" + big(more) + (more == 1 ? " star" : " stars"), 139, 91, more > 0 ? Pad.GOOD : pad.scheme.faint);
        pad.middle("next with " + big(Math.pow(more + 1, 3) * 1e7), 139, 102, pad.scheme.faint);
        pad.middle("Gems, tools and", 139, 116, pad.scheme.faint);
        pad.middle("goals stay", 139, 126, pad.scheme.faint);
        pad.button(sure ? "Sure? Click again" : "Start over", 84, 140, 110, more > 0, () -> {
            if (sure) startOver();
            sure = !sure;
        });
    }

    private static String big(double number) {
        return number < 100 && number % 1 != 0 ? "%.1f".formatted(number) : number < 1e15 ? Market.coins(number) : "%.2e".formatted(number).replace("+", "");
    }
}
