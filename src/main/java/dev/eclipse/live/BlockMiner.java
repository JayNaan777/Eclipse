package dev.eclipse.live;

import java.util.List;
import java.util.Properties;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Click a block to mine it, and buy helpers that mine on their own while the game runs. */
final class BlockMiner extends MiniGame {
    private record Helper(String name, Item item, double cost, double perSecond) {}

    private static final List<Helper> HELPERS = List.of(new Helper("Pickaxe", Items.IRON_PICKAXE, 50, 0), new Helper("Silverfish", Items.INFESTED_STONE, 15, 0.2), new Helper("Miner", Items.EMERALD, 100, 1), new Helper("Creeper", Items.CREEPER_HEAD, 1100, 8),
        new Helper("Golem", Items.IRON_BLOCK, 12_000, 47), new Helper("TNT cart", Items.TNT_MINECART, 130_000, 260), new Helper("Beacon", Items.BEACON, 1.4e6, 1400), new Helper("Dragon", Items.DRAGON_HEAD, 20e6, 7800));
    /** One further for every hundred times as many. */
    private static final List<Item> BLOCKS = List.of(Items.STONE, Items.COAL_ORE, Items.IRON_ORE, Items.GOLD_ORE, Items.DIAMOND_ORE, Items.EMERALD_ORE, Items.ANCIENT_DEBRIS, Items.CRYING_OBSIDIAN);

    double blocks;
    private double all;
    final int[] bought = new int[HELPERS.size()];
    private long clicked;
    private long last;

    BlockMiner() {
        super("Block Miner", Items.DIAMOND_PICKAXE, 0x5A7AA0);
    }

    @Override
    void load(Properties saved) {
        blocks = number(saved, "miner.blocks", 0);
        all = Math.max(blocks, number(saved, "miner.all", 0));
        for (int i = 0; i < bought.length; i++) bought[i] = (int) Math.min(5000, number(saved, "miner.helper" + i, 0));
    }

    @Override
    void save(Properties saved) {
        saved.setProperty("miner.blocks", Double.toString(blocks));
        saved.setProperty("miner.all", Double.toString(all));
        for (int i = 0; i < bought.length; i++) saved.setProperty("miner.helper" + i, Integer.toString(bought[i]));
    }

    double perSecond() {
        double sum = 0;
        for (int i = 0; i < bought.length; i++) sum += bought[i] * HELPERS.get(i).perSecond;
        return sum;
    }

    /** Each one costs more than the last. Better pickaxes help every click, so they get dear faster. */
    double cost(int helper) {
        return Math.ceil(HELPERS.get(helper).cost * Math.pow(helper == 0 ? 1.5 : 1.15, bought[helper]));
    }

    /** A pickaxe also digs with a little of what the helpers do. */
    double perClick() {
        return 1 + bought[0] * (1 + perSecond() * 0.02);
    }

    void mine(double count) {
        blocks = Math.min(1e200, blocks + count);
        all = Math.min(1e200, all + count);
    }

    void buy(int helper) {
        double cost = cost(helper);
        if (blocks < cost) return;
        blocks -= cost;
        bought[helper]++;
    }

    @Override
    void tick(long now) {
        // A pause of the computer is not time to mine.
        if (last != 0) mine(perSecond() * Math.min(now - last, 1000) / 1000);
        last = now;
    }

    @Override
    void draw(Pad pad, long now) {
        pad.middle(Market.coins(Math.floor(blocks)) + " blocks", 40, 6, pad.scheme.text);
        pad.middle(short1(perSecond()) + " a second", 40, 18, pad.scheme.faint);
        float size = now - clicked < 80 ? 54 : pad.over(8, 40, 64, 64) ? 66 : 62;
        int kind = Math.min(BLOCKS.size() - 1, (int) (Math.log10(Math.max(1, all)) / 2));
        pad.item(BLOCKS.get(kind), 40 - size / 2, 72 - size / 2, size);
        pad.spot(8, 40, 64, 64, () -> {
            clicked = now;
            mine(perClick());
            pad.play(SoundEvents.STONE_HIT, 0.4f, 0.9f + 0.2f * (float) Math.random());
        });
        pad.middle("+" + short1(perClick()) + " a click", 40, 112, pad.scheme.faint);
        for (int i = 0; i < HELPERS.size(); i++) {
            Helper helper = HELPERS.get(i);
            int number = i;
            int y = 3 + i * 19;
            boolean can = blocks >= cost(i);
            pad.fill(82, y, 114, 18, can && pad.over(82, y, 114, 18) ? pad.scheme.over : pad.scheme.card);
            pad.item(helper.item, 84, y + 2, 14);
            pad.text(helper.name, 101, y + 1, can ? pad.scheme.text : pad.scheme.faint);
            pad.text(Market.coins(cost(i)), 101, y + 10, can ? pad.scheme.accent() : pad.scheme.faint);
            pad.right(String.valueOf(bought[i]), 193, y + 5, pad.scheme.faint);
            pad.spot(82, y, 114, 18, () -> buy(number));
        }
    }

    private static String short1(double number) {
        return number < 100 && number % 1 != 0 ? "%.1f".formatted(number) : Market.coins(number);
    }
}
