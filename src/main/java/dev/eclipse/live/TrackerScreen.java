package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Everything a profit tracker counted, one page for each boss. */
final class TrackerScreen extends Screen {
    private static final int TOP = 87;
    private static final int TABLE = TOP + 54;
    private static final int ROW = 18;
    private static final int GREEN = 0xFF55FF55;
    private static final int RED = 0xFFFF6B6B;
    private static final int GOLD = 0xFFFFC46B;
    private static final int GREY = 0xFF9A9AAE;
    /** Kept while the game runs, so it opens where you left it. */
    private static Trackers.Kind kind;
    private final DropLog dropLog;
    private final Storage storage;
    private int first;
    private boolean sure;

    /** Without a kind it opens what you did last. */
    TrackerScreen(Trackers.Kind wanted, DropLog dropLog, Storage storage) {
        super(Component.literal("Profit trackers"));
        this.dropLog = dropLog;
        this.storage = storage;
        Trackers.Kind current = wanted != null ? wanted : Widget.TRACKERS.current(System.nanoTime() / 1_000_000);
        if (current != null) kind = current;
        if (kind == null) kind = Trackers.Kind.REVENANT;
        Widget.CATALOG.want();
    }

    @Override
    protected void init() {
        Trackers.Kind[] kinds = Trackers.Kind.values();
        for (int i = 0; i < kinds.length; i++) {
            Trackers.Kind each = kinds[i];
            Sleek.choose(button(each.label, left() + i % 6 * 68, 22 + i / 6 * 20, 61, asked -> {
                kind = each;
                first = 0;
            }), each == kind);
        }
        addRenderableWidget(Sleek.of(Component.literal("Collection"), button -> minecraft.setScreen(new CollectionScreen(kind, dropLog, storage, this)))
            .bounds(left() + 4 * 68, 42, 61, 18).build()).active = kind.collects();
        button("Copy", left() + 5 * 68, 42, 61, asked -> minecraft.keyboardHandler.setClipboard(copied()));
        addRenderableWidget(Sleek.of(Component.literal("Past sessions"), button -> minecraft.setScreen(new PhraseScreen("Past sessions", "Each one ends when you reset it or close the game", Widget.TRACKERS.past))).bounds(left(), height - 20, 98, 18).build());
        addRenderableWidget(Sleek.of(Component.literal("What pays most"), button -> minecraft.setScreen(new PhraseScreen("What pays most", kind.isTotal() ? "All time. Everything you did for at least a minute" : "This session. Everything you did for at least a minute", new TextList() {
            @Override
            public List<String> phrases() {
                return Widget.TRACKERS.compared(kind.isTotal(), Trackers::price);
            }

            @Override
            public boolean canAdd() {
                return false;
            }

            @Override
            public boolean canRemove() {
                return false;
            }

            @Override
            public boolean add(String text) {
                return false;
            }

            @Override
            public void remove(String line) {}
        }))).bounds(left() + 101, height - 20, 98, 18).build());
        int x = left();
        button("Show: " + (kind.isTotal() ? "All time" : "Session"), x, 64, 98, asked -> next(kind.key() + ".time", Trackers.TIMES));
        button("Prices: " + Eclipse.CONFIG.get(Trackers.PRICES, Trackers.MARKETS.getFirst()), x + 101, 64, 98, asked -> next(Trackers.PRICES, Trackers.MARKETS));
        button("Reset session", x + 202, 64, 98, asked -> Widget.TRACKERS.resetSession(kind));
        button(sure ? "Sure? Click again" : "Reset all time", x + 303, 64, 98, asked -> {
            if (asked) Widget.TRACKERS.resetAll(kind);
            sure = !asked;
        });
    }

    /** Every press answers the question whether you are sure, and only one of them with yes. */
    private Button button(String label, int x, int y, int wide, Consumer<Boolean> press) {
        return addRenderableWidget(Sleek.of(Component.literal(label), button -> {
            boolean asked = sure;
            sure = false;
            press.accept(asked);
            rebuildWidgets();
        }).bounds(x, y, wide, 18).build());
    }

    /** To send to someone, without the colours. */
    private static String copied() {
        return kind.label + " tracker\n" + Text.uncoloured(Widget.TRACKERS.text(kind, kind.isTotal(), Trackers::price, TrackerLook.EVERYTHING));
    }

    private int left() {
        return width / 2 - 200;
    }

    private void next(String key, List<String> choices) {
        Eclipse.CONFIG.set(key, choices.get((choices.indexOf(Eclipse.CONFIG.get(key, choices.getFirst())) + 1) % choices.size()));
        Settings.save();
    }

    private int rows() {
        return Math.max(1, (height - TABLE - 22) / ROW);
    }

    /** The drop in that place, or null. */
    private String at(double x, double y) {
        int row = Math.floorDiv((int) y - TABLE, ROW);
        var drops = Widget.TRACKERS.stats(kind, kind.isTotal()).best(Trackers::price);
        return x < left() || x >= left() + 401 || row < 0 || row >= rows() || first + row >= drops.size() ? null : drops.get(first + row).getKey();
    }

