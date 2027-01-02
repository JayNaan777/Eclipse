package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** All armor sets of the wardrobe side by side, each on a figure of you. Those on other pages are as you last saw them. */
final class WardrobeView extends AbstractContainerScreen<ChestMenu> {
    static final String KEY = "wardrobe_view";
    private static final int COLUMNS = 9;
    private static final int WIDE = 84;
    private static final int TITLE = 13;
    private static final int FIGURE = 84;
    private static final int HIGH = TITLE + FIGURE + 3;
    private static final int GAP = 6;
    private static final int HEAD = 24;
    private static final int PANEL = COLUMNS * (WIDE + GAP) + GAP;
    private static final long SOON = 300;
    private static final List<ItemStack> NOTHING = List.of(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);

    /** The last slot that any page told. */
    private static int known;
    private static boolean plain;
    /** The one you clicked a set in, which stays while the server goes to that set. */
    private static WardrobeView leaving;
    private static long left;
    private static double cursorX;
    private static double cursorY;

    private final WardrobeKeys keys;
    private final Looks looks;
    private final int[] places;
    private Map<Integer, List<ItemStack>> sets = Map.of();
    private float scale = 1;
    private int panelX;
    private int panelY;

    private WardrobeView(ContainerScreen from, Minecraft mc, WardrobeKeys keys, Looks looks) {
        super(from.getMenu(), mc.player.getInventory(), from.getTitle());
        this.keys = keys;
        this.looks = looks;
        places = StorageView.hide(menu);
    }

    /** Called in every frame before the menu is drawn, so the game's own never shows up. */
    static void replace(Minecraft mc, WardrobeKeys keys, Looks looks) {
        if (leaving != null) {
            boolean waits = mc.player != null && (keys.isBusy() || System.nanoTime() / 1_000_000 - left < SOON);
            if (waits && mc.screen == null) {
                mc.setScreen(leaving);
                KeepCursor.move(mc, cursorX, cursorY);
            } else if (!waits || mc.screen != leaving) {
                // Nothing came after it.
                if (mc.screen == leaving && (mc.player == null || mc.player.containerMenu != leaving.menu)) mc.setScreen(null);
                leaving = null;
            }
        }
        if (mc.player == null || mc.player.containerMenu == mc.player.inventoryMenu) plain = false;
        else if (!plain && mc.screen instanceof ContainerScreen screen && WardrobeKeys.isWardrobe(screen.getTitle().getString()) && hasSets(screen.getMenu()) && Eclipse.CONFIG.on(KEY, true)) mc.setScreen(new WardrobeView(screen, mc, keys, looks));
    }

    /** Or it has no items yet. */
    private static boolean hasSets(ChestMenu menu) {
        return !Storage.isFilled(menu) || menu.slots.stream().anyMatch(slot -> WardrobeKeys.number(PetKeys.name(slot)) > 0);
    }

    @Override
    protected void init() {
        super.init();
        arrange();
        addRenderableWidget(Sleek.of(Component.literal("Normal menu"), button -> normal()).bounds(panelX + 6, panelY + 5, 76, 14).build());
    }

    private void normal() {
        plain = true;
        StorageView.show(menu, places);
        minecraft.setScreen(new ContainerScreen(menu, minecraft.player.getInventory(), title));
    }

    /** Whole rows, as the last page can have fewer buttons. */
    static int rows(int slots) {
        return Math.max(1, (slots + COLUMNS - 1) / COLUMNS);
    }

    private void arrange() {
        Map<Integer, List<ItemStack>> all = new TreeMap<>();
        WardrobeSets.pieces(minecraft).forEach((number, pieces) -> all.put(Integer.parseInt(number), pieces));
        for (Slot slot : menu.slots) known = Math.max(known, WardrobeKeys.number(PetKeys.name(slot)));
        for (int number : all.keySet()) known = Math.max(known, number);
        int rows = rows(known);
        // Empty ones too, so every set keeps its place.
        for (int number = 1; number <= rows * COLUMNS; number++) all.putIfAbsent(number, NOTHING);
        boolean more = all.size() != sets.size();
        sets = all;
        int high = HEAD + rows * (HIGH + GAP);
        scale = Math.min(1, Math.min((float) width / PANEL, (float) height / high));
        panelX = (Math.round(width / scale) - PANEL) / 2;
        panelY = (Math.round(height / scale) - high) / 2;
        // The button goes with the panel.
        if (more && !children().isEmpty()) rebuildWidgets();
    }

    private int x(int place) {
        return panelX + GAP + place % COLUMNS * (WIDE + GAP);
    }

    private int y(int place) {
        return panelY + HEAD + place / COLUMNS * (HIGH + GAP);
    }

    /** What the button of a set says, when that is on this page. */
    private String button(int number) {
        return menu.slots.stream().map(PetKeys::name).filter(name -> WardrobeKeys.number(name) == number).findFirst().orElse("");
    }

    private int worn() {
        for (int number : sets.keySet()) if (WardrobeKeys.isWorn(button(number))) return number;
        String number = WardrobeSets.number(minecraft);
        return number.isEmpty() ? 0 : Integer.parseInt(number);
    }

