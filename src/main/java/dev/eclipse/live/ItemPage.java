package dev.eclipse.live;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** Everything Eclipse knows about one item: what it says, what it is worth, what goes into it and what it is used in. */
final class ItemPage extends Screen {
    private static final int TOP = 40;
    private static final int ROW = 20;
    private static final int LINE = 10;

    /** As Prices has it. */
    private final String item;
    /** The page you came from, or null. */
    private final Screen back;
    private Recipes.Recipe recipe;
    private List<String> uses = List.of();
    private List<FormattedCharSequence> lines = List.of();
    private int first;
    /** From one row to the next. */
    private int step = ROW;
    private int usesTop;

    ItemPage(String item, Screen back) {
        super(Component.literal(Widget.CATALOG.title(Prices.name(item))));
        this.item = Prices.name(item);
        this.back = back;
        Widget.CATALOG.want();
    }

    @Override
    protected void init() {
        recipe = Widget.RECIPES.of(item);
        uses = Widget.RECIPES.uses(item);
        lines = getTooltipFromItem(minecraft, Widget.CATALOG.stack(item)).stream().flatMap(line -> line.getString().isEmpty() ? Stream.of(FormattedCharSequence.EMPTY) : font.split(line, width / 2 - 24).stream()).toList();
        int y = TOP + 14;
        if (recipe != null) {
            // All parts have to be there, also in a small window.
            step = Math.min(ROW, (height - 30 - y) / recipe.from().size());
            for (var part : recipe.from().entrySet()) y = row(part.getKey(), part.getValue(), y);
            step = ROW;
            y -= 18;
        }
        usesTop = y + 20;
        y += 34;
        for (String use : uses) y = row(use, 0, y);

        int x = width / 2 - 162;
        boolean bazaar = Widget.MARKET.bazaar().containsKey(Market.id(item));
        x = button(bazaar ? "Bazaar" : "Auction house", x, () -> minecraft.player.connection.sendCommand(MarketKey.command(title.getString(), bazaar ? "Bazaar" : "")));
        x = button("Price graph", x, () -> minecraft.setScreen(new PriceGraph(item)));
        x = button("Add goal", x, () -> {
            if (Recipes.collect(item)) PriceCheck.say(minecraft, title.getString() + " is on the Goals tile.");
        });
        button("Recipes", x, () -> minecraft.player.connection.sendCommand("recipe"));
    }

    private int button(String label, int x, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), button -> action.run()).bounds(x, height - 26, 78, 20).build());
        return x + 82;
    }

    /** A button to the page of another item. What does not fit is left out. */
    private int row(String name, long count, int y) {
        if (y + step > height - 30) return y;
        double worth = count > 0 ? Widget.PRICES.cost(name, count) : Widget.PRICES.of(name);
        String text = (count > 0 ? "%,dx ".formatted(count) : "") + Widget.CATALOG.title(name) + (worth > 0 ? ", " + Market.coins(worth) : "");
        int wide = width - 10 - width / 2 - 22;
        addRenderableWidget(Button.builder(Component.literal(font.plainSubstrByWidth(text, wide - 8)), button -> minecraft.setScreen(new ItemPage(name, this))).bounds(width / 2 + 22, y, wide, step - 2).build());
        ItemStack stack = Widget.CATALOG.stack(name);
        addRenderableOnly((g, mouseX, mouseY, delta) -> g.item(stack, width / 2 + 2, y + 1));
        return y + step;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.pose().pushMatrix();
        g.pose().translate(12, 6);
        g.pose().scale(1.75f);
        g.item(Widget.CATALOG.stack(item), 0, 0);
        g.pose().popMatrix();
        g.text(font, title, 46, 16, Scheme.title());
        int rows = (height - 30 - TOP) / LINE;
        first = Math.clamp(first, 0, Math.max(0, lines.size() - rows));
        for (int i = first; i < Math.min(lines.size(), first + rows); i++) g.text(font, lines.get(i), 12, TOP + (i - first) * LINE, 0xFFFFFFFF);
        int x = width / 2 + 2;
        if (recipe != null) {
            double cost = Widget.RECIPES.cost(item);
            g.text(font, "Recipe" + (recipe.makes() > 1 ? " for " + recipe.makes() : "") + (cost > 0 ? ", one costs " + Market.coins(cost) : ""), x, TOP, Scheme.title());
        } else {
            g.text(font, "Recipe", x, TOP, Scheme.title());
            g.text(font, "None known. Open it once", x, TOP + 14, 0xFF9A9AAE);
            g.text(font, "in /recipe to learn it.", x, TOP + 24, 0xFF9A9AAE);
        }
        if (!uses.isEmpty() && usesTop + ROW + 14 <= height - 30) g.text(font, "Used in", x, usesTop + 2, Scheme.title());
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        first -= (int) Math.signum(scrollY) * 2;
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
