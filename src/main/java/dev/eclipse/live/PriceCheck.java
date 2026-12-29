package dev.eclipse.live;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** "/eclipse price ovoid" tells what Eclipse knows about an item, without a menu. */
final class PriceCheck {
    private static final int MOST = 5;

    private PriceCheck() {}

    static void tell(Minecraft mc, String query) {
        Set<String> all = new TreeSet<>(Widget.PRICES.items());
        all.addAll(Widget.RECIPES.items());
        List<String> found = find(all, query);
        for (String item : found.subList(0, Math.min(MOST, found.size()))) say(mc, line(item, Widget.PRICES.of(item), Widget.RECIPES.cost(item), Widget.SACKS.of(item)));
        if (found.isEmpty()) say(mc, "No price for " + query + " yet. Look at it in the auction house or the bazaar once.");
        else if (found.size() > MOST) say(mc, found.size() - MOST + " more, type more of the name.");
    }

    /** Only what Eclipse has seen, at the lowest prices it has seen. */
    static void worth(Minecraft mc, Storage storage) {
        Map<String, Double> parts = new LinkedHashMap<>();
        parts.put("purse", Text.amount(Widget.INFO.purse()));
        parts.put("inventory", Widget.PRICES.worth());
        parts.put("storages", storage.counts(mc).entrySet().stream().mapToDouble(entry -> entry.getValue() * Math.max(0, Widget.PRICES.of(entry.getKey()))).sum());
        parts.put("sacks", Widget.SACKS.worth());
        say(mc, sum(parts));
    }

    /** Everything in your inventory, storages and sacks, what is worth the most first. */
    static List<String> owned(Minecraft mc, Storage storage) {
        return owned(counts(mc, storage), Widget.PRICES::of);
    }

    /** What you have in storages, sacks and your inventory. */
    private static Map<String, Long> counts(Minecraft mc, Storage storage) {
        Map<String, Long> all = new HashMap<>();
        storage.counts(mc).forEach((item, count) -> all.merge(item, (long) count, Long::sum));
        Widget.SACKS.all().forEach((item, count) -> all.merge(item, count, Long::sum));
        if (mc.player != null) for (var stack : mc.player.getInventory()) if (!stack.isEmpty()) all.merge(Prices.name(stack), (long) stack.getCount(), Long::sum);
        return all;
    }

    /** What you can craft without buying anything, what earns the most first. */
    static List<String> craftable(Minecraft mc, Storage storage) {
        Map<String, Long> all = counts(mc, storage);
        all.put("coins", (long) Text.amount(Widget.INFO.purse()));
        return Recipes.craftable(Widget.RECIPES.items().stream().collect(Collectors.toMap(item -> item, Widget.RECIPES::of)), all, item -> item.equals("coins") ? 1 : Widget.PRICES.of(item));
    }

    static List<String> owned(Map<String, Long> all, ToDoubleFunction<String> price) {
        Map<String, Double> worth = new HashMap<>();
        all.forEach((item, count) -> worth.put(item, count * price.applyAsDouble(item)));
        return worth.entrySet().stream().filter(item -> item.getValue() > 0).sorted(Map.Entry.<String, Double>comparingByValue().reversed())
            .map(item -> item.getKey() + ": " + Market.coins(item.getValue()) + (all.get(item.getKey()) > 1 ? " for " + "%,d".formatted(all.get(item.getKey())) : "")).toList();
    }

    static String sum(Map<String, Double> parts) {
        String known = parts.entrySet().stream().filter(part -> part.getValue() > 0).map(part -> part.getKey() + " " + DamageNumbers.compact(Math.round(part.getValue()))).collect(Collectors.joining(", "));
        double all = parts.values().stream().mapToDouble(part -> Math.max(0, part)).sum();
        return known.isEmpty() ? "Eclipse knows no prices for what you have yet." : "You have " + DamageNumbers.compact(Math.round(all)) + ": " + known + ".";
    }

    /** What can come after /eclipse. */
    static void help(Minecraft mc) {
        say(mc, "/eclipse opens the menu");
        say(mc, "/eclipse price ovoid tells what an item is worth");
        say(mc, "/eclipse item null ovoid shows what an item does, costs and is made of");
        say(mc, "/eclipse graph null ovoid shows its price over the last days");
        say(mc, "/eclipse worth adds up what you have");
        say(mc, "/eclipse recap shows what you did since the game started");
        say(mc, "/eclipse friends shows who is online and where");
        say(mc, "/eclipse rng lists the best RNG meters, /eclipse rng 5 judgement core tells how long that takes");
        say(mc, "/eclipse player shows your skills, items and pets, /eclipse player Alex those of someone else");
        say(mc, "/eclipse networth Alex asks DragSim's site what someone has");
        say(mc, "/eclipse toggle fullbright switches a module, also with a command key");
        say(mc, "/eclipse timer 20m Forge starts a countdown");
        say(mc, "/eclipse who warp tells which mod adds the command /warp, and its file");
        say(mc, "/eclipse mining uses the settings you saved as mining");
    }

    static void say(Minecraft mc, String text) {
        mc.gui.getChat().addClientSystemMessage(Component.literal(text).withStyle(ChatFormatting.GOLD));
    }

    /** Those with every word, the shortest name first because it is the closest. */
    static List<String> find(Set<String> items, String query) {
        List<String> found = new ArrayList<>(items.stream().filter(item -> Text.hasWords(item, query)).toList());
        found.sort(Comparator.comparingInt(String::length));
        return found;
    }

    static String line(String item, double price, double crafting, long stored) {
        return item + ": " + (price < 0 ? "no price" : DamageNumbers.compact(Math.round(price)))
            + (crafting < 0 ? "" : ", crafting costs " + DamageNumbers.compact(Math.round(crafting)))
            + (stored <= 0 ? "" : ", " + "%,d".formatted(stored) + " in your sacks");
    }
}
