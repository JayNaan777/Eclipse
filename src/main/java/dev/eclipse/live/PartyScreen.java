package dev.eclipse.live;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;

/** Everybody in your party with what its leader can do to them, and friends to invite. */
final class PartyScreen extends Screen {
    /** The place is only for a friend who is not in the party. */
    private record Row(String name, String rank, String place) {}

    private static final int ROW = 24;
    private static final int LIST_TOP = 66;
    private static final int BUTTON = 52;
    private static final String INVITE = "invite ";

    private final Screen parent;
    private List<Row> rows = List.of();
    private EditBox name;
    /** What was clicked once and cannot be taken back. */
    private String sure = "";
    private int first;
    private int fit;
    /** From the middle of the screen to either end of a row. */
    private int half;

    PartyScreen(Screen parent) {
        super(Component.literal("Party"));
        this.parent = parent;
    }

    @Override
    public void added() {
        super.added();
        Widget.PARTY_LIST.ask();
        Widget.FRIENDS.ask(minecraft);
    }

    private List<Row> rows() {
        List<Row> all = new ArrayList<>();
        for (String member : Widget.PARTY_LIST.members()) all.add(new Row(member, Widget.PARTY_LIST.rank(member), ""));
        if (Widget.FRIENDS.all() != null) for (Friends.Friend friend : Widget.FRIENDS.all()) {
            if (!friend.place().isEmpty() && !Widget.PARTY_LIST.members().contains(friend.name())) all.add(new Row(friend.name(), "", friend.place()));
        }
        return all;
    }

    @Override
    protected void init() {
        rows = rows();
        half = Math.min(200, width / 2 - 10);
        fit = Math.max(1, (height - LIST_TOP - 6) / ROW);
        first = Math.clamp(first, 0, Math.max(0, rows.size() - fit));
        if (name == null) {
            name = new EditBox(font, 0, 0, 0, 20, Component.literal("Player to invite"));
            name.setMaxLength(16);
            name.setHint(Component.literal("Player to invite"));
        }
        name.setPosition(width / 2 - half, 34);
        name.setWidth(2 * half - 66);
        addRenderableWidget(name);
        addRenderableWidget(Sleek.of(Component.literal("Invite"), button -> invite()).bounds(width / 2 + half - 60, 34, 60, 20).build());
        String me = minecraft.getUser().getName();
        boolean leads = Widget.PARTY_LIST.isLeader(me);
        if (!Widget.PARTY_LIST.members().isEmpty()) {
            button("Leave", "leave", 10, 0, true, true);
            if (leads) button("Disband", "disband", 10, 1, true, true);
        }
        for (int i = first; i < Math.min(rows.size(), first + fit); i++) {
            Row row = rows.get(i);
            int y = LIST_TOP + (i - first) * ROW;
            if (row.rank.isEmpty()) {
                button("Invite", INVITE + row.name, y, 0, true, false);
            } else if (leads && !row.name.equals(me)) {
                button("Promote", "promote " + row.name, y, 3, row.rank.equals("Member"), false);
                button("Demote", "demote " + row.name, y, 2, row.rank.equals("Moderator"), false);
                button("Transfer", "transfer " + row.name, y, 1, true, true);
                button("Kick", "kick " + row.name, y, 0, true, true);
            }
        }
    }

    /** The one with place 0 is at the right end. */
    private void button(String label, String command, int y, int place, boolean active, boolean asks) {
        var made = Sleek.of(Component.literal(sure.equals(command) ? "Sure?" : label), button -> {
            if (asks && !sure.equals(command)) {
                sure = command;
                rebuildWidgets();
                return;
            }
            sure = "";
            if (command.startsWith(INVITE)) Widget.PARTY_LIST.invite(minecraft, command.substring(INVITE.length()));
            else Widget.PARTY_LIST.run(minecraft, command);
            button.active = false;
        }).bounds(width / 2 + half - (place + 1) * (BUTTON + 2) + 2, y, BUTTON, 20).build();
        made.active = active;
        addRenderableWidget(made);
    }

