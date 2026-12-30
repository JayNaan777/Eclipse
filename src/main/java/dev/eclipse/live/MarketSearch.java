package dev.eclipse.live;

import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Looks an item up in the auction house or the bazaar. DragSim has no command for that, so it opens the menu and writes the name on the search sign. */
final class MarketSearch {
    private static final long PATIENCE = 8000;
    /** So a menu has its items before the click. */
    private static final int PAUSE = 6;

    private String item = "";
    private boolean bazaar;
    private long until;
    /** The menu that was clicked last. Every one has another number. */
    private int clicked = -1;
    private int open;
    private int ticks;

    boolean isBusy() {
        return !item.isEmpty();
    }

    /** The bazaar when it is sold there, or else the auction house. */
    void open(Minecraft mc, String name) {
        open(mc, name, Widget.MARKET.bazaar().containsKey(Market.id(plain(name))));
    }

    void open(Minecraft mc, String name, boolean bazaar) {
        if (mc.player == null) return;
        item = plain(name);
        this.bazaar = bazaar;
        until = System.nanoTime() / 1_000_000 + PATIENCE;
        clicked = -1;
        open = -1;
        if (mc.screen instanceof AbstractContainerScreen<?>) mc.player.closeContainer();
        mc.player.connection.sendCommand(bazaar ? "bazaar" : "ah");
    }

    /** A pet's level and the stars of an upgrade are not part of its name on the market. */
    static String plain(String name) {
        return Text.plain(name).replaceFirst("^\\[Lvl \\d+] ", "").replaceFirst("^\\d+x | x\\d+$", "").strip();
    }

    void tick(Minecraft mc, long now) {
        if (item.isEmpty()) return;
        if (now > until) {
            PriceCheck.say(mc, "Could not find the search in the " + (bazaar ? "bazaar" : "auction house") + ". Please look for " + item + " yourself.");
            item = "";
            return;
        }
        if (mc.screen instanceof AbstractSignEditScreen sign && clicked >= 0) {
            SignKeys.type(sign, item);
            sign.onClose();
            item = "";
            return;
        }
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) return;
        int id = screen.getMenu().containerId;
        if (id != open) {
            open = id;
            ticks = 0;
        }
        if (ticks++ < PAUSE || id == clicked || !screen.getMenu().getCarried().isEmpty()) return;
        // The item can be right there. Then nobody has to search for it.
        if (bazaar && click(mc, screen, stack -> Prices.name(stack).equalsIgnoreCase(item))) item = "";
        else if (click(mc, screen, stack -> Prices.name(stack).contains("search")) || click(mc, screen, stack -> !bazaar && stack.is(Items.GOLD_BLOCK) && Prices.name(stack).contains("auction"))) clicked = id;
    }

    static boolean click(Minecraft mc, AbstractContainerScreen<?> screen, Predicate<ItemStack> wanted) {
        for (Slot slot : screen.getMenu().slots) {
            if (slot.container instanceof Inventory || !slot.hasItem() || !wanted.test(slot.getItem())) continue;
            mc.gameMode.handleContainerInput(screen.getMenu().containerId, slot.index, 0, ContainerInput.PICKUP, mc.player);
            return true;
        }
        return false;
    }
}
