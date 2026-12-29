package dev.eclipse.live;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Your friends and where they are, with a message or a party for those who are online. */
final class FriendsScreen extends Screen {
    private static final int ROW = 22;
    private static final int LIST_TOP = 40;
    private List<Friends.Friend> shown = List.of();
    private int first;
    private int rows;
    /** From the middle of the screen to either end of a row. */
    private int half;

    FriendsScreen() {
        super(Component.literal("Friends"));
    }

    /** Once when it opens. In init() each list that comes would ask for the next one. */
    @Override
    public void added() {
        super.added();
        Widget.FRIENDS.ask(minecraft);
    }

    @Override
    protected void init() {
        shown = Widget.FRIENDS.all() == null ? List.of() : Widget.FRIENDS.all();
        half = Math.min(180, width / 2 - 20);
        rows = Math.max(1, (height - LIST_TOP - 10) / ROW);
        first = Math.clamp(first, 0, Math.max(0, shown.size() - rows));
        for (int i = first; i < Math.min(shown.size(), first + rows); i++) {
            Friends.Friend friend = shown.get(i);
            if (friend.place().isEmpty()) continue;
            int y = LIST_TOP + (i - first) * ROW;
            addRenderableWidget(Button.builder(Component.literal("Message"), button -> minecraft.setScreen(new ChatScreen("/msg " + friend.name() + " ", false)))
                .bounds(width / 2 + half - 115, y, 60, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Party"), button -> {
                minecraft.player.connection.sendCommand("p invite " + friend.name());
                button.active = false;
            }).bounds(width / 2 + half - 50, y, 50, 20).build());
        }
    }

    /** The list comes a moment later. */
    @Override
    public void tick() {
        if (Widget.FRIENDS.all() != null && Widget.FRIENDS.all() != shown) rebuildWidgets();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        long online = shown.stream().filter(friend -> !friend.place().isEmpty()).count();
        g.centeredText(font, shown.isEmpty() ? "Friends" : "Friends: " + online + " of " + shown.size() + " online", width / 2, 14, Scheme.title());
        if (shown.isEmpty()) g.centeredText(font, Widget.FRIENDS.all() == null ? "Waiting for the list of the server" : "Nobody yet. Add someone with /f add", width / 2, LIST_TOP + 6, 0xFF9A9AAE);
        for (int i = first; i < Math.min(shown.size(), first + rows); i++) {
            Friends.Friend friend = shown.get(i);
            int y = LIST_TOP + (i - first) * ROW + 6;
            boolean offline = friend.place().isEmpty();
            g.text(font, friend.name(), width / 2 - half, y, offline ? 0xFF9A9AAE : 0xFFFFFFFF);
            g.text(font, font.plainSubstrByWidth(offline ? "Offline" : friend.place(), 2 * half - 235), width / 2 - half + 110, y, offline ? 0xFF6A6A7E : 0xFF7CE38B);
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
