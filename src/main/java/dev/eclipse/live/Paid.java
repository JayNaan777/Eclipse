package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToDoubleBiFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Remembers what you buy and sell, and tells in an item's description what you paid for it last. */
final class Paid {
    // shortcut: the usual SkyBlock wording, adjust if DragSim words it differently
    private static final Pattern TRADED = Pattern.compile("(?i)(?:(?:\\[bazaar] )?(?:you )?(purchased|bought)|\\[bazaar] (?:you )?sold) (?:([\\d,]{1,9})x )?(.+?)(?: x([\\d,]{1,9}))? for ([\\d,]{1,18})(?:\\.\\d+)? coins?\\b.*");
    private static final Pattern FILLED = Pattern.compile("(?i)\\[bazaar] your (?:(buy) order|sell offer) for ([\\d,]{1,9})x (.+?) was .*filled.*");
    private static final Pattern COUNTED = Pattern.compile("(\\d{1,9})x (.+)");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    record Trade(boolean bought, Sales.Sale sale) {}

    record Last(double each, long time) {}

    final Sales bought = new Sales("eclipse-purchases.txt", "purchases", sale -> null);
    /** What each item cost, the newest first. */
    private Map<String, List<Last>> prices = prices(bought.all());

    /** Before the bazaar forgets the order that was filled. */
    void chat(String plain, long now) {
        Trade trade = read(plain, now, Paid::order);
        if (trade == null) return;
        if (!trade.bought) {
            Widget.SALES.add(trade.sale);
            return;
        }
        bought.add(trade.sale);
        prices = prices(bought.all());
    }

    /** What the message says you bought, or sold in the bazaar, or null. For a filled order the price comes from the order. */
    static Trade read(String plain, long now, ToDoubleBiFunction<String, Boolean> order) {
        Matcher filled = FILLED.matcher(plain);
        if (filled.matches()) {
            boolean buys = filled.group(1) != null;
            double each = order.applyAsDouble(filled.group(3), buys);
            return each <= 0 ? null : trade(buys, now, filled.group(2), filled.group(3), each * Text.amount(filled.group(2)));
        }
        Matcher found = TRADED.matcher(plain);
        return found.matches() ? trade(found.group(1) != null, now, found.group(2) == null ? found.group(4) : found.group(2), found.group(3), Text.amount(found.group(5))) : null;
    }

    private static Trade trade(boolean bought, long now, String count, String item, double coins) {
        String many = count == null ? "1" : count.replace(",", "");
        return coins <= 0 || Text.amount(many) <= 0 ? null : new Trade(bought, new Sales.Sale(now, "chat", coins, (many.equals("1") ? "" : many + "x ") + item.strip()));
    }

    /** With several for one item, the best one is filled first. */
    private static double order(String item, boolean buys) {
        var prices = Widget.BAZAAR.orders().stream().filter(order -> order.buy() == buys && order.item().equalsIgnoreCase(item)).mapToDouble(Bazaar.Order::each);
        return (buys ? prices.max() : prices.min()).orElse(-1);
    }

    /** The newest purchase comes first. */
    static Map<String, List<Last>> prices(List<Sales.Sale> bought) {
        Map<String, List<Last>> prices = new HashMap<>();
        for (Sales.Sale sale : bought) prices.computeIfAbsent(name(sale), item -> new ArrayList<>()).add(new Last(sale.price() / count(sale), sale.time()));
        return prices;
    }

    private static String name(Sales.Sale sale) {
        return Prices.name(COUNTED.matcher(sale.item()).replaceFirst("$2"));
    }

    private static long count(Sales.Sale sale) {
        Matcher counted = COUNTED.matcher(sale.item());
        return counted.matches() ? Long.parseLong(counted.group(1)) : 1;
    }

    /** What was won with a sale over what those items cost you before, or null when that is not known. */
    Double won(Sales.Sale sale) {
        return won(sale, prices);
    }

    static Double won(Sales.Sale sale, Map<String, List<Last>> prices) {
        return prices.getOrDefault(name(sale), List.of()).stream().filter(paid -> paid.time <= sale.time()).findFirst().map(paid -> sale.price() - paid.each * count(sale)).orElse(null);
    }

    void tooltip(ItemStack stack, List<Component> lines) {
        if (stack.isEmpty() || prices.isEmpty() || !Eclipse.CONFIG.on("paid", true)) return;
        String name = Prices.name(stack);
        List<Last> paid = prices.get(name);
        if (paid != null) lines.add(Component.literal(line(paid.getFirst(), Widget.PRICES.of(name), stack.getCount() > 1, ZoneId.systemDefault())).withColor(0xAAAAAA));
    }

    static String line(Last paid, double now, boolean several, ZoneId zone) {
        long percent = Math.round((now / paid.each - 1) * 100);
        return "You paid " + Market.coins(paid.each) + (several ? " each" : "") + " on " + DAY.format(Instant.ofEpochMilli(paid.time).atZone(zone)) + (now <= 0 || percent == 0 ? "" : percent > 0 ? ", §a+" + percent + "%" : ", §c" + percent + "%");
    }
}
