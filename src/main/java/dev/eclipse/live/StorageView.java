package dev.eclipse.live;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eclipse.Eclipse;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** All pages of /pv and the ender chest side by side, with your inventory below. The open one has the real slots of the server's menu, the others show what was in them. */
final class StorageView extends AbstractContainerScreen<ChestMenu> {
    static final String KEY = "storage_view";
    private static final Pattern PAGE = Pattern.compile("Storage Page (\\d+)(?: \\(\\d+/(\\d+)\\))?|Storage Page \\((\\d+)\\s*/\\s*(\\d+)\\)");
    private static final int CELL = 18;
    private static final int CARD = 9 * CELL + 4;
    private static final int TITLE = 13;
    private static final int GAP = 6;
    private static final int HEAD = 24;
    private static final int INVENTORY = TITLE + 4 * CELL + 6;
    private static final int FEWEST_ROWS = 3;
    /** Smaller than that, nobody can tell the items apart. */
    private static final float SMALLEST = 0.35f;
    /** So the title fits between the button and the search. */
    private static final int NARROWEST = 330;
    private static final int HIDDEN = -10_000;
    private static final long SOON = 2000;
    // Reflection, because the game's slots stay where they were made.
    private static final Field X = field("x");
    private static final Field Y = field("y");

    /** How many pages you have, the most that any menu told. */
    private static int known;
    /** These stay while you go from page to page, as every one is a new menu. */
    private static String query = "";
    private static float scroll;
    private static boolean plain;
    /** The one you clicked a page in, which stays until the server has opened that page. */
    private static StorageView leaving;
    /** The page you clicked. */
    private static int going;
    private static double cursorX;
    private static double cursorY;
    private static long left;

    private final Storage storage;
    private final SlotHighlight highlight;
    private final Component name;
    private final int[] places;
    /** 0 is the ender chest, and -1 the menu with all pages. */
    private final int open;
    private EditBox box;
    private Button normal;
    private Map<Integer, List<ItemStack>> pages = Map.of();
    private int total;
    private int columns = 1;
    private int rows = 6;
    float scale = 1;
    private int top;
    private int bottom;
    private int panelLeft;
    private int panelRight;
    private int gridX;
    private int bagX;
    /** The server has not sent the items yet, so those you left there stand in. */
    private boolean arriving;
    private boolean arranged;
    /** What the slots were placed for. */
    private String placed = "";
    private ItemStack pointed = ItemStack.EMPTY;
    private int realX;
    private int realY;
    /** What it is worth, from Storage total. */
    String worth = "";

