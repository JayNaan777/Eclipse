package dev.eclipse.live;

import dev.eclipse.Eclipse;
import dev.eclipse.live.Market.Auction;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Watches your own auctions in DragSim's market, which lists every seller by name. */
final class Auctions {
    /** A description can say 1.5M for 1,503,000. */
    private static final double ROUNDED = 0.01;

    /** Yours at the last look, by id. */
    private Map<String, Auction> before = new HashMap<>();
    private final Set<String> undercut = new HashSet<>();
    private final Set<String> sold = new HashSet<>();
    private boolean started;
    /** Ids of the cheap auctions at the last look, or null before the first one. */
    private Set<String> offered;

    final TextList yours = new Finds(() -> list(Widget.MARKET.data(), Minecraft.getInstance().getUser().getName()), "Open");

    /** Whether you have any, so the market should be asked more often. */
    boolean any() {
        return !before.isEmpty() && Eclipse.CONFIG.on("auction_alerts", true);
    }

    /** What is listed much cheaper than it sells for since the last look, and saves enough. Not your own, and nothing at the first look. */
    List<String> bargains(Market.Data data, double percent, double least, String me) {
        List<String> news = new ArrayList<>();
        Set<String> cheap = new HashSet<>();
        for (Auction auction : data.auctions()) {
            double usual = data.usual().getOrDefault(auction.item(), -1.0);
            if (!auction.bin() || !auction.plain() || auction.seller().equalsIgnoreCase(me) || !Prices.isCheap(auction.each(), usual, percent) || (usual - auction.each()) * auction.count() < least) continue;
            cheap.add(auction.id());
            if (offered != null && !offered.contains(auction.id())) news.add(auction.name() + (auction.count() > 1 ? " x" + auction.count() : "") + " for " + Market.coins(auction.price()) + ", sells for " + Market.coins(usual * auction.count()));
        }
        offered = cheap;
        return news;
    }

    void bargains(Minecraft mc, ChatAlerts alerts) {
        if (!Eclipse.CONFIG.on("deal_alert", false)) {
            offered = null;
            return;
        }
        for (String line : bargains(Widget.MARKET.data(), Settings.number("bargains.percent", 30), Settings.number("deal_alert.least", 10_000_000), mc.getUser().getName())) {
            alerts.show(Component.literal(line).withColor(0x55FF55));
            ChatAlerts.play(mc, "deal_alert.sound", "Pling");
            PriceCheck.say(mc, "Deal: " + line + ".");
        }
    }

    void look(Minecraft mc, ChatAlerts alerts) {
        Widget.SALES.add(yours(Widget.MARKET.data().sales(), mc.getUser().getName()));
        List<String> news = news(Widget.MARKET.data(), mc.getUser().getName());
        if (news.isEmpty() || !Eclipse.CONFIG.on("auction_alerts", true)) return;
        alerts.show(Component.literal(news.getFirst()).withColor(0xFFC46B));
        ChatAlerts.play(mc, "auction_alerts.sound", "Bell");
        for (String line : news) PriceCheck.say(mc, line + ".");
    }

    /** What happened since the last look. The first one only tells what is undercut. */
    List<String> news(Market.Data data, String me) {
        List<String> news = new ArrayList<>();
        Map<String, Auction> now = yours(data.auctions(), me).stream().collect(Collectors.toMap(Auction::id, auction -> auction, (a, b) -> a));
        List<Auction> sales = yours(data.sales(), me);
        for (Auction sale : sales) if (sold.add(sale.id()) && started) news.add("Sold " + name(sale) + " for " + Market.coins(sale.price()));
        for (Auction old : before.values()) {
            // Taken back before its time was up is nothing new to you.
            if (!now.containsKey(old.id()) && !sold.contains(old.id()) && old.ends() <= data.time()) news.add("Nobody bought " + name(old));
        }
        for (Auction auction : now.values()) {
            Auction old = before.get(auction.id());
            if (!auction.bin() && old != null && auction.bids() > old.bids()) news.add("Someone bid " + Market.coins(auction.price()) + " for " + name(auction));
            double cheaper = cheaper(auction, data.auctions(), me);
            if (cheaper == 0) undercut.remove(auction.id());
            else if (undercut.add(auction.id())) news.add("Undercut: " + auction.name() + " for " + Market.coins(cheaper) + ", yours is " + Market.coins(auction.each()) + (auction.count() > 1 ? " each" : ""));
        }
        before = now;
        started = true;
        return news;
    }

    /** The lowest price someone else asks for one of the same item, or 0 when yours is the lowest. */
    private static double cheaper(Auction mine, List<Auction> all, String me) {
        if (!mine.bin() || !mine.plain()) return 0;
        return all.stream().filter(other -> other.bin() && other.plain() && other.item().equals(mine.item()) && !other.seller().equalsIgnoreCase(me) && other.each() < mine.each()).mapToDouble(Auction::each).min().orElse(0);
    }

    /** Whether someone asks less than you for the item with this description in your auctions menu. */
    boolean isUndercut(String item, List<String> lore) {
        double price = Prices.read(lore);
        if (price <= 0 || !AuctionTotal.status(lore).contains("active")) return false;
        // The menu does not say which auction it is, so it is the one with the closest price.
        return before.values().stream().filter(auction -> auction.item().equals(item) && Math.abs(auction.price() - price) <= price * ROUNDED)
            .min(Comparator.comparingDouble(auction -> Math.abs(auction.price() - price))).filter(auction -> undercut.contains(auction.id())).isPresent();
    }

    private static List<Auction> yours(List<Auction> all, String me) {
        return all.stream().filter(auction -> auction.seller().equalsIgnoreCase(me)).toList();
    }

    private static String name(Auction auction) {
        return (auction.count() > 1 ? auction.count() + "x " : "") + auction.name();
    }

    static List<String> list(Market.Data data, String me) {
        return yours(data.auctions(), me).stream().map(auction -> {
            double cheaper = cheaper(auction, data.auctions(), me);
            return auction.name() + ": " + (auction.count() > 1 ? auction.count() + " for " : "") + Market.coins(auction.price()) + ", ends in " + SkillXp.time((auction.ends() - data.time()) / 3_600_000.0)
                + (auction.bids() > 0 ? ", " + auction.bids() + " bids" : "") + (cheaper > 0 ? ", undercut at " + Market.coins(cheaper) : "");
        }).toList();
    }
}
