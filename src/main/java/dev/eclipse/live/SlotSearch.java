package dev.eclipse.live;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eclipse.Eclipse;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Ctrl+F in a chest or menu: type, and everything else goes dark. It stays while you turn pages. */
final class SlotSearch {
    private static final int WIDTH = 90;
    private static final int DARK = 0xD0101018;

    private Event<?> attached;
    private EditBox box;
    private String text = "";

    void tick(Minecraft mc) {
        // The storage view has its own, and the wardrobe view shows no slots.
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen) || screen instanceof StorageView || screen instanceof WardrobeView) {
            // Between two pages there is no screen for a moment, but the menu of the server stays.
            if (mc.player == null || mc.screen == null && mc.player.containerMenu == mc.player.inventoryMenu) text = "";
            box = null;
            return;
        }
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenKeyboardEvents.allowKeyPress(screen);
        if (event == attached) return;
        attached = event;
        box = null;
        if (!text.isEmpty() && Eclipse.CONFIG.on("slot_search", true)) open(mc, screen);
        event.register((current, key) -> LiveMod.ask("Slot search", true, () -> {
            boolean typing = box != null && screen.getFocused() == box;
            if (key.key() == InputConstants.KEY_F && mc.hasControlDown() && Eclipse.CONFIG.on("slot_search", true)) {
                if (box == null) open(mc, screen);
                screen.setFocused(box);
                return false;
            }
            if (!typing) return true;
            if (key.isEscape()) {
                Screens.getWidgets(screen).remove(box);
                screen.setFocused(null);
                box = null;
                text = "";
            } else {
                box.keyPressed(key);
            }
            // Otherwise the inventory key would close the menu while you type.
            return false;
        }));
    }

    private void open(Minecraft mc, AbstractContainerScreen<?> screen) {
        int left = (int) ServerText.read(AbstractContainerScreen.class, "leftPos", screen);
        int top = (int) ServerText.read(AbstractContainerScreen.class, "topPos", screen);
        int width = (int) ServerText.read(AbstractContainerScreen.class, "imageWidth", screen);
        box = new EditBox(mc.font, left + width - WIDTH - 4, top + 2, WIDTH, 13, Component.literal("Search items"));
        box.setHint(Component.literal("Search"));
        box.setValue(text);
        box.setResponder(value -> text = value);
        Screens.getWidgets(screen).add(box);
    }

    void draw(GuiGraphicsExtractor g, Slot slot) {
        if (box == null || text.isBlank() || matches(slot.getItem(), text)) return;
        g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, DARK);
    }

    private static boolean matches(ItemStack stack, String text) {
        if (stack.isEmpty()) return false;
        var lore = stack.get(DataComponents.LORE);
        return matches(stack.getHoverName().getString(), lore == null ? List.of() : lore.lines().stream().map(Component::getString).toList(), text);
    }

    /** All words, spread over the name and the description. */
    static boolean matches(String name, List<String> lore, String text) {
        return Text.hasWords(Text.uncoloured(name + " " + String.join(" ", lore)), text);
    }
}
