package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;

/** The Eclipse menu and a way out of the game, right in the pause menu. */
final class PauseButtons {
    private Button menu;

    void tick(Minecraft mc, Runnable openMenu) {
        if (!(mc.screen instanceof PauseScreen screen) || !Eclipse.CONFIG.on("pause_buttons", true)) return;
        // F3 and Esc pause without a menu. A resized screen starts with its own buttons only.
        var widgets = Screens.getWidgets(screen);
        if (!screen.showsPauseMenu() || widgets.contains(menu)) return;
        menu = Button.builder(Component.literal("Eclipse"), pressed -> openMenu.run()).bounds(6, 6, 70, 20).build();
        widgets.add(menu);
        widgets.add(Button.builder(Component.literal("Quit game"), pressed -> mc.stop()).bounds(6, 30, 70, 20).build());
    }
}
