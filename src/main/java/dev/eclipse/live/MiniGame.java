package dev.eclipse.live;

import java.util.List;
import java.util.Properties;
import net.minecraft.world.item.Item;

/** A game of the arcade. */
abstract class MiniGame {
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
