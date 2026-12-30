package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** Wherever the mouse is free, a click on some tiles opens a screen. */
final class TileClicks {
    private Event<?> attached;

    void tick(Minecraft mc) {
        Screen screen = mc.screen;
        if (!(screen instanceof ChatScreen) && !(screen instanceof AbstractContainerScreen<?>)) return;
        var event = ScreenEvents.afterExtract(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, g, mouseX, mouseY, delta) -> LiveMod.guard("Tile clicks", () -> {
            Widget tile = tile(mc, screen, mouseX, mouseY);
            if (tile != null) g.outline(tile.x(screen.width) - 1, tile.y(screen.height) - 1, tile.width + 2, tile.height + 2, 0xFFFFFFFF);
        }));
        ScreenMouseEvents.allowMouseClick(screen).register((current, click) -> LiveMod.ask("Tile clicks", true, () -> {
            Widget tile = click.button() == 0 ? tile(mc, screen, click.x(), click.y()) : null;
            if (tile == null) return true;
            // Not before this click is through with the old screen.
            mc.schedule(() -> open(mc, tile));
            return false;
        }));
    }

    private static void open(Minecraft mc, Widget tile) {
        if (mc.player == null) return;
        // The server has to know that you left its menu.
        if (mc.screen instanceof AbstractContainerScreen<?>) mc.player.closeContainer();
        mc.setScreen(tile == Widget.PARTY ? new PartyScreen(null) : Widget.ARCADE.screen(tile.label));
    }

    /** The one you see under the mouse, or null. */
    private static Widget tile(Minecraft mc, Screen screen, double mouseX, double mouseY) {
        if (mc.options.hideGui || mc.getDebugOverlay().showDebugScreen() || !Eclipse.CONFIG.on("hud.tiles", true) || screen.getChildAt(mouseX, mouseY).isPresent()) return null;
        // With an item on the mouse, a click beside the window throws it away.
        if (screen instanceof AbstractContainerScreen<?> chest && (!chest.getMenu().getCarried().isEmpty() || isOver(chest, mouseX, mouseY))) return null;
        for (Widget widget : Widget.values()) if ((widget.game || widget == Widget.PARTY) && widget.shown() && !widget.empty() && widget.isAt(mouseX, mouseY, screen.width, screen.height)) return widget;
        return null;
    }

    private static boolean isOver(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        double dx = mouseX - (int) ServerText.read(AbstractContainerScreen.class, "leftPos", screen);
        double dy = mouseY - (int) ServerText.read(AbstractContainerScreen.class, "topPos", screen);
        return dx >= 0 && dy >= 0 && dx < (int) ServerText.read(AbstractContainerScreen.class, "imageWidth", screen) && dy < (int) ServerText.read(AbstractContainerScreen.class, "imageHeight", screen);
    }
}
