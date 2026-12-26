package dev.eclipse.live;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** What an item cost over the last days. */
final class PriceGraph extends Screen {
    /** What a buy order paid and what a sell offer asked. For an auction the first is the price it sold for, and the second 0. */
    record Point(long time, double bid, double ask) {}

    private static final int GREEN = 0xFF55FF55;
    private static final int AMBER = 0xFFFFC46B;
    private static final int GREY = 0xFF9A9AAE;
    private static final int LEFT = 60;
    private static final int TOP = 46;
    private static final long DAY = 86_400_000;

    private final String item;
    private int days = 7;
    private List<Point> points = List.of();
    private String told = "Loading...";

    PriceGraph(String item) {
        super(Component.literal(item));
        this.item = item;
        load();
    }

    private void load() {
        int asked = days;
        told = "Loading...";
        points = List.of();
        Widget.MARKET.history(item, days).whenComplete((found, error) -> Minecraft.getInstance().execute(() -> {
            // Another button was pressed in the meantime.
            if (asked != days) return;
            points = error == null ? found : List.of();
            told = error != null ? "Could not load it: " + Market.why(error) : found.isEmpty() ? "Nobody traded it in this time" : "";
        }));
    }

    @Override
    protected void init() {
        int x = width / 2 - 95;
        for (int choice : new int[] {1, 7, 30}) {
            addRenderableWidget(Button.builder(Component.literal(choice == 1 ? "1 day" : choice + " days"), button -> {
                days = choice;
                load();
            }).bounds(x, 22, 60, 18).build());
            x += 65;
        }
    }

    /** Where it is on a graph of this height, 0 at the top. */
    static int y(double price, double low, double high, int height) {
        return high <= low ? height / 2 : (int) Math.round((high - price) / (high - low) * height);
    }

    /** The last point at or before a time, or null. */
    static Point at(List<Point> points, long time) {
        Point last = null;
        for (Point point : points) {
            if (point.time > time) break;
            last = point;
        }
        return last;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 8, AMBER);
        int wide = width - LEFT - 20;
        int high = height - TOP - 40;
        g.fill(LEFT, TOP, LEFT + wide, TOP + high, 0xB0101018);
        if (points.isEmpty()) {
            g.centeredText(font, told, LEFT + wide / 2, TOP + high / 2, GREY);
            return;
        }
        long end = System.currentTimeMillis();
        long start = end - days * DAY;
        boolean asks = points.stream().anyMatch(point -> point.ask > 0);
        double most = points.stream().mapToDouble(point -> Math.max(point.bid, point.ask)).max().orElse(0);
        double least = points.stream().flatMap(point -> Stream.of(point.bid, point.ask)).filter(price -> price > 0).mapToDouble(price -> price).min().orElse(0);
        line(g, start, end, wide, high, least, most, true);
        if (asks) line(g, start, end, wide, high, least, most, false);
        g.text(font, Market.coins(most), 6, TOP, GREY);
        g.text(font, Market.coins(least), 6, TOP + high - 8, GREY);
        g.text(font, days == 1 ? "yesterday" : days + " days ago", LEFT, TOP + high + 4, GREY);
        g.text(font, "now", LEFT + wide - font.width("now"), TOP + high + 4, GREY);
        g.text(font, asks ? "Buy orders" : "Sold for", LEFT, TOP + high + 18, GREEN);
        if (asks) g.text(font, "Sell offers", LEFT + 80, TOP + high + 18, AMBER);
        if (mouseX < LEFT || mouseX >= LEFT + wide || mouseY < TOP || mouseY >= TOP + high) return;
        long time = start + (end - start) * (mouseX - LEFT) / wide;
        Point point = at(points, time);
        if (point == null) return;
        g.fill(mouseX, TOP, mouseX + 1, TOP + high, 0x60FFFFFF);
        String text = SkillXp.time((end - time) / 3_600_000.0) + " ago: " + Market.coins(point.bid) + (point.ask > 0 ? " / " + Market.coins(point.ask) : "");
        g.setTooltipForNextFrame(Component.literal(text), mouseX, mouseY);
    }

    private void line(GuiGraphicsExtractor g, long start, long end, int wide, int high, double least, double most, boolean bids) {
        int before = -1;
        int next = 0;
        Point point = null;
        for (int x = 0; x < wide; x++) {
            long time = start + (end - start) * x / wide;
            while (next < points.size() && points.get(next).time <= time) point = points.get(next++);
            double price = point == null ? 0 : bids ? point.bid : point.ask;
            if (price <= 0) {
                before = -1;
                continue;
            }
            int y = y(price, least, most, high - 2);
            if (before < 0) before = y;
            g.fill(LEFT + x, TOP + Math.min(y, before), LEFT + x + 1, TOP + Math.max(y, before) + 2, bids ? GREEN : AMBER);
            before = y;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
