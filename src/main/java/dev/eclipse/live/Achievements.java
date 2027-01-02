package dev.eclipse.live;

import dev.eclipse.Eclipse;
import dev.eclipse.live.Trackers.Kind;
import dev.eclipse.live.Trackers.Piece;
import dev.eclipse.live.Trackers.Stats;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Medals for what you did, from what the trackers and the arcade games count for all time. */
final class Achievements {
    static final String KEY = "achievements";
    static final List<String> RANKS = List.of("Bronze", "Silver", "Gold", "Diamond", "Mythic");
    static final int[] COLOURS = {0xFFD08A52, 0xFFC8D2E0, 0xFFFFC83A, 0xFF5CE8F0, 0xFFFF7AE8};
    private static final int EVERY = 200;

    /** What the medals are counted from. */
    record Source(Function<Kind, Stats> stats, ToDoubleFunction<String> arcade, ToDoubleFunction<String> price) {
        double kills(Kind kind) {
            return stats.apply(kind).kills;
        }

        double sum(ToDoubleFunction<Stats> part) {
            return Stream.of(Kind.values()).map(stats).mapToDouble(part).sum();
        }

        Stream<Piece> found(Kind kind) {
            return Trackers.collection(kind, stats.apply(kind)).stream().filter(piece -> piece.count() > 0);
        }

        Stream<Piece> found() {
            return Stream.of(Kind.values()).filter(Kind::collects).flatMap(this::found);
        }
    }

    enum Medal {
        REVENANT("Grave digger", "Revenant bosses slain", Items.ROTTEN_FLESH, of -> of.kills(Kind.REVENANT), 10, 50, 250, 1_000, 5_000),
        VOIDGLOOM("Stare contest", "Voidgloom bosses slain", Items.ENDER_EYE, of -> of.kills(Kind.VOIDGLOOM), 10, 50, 250, 1_000, 5_000),
        VOIDBOUND("Lights out", "Voidbound bosses slain", Items.NETHER_STAR, of -> of.kills(Kind.VOIDBOUND), 10, 50, 250, 1_000, 5_000),
        DRAGONS("Dragon slayer", "Dragons defeated", Items.DRAGON_HEAD, of -> of.kills(Kind.DRAGONS), 10, 100, 500, 2_000, 10_000),
        WARDENS("Silent steps", "Wardens and Protectors defeated", Items.SCULK_SHRIEKER, of -> of.kills(Kind.WARDENS), 5, 25, 100, 500, 2_500),
        DISTURBED("Well rested", "Times The Disturbed went back to sleep", Items.SLIME_BALL, of -> of.kills(Kind.DISTURBED), 5, 25, 100, 500, 2_500),
        ORION("Stargazer", "Stars of Orion opened", Items.SPYGLASS, of -> of.kills(Kind.ORION), 5, 25, 100, 250, 1_000),
        ZEALOTS("Zealous", "Zealots killed", Items.ENDER_PEARL, of -> of.kills(Kind.ZEALOTS), 100, 1_000, 5_000, 25_000, 100_000),
        CACHES("Tomb raider", "Crypt Caches opened", Items.CHEST, of -> of.kills(Kind.CACHES), 10, 100, 500, 2_500, 10_000),
        EYES("Eye to eye", "Summoning Eyes from Zealots", Items.ENDER_EYE, of -> of.stats.apply(Kind.ZEALOTS).drops.getOrDefault("summoning eye", 0L), 1, 10, 50, 200, 1_000),
        FOUND("Collector", "Different drops found", Items.BUNDLE, of -> of.found().count(), 10, 30, 60, 100, 150),
        FULL("Completionist", "Bosses and mobs with every drop found", Items.WRITTEN_BOOK, of -> Stream.of(Kind.values()).filter(Kind::collects).filter(kind -> of.found(kind).count() == Trackers.collection(kind, new Stats()).size()).count(), 1, 2, 3, 5, 8),
        DYES("Colourful", "Dyes that dropped", Items.MAGENTA_DYE, of -> of.found().filter(piece -> piece.item().endsWith(" dye")).mapToLong(Piece::count).sum(), 1, 2, 4, 7, 12),
        JACKPOT("Jackpot", "Worth of your best drop", Items.GOLD_BLOCK, of -> of.found().mapToDouble(piece -> of.price.applyAsDouble(piece.item())).max().orElse(0), 1e6, 1e7, 5e7, 2.5e8, 1e9),
        EARNED("Big business", "Coins from everything that dropped", Items.EMERALD, of -> of.sum(stats -> stats.earned(of.price)), 1e7, 1e8, 1e9, 1e10, 1e11),
        PATIENCE("Out of luck", "Most kills between two of the same drop", Items.COBWEB, of -> of.found().mapToInt(Piece::longest).max().orElse(0), 50, 200, 500, 1_500, 5_000),
        HOURS("No life", "Hours with a tracker running", Items.CLOCK, of -> Math.floor(of.sum(stats -> stats.active) / 3_600_000), 5, 25, 100, 300, 1_000),
        MINER("To the core", "Deepest layer now in Block Miner", Items.DIAMOND_PICKAXE, of -> of.arcade.applyAsDouble("miner.depth"), 10, 25, 50, 100, 250),
        SECRETS("Nosy", "Secrets found in Block Miner", Items.SPYGLASS, of -> BlockMiner.secrets(of.arcade.applyAsDouble("miner.goals")), 1, 3, 6, 9, 13),
        DUNGEON("Delver", "Deepest floor in Dungeon Run", Items.IRON_SWORD, of -> of.arcade.applyAsDouble("dungeon.deepest"), 5, 15, 40, 70, 100),
        DEEDS("Dungeon gossip", "Secrets found in Dungeon Run", Items.LANTERN, of -> Long.bitCount((long) of.arcade.applyAsDouble("dungeon.secrets")), 1, 4, 8, 12, 16),
        HATCHES("Wrong way", "Secret floors cleared in Dungeon Run", Items.IRON_DOOR, of -> Long.bitCount((long) of.arcade.applyAsDouble("dungeon.hidden")), 1, 3, 5, 7, 10),
        ENDINGS("The end, again", "Endings seen in Dungeon Run", Items.WRITTEN_BOOK, of -> Long.bitCount((long) of.arcade.applyAsDouble("dungeon.endings")), 1, 2, 3, 5, 6),
        SNAKE("Long boy", "Points in one game of Snake", Items.LIME_WOOL, of -> of.arcade.applyAsDouble("snake.best"), 10, 20, 40, 70, 120),
        PHANTOM("Night flight", "Points in one flight of Flappy Phantom", Items.PHANTOM_MEMBRANE, of -> of.arcade.applyAsDouble("phantom.best"), 5, 15, 30, 60, 120),
        MERGE("Power of two", "Score in one game of 2048", Items.GOLD_INGOT, of -> of.arcade.applyAsDouble("merge.best"), 1_000, 4_000, 10_000, 25_000, 60_000),
        BLOCKS("Brick by brick", "Score in one game of Falling Blocks", Items.BRICKS, of -> of.arcade.applyAsDouble("blocks.best"), 1_000, 5_000, 15_000, 50_000, 150_000),
        CHIPS("High roller", "Chips you have now", Items.SUNFLOWER, of -> of.arcade.applyAsDouble("chips"), 2_500, 10_000, 50_000, 250_000, 1_000_000),
        ROCK("Rock solid", "Minutes as a rock without a break", Items.STONE, of -> Math.floor(of.arcade.applyAsDouble("rock.longest") / 60_000), 1, 5, 15, 30, 60);

