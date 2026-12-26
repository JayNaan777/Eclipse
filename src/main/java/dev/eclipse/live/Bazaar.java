package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Remembers your bazaar orders, asks DragSim's market now and then, and tells you when someone has beaten one. */
final class Bazaar {
    /** The price is kept the way the menu writes it, because "1.2M" says less than "1,234,567". */
    record Order(boolean buy, String item, String price, String id) {
        private static final Pattern SAVED = Pattern.compile("(Buy|Sell) (.+) at (\\S+) \\((\\w+)\\)");

        static Order parse(String text) {
            Matcher found = SAVED.matcher(text);
            return found.matches() && Text.amount(found.group(3)) > 0 ? new Order(found.group(1).equals("Buy"), found.group(2), found.group(3), found.group(4)) : null;
        }

        @Override
        public String toString() {
            return (buy ? "Buy " : "Sell ") + item + " at " + price + " (" + id + ")";
        }

        double each() {
            return Text.amount(price);
        }

        /** How far the real price can be from the one shown. */
        private double slack() {
            String digits = price.replaceFirst("[^\\d]$", "");
            if (digits.equals(price)) return 0.001;
            int point = digits.indexOf('.');
            return Text.amount("1" + price.substring(digits.length())) / Math.pow(10, point < 0 ? 0 : digits.length() - point - 1);
        }

        boolean isBeatenBy(Market.Best best) {
            return buy ? best.bid() > each() + slack() : best.ask() > 0 && best.ask() < each() - slack();
        }

        boolean isAt(double other) {
            return Math.abs(other - each()) <= slack();
        }
    }

    // shortcut: the usual SkyBlock wording, adjust if DragSim words it differently
    private static final Pattern SIDE = Pattern.compile("(?i)\\W*(buy|sell)(?:ing)?(?: order| offer)?\\W+(?:[\\d,]+x )?(.+?)(?: \\(?x[\\d,]+\\)?)?");
    /** The item is in the description then. */
    private static final Pattern SIDE_ONLY = Pattern.compile("(?i)\\W*(?:buy|sell) (?:order|offer)\\W*");
    private static final Pattern SIDE_LINE = Pattern.compile("(?i)\\W*(?:(?:order )?(?:type|side)\\W+)?(buy|sell)(?:ing)?(?: (?:order|offer)\\b.*|\\W*)");
    private static final Pattern ITEM_LINE = Pattern.compile("(?i)\\W*(?:item|product)\\W+(?:[\\d,]+x )?(.+?)(?: x[\\d,]+)?");
    /** The surest first: a plain price can also be that of all together. */
    private static final List<Pattern> PRICES = Stream.of("\\W*(?:(?:unit )?price per (?:unit|item)|unit price|price each|per unit|each)\\W+N\\b.*", ".*?\\bN(?: coins?)? (?:each|per unit|per item)\\b.*", "\\W*price\\W+N\\b.*")
        .map(wording -> Pattern.compile("(?i)" + wording.replace("N", "(\\d[\\d,.]*(?<=\\d)[kmb]?)"))).toList();
    private static final Pattern NUMBER = Pattern.compile("(?i)(?<![\\w.,/])\\d[\\d,.]*(?<=\\d)[kmb]?(?![\\w/%])");
    private static final Pattern COINS = Pattern.compile("(?i)price|coin|each|unit");
    private static final Pattern ANY_SIDE = Pattern.compile("(?i)\\b(?:buy|sell)(?:ing)?\\b");
    private static final Pattern FILLED = Pattern.compile("(?i).*filled.*\\b100(?:\\.0+)?%.*");
    private static final Pattern SETUP = Pattern.compile("(?i)\\[bazaar] (?:(buy) order|sell offer) setup\\W+(?:([\\d,]+)x )?(.+?) for ([\\d,.]*\\d) coins.*");
    private static final Pattern DONE = Pattern.compile("(?i)\\[bazaar] your (?:(buy) order|sell offer) for (?:[\\d,]+x )?(.+?) was .*filled.*");
    private static final Pattern CANCELLED = Pattern.compile("(?i)\\[bazaar] .*(?:cancel|refund).*");
    private static final Pattern CREATE = Pattern.compile("(?:create |place |new )?(?:(buy) order|sell offer)");
    private static final int EVERY = 5;

