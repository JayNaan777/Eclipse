package dev.eclipse.live;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToDoubleFunction;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Learns a recipe when you open it in the recipe menu, and tells what crafting the item costs. */
final class Recipes implements TextList {
    /** How many it makes, and out of what. Names as Prices has them. */
    private static final int MOST_USES = 5;

    record Recipe(int makes, Map<String, Long> from) {}

    /** An item in a menu with rows of nine. */
    record Placed(int slot, String name, int count) {}

    /** "Recipes (1/6)". */
    private static final Pattern LIST = Pattern.compile("\\(\\d+/\\d+\\) .*recipes|.*recipe.*\\d+\\s*/\\s*\\d+.*");
    private static final int EVERY = 5;
    private static final Gson GSON = new Gson();
    private static final Map<String, Recipe> BUILT_IN = list(RecipeList.ALL);
    /** The screen asks for the list in every frame. */
    private static final long FRESH = 2000;

    /** What you pay for that many of an item, or less than 0 when unknown. */
    private final ToDoubleBiFunction<String, Long> price;
    /** What you get for one, or less than 0 when unknown. */
    private final ToDoubleFunction<String> worth;
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("eclipse-recipes.json");
    /** From the recipe menu. */
    private final Map<String, Recipe> known = load();
    /** The same and the built-in ones. What the menu says counts more, because it is newer. */
    private Map<String, Recipe> all;
    /** What the last page of the list had. A menu opened from there is the recipe of one of these. */
    private Set<String> listed = Set.of();
    private int ticks;

    Recipes(ToDoubleBiFunction<String, Long> price, ToDoubleFunction<String> worth) {
        this.worth = worth;
        // The forge also takes coins.
        this.price = (item, count) -> item.equals("coins") ? count : price.applyAsDouble(item, count);
        refresh();
    }

    private void refresh() {
        all = new HashMap<>(BUILT_IN);
        all.putAll(known);
    }

