package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/** A slot tied to a hotbar slot: a shift-click on either swaps the two. */
final class SlotBinds {
    static final String LINES = "slot_binds.lines";
    private static final int HOTBAR = 9;
    private static final int COLOUR = 0xFF66CCFF;
    private static final int OWN = 36;

    /** From a slot of the inventory to one of the hotbar. Several can share one. */
    private final Map<Integer, Integer> binds;
    private int from = -1;
    private Event<?> attached;

    SlotBinds() {
        binds = parse(Eclipse.CONFIG.get("slot_binds.slots", ""));
    }

    /** Lines such as "12>3". Lines someone broke by hand are left out. */
    static Map<Integer, Integer> parse(String saved) {
        Map<Integer, Integer> binds = new TreeMap<>();
        saved.lines().filter(line -> line.matches("\\d{1,2}>\\d")).map(line -> line.split(">")).forEach(pair -> {
            int slot = Integer.parseInt(pair[0]);
            int hotbar = Integer.parseInt(pair[1]);
            if (slot >= HOTBAR && slot < OWN && hotbar < HOTBAR) binds.put(slot, hotbar);
        });
        return binds;
    }

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof InventoryScreen screen)) {
            from = -1;
            return;
        }
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenKeyboardEvents.allowKeyPress(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, key) -> LiveMod.ask("Slot binds", true, () -> {
            if (key.key() != Keys.code("slot_binds.key", "K") || !Eclipse.CONFIG.on("slot_binds", true) || screen.getFocused() instanceof EditBox) return true;
            int slot = own((Slot) ServerText.read(AbstractContainerScreen.class, "hoveredSlot", screen));
            if (slot == -1) return true;
            press(slot);
            return false;
        }));
        ScreenEvents.afterExtract(screen).register((current, g, mouseX, mouseY, delta) -> LiveMod.guard("Slot binds", () -> lines(g, screen, mouseX, mouseY)));
    }

    private void lines(GuiGraphicsExtractor g, InventoryScreen screen, int mouseX, int mouseY) {
        String lines = Eclipse.CONFIG.get(LINES, "All");
        if (lines.equals("Off") || !Eclipse.CONFIG.on("slot_binds", true)) return;
        int left = (int) ServerText.read(AbstractContainerScreen.class, "leftPos", screen) + 8;
        int top = (int) ServerText.read(AbstractContainerScreen.class, "topPos", screen) + 8;
        Map<Integer, Slot> slots = new HashMap<>();
        for (Slot slot : screen.getMenu().slots) if (own(slot) != -1) slots.put(own(slot), slot);
        int pointed = own((Slot) ServerText.read(AbstractContainerScreen.class, "hoveredSlot", screen));
        binds.forEach((slot, hotbar) -> {
            boolean here = pointed == slot || pointed == hotbar;
            if (!here && !lines.equals("All")) return;
            Slot a = slots.get(slot);
            Slot b = slots.get(hotbar);
            // The others step back while you point at one.
            line(g, left + a.x, top + a.y, left + b.x, top + b.y, here || pointed == -1 ? COLOUR : COLOUR & 0x60FFFFFF);
        });
        // The one you are making follows the mouse.
        if (from != -1) line(g, left + slots.get(from).x, top + slots.get(from).y, mouseX, mouseY, COLOUR);
    }

    private static void line(GuiGraphicsExtractor g, float x, float y, float toX, float toY, int colour) {
        g.pose().pushMatrix();
        g.pose().translate(x, y).rotate((float) Math.atan2(toY - y, toX - x)).translate(0, -0.5f);
        g.fill(0, 0, Math.round((float) Math.hypot(toX - x, toY - y)), 1, colour);
        g.pose().popMatrix();
        for (float[] end : new float[][] {{x, y}, {toX, toY}}) g.fill((int) end[0] - 1, (int) end[1] - 1, (int) end[0] + 2, (int) end[1] + 2, colour);
    }

    private void press(int slot) {
        if (from != -1 && from < HOTBAR != slot < HOTBAR) {
            binds.put(Math.max(from, slot), Math.min(from, slot));
            from = -1;
        } else if (binds.remove(slot) == null) {
            // The same slot again gives up, another one starts over.
            from = from == slot ? -1 : slot;
            return;
        }
        Eclipse.CONFIG.set("slot_binds.slots", binds.entrySet().stream().map(bind -> bind.getKey() + ">" + bind.getValue()).collect(Collectors.joining("\n")));
        Eclipse.CONFIG.save();
    }

    private static int own(Slot slot) {
        return slot != null && slot.container instanceof Inventory && slot.getContainerSlot() < OWN ? slot.getContainerSlot() : -1;
    }

    /** Whether Minecraft may still do what the click says. */
    boolean allowClick(Minecraft mc, int slot, ContainerInput input) {
        if (input != ContainerInput.QUICK_MOVE || !(mc.screen instanceof InventoryScreen) || !Eclipse.CONFIG.on("slot_binds", true)) return true;
        var menu = mc.player.containerMenu;
        int clicked = slot >= 0 && slot < menu.slots.size() ? own(menu.getSlot(slot)) : -1;
        int bound = clicked < HOTBAR ? binds.entrySet().stream().filter(bind -> bind.getValue() == clicked).map(Map.Entry::getKey).findFirst().orElse(-1) : clicked;
        if (!binds.containsKey(bound)) return true;
        for (Slot other : menu.slots) {
            if (own(other) != bound) continue;
            // Goes through the slot lock like any other click.
            mc.gameMode.handleContainerInput(menu.containerId, other.index, binds.get(bound), ContainerInput.SWAP, mc.player);
        }
        return false;
    }

    /** The number of the hotbar slot, or a frame around the one you started from. */
    void draw(Minecraft mc, GuiGraphicsExtractor g, Slot slot) {
        int own = own(slot);
        if (own == -1 || !(mc.screen instanceof InventoryScreen) || !Eclipse.CONFIG.on("slot_binds", true)) return;
        if (own == from) g.outline(slot.x, slot.y, 16, 16, COLOUR);
        if (binds.containsKey(own)) g.text(mc.font, String.valueOf(binds.get(own) + 1), slot.x + 11, slot.y, COLOUR);
    }
}
