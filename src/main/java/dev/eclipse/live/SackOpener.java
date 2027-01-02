package dev.eclipse.live;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Opens the sack an item is in, the way the pet keys pick a pet. */
final class SackOpener extends PetKeys {
    SackOpener() {
        // Nobody can set keys for it.
        super("sack_keys", "sack");
    }

    void open(Minecraft mc, String item) {
        want(item);
        mc.player.connection.sendCommand("sack");
    }

    /** DragSim writes on a sack: right click it to access stored items. */
    @Override
    int button() {
        return 1;
    }

    @Override
    boolean isMenu(String title) {
        return Text.clean(title).contains("sack");
    }

    @Override
    boolean isChoice(String item) {
        return Text.clean(item).strip().toLowerCase(Locale.ROOT).endsWith("sack");
    }

    @Override
    boolean isWanted(Slot slot, List<Slot> all, String wanted) {
        return isChoice(name(slot)) && Widget.SACKS.in(Sacks.sack(name(slot)), Lore.of(slot.getItem())).contains(wanted);
    }

    @Override
    boolean isOn(ItemStack stack) {
        return false;
    }
}
