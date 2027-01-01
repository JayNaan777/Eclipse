package dev.eclipse.live;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** What an altar of the Dungeon Run gives your team until you are back in the camp. You can have each one more than once. The order is saved, so new ones go to the end. */
enum Blessing {
    EDGE("Sharp edge", Items.IRON_SWORD, "+20% harm"), SKIN("Thick skin", Items.LEATHER_CHESTPLATE, "+20% health"), THIRST("Bloodlust", Items.REDSTONE, "Your blows heal you by 10%"), SAW("Bone saw", Items.BONE, "Limbs come off x1.5"),
    LUCK("Weighted coin", Items.GOLD_NUGGET, "A wrong call may still be lucky"), GREED("Greed", Items.GOLD_INGOT, "+50% gold"), BELLY("Full belly", Items.COOKED_BEEF, "Hunger comes half as fast"), NIMBLE("Nimble feet", Items.FEATHER, "+8% to dodge"),
    HANDS("Steady hands", Items.SHIELD, "1.5x as long to block"), THORNS("Thorns", Items.CACTUS, "A quarter of each blow goes back"), QUICK("Quick mind", Items.CLOCK, "Skills come one turn sooner"), WIND("Second wind", Items.GHAST_TEAR, "+15% health after each fight"),
    PACT("Dark pact", Items.WITHER_ROSE, "+50% harm, but -25% health");

    final String label;
    final Item icon;
    final String about;

    Blessing(String label, Item icon, String about) {
        this.label = label;
        this.icon = icon;
        this.about = about;
    }

    /** How much harder a team with these strikes. */
    static double harm(int[] blessed) {
        return 1 + 0.2 * blessed[EDGE.ordinal()] + 0.5 * blessed[PACT.ordinal()];
    }
}
