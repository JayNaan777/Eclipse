package dev.eclipse.live;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Your inventory on the left. Click an item there, and on the right what it should look like. */
final class LookScreen extends Screen {
    /** An item of the game. Its stack has no name of its own, so no look changes it. */
    private record Choice(String id, String name, ItemStack stack) {}

    private static final int CELL = 18;
    private static final int OWN = 9 * CELL;
    private static final int TOP = 52;

    private static List<Choice> all;

    private final Looks looks;
    private List<Choice> found;
    private String search = "";
    private String chosen;
    private Button reset;
    private int left;
    private int right;
    private int columns;
    private int rows;
    private int first;

    LookScreen(Looks looks) {
        super(Component.literal("Item looks"));
        this.looks = looks;
        if (all == null) {
            all = new ArrayList<>();
            for (var item : BuiltInRegistries.ITEM) {
                if (item == Items.AIR) continue;
                ItemStack stack = new ItemStack(item);
                String name = stack.getHoverName().getString();
                stack.set(DataComponents.CUSTOM_NAME, Component.literal(" "));
                all.add(new Choice(BuiltInRegistries.ITEM.getKey(item).getPath(), name, stack));
            }
        }
        found = all;
    }

    @Override
    protected void init() {
        columns = Math.clamp((width - OWN - 40) / CELL, 3, 14);
        rows = Math.max(1, (height - TOP - 10) / CELL);
        left = (width - OWN - 16 - columns * CELL) / 2;
        right = left + OWN + 16;
        EditBox box = new EditBox(font, right, TOP - 20, columns * CELL, 16, Component.literal("Search items"));
        box.setHint(Component.literal("Search"));
        box.setValue(search);
        box.setResponder(text -> {
            search = text;
            first = 0;
            found = all.stream().filter(choice -> Text.hasWords(choice.name, text)).toList();
        });
        addRenderableWidget(box);
        reset = addRenderableWidget(Button.builder(Component.literal("Its own look"), button -> clear()).bounds(left, TOP + 5 * CELL + 28, OWN, 20).build());
        reset.active = look() != null;
    }

    /** The entry that changes the chosen item, or null. */
    private String look() {
        return chosen == null ? null : Looks.fits(chosen, looks.items.pairs().keySet());
    }

    private void clear() {
        for (String words = look(); words != null; words = look()) {
            for (String line : List.copyOf(looks.items.phrases())) if (Swaps.parse(line) instanceof String[] pair && pair[0].equals(words)) looks.items.remove(line);
        }
        reset.active = false;
    }

    /** Your own slot there, or -1. The hotbar is the last row but one, and armour comes under it. */
    private int slot(double x, double y) {
        int column = Math.floorDiv((int) x - left, CELL);
        int row = Math.floorDiv((int) y - TOP, CELL);
        if (column < 0 || column > 8 || row < 0 || row > 4) return -1;
        if (row < 3) return 9 + row * 9 + column;
        if (row == 3) return column;
        return column < 5 ? Inventory.INVENTORY_SIZE + (column < 4 ? 3 - column : 4) : -1;
    }

    private Choice choice(double x, double y) {
        int column = Math.floorDiv((int) x - right, CELL);
        int row = Math.floorDiv((int) y - TOP, CELL);
        int index = (first + row) * columns + column;
        return column < 0 || column >= columns || row < 0 || row >= rows || index >= found.size() ? null : found.get(index);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 10, Scheme.title());
        g.text(font, chosen == null ? "1. Click your item" : "2. Click its new look", left, TOP - 16, 0xFFFFFFFF);
        g.fill(left, TOP, left + OWN, TOP + 5 * CELL, 0xB0101018);
        g.fill(right, TOP, right + columns * CELL, TOP + rows * CELL, 0xB0101018);
        if (minecraft.player == null) return;
        Inventory own = minecraft.player.getInventory();
        for (int y = TOP; y < TOP + 5 * CELL; y += CELL) for (int x = left; x < left + OWN; x += CELL) {
            int slot = slot(x, y);
            if (slot == -1) continue;
            ItemStack stack = own.getItem(slot);
            if (chosen != null && !stack.isEmpty() && name(stack).equals(chosen)) g.fill(x, y, x + CELL, y + CELL, 0x80000000 | Scheme.title() & 0xFFFFFF);
            g.item(stack, x + 1, y + 1);
        }
        if (chosen != null) g.text(font, font.plainSubstrByWidth(chosen, OWN), left, TOP + 5 * CELL + 10, Scheme.title());
        int lines = Math.ceilDiv(found.size(), columns);
        first = Math.clamp(first, 0, Math.max(0, lines - rows));
        for (int i = first * columns; i < Math.min(found.size(), (first + rows) * columns); i++) {
            g.item(found.get(i).stack, right + i % columns * CELL + 1, TOP + (i / columns - first) * CELL + 1);
        }
        if (found.isEmpty()) g.text(font, "Nothing found", right + 4, TOP + 5, 0xFF9A9AAE);
        if (lines > rows) {
            int bar = Math.max(6, rows * CELL * rows / lines);
            int y = TOP + (rows * CELL - bar) * first / (lines - rows);
            g.fill(right + columns * CELL, y, right + columns * CELL + 2, y + bar, Scheme.title());
        }
        Choice choice = choice(mouseX, mouseY);
        int slot = slot(mouseX, mouseY);
        if (choice != null) g.setTooltipForNextFrame(Component.literal(choice.name), mouseX, mouseY);
        else if (slot != -1 && !own.getItem(slot).isEmpty()) g.setTooltipForNextFrame(own.getItem(slot).getHoverName(), mouseX, mouseY);
    }

    /** How a look is saved, without what would split it. */
    private static String name(ItemStack stack) {
        return Text.uncoloured(stack.getHoverName().getString()).replace('>', ' ').strip();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int slot = slot(event.x(), event.y());
        Choice choice = choice(event.x(), event.y());
        if (slot != -1 && minecraft.player != null && !minecraft.player.getInventory().getItem(slot).isEmpty()) {
            chosen = name(minecraft.player.getInventory().getItem(slot));
            reset.active = look() != null;
            return true;
        }
        if (choice == null || chosen == null) return super.mouseClicked(event, doubled);
        looks.items.add(chosen + " > " + choice.id);
        reset.active = true;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        first -= (int) Math.signum(scrollY);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
