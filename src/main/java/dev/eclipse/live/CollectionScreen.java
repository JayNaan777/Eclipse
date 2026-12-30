package dev.eclipse.live;

import dev.eclipse.live.Trackers.Kind;
import dev.eclipse.live.Trackers.Piece;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Every drop there is, by who drops it. What you do not have yet is dark. */
final class CollectionScreen extends Screen {
    static final List<String> SHOWN = List.of("All", "Found", "Missing");
    static final List<String> ORDERS = List.of("Value", "Newest", "Rarest", "Name");
    private static final List<Kind> KINDS = Stream.of(Kind.values()).filter(Kind::collects).toList();
    private static final int TOP = 46;
    private static final int ROW = 20;
    private static final int SIDE = 126;
    private static final int SLOT = 22;
    private static final int COLUMNS = 12;
    private static final int DATES = 5;
    private static final int GREEN = 0xFF55FF55;
    private static final int GREY = 0xFF9A9AAE;
    /** Kept while the game runs, so it opens as you left it. */
    private static String which = SHOWN.getFirst();
    private static String order = ORDERS.getFirst();

    /** Null is all of them. */
    private Kind kind;
    private final DropLog log;
    /** What you have in a storage. DragSim's list has no pictures for the drops of Orion and the Voidbound. */
    private final Map<String, ItemStack> owned = new HashMap<>();
    private final Screen back;
    private Map<Kind, List<Piece>> all = Map.of();
    /** The same, one after the other. */
    private List<Piece> every = List.of();
    /** Found ones by kind, for the bars. Null is all of them. */
    private final Map<Kind, Long> had = new HashMap<>();
    private List<Piece> pieces = List.of();
    private String query = "";
    private int first;
    private int ticks;

    CollectionScreen(Kind kind, DropLog log, Storage storage, Screen back) {
        super(Component.literal("Collection log"));
        this.kind = kind;
        this.log = log;
        this.back = back;
        Widget.CATALOG.want();
        // Once, not again with every button you press.
        storage.pages(Minecraft.getInstance()).values().forEach(page -> page.stream().filter(stack -> !stack.isEmpty()).forEach(stack -> owned.putIfAbsent(Trackers.item(stack.getHoverName().getString()), stack)));
    }

    /** Whatever the filters leave, in that order. What you do not have comes last, except by value and name. */
    static List<Piece> shown(List<Piece> pieces, String which, String order, String query, ToDoubleFunction<String> price, ToLongFunction<String> last) {
        Map<String, Double> prices = new HashMap<>();
        pieces.forEach(piece -> prices.computeIfAbsent(piece.item(), price::applyAsDouble));
        Comparator<Piece> by = switch (order) {
            case "Newest" -> Comparator.comparingLong(piece -> piece.count() == 0 ? 1 : -last.applyAsLong(piece.item()));
            case "Rarest" -> Comparator.comparingDouble(piece -> piece.count() == 0 ? 1 : -(double) piece.kills() / piece.count());
            case "Name" -> Comparator.comparing(Piece::item);
            default -> Comparator.comparingDouble(piece -> -prices.get(piece.item()));
        };
        return pieces.stream().filter(piece -> which.equals("All") || which.equals("Found") == piece.count() > 0).filter(piece -> Text.hasWords(piece.item(), query))
            .sorted(by.thenComparing(Piece::item).thenComparing(Piece::kind)).toList();
    }

    /** "HD" for "heart of draco". */
    static String initials(String item) {
        return Stream.of(item.split(" ")).filter(word -> !word.matches("of|the|i?")).limit(3).map(word -> word.substring(0, 1).toUpperCase(Locale.ROOT)).collect(Collectors.joining());
    }

    static long found(List<Piece> pieces) {
        return pieces.stream().filter(piece -> piece.count() > 0).count();
    }

