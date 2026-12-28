package dev.eclipse.live;

import dev.eclipse.live.Waypoints.Waypoint;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Save the current spot, or delete saved ones. Lists only the world you are in. */
final class WaypointScreen extends Screen {
    private static final int ROW = 22;
    private static final int LIST_TOP = 66;
    private final Waypoints waypoints;
    private String name = "";
    private List<Waypoint> here = List.of();
    private int first;
    private int rows;

    WaypointScreen(Waypoints waypoints) {
        super(Component.literal("Waypoints"));
        this.waypoints = waypoints;
    }

    @Override
    protected void init() {
        here = waypoints.here(minecraft);
        rows = Math.max(1, (height - LIST_TOP - 10) / ROW);
        first = Math.clamp(first, 0, Math.max(0, here.size() - rows));

        EditBox box = new EditBox(font, width / 2 - 145, 32, 185, 20, Component.literal("Waypoint name"));
        box.setMaxLength(32);
        box.setHint(Component.literal("Name"));
        box.setValue(name);
        box.setResponder(value -> name = value);
        addRenderableWidget(box);
        setInitialFocus(box);
        addRenderableWidget(Button.builder(Component.literal("Add here"), button -> add()).bounds(width / 2 + 45, 32, 100, 20).build());

        for (int i = first; i < Math.min(here.size(), first + rows); i++) {
            Waypoint waypoint = here.get(i);
            int y = LIST_TOP + (i - first) * ROW;
            Component colour = Component.literal(Shade.NAMES.get(waypoint.colour().ordinal())).withColor(waypoint.colour().from);
            addRenderableWidget(Button.builder(colour, button -> {
                waypoints.nextColour(waypoint);
                rebuildWidgets();
            }).bounds(width / 2 + 45, y, 45, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Delete"), button -> {
                waypoints.remove(waypoint);
                rebuildWidgets();
            }).bounds(width / 2 + 95, y, 50, 20).build());
            // Only fills the chat box, so you choose who gets it.
            addRenderableWidget(Button.builder(Component.literal("Share"), button ->
                minecraft.setScreen(new ChatScreen("x: " + waypoint.x() + ", y: " + waypoint.y() + ", z: " + waypoint.z() + " " + waypoint.name(), false)))
                .bounds(width / 2 + 150, y, 45, 20).build());
        }
    }

    private void add() {
        waypoints.addHere(minecraft, name);
        name = "";
        first = Integer.MAX_VALUE; // init() clamps this, so the new one is in view
        rebuildWidgets();
    }

    /** Enter adds too, and the text box keeps the focus for the next one. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!(getFocused() instanceof EditBox) || !event.isConfirmation()) return super.keyPressed(event);
        add();
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 14, Scheme.title());
        if (here.isEmpty()) g.centeredText(font, "Nothing saved in this world yet", width / 2, LIST_TOP + 6, 0xFF9A9AAE);
        for (int i = first; i < Math.min(here.size(), first + rows); i++) {
            Waypoint waypoint = here.get(i);
            int y = LIST_TOP + (i - first) * ROW + 6;
            String at = waypoint.x() + " " + waypoint.y() + " " + waypoint.z();
            int atX = width / 2 + 40 - font.width(at);
            g.text(font, font.plainSubstrByWidth(waypoint.name(), atX - width / 2 + 137), width / 2 - 145, y, 0xFFFFFFFF);
            g.text(font, at, atX, y, 0xFF9A9AAE);
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        first -= (int) Math.signum(scrollY);
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