    private final PhraseList saved = new PhraseList("bazaar.orders");
    private final Set<Order> told = new HashSet<>();
    private final Deque<Order> toChange = new ArrayDeque<>();
    private final BazaarMenus menus = new BazaarMenus();
    /** From the menu that asks you to confirm an order. */
    private String confirming = "";
    /** The last one that was clicked, by you or by Eclipse. */
    private Order picked;
    private int ticks;
    private String toldProblem = "";
    private String tile = "";
    /** What you put in an order for: the item and whether you buy. */
    private String making = "";
    private boolean buying;
    private boolean priceNext;
    private Button button;

    /** What the menu lists, with what the market says about each. */
    final TextList watched = new TextList() {
        @Override
        public List<String> phrases() {
            return orders().stream().map(order -> state(order)).toList();
        }

        @Override
        public boolean canAdd() {
            return false;
        }

        @Override
        public boolean add(String text) {
            return false;
        }

        @Override
        public void remove(String line) {
            orders().stream().filter(order -> state(order).equals(line)).findFirst().ifPresent(order -> saved.remove(order.toString()));
        }
    };

    List<Order> orders() {
        return saved.phrases().stream().map(Order::parse).filter(order -> order != null).toList();
    }

    private String state(Order order) {
        String text = (order.buy ? "Buy " : "Sell ") + order.item + " at " + order.price;
        if (Widget.MARKET.bazaar().isEmpty()) return text;
        Market.Best best = Widget.MARKET.bazaar().get(order.id);
        return text + (best == null ? ", not on DragSim's market" : !best.has(order) ? ", not in the market right now" : isBeaten(order, best, orders()) ? ", outbid at " + coins(order.buy ? best.bid() : best.ask()) + ahead(order, best) : ", at the top");
    }

    /** All orders for the tile, or an empty text. */
    String tile() {
        return tile;
    }

    /** Green at the top, red when outbid, grey when the market does not have it. */
    private String tile(Order order) {
        Market.Best best = Widget.MARKET.bazaar().get(order.id);
        boolean waits = best != null && best.has(order);
        boolean beaten = waits && isBeaten(order, best, orders());
        return (!waits ? "§7" : beaten ? "§c" : "§a") + (order.buy ? "Buy " : "Sell ") + order.item + " §f" + order.price + (beaten ? "§7" + ahead(order, best) : "");
    }

    /** ", 2.4k ahead", or an empty text when the market does not say how many. */
    private String ahead(Order order, Market.Best best) {
        long ahead = best.ahead(order, orders());
        return ahead > 0 ? ", " + DamageNumbers.compact(ahead) + " ahead" : "";
    }

