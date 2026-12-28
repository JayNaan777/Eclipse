package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Point at an item and press the key to look it up in the auction house or the bazaar. */
final class MarketKey {
    private Event<?> attached;

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenKeyboardEvents.allowKeyPress(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, key) -> LiveMod.ask("Market key", true, () -> {
            if (key.key() != Keys.code("market_key.key", "O") || !Eclipse.CONFIG.on("market_key", true) || screen.getFocused() instanceof EditBox) return true;
            Slot slot = (Slot) ServerText.read(AbstractContainerScreen.class, "hoveredSlot", screen);
            if (slot == null || !slot.hasItem()) return true;
            String opens = Eclipse.CONFIG.get("market_key.opens", "");
            if (opens.equals("Price graph")) {
                ItemPanel.open(mc, new PriceGraph(name(slot.getItem())));
            } else if (opens.equals("Item page")) {
                ItemPanel.open(mc, new ItemPage(name(slot.getItem()), null));
            } else {
                mc.player.connection.sendCommand(command(name(slot.getItem()), opens));
            }
            return false;
        }));
    }

    private static String name(ItemStack stack) {
        return Text.plain(stack.getHoverName().getString());
    }

    // shortcut: the usual SkyBlock commands, adjust if DragSim has others
    static String command(String item, String opens) {
        // A pet's level and the stars of an upgrade are not part of its name on the market.
        String name = item.replaceFirst("^\\[Lvl \\d+] ", "").replaceFirst("^\\d+x | x\\d+$", "").strip();
        return (opens.equals("Bazaar") ? "bazaar " : "ahs ") + name;
    }
}
