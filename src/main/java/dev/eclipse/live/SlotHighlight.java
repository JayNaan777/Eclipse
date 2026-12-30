package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.lang.reflect.Field;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Colours slots: by rarity, red in your auctions where someone undercut you, green for the best RNG meter, and after a storage search what you searched for. */
final class SlotHighlight {
    private static final long LASTS = 120_000;
    // Reflection, because a mixin accessor could not be updated live.
    private static final Field LEFT;
    private static final Field TOP;

    static {
        try {
            LEFT = AbstractContainerScreen.class.getDeclaredField("leftPos");
            TOP = AbstractContainerScreen.class.getDeclaredField("topPos");
            LEFT.setAccessible(true);
            TOP.setAccessible(true);
        } catch (NoSuchFieldException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private Event<?> attached;
    private String search = "";
    private long ends;
    /** By number, because the server renews the items while you look at them. */
    private Set<Integer> undercut = Set.of();
    private int meter = -1;

    void look(String text) {
        search = text.strip();
        ends = System.nanoTime() / 1_000_000 + LASTS;
    }

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) return;
        undercut = Eclipse.CONFIG.on("undercut_slots", true) && AuctionTotal.isYours(screen) ? screen.getMenu().slots.stream().filter(slot -> !(slot.container instanceof Inventory) && isUndercut(slot.getItem())).map(slot -> slot.index).collect(Collectors.toSet()) : Set.of();
        meter = Widget.METER.slot(screen);
        // It draws them itself, over its pages.
        if (screen instanceof StorageView) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenEvents.afterBackground(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, g, mouseX, mouseY, delta) -> LiveMod.guard("Slot colours", () -> draw(screen, g)));
    }

    private static boolean isUndercut(ItemStack stack) {
        return Widget.AUCTIONS.isUndercut(Prices.name(stack), Lore.of(stack));
    }

    /** A line under each hotbar item, because the HUD comes after the items and must not cover them. */
    void drawHotbar(GuiGraphicsExtractor g, Minecraft mc) {
        if (mc.player == null || mc.player.isSpectator() || !Eclipse.CONFIG.on("rarity", true)) return;
        for (int i = 0; i < 9; i++) {
            int colour = shade(mc.player.getInventory().getItem(i), 0xFF);
            int x = g.guiWidth() / 2 - 88 + i * 20;
            if (colour != 0) g.fill(x, g.guiHeight() - 3, x + 16, g.guiHeight() - 2, colour);
        }
    }

    private static int shade(ItemStack stack, int alpha) {
        int colour = Rarity.colour(stack);
        return colour == 0 ? 0 : alpha << 24 | colour;
    }

    void draw(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g) {
        draw(screen, g, slot -> true);
    }

    void draw(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g, Predicate<Slot> wanted) {
        boolean searching = !search.isEmpty() && System.nanoTime() / 1_000_000 <= ends;
        boolean rarity = Eclipse.CONFIG.on("rarity", true);
        if (!searching && !rarity && undercut.isEmpty() && meter < 0) return;
        try {
            int left = LEFT.getInt(screen);
            int top = TOP.getInt(screen);
            for (var slot : screen.getMenu().slots) {
                if (!slot.hasItem() || !wanted.test(slot)) continue;
                boolean found = searching && Text.hasWords(Text.uncoloured(slot.getItem().getHoverName().getString()), search);
                int colour = found ? 0xFFFFC46B : slot.index == meter ? 0xFF30C050 : undercut.contains(slot.index) ? 0xFFE03030 : rarity ? shade(slot.getItem(), 0x70) : 0;
                if (colour != 0) g.fill(left + slot.x, top + slot.y, left + slot.x + 16, top + slot.y + 16, colour);
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
