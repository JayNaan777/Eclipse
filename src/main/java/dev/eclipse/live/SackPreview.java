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

/** Shows what is in the sack you point at, like a page of /pv. A tile, which is only there meanwhile. */
final class SackPreview {
    static final String SHOWN = "sack_preview.items";
    static final List<String> CHOICES = List.of("What I have", "All that fit in it");
    private static final int EDGE = 4;
    private static final int HEADING = 12;
    private static final int SLOT = 18;
    static final int WIDTH = StorageOverview.WIDTH + 2 * EDGE;
    /** With less room beside the menu, nobody could see anything there. */
    private static final int SMALLEST = 50;

    private static String title = "Sack preview";
    private static String note = "";
    private static List<String> items;
    /** Whether those are made up, and how many of each too. */
    private static boolean made;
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
        Widget tile = Widget.SACK_PREVIEW;
        if (!tile.shown() || !tile.isHere() || !(ServerText.read(AbstractContainerScreen.class, "hoveredSlot", screen) instanceof Slot slot) || !slot.hasItem()) return;
        String name = Text.plain(slot.getItem().getHoverName().getString());
        String sack = Prices.name(name);
        if (!sack.endsWith(" sack")) return;
        var fits = Widget.SACKS.in(sack, Lore.of(slot.getItem()));
        title = name;
        made = false;
        items = fits.stream().filter(item -> Widget.SACKS.of(item) > 0 || Eclipse.CONFIG.get(SHOWN, "").equals(CHOICES.getLast())).toList();
        note = !items.isEmpty() ? "" : fits.isEmpty() ? "Open it once to fill this" : "You have nothing in it";
        // It changes between two ticks.
        tile.style(mc);
        float room = Math.min(1, Math.min((g.guiWidth() - 2f * EDGE) / tile.width, (g.guiHeight() - 2f * EDGE) / tile.height));
        // Beside the menu, on the side where the item's own text is not, until you move it.
        int free = (int) ServerText.read(AbstractContainerScreen.class, "leftPos", screen) - 2 * EDGE;
        boolean beside = !tile.isMoved() && free >= SMALLEST;
        if (beside) room = Math.min(room, (float) free / tile.width);
        int left = beside ? EDGE : Math.clamp(tile.x(g.guiWidth()), EDGE, Math.max(EDGE, (int) (g.guiWidth() - tile.width * room) - EDGE));
        int top = beside ? (int) (g.guiHeight() - tile.height * room) / 2 : Math.clamp(tile.y(g.guiHeight()), EDGE, Math.max(EDGE, (int) (g.guiHeight() - tile.height * room) - EDGE));
        // Over the items of the menu, if that is where you want it.
        g.nextStratum();
        if (!tile.look().behind().equals(TileLook.NONE)) g.fill(left, top, left + Math.round(tile.width * room), top + Math.round(tile.height * room), 0xB0101018);
        tile.draw(g, mc, left, top, room);
    }

    /** Something to see in Move HUD before you looked at a sack. */
    static void example(boolean wanted) {
        if (wanted ? items != null || Widget.CATALOG.isEmpty() : !made) return;
        made = wanted;
        title = wanted ? "Dragon Sack" : "Sack preview";
        items = wanted ? Widget.CATALOG.search("dragon").stream().limit(27).toList() : null;
    }

    /** Before a sack was looked at, there is room for three rows. */
    static int height() {
        return HEADING + (items == null ? 3 : Math.max(1, (items.size() + 8) / 9)) * SLOT + 2 * EDGE;
    }

    /** The last sack you looked at. */
    static void drawItems(GuiGraphicsExtractor g, Minecraft mc, Tint accent, Tint text) {
        accent.text(g, mc.font, mc.font.plainSubstrByWidth(title, StorageOverview.WIDTH), EDGE, EDGE);
        if (!note.isEmpty()) text.text(g, mc.font, note, EDGE, EDGE + HEADING);
        FirstDraw pictures = new FirstDraw();
        for (int i = 0; note.isEmpty() && i < (height() - HEADING - 2 * EDGE) / SLOT * 9; i++) {
            int x = EDGE + i % 9 * SLOT;
            int y = EDGE + HEADING + i / 9 * SLOT;
            g.fill(x, y, x + SLOT - 1, y + SLOT - 1, 0x30FFFFFF);
            if (items == null || i >= items.size()) continue;
            ItemStack stack = Widget.CATALOG.stack(items.get(i));
            long count = made ? 5 + i * 37 : Widget.SACKS.of(items.get(i));
            if (!pictures.allows(stack)) continue;
            if (count > 0) Rarity.draw(g, stack, x, y);
            g.fakeItem(stack, x, y);
            if (count > 0) count(g, mc, DamageNumbers.compact(count), x + SLOT - 1, y + SLOT - 1);
            else g.fill(x, y, x + SLOT - 1, y + SLOT - 1, 0xA0101018);
        }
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
