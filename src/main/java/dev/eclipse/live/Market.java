package dev.eclipse.live;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.eclipse.Eclipse;
import dev.eclipse.live.Bazaar.Order;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** What DragSim's public market says: the bazaar's orders, the auctions and the last sales. */
final class Market {
    /** The highest buy order and the lowest sell offer, or 0 when there is none, the prices of all of them, and how many each buy order wants and each sell offer has. Several orders can share a price, and the last two count them. */
    record Best(double bid, double ask, List<Double> bids, List<Double> asks, long traded, List<Double> wanted, List<Double> offered, List<Double> buyers, List<Double> sellers) {
        Best(double bid, double ask, List<Double> bids, List<Double> asks, long traded, List<Double> wanted, List<Double> offered) {
            this(bid, ask, bids, asks, traded, wanted, offered, List.of(), List.of());
        }

        Best(double bid, double ask, List<Double> bids, List<Double> asks, long traded) {
            this(bid, ask, bids, asks, traded, List.of(), List.of());
        }

        /** What that many cost right now. The cheapest offers run out first. */
        // shortcut: more than there are on offer cost what the last ones do
        double buying(long count) {
            double left = count;
            double coins = 0;
            double each = ask;
            for (int i = 0; i < offered.size() && left > 0; i++) {
                each = asks.get(i);
                double bought = Math.min(left, offered.get(i));
                coins += bought * each;
                left -= bought;
            }
            return coins + left * each;
        }

        /** How many are wanted or offered at a better price than this order, other orders of your own aside. */
        long ahead(Order order, List<Order> all) {
            List<Double> prices = order.buy() ? bids : asks;
            List<Double> amounts = order.buy() ? wanted : offered;
            double ahead = 0;
            for (int i = 0; i < amounts.size(); i++) {
                double price = prices.get(i);
                if (order.isAt(price) || (order.buy() ? price < order.each() : price > order.each())) continue;
                if (all.stream().noneMatch(other -> other.buy() == order.buy() && other.id().equals(order.id()) && other.isAt(price))) ahead += amounts.get(i);
            }
            return Math.round(ahead);
        }

        /** How many this order still waits for, or 0 when the market cannot tell because others have the same price. */
        long left(Order order) {
            List<Double> prices = order.buy() ? bids : asks;
            List<Double> orders = order.buy() ? buyers : sellers;
            for (int i = 0; i < orders.size(); i++) if (order.isAt(prices.get(i))) return orders.get(i) == 1 ? Math.round((order.buy() ? wanted : offered).get(i)) : 0;
            return 0;
        }

        /** What selling that many right now does, when they do not all get the best price. Otherwise an empty text. */
        String selling(int count) {
            double left = count;
            double coins = 0;
            for (int i = 0; i < wanted.size() && left > 0; i++) {
                double sold = Math.min(left, wanted.get(i));
                coins += sold * bids.get(i);
                left -= sold;
            }
            if (wanted.isEmpty() || left <= 0 && coins >= bid * count * NEARLY) return "";
            return "Selling " + (left > 0 ? "now: " : "all now: ") + coins(coins) + (left > 0 ? ", buyers want only " + "%,d".formatted(Math.round(count - left)) : "");
        }

        /** Whether someone, which can be you, has an order at this price. */
        boolean has(Order order) {
            return (order.buy() ? bids : asks).stream().anyMatch(order::isAt);
        }
    }

    /** Bazaar items by id, and for the auction house the lowest price and the usual one of a plain item. Names as Prices has them. */
    record Data(Map<String, Best> bazaar, Map<String, Double> lowest, Map<String, Double> usual, List<Auction> auctions, List<Auction> sales, long time) {
        Data(Map<String, Best> bazaar, Map<String, Double> lowest, Map<String, Double> usual) {
            this(bazaar, lowest, usual, List.of(), List.of(), 0);
        }
    }

    /** One in the auction house, or one that was sold. The item is its name as Prices has it, and plain means without upgrades. */
    record Auction(String id, String entry, String name, String item, int count, String seller, double price, double each, boolean bin, int bids, long ends, boolean plain) {}

