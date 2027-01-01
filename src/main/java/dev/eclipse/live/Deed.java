package dev.eclipse.live;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The secrets of the Dungeon Run. Until you did one, you only see its hint. The order is saved, so new ones go to the end. */
enum Deed {
    HEAD("Off with its head", Items.SKELETON_SKULL, "One clean cut"), KNIGHT("Only a flesh wound", Items.BONE, "All but its life"), BLIND("Who needs eyes", Items.ENDER_EYE, "Feel your way down"), CRAWL("Ankle biter", Items.LEATHER_BOOTS, "Win on your belly"),
    BOOKS("Well read", Items.WRITTEN_BOOK, "Let the books win"), STRONG("Cannot read", Items.MACE, "No help for a boss"), ALONE("Lone wolf", Items.WOLF_SPAWN_EGG, "A boss, just you"), DIET("On a diet", Items.ROTTEN_FLESH, "Eat nothing"),
    COIN("Fortune teller", Items.GOLD_NUGGET, "Three times lucky"), UNHURT("Untouched", Items.FEATHER, "Three, no scratch"), PACT("Signed in blood", Items.WITHER_ROSE, "A dark gift"), SELF("Not my fault", Items.POISONOUS_POTATO, "It dies by itself"),
    RICH("Dragon's hoard", Items.GOLD_BLOCK, "Do not go shopping"), COWARD("Live another day", Items.RABBIT_FOOT, "Run, run and run"), WALL("Hard head", Items.BRICK, "There is a wall"), HEN("Chicken dinner", Items.COOKED_CHICKEN, "A boss for a hen");

    final String label;
    final Item icon;
    final String hint;

    Deed(String label, Item icon, String hint) {
        this.label = label;
        this.icon = icon;
        this.hint = hint;
    }
}
