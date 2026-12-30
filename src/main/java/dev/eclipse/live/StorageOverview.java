package dev.eclipse.live;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** All storages you opened, side by side as you last saw them. */
final class StorageOverview extends Screen {
    private record Page(String where, List<ItemStack> items, int x, int y, int height) {}

    private static final int SLOT = 18;
    static final int WIDTH = 9 * SLOT;
    private static final int GAP = 10;
    private static final int TOP = 58;
    private static final Pattern PAGE = Pattern.compile("Storage Page (\\d+)");

    private final Storage storage;
    private final SlotHighlight highlight;
    private final Waypoints waypoints;
    private String query = "";
    private List<Page> pages = List.of();
    private int total;
    private int scroll;

    StorageOverview(Storage storage, SlotHighlight highlight, Waypoints waypoints) {
        super(Component.literal("Storage overview"));
        this.storage = storage;
        this.highlight = highlight;
        this.waypoints = waypoints;
    }

    @Override
    protected void init() {
        EditBox box = new EditBox(font, width / 2 - 100, 32, 200, 20, Component.literal("Item name"));
        box.setHint(Component.literal("Item name"));
        box.setValue(query);
        box.setResponder(text -> {
            query = text;
            highlight.look(text);
            scroll = 0;
            arrange();
        });
        addRenderableWidget(box);
        setInitialFocus(box);
        arrange();
    }

    /** Fills the columns from the left, always the shortest one next. */
    private void arrange() {
        int columns = Math.max(1, (width - GAP) / (WIDTH + GAP));
        int left = (width - columns * (WIDTH + GAP) + GAP) / 2;
        int[] heights = new int[columns];
        // Room for the frame of the first row.
        Arrays.fill(heights, 3);
        pages = storage.pages(minecraft).entrySet().stream().filter(page -> page.getValue().stream().anyMatch(stack -> !stack.isEmpty() && !Storage.isButton(stack.getHoverName().getString()))).filter(page -> query.isBlank() || page.getValue().stream().anyMatch(this::found)).map(page -> {
            int column = 0;
            for (int i = 1; i < columns; i++) if (heights[i] < heights[column]) column = i;
            int height = 12 + height(page.getValue());
            Page placed = new Page(page.getKey(), page.getValue(), left + column * (WIDTH + GAP), heights[column], height);
            heights[column] += height + GAP;
            return placed;
        }).toList();
        total = Arrays.stream(heights).max().orElse(0);
        scroll = Math.clamp(scroll, 0, Math.max(0, total - (height - TOP)));
    }

    static int height(List<ItemStack> items) {
        return (items.size() + 8) / 9 * SLOT;
    }

    /** Rows of nine, with the marked ones in amber. */
    static void items(GuiGraphicsExtractor g, Font font, List<ItemStack> items, int left, int top, FirstDraw pictures, Predicate<ItemStack> marked) {
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            int x = left + i % 9 * SLOT;
            int y = top + i / 9 * SLOT;
            g.fill(x, y, x + SLOT - 1, y + SLOT - 1, marked.test(stack) ? Scheme.title() : 0x30FFFFFF);
            if (stack.isEmpty() || !pictures.allows(stack)) continue;
            if (!marked.test(stack)) Rarity.draw(g, stack, x, y);
            g.fakeItem(stack, x, y);
            g.itemDecorations(font, stack, x, y);
        }
    }

    private boolean found(ItemStack stack) {
        return !stack.isEmpty() && Text.hasWords(Text.uncoloured(stack.getHoverName().getString()), query);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 14, Scheme.title());
        if (pages.isEmpty()) g.centeredText(font, query.isBlank() ? "Open your storages once to fill this" : "Not found in the storages you opened", width / 2, TOP + 6, 0xFF9A9AAE);
        ItemStack pointed = ItemStack.EMPTY;
        FirstDraw pictures = new FirstDraw();
        g.enableScissor(0, TOP, width, height);
        for (Page page : pages) {
            int y = TOP + page.y - scroll;
            if (y > height || y + page.height < TOP) continue;
            boolean over = mouseY >= TOP && mouseX >= page.x && mouseX < page.x + WIDTH && mouseY >= y && mouseY < y + page.height;
            g.fill(page.x - 2, y - 2, page.x + WIDTH + 2, y + page.height + 2, over ? 0xE0303040 : 0xE0101018);
            g.text(font, font.plainSubstrByWidth(page.where, WIDTH), page.x, y, over ? Scheme.title() : 0xFFFFFFFF);
            items(g, font, page.items, page.x, y + 12, pictures, stack -> !query.isBlank() && found(stack));
            int column = Math.floorDiv(mouseX - page.x, SLOT);
            int slot = Math.floorDiv(mouseY - y - 12, SLOT) * 9 + column;
            if (over && column < 9 && slot >= 0 && slot < page.items.size()) pointed = page.items.get(slot);
        }
        g.disableScissor();
        if (!pointed.isEmpty()) g.setTooltipForNextFrame(font, pointed, mouseX, mouseY);
    }

    /** Opens the storage, or marks a chest in the world. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() == 0 && event.y() >= TOP) {
            for (Page page : pages) {
                double y = event.y() - TOP + scroll - page.y;
                if (event.x() < page.x || event.x() >= page.x + WIDTH || y < 0 || y >= page.height) continue;
                String command = command(page.where);
                if (command != null) {
                    minecraft.setScreen(null);
                    minecraft.player.connection.sendCommand(command);
                } else if (waypoints.markChest(minecraft, page.where)) {
                    minecraft.setScreen(null);
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubled);
    }

    /** What opens that page from anywhere, or null. */
    static String command(String where) {
        Matcher page = PAGE.matcher(where);
        return page.matches() ? "storage " + page.group(1) : where.equals("Ender Chest") ? "ec" : null;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        scroll = Math.clamp(scroll - (int) (scrollY * 2 * SLOT), 0, Math.max(0, total - (height - TOP)));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
