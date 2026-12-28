package dev.eclipse.live;

import dev.eclipse.live.Storage.Found;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Type an item name to see which storage it was last seen in. */
final class StorageScreen extends Screen {
    private static final int ROW = 12;
    private static final int LIST_TOP = 62;
    private final Storage storage;
    private final SlotHighlight highlight;
    private final Waypoints waypoints;
    private String query = "";
    private List<Found> found = List.of();
    private int first;

    StorageScreen(Storage storage, SlotHighlight highlight, Waypoints waypoints) {
        super(Component.literal("Storage search"));
        this.storage = storage;
        this.highlight = highlight;
        this.waypoints = waypoints;
    }

    @Override
    protected void init() {
        EditBox box = new EditBox(font, width / 2 - 100, 32, 200, 20, Component.literal("Item name"));
        box.setHint(Component.literal("Item name"));
        box.setValue(query);
        box.setResponder(this::search);
        addRenderableWidget(box);
        setInitialFocus(box);
        search(query);
    }

    private void search(String text) {
        query = text;
        highlight.look(text);
        found = storage.search(minecraft, text);
        first = 0;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 14, Scheme.title());
        if (found.isEmpty()) g.centeredText(font, query.isBlank() ? "Open your storages once to fill this" : "Not found in the storages you opened", width / 2, LIST_TOP, 0xFF9A9AAE);
        else g.centeredText(font, "Click a chest to mark it in the world, right-click to forget a storage", width / 2, height - 12, 0xFF9A9AAE);
        int left = Math.max(8, width / 2 - 190);
        for (int i = first; i < Math.min(found.size(), first + rows()); i++) {
            Found hit = found.get(i);
            int y = LIST_TOP + (i - first) * ROW;
            int whereX = width - left - font.width(hit.where());
            if (mouseY >= y - 2 && mouseY < y - 2 + ROW) g.fill(left - 2, y - 2, width - left + 2, y - 2 + ROW, 0x40FFFFFF);
            g.text(font, font.plainSubstrByWidth(hit.count() + "x " + hit.item(), whereX - left - 8), left, y, 0xFFFFFFFF);
            g.text(font, hit.where(), whereX, y, 0xFF9A9AAE);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int line = (int) Math.floor((event.y() - LIST_TOP + 2) / ROW);
        if (line < 0 || line >= rows() || first + line >= found.size()) return super.mouseClicked(event, doubled);
        String where = found.get(first + line).where();
        if (event.button() == 1) {
            storage.forget(minecraft, where);
            search(query);
        } else if (event.button() == 0 && waypoints.markChest(minecraft, where)) {
            minecraft.setScreen(null);
        }
        return true;
    }

    private int rows() {
        return Math.max(1, (height - LIST_TOP - 16) / ROW);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        first = Math.clamp(first - (int) Math.signum(scrollY) * 3, 0, Math.max(0, found.size() - rows()));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
