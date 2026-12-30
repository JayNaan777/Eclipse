package dev.eclipse.live;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/** Every block with its picture. Click the one to change and then what it should look like. What you have is on the left. */
final class BlockScreen extends Screen {
    private record Choice(String id, String name, ItemStack stack) {}

    private static final int CELL = 18;
    private static final int ROW = 20;
    private static final int OWN = 96;
    private static final int TOP = 58;

    private static List<Choice> all;

    private final Swaps swaps;
    private List<Choice> found;
    private String search = "";
    /** The block to change, or null while none is chosen. */
    private Choice from;
    private int left;
    private int right;
    private int columns;
    private int rows;
    private int first;
    private int firstOwn;

    BlockScreen(Swaps swaps) {
        super(Component.literal("Block looks"));
        this.swaps = swaps;
        if (all == null) {
            all = new ArrayList<>();
            for (var item : BuiltInRegistries.ITEM) {
                if (!(item instanceof BlockItem block)) continue;
                ItemStack stack = new ItemStack(item);
                all.add(new Choice(BuiltInRegistries.BLOCK.getKey(block.getBlock()).getPath(), stack.getHoverName().getString(), stack));
            }
        }
        find();
    }

    private void find() {
        first = 0;
        found = all.stream().filter(choice -> Text.hasWords(choice.name, search)).toList();
    }

    @Override
    protected void init() {
        columns = Math.clamp((width - OWN - 40) / CELL, 3, 18);
        rows = Math.max(1, (height - TOP - 10) / CELL);
        left = (width - OWN - 16 - columns * CELL) / 2;
        right = left + OWN + 16;
        EditBox box = new EditBox(font, right, TOP - 20, columns * CELL, 16, Component.literal("Search blocks"));
        box.setHint(Component.literal("Search"));
        box.setValue(search);
        box.setResponder(text -> {
            search = text;
            find();
        });
        addRenderableWidget(box);
        List<String> own = swaps.phrases();
        firstOwn = Math.clamp(firstOwn, 0, Math.max(0, own.size() - ownRows()));
        for (int i = firstOwn; i < Math.min(own.size(), firstOwn + ownRows()); i++) {
            String line = own.get(i);
            addRenderableWidget(Sleek.of(Component.literal("x"), button -> {
                swaps.remove(line);
                rebuildWidgets();
            }).bounds(left + OWN - 18, TOP + (i - firstOwn) * ROW + 1, 18, 18).build());
        }
    }

    private int ownRows() {
        return Math.max(1, rows * CELL / ROW);
    }

    /** A block's picture. Some, such as water, have none and are only in the list with words. */
    private static ItemStack stack(String block) {
        return Looks.find(BuiltInRegistries.BLOCK, block).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    private Choice choice(double x, double y) {
        int column = Math.floorDiv((int) x - right, CELL);
        int row = Math.floorDiv((int) y - TOP, CELL);
        int index = (first + row) * columns + column;
        return column < 0 || column >= columns || row < 0 || row >= rows || index >= found.size() ? null : found.get(index);
    }

    private void picture(GuiGraphicsExtractor g, String block, int x, int y) {
        ItemStack stack = stack(block);
        if (stack.isEmpty()) g.text(font, font.plainSubstrByWidth(block, 26), x, y + 4, 0xFFFFFFFF);
        else g.item(stack, x, y);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 10, Scheme.title());
        g.text(font, from == null ? "1. Click the block to change" : "2. Click what it looks like", right, TOP - 32, 0xFFFFFFFF);
        if (from != null) {
            g.item(from.stack, left, TOP - 22);
            g.text(font, "> ?", left + 22, TOP - 18, Scheme.title());
        }
        List<String> own = swaps.phrases();
        if (own.isEmpty() && from == null) g.text(font, "None yet", left, TOP + 5, 0xFF9A9AAE);
        for (int i = firstOwn; i < Math.min(own.size(), firstOwn + ownRows()); i++) {
            int y = TOP + (i - firstOwn) * ROW;
            g.fill(left, y, left + OWN - 20, y + ROW - 1, 0xB0101018);
            // The file can be changed by hand.
            if (!(Swaps.parse(own.get(i)) instanceof String[] pair)) continue;
            picture(g, pair[0], left + 4, y + 1);
            g.text(font, ">", left + 33, y + 6, Scheme.title());
            picture(g, pair[1], left + 46, y + 1);
            if (mouseX >= left && mouseX < left + OWN - 20 && mouseY >= y && mouseY < y + ROW) g.setTooltipForNextFrame(Component.literal(own.get(i).replace('_', ' ')), mouseX, mouseY);
        }
        g.fill(right, TOP, right + columns * CELL, TOP + rows * CELL, 0xB0101018);
        int lines = Math.ceilDiv(found.size(), columns);
        first = Math.clamp(first, 0, Math.max(0, lines - rows));
        Choice under = choice(mouseX, mouseY);
        FirstDraw pictures = new FirstDraw();
        for (int i = first * columns; i < Math.min(found.size(), (first + rows) * columns); i++) {
            Choice choice = found.get(i);
            int x = right + i % columns * CELL;
            int y = TOP + (i / columns - first) * CELL;
            if (choice == from || choice == under) g.fill(x, y, x + CELL, y + CELL, (choice == from ? 0xC0000000 : 0x60000000) | Scheme.title() & 0xFFFFFF);
            if (pictures.allows(choice.stack)) g.item(choice.stack, x + 1, y + 1);
        }
        if (found.isEmpty()) g.text(font, "Nothing found", right + 4, TOP + 5, 0xFF9A9AAE);
        if (lines > rows) {
            int bar = Math.max(6, rows * CELL * rows / lines);
            int y = TOP + (rows * CELL - bar) * first / (lines - rows);
            g.fill(right + columns * CELL, y, right + columns * CELL + 2, y + bar, Scheme.title());
        }
        if (under != null) g.setTooltipForNextFrame(Component.literal(under.name), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        Choice choice = choice(event.x(), event.y());
        if (choice == null) return super.mouseClicked(event, doubled);
        if (from == null) from = choice;
        else {
            // The same one again takes it back.
            if (choice != from) swaps.add(from.id + " > " + choice.id);
            from = null;
        }
        search = "";
        int before = first;
        boolean searched = found.size() != all.size();
        find();
        if (!searched) first = before;
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (x >= right) first -= (int) Math.signum(scrollY);
        else {
            firstOwn -= (int) Math.signum(scrollY);
            rebuildWidgets();
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
