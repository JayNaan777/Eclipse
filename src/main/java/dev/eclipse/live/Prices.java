package dev.eclipse.live;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** What items cost: your own prices first, then what DragSim's market says, then the lowest one you saw in the auction house or bazaar. */
final class Prices {
    record Seen(double price, long time) {}

    // shortcut: matches the usual SkyBlock wording, adjust if DragSim words it differently
    private static final Pattern PRICE = Pattern.compile("(?i)(?:buy it now|buy item right now|instant buy price|buy price|price per unit): ?([\\d,.]*\\d) ?([kmb]?) ?coins?");
    private static final Pattern COUNT = Pattern.compile("^\\d+x | x\\d+$");
    /** After this, a higher price replaces a lower one. */
    private static final long OLD = 24 * 3_600_000L;
    private static final long BARGAIN = 600_000;
    private static final int EVERY = 10;
    private static final Gson GSON = new Gson();

    final Swaps own = new Swaps(new PhraseList("own_prices"), (item, price) -> Text.amount(price) >= 0);
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("eclipse-prices.json");
    // shortcut: one memory for all servers, split it when someone plays on several with a market
    private final Map<String, Seen> seen = load(file);
    private final Path shopFile = FabricLoader.getInstance().getConfigDir().resolve("eclipse-npc-prices.json");
    /** What a shop pays for one, as DragSim writes it on every item you had or saw in a menu. */
    private final Map<String, Seen> shops = load(shopFile);
    private boolean newShop;
    private AbstractContainerScreen<?> open;
    private boolean changed;
    private int ticks;
    private double worth;
    /** What items cost before a much cheaper one came up. */
    private final Map<String, Seen> usual = new HashMap<>();
    private Set<ItemStack> cheap = Set.of();
    private final PriceHistory history = new PriceHistory();
    private boolean newDay;
    /** The market's answer that is in the history already. */
    private Market.Data noted;

    void tick(Minecraft mc) {
        if (mc.screen != open) {
            if (changed) save();
            if (newDay) history.save();
            if (newShop) Disk.write(shopFile, GSON.toJson(shops));
            newShop = false;
            changed = false;
            newDay = false;
            open = mc.screen instanceof AbstractContainerScreen<?> screen ? screen : null;
        }
        if (ticks++ % EVERY != 0 || mc.player == null) return;
        if (Widget.MARKET.data() != noted && Eclipse.CONFIG.on("price_history", true) && Eclipse.CONFIG.on("market_prices", true)) {
            noted = Widget.MARKET.data();
            long day = LocalDate.now().toEpochDay();
            for (String id : noted.bazaar().keySet()) newDay |= note(name(Market.name(id)), day);
            for (String item : noted.lowest().keySet()) newDay |= note(item, day);
        }
        worth = 0;
        for (ItemStack stack : mc.player.getInventory()) {
            worth += Math.max(0, of(stack));
            newShop |= learn(shops, Pickups.name(stack.getHoverName()), Upgrades.shop(stack));
        }
        cheap = new HashSet<>();
        if (open == null) return;
        long now = System.currentTimeMillis();
        for (Slot slot : open.getMenu().slots) {
            newShop |= learn(shops, Pickups.name(slot.getItem().getHoverName()), Upgrades.shop(slot.getItem()));
            if (slot.container instanceof Inventory || !slot.hasItem()) continue;
            var lore = slot.getItem().get(DataComponents.LORE);
            double price = lore == null ? -1 : read(lore.lines().stream().map(line -> Text.plain(line.getString())).toList());
            if (price <= 0) continue;
            String name = name(slot.getItem());
            double each = price / slot.getItem().getCount();
            Seen before = seen.get(name);
            double known = own.pairs().containsKey(name) || before != null && now - before.time < OLD ? remembered(name) : -1;
            if (isCheap(each, known)) usual.put(name, new Seen(known, now));
            // The cheap one is the lowest price from now on, and should still stand out.
            Seen normal = usual.get(name);
            if (normal != null && now - normal.time < BARGAIN && isCheap(each, normal.price)) cheap.add(slot.getItem());
            changed |= remember(seen, name, each, now);
            newDay |= history.add(name, each, LocalDate.now().toEpochDay());
        }
    }

    private boolean note(String item, long day) {
        double price = Widget.MARKET.cost(item);
        return price > 0 && history.add(item, price, day);
    }

    List<String> movers() {
        return history.movers(LocalDate.now().toEpochDay());
    }

    private static boolean isCheap(double price, double known) {
        return isCheap(price, known, Settings.number("bargains.percent", 30));
    }

    static boolean isCheap(double price, double known, double percent) {
        return known > 0 && price <= known * (1 - percent / 100);
    }

    void draw(GuiGraphicsExtractor g, Slot slot) {
        if (cheap.contains(slot.getItem()) && Eclipse.CONFIG.on("bargains", true)) g.outline(slot.x, slot.y, 16, 16, 0xFF55FF55);
    }

    /** What everything you carry is worth. */
    double worth() {
        return worth;
    }

    /** For the whole stack, or -1 when unknown. */
    double of(ItemStack stack) {
        double each = stack.isEmpty() ? -1 : of(name(stack));
        return each < 0 ? -1 : each * stack.getCount();
    }

    /** For one item with a name from name(), or -1 when unknown. */
    double of(String name) {
        if (Eclipse.CONFIG.on("ironman", false)) return own.pairs().containsKey(name) ? remembered(name) : shop(name);
        double live = own.pairs().containsKey(name) ? -1 : Widget.MARKET.price(name);
        return live >= 0 ? live : remembered(name);
    }

