package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Beside an open RNG meter: everything it can be set on, the best first, and where to sell it. */
final class RngList {
    static final String KEY = "rng_meter.list";
    private static final int GAP = 6;
    private static final int ROW = 22;
    private static final int TOP = 28;
    private static final int LEAST = 90;
    private static final int MOST = 180;

    private Event<?> attached;
    private Panel panel;

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) return;
        RngMeter.Menu menu = Eclipse.CONFIG.get(KEY, "On").equals("On") ? Widget.METER.menu() : null;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenEvents.afterBackground(screen);
        if (event != attached) {
            if (menu == null) return;
            attached = event;
            panel = new Panel(mc, (int) ServerText.read(AbstractContainerScreen.class, "leftPos", screen) + (int) ServerText.read(AbstractContainerScreen.class, "imageWidth", screen) + GAP, (int) ServerText.read(AbstractContainerScreen.class, "topPos", screen), screen);
            Screens.getWidgets(screen).add(panel);
        }
        panel.show(menu);
    }

    private static final class Panel extends AbstractWidget {
        private final Minecraft mc;
        private final int menuTop;
        private final int lowest;
        private final int most;
        private RngMeter.Menu menu;
        private int first;

        Panel(Minecraft mc, int x, int menuTop, Screen screen) {
            super(x, menuTop, Math.min(MOST, screen.width - GAP - x), 0, Component.literal("Best RNG meter"));
            this.mc = mc;
            this.menuTop = menuTop;
            lowest = screen.height - GAP;
            most = Math.max(1, (lowest - GAP - TOP - 2) / ROW);
        }

        void show(RngMeter.Menu next) {
            menu = next;
            visible = menu != null && width >= LEAST;
            if (!visible) return;
            height = TOP + Math.min(most, menu.rows().size()) * ROW + 2;
            // Beside the menu, and higher when it would not fit.
            setY(Math.max(GAP, Math.min(menuTop, lowest - height)));
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            int x = getX();
            int y = getY();
            g.fill(x, y, getRight(), getBottom(), 0xE0101018);
            g.outline(x, y, width, height, Scheme.title());
            right(g, menu.title(), "each boss", x + 5, y + 5, Scheme.title());
            if (!menu.set().isEmpty()) g.text(mc.font, mc.font.plainSubstrByWidth("Set it to " + menu.set(), width - 10), x + 5, y + 16, 0xFF55FF55);
            first = Math.clamp(first, 0, Math.max(0, menu.rows().size() - most));
            for (int i = first; i < Math.min(menu.rows().size(), first + most); i++) {
                RngMeter.Row row = menu.rows().get(i);
                int top = y + TOP + (i - first) * ROW;
                if (i % 2 == 0) g.fill(x + 1, top, getRight() - 1, top + ROW, 0x18FFFFFF);
                right(g, i + 1 + ". " + row.name(), row.earns(), x + 5, top + 2, i == 0 ? 0xFFFFD24A : 0xFFFFFFFF);
                g.text(mc.font, mc.font.plainSubstrByWidth(row.sell(), width - 10), x + 5, top + 12, 0xFF9A9AAE);
            }
            RngMeter.Row pointed = at(mouseX, mouseY);
            if (pointed != null) g.setTooltipForNextFrame(mc.font, Component.literal(pointed.name() + ": click for its page, right-click for its prices"), mouseX, mouseY);
            if (menu.rows().size() <= most) return;
            int track = most * ROW;
            int bar = track * most / menu.rows().size();
            g.fill(getRight() - 2, y + TOP + (track - bar) * first / (menu.rows().size() - most), getRight(), y + TOP + (track - bar) * first / (menu.rows().size() - most) + bar, Scheme.title());
        }

        /** One text on the left, as long as there is room, and one on the right. */
        private void right(GuiGraphicsExtractor g, String text, String end, int x, int y, int colour) {
            int room = width - 10 - mc.font.width(end);
            g.text(mc.font, mc.font.plainSubstrByWidth(text, room - 4), x, y, colour);
            g.text(mc.font, end, x + room, y, 0xFF55FF55);
        }

        /** The one there, or null. */
        private RngMeter.Row at(double x, double y) {
            int i = first + Math.floorDiv((int) y - getY() - TOP, ROW);
            return isMouseOver(x, y) && i >= first && i < Math.min(menu.rows().size(), first + most) ? menu.rows().get(i) : null;
        }

        /** Also beside the rows, so a click there does not throw away what you hold. */
        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
            if (!visible || !isMouseOver(event.x(), event.y())) return false;
            RngMeter.Row row = at(event.x(), event.y());
            if (row != null && mc.player.containerMenu.getCarried().isEmpty()) MarketKey.open(mc, event.button() == 1 ? new PriceGraph(row.name()) : new ItemPage(row.name(), null));
            return true;
        }

        @Override
        public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
            first -= (int) Math.signum(scrollY);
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
}
