package dev.eclipse.live;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** One click picks one of many. */
final class PickScreen extends Screen {
    /** The picture can be empty, and about is the grey text behind it. */
    record Choice(String name, String about, ItemStack picture) {
        Choice(String name, String about) {
            this(name, about, ItemStack.EMPTY);
        }
    }

    private static final int ROW = 20;
    private static final int TOP = 52;

    private final Screen back;
    private final List<Choice> all;
    private final Consumer<Choice> picked;
    private List<Choice> found;
    private String search = "";
    private int first;
    private int left;
    private int wide;
    private int rows;

    PickScreen(Screen back, String title, List<Choice> all, Consumer<Choice> picked) {
        super(Component.literal(title));
        this.back = back;
        this.all = all;
        this.picked = picked;
        found = all;
    }

    @Override
    protected void init() {
        wide = Math.min(300, width - 20);
        left = (width - wide) / 2;
        rows = Math.max(1, (height - TOP - 10) / ROW);
        EditBox box = new EditBox(font, left, 28, wide, 18, Component.literal("Search"));
        box.setHint(Component.literal("Search"));
        box.setValue(search);
        box.setResponder(text -> {
            search = text;
            first = 0;
            found = all.stream().filter(choice -> Text.hasWords(choice.name + " " + choice.about, text)).toList();
        });
        addRenderableWidget(box);
        setInitialFocus(box);
    }

    private Choice at(double x, double y) {
        int index = first + Math.floorDiv((int) y - TOP, ROW);
        return x < left || x >= left + wide || y < TOP || y >= TOP + rows * ROW || index >= found.size() ? null : found.get(index);
    }

    private void pick(Choice choice) {
        picked.accept(choice);
        minecraft.setScreen(back);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 12, Scheme.title());
        first = Math.clamp(first, 0, Math.max(0, found.size() - rows));
        Choice under = at(mouseX, mouseY);
        FirstDraw pictures = new FirstDraw();
        for (int i = first; i < Math.min(found.size(), first + rows); i++) {
            Choice choice = found.get(i);
            int y = TOP + (i - first) * ROW;
            g.fill(left, y, left + wide, y + ROW - 1, choice == under ? 0x60000000 | Scheme.title() & 0xFFFFFF : 0xB0101018);
            int x = left + 6;
            if (!choice.picture.isEmpty()) {
                if (pictures.allows(choice.picture)) g.item(choice.picture, left + 3, y + 1);
                x += 18;
            }
            g.text(font, choice.name, x, y + 6, 0xFFFFFFFF);
            x += font.width(choice.name) + 8;
            g.text(font, font.plainSubstrByWidth(choice.about, left + wide - x - 4), x, y + 6, 0xFF9A9AAE);
        }
        if (found.isEmpty()) g.text(font, all.isEmpty() ? "Nothing here yet. You can type it yourself" : "Nothing found", left + 6, TOP + 6, 0xFF9A9AAE);
        if (found.size() <= rows) return;
        int bar = Math.max(6, rows * ROW * rows / found.size());
        int y = TOP + (rows * ROW - bar) * first / (found.size() - rows);
        g.fill(left + wide + 1, y, left + wide + 3, y + bar, Scheme.title());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        Choice choice = at(event.x(), event.y());
        if (choice == null) return super.mouseClicked(event, doubled);
        pick(choice);
        return true;
    }

    /** Enter takes the first one. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!event.isConfirmation() || found.isEmpty()) return super.keyPressed(event);
        pick(found.getFirst());
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        first -= (int) Math.signum(scrollY) * 3;
        return true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(back);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
