package dev.eclipse.live;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eclipse.Eclipse;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the HUD tiles anywhere. They snap to each other, to the middle of the screen and to the grid when it shows. */
final class HudScreen extends Screen {
    private static final int SNAP = 4;
    static final String GRID = "hud.grid";
    static final Range SIZES = new Range(5, 100, 1);
    private static final List<String> EXAMPLES = List.of("Off", "My tiles", "All tiles");
    /** Until the game closes, because it is only to try out places. */
    private static String examples = EXAMPLES.getFirst();
    private final Screen menu;
    private static final int DELETE = InputConstants.KEY_DELETE;
    private static final int UNDOES = 50;
    /** Where everything was before each change, the last one on top. */
    private final Deque<Map<String, String>> before = new ArrayDeque<>();
    /** What the last change was, because many small ones to one tile are undone together. */
    private String last = "";
    /** The one you clicked, for the keys. */
    private Widget chosen;
    private Widget held;
    private Button grid;
    private double grabX;
    private double grabY;

    HudScreen(Screen menu) {
        super(Component.literal("Move HUD"));
        this.menu = menu;
    }

    /** Whether tiles without anything to show get something made up. */
    static boolean hasExamples() {
        return Minecraft.getInstance().screen instanceof HudScreen && !examples.equals(EXAMPLES.getFirst());
    }

    /** Whether this is one of the tiles you see and move there, which can be one that is off. */
    static boolean has(Widget tile) {
        return Minecraft.getInstance().screen instanceof HudScreen && (tile.shown() || examples.equals(EXAMPLES.getLast()));
    }

    @Override
    protected void init() {
        // At the bottom, because many tiles start out in the middle.
        int wide = Math.min(104, (width - 11) / 4);
        int left = width / 2 - 2 * wide - 4;
        addRenderableWidget(Sleek.of(examplesLabel(), button -> {
            examples = EXAMPLES.get((EXAMPLES.indexOf(examples) + 1) % EXAMPLES.size());
            button.setMessage(examplesLabel());
        }).bounds(left, height - 24, wide, 20).build());
        addRenderableWidget(Sleek.of(Component.literal("Reset positions"), button -> {
            remember("");
            for (Widget widget : Widget.values()) widget.resetPosition();
            for (String side : List.of(".x", ".y")) Eclipse.CONFIG.set(Trackers.PLACE + side, "");
            Settings.save();
        }).bounds(left + wide + 3, height - 24, wide, 20).build());
        grid = addRenderableWidget(Sleek.of(gridLabel(), button -> {
            Eclipse.CONFIG.set(GRID, !hasGrid());
            Settings.save();
            button.setMessage(gridLabel());
        }).bounds(left + 2 * (wide + 3), height - 24, wide, 20).build());
        addRenderableWidget(Sleek.of(Component.literal("Colours and icons"), button -> minecraft.setScreen(new HudCustomizer(this, null))).bounds(left + 3 * (wide + 3), height - 24, wide, 20).build());
    }

    private static boolean hasGrid() {
        return Eclipse.CONFIG.on(GRID, false);
    }

    private static int size() {
        return (int) SIZES.fit(Settings.number("hud.grid.size", 20));
    }

    private static Component examplesLabel() {
        return Component.literal("Examples: " + examples);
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

    /** The switch, place and size of every tile. */
    private static Map<String, String> now() {
        Map<String, String> now = new HashMap<>();
        for (Widget tile : Widget.values()) {
            now.put(tile.key, tile.isOn());
            for (String part : List.of(".x", ".y", ".size")) now.put(tile.key + part, Eclipse.CONFIG.get(tile.key + part, ""));
        }
        for (String side : List.of(".x", ".y")) now.put(Trackers.PLACE + side, Eclipse.CONFIG.get(Trackers.PLACE + side, ""));
        return now;
    }

    /** Right before a change. One that goes on with the last has its name, and an empty name never does. */
    private void remember(String change) {
        Map<String, String> now = now();
        if ((change.isEmpty() || !change.equals(last)) && !now.equals(before.peek())) before.push(now);
        if (before.size() > UNDOES) before.removeLast();
        last = change;
    }

    private void undo() {
        last = "";
        Map<String, String> now = now();
        // A click that moved nothing is nothing to undo.
        while (!before.isEmpty() && before.peek().equals(now)) before.pop();
        if (before.isEmpty()) return;
        before.pop().forEach((key, value) -> {
            if (!value.equals(now.get(key))) Eclipse.CONFIG.set(key, value);
        });
        Settings.save();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.hasControlDownWithQuirk() && event.key() == InputConstants.KEY_Z) {
            undo();
            return true;
        }
        if (chosen == null || !has(chosen)) return super.keyPressed(event);
        int far = event.hasShiftDown() ? 10 : 1;
        int right = event.isRight() ? far : event.isLeft() ? -far : 0;
        int down = event.isDown() ? far : event.isUp() ? -far : 0;
        if (right != 0 || down != 0) {
            remember("keys " + chosen);
            chosen.moveTo(chosen.x(width) + right, chosen.y(height) + down, width, height);
        } else if (event.key() == DELETE) {
            remember("");
            chosen.toggle();
        } else {
            return super.keyPressed(event);
        }
        // Saved when the screen closes, not at every press of a key you hold.
        return true;
    }

    /** The tile under the mouse, or null. */
    private Widget at(double x, double y) {
        for (Widget widget : Widget.values()) if (has(widget) && widget.isAt(x, y, width, height)) return widget;
        return null;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        Widget tile = at(x, y);
        if (tile != null) {
            remember("size " + tile);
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
        for (Widget widget : Widget.values()) if (has(widget)) {
            widget.draw(g, minecraft);
            int x = widget.x(width);
            int y = widget.y(height);
            if (!widget.shown()) g.fill(x, y, x + widget.width, y + widget.height, 0x90101018);
            if (widget == chosen) g.outline(x - 1, y - 1, widget.width + 2, widget.height + 2, 0xFFFFFFFF);
        }
        g.nextStratum();
        String help = chosen != null && has(chosen) ? chosen.label + ": arrow keys move it, Delete switches it " + (chosen.shown() ? "off" : "on") + ", Ctrl+Z undoes"
            : "Drag a tile to move it, scroll over it to resize it, right-click for its colours" + (hasGrid() ? ", or beside it for the grid" : "");
        int half = font.width(help) / 2 + 4;
        g.fill(width / 2 - half, height - 39, width / 2 + half, height - 25, 0xC0101018);
        g.centeredText(font, help, width / 2, height - 36, 0xFFFFFFFF);
        // Over the tiles, or a big one could hide the button that makes it small again.
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() == 1 && at(event.x(), event.y()) instanceof Widget tile) {
            minecraft.setScreen(new HudCustomizer(this, tile));
            return true;
        }
        held = null;
        if (super.mouseClicked(event, doubled)) return true;
        held = at(event.x(), event.y());
        chosen = held;
        if (held == null) return false;
        remember("");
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
            if (other == held || !has(other)) continue;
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
