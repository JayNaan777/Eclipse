package dev.eclipse.live;

import java.util.Properties;

/** A game of the arcade. Its place is Pad.WIDTH wide and Pad.HEIGHT high. */
abstract class MiniGame {
    final String name;

    MiniGame(String name) {
        this.name = name;
    }

    abstract void draw(Pad pad, long now);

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
