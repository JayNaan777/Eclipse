package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

/** In the Storage menu, shows what was in the page you point at. */
final class StoragePreview {
    private static final int EDGE = 4;

    private final Storage storage;
    private Event<?> attached;

    StoragePreview(Storage storage) {
        this.storage = storage;
    }

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen) || screen instanceof StorageView || !Text.clean(screen.getTitle().getString()).equals("storage")) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenEvents.afterExtract(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, g, mouseX, mouseY, delta) -> LiveMod.guard("Storage preview", () -> draw(mc, g, screen)));
    }

    private void draw(Minecraft mc, GuiGraphicsExtractor g, AbstractContainerScreen<?> screen) {
        Slot slot = (Slot) ServerText.read(AbstractContainerScreen.class, "hoveredSlot", screen);
        if (slot == null || !slot.hasItem() || !Eclipse.CONFIG.on("storage_preview", true)) return;
        // The buttons are called like the pages they open.
        var items = storage.pages(mc).get(Text.plain(slot.getItem().getHoverName().getString()));
        int free = (int) ServerText.read(AbstractContainerScreen.class, "leftPos", screen) - 2 * EDGE;
        if (items == null || free <= 0) return;
        int height = StorageOverview.height(items);
        float scale = Math.min(1, (float) free / (StorageOverview.WIDTH + 2 * EDGE));
        g.pose().pushMatrix();
        // On the side where the item's own text is not.
        g.pose().translate(EDGE, (g.guiHeight() - height * scale) / 2);
        g.pose().scale(scale);
        g.fill(0, 0, StorageOverview.WIDTH + 2 * EDGE, height + 2 * EDGE, 0xF0101018);
        StorageOverview.items(g, mc.font, items, EDGE, EDGE, new FirstDraw(), stack -> false);
        g.pose().popMatrix();
    }
}