    void tick(Minecraft mc, ChatAlerts alerts, long now) {
        if (mc.player == null) return;
        boolean shows = Widget.ORDERS.shown();
        if (ticks++ % EVERY == 0) {
            if (mc.screen instanceof AbstractContainerScreen<?> screen) read(screen);
            // The same order again is a new one.
            told.retainAll(orders());
            tile = shows ? orders().stream().map(this::tile).collect(Collectors.joining("\n")) : "";
        }
        boolean cancel = Eclipse.CONFIG.on("bazaar.cancel", false);
        boolean renew = Eclipse.CONFIG.on("bazaar.renew", false);
        menus.tick(mc, now);
        if (menus.isFree() && mc.screen == null && !toChange.isEmpty()) {
            Order order = toChange.poll();
            // It can be gone or changed by now.
            if (orders().contains(order) && (cancel || renew)) menus.start(mc, order, cancel, renew, now);
        }
        boolean watching = (cancel || renew || shows || Eclipse.CONFIG.on("bazaar.alert", true)) && !saved.phrases().isEmpty();
        boolean news = Widget.MARKET.tick(mc, now, watching || Widget.AUCTIONS.any() || Eclipse.CONFIG.on("deal_alert", false));
        if (news) {
            Widget.MARKET.watch(mc, alerts);
            Widget.AUCTIONS.bargains(mc, alerts);
            Widget.AUCTIONS.look(mc, alerts);
        }
        if (!watching) return;
        String problem = Widget.MARKET.problem();
        if (!problem.equals(toldProblem)) {
            toldProblem = problem;
            if (!problem.isEmpty()) PriceCheck.say(mc, "Eclipse cannot read DragSim's market: " + problem);
        }
        if (!news) return;
        Map<String, Market.Best> known = Widget.MARKET.bazaar();
        for (Order order : beaten(orders(), known, told)) {
            Market.Best best = known.get(order.id);
            if (cancel || renew) toChange.add(order);
            if (!Eclipse.CONFIG.on("bazaar.alert", true)) continue;
            alerts.show(Component.literal("Outbid: " + order.item).withColor(0xFFC46B));
            ChatAlerts.play(mc, "bazaar.sound", "Bell");
            PriceCheck.say(mc, "Someone beat your " + (order.buy ? "buy order" : "sell offer") + " for " + order.item + ": " + coins(order.buy ? best.bid() : best.ask()) + ", yours is " + order.price + ".");
        }
    }

    /** The orders that were beaten since the last look. */
    static List<Order> beaten(List<Order> orders, Map<String, Market.Best> market, Set<Order> told) {
        List<Order> news = new ArrayList<>();
        for (Order order : orders) {
            Market.Best best = market.get(order.id);
            if (best == null || !isBeaten(order, best, orders)) told.remove(order);
            else if (told.add(order)) news.add(order);
        }
        return news;
    }

    /** By someone else, not by another order of your own. One that is not in the market is new, filled or cancelled. */
    private static boolean isBeaten(Order order, Market.Best best, List<Order> all) {
        return best.has(order) && order.isBeatenBy(best) && all.stream().noneMatch(other -> other.buy == order.buy && other.id.equals(order.id) && other.isAt(order.buy ? best.bid() : best.ask()));
    }

    private static String coins(double price) {
        return price == Math.rint(price) ? "%,.0f".formatted(price) : "%,.1f".formatted(price);
    }

    void chat(Minecraft mc, String line, ChatAlerts alerts) {
        Matcher setup = SETUP.matcher(line);
        Matcher done = DONE.matcher(line);
        if (setup.matches()) {
            // The menu before it can show only the price of all together.
            String price = confirming.isEmpty() ? each(setup.group(4), setup.group(2)) : confirming;
            if (!price.isEmpty()) saved.add(new Order(setup.group(1) != null, setup.group(3), price, Market.id(setup.group(3))).toString());
            confirming = "";
        } else if (done.matches()) {
            // With several for one item, the best one is filled first.
            boolean buy = done.group(1) != null;
            if (Eclipse.CONFIG.on("bazaar.filled", true)) {
                alerts.show(Component.literal((buy ? "Bought: " : "Sold: ") + done.group(2)).withColor(0x55FF55));
                ChatAlerts.play(mc, "bazaar.filled.sound", "Orb");
            }
            orders().stream().filter(order -> order.buy == buy && order.item.equalsIgnoreCase(done.group(2)))
                .max((a, b) -> buy ? Double.compare(a.each(), b.each()) : Double.compare(b.each(), a.each())).ifPresent(order -> saved.remove(order.toString()));
        } else if (CANCELLED.matcher(line).matches()) {
            menus.cancelled();
            if (picked != null) saved.remove(picked.toString());
            picked = null;
        }
    }

    /** The price of one, or an empty text when it does not come out even, because prices are whole numbers. */
    static String each(String all, String count) {
        double each = Text.amount(all) / (count == null ? 1 : Text.amount(count));
        return each > 0 && each == Math.rint(each) ? "%,.0f".formatted(each) : "";
    }