    /** Leaves a drop out of the profit, or takes it in again. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (super.mouseClicked(event, doubled)) return true;
        String item = at(event.x(), event.y());
        if (item == null) return false;
        String saved = Widget.LEFT_OUT.phrases().stream().filter(name -> Trackers.item(name).equals(item) || Trackers.item(name).equals(Trackers.species(item))).findFirst().orElse(null);
        if (saved == null) Widget.LEFT_OUT.add(item);
        else Widget.LEFT_OUT.remove(saved);
        Trackers.leftOut = Widget.LEFT_OUT.phrases().stream().map(Trackers::item).collect(java.util.stream.Collectors.toSet());
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sideways, double up) {
        int drops = Widget.TRACKERS.stats(kind, kind.isTotal()).drops.size();
        first = Math.clamp(first - (int) Math.signum(up), 0, Math.max(0, drops - rows()));
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 8, Scheme.title());
        Trackers.Stats stats = Widget.TRACKERS.stats(kind, kind.isTotal());
        double profit = stats.profit(Trackers::price);
        double spent = stats.spent(Trackers::price);
        int colour = profit < 0 ? RED : GREEN;
        int x = left();
        g.fill(x, TOP, x + 401, TOP + 48, 0xB0101018);
        cell(g, 0, 0, "Profit", Trackers.signed(profit), colour);
        cell(g, 1, 0, "Per hour", stats.hourly(profit).isEmpty() ? "after a minute" : stats.hourly(profit), stats.hourly(profit).isEmpty() ? GREY : colour);
        cell(g, 2, 0, kind == Trackers.Kind.MINING ? "Kinds of items" : kind == Trackers.Kind.CACHES ? "Opened" : kind == Trackers.Kind.ORION ? "Stars" : "Kills", "%,d".formatted(kind == Trackers.Kind.MINING ? stats.drops.size() : stats.kills), -1);
        cell(g, 3, 0, "Time", SkillXp.time(stats.active / 3_600_000.0), -1);
        cell(g, 0, 1, "Loot", Trackers.signed(stats.earned(Trackers::price)), GREEN);
        cell(g, 1, 1, "Costs", spent == 0 ? "0" : Trackers.signed(-spent), spent == 0 ? GREY : RED);
        cell(g, 2, 1, "Per " + kind.counted(1), stats.kills == 0 ? "-" : Trackers.signed(profit / stats.kills), stats.kills == 0 ? GREY : colour);
        cell(g, 3, 1, "Paid", paid(stats), GREY);
        List<Map.Entry<String, Long>> drops = stats.best(Trackers::price);
        if (drops.isEmpty()) g.centeredText(font, "Nothing yet. What it drops shows up here", width / 2, TABLE + 12, GREY);
        first = Math.clamp(first, 0, Math.max(0, drops.size() - rows()));
        String pointed = at(mouseX, mouseY);
        for (int i = first; i < Math.min(drops.size(), first + rows()); i++) {
            String item = drops.get(i).getKey();
            long count = drops.get(i).getValue();
            double each = Trackers.price(item);
            int y = TABLE + (i - first) * ROW;
            boolean out = Trackers.isLeftOut(item);
            g.fill(x, y, x + 401, y + ROW - 1, item.equals(pointed) ? 0xB0303040 : 0x80101018);
            g.item(Widget.CATALOG.stack(item), x + 2, y);
            int since = kind == Trackers.Kind.MINING ? -1 : stats.since(item);
            String ago = since < 1 ? "" : "%,d ".formatted(since) + kind.counted(since) + " ago";
            right(g, ago, x + 245, y + 5, GREY);
            g.text(font, font.plainSubstrByWidth("%,dx ".formatted(count) + Widget.CATALOG.title(item), 215 - font.width(ago)), x + 24, y + 5, out ? GREY : -1);
            right(g, each < 0 ? "no price" : Market.coins(each) + " each", x + 310, y + 5, GREY);
            right(g, out ? "not counted" : each < 0 ? "?" : Market.coins(each * count), x + 395, y + 5, out ? GREY : GOLD);
        }
        String expected = pointed == null ? "" : Trackers.expected(kind, stats.kills, Widget.DROPS.of(Trackers.species(pointed)));
        right(g, expected.isEmpty() ? "Click a drop to leave it out" : expected, x + 401, height - 15, GREY);
    }

    /** "12 eyes, 5M fees", what the costs are made of. */
    private static String paid(Trackers.Stats stats) {
        long items = stats.costs.values().stream().mapToLong(Long::longValue).sum();
        String fees = stats.fees == 0 ? "" : Market.coins(stats.fees) + " fees";
        return items == 0 ? fees.isEmpty() ? "-" : fees : items + (kind == Trackers.Kind.CACHES ? items == 1 ? " cache" : " caches" : kind == Trackers.Kind.DISTURBED ? " goop" : items == 1 ? " eye" : " eyes");
    }

    private void cell(GuiGraphicsExtractor g, int column, int row, String label, String value, int colour) {
        int x = left() + 6 + column * 100;
        int y = TOP + 3 + row * 23;
        g.text(font, label, x, y, GREY);
        g.text(font, value, x, y + 10, colour);
    }

    private void right(GuiGraphicsExtractor g, String text, int x, int y, int colour) {
        g.text(font, text, x - font.width(text), y, colour);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
