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

    /** A number that flies up from the block, so far beside it. */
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

    private static final List<Helper> HELPERS = List.of(new Helper("Pickaxe", Items.IRON_PICKAXE, 50, 0), new Helper("Endermite", Items.ENDERMITE_SPAWN_EGG, 15, 0.2), new Helper("Miner", Items.EMERALD, 100, 1), new Helper("Enderman", Items.ENDER_PEARL, 1100, 8),
        new Helper("Guardian", Items.IRON_BLOCK, 12_000, 47), new Helper("TNT cart", Items.TNT_MINECART, 130_000, 260), new Helper("Shulker", Items.SHULKER_SHELL, 1.4e6, 1400), new Helper("Dragon", Items.DRAGON_HEAD, 20e6, 7800),
        new Helper("Voidling", Items.ENDER_EYE, 330e6, 44_000), new Helper("Warden", Items.SCULK_SHRIEKER, 5.1e9, 260_000), new Helper("Devourer", Items.MAGMA_CREAM, 75e9, 1.6e6), new Helper("Crystal", Items.END_CRYSTAL, 1e12, 10e6));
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
        new Goal("Layer 25", Items.OBSIDIAN, 25, game -> game.depth), new Goal("Layer 50", Items.CRYING_OBSIDIAN, 50, game -> game.depth), new Goal("10 stars", Items.NETHER_STAR, 10, game -> game.stars));
    private static final int ROW = 21;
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
    private float goldTurn;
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
        crit = random.nextInt(100) < 3 + 2 * tools[FORTUNE];
        double got = perClick() * (crit ? 5 + tools[BLAST] : 1);
        mine(got);
        if (pops.size() > 12) pops.removeFirst();
        pops.add(new Pop(now, random.nextInt(61) - 30, "+" + big(got), crit));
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
    void fit(int wide, int high) {
        grow(wide, high);
    }

    @Override
    void draw(Pad pad, long now) {
        view = width * 11 / 20;
        block(pad, now);
        Page[] pages = Page.values();
        int left = view + 4;
        int wide = width - view - 8;
        int tab = wide / pages.length;
        for (int i = 0; i < pages.length; i++) {
            Page each = pages[i];
            int x = left + i * tab;
            pad.plate(x, 4, tab - 2, 18, pad.scheme.card, true, each == page);
            pad.item(each.icon, x + (tab - 2) / 2f - 7, 6, 14);
            pad.spot(x, 4, tab - 2, 18, () -> {
                page = each;
                sheet = 0;
                sure = false;
                pad.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1.2f);
            });
        }
        if (page == Page.STARS) {
            stars(pad, left, wide);
            return;
        }
        List<Row> rows = page == Page.CREW ? crewRows() : page == Page.TOOLS ? toolRows() : goalRows();
        int fits = (height - 26 - 20) / ROW;
        int sheets = (rows.size() + fits - 1) / fits;
        sheet = Math.min(sheet, sheets - 1);
        for (int i = 0; i < fits && sheet * fits + i < rows.size(); i++) row(pad, rows.get(sheet * fits + i), left, 25 + i * ROW, wide);
        int foot = height - 18;
        int free = page == Page.CREW ? wide - 40 : wide;
        if (sheets > 1) {
            pad.button("<", left, foot, 16, sheet > 0, () -> sheet--);
            pad.button(">", left + free - 16, foot, 16, sheet < sheets - 1, () -> sheet++);
        }
        pad.middle(page == Page.TOOLS ? "A gem each layer" : sheets > 1 ? page.label + " " + (sheet + 1) + "/" + sheets : page.label, left + free / 2, foot + 3, pad.scheme.faint);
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
            scene.build(picture, now % 10_000_000 / 1000f);
            picture.paintLater();
        }
        picture.draw(pad, 0, 0, view, height);
        pad.fill(view, 0, 1, height, pad.scheme.accent());
        pad.fade(0, 0, view, 34, 0xB0000000, 0);
        pad.fade(0, height - 44, view, 44, 0, 0xC0000000);
        pad.spot(0, 0, view, height, () -> hit(pad, now));
        int middle = view / 2;
        pad.big(big(Math.floor(blocks)) + " blocks", middle, 5, 1.4f, 0xFFFFFFFF);
        pad.middle(big(perSecond()) + " a second", middle, 20, rush ? 0xFFFFD040 : 0xFFB8B0C8);
        if (toldAt == 0 && !told.isEmpty()) toldAt = now;
        if (rush) pad.middle("Rush x7: " + (rushEnds - now + 999) / 1000 + "s", middle, 34, 0xFFFFD040);
        else if (!told.isEmpty() && now - toldAt < 4000) pad.middle(told, middle, 34, Pad.GOOD);
        pops.removeIf(pop -> now - pop.born > POP);
        for (Pop pop : pops) {
            float share = (now - pop.born) / (float) POP;
            int alpha = Math.round(255 * (1 - share * share)) << 24;
            // The game draws a text with almost no colour as a full one.
            if (alpha >>> 24 > 8) pad.big(pop.text, middle + pop.x, Math.round(height * 0.42f - 40 * share), pop.crit ? 1.7f : 1.2f, alpha | (pop.crit ? 0xFFD040 : 0xFFFFFF));
        }
        pad.text(MinerScene.isCore(depth) ? "Wormhole Core" : MinerScene.tier(depth).name(), 6, height - 34, 0xFFFFFFFF);
        pad.right("Layer " + (depth + 1), view - 6, height - 34, 0xFFB8B0C8);
        pad.bar(6, height - 23, view - 12, (run - through(depth)) / (through(depth + 1) - through(depth)), pad.scheme.accent());
        pad.item(Items.EMERALD, 6, height - 15, 11);
        pad.text(big(gems), 19, height - 13, 0xFFFFFFFF);
        if (stars > 0) {
            pad.item(Items.NETHER_STAR, 50, height - 15, 11);
            pad.text(big(stars), 63, height - 13, 0xFFFFFFFF);
        }
        pad.right("+" + big(perClick()) + " a click", view - 6, height - 13, 0xFFB8B0C8);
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
        pad.middle("+" + big(stars * 10) + "% on everything", middle, top + 43, pad.scheme.text);
        pad.middle("Start over for", middle, top + 62, pad.scheme.faint);
        pad.middle("+" + big(more) + (more == 1 ? " star" : " stars"), middle, top + 73, more > 0 ? Pad.GOOD : pad.scheme.faint);
        pad.middle("next with " + big(Math.pow(more + 1, 3) * 1e7), middle, top + 84, pad.scheme.faint);
        pad.middle("Gems, tools and", middle, top + 100, pad.scheme.faint);
        pad.middle("goals stay", middle, top + 110, pad.scheme.faint);
        pad.button(sure ? "Sure? Click again" : "Start over", left, height - 20, wide, more > 0, () -> {
            if (sure) startOver();
            sure = !sure;
        });
    }

    private static String big(double number) {
        return number < 100 && number % 1 != 0 ? "%.1f".formatted(number) : number < 1e15 ? Market.coins(number) : "%.2e".formatted(number).replace("+", "");
    }
}
