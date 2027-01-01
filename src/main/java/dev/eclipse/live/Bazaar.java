package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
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
    /** On the button that starts one, but not on the one that lists yours. */
    private static final Pattern CREATE = Pattern.compile("(?!.*\\b(?:orders|offers|cancel|top|best)\\b).*\\b(?:(buy)|sell) (?:order|offer)\\b.*");
    private static final Pattern CONFIRM = Pattern.compile(".*\\b(?:confirm|create|submit|place|buy order|sell offer)\\b.*");
    private static final Pattern MINE = Pattern.compile("(?:.*\\b(?:manage|my|your|view|active|open|current)\\b.*)?\\b(?:orders|offers)\\b.*");
    private static final Pattern TOTAL = Pattern.compile("(?i)\\W*(?:total )?(?:price|cost|coins)\\W+(\\d[\\d,.]*(?<=\\d)[kmb]?).*");
    private static final Pattern AMOUNT = Pattern.compile("(?i)\\W*(?:quantity|amount|items?)\\W+(\\d[\\d,]*).*");
    private static final int EVERY = 5;
    private static final long JUST = 120_000;
    /** The time between two menus, where you can type on a sign. */
    private static final long GAP = 5000;
    /** How long a new order takes to get into the market at most. */
    private static final long KEEP = 180_000;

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
    /** What the menu with your orders is called, once a button like "Manage Orders" has opened it. */
    private static String listed = "";
    private String from = "";
    private boolean toList;
    /** Orders the market had, and how often in a row it was without them since. */
    private final Map<Order, Integer> missing = new HashMap<>();
    /** When you last had your orders open, where you could cancel one. */
    private long looked;
    /** When you were last in the bazaar, and the items and numbers you saw there. Numbers that belong together are in one set. */
    private long visited = Long.MIN_VALUE / 2;
    private final Set<String> items = new HashSet<>();
    private final Set<Set<Double>> numbers = new HashSet<>();
    private final Set<Double> typed = new HashSet<>();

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
        return text + (best == null ? ", not on DragSim's market" : isFilled(order) ? ", filled" : !best.has(order) ? ", not in the market right now" : isBeaten(order, best, orders()) ? ", outbid at " + coins(order.buy ? best.bid() : best.ask()) + ahead(order, best) + left(order, best) : ", at the top" + left(order, best));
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
        return (!waits ? "§7" : beaten ? "§c" : "§a") + (order.buy ? "Buy " : "Sell ") + order.item + " §f" + order.price + "§7" + (isFilled(order) ? ", §afilled" : beaten ? ahead(order, best) : "") + (waits ? left(order, best) : "");
    }

    /** It was in the market, and then it was not at two looks in a row. */
    private boolean isFilled(Order order) {
        return missing.getOrDefault(order, 0) >= 2;
    }

    private static String left(Order order, Market.Best best) {
        long left = best.left(order);
        return left > 0 ? ", " + DamageNumbers.compact(left) + " left" : "";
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
            if (mc.screen instanceof AbstractContainerScreen<?> screen) LiveMod.guard("Bazaar menu", () -> read(screen, now));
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
        boolean visiting = now - visited < KEEP;
        if (!visiting) for (Set<?> seen : List.of(items, numbers, typed)) seen.clear();
        boolean watching = (cancel || renew || shows || Eclipse.CONFIG.on("bazaar.alert", true)) && (visiting || !saved.phrases().isEmpty());
        Map<String, Market.Best> before = Widget.MARKET.bazaar();
        boolean news = Widget.MARKET.tick(mc, now, watching || Widget.AUCTIONS.any() || Eclipse.CONFIG.on("deal_alert", false), Eclipse.CONFIG.on("deal_alert", false));
        if (news) {
            // Each by itself, so that one that fails does not take the prices from the others.
            LiveMod.guard("Price alerts", () -> Widget.MARKET.watch(mc, alerts));
            LiveMod.guard("Deal alert", () -> Widget.AUCTIONS.bargains(mc, alerts));
            LiveMod.guard("Auction alerts", () -> Widget.AUCTIONS.look(mc, alerts));
        }
        if (!watching) return;
        String problem = Widget.MARKET.problem();
        if (!problem.equals(toldProblem)) {
            toldProblem = problem;
            if (!problem.isEmpty()) PriceCheck.say(mc, "Eclipse cannot read DragSim's market: " + problem);
        }
        if (!news) return;
        Map<String, Market.Best> known = Widget.MARKET.bazaar();
        numbers.add(Set.copyOf(typed));
        for (Order order : yours(before, known, items, numbers)) if (orders().stream().noneMatch(other -> other.buy == order.buy && other.id.equals(order.id) && other.isAt(order.each()))) saved.add(order.toString());
        for (Order order : gone(orders(), known, missing)) {
            // You were just there, so you cancelled it yourself.
            if (now - looked < JUST || !Eclipse.CONFIG.on("bazaar.filled", true)) continue;
            alerts.show(Component.literal((order.buy ? "Bought: " : "Sold: ") + order.item).withColor(0x55FF55));
            ChatAlerts.play(mc, "bazaar.filled.sound", "Orb");
        }
        for (Order order : beaten(orders(), known, told)) {
            Market.Best best = known.get(order.id);
            if (cancel || renew) toChange.add(order);
            if (!Eclipse.CONFIG.on("bazaar.alert", true)) continue;
            alerts.show(Component.literal("Outbid: " + order.item).withColor(0xFFC46B));
            ChatAlerts.play(mc, "bazaar.sound", "Bell");
            PriceCheck.say(mc, "Someone beat your " + (order.buy ? "buy order" : "sell offer") + " for " + order.item + ": " + coins(order.buy ? best.bid() : best.ask()) + ", yours is " + order.price + ".");
        }
    }

    /** The orders that came into the market since the last look and that you just put in. The market does not say whose they are, so the amount and the price, or what it costs, have to be numbers you saw together. */
    static List<Order> yours(Map<String, Market.Best> before, Map<String, Market.Best> now, Set<String> items, Set<Set<Double>> numbers) {
        List<Order> yours = new ArrayList<>();
        for (String id : items) for (boolean buy : new boolean[] {true, false}) {
            Market.Best old = before.get(id);
            Market.Best best = now.get(id);
            if (old == null || best == null) continue;
            List<Double> prices = buy ? best.bids() : best.asks();
            List<Double> orders = buy ? best.buyers() : best.sellers();
            for (int i = 0; i < orders.size(); i++) {
                double price = prices.get(i);
                int at = (buy ? old.bids() : old.asks()).indexOf(price);
                double amount = (buy ? best.wanted() : best.offered()).get(i) - (at < 0 ? 0 : (buy ? old.wanted() : old.offered()).get(at));
                boolean isNew = orders.get(i) - (at < 0 ? 0 : (buy ? old.buyers() : old.sellers()).get(at)) == 1;
                if (isNew && numbers.stream().anyMatch(seen -> seen.contains(amount) && (seen.contains(price) || seen.contains(amount * price)))) yours.add(new Order(buy, Market.name(id), coins(price), id));
            }
        }
        return yours;
    }

    /** All numbers in a text, "64x" too. */
    static Set<Double> numbers(String text) {
        return NUMBER.matcher(text.replaceAll("(?i)(?<=\\d)x\\b|\\bx(?=\\d)", "")).results().map(found -> Text.amount(found.group())).collect(Collectors.toSet());
    }

    /** Those that were in the market and are not any more, at two looks in a row. */
    static List<Order> gone(List<Order> orders, Map<String, Market.Best> market, Map<Order, Integer> missing) {
        missing.keySet().retainAll(orders);
        List<Order> gone = new ArrayList<>();
        for (Order order : orders) {
            Market.Best best = market.get(order.id);
            if (best == null) continue;
            if (best.has(order)) missing.put(order, 0);
            else if (missing.computeIfPresent(order, (each, times) -> times + 1) instanceof Integer times && times == 2) gone.add(order);
        }
        return gone;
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
        String name = Text.clean(stack.getHoverName().getString());
        toList = !(screen.getMenu().getSlot(slot).container instanceof Inventory) && MINE.matcher(name).matches();
        from = title;
        if (Text.clean(title).contains("confirm") && !confirming.isEmpty() && !making.isEmpty() && CONFIRM.matcher(name).matches()) {
            // Whatever the server answers in chat, it is in the market from now on.
            saved.add(new Order(buying, Market.name(making), confirming, making).toString());
            confirming = "";
            return;
        }
        Boolean buy = side(name);
        if (buy == null) return;
        buying = buy;
        making = product(title, screen.getMenu().slots.stream().filter(each -> !(each.container instanceof Inventory) && each.hasItem()).map(each -> Prices.name(each.getItem())).toList(), Widget.MARKET.bazaar());
    }

    /** Whether a button makes a buy order or a sell offer, or null for any other. */
    static Boolean side(String name) {
        Matcher side = CREATE.matcher(Text.clean(name));
        return side.matches() ? side.group(1) != null : null;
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
        long now = System.nanoTime() / 1_000_000;
        if (now - visited < GAP) {
            visited = now;
            typed.addAll(numbers(((String[]) ServerText.read(AbstractSignEditScreen.class, "messages", sign))[0]));
        }
        var widgets = Screens.getWidgets(sign);
        if (making.isEmpty() || widgets.contains(button) || !Eclipse.CONFIG.on("bazaar.sign", true)) return;
        String asks = Text.clean(String.join(" ", (String[]) ServerText.read(AbstractSignEditScreen.class, "messages", sign)));
        long price = better(Widget.MARKET.bazaar().get(making), buying);
        if (price <= 0 || !priceNext && !asks.contains("price") && !asks.contains("per unit")) return;
        button = Sleek.of(Component.literal("Type " + "%,d".formatted(price)), pressed -> {
            SignKeys.type(sign, String.valueOf(price));
            // Or the next key would press the button again.
            sign.setFocused(null);
        }).bounds(sign.width / 2 - 75, sign.height / 4 + 120, 150, 20).build();
        widgets.add(button);
    }

    /** Your orders, or the price of the one you are about to put in. */
    private void read(AbstractContainerScreen<?> screen, long now) {
        String title = Text.clean(screen.getTitle().getString());
        if (toList && !title.equals(Text.clean(from))) {
            listed = title;
            toList = false;
        }
        List<ItemStack> stacks = screen.getMenu().slots.stream().filter(slot -> !(slot.container instanceof Inventory) && slot.hasItem()).map(Slot::getItem).toList();
        if (title.contains("bazaar") || now - visited < GAP) {
            visited = now;
            items.add(product(title, stacks.stream().map(Prices::name).toList(), Widget.MARKET.bazaar()));
            for (ItemStack stack : stacks) numbers.add(numbers(Text.plain(stack.getHoverName().getString()) + "\n" + String.join("\n", Lore.of(stack))));
        }
        if (title.contains("confirm")) {
            for (Slot slot : screen.getMenu().slots) if (!(slot.container instanceof Inventory) && !confirmed(Lore.of(slot.getItem())).isEmpty()) confirming = confirmed(Lore.of(slot.getItem()));
        }
        if (!isOrders(title)) return;
        looked = now;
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
        String clean = Text.clean(title);
        return clean.matches(".*\\borders\\b.*") || !clean.isEmpty() && clean.equals(listed);
    }

    static Order order(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        String id = data == null ? "" : data.copyTag().getStringOr("entry", data.copyTag().getCompoundOrEmpty("item_data").getStringOr("item_id", ""));
        String name = Text.plain(stack.getHoverName().getString());
        Order known = order(name, Lore.of(stack), id);
        return known != null ? known : guess(name, Lore.of(stack), id, Widget.MARKET.bazaar());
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

    /** The price of one. DragSim's confirmation has the quantity and the price of all together. */
    static String confirmed(List<String> lore) {
        String count = lore.stream().map(AMOUNT::matcher).filter(Matcher::matches).map(found -> found.group(1)).findFirst().orElse(null);
        String total = lore.stream().map(TOTAL::matcher).filter(Matcher::matches).map(found -> found.group(1)).findFirst().orElse("");
        for (Pattern wording : PRICES.subList(0, 2)) for (String line : lore) {
            Matcher found = wording.matcher(line);
            if (found.matches() && Text.amount(found.group(1)) > 0) return found.group(1);
        }
        return total.isEmpty() ? "" : count == null ? total : each(total, count);
    }

    private static String price(List<String> lore) {
        for (Pattern wording : PRICES) for (String line : lore) {
            Matcher found = wording.matcher(line);
            if (found.matches() && Text.amount(found.group(1)) > 0) return found.group(1);
        }
        return "";
    }
}