    private static Field field(String name) {
        try {
            Field field = Slot.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private StorageView(ContainerScreen from, Minecraft mc, Storage storage, SlotHighlight highlight) {
        super(from.getMenu(), mc.player.getInventory(), from.getTitle());
        this.storage = storage;
        this.highlight = highlight;
        name = from.getTitle();
        open = number(name.getString());
        places = places(menu);
        known = Math.max(known, count(name.getString()));
        // Another page came at once, so the mouse should be where it was.
        if (isSoon()) returnCursor(mc);
        left = 0;
        leaving = null;
    }

    private static boolean isSoon() {
        return System.nanoTime() / 1_000_000 - left < SOON;
    }

    private static void returnCursor(Minecraft mc) {
        InputConstants.grabOrReleaseMouse(mc.getWindow(), InputConstants.CURSOR_NORMAL, cursorX, cursorY);
    }

    /** The server closes one page before it opens the next, and without this you would see the world in between. */
    private static void stay(Minecraft mc) {
        if (leaving == null) return;
        boolean closed = mc.player == null || leaving.menu != mc.player.containerMenu;
        if (mc.player != null && isSoon() && (mc.screen == leaving || mc.screen == null)) {
            if (mc.screen == leaving) return;
            mc.setScreen(leaving);
            returnCursor(mc);
            return;
        }
        // It never came.
        if (mc.screen == leaving && closed) mc.setScreen(null);
        leaving = null;
    }

    /** Called in every frame before the menu is drawn, so the game's own never shows up. */
    static void replace(Minecraft mc, Storage storage, SlotHighlight highlight) {
        stay(mc);
        if (mc.player == null || mc.player.containerMenu == mc.player.inventoryMenu) plain = false;
        else if (!plain && mc.screen instanceof ContainerScreen screen && number(screen.getTitle().getString()) >= -1 && Eclipse.CONFIG.on(KEY, true)) mc.setScreen(new StorageView(screen, mc, storage, highlight));
    }

    /** The page a menu shows: 0 is the ender chest, -1 the menu with all of them, and -2 anything else. */
    static int number(String title) {
        String text = Text.uncoloured(title).strip();
        if (text.equals("Storage")) return -1;
        if (text.equals("Ender Chest")) return 0;
        Matcher page = PAGE.matcher(text);
        return page.matches() ? Integer.parseInt(page.group(1) != null ? page.group(1) : page.group(3)) : -2;
    }

    private static int count(String title) {
        Matcher page = PAGE.matcher(Text.uncoloured(title).strip());
        if (!page.matches()) return 0;
        String all = page.group(2) != null ? page.group(2) : page.group(4);
        return all == null ? Integer.parseInt(page.group(1)) : Integer.parseInt(all);
    }

    /** The first row is where DragSim has the buttons, and those are nothing you own. */
    static int buttons(List<ItemStack> items) {
        List<ItemStack> first = items.subList(0, Math.min(9, items.size())).stream().filter(stack -> !stack.isEmpty()).toList();
        return items.size() > 9 && !first.isEmpty() && first.stream().allMatch(stack -> Storage.isButton(stack.getHoverName().getString())) ? 9 : 0;
    }

    /** The place of a page. The ender chest has the first row for itself. */
    static int column(int page, int columns) {
        return page == 0 ? 0 : (page - 1) % columns;
    }

    static int row(int page, int columns) {
        return page == 0 ? 0 : 1 + (page - 1) / columns;
    }

    @Override
    protected void init() {
        super.init();
        box = new EditBox(font, 0, 0, 120, 14, Component.literal("Search all pages"));
        box.setHint(Component.literal("Search all pages"));
        box.setValue(query);
        box.setResponder(text -> {
            query = text;
            highlight.look(text);
        });
        addRenderableWidget(box);
        normal = addRenderableWidget(Sleek.of(Component.literal("Normal menu"), button -> {
            plain = true;
            show(menu, places);
            minecraft.setScreen(new ContainerScreen(menu, minecraft.player.getInventory(), name));
        }).bounds(0, 0, 76, 14).build());
        placed = "";
    }

    private static int[] places(ChestMenu menu) {
        return menu.slots.stream().flatMapToInt(slot -> IntStream.of(slot.x, slot.y)).toArray();
    }

    /** Moves all slots out of view, and returns where they were. */
    static int[] hide(ChestMenu menu) {
        int[] places = places(menu);
        for (Slot slot : menu.slots) move(slot, HIDDEN, HIDDEN);
        return places;
    }

    static void show(ChestMenu menu, int[] places) {
        for (int i = 0; i < menu.slots.size(); i++) move(menu.slots.get(i), places[2 * i], places[2 * i + 1]);
    }

    private static void move(Slot slot, int x, int y) {
        try {
            X.setInt(slot, x);
            Y.setInt(slot, y);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private boolean isPage(Slot slot) {
        return !(slot.container instanceof Inventory);
    }

    /** Everything below is in the size of the screen divided by the scale, so that as many pages fit beside each other as you want. */
    private void arrange() {
        Map<Integer, List<ItemStack>> all = new TreeMap<>();
        storage.pages(minecraft).forEach((where, items) -> {
            int page = number(where);
            if (page >= 0) all.put(page, items.subList(buttons(items), items.size()));
        });
        List<ItemStack> live = menu.slots.stream().filter(this::isPage).map(Slot::getItem).toList();
        // Until the items are there, the page looks as you left it.
        int skipped = live.stream().allMatch(ItemStack::isEmpty) && all.containsKey(open) ? live.size() - all.get(open).size() : buttons(live);
        arriving = !Storage.isFilled(menu) && all.containsKey(open);
        if (open >= 0 && !arriving) all.put(open, live.subList(Math.clamp(skipped, 0, live.size()), live.size()));
        else if (open < 0) for (ItemStack button : live) known = Math.max(known, number(button.getHoverName().getString()));
        for (int page = 0; page <= known; page++) all.putIfAbsent(page, List.of());
        pages = all;
        known = Math.max(known, ((TreeMap<Integer, List<ItemStack>>) all).lastKey());
        rows = Math.max(FEWEST_ROWS, all.values().stream().mapToInt(items -> (items.size() + 8) / 9).max().orElse(0));

        int wanted = (int) Settings.number(KEY + ".columns", 5);
        // As many as you want, but not so small that nobody can see them.
        columns = Math.clamp(wanted, 1, Math.max(1, (int) (width / SMALLEST - GAP) / (CARD + GAP)));
        int wide = columns * (CARD + GAP) + GAP;
        scale = Math.min(1, (float) width / wide);
        int w = Math.round(width / scale);
        int h = Math.round(height / scale);
        gridX = (w - wide) / 2 + GAP;
        bagX = (w - CARD) / 2;
        total = (row(known, columns) + 1) * (cardHeight() + GAP) - GAP;
        int room = Math.min(total, h - HEAD - INVENTORY - 2 * GAP);
        top = (h - HEAD - room - GAP - INVENTORY) / 2 + HEAD;
        bottom = top + room;
        if (!arranged && open >= 0) {
            // The one you opened has to be in view.
            int y = row(open, columns) * (cardHeight() + GAP);
            scroll = Math.clamp(scroll, y + cardHeight() - room, Math.max(y + cardHeight() - room, y));
        }
        arranged = true;
        scroll = Math.clamp(scroll, 0, Math.max(0, total - room));
        int half = Math.min(w, Math.max(wide, NARROWEST)) / 2;
        panelLeft = w / 2 - half;
        panelRight = w / 2 + half;
        box.setPosition(panelRight - 126, top - 18);
        normal.setPosition(panelLeft + 6, top - 18);
        place(skipped);
    }

    private void place(int skipped) {
        String now = top + " " + gridX + " " + columns + " " + rows + " " + (int) scroll + " " + skipped + " " + bottom;
        if (now.equals(placed)) return;
        placed = now;
        leftPos = 0;
        topPos = 0;
        int page = 0;
        for (Slot slot : menu.slots) {
            if (!isPage(slot)) {
                int index = slot.getContainerSlot();
                int row = index < 9 ? 3 : index / 9 - 1;
                move(slot, bagX + 3 + index % 9 * CELL, bottom + GAP + TITLE + 1 + row * CELL + (row == 3 ? 3 : 0));
                continue;
            }
            int cell = page++ - skipped;
            int y = open < 0 ? HIDDEN : y(open) + TITLE + 1 + cell / 9 * CELL;
            // One that has scrolled out of view is not even drawn.
            boolean shown = open >= 0 && cell >= 0 && y + 16 > top && y < bottom;
            move(slot, shown ? x(open) + 3 + cell % 9 * CELL : HIDDEN, shown ? y : HIDDEN);
        }
    }

    private int cardHeight() {
        return TITLE + rows * CELL + 3;
    }

    private int x(int page) {
        return page == 0 ? bagX : gridX + column(page, columns) * (CARD + GAP);
    }

    private int y(int page) {
        return top + row(page, columns) * (cardHeight() + GAP) - (int) scroll;
    }

    private static String label(int page) {
        return page == 0 ? "Ender Chest" : "Page " + page;
    }

    /** The page there, or -1. */
    private int page(double x, double y) {
        if (y < top || y >= bottom) return -1;
        for (int page : pages.keySet()) if (x >= x(page) && x < x(page) + CARD && y >= y(page) && y < y(page) + cardHeight()) return page;
        return -1;
    }

    private boolean isFound(ItemStack stack) {
        return query.isBlank() || !stack.isEmpty() && Text.hasWords(Text.uncoloured(stack.getHoverName().getString()), query);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        realX = mouseX;
        realY = mouseY;
        cursorX = minecraft.mouseHandler.xpos();
        cursorY = minecraft.mouseHandler.ypos();
        arrange();
        g.pose().pushMatrix();
        g.pose().scale(scale);
        draw(g, (int) (mouseX / scale), (int) (mouseY / scale));
        // The real slots are over all that.
        g.nextStratum();
        g.enableScissor(0, top, Math.round(width / scale), bottom);
        highlight.draw(this, g, this::isPage);
        g.disableScissor();
        highlight.draw(this, g, slot -> !isPage(slot));
        super.extractRenderState(g, (int) (mouseX / scale), (int) (mouseY / scale), delta);
        g.pose().popMatrix();
    }

    private void draw(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.fill(panelLeft, top - HEAD, panelRight, bottom + GAP + INVENTORY, 0xE0101018);
        g.fill(panelLeft, top - HEAD, panelRight, top - HEAD + 1, Scheme.title());
        g.centeredText(font, worth.isEmpty() ? "Storage" : "Storage, " + worth.toLowerCase(Locale.ROOT), (panelLeft + panelRight) / 2, top - 15, Scheme.title());
        int over = page(mouseX, mouseY);
        int lit = leaving == this ? going : open;
        pointed = ItemStack.EMPTY;
        FirstDraw pictures = new FirstDraw();
        g.enableScissor(panelLeft, top, panelRight, bottom);
        for (var entry : pages.entrySet()) {
            int page = entry.getKey();
            int x = x(page);
            int y = y(page);
            if (y >= bottom || y + cardHeight() <= top) continue;
            // The game looks for overlaps within a layer only, and cards have none.
            g.nextStratum();
            card(g, x, y, page == lit ? Scheme.title() : page == over ? 0xFF7A7A92 : 0xFF2C2C3A, cardHeight());
            long found = query.isBlank() ? 0 : entry.getValue().stream().filter(this::isFound).count();
            g.text(font, label(page) + (found > 0 ? ", " + found + " found" : ""), x + 4, y + 3, page == lit || found > 0 ? Scheme.title() : 0xFFE6E6F0);
            if (entry.getValue().isEmpty()) g.text(font, "Click to open it", x + 4, y + TITLE + 5, 0xFF9A9AAE);
            grid(g, x, y, entry.getValue().size());
            if (page == open && !arriving) continue;
            for (int i = 0; i < entry.getValue().size(); i++) {
                ItemStack stack = entry.getValue().get(i);
                int itemX = x + 3 + i % 9 * CELL;
                int itemY = y + TITLE + 1 + i / 9 * CELL;
                if (stack.isEmpty()) continue;
                if (page == over && mouseX >= itemX - 1 && mouseX < itemX + 17 && mouseY >= itemY - 1 && mouseY < itemY + 17) {
                    pointed = stack;
                    g.fill(itemX, itemY, itemX + 16, itemY + 16, 0x50FFFFFF);
                }
                if (itemY >= bottom || itemY + 16 <= top || !pictures.allows(stack)) continue;
                Rarity.draw(g, stack, itemX, itemY);
                g.fakeItem(stack, itemX, itemY);
                g.itemDecorations(font, stack, itemX, itemY);
                if (!isFound(stack)) g.fill(itemX, itemY, itemX + 16, itemY + 16, 0xC0101018);
            }
        }
        g.disableScissor();
        card(g, bagX, bottom + GAP, 0xFF2C2C3A, INVENTORY - 2);
        g.text(font, "Inventory", bagX + 4, bottom + GAP + 3, 0xFFE6E6F0);
        grid(g, bagX, bottom + GAP, 27);
        grid(g, bagX, bottom + GAP + 3 * CELL + 3, 9);
        if (total > bottom - top) {
            int bar = (bottom - top) * (bottom - top) / total;
            int at = top + Math.round((bottom - top - bar) * scroll / (total - (bottom - top)));
            g.fill(panelRight - 3, at, panelRight - 1, at + bar, 0x80FFFFFF);
        }
    }

    private static void card(GuiGraphicsExtractor g, int x, int y, int frame, int height) {
        g.fill(x, y, x + CARD, y + height, frame);
        g.fill(x + 1, y + 1, x + CARD - 1, y + height - 1, 0xFF181822);
    }

    private static void grid(GuiGraphicsExtractor g, int x, int y, int slots) {
        for (int i = 0; i < slots; i++) {
            int left = x + 3 + i % 9 * CELL;
            int top = y + TITLE + 1 + i / 9 * CELL;
            g.fill(left, top, left + 16, top + 16, 0x18FFFFFF);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {}

    @Override
    protected void extractSlot(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY) {
        if (slot.x == HIDDEN) return;
        if (isPage(slot)) g.enableScissor(0, top, Math.round(width / scale), bottom);
        super.extractSlot(g, slot, mouseX, mouseY);
        if (slot.hasItem() && !isFound(slot.getItem())) g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0xC0101018);
        if (isPage(slot)) g.disableScissor();
    }

    /** At the real mouse, because the game draws it later and in full size. */
    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (hoveredSlot == null && !pointed.isEmpty() && menu.getCarried().isEmpty()) g.setTooltipForNextFrame(font, pointed, realX, realY);
        else super.extractTooltip(g, realX, realY);
    }

    @Override
    protected boolean isHovering(int x, int y, int wide, int high, double mouseX, double mouseY) {
        // What has scrolled out of view cannot be clicked. The inventory is below that.
        return (y > bottom || mouseY >= top && mouseY < bottom) && super.isHovering(x, y, wide, high, mouseX, mouseY);
    }

    private MouseButtonEvent scaled(MouseButtonEvent event) {
        return new MouseButtonEvent(event.x() / scale, event.y() / scale, event.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent real, boolean doubled) {
        MouseButtonEvent event = scaled(real);
        int page = page(event.x(), event.y());
        // Holding something, the server would drop it with the next menu.
        if (page >= 0 && page != open && menu.getCarried().isEmpty()) {
            left = System.nanoTime() / 1_000_000;
            leaving = this;
            going = page;
            storage.leave(this);
            minecraft.player.connection.sendCommand(StorageOverview.command(page == 0 ? "Ender Chest" : "Storage Page " + page));
            return true;
        }
        boolean used = super.mouseClicked(event, doubled);
        if (!box.isMouseOver(event.x(), event.y())) setFocused(null);
        return used;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(scaled(event));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double x, double y) {
        return super.mouseDragged(scaled(event), x / scale, y / scale);
    }

    /** All of it is the menu, so a click beside a page must not throw away what you hold. */
    @Override
    protected boolean hasClickedOutside(double x, double y, int left, int top) {
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sideways, double up) {
        if (super.mouseScrolled(x / scale, y / scale, sideways, up)) return true;
        scroll -= (float) up * 2 * CELL;
        return true;
    }

    /** You closed it, not the server. */
    @Override
    public void onClose() {
        leaving = null;
        left = 0;
        super.onClose();
    }

    /** Otherwise the inventory key would close the menu while you type. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (getFocused() != box || event.isEscape()) return super.keyPressed(event);
        box.keyPressed(event);
        return true;
    }
}