        final String label;
        final String about;
        final Item icon;
        final double[] steps;
        private final ToDoubleFunction<Source> count;

        Medal(String label, String about, Item icon, ToDoubleFunction<Source> count, double... steps) {
            this.label = label;
            this.about = about;
            this.icon = icon;
            this.count = count;
            this.steps = steps;
        }

        double value(Source source) {
            return count.applyAsDouble(source);
        }

        /** How many of its steps that is, 0 for no medal. */
        int rank(double value) {
            int rank = 0;
            while (rank < steps.length && value >= steps[rank]) rank++;
            return rank;
        }

        private String key() {
            return KEY + "." + name().toLowerCase(Locale.ROOT);
        }

        /** The best one you ever had. Prices fall, and trackers can be reset. */
        int earned() {
            return Math.clamp((int) Settings.number(key(), 0), 0, steps.length);
        }
    }

    private int ticks;

    static Source source() {
        return new Source(kind -> Widget.TRACKERS.stats(kind, true), Widget.ARCADE::number, Trackers::price);
    }

    void tick(Minecraft mc, ChatAlerts alerts) {
        if (mc.player == null || ++ticks % EVERY != 0) return;
        List<String> fresh = check(source());
        if (fresh.isEmpty()) return;
        boolean first = !Eclipse.CONFIG.on(KEY + ".started", false);
        Eclipse.CONFIG.set(KEY + ".started", "true");
        Settings.save();
        if (!Eclipse.CONFIG.get(KEY + ".banner", "On").equals("On")) return;
        alerts.show(Component.literal(told(fresh, first)).withColor(0xFFC83A));
        ChatAlerts.play(mc, KEY + ".sound", "Level up");
    }

    /** Remembers the new ones, and says which those are. */
    private static List<String> check(Source source) {
        List<String> fresh = new ArrayList<>();
        for (Medal medal : Medal.values()) {
            int rank = medal.rank(medal.value(source));
            if (rank <= medal.earned()) continue;
            Eclipse.CONFIG.set(medal.key(), String.valueOf(rank));
            fresh.add(RANKS.get(rank - 1) + " medal: " + medal.label);
        }
        return fresh;
    }

    /** The first time, it is everything from before there were medals. */
    static String told(List<String> fresh, boolean first) {
        if (first && fresh.size() > 1) return "You already have " + fresh.size() + " achievements: /eclipse achievements";
        return fresh.getFirst() + (fresh.size() == 1 ? "" : " and " + (fresh.size() - 1) + " more");
    }
}
