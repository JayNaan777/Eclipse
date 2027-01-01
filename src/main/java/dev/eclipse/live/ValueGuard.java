package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

/** Asks before something valuable is thrown away or sold to a shop. The second try within a few seconds goes through. */
final class ValueGuard {
    static final String KEY = "value_guard";
    static final String LEAST = "value_guard.least";
    private static final long ASKS = 5_000;
    /** A key that is held tries again after half a second, and then all the time. That is not a second press. */
    private static final long HELD = 700;
    /** The slot of a click next to the menu, which drops what the mouse holds. */
    private static final int OUTSIDE = -999;
    private static ItemStack asked = ItemStack.EMPTY;
    private static long until;
    private static long tried;

    private ValueGuard() {}

    static boolean allowClick(Minecraft mc, int slot, ContainerInput input) {
        if (mc.player == null || !Eclipse.CONFIG.on(KEY, false)) return true;
        var menu = mc.player.containerMenu;
        ItemStack stack = slot == OUTSIDE && input == ContainerInput.PICKUP ? menu.getCarried() : slot >= 0 && slot < menu.slots.size() && menu.getSlot(slot).container instanceof Inventory && (input == ContainerInput.THROW || isShop(menu)) ? menu.getSlot(slot).getItem() : ItemStack.EMPTY;
        return allow(mc, stack);
    }

    static boolean allowDrop(Minecraft mc) {
        return mc.player == null || !Eclipse.CONFIG.on(KEY, false) || allow(mc, mc.player.getInventory().getSelectedItem());
    }

    private static boolean allow(Minecraft mc, ItemStack stack) {
        double worth = Widget.PRICES.of(stack);
        if (worth < least()) return true;
        long now = System.nanoTime() / 1_000_000;
        boolean same = isAsked(stack);
        boolean held = now - tried < HELD;
        tried = now;
        if (same) return !held;
        asked = stack.copy();
        until = now + ASKS;
        ChatAlerts.play(mc, "value_guard.sound", "Pling");
        // Behind a menu, the item itself says it.
        mc.gui.setOverlayMessage(Component.literal(stack.getHoverName().getString() + " is worth " + Market.coins(worth) + ". Press again to let it go").withColor(0xFFC46B), false);
        return false;
    }

    static void tooltip(ItemStack stack, List<Component> lines) {
        if (isAsked(stack)) lines.add(Component.literal("Worth " + Market.coins(Widget.PRICES.of(stack)) + ". Click again to let it go").withStyle(ChatFormatting.RED));
    }

    private static boolean isAsked(ItemStack stack) {
        return !asked.isEmpty() && System.nanoTime() / 1_000_000 < until && ItemStack.matches(asked, stack);
    }

    private static double least() {
        double least = Text.amount(Eclipse.CONFIG.get(LEAST, "1m"));
        // What can not be read as coins would ask for everything, or for nothing.
        return least > 0 ? least : 1_000_000;
    }

    /** In a shop, a click on something of yours sells it. Only shops have a button to buy it back. */
    private static boolean isShop(AbstractContainerMenu menu) {
        return menu.slots.stream().filter(slot -> !(slot.container instanceof Inventory) && slot.hasItem()).anyMatch(slot -> isBuyback(slot.getItem().getHoverName().getString(), Lore.of(slot.getItem())));
    }

    static boolean isBuyback(String name, List<String> lore) {
        return Stream.concat(Stream.of(name), lore.stream()).map(line -> Text.plain(line).toLowerCase(Locale.ROOT)).anyMatch(line -> line.contains("buyback") || line.contains("buy back") || line.strip().equals("sell item"));
    }
}