    private void invite() {
        if (!name.getValue().matches("\\w{1,16}")) return;
        Widget.PARTY_LIST.invite(minecraft, name.getValue());
        name.setValue("");
    }

    @Override
    protected void setInitialFocus() {
        setInitialFocus(name);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isConfirmation() && getFocused() == name) {
            invite();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        String before = sure;
        boolean used = super.mouseClicked(event, doubled);
        // A click on anything else takes the question back.
        if (!sure.isEmpty() && sure.equals(before)) {
            sure = "";
            rebuildWidgets();
        }
        return used;
    }

    /** Lists and messages of the server come in at any time. */
    @Override
    public void tick() {
        Widget.PARTY_LIST.shown(minecraft);
        if (!rows().equals(rows)) rebuildWidgets();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        int members = Widget.PARTY_LIST.members().size();
        String me = minecraft.getUser().getName();
        boolean leads = Widget.PARTY_LIST.isLeader(me);
        g.centeredText(font, members == 0 ? "You are not in a party" : "Party of " + members, width / 2, 14, Scheme.title());
        if (rows.isEmpty()) g.centeredText(font, "Invite somebody to start one", width / 2, LIST_TOP + 6, 0xFF9A9AAE);
        for (int i = first; i < Math.min(rows.size(), first + fit); i++) {
            Row row = rows.get(i);
            int x = width / 2 - half;
            int y = LIST_TOP + (i - first) * ROW;
            face(g, row.name, x, y + 2, 16);
            g.text(font, row.name, x + 21, y + 1, 0xFFFFFFFF);
            String note = ChatAlerts.note(row.name);
            int buttons = row.rank.isEmpty() ? 1 : leads && !row.name.equals(me) ? 4 : 0;
            int room = 2 * half - 24 - buttons * (BUTTON + 2);
            String rank = font.plainSubstrByWidth(row.rank.isEmpty() ? "Friend, " + row.place : row.rank, room);
            g.text(font, rank, x + 21, y + 11, row.rank.equals("Leader") ? 0xFFFFC857 : row.rank.isEmpty() ? 0xFF7CE38B : 0xFF9A9AAE);
            List<ProfilePage.Line> levels = Widget.LEVELS.of(row.name);
            g.text(font, font.plainSubstrByWidth(note, Math.max(0, room - font.width(row.name) - 6)), x + 27 + font.width(row.name), y + 1, 0xFFFFE08A);
            if (levels.isEmpty() && note.isEmpty()) continue;
            // Beside the rank as far as there is room, and all of it when you point at it.
            int from = font.width(rank) + 6;
            g.text(font, font.plainSubstrByWidth(PlayerLevels.text(levels), Math.max(0, room - from)), x + 21 + from, y + 11, 0xFF7FB8FF);
            if (mouseX >= x && mouseX < x + 21 + room && mouseY >= y && mouseY < y + ROW) g.setComponentTooltipForNextFrame(font, Stream.concat(Stream.of(Component.literal(row.name).withColor(Scheme.title() & 0xFFFFFF)), Stream.concat(Stream.of(note).filter(text -> !text.isEmpty()).map(text -> Component.literal("§e" + text)), levels.stream().map(level -> Component.literal("§7" + level.name() + " §f" + level.number())))).map(line -> (Component) line).toList(), mouseX, mouseY);
        }
    }

    /** The game knows the skins of this server only. Others it looks up by their name and keeps for a while, with a default one until then. */
    static void face(GuiGraphicsExtractor g, String name, int x, int y, int size) {
        var connection = Minecraft.getInstance().getConnection();
        PlayerInfo player = connection == null ? null : connection.getPlayerInfo(name);
        PlayerSkin skin = player != null ? player.getSkin() : Minecraft.getInstance().playerSkinRenderCache().getOrDefault(ResolvableProfile.createUnresolved(name)).playerSkin();
        PlayerFaceExtractor.extractRenderState(g, skin, x, y, size);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        first -= (int) Math.signum(scrollY);
        rebuildWidgets();
        return true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
