package dev.eclipse.live;

import java.util.List;
import java.util.Properties;
import net.minecraft.world.item.Item;

/** A game of the arcade. Its place is Pad.WIDTH wide and Pad.HEIGHT high. */
abstract class MiniGame {
    final String name;
    final Item icon;
    /** Its table shines in this colour. */
    final int tint;

    MiniGame(String name, Item icon, int tint) {
        this.name = name;
        this.icon = icon;
        this.tint = tint;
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
