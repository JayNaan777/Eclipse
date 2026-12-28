package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Slots of your own inventory that cannot be emptied by accident. Point at one and press the key. */
final class SlotLock {
    private static final int OFFHAND = 40;

    private final Minecraft mc;
    private final Set<Integer> locked;
    private Event<?> attached;

    SlotLock(Minecraft mc) {
        this.mc = mc;
        locked = Eclipse.CONFIG.get("slot_lock.slots", "").lines().filter(line -> line.matches("\\d{1,2}")).map(Integer::valueOf).collect(Collectors.toCollection(TreeSet::new));
    }

    void tick() {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenKeyboardEvents.allowKeyPress(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, key) -> LiveMod.ask("Slot lock", true, () -> {
            if (key.key() != Keys.code("slot_lock.key", "L") || !Eclipse.CONFIG.on("slot_lock", true) || screen.getFocused() instanceof EditBox) return true;
            int slot = own((Slot) ServerText.read(AbstractContainerScreen.class, "hoveredSlot", screen));
            if (slot == -1) return true;
            if (!locked.remove(slot)) locked.add(slot);
            Eclipse.CONFIG.set("slot_lock.slots", locked.stream().map(String::valueOf).collect(Collectors.joining("\n")));
            Eclipse.CONFIG.save();
            return false;
        }));
    }

    /** Its place in the player's inventory, or -1 for a slot of the chest or menu. */
    private static int own(Slot slot) {
        return slot != null && slot.container instanceof Inventory ? slot.getContainerSlot() : -1;
    }

    private boolean isLocked(int slot) {
        return Eclipse.CONFIG.on("slot_lock", true) && locked.contains(slot) || slot >= 36 && slot < OFFHAND && Eclipse.CONFIG.on("armor_guard", false);
    }

    boolean allowClick(int slot, int button, ContainerInput input) {
        if (mc.player == null) return true;
        var menu = mc.player.containerMenu;
        int clicked = slot >= 0 && slot < menu.slots.size() ? own(menu.getSlot(slot)) : -1;
        if (clicked != -1 && isLocked(clicked) && input != ContainerInput.CLONE) return false;
        // A number key, or the offhand key, also takes something out of that slot.
        if (input == ContainerInput.SWAP && isLocked(button)) return false;
        // A double click collects the same items from every slot.
        return input != ContainerInput.PICKUP_ALL || menu.slots.stream().noneMatch(other -> own(other) != -1 && isLocked(own(other)) && ItemStack.isSameItemSameComponents(other.getItem(), menu.getCarried()));
    }

    boolean allowDrop() {
        if (mc.player == null || !isLocked(mc.player.getInventory().getSelectedSlot())) return true;
        mc.gui.setOverlayMessage(Component.literal("This slot is locked").withColor(0xFFC46B), false);
        return false;
    }

    void beforeKeys() {
        if (mc.player == null || !Eclipse.CONFIG.on("offhand_guard", false) && !isLocked(OFFHAND) && !isLocked(mc.player.getInventory().getSelectedSlot())) return;
        while (mc.options.keySwapOffhand.consumeClick()) mc.gui.setOverlayMessage(Component.literal("The offhand key is blocked").withColor(0xFFC46B), false);
    }

    void draw(GuiGraphicsExtractor g, Slot slot) {
        int own = own(slot);
        if (own == -1 || !Eclipse.CONFIG.on("slot_lock", true) || !locked.contains(own)) return;
        // A small padlock in the corner.
        g.fill(slot.x + 1, slot.y, slot.x + 4, slot.y + 1, 0xFFFFC46B);
        g.fill(slot.x + 1, slot.y + 1, slot.x + 2, slot.y + 2, 0xFFFFC46B);
        g.fill(slot.x + 3, slot.y + 1, slot.x + 4, slot.y + 2, 0xFFFFC46B);
        g.fill(slot.x, slot.y + 2, slot.x + 5, slot.y + 5, 0xFFFFC46B);
    }

    void tooltip(ItemStack stack, List<Component> lines) {
        if (mc.player == null || locked.isEmpty() || !Eclipse.CONFIG.on("slot_lock", true)) return;
        for (int slot : locked) {
            if (slot > OFFHAND || mc.player.getInventory().getItem(slot) != stack) continue;
            lines.add(Component.literal("Locked, press " + Eclipse.CONFIG.get("slot_lock.key", "L") + " to unlock").withStyle(ChatFormatting.GOLD));
            return;
        }
    }
}
