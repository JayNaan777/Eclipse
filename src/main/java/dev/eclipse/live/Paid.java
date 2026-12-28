package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Remembers what you buy, and tells in an item's description what you paid for it last. */
final class Paid {
    // shortcut: the usual SkyBlock wording, adjust if DragSim words it differently
    private static final Pattern BOUGHT = Pattern.compile("(?i)(?:\\[bazaar] )?(?:you )?(?:purchased|bought) (?:([\\d,]{1,9})x )?(.+?)(?: x([\\d,]{1,9}))? for ([\\d,]{1,18})(?:\\.\\d+)? coins?\\b.*");
    private static final Pattern FILLED = Pattern.compile("(?i)\\[bazaar] your buy order for ([\\d,]{1,9})x (.+?) was .*filled.*");
    private static final Pattern COUNTED = Pattern.compile("(\\d{1,9})x (.+)");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    record Last(double each, long time) {}

    final Sales bought = new Sales("eclipse-purchases.txt", "purchases");
    private Map<String, Last> last = last(bought.all());

    /** Before the bazaar forgets the order that was filled. */
    void chat(String plain, long now) {
        Sales.Sale sale = read(plain, now, Paid::order);
        if (sale == null) return;
        bought.add(sale);
        last = last(bought.all());
    }

    /** What the message says you bought, or null. For a filled order the price comes from the order. */
    static Sales.Sale read(String plain, long now, ToDoubleFunction<String> order) {
        Matcher filled = FILLED.matcher(plain);
        if (filled.matches()) {
            double each = order.applyAsDouble(filled.group(2));
            return each <= 0 ? null : sale(now, filled.group(1), filled.group(2), each * Text.amount(filled.group(1)));
        }
        Matcher found = BOUGHT.matcher(plain);
        return found.matches() ? sale(now, found.group(1) == null ? found.group(3) : found.group(1), found.group(2), Text.amount(found.group(4))) : null;
    }

    private static Sales.Sale sale(long now, String count, String item, double coins) {
        String many = count == null ? "1" : count.replace(",", "");
        return coins <= 0 || Text.amount(many) <= 0 ? null : new Sales.Sale(now, "chat", coins, (many.equals("1") ? "" : many + "x ") + item.strip());
    }

    private static double order(String item) {
        return Widget.BAZAAR.orders().stream().filter(order -> order.buy() && order.item().equalsIgnoreCase(item)).mapToDouble(Bazaar.Order::each).max().orElse(-1);
    }

    /** The newest price of each item. The newest purchase comes first. */
    static Map<String, Last> last(List<Sales.Sale> bought) {
        Map<String, Last> last = new HashMap<>();
        for (Sales.Sale sale : bought) {
            Matcher counted = COUNTED.matcher(sale.item());
            boolean several = counted.matches();
            last.putIfAbsent(Prices.name(several ? counted.group(2) : sale.item()), new Last(sale.price() / (several ? Long.parseLong(counted.group(1)) : 1), sale.time()));
        }
        return last;
    }

    void tooltip(ItemStack stack, List<Component> lines) {
        if (stack.isEmpty() || last.isEmpty() || !Eclipse.CONFIG.on("paid", true)) return;
        String name = Prices.name(stack);
        Last paid = last.get(name);
        if (paid != null) lines.add(Component.literal(line(paid, Widget.PRICES.of(name), stack.getCount() > 1, ZoneId.systemDefault())).withColor(0xAAAAAA));
    }

    static String line(Last paid, double now, boolean several, ZoneId zone) {
        long percent = Math.round((now / paid.each - 1) * 100);
        return "You paid " + Market.coins(paid.each) + (several ? " each" : "") + " on " + DAY.format(Instant.ofEpochMilli(paid.time).atZone(zone)) + (now <= 0 || percent == 0 ? "" : percent > 0 ? ", §a+" + percent + "%" : ", §c" + percent + "%");
    }
}
