package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the HUD tiles anywhere. They snap to each other, to the middle of the screen and to the grid when it shows. */
final class HudScreen extends Screen {
    private static final int SNAP = 4;
    static final String GRID = "hud.grid";
    static final Range SIZES = new Range(5, 100, 1);
    private final Screen menu;
    private Widget held;
    private Button grid;
    private double grabX;
    private double grabY;

    HudScreen(Screen menu) {
        super(Component.literal("Move HUD"));
        this.menu = menu;
    }

    @Override
    protected void init() {
        // At the bottom, because many tiles start out in the middle.
        addRenderableWidget(Sleek.of(Component.literal("Reset positions"), button -> {
            for (Widget widget : Widget.values()) widget.resetPosition();
            for (String side : List.of(".x", ".y")) Eclipse.CONFIG.set(Trackers.PLACE + side, "");
            Settings.save();
        }).bounds(width / 2 - 153, height - 24, 100, 20).build());
        grid = addRenderableWidget(Sleek.of(gridLabel(), button -> {
            Eclipse.CONFIG.set(GRID, !hasGrid());
            Settings.save();
            button.setMessage(gridLabel());
        }).bounds(width / 2 - 50, height - 24, 100, 20).build());
        addRenderableWidget(Sleek.of(Component.literal("Colours and icons"), button -> minecraft.setScreen(new HudCustomizer(this, null))).bounds(width / 2 + 53, height - 24, 100, 20).build());
    }

    private static boolean hasGrid() {
        return Eclipse.CONFIG.on(GRID, false);
    }

    private static int size() {
        return (int) SIZES.fit(Settings.number("hud.grid.size", 20));
    }

    private static Component gridLabel() {
        return Component.literal("Grid: " + (hasGrid() ? size() : "Off"));
    }

    /** From the middle to both sides, so it looks the same left and right. */
    private void drawGrid(GuiGraphicsExtractor g) {
        int size = size();
        for (int x = width / 2 % size; x < width; x += size) g.fill(x, 0, x + 1, height, x == width / 2 ? 0xA0000000 | Scheme.title() & 0xFFFFFF : 0x38FFFFFF);
        for (int y = height / 2 % size; y < height; y += size) g.fill(0, y, width, y + 1, y == height / 2 ? 0xA0000000 | Scheme.title() & 0xFFFFFF : 0x38FFFFFF);
    }

    /** Where a tile has to start so that one of its two sides is on the nearest line. */
    static List<Integer> onGrid(double at, int length, int middle, int size) {
        int start = middle % size;
        return List.of((int) Math.round((at - start) / size) * size + start, (int) Math.round((at + length - start) / size) * size + start - length);
    }

    /** The tile under the mouse, or null. */
    private Widget at(double x, double y) {
        for (Widget widget : Widget.values()) if (widget.shown() && widget.isAt(x, y, width, height)) return widget;
        return null;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        Widget tile = at(x, y);
        if (tile != null) {
            tile.resize((int) Math.signum(scrollY));
            return true;
        }
        if (!hasGrid()) return false;
        Eclipse.CONFIG.set("hud.grid.size", (int) SIZES.fit(size() + Math.signum(scrollY)));
        grid.setMessage(gridLabel());
        return true;
    }

    /** Sizes are saved only here, not at every turn of the wheel. */
    @Override
    public void removed() {
        Settings.save();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (hasGrid()) drawGrid(g);
        super.extractRenderState(g, mouseX, mouseY, delta);
        for (Widget widget : Widget.values()) if (widget.shown()) widget.draw(g, minecraft);
        g.centeredText(font, "Drag a tile to move it, scroll over it to resize it, right-click for its colours" + (hasGrid() ? ", or beside it for the grid" : ""), width / 2, height - 36, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() == 1 && at(event.x(), event.y()) instanceof Widget tile) {
            minecraft.setScreen(new HudCustomizer(this, tile));
            return true;
        }
        held = at(event.x(), event.y());
        if (held == null) return super.mouseClicked(event, doubled);
        grabX = event.x() - held.x(width);
        grabY = event.y() - held.y(height);
        return true;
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
        if (hasGrid() && Eclipse.CONFIG.get("hud.grid.snap", "On").equals("On")) {
            columns.addAll(onGrid(event.x() - grabX, held.width, width / 2, size()));
            lines.addAll(onGrid(event.y() - grabY, held.height, height / 2, size()));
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
        Settings.save();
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
