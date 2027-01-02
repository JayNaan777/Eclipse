package dev.eclipse.live;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** What you can wear in the Dungeon Run, one at a time. Each lies in a chest somewhere, is yours for good, and opens a door. The order is saved, so new ones go to the end. */
enum Keepsake {
    CROWN("Rusty Crown", Items.GOLDEN_HELMET, "item/golden_helmet", 0, Blessing.GREED, "Its king sat on floor 3."), SHELL("Broken Eggshell", Items.TURTLE_EGG, "item/turtle_egg", 1, Blessing.SKIN, "Something hatched on floor 13."),
    DISC("Scratched Disc", Items.MUSIC_DISC_13, "item/music_disc_13", 3, Blessing.NIMBLE, "They still want to dance on floor 23."), HEART("Heart of Ice", Items.HEART_OF_THE_SEA, "item/heart_of_the_sea", 5, Blessing.THORNS, "It pulls you to floor 34.");

    final String label;
    final Item icon;
    final String picture;
    /** The first place with it in its chests. All below have it too. */
    final int from;
    /** What you have for as long as you wear it. */
    final Blessing gives;
    final String about;

    Keepsake(String label, Item icon, String picture, int from, Blessing gives, String about) {
        this.label = label;
        this.icon = icon;
        this.picture = picture;
        this.from = from;
        this.gives = gives;
        this.about = about;
    }
}