    // shortcut: the items whose name is not their id, read /data/catalog.json when there are many more
    private static final Map<String, String> NAMES = Map.of("crypt_cache_item", "Crypt Cache", "ender_stone", "End Stone", "frozen_frag", "Frozen Fragment",
        "necron_aegis", "Necron's Aegis", "maxor_wand", "Storm's Wand", "maxors_wand", "Maxor's Wand");
    private static final Map<String, String> IDS = NAMES.entrySet().stream().collect(Collectors.toMap(entry -> plainId(entry.getValue()), Map.Entry::getKey));
    static final HttpClient HTTP = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(10)).build();
    /** When nothing is urgent. */
    private static final long SLOW = 180_000;
    /** With fewer sales, one odd one would be the usual price. */
    private static final int SALES = 3;
    /** Asking for more than this many times what is offered is a joke, not a price. */
    private static final int JOKE = 20;
    private static final int MOST = 40;
    private static final int TOP = 5;
    /** Only a test changes these two. */
    /** Orders that differ by less are the same price to a player. */
    private static final double NEARLY = 0.97;
    private static String url = "https://dragsim.co/api/";
    private static boolean anywhere;

    /** Filled by the thread that asks. */
    private volatile Data fresh;
    private volatile String problem = "";
    private Data data = new Data(Map.of(), Map.of(), Map.of());
    private long next;
    private static final Pattern WISH = Pattern.compile("(.+?) ?([<>]) ?([\\d,.]*\\d[kmb]?)");
    /** Prices to wait for. */
    final PhraseList wishes = new PhraseList("price_watch");
    private final Set<String> told = new HashSet<>();

    /** What pays when you buy with an order and sell with an offer. */
    final TextList flips = new Finds(() -> flips(data.bazaar, fee()), "Open");
    /** What is in the auction house for much less than it sells for. */
    final TextList deals = new Finds(() -> deals(data), "Open");

    /** Whether there is something new. */
    boolean tick(Minecraft mc, long now, boolean urgent, boolean deals) {
        if (!isDragSim(mc)) return false;
        // The site itself looks every 30 seconds, and a deal is gone in a moment.
        long every = deals ? 30_000 : urgent ? (long) (Settings.number("bazaar.every", 30) * 1000) : SLOW;
        if (now >= next || next - now > every) {
            next = now + every;
            ask();
        }
        if (fresh == null) return false;
        data = fresh;
        fresh = null;
        return true;
    }

    /** Why the last question failed, or an empty text. */
    String problem() {
        return problem;
    }

    Data data() {
        return data;
    }

    Map<String, Best> bazaar() {
        return data.bazaar;
    }

    /** What you get for one right now: the best buy order, or else the lowest price in the auction house, or -1. */
    double price(String name) {
        Best best = data.bazaar.get(id(name));
        return best != null && best.bid > 0 ? best.bid : data.lowest.getOrDefault(name, -1.0);
    }

    double cost(String name) {
        return cost(data, name);
    }

    /** What one costs right now: the lowest sell offer, or else the lowest price in the auction house, or -1. */
    static double cost(Data data, String name) {
        Best best = data.bazaar.get(id(name));
        return best != null && best.ask > 0 ? best.ask : data.lowest.getOrDefault(name, -1.0);
    }

    /** What one usually sells for, or what the others ask when too few were sold, or -1. Only the auction house has that. */
    double usual(String name) {
        return usual(data, name);
    }

    static double usual(Data data, String name) {
        if (data.usual.containsKey(name)) return data.usual.get(name);
        List<Double> listed = plain(data.auctions.stream().filter(auction -> auction.item.equals(name)).toList()).getOrDefault(name, List.of());
        return listed.size() < SALES ? -1 : listed.get(1);
    }

    /** "null ovoid < 300k" waits until you can buy one for less, "null ovoid > 2m" until you get more for one. What has come true since the last look. */
    static List<String> watch(Collection<String> wishes, Data data, Set<String> told) {
        List<String> news = new ArrayList<>();
        for (String wish : wishes) {
            Matcher parts = WISH.matcher(Text.clean(wish));
            if (!parts.matches()) continue;
            boolean buy = parts.group(2).equals("<");
            Best best = data.bazaar.get(id(parts.group(1)));
            double price = buy ? cost(data, parts.group(1)) : best != null ? best.bid : data.lowest.getOrDefault(parts.group(1), -1.0);
            double limit = Text.amount(parts.group(3));
            if (price <= 0 || limit < 0 || (buy ? price >= limit : price <= limit)) told.remove(wish);
            else if (told.add(wish)) news.add(parts.group(1) + (buy ? " costs " : " sells for ") + coins(price));
        }
        return news;
    }

    void watch(Minecraft mc, ChatAlerts alerts) {
        for (String line : watch(wishes.phrases(), data, told)) {
            alerts.show(Component.literal(line).withColor(0xFFC46B));
            ChatAlerts.play(mc, "price_watch.sound", "Bell");
            PriceCheck.say(mc, "Price alert: " + line + ".");
        }
    }

    /** All items with a price. */
    Stream<String> items() {
        return Stream.concat(data.bazaar.keySet().stream().map(id -> name(id).toLowerCase(Locale.ROOT)), data.lowest.keySet().stream());
    }

    static boolean isDragSim(Minecraft mc) {
        var server = mc.getCurrentServer();
        return anywhere || server != null && server.ip.toLowerCase(Locale.ROOT).contains("dragsim");
    }

    private void ask() {
        get("market").thenAccept(answer -> {
            fresh = parse(answer);
            problem = "";
        }).exceptionally(error -> {
            String why = why(error);
            if (!why.equals(problem)) Eclipse.LOG.warn("Could not read DragSim's market", error);
            problem = why;
            return null;
        });
    }

    static CompletableFuture<String> get(String what) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url).resolve(what)).timeout(Duration.ofSeconds(20)).header("User-Agent", "Eclipse").header("Accept", "application/json").header("Accept-Encoding", "gzip").build();
        // The limit of the request ends with the first bytes, and one that hangs after them would never be asked again.
        return HTTP.sendAsync(request, BodyHandlers.ofByteArray()).thenApply(answer -> {
            String body = text(answer.body(), answer.headers().firstValue("Content-Encoding").orElse(""));
            if (answer.statusCode() != 200) throw new IllegalStateException(refusal(answer.statusCode(), body));
            return body;
        }).orTimeout(40, TimeUnit.SECONDS);
    }

    /** The site says why, such as "No DragSim player found by that name." */
    static String refusal(int status, String body) {
        Matcher reason = Pattern.compile("\"error\"\\s*:\\s*\"([^\"]{1,120})\"").matcher(body);
        return reason.find() ? reason.group(1) : "it answered " + status;
    }

    static String why(Throwable error) {
        Throwable cause = error.getCause() == null ? error : error.getCause();
        if (cause instanceof JsonParseException) return "its answer was broken";
        if (cause instanceof TimeoutException) return "it did not answer in time";
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }

    /** The prices of the last days, oldest first. An item of the auction house has only what it sold for. */
    CompletableFuture<List<PriceGraph.Point>> history(String name, int days) {
        String item = Prices.name(name);
        String id = Stream.concat(data.auctions.stream(), data.sales.stream()).filter(auction -> auction.item.equals(item)).map(Auction::entry).findFirst().orElse(id(item));
        return get("market/item/" + URLEncoder.encode(id, StandardCharsets.UTF_8) + "?days=" + days).thenApply(Market::history);
    }

    static List<PriceGraph.Point> history(String json) {
        JsonObject all = JsonParser.parseString(json).getAsJsonObject();
        boolean orders = !all.getAsJsonArray("quotes").isEmpty();
        return all.getAsJsonArray(orders ? "quotes" : "sale_points").asList().stream().map(JsonElement::getAsJsonObject)
            .map(point -> new PriceGraph.Point((long) number(point, "ts"), number(point, orders ? "bid" : "price"), orders ? number(point, "ask") : 0)).toList();
    }

    /** Says in chat what DragSim's site thinks someone has. */
    static void tellNetworth(Minecraft mc, String player) {
        if (!player.matches("\\w{1,16}")) {
            PriceCheck.say(mc, "Type a player's name, such as /eclipse networth Alex");
            return;
        }
        get("networth/" + player + "?mode=main").thenApply(answer -> networth(player, answer)).exceptionally(error -> "No networth for " + player + ": " + why(error)).thenAccept(line -> mc.execute(() -> PriceCheck.say(mc, line)));
    }

    /** All of it, and the few items that make most of it. */
    static String networth(String player, String json) {
        JsonObject all = JsonParser.parseString(json).getAsJsonObject();
        if (all.has("hidden") && all.get("hidden").getAsBoolean()) return player + " hides their networth.";
        if (!all.has("total") || all.get("total").isJsonNull()) return "No networth for " + player + ".";
        String top = most(all, TOP).stream().map(item -> item.getKey() + " " + coins(item.getValue())).collect(Collectors.joining(", "));
        return player + " has " + coins(number(all, "total")) + (top.isEmpty() ? "." : ", most of it: " + top + ".");
    }

    /** What makes most of a networth, the same items together. */
    static List<Map.Entry<String, Double>> most(JsonObject networth, int limit) {
        Map<String, Double> items = new HashMap<>();
        if (networth.get("rows") instanceof JsonArray rows) for (JsonElement row : rows) if (row instanceof JsonObject each && each.has("name")) items.merge(Text.plain(text(each, "name")), number(each, "value"), Double::sum);
        return items.entrySet().stream().filter(item -> item.getValue() > 0).sorted(Map.Entry.<String, Double>comparingByValue().reversed()).limit(limit).toList();
    }

    /** Compressed, it is an eighth of the size. */
    static String text(byte[] body, String encoding) {
        if (!encoding.equals("gzip")) return new String(body, StandardCharsets.UTF_8);
        try (var in = new GZIPInputStream(new ByteArrayInputStream(body))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static Data parse(String json) {
        JsonObject all = JsonParser.parseString(json).getAsJsonObject();
        Map<String, Best> bazaar = new HashMap<>();
        each(all.getAsJsonArray("products"), product -> bazaar.put(product.get("id").getAsString(), new Best(number(product, "best_bid"), number(product, "best_ask"), prices(product, "buys"), prices(product, "sells"),
            (long) number(product, "traded"), levels(product, "buys", "amount"), levels(product, "sells", "amount"), levels(product, "buys", "orders"), levels(product, "sells", "orders"))));
        List<Auction> auctions = auctions(all, "auctions");
        List<Auction> sales = auctions(all, "sales");
        Map<String, Double> lowest = new HashMap<>();
        plain(auctions).forEach((item, prices) -> lowest.put(item, prices.getFirst()));
        Map<String, Double> usual = new HashMap<>();
        plain(sales).forEach((item, prices) -> {
            if (prices.size() >= SALES) usual.put(item, prices.get(prices.size() / 2));
        });
        return new Data(bazaar, lowest, usual, auctions, sales, all.has("coverage") ? (long) number(all.getAsJsonObject("coverage"), "last_observed") : 0);
    }

    /** One odd entry must not cost all the others. When every one is odd, the site has changed. */
    static void each(Iterable<JsonElement> entries, Consumer<JsonObject> read) {
        RuntimeException odd = null;
        boolean any = false;
        for (JsonElement entry : entries) {
            try {
                read.accept(entry.getAsJsonObject());
                any = true;
            } catch (RuntimeException e) {
                odd = e;
            }
        }
        if (odd != null && !any) throw odd;
    }

    /** The sales in what the site says about one item. */
    static List<Auction> sold(String json) {
        return auctions(JsonParser.parseString(json).getAsJsonObject(), "sales");
    }

    private static List<Auction> auctions(JsonObject all, String list) {
        List<Auction> auctions = new ArrayList<>();
        if (!all.has(list)) return auctions;
        each(all.getAsJsonArray(list), auction -> {
            JsonObject item = auction.getAsJsonObject("item");
            JsonObject about = item.getAsJsonObject("item_data");
            if (about == null || !about.has("item_name") || number(auction, "unit_price") <= 0) return;
            String name = Text.plain(about.get("item_name").getAsString());
            auctions.add(new Auction(text(auction, "id"), text(item, "entry"), name, Prices.name(name), (int) number(item, "count"), text(auction, "seller"), number(auction, "price"), number(auction, "unit_price"),
                auction.get("bin").getAsBoolean(), (int) number(auction, "bids"), (long) number(auction, "end_at"), !isChanged(item, about) && !Prices.name(name).contains("[lvl ")));
        });
        return auctions;
    }

    /** The prices of one, lowest first, for items without upgrades that were not bid for. A pet's name does not say how rare it is, so it is left out. */
    private static Map<String, List<Double>> plain(List<Auction> auctions) {
        Map<String, List<Double>> prices = new HashMap<>();
        for (Auction auction : auctions) if (auction.bin && auction.plain) prices.computeIfAbsent(auction.item, key -> new ArrayList<>()).add(auction.each);
        prices.values().forEach(Collections::sort);
        return prices;
    }

    static String text(JsonObject from, String key) {
        return from.get(key) instanceof JsonPrimitive value ? value.getAsString() : "";
    }

    private static boolean isChanged(JsonObject item, JsonObject about) {
        if (about.has("reforge") && !about.get("reforge").isJsonNull() && !about.get("reforge").getAsString().isEmpty()) return true;
        JsonObject upgrades = item.getAsJsonObject("item_modifiers");
        // Kills are counted, not bought.
        return upgrades != null && upgrades.entrySet().stream().anyMatch(each -> !each.getKey().equals("kills") && !List.of("0", "false", "null").contains(each.getValue().toString()));
    }

    private record Found(String text, double worth) {}

    /** Those that move the most coins first. */
    static List<String> flips(Map<String, Best> bazaar, double fee) {
        return best(bazaar, (id, item) -> item.bid <= 0 || item.ask * (1 - fee) <= item.bid || item.ask > JOKE * item.bid ? null
            : new Found(name(id) + ": " + coins(item.bid) + " > " + coins(item.ask) + " (+" + Math.round(100 * (item.ask * (1 - fee) / item.bid - 1)) + "%), " + DamageNumbers.compact(item.traded) + " traded", (item.ask * (1 - fee) - item.bid) * item.traded));
    }

    /** What the market keeps when you sell, from 0 to 1. Nothing DragSim sends tells it, so you type it in. */
    static double fee() {
        return Settings.number("market_fee", 0) / 100;
    }

    /** "before fees", or "after 1.25% fees" once you typed one in. */
    static String fees() {
        return fee() == 0 ? "before fees" : "after " + Eclipse.CONFIG.get("market_fee", "0") + "% fees";
    }

    /** What an auction for that price costs you in the end: listing it for a day and the tax when it sells. From DragSim's wiki. */
    // shortcut: without the Auction Broker, which takes up to half of it off
    static double auctionFees(double price) {
        return price * (price < 10_000_000 ? 0.01 : price <= 100_000_000 ? 0.02 : 0.025) + 350 + Math.clamp(price - 1_000_000, 0, price * 0.01);
    }

    /** What is left when you buy one and sell it for what others paid. */
    static double earns(double price, double usual) {
        return usual - auctionFees(usual) - price;
    }

    /** What earns the most first. */
    static List<String> deals(Data data) {
        return best(data.lowest, (item, price) -> {
            double usual = data.usual.getOrDefault(item, -1.0);
            double earns = earns(price, usual);
            return usual <= 0 || earns <= 0 ? null : new Found(item + ": " + coins(price) + ", sells for " + coins(usual) + ", +" + coins(earns), earns);
        });
    }

    private static <T> List<String> best(Map<String, T> items, BiFunction<String, T, Found> find) {
        return items.entrySet().stream().map(entry -> find.apply(entry.getKey(), entry.getValue())).filter(found -> found != null)
            .sorted(Comparator.comparingDouble(found -> -found.worth)).limit(MOST).map(Found::text).toList();
    }

    static String coins(double price) {
        return DamageNumbers.compact(Math.round(price));
    }

    private static List<Double> prices(JsonObject from, String key) {
        return levels(from, key, "price");
    }

    private static List<Double> levels(JsonObject from, String key, String what) {
        return from.getAsJsonArray(key).asList().stream().map(level -> number(level.getAsJsonObject(), what)).toList();
    }

    /** 0 when it is missing or something else. */
    static double number(JsonObject from, String key) {
        try {
            return from.get(key) instanceof JsonPrimitive value ? value.getAsDouble() : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** "Enchanted Diamond" is "enchanted_diamond". */
    static String id(String name) {
        String id = plainId(name);
        // Some still call it by its old name.
        return id.equals("poriers_present") ? "crypt_cache_item" : IDS.getOrDefault(id, id);
    }

    private static String plainId(String name) {
        return name.toLowerCase(Locale.ROOT).replace("'", "").replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
    }

    static String name(String id) {
        String name = NAMES.get(id);
        return name != null ? name : Stream.of(id.split("_")).filter(word -> !word.isEmpty()).map(word -> word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1)).collect(Collectors.joining(" "));
    }
}