    /** What the tooltip says under the name. */
    static List<String> about(Piece piece, double price, String chance, List<String> dates) {
        Kind kind = piece.kind();
        List<String> lines = new ArrayList<>();
        if (piece.count() == 0) {
            lines.add("§c✘ §7Not in %,d ".formatted(piece.kills()) + kind.counted(piece.kills()));
        } else {
            long every = Math.round((double) piece.kills() / piece.count());
            lines.add("§a✔ §f%,dx".formatted(piece.count()) + (every < 2 ? "" : "§7, every %,d ".formatted(every) + kind.counted(2)));
            if (piece.longest() > 1) lines.add("§7Longest wait §f%,d ".formatted(piece.longest()) + kind.counted(2));
            if (piece.since() > 0) lines.add("§7Last one §f%,d ".formatted(piece.since()) + kind.counted(piece.since()) + " §7ago");
        }
        lines.add("§7From §f" + kind.label);
        if (!chance.isEmpty()) lines.add("§7" + chance);
        if (price > 0) lines.add("§7Worth §6" + Market.coins(price) + (piece.count() > 1 ? " §7each, §6" + Market.coins(price * piece.count()) + " §7in all" : ""));
        if (piece.count() > 0) dates.forEach(date -> lines.add("§8" + date));
        return lines;
    }

    @Override
    protected void init() {
        if (all.isEmpty()) read();
        else arrange();
        EditBox box = new EditBox(font, left(), 22, SIDE - 8, 18, Component.literal("Item name"));
        box.setHint(Component.literal("Item name"));
        box.setValue(query);
        box.setResponder(text -> {
            query = text;
            first = 0;
            arrange();
        });
        addRenderableWidget(box);
        choice("Show: " + which, 0, () -> which = after(SHOWN, which));
        choice("Order: " + order, 1, () -> order = after(ORDERS, order));
        source("All", null, 0);
        for (int i = 0; i < KINDS.size(); i++) source(KINDS.get(i).label, KINDS.get(i), i + 1);
    }

    private void choice(String label, int column, Runnable next) {
        addRenderableWidget(Sleek.of(Component.literal(label), button -> {
            next.run();
            first = 0;
            rebuildWidgets();
        }).bounds(left() + SIDE + column * 94, 22, 90, 18).build());
    }

    private void source(String label, Kind source, int row) {
        List<Piece> of = of(source);
        Sleek.choose(addRenderableWidget(Sleek.of(Component.literal(label + " " + had.getOrDefault(source, 0L) + "/" + of.size()), button -> {
            kind = source;
            first = 0;
            rebuildWidgets();
        }).bounds(left(), TOP + row * ROW, SIDE - 8, ROW - 2).build()), source == kind);
    }

    private static String after(List<String> choices, String choice) {
        return choices.get((choices.indexOf(choice) + 1) % choices.size());
    }

    private List<Piece> of(Kind source) {
        return source == null ? every : all.getOrDefault(source, List.of());
    }

    private void read() {
        Map<Kind, List<Piece>> now = new EnumMap<>(Kind.class);
        for (Kind each : KINDS) now.put(each, Trackers.collection(each, Widget.TRACKERS.stats(each, true)));
        // Nothing dropped since, so only a price can have changed.
        if (now.equals(all) && ticks % 200 != 0) return;
        all = now;
        every = KINDS.stream().map(all::get).flatMap(List::stream).toList();
        had.clear();
        had.put(null, found(every));
        all.forEach((each, of) -> had.put(each, found(of)));
        arrange();
    }

    private void arrange() {
        pieces = shown(of(kind), which, order, query, Trackers::price, item -> order.equals("Newest") ? log.of(item).stream().mapToLong(DropLog.Drop::time).findFirst().orElse(0) : 0);
    }

    /** Prices and drops can come while it is open. */
    @Override
    public void tick() {
        if (++ticks % 20 == 0) read();
    }

    private int left() {
        return width / 2 - 196;
    }

    private int rows() {
        return Math.max(1, (height - TOP - 14) / SLOT);
    }

