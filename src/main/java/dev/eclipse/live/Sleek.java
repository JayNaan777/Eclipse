package dev.eclipse.live;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** A button of the game that looks like the menu of Eclipse. Made the same way as the game's own. */
final class Sleek extends Button {
    private static final int MARGIN = 3;
    /** The page that is open, among the buttons for the pages. */
    private boolean chosen;

    private Sleek(int x, int y, int width, int height, Component label, OnPress action) {
        super(x, y, width, height, label, action, DEFAULT_NARRATION);
    }

    static Maker of(Component label, OnPress action) {
        return new Maker(label, action);
    }

    /** Marks the page that is open. There is no need to click it. */
    static void choose(Button button, boolean chosen) {
        button.active = !chosen;
        if (button instanceof Sleek sleek) sleek.chosen = chosen;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Scheme scheme = Scheme.now();
        boolean lit = active || chosen;
        if (lit) Plate.under(g, this, scheme, scheme.card, chosen);
        else Plate.draw(g, getX(), getY(), getRight(), getBottom(), scheme, scheme.inner, 0, false);
        // A label with a colour of its own keeps it. getMessage() would be grey for the page that is open.
        int colour = chosen ? scheme.accent() : lit ? scheme.text : scheme.faint;
        Component label = message.getStyle().getColor() == null ? message.copy().withColor(colour & 0xFFFFFF) : message;
        Font font = Minecraft.getInstance().font;
        int wide = font.width(label);
        if (wide <= getWidth() - 2 * MARGIN) g.text(font, label, getX() + (getWidth() - wide) / 2, getY() + (getHeight() - 8) / 2, colour, scheme.shadow());
        // The game moves a longer one to and fro.
        else extractScrollingStringOverContents(g.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE), label, MARGIN);
    }

    static final class Maker {
        private final Component label;
        private final OnPress action;
        private int x;
        private int y;
        private int width = DEFAULT_WIDTH;
        private int height = DEFAULT_HEIGHT;
        private Tooltip tooltip;

        private Maker(Component label, OnPress action) {
            this.label = label;
            this.action = action;
        }

        Maker bounds(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            return this;
        }

        Maker tooltip(Tooltip tooltip) {
            this.tooltip = tooltip;
            return this;
        }

        Button build() {
            Sleek button = new Sleek(x, y, width, height, label, action);
            button.setTooltip(tooltip);
            return button;
        }
    }
}
