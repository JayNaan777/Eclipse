package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.world.item.Items;

/** After /afk it keeps you there: back to the Village first when you are elsewhere, and again after a lost connection. Close the menu yourself and it ends. */
final class AutoAfk {
    static final String KEY = "auto_afk";
    /** The server needs a moment before it takes the command again, and you to arrive. */
    private static final int WAIT = 60;
    private static final int TRIES = 10;

    private Event<?> attached;
    private boolean on;
    private int ticks;
    private int tries;

    boolean on() {
        return on;
    }

    void tick(Minecraft mc) {
        // You left the server yourself.
        if (!Eclipse.CONFIG.on(KEY, true) || mc.level == null && (mc.screen instanceof TitleScreen || mc.screen instanceof JoinMultiplayerScreen)) on = false;
        if (mc.player == null) {
            ticks = tries = 0;
            return;
        }
        if (mc.screen instanceof AbstractContainerScreen<?> screen && isMenu(screen.getTitle().getString())) {
            on = Eclipse.CONFIG.on(KEY, true);
            ticks = tries = 0;
            // Every new screen, and every resize, comes with a fresh event.
            var event = ScreenKeyboardEvents.allowKeyPress(screen);
            if (event == attached) return;
            attached = event;
            event.register((current, key) -> LiveMod.ask("Auto AFK", true, () -> {
                if (key.isEscape() || mc.options.keyInventory.matches(key)) on = false;
                return true;
            }));
            return;
        }
        // Another menu, or the chat, is something you are doing.
        if (!on || mc.screen != null || ++ticks % WAIT != 0) return;
        if (++tries <= TRIES) {
            // Goes through typed like one of your own.
            mc.player.connection.sendCommand("afk");
            return;
        }
        on = false;
        PriceCheck.say(mc, "Auto AFK stopped, because /afk did not open. Type it to try again.");
    }

    /** The command to send in place of the typed one. */
    String typed(Minecraft mc, String command) {
        if (!command.strip().equalsIgnoreCase("afk") || !Eclipse.CONFIG.on(KEY, true) || !Market.isDragSim(mc)) return command;
        if (!on) tries = 0;
        on = true;
        ticks = 0;
        return inVillage(Widget.INFO.area()) ? command : "hub";
    }

    /** An unknown area counts, or it would go to the hub forever. */
    static boolean inVillage(String area) {
        return area.isEmpty() || Text.plain(area).equalsIgnoreCase("Village");
    }

    void clicked(Minecraft mc, int slot) {
        var menu = mc.player.containerMenu;
        if (mc.screen instanceof AbstractContainerScreen<?> screen && isMenu(screen.getTitle().getString()) && slot >= 0 && slot < menu.slots.size() && menu.getSlot(slot).getItem().is(Items.BARRIER)) on = false;
    }

    /** "AFK Rewards · 14:57". */
    static boolean isMenu(String title) {
        return Text.plain(title).startsWith("AFK Rewards");
    }
}
