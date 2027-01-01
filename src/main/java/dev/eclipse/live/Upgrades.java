package dev.eclipse.live;

import java.util.function.ToDoubleFunction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** What DragSim itself writes on an item: its price in a shop, and what was put into it. */
final class Upgrades {
    private Upgrades() {}

    private static CompoundTag tag(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }

    /** What a shop pays for one, or 0. */
    static double shop(ItemStack stack) {
        return tag(stack).getCompoundOrEmpty("item_data").getDoubleOr("npc_sell_price", 0);
    }

    /** What it is, whatever was put into it, such as "null_blade", or an empty text. */
    static String id(ItemStack stack) {
        return tag(stack).getCompoundOrEmpty("item_data").getStringOr("item_id", "");
    }

    /** In capitals, or an empty text. */
    static String rarity(ItemStack stack) {
        return tag(stack).getCompoundOrEmpty("item_data").getStringOr("rarity", "").replace('_', ' ');
    }

    /** What everything put into it costs, as far as the prices are known. */
    static double worth(ItemStack stack, ToDoubleFunction<String> price) {
        CompoundTag in = tag(stack).getCompoundOrEmpty("item_modifiers");
        int stars = in.getIntOr("star_level", 0);
        int residue = Math.clamp(stars, 0, 5);
        return known(price, "recombobulator 3000", in.getBooleanOr("recombobulated", false) ? 1 : 0)
            + known(price, "the art of war", in.getBooleanOr("art_of_war", false) ? 1 : 0)
            + known(price, "hot potato book", in.getIntOr("hot_potato_books", 0))
            + known(price, "golden hot potato book", in.getIntOr("golden_hot_potato_books", 0))
            // The first five stars take 1, 2, 3, 4 and 5 of it.
            + known(price, "ritual residue", residue * (residue + 1) / 2)
            + known(price, "dungeon star", Math.max(0, stars - 5));
    }

    private static double known(ToDoubleFunction<String> price, String item, int count) {
        return count <= 0 ? 0 : count * Math.max(0, price.applyAsDouble(item));
    }
}
