package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** All items beside your inventory, with a search box. A click opens the page of an item. */
final class ItemPanel {
    private static final int CELL = 18;
    private static final int GAP = 6;
    private static final int MOST_COLUMNS = 9;
    /** Fewer would be a strip nobody can use. */
    private static final int LEAST_COLUMNS = 3;
    /** The effects Minecraft itself draws to the right of the inventory. */
    private static final int EFFECTS = 124;

    private Event<?> attached;
    private EditBox box;
    private Grid grid;
    private String text = "";
    private int firstRow;

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen) || screen instanceof StorageView || screen instanceof WardrobeView || !Eclipse.CONFIG.on("item_list", true) || Widget.CATALOG.isEmpty()) return;
        if (!(screen instanceof InventoryScreen) && (screen instanceof CreativeModeInventoryScreen || !Eclipse.CONFIG.get("item_list.beside", "").equals("Every menu"))) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenKeyboardEvents.allowKeyPress(screen);
        if (event != attached) {
            attached = event;
            open(mc, screen);
            event.register((current, key) -> LiveMod.ask("Item list", true, () -> {
                if (screen.getFocused() != box) return true;
                if (key.isEscape()) screen.setFocused(null);
                else box.keyPressed(key);
                // Otherwise the inventory key would close the menu while you type.
                return false;
            }));
        }
        // The recipe book moves the inventory.
        place(mc, screen);
    }

    private void open(Minecraft mc, AbstractContainerScreen<?> screen) {
        box = new EditBox(mc.font, 0, 0, 0, 14, Component.literal("Search all items"));
        box.setHint(Component.literal("All items"));
        box.setValue(text);
        grid = new Grid(mc);
        box.setResponder(value -> {
            text = value;
            firstRow = 0;
            grid.found = Widget.CATALOG.search(text);
        });
        Screens.getWidgets(screen).add(box);
        Screens.getWidgets(screen).add(grid);
    }

    private void place(Minecraft mc, AbstractContainerScreen<?> screen) {
        int left = (int) ServerText.read(AbstractContainerScreen.class, "leftPos", screen);
        int top = (int) ServerText.read(AbstractContainerScreen.class, "topPos", screen);
        int width = (int) ServerText.read(AbstractContainerScreen.class, "imageWidth", screen);
        int height = (int) ServerText.read(AbstractContainerScreen.class, "imageHeight", screen);
        boolean right = !Eclipse.CONFIG.get("item_list.side", "").equals("Left");
        int from = left + width + GAP + (screen instanceof InventoryScreen && !mc.player.getActiveEffects().isEmpty() ? EFFECTS : 0);
        int columns = Math.min(MOST_COLUMNS, (right ? screen.width - GAP - from : left - 2 * GAP) / CELL);
        box.visible = grid.visible = columns >= LEAST_COLUMNS;
        if (!grid.visible) {
            if (screen.getFocused() == box) screen.setFocused(null);
            return;
        }
        int x = right ? from : left - GAP - columns * CELL;
        box.setPosition(x, top);
        box.setWidth(columns * CELL);
        grid.setRectangle(columns * CELL, (height - CELL) / CELL * CELL, x, top + CELL);
    }

    private final class Grid extends AbstractWidget {
        private final Minecraft mc;
        private List<String> found = Widget.CATALOG.search(text);

        Grid(Minecraft mc) {
            super(0, 0, 0, 0, Component.literal("All items"));
            this.mc = mc;
        }

        private int columns() {
            return width / CELL;
        }

        /** The item there, or null. */
        private String at(double x, double y) {
            if (!isMouseOver(x, y)) return null;
            int index = (firstRow + (int) (y - getY()) / CELL) * columns() + (int) (x - getX()) / CELL;
            return index < found.size() ? found.get(index) : null;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            int rows = height / CELL;
            int lines = Math.ceilDiv(found.size(), columns());
            firstRow = Math.clamp(firstRow, 0, Math.max(0, lines - rows));
            g.fill(getX(), getY(), getRight(), getBottom(), 0xB0101018);
            FirstDraw pictures = new FirstDraw();
            for (int i = firstRow * columns(); i < Math.min(found.size(), (firstRow + rows) * columns()); i++) {
                ItemStack stack = Widget.CATALOG.stack(found.get(i));
                if (pictures.allows(stack)) g.item(stack, getX() + i % columns() * CELL + 1, getY() + (i / columns() - firstRow) * CELL + 1);
            }
            if (lines > rows) {
                int bar = Math.max(6, height * rows / lines);
                int y = getY() + (height - bar) * firstRow / (lines - rows);
                g.fill(getRight(), y, getRight() + 2, y + bar, Scheme.title());
            }
            String pointed = at(mouseX, mouseY);
            if (pointed != null) g.setTooltipForNextFrame(mc.font, Widget.CATALOG.stack(pointed), mouseX, mouseY);
            else if (found.isEmpty()) g.text(mc.font, "Nothing found", getX() + 4, getY() + 5, 0xFF9A9AAE);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
            if (!visible || !isMouseOver(event.x(), event.y())) return false;
            String item = at(event.x(), event.y());
            // With something in your hand a click beside the inventory would throw it away.
            if (item == null || !mc.player.containerMenu.getCarried().isEmpty()) return true;
            open(mc, event.button() == 1 ? new PriceGraph(item) : new ItemPage(item, null));
            return true;
        }

        @Override
        public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
            firstRow -= (int) Math.signum(scrollY);
            return true;
        }

        /** So the arrow keys and Tab stay with the menu. */
        @Override
        public boolean shouldTakeFocusAfterInteraction() {
            return false;
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** Leaves a menu for a screen of Eclipse. */
    static void open(Minecraft mc, Screen screen) {
        // Or the server would think the menu is still open.
        if (mc.screen instanceof AbstractContainerScreen<?>) mc.player.closeContainer();
        mc.setScreen(screen);
    }
}
