package dev.eclipse.live;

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
}
