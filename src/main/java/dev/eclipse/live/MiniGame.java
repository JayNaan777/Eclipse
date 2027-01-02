package dev.eclipse.live;

import java.util.List;
import java.util.Properties;
import net.minecraft.world.item.Item;

/** A game of the arcade. */
abstract class MiniGame {
    /** How a score is written. */
    enum Kind { COUNT, BIG, PERCENT, TIME;

        String text(double score) {
            return switch (this) {
                case COUNT -> "%,d".formatted((long) score);
                case BIG -> score < 10_000 ? "%,d".formatted((long) score) : BlockMiner.big(score);
                case PERCENT -> "%.1f%%".formatted(score);
                case TIME -> RockSimulator.time(score);
            };
        }
    }

    /** Your best for one of the leaderboards, which the database knows by its key. The tab is a short title. */
    record Score(String board, String tab, String title, Kind kind, double value) {}

    final String name;
    final Item icon;
    /** Its table shines in this colour. */
    final int tint;
    /** How much place it takes. */
    int width = Pad.WIDTH;
    int height = Pad.HEIGHT;

    MiniGame(String name, Item icon, int tint) {
        this.name = name;
        this.icon = icon;
        this.tint = tint;
    }

    /** There is so much room on the screen. Most games are always the same size. */
    void fit(int wide, int high) {}

    /** For the games that are as big as the screen lets them. */
    void grow(int wide, int high) {
        width = Math.clamp(wide, 290, 620);
        height = Math.clamp(high, 190, 390);
    }

    /** Whether there is nothing else on the screen. */
    boolean alone() {
        return false;
    }

    abstract void draw(Pad pad, long now);

    /** For its tile, two short lines. */
    abstract List<String> info();

    /** What you can be the best at, always the same ones in the same order. */
    List<Score> scores() {
        return List.of();
    }

    /** 20 times a second, also while nobody looks. */
    void tick(long now) {}

    void key(int key) {}

    void load(Properties saved) {}

    void save(Properties saved) {}

    /** A saved number, or the fallback when it is missing or broken by hand. */
    static double number(Properties saved, String key, double fallback) {
        try {
            double number = Double.parseDouble(saved.getProperty(key, ""));
            return number >= 0 && number < 1e300 ? number : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
