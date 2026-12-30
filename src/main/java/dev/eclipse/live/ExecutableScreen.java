package dev.eclipse.live;

import dev.eclipse.live.Executables.Rule;
import dev.eclipse.live.Executables.When;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** One row for each: what has to happen, a word it is about, and the command. Saved when you leave. */
final class ExecutableScreen extends Screen {
    private static final int ROW = 24;
    private static final int LIST_TOP = 48;
    private static final int WHEN = 92;

    private static final class Row {
        When when = When.CHAT;
        String what = "";
        String command = "";
    }

    private final List<Row> all = new ArrayList<>();
    /** Clamped, so the empty one at the end is in view. */
    private int first = Integer.MAX_VALUE;
    private int rows;

    ExecutableScreen() {
        super(Component.literal("Custom executables"));
        for (String saved : Widget.EXECUTABLES.saved.phrases()) {
            Rule rule = Rule.parse(saved);
            if (rule == null) continue;
            Row row = new Row();
            row.when = rule.when();
            row.what = rule.what();
            row.command = "/" + rule.command();
            all.add(row);
        }
        all.add(new Row());
    }

    @Override
    protected void init() {
        int half = Math.min(230, width / 2 - 10);
        rows = Math.max(1, (height - LIST_TOP - 34) / ROW);
        first = Math.clamp(first, 0, Math.max(0, all.size() - rows));
        int left = width / 2 - half;
        int box = (2 * half - WHEN - 35) / 2;
        for (int i = first; i < Math.min(all.size(), first + rows); i++) {
            Row row = all.get(i);
            int y = LIST_TOP + (i - first) * ROW;
            addRenderableWidget(Sleek.of(Component.literal(row.when.label), button -> {
                row.when = When.values()[(row.when.ordinal() + 1) % When.values().length];
                rebuildWidgets();
            }).bounds(left, y, WHEN, 20).build());
            EditBox what = new EditBox(font, left + WHEN + 5, y, box, 20, Component.literal("What, in row " + (i + 1)));
            what.setMaxLength(100);
            what.setHint(Component.literal(row.when.example));
            what.setValue(row.what);
            what.setResponder(text -> row.what = text);
            addRenderableWidget(what);
            EditBox command = new EditBox(font, left + WHEN + 10 + box, y, box, 20, Component.literal("Command of row " + (i + 1)));
            command.setMaxLength(200);
            command.setHint(Component.literal("/warp hub"));
            command.setValue(row.command);
            command.setResponder(text -> row.command = text);
            addRenderableWidget(command);
            addRenderableWidget(Sleek.of(Component.literal("X"), button -> {
                all.remove(row);
                rebuildWidgets();
            }).bounds(width / 2 + half - 20, y, 20, 20).build());
        }
        addRenderableWidget(Sleek.of(Component.literal("Add another"), button -> {
            all.add(new Row());
            first = Integer.MAX_VALUE;
            rebuildWidgets();
        }).bounds(width / 2 - 50, height - 28, 100, 20).build());
    }

    @Override
    public void removed() {
        List<String> wanted = all.stream().map(row -> Rule.of(row.when, row.what, row.command)).filter(Objects::nonNull).map(Rule::toString).distinct().toList();
        if (!wanted.equals(Widget.EXECUTABLES.saved.phrases())) Widget.EXECUTABLES.saved.replace(wanted);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 14, Scheme.title());
        boolean unfinished = all.stream().anyMatch(row -> !(row.what.isBlank() && row.command.isBlank()) && Rule.of(row.when, row.what, row.command) == null);
        g.centeredText(font, unfinished ? "Not saved yet: every row needs a word or number, and a command" : "Click the left button to choose what has to happen", width / 2, 30, unfinished ? 0xFFFF7777 : 0xFF9A9AAE);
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