    /** The set there, or 0. */
    private int at(double x, double y) {
        int place = 0;
        for (int number : sets.keySet()) {
            if (x >= x(place) && x < x(place) + WIDE && y >= y(place) && y < y(place) + HIGH) return number;
            place++;
        }
        return 0;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        cursorX = minecraft.mouseHandler.xpos();
        cursorY = minecraft.mouseHandler.ypos();
        arrange();
        g.pose().pushMatrix();
        g.pose().scale(scale);
        ItemStack pointed = draw(g, (int) (mouseX / scale), (int) (mouseY / scale));
        g.nextStratum();
        super.extractRenderState(g, (int) (mouseX / scale), (int) (mouseY / scale), delta);
        g.pose().popMatrix();
        if (!pointed.isEmpty()) g.setTooltipForNextFrame(font, pointed, mouseX, mouseY);
    }

    /** The piece under the mouse. */
    private ItemStack draw(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.fill(panelX, panelY, panelX + PANEL, y(sets.size() - 1) + HIGH + GAP, 0xE0101018);
        g.fill(panelX, panelY, panelX + PANEL, panelY + 1, Scheme.title());
        g.centeredText(font, "Wardrobe", panelX + PANEL / 2, panelY + 9, Scheme.title());
        int worn = worn();
        int over = at(mouseX, mouseY);
        ItemStack pointed = ItemStack.EMPTY;
        FirstDraw pictures = new FirstDraw();
        int place = 0;
        for (var set : sets.entrySet()) {
            int number = set.getKey();
            int x = x(place);
            int y = y(place++);
            boolean lit = number == worn || keys.isBusy(number);
            // The game looks for overlaps within a layer only, and cards have none.
            g.nextStratum();
            g.fill(x, y, x + WIDE, y + HIGH, lit ? Scheme.title() : number == over ? 0xFF7A7A92 : 0xFF2C2C3A);
            g.fill(x + 1, y + 1, x + WIDE - 1, y + HIGH - 1, 0xFF181822);
            g.text(font, "Slot " + number + (number == worn ? ", worn" : ""), x + 4, y + 3, lit ? Scheme.title() : 0xFFE6E6F0);
            if (set.getValue().stream().allMatch(ItemStack::isEmpty)) {
                // "Slot 3 · Empty"
                String says = Text.uncoloured(button(number)).replaceFirst(".*· *", "");
                g.centeredText(font, says.isEmpty() ? "Empty" : says, x + WIDE / 2, y + HIGH / 2, 0xFF9A9AAE);
                continue;
            }
            figure(g, set.getValue(), number == over, x + 2, y + TITLE);
            for (int i = 0; i < set.getValue().size(); i++) {
                ItemStack piece = set.getValue().get(i);
                int itemX = x + WIDE - 20;
                int itemY = y + TITLE + 3 + i * 20;
                g.fill(itemX, itemY, itemX + 16, itemY + 16, 0x18FFFFFF);
                if (piece.isEmpty()) continue;
                if (mouseX >= itemX - 1 && mouseX < itemX + 17 && mouseY >= itemY - 1 && mouseY < itemY + 17) pointed = piece;
                if (!pictures.allows(piece)) continue;
                Rarity.draw(g, piece, itemX, itemY);
                g.fakeItem(piece, itemX, itemY);
            }
        }
        return pointed;
    }

    /** You in that armor, with your own looks on it. */
    private void figure(GuiGraphicsExtractor g, List<ItemStack> pieces, boolean turns, int x, int y) {
        if (!(minecraft.getEntityRenderDispatcher().getRenderer(minecraft.player).createRenderState(minecraft.player, 1) instanceof HumanoidRenderState you)) return;
        Looks.hold(minecraft.player, you, ItemStack.EMPTY, ItemStack.EMPTY);
        Looks.hat(minecraft.player, you, looks.look(pieces.get(0)));
        you.chestEquipment = looks.look(pieces.get(1));
        you.legsEquipment = looks.look(pieces.get(2));
        you.feetEquipment = looks.look(pieces.get(3));
        // A figure is not moved by what is drawn around it.
        LookScreen.figure(g, you, turns, Math.round(x * scale), Math.round(y * scale), Math.round((WIDE - 24) * scale), Math.round(FIGURE * scale));
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {}

    /** None of the real slots are here, and a click must not throw anything away. */
    @Override
    protected boolean hasClickedOutside(double x, double y, int left, int top) {
        return false;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        MouseButtonEvent scaled = new MouseButtonEvent(event.x() / scale, event.y() / scale, event.buttonInfo());
        int number = at(scaled.x(), scaled.y());
        if (number == 0) return super.mouseClicked(scaled, doubled);
        leaving = this;
        left = System.nanoTime() / 1_000_000;
        keys.wear(minecraft, menu, number);
        return true;
    }

    /** You closed it, not the server. */
    @Override
    public void onClose() {
        leaving = null;
        keys.stop();
        super.onClose();
    }
}
