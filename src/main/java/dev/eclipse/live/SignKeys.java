package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.font.TextFieldHelper;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;

/** Enter finishes a sign, for servers that ask for a number or a name on one. */
final class SignKeys {
    private Event<?> attached;

    /** Replaces the line you are on. */
    static void type(AbstractSignEditScreen sign, String text) {
        var field = (TextFieldHelper) ServerText.read(AbstractSignEditScreen.class, "signField", sign);
        field.selectAll();
        field.insertText(text);
    }

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof AbstractSignEditScreen screen)) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenKeyboardEvents.allowKeyPress(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, key) -> LiveMod.ask("Sign Enter", true, () -> {
            // With shift it stays the key for the next line.
            if (!key.isConfirmation() || key.hasShiftDown() || !Eclipse.CONFIG.on("sign_enter", false)) return true;
            screen.onClose();
            return false;
        }));
    }
}
