package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** Opens the menu of /afk again when the server closes it. Close it yourself and it stays closed. */
final class AfkRewards {
    /** The server needs a moment before it takes the command again. */
    private static final int WAIT = 60;
    private static final int TRIES = 5;

    private Event<?> attached;
    private boolean open;
    private int ticks;
    private int tries;

    void tick(Minecraft mc) {
        if (mc.player == null || !Eclipse.CONFIG.on("afk_rewards", false)) {
            open = false;
            return;
        }
        if (mc.screen instanceof AbstractContainerScreen<?> screen && isMenu(screen.getTitle().getString())) {
            open = true;
            ticks = 0;
            tries = 0;
            // Every new screen, and every resize, comes with a fresh event.
            var event = ScreenKeyboardEvents.allowKeyPress(screen);
            if (event == attached) return;
            attached = event;
            event.register((current, key) -> {
                if (key.isEscape() || mc.options.keyInventory.matches(key)) open = false;
                return true;
            });
            return;
        }
        // Another menu, or the chat, is something you are doing.
        if (!open || mc.screen != null || ++ticks % WAIT != 0) return;
        if (++tries > TRIES) open = false;
        else mc.player.connection.sendCommand("afk");
    }

    /** "AFK Rewards · 14:57". */
    static boolean isMenu(String title) {
        return Text.plain(title).startsWith("AFK Rewards");
    }
}