    void clicked(Minecraft mc, int slot) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen) || slot < 0 || slot >= screen.getMenu().slots.size()) return;
        ItemStack stack = screen.getMenu().getSlot(slot).getItem();
        String title = screen.getTitle().getString();
        if (isOrders(title)) picked = order(stack);
        Matcher side = CREATE.matcher(Text.clean(stack.getHoverName().getString()));
        if (!side.matches()) return;
        buying = side.group(1) != null;
        making = product(title, screen.getMenu().slots.stream().filter(each -> !(each.container instanceof Inventory) && each.hasItem()).map(each -> Prices.name(each.getItem())).toList(), Widget.MARKET.bazaar());
    }

    /** The bazaar item a menu is about: the longest one in its title, or else the first one in it. Its id, or an empty text. */
    static String product(String title, List<String> items, Map<String, Market.Best> market) {
        String clean = Text.clean(title);
        return market.keySet().stream().filter(id -> clean.contains(Market.name(id).toLowerCase(Locale.ROOT))).max(Comparator.comparingInt(String::length))
            .orElseGet(() -> items.stream().map(Market::id).filter(market::containsKey).findFirst().orElse(""));
    }

    /** One coin better than the best order there is, or 0 when there is none. */
    static long better(Market.Best best, boolean buy) {
        return best == null ? 0 : buy ? best.bid() <= 0 ? 0 : (long) best.bid() + 1 : Math.max(0, (long) best.ask() - 1);
    }

    /** On the sign for an order's price, a button that types a slightly better one. */
    void sign(Minecraft mc) {
        if (mc.screen instanceof AbstractContainerScreen<?> screen) priceNext = isPrice(screen.getTitle().getString());
        if (!(mc.screen instanceof AbstractSignEditScreen sign)) {
            button = null;
            return;
        }
        var widgets = Screens.getWidgets(sign);
        if (making.isEmpty() || widgets.contains(button) || !Eclipse.CONFIG.on("bazaar.sign", true)) return;
        String asks = Text.clean(String.join(" ", (String[]) ServerText.read(AbstractSignEditScreen.class, "messages", sign)));
        long price = better(Widget.MARKET.bazaar().get(making), buying);
        if (price <= 0 || !priceNext && !asks.contains("price") && !asks.contains("per unit")) return;
        button = Button.builder(Component.literal("Type " + "%,d".formatted(price)), pressed -> {
            SignKeys.type(sign, String.valueOf(price));
            // Or the next key would press the button again.
            sign.setFocused(null);
        }).bounds(sign.width / 2 - 75, sign.height / 4 + 120, 150, 20).build();
        widgets.add(button);
    }

    /** Your orders, or the price of the one you are about to put in. */
    private void read(AbstractContainerScreen<?> screen) {
        String title = Text.clean(screen.getTitle().getString());
        if (title.matches(".*confirm.*(?:buy order|sell offer).*")) {
            for (Slot slot : screen.getMenu().slots) if (!(slot.container instanceof Inventory) && !price(lore(slot.getItem())).isEmpty()) confirming = price(lore(slot.getItem()));
        }
        if (!isOrders(title)) return;
        List<String> found = new ArrayList<>();
        boolean loaded = false;
        boolean pages = false;
        for (Slot slot : screen.getMenu().slots) {
            if (slot.container instanceof Inventory || !slot.hasItem()) continue;
            loaded = true;
            pages |= Text.clean(slot.getItem().getHoverName().getString()).matches("(?:next|previous)(?: page)?");
            Order order = order(slot.getItem());
            if (order != null) found.add(order.toString());
        }
        if (!loaded) return;
        // On one of several pages, the others stay as they were.
        if (!pages) for (String old : List.copyOf(saved.phrases())) if (!found.contains(old)) saved.remove(old);
        for (String each : found) if (!saved.phrases().contains(each)) saved.add(each);
    }

    /** "How many do you want?" is about the amount. */
    static boolean isPrice(String title) {
        return Text.clean(title).matches(".*(?:price|how much do you want to).*");
    }

    static boolean isOrders(String title) {
        return Text.clean(title).matches(".*\\borders\\b.*");
    }

    static Order order(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        String id = data == null ? "" : data.copyTag().getStringOr("entry", data.copyTag().getCompoundOrEmpty("item_data").getStringOr("item_id", ""));
        String name = Text.plain(stack.getHoverName().getString());
        Order known = order(name, lore(stack), id);
        return known != null ? known : guess(name, lore(stack), id, Widget.MARKET.bazaar());
    }

    /** For an order in words Eclipse does not know: one of its numbers has to be a price in the market's list of orders for that item. Or null. */
    static Order guess(String name, List<String> lore, String id, Map<String, Market.Best> market) {
        if (lore.stream().anyMatch(line -> FILLED.matcher(line).matches())) return null;
        String product = market.containsKey(Market.id(id)) ? Market.id(id) : product(name, List.of(), market);
        if (product.isEmpty()) product = product(String.join(" ", lore), List.of(), market);
        if (product.isEmpty()) return null;
        boolean buy = said("buy", name, lore);
        boolean sell = said("sell", name, lore);
        // The lines that talk about coins first, so an amount is not taken for a price.
        List<String> lines = Stream.concat(lore.stream().filter(line -> COINS.matcher(line).find()), lore.stream().filter(line -> !COINS.matcher(line).find())).toList();
        for (String line : lines) for (Matcher number = NUMBER.matcher(line); number.find();) {
            if (Text.amount(number.group()) <= 0) continue;
            for (boolean side : new boolean[] {true, false}) {
                Order order = new Order(side, Market.name(product), number.group(), product);
                if ((side ? buy || !sell : sell || !buy) && market.get(product).has(order)) return order;
            }
        }
        return null;
    }

    /** In the name, or only then in the description, where "click to sell" can stand too. */
    private static boolean said(String side, String name, List<String> lore) {
        Pattern word = Pattern.compile("(?i)\\b" + side + "(?:ing)?\\b");
        return ANY_SIDE.matcher(name).find() ? word.matcher(name).find() : lore.stream().anyMatch(line -> word.matcher(line).find());
    }

    /** One that is still waiting, or null. */
    static Order order(String name, List<String> lore, String id) {
        String price = price(lore);
        if (price.isEmpty() || lore.stream().anyMatch(line -> FILLED.matcher(line).matches())) return null;
        if (SIDE_ONLY.matcher(name).matches()) {
            String item = lore.stream().map(ITEM_LINE::matcher).filter(Matcher::matches).map(found -> found.group(1)).findFirst().orElse(id.isEmpty() ? "" : Market.name(Market.id(id)));
            return item.isEmpty() ? null : new Order(Text.clean(name).contains("buy"), item, price, Market.id(id.isEmpty() ? item : id));
        }
        Matcher side = SIDE.matcher(name);
        if (side.matches()) return new Order(side.group(1).equalsIgnoreCase("buy"), side.group(2), price, Market.id(id.isEmpty() ? side.group(2) : id));
        for (String line : lore) {
            Matcher found = SIDE_LINE.matcher(line);
            if (found.matches()) return new Order(found.group(1).equalsIgnoreCase("buy"), name, price, Market.id(id.isEmpty() ? name : id));
        }
        return null;
    }

    private static String price(List<String> lore) {
        for (Pattern wording : PRICES) for (String line : lore) {
            Matcher found = wording.matcher(line);
            if (found.matches() && Text.amount(found.group(1)) > 0) return found.group(1);
        }
        return "";
    }

    private static List<String> lore(ItemStack stack) {
        var lore = stack.get(DataComponents.LORE);
        return lore == null ? List.of() : lore.lines().stream().map(line -> Text.plain(line.getString())).toList();
    }
}
