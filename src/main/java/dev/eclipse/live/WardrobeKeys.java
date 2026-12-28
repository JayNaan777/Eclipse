package dev.eclipse.live;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eclipse.Eclipse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;

/** In the wardrobe, the hotbar keys click the button of the armor set with that number. One press is one click. */
final class WardrobeKeys {
    /** "Slot 3 · Equipped". Empty armor places have the number too, but not the dot. */
    private static final Pattern BUTTON = Pattern.compile("Slot (\\d{1,2}) ·.*");

    private Event<?> attached;
    private int held = -1;

    void tick(Minecraft mc) {
        if (held != -1 && !InputConstants.isKeyDown(mc.getWindow(), held)) held = -1;
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen) || !isWardrobe(screen.getTitle().getString())) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenKeyboardEvents.allowKeyPress(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, key) -> LiveMod.ask("Wardrobe keys", true, () -> screen.getFocused() instanceof EditBox || !click(mc, screen.getMenu(), key)));
    }

    static boolean isWardrobe(String title) {
        return Text.clean(title).contains("wardrobe");
    }

    /** The wardrobe slot a button is for, or 0. */
    static int number(String button) {
        Matcher found = BUTTON.matcher(Text.uncoloured(button).strip());
        return found.matches() ? Integer.parseInt(found.group(1)) : 0;
    }

    /** Whether the key was used here, so Minecraft must not move items with it. */
    private boolean click(Minecraft mc, AbstractContainerMenu menu, KeyEvent key) {
        if (!Eclipse.CONFIG.on("wardrobe_keys", true)) return false;
        // Holding a key repeats it, which would put the armor on and off again.
        if (key.key() == held) return true;
        for (int column = 0; column < mc.options.keyHotbarSlots.length; column++) {
            if (!mc.options.keyHotbarSlots[column].matches(key)) continue;
            int wanted = column + 1;
            var slot = menu.slots.stream().filter(each -> !(each.container instanceof Inventory) && number(each.getItem().getHoverName().getString()) == wanted).findFirst().orElse(null);
            if (slot == null) return false;
            held = key.key();
            mc.gameMode.handleContainerInput(menu.containerId, slot.index, 0, ContainerInput.PICKUP, mc.player);
            return true;
        }
        return false;
    }
}