    /** What a shop pays for one, or -1 when unknown. What was on the item itself comes before DragSim's list. */
    double shop(String name) {
        Seen price = shops.get(name);
        return price == null ? Widget.CATALOG.shop(name) : price.price;
    }

    /** Whether that is new. Not for a pet without its rarity, because the price would change with each one you see. */
    static boolean learn(Map<String, Seen> shops, String item, double price) {
        String name = Trackers.item(item);
        Seen before = shops.get(name);
        if (price <= 0 || name.isEmpty() || Text.clean(item).startsWith("[lvl ") && Trackers.species(name).equals(name) || before != null && before.price == price) return false;
        shops.put(name, new Seen(price, 0));
        return true;
    }

    /** What you pay for that many, or less than 0 when unknown. */
    double cost(String name, long count) {
        double each = cost(name);
        Market.Best best = Widget.MARKET.bazaar().get(Market.id(name));
        // Only when it is the bazaar's price, and not one of your own.
        return best != null && each > 0 && each == best.ask() ? best.buying(count) : each * count;
    }

    /** What you pay for one. In the bazaar that can be much more than what you get for it. */
    double cost(String name) {
        double live = Eclipse.CONFIG.on("ironman", false) || own.pairs().containsKey(name) ? -1 : Widget.MARKET.cost(name);
        return live >= 0 ? live : of(name);
    }

    /** Your own price, or the lowest one you saw. */
    private double remembered(String name) {
        String mine = own.pairs().get(name);
        if (mine != null) return Text.amount(mine);
        Seen price = seen.get(name);
        return price == null ? -1 : price.price;
    }

    Set<String> items() {
        Set<String> all = new HashSet<>(seen.keySet());
        all.addAll(own.pairs().keySet());
        Widget.MARKET.items().forEach(all::add);
        return all;
    }

    static String name(ItemStack stack) {
        return name(stack.getHoverName().getString());
    }

    static String name(String item) {
        return COUNT.matcher(Text.clean(item)).replaceAll("").strip();
    }

    /** The price in an item's description, or -1. */
    static double read(List<String> lore) {
        for (String line : lore) {
            Matcher found = PRICE.matcher(line);
            if (found.lookingAt()) return Text.amount(found.group(1) + found.group(2));
        }
        return -1;
    }

    /** Whether that is new. */
    static boolean remember(Map<String, Seen> seen, String name, double price, long now) {
        Seen before = seen.get(name);
        if (name.isEmpty() || before != null && now - before.time < OLD && before.price <= price) return false;
        seen.put(name, new Seen(price, now));
        return true;
    }

    void tooltip(ItemStack stack, List<Component> lines, boolean shift) {
        if (cheap.contains(stack) && Eclipse.CONFIG.on("bargains", true)) lines.add(Component.literal("Cheap, was " + DamageNumbers.compact(Math.round(usual.get(name(stack)).price)) + (stack.getCount() > 1 ? " each" : "")).withStyle(ChatFormatting.GREEN));
        double price = Eclipse.CONFIG.on("prices", true) ? of(stack) : -1;
        if (price >= 0) lines.add(Component.literal("Worth " + DamageNumbers.compact(Math.round(price)) + (stack.getCount() > 1 ? " together" : "")).withStyle(ChatFormatting.GOLD));
        Market.Best best = price >= 0 && Eclipse.CONFIG.on("market_prices", true) ? Widget.MARKET.bazaar().get(Market.id(name(stack))) : null;
        if (best != null) lines.add(Component.literal("Bazaar: sells for " + DamageNumbers.compact(Math.round(best.bid())) + ", costs " + (best.ask() > 0 ? DamageNumbers.compact(Math.round(best.ask())) : "nothing on offer")).withStyle(ChatFormatting.GRAY));
        String selling = best != null && Eclipse.CONFIG.on("stack_price", true) ? best.selling(stack.getCount()) : "";
        if (!selling.isEmpty()) lines.add(Component.literal(selling).withStyle(ChatFormatting.RED));
        double upgrades = Eclipse.CONFIG.on("upgrade_worth", true) ? Upgrades.worth(stack, this::of) : 0;
        if (upgrades > 0) lines.add(Component.literal("Upgrades worth " + DamageNumbers.compact(Math.round(upgrades))).withStyle(ChatFormatting.GOLD));
        long shop = Eclipse.CONFIG.on("shop_price", true) && !Eclipse.CONFIG.on("ironman", false) ? Math.round(Upgrades.shop(stack) * stack.getCount()) : 0;
        if (shop > 0) lines.add(Component.literal("Shop pays " + DamageNumbers.compact(shop) + (price >= 0 && shop > price ? ", more than players" : "")).withStyle(price >= 0 && shop > price ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        List<String> days = shift && !stack.isEmpty() && Eclipse.CONFIG.on("price_history", true) ? history.lines(name(stack)) : List.of();
        if (!days.isEmpty()) lines.add(Component.literal(stack.getCount() > 1 ? "Lowest price of one" : "Lowest price").withStyle(ChatFormatting.GOLD));
        for (String day : days) lines.add(Component.literal("  " + day).withStyle(ChatFormatting.GRAY));
    }

    private void save() {
        Disk.write(file, GSON.toJson(seen));
    }

    private static Map<String, Seen> load(Path file) {
        try {
            if (Files.exists(file)) return parse(Files.readString(file));
        } catch (IOException | JsonParseException e) {
            Eclipse.LOG.error("Could not read the prices, they fill again as you open the market", e);
        }
        return new HashMap<>();
    }

    static Map<String, Seen> parse(String json) {
        Map<String, Seen> prices = GSON.fromJson(json, new TypeToken<HashMap<String, Seen>>() {});
        if (prices == null || prices.containsValue(null)) throw new JsonParseException("incomplete prices");
        return prices;
    }
}
