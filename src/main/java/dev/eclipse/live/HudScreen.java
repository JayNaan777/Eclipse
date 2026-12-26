package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the HUD tiles anywhere. They snap to each other and to the middle of the screen. */
final class HudScreen extends Screen {
    private static final int SNAP = 4;
    private final Screen menu;
    private Widget held;
    private double grabX;
    private double grabY;

    HudScreen(Screen menu) {
        super(Component.literal("Move HUD"));
        this.menu = menu;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Reset positions"), button -> {
            for (Widget widget : Widget.values()) widget.resetPosition();
            Eclipse.CONFIG.save();
        }).bounds(width / 2 - 55, height / 2 - 10, 110, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        for (Widget widget : Widget.values()) if (widget.shown()) widget.draw(g, minecraft);
        g.centeredText(font, "Drag a tile to move it, Esc to go back", width / 2, height / 2 - 26, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        for (Widget widget : Widget.values()) {
            double dx = event.x() - widget.x(width);
            double dy = event.y() - widget.y(height);
            if (!widget.shown() || dx < 0 || dy < 0 || dx >= widget.width || dy >= widget.height) continue;
            held = widget;
            grabX = dx;
            grabY = dy;
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (held == null) return super.mouseDragged(event, dragX, dragY);
        List<Integer> columns = new ArrayList<>(List.of((width - held.width) / 2));
        List<Integer> lines = new ArrayList<>();
        for (Widget other : Widget.values()) {
            if (other == held || !other.shown()) continue;
            int x = other.x(width);
            int y = other.y(height);
            columns.addAll(List.of(x, x + other.width - held.width));
            lines.addAll(List.of(y, y + other.height, y - held.height));
        }
        held.moveTo(snap(event.x() - grabX, columns), snap(event.y() - grabY, lines), width, height);
        return true;
    }

    /** The nearest of the given places, or the same spot when none is close. */
    static double snap(double at, List<Integer> places) {
        double best = at;
        double distance = SNAP + 1;
        for (int place : places) {
            if (Math.abs(place - at) >= distance) continue;
            distance = Math.abs(place - at);
            best = place;
        }
        return best;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (held == null) return super.mouseReleased(event);
        held = null;
        Eclipse.CONFIG.save();
        return true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(menu);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