    /** The drop in that place, or null. */
    private Piece at(double x, double y) {
        int column = Math.floorDiv((int) x - left() - SIDE, SLOT);
        int row = Math.floorDiv((int) y - TOP, SLOT);
        int place = (first + row) * COLUMNS + column;
        return column < 0 || column >= COLUMNS || row < 0 || row >= rows() || place >= pieces.size() ? null : pieces.get(place);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 8, Scheme.title());
        for (int row = 0; row <= KINDS.size(); row++) bar(g, row == 0 ? null : KINDS.get(row - 1), TOP + row * ROW + ROW - 4);
        int x0 = left() + SIDE;
        if (pieces.isEmpty()) g.centeredText(font, query.isBlank() ? which.equals("Found") ? "Nothing yet" : "You have all of them!" : "Nothing with that name", x0 + COLUMNS * SLOT / 2, TOP + 12, GREY);
        first = Math.clamp(first, 0, Math.max(0, (pieces.size() + COLUMNS - 1) / COLUMNS - rows()));
        Piece pointed = at(mouseX, mouseY);
        FirstDraw pictures = new FirstDraw();
        for (int i = first * COLUMNS; i < Math.min(pieces.size(), (first + rows()) * COLUMNS); i++) {
            Piece piece = pieces.get(i);
            int x = x0 + i % COLUMNS * SLOT;
            int y = TOP + (i / COLUMNS - first) * SLOT;
            boolean has = piece.count() > 0;
            g.fill(x, y, x + SLOT - 2, y + SLOT - 2, piece == pointed ? Scheme.title() : has ? 0xFF4A4A60 : 0xFF20202A);
            g.fill(x + 1, y + 1, x + SLOT - 3, y + SLOT - 3, has ? 0xFF26263A : 0xFF101018);
            ItemStack stack = Widget.CATALOG.knows(piece.item()) ? Widget.CATALOG.stack(piece.item()) : owned.get(piece.item());
            if (stack == null) g.centeredText(font, initials(piece.item()), x + SLOT / 2 - 1, y + (piece.count() > 1 ? 2 : 6), has ? -1 : GREY);
            else if (pictures.allows(stack)) g.item(stack, x + 2, y + 2);
            if (!has) g.fill(x + 1, y + 1, x + SLOT - 3, y + SLOT - 3, 0xB8101018);
            else if (piece.count() > 1) count(g, DamageNumbers.compact(piece.count()), x + SLOT - 3, y + SLOT - 3);
        }
        g.text(font, "Click an item for its page", x0, height - 11, GREY);
        if (pointed == null) return;
        List<Component> lines = new ArrayList<>(List.of(Component.literal(Widget.CATALOG.title(pointed.item())).withColor(Scheme.title() & 0xFFFFFF)));
        about(pointed, Trackers.price(pointed.item()), Trackers.expected(pointed.kind(), pointed.kills(), Widget.DROPS.of(pointed.item())), log.of(pointed.item()).stream().limit(DATES).map(DropLog::when).toList()).forEach(line -> lines.add(Component.literal(line)));
        g.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
    }

    /** At the lower right, small when it is long. */
    private void count(GuiGraphicsExtractor g, String text, int right, int bottom) {
        float size = font.width(text) > SLOT - 4 ? 0.5f : 1;
        g.pose().pushMatrix();
        g.pose().translate(right - font.width(text) * size, bottom - 8 * size);
        g.pose().scale(size);
        g.text(font, text, 0, 0, -1);
        g.pose().popMatrix();
    }

    private void bar(GuiGraphicsExtractor g, Kind source, int y) {
        List<Piece> of = of(source);
        int wide = SIDE - 12;
        long found = had.getOrDefault(source, 0L);
        g.fill(left() + 2, y, left() + 2 + wide, y + 1, 0x60FFFFFF);
        g.fill(left() + 2, y, left() + 2 + Math.round((float) wide * found / Math.max(1, of.size())), y + 1, found == of.size() ? GREEN : Scheme.title());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (super.mouseClicked(event, doubled)) return true;
        Piece piece = at(event.x(), event.y());
        if (piece == null) return false;
        minecraft.setScreen(new ItemPage(piece.item(), this));
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sideways, double up) {
        first -= (int) Math.signum(up);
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
