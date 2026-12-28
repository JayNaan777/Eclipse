package dev.eclipse.live;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Add or delete the entries of a list. */
final class PhraseScreen extends Screen {
    private static final int ROW = 22;
    private static final int LIST_TOP = 66;
    private final TextList list;
    private final String about;
    private String phrase = "";
    private int first;
    private int rows;
    /** From the middle of the screen to either end of a row. */
    private int half;
    private int shown;

    PhraseScreen(String title, String about, TextList list) {
        super(Component.literal(title));
        this.about = about;
        this.list = list;
    }

    @Override
    protected void init() {
        List<String> phrases = list.phrases();
        shown = phrases.size();
        half = Math.min(180, width / 2 - 20);
        rows = Math.max(1, (height - LIST_TOP - 10) / ROW);
        first = Math.clamp(first, 0, Math.max(0, phrases.size() - rows));

        if (list.canAdd()) addInput();

        for (int i = first; i < Math.min(phrases.size(), first + rows); i++) {
            String saved = phrases.get(i);
            if (list.canRemove()) addRenderableWidget(Button.builder(Component.literal("Delete"), button -> {
                list.remove(saved);
                rebuildWidgets();
            }).bounds(width / 2 + half - 50, LIST_TOP + (i - first) * ROW, 50, 20).build());
            if (list.action() != null) addRenderableWidget(Button.builder(Component.literal(list.action()), button -> {
                list.use(saved);
                rebuildWidgets();
            }).bounds(width / 2 + half - (list.canRemove() ? 105 : 50), LIST_TOP + (i - first) * ROW, 50, 20).build());
        }
    }

    /** Some lists come a moment later, and their buttons have to come too. */
    @Override
    public void tick() {
        if (list.phrases().size() != shown) rebuildWidgets();
    }

    private void addInput() {
        EditBox box = new EditBox(font, width / 2 - half, 32, 2 * half - 55, 20, Component.literal("New phrase"));
        box.setMaxLength(100);
        box.setValue(phrase);
        box.setResponder(value -> phrase = value);
        addRenderableWidget(box);
        setInitialFocus(box);
        addRenderableWidget(Button.builder(Component.literal("Add"), button -> add()).bounds(width / 2 + half - 50, 32, 50, 20).build());
    }

    private void add() {
        if (!list.add(phrase)) return;
        phrase = "";
        first = Integer.MAX_VALUE; // init() clamps this, so the new one is in view
        rebuildWidgets();
    }

    /** A click on Add or Delete makes new widgets, and the game then gives the focus to the old button. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        boolean used = super.mouseClicked(event, doubled);
        if (getFocused() != null && !children().contains(getFocused())) children().stream().filter(EditBox.class::isInstance).findFirst().ifPresent(this::setFocused);
        return used;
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
        List<String> phrases = list.phrases();
        g.centeredText(font, title, width / 2, 14, Scheme.title());
        if (phrases.isEmpty()) g.centeredText(font, about, width / 2, LIST_TOP + 6, 0xFF9A9AAE);
        for (int i = first; i < Math.min(phrases.size(), first + rows); i++) {
            g.text(font, font.plainSubstrByWidth(phrases.get(i), 2 * half - (list.action() != null && list.canRemove() ? 111 : 56)), width / 2 - half, LIST_TOP + (i - first) * ROW + 6, 0xFFFFFFFF);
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