    /** "Ladder=3=7 Stick" on each line. */
    static Map<String, Recipe> list(String text) {
        Map<String, Recipe> recipes = new HashMap<>();
        for (String line : text.lines().toList()) {
            String[] parts = line.split("=");
            Map<String, Long> from = new TreeMap<>();
            for (String part : parts[2].split(",")) from.merge(Prices.name(part.substring(part.indexOf(' ') + 1)), Long.parseLong(part.substring(0, part.indexOf(' '))), Long::sum);
            recipes.put(Prices.name(parts[0]), new Recipe(Integer.parseInt(parts[1]), from));
        }
        return recipes;
    }

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) {
            // Between two menus there is none for a moment, so only the game itself ends it.
            if (mc.screen == null && mc.player != null && mc.player.containerMenu == mc.player.inventoryMenu && ticks % 40 == 1) listed = Set.of();
            return;
        }
        List<Placed> items = screen.getMenu().slots.stream().filter(slot -> !(slot.container instanceof Inventory) && slot.hasItem()).map(Recipes::placed).filter(item -> !item.name.isEmpty()).toList();
        if (isList(screen.getTitle().getString())) {
            if (!items.isEmpty()) listed = items.stream().map(Placed::name).collect(Collectors.toSet());
            return;
        }
        Set<String> wanted = Widget.RECIPE_LEARNER.expected().isEmpty() ? listed : Widget.RECIPE_LEARNER.expected();
        if (wanted.isEmpty()) return;
        var found = read(items, wanted);
        if (found == null || found.getValue().equals(known.get(found.getKey()))) return;
        known.put(found.getKey(), found.getValue());
        save();
    }

    static boolean isList(String title) {
        return LIST.matcher(Text.clean(title)).matches();
    }

    /** Whether it was on the page of recipes you saw last. A recipe's own menu is named after the item. */
    boolean isListed(String item) {
        return listed.contains(Prices.name(item));
    }

    private static Placed placed(Slot slot) {
        return new Placed(slot.index, Prices.name(slot.getItem()), slot.getItem().getCount());
    }

    // shortcut: takes the nine places on the left as the grid and the last item on the right as the result, adjust if DragSim's recipe menu looks different
    /** The recipe in a menu, or null when it is something else. */
    static Map.Entry<String, Recipe> read(List<Placed> items, Set<String> listed) {
        Placed result = items.stream().filter(item -> item.slot % 9 > 4 && item.slot < 45 && listed.contains(item.name)).reduce((a, b) -> b).orElse(null);
        Map<String, Long> from = new TreeMap<>();
        for (Placed item : items) if (item.slot % 9 < 4 && item.slot >= 9 && item.slot < 45) from.merge(item.name, (long) item.count, Long::sum);
        return result == null || from.isEmpty() ? null : Map.entry(result.name, new Recipe(result.count, from));
    }

    /** What one costs to craft, or -1 when a price is missing. */
    static double cost(String item, Map<String, Recipe> known, ToDoubleBiFunction<String, Long> price, Set<String> making) {
        Recipe recipe = known.get(item);
        // Some items can be turned into each other and back.
        if (recipe == null || !making.add(item)) return -1;
        double sum = 0;
        for (var part : recipe.from.entrySet()) {
            double bought = price.applyAsDouble(part.getKey(), part.getValue());
            double crafted = part.getValue() * cost(part.getKey(), known, price, making);
            if (bought < 0 && crafted < 0) sum = Double.NaN;
            else sum += bought < 0 ? crafted : crafted < 0 ? bought : Math.min(bought, crafted);
        }
        making.remove(item);
        return Double.isNaN(sum) ? -1 : sum / recipe.makes;
    }

    /** What sells for more than its parts cost, the most first. */
    final TextList paying = new TextList() {
        private Map<String, String> lines = Map.of();
        private long at;

        @Override
        public List<String> phrases() {
            long now = System.nanoTime() / 1_000_000;
            if (lines.isEmpty() || now - at > FRESH) {
                at = now;
                Map<String, Double> profits = new HashMap<>();
                for (String item : all.keySet()) if (profit(item) > 0) profits.put(item, profit(item));
                lines = new LinkedHashMap<>();
                profits.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()).forEach(item -> lines.put(item.getKey() + ", +" + DamageNumbers.compact(Math.round(item.getValue())) + " (" + Math.round(100 * item.getValue() / cost(item.getKey())) + "%)", item.getKey()));
            }
            return List.copyOf(lines.keySet());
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
        public boolean canRemove() {
            return false;
        }

        @Override
        public void remove(String line) {}

        @Override
        public String action() {
            return "Goal";
        }

        @Override
        public boolean use(String line) {
            return lines.containsKey(line) && collect(lines.get(line));
        }
    };

    private double profit(String item) {
        return profit(worth.applyAsDouble(item) * (1 - Market.fee()), cost(item));
    }

    /** What is left after buying the parts, or 0 when a price is missing. */
    static double profit(double price, double cost) {
        return price < 0 || cost <= 0 ? 0 : price - cost;
    }

    // shortcut: only from parts you have as they are, not from parts you would have to craft first
    /** "null sphere: 3 of them, +1.2M over the parts". One with an unknown price comes last. */
    static List<String> craftable(Map<String, Recipe> known, Map<String, Long> owned, ToDoubleFunction<String> worth) {
        Map<String, Double> earns = new HashMap<>();
        Map<String, Long> makes = new HashMap<>();
        known.forEach((item, recipe) -> {
            long times = recipe.from.entrySet().stream().mapToLong(part -> owned.getOrDefault(part.getKey(), 0L) / Math.max(1, part.getValue())).min().orElse(0);
            if (times < 1) return;
            boolean priced = worth.applyAsDouble(item) >= 0 && recipe.from.keySet().stream().allMatch(part -> worth.applyAsDouble(part) >= 0);
            double parts = recipe.from.entrySet().stream().mapToDouble(part -> part.getValue() * worth.applyAsDouble(part.getKey())).sum();
            makes.put(item, times * recipe.makes);
            earns.put(item, priced ? times * (recipe.makes * worth.applyAsDouble(item) - parts) : Double.NEGATIVE_INFINITY);
        });
        return earns.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
            .map(item -> item.getKey() + ": " + "%,d".formatted(makes.get(item.getKey())) + " of them" + (item.getValue().isInfinite() ? "" : ", " + Trackers.signed(item.getValue()) + (item.getValue() < 0 ? " under" : " over") + " the parts")).toList();
    }

    /** Or null when unknown. */
    Recipe of(String item) {
        return all.get(item);
    }

    List<String> uses(String item) {
        return uses(item, all);
    }

    /** Or -1 when unknown. */
    double cost(String item) {
        return cost(item, all, price, new HashSet<>());
    }

    /** The same when you have some of the parts already. */
    double cost(String item, Set<String> have) {
        return cost(item, all, (part, count) -> have.contains(part) ? 0 : price.applyAsDouble(part, count), new HashSet<>());
    }

    Set<String> items() {
        return all.keySet();
    }

    /** The cost, and with Shift what goes in. */
    void tooltip(Minecraft mc, ItemStack stack, List<Component> lines) {
        String name = stack.isEmpty() ? "" : Prices.name(stack);
        if (name.isEmpty() || !Eclipse.CONFIG.on("recipes", true)) return;
        if (mc.hasShiftDown()) uses(name, all).stream().limit(MOST_USES).forEach(item -> lines.add(Component.literal("Used in " + item).withStyle(ChatFormatting.GRAY)));
        Recipe recipe = all.get(name);
        if (recipe == null) return;
        double cost = cost(name);
        lines.add(Component.literal("Crafting costs " + (cost < 0 ? "?, no price for " + unpriced(recipe) : DamageNumbers.compact(Math.round(cost)))).withStyle(ChatFormatting.GOLD));
        if (!mc.hasShiftDown()) return;
        recipe.from.forEach((part, count) -> lines.add(Component.literal("  " + count + "x " + part + worth(part, count)).withStyle(ChatFormatting.GRAY)));
    }

    /** The first part that is not for sale and cannot be crafted from what is. */
    private String unpriced(Recipe recipe) {
        return recipe.from.keySet().stream().filter(part -> price.applyAsDouble(part, 1L) < 0 && cost(part) < 0).findFirst().orElse("a part");
    }

    @Override
    public List<String> phrases() {
        return known.keySet().stream().sorted().map(this::line).toList();
    }

    private String line(String item) {
        double cost = cost(item);
        return item + (cost < 0 ? "" : ", " + DamageNumbers.compact(Math.round(cost)));
    }

    /** Only the recipe menu adds to it. */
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
        known.keySet().removeIf(item -> line(item).equals(line));
        save();
    }

    @Override
    public String action() {
        return "Goal";
    }

    @Override
    public boolean use(String line) {
        return known.keySet().stream().filter(item -> line(item).equals(line)).findFirst().filter(Recipes::collect).isPresent();
    }

    /** The Goals tile lists what is missing for one. */
    static boolean collect(String item) {
        return Widget.GOAL_LIST.wanted.pairs().containsKey(item) || Widget.GOAL_LIST.wanted.add(item + " > 1");
    }

    static List<String> uses(String item, Map<String, Recipe> known) {
        return known.entrySet().stream().filter(entry -> entry.getValue().from.containsKey(item)).map(Map.Entry::getKey).sorted().toList();
    }

    private String worth(String part, long count) {
        double all = price.applyAsDouble(part, count);
        return all < 0 ? "" : ", " + DamageNumbers.compact(Math.round(all));
    }

    private void save() {
        refresh();
        Disk.write(file, GSON.toJson(known));
    }

    private Map<String, Recipe> load() {
        try {
            if (Files.exists(file)) return parse(Files.readString(file));
        } catch (IOException | JsonParseException e) {
            Eclipse.LOG.error("Could not read the recipes, they fill again as you open them", e);
        }
        return new HashMap<>();
    }

    static Map<String, Recipe> parse(String json) {
        Map<String, Recipe> recipes = GSON.fromJson(json, new TypeToken<HashMap<String, Recipe>>() {});
        if (recipes == null || recipes.values().stream().anyMatch(recipe -> recipe == null || recipe.makes < 1 || recipe.from == null || recipe.from.containsValue(null))) throw new JsonParseException("incomplete recipes");
        return recipes;
    }
}
