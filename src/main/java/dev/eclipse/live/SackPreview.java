package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Shows what is in the sack you point at, like a page of /pv. */
final class SackPreview {
    static final String KEY = "sack_preview";
    static final String SHOWN = KEY + ".items";
    static final List<String> CHOICES = List.of("What I have", "All that fit in it");
    private static final int EDGE = 4;
    private static final int HEADING = 12;
    private static final int SLOT = 18;

    private Event<?> attached;

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenEvents.afterExtract(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, g, mouseX, mouseY, delta) -> LiveMod.guard("Sack preview", () -> draw(mc, g, screen)));
    }

    private static void draw(Minecraft mc, GuiGraphicsExtractor g, AbstractContainerScreen<?> screen) {
        if (!Eclipse.CONFIG.on(KEY, true) || !(ServerText.read(AbstractContainerScreen.class, "hoveredSlot", screen) instanceof Slot slot) || !slot.hasItem()) return;
        String title = Text.plain(slot.getItem().getHoverName().getString());
        String sack = Prices.name(title);
        if (!sack.endsWith(" sack")) return;
        int free = (int) ServerText.read(AbstractContainerScreen.class, "leftPos", screen) - 2 * EDGE;
        if (free <= 0) return;
        Widget.CATALOG.want();
        var fits = Widget.SACKS.in(sack, Lore.of(slot.getItem()));
        List<String> items = fits.stream().filter(item -> Widget.SACKS.of(item) > 0 || Eclipse.CONFIG.get(SHOWN, "").equals(CHOICES.getLast())).toList();
        int width = StorageOverview.WIDTH + 2 * EDGE;
        int height = HEADING + Math.max(1, (items.size() + 8) / 9) * SLOT + 2 * EDGE;
        float scale = Math.min(1, Math.min((float) free / width, (g.guiHeight() - 2f * EDGE) / height));
        g.pose().pushMatrix();
        // On the side where the item's own text is not.
        g.pose().translate(EDGE, (g.guiHeight() - height * scale) / 2);
        g.pose().scale(scale);
        g.fill(0, 0, width, height, 0xF0101018);
        g.text(mc.font, mc.font.plainSubstrByWidth(title, StorageOverview.WIDTH), EDGE, EDGE, Scheme.title());
        if (items.isEmpty()) g.text(mc.font, fits.isEmpty() ? "Open it once to fill this" : "You have nothing in it", EDGE, EDGE + HEADING, 0xFF9A9AAE);
        FirstDraw pictures = new FirstDraw();
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = Widget.CATALOG.stack(items.get(i));
            long count = Widget.SACKS.of(items.get(i));
            int x = EDGE + i % 9 * SLOT;
            int y = EDGE + HEADING + i / 9 * SLOT;
            g.fill(x, y, x + SLOT - 1, y + SLOT - 1, 0x30FFFFFF);
            if (!pictures.allows(stack)) continue;
            if (count > 0) Rarity.draw(g, stack, x, y);
            g.fakeItem(stack, x, y);
            if (count > 0) count(g, mc, DamageNumbers.compact(count), x + SLOT - 1, y + SLOT - 1);
            else g.fill(x, y, x + SLOT - 1, y + SLOT - 1, 0xA0101018);
        }
        g.pose().popMatrix();
    }

    /** In the corner, as small as it has to be to stay in its slot. */
    private static void count(GuiGraphicsExtractor g, Minecraft mc, String text, int right, int bottom) {
        float scale = Math.min(1, (SLOT - 1f) / mc.font.width(text));
        g.pose().pushMatrix();
        g.pose().translate(right, bottom).scale(scale);
        g.text(mc.font, text, -mc.font.width(text), -8, 0xFFFFFFFF);
        g.pose().popMatrix();
    }
}
