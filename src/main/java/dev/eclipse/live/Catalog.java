package dev.eclipse.live;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

/** Every item and pet DragSim has, from the list its own site uses. */
final class Catalog {
    /** The skin is empty for items that are no head, and the colour -1 for those that are not dyed. */
    record Entry(String title, String material, String skin, int colour, boolean glows, List<String> lore, double shop) {
        /** A head, and the list does not say which. */
        boolean isFaceless() {
            return skin.isEmpty() && modern(material).equals("player_head");
        }
    }

    /** Items by name as Prices has it, in the order of the names. Pets by type. The experience each level of a skill takes in all. What shops pay, by loose names. The names of accessories, and of all items, by id. */
    record Data(Map<String, Entry> items, Map<String, Entry> pets, Map<String, double[]> levels, Map<String, Double> shops, Map<String, String> accessories, Map<String, String> names) {}

    private static final long RETRY = 180_000;
    /** The list has the item names of Minecraft 1.8. Those that only changed their first or last word are in modern(). */
    private static final Map<String, String> RENAMED = Map.ofEntries(Map.entry("skull_item", "player_head"), Map.entry("raw_fish", "cod"), Map.entry("cooked_fish", "cooked_cod"), Map.entry("piston_sticky_base", "sticky_piston"),
        Map.entry("sign", "oak_sign"), Map.entry("firework", "firework_rocket"), Map.entry("dark_oak_door_item", "dark_oak_door"), Map.entry("raw_chicken", "chicken"), Map.entry("ink_sack", "ink_sac"),
        Map.entry("wood_stairs", "oak_stairs"), Map.entry("redstone_torch_on", "redstone_torch"), Map.entry("stained_glass", "white_stained_glass"), Map.entry("stained_glass_pane", "white_stained_glass_pane"),
        Map.entry("fence", "oak_fence"), Map.entry("iron_fence", "iron_bars"), Map.entry("red_rose", "poppy"), Map.entry("yellow_flower", "dandelion"), Map.entry("double_plant", "sunflower"), Map.entry("smooth_brick", "stone_bricks"),
        Map.entry("smooth_stairs", "stone_brick_stairs"), Map.entry("wood_step", "oak_slab"), Map.entry("step", "smooth_stone_slab"), Map.entry("log", "oak_log"), Map.entry("wood", "oak_planks"), Map.entry("sapling", "oak_sapling"),
        Map.entry("wood_button", "oak_button"), Map.entry("trap_door", "oak_trapdoor"), Map.entry("workbench", "crafting_table"), Map.entry("stained_clay", "white_terracotta"), Map.entry("wool", "white_wool"),
        Map.entry("carpet", "white_carpet"), Map.entry("banner", "white_banner"), Map.entry("watch", "clock"), Map.entry("diode", "repeater"), Map.entry("eye_of_ender", "ender_eye"), Map.entry("ender_stone", "end_stone"),
        Map.entry("water_lily", "lily_pad"), Map.entry("snow_ball", "snowball"), Map.entry("seeds", "wheat_seeds"), Map.entry("monster_egg", "enderman_spawn_egg"), Map.entry("grilled_pork", "cooked_porkchop"));

    /** Filled by the thread that asks. */
    private volatile Data data = new Data(Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of());
    /** A page of Eclipse needs it, whatever is switched on. */
    private boolean wanted;
    private final Map<String, ItemStack> stacks = new HashMap<>();
    /** Those the list does not have. */
    private final Map<String, ItemStack> guessed = new HashMap<>();
    /** What the server itself has shown, which is always right. */
    final SeenItems seen = new SeenItems();
    private long next;

    void tick(Minecraft mc, long now) {
        if (!data.items.isEmpty() || now < next || !wanted && !Eclipse.CONFIG.on("ironman", false) && !Eclipse.CONFIG.on("item_list", true) || !Market.isDragSim(mc)) return;
        next = now + RETRY;
        Market.get("../data/catalog.json").thenAccept(answer -> data = parse(answer)).exceptionally(error -> {
            Eclipse.LOG.warn("Could not read DragSim's items: {}", Market.why(error));
            return null;
        });
    }

    void want() {
        wanted = true;
    }

    static Data parse(String json) {
        JsonObject catalog = JsonParser.parseString(json).getAsJsonObject();
        // Eight of them are all called Dragon Fragments there, and not in the game.
        catalog.getAsJsonObject("items").asMap().forEach((id, item) -> {
            if (item instanceof JsonObject found && id.endsWith("_frag") && Market.text(found, "name").endsWith("Dragon Fragments")) found.addProperty("name", words(id + "ment"));
        });
        List<Entry> all = new ArrayList<>();
        Market.each(catalog.getAsJsonObject("items").asMap().values(), item -> {
            String tier = Market.text(item, "tier");
            List<String> lore = new ArrayList<>();
            if (item.has("stats") && item.get("stats").isJsonObject()) item.getAsJsonObject("stats").entrySet().forEach(stat -> lore.add("§7" + words(stat.getKey()) + (stat.getValue().getAsDouble() < 0 ? ": §c" : ": §a+") + stat.getValue().getAsString()));
            if (!lore.isEmpty()) lore.add("");
            if (item.has("description") && item.get("description").isJsonArray()) {
                item.getAsJsonArray("description").forEach(line -> lore.add(line.getAsString()));
                lore.add("");
            }
            String category = Market.text(item, "category").replace('_', ' ');
            if (!tier.isEmpty()) lore.add(colour(tier) + "§l" + tier + (category.isEmpty() || category.equals("ITEM") || category.equals("NONE") ? "" : " " + category));
            String[] dye = Market.text(item, "color").split(",");
            all.add(new Entry(colour(tier) + Text.plain(item.get("name").getAsString()), Market.text(item, "material"), skin(item),
                dye.length == 3 ? Integer.parseInt(dye[0]) << 16 | Integer.parseInt(dye[1]) << 8 | Integer.parseInt(dye[2]) : -1, item.has("glowing") && item.get("glowing").getAsBoolean(), lore, Market.number(item, "npc_sell_price")));
        });
        all.sort(Comparator.comparing(entry -> Prices.name(entry.title)));
        Map<String, Entry> items = new LinkedHashMap<>();
        Map<String, Double> shops = new HashMap<>();
        Set<String> petItems = new HashSet<>();
        Market.each(catalog.getAsJsonObject("items").asMap().values(), item -> {
            if (Market.text(item, "category").equals("PET")) petItems.add(Prices.name(item.get("name").getAsString()));
        });
        for (Entry entry : all) {
            // The boosts have one name for five rarities, and one of them is enough.
            items.merge(Prices.name(entry.title), entry, (first, second) -> first.isFaceless() && !second.skin.isEmpty() ? second : first);
            if (entry.shop > 0) shops.putIfAbsent(loose(Prices.name(entry.title)), entry.shop);
        }
        Map<String, Entry> pets = new HashMap<>();
        if (catalog.has("pets")) catalog.getAsJsonObject("pets").asMap().forEach((type, pet) -> pets.put(type, new Entry(Market.text(pet.getAsJsonObject(), "display"), "skull_item", skin(pet.getAsJsonObject()), -1, false, List.of(), 0)));
        if (catalog.has("pets")) Market.each(catalog.getAsJsonObject("pets").asMap().values(), pet -> {
            if (!(pet.get("npc_sell_price") instanceof JsonObject prices)) return;
            String name = Prices.name(Market.text(pet, "display"));
            prices.keySet().stream().filter(rarity -> Market.number(prices, rarity) > 0).forEach(rarity -> shops.put(rarity.toLowerCase(Locale.ROOT) + " " + name, Market.number(prices, rarity)));
            // Without a rarity it is worth the least it can be. Goop is an item too, and that one is not worth what the pet is.
            if (!items.containsKey(name) || petItems.contains(name)) prices.keySet().stream().mapToDouble(rarity -> Market.number(prices, rarity)).filter(price -> price > 0).min().ifPresent(price -> shops.put(name, price));
        });
        Map<String, double[]> levels = new HashMap<>();
        if (catalog.has("progression")) catalog.getAsJsonObject("progression").asMap().forEach((skill, steps) -> levels.put(skill, steps.getAsJsonArray().asList().stream().mapToDouble(JsonElement::getAsDouble).toArray()));
        Map<String, String> accessories = new HashMap<>();
        Map<String, String> names = new HashMap<>();
        catalog.getAsJsonObject("items").asMap().forEach((id, item) -> {
            if (item instanceof JsonObject found && found.has("name")) names.put(id, Prices.name(Market.text(found, "name")));
            if (item instanceof JsonObject found && Market.text(found, "category").equals("ACCESSORY")) accessories.put(id, Prices.name(Market.text(found, "name")));
        });
        return new Data(items, pets, levels, shops, accessories, names);
    }

    /** "Necron's Aegis" is a Necron Aegis in some messages. */
    private static String loose(String name) {
        return name.replace("'s ", " ");
    }

    private static String skin(JsonObject item) {
        return item.has("skin") && item.get("skin").isJsonObject() ? Market.text(item.getAsJsonObject("skin"), "value") : "";
    }

    /** "CRITICAL_DAMAGE" as "Critical Damage". */
    static String words(String name) {
        StringBuilder words = new StringBuilder();
        for (String word : name.toLowerCase(Locale.ROOT).split("[_ ]")) if (!word.isEmpty()) words.append(words.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        return words.toString();
    }

    static String colour(String tier) {
        return switch (tier) {
            case "UNCOMMON" -> "§a";
            case "RARE" -> "§9";
            case "EPIC" -> "§5";
            case "LEGENDARY" -> "§6";
            case "MYTHIC" -> "§d";
            case "DIVINE" -> "§b";
            case "SPECIAL" -> "§c";
            default -> "§f";
        };
    }

    boolean isEmpty() {
        return data.items.isEmpty();
    }

    /** Names with all of these words. */
    List<String> search(String words) {
        return data.items.keySet().stream().filter(name -> Text.hasWords(name, words)).toList();
    }

    /** As Prices has it. */
    String name(String id) {
        String name = data.names.get(id.toLowerCase(Locale.ROOT));
        return name != null ? name : Prices.name(Market.name(id.toLowerCase(Locale.ROOT)));
    }

    /** Their names by id. */
    Map<String, String> accessories() {
        return data.accessories;
    }

    /** What a shop pays for one, or -1. */
    double shop(String name) {
        return shop(data, name);
    }

    static double shop(Data data, String name) {
        return data.shops.getOrDefault(loose(name), -1.0);
    }

    /** How it is written, without colours. */
    String title(String name) {
        Entry entry = data.items.get(name);
        return entry == null ? words(name) : Text.plain(entry.title);
    }

    /** What each level takes, or nothing when unknown. */
    double[] levels(String skill) {
        return data.levels.getOrDefault(skill, data.levels.getOrDefault("default", new double[0]));
    }

    /** A pet by its type, such as "enderdragon". */
    ItemStack pet(String type, String rarity) {
        Entry pet = data.pets.get(type.toLowerCase(Locale.ROOT));
        if (pet == null) return named(new ItemStack(Items.BONE), colour(rarity) + words(type));
        return named(stack(pet), colour(rarity) + pet.title);
    }

    private Entry entry(String name) {
        // A legendary Ender Dragon looks like every other one.
        String species = Trackers.species(name);
        return data.items.getOrDefault(name, data.items.getOrDefault(species, data.pets.get(species)));
    }

    /** The same, made of what the server says it is made of. Not every item is in the list, and some with one name are of different things. */
    ItemStack stack(String name, String material) {
        Item item = BuiltInRegistries.ITEM.getOptional(Identifier.tryParse(material.isEmpty() ? "paper" : material)).orElse(Items.PAPER);
        ItemStack known = knows(name) ? stack(name) : ItemStack.EMPTY;
        if (known.is(item)) return known.copy();
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        return stack;
    }

    static void dyed(ItemStack stack, int colour) {
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(colour));
    }

    /** What the list says about an item under its stats, without its rarity. */
    List<String> about(String name) {
        Entry entry = entry(name);
        return entry == null || entry.lore.isEmpty() ? List.of() : about(entry.lore);
    }

    static List<String> about(List<String> lore) {
        int from = lore.getFirst().matches("\u00a77[\\w ]+: \u00a7(?:c|a\\+).*") ? lore.indexOf("") + 1 : 0;
        return lore.subList(from, lore.getLast().startsWith("\u00a7l", 2) ? Math.max(from, lore.size() - 1) : lore.size());
    }

    boolean knows(String name) {
        return entry(name) != null;
    }

    /** Whether only the server can tell how it looks. */
    boolean isFaceless(String name) {
        Entry entry = entry(name);
        return entry != null && entry.isFaceless();
    }

    /** The item as it looks on DragSim. When nobody knows, the one of the game with that name, or paper. Always the same object, which is how others know it again. */
    ItemStack stack(String name) {
        Entry entry = entry(name);
        ItemStack real = seen.of(name);
        if (entry == null) return real != null ? real : guessed.computeIfAbsent(name, Catalog::guess);
        ItemStack stack = stacks.get(name);
        if (stack == null || real != null && !SeenItems.isSame(stack, real)) stacks.put(name, stack = real == null ? stack(entry) : described(real.copy(), stack(entry)));
        return stack;
    }

    /** With the texts of the list, because those of a sack say how much is in it. */
    private static ItemStack described(ItemStack real, ItemStack listed) {
        real.set(DataComponents.CUSTOM_NAME, listed.get(DataComponents.CUSTOM_NAME));
        real.set(DataComponents.LORE, listed.get(DataComponents.LORE));
        real.set(DataComponents.CUSTOM_DATA, listed.get(DataComponents.CUSTOM_DATA));
        return real;
    }

    private static ItemStack guess(String name) {
        ItemStack stack = named(new ItemStack(like(name)), "§f" + words(name));
        if (name.startsWith("enchanted ")) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    private static ItemStack stack(Entry entry) {
        ItemStack stack = named(new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(modern(entry.material))).orElse(Items.PAPER)), entry.title);
        stack.set(DataComponents.LORE, new ItemLore(entry.lore.stream().map(Catalog::upright).toList()));
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        if (entry.glows) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        if (entry.colour >= 0) stack.set(DataComponents.DYED_COLOR, new DyedItemColor(entry.colour));
        if (!entry.skin.isEmpty()) stack.set(DataComponents.PROFILE, Skins.profile(entry.skin));
        // As DragSim stamps it, so the shop price shows up here too.
        CompoundTag data = new CompoundTag();
        data.putDouble("npc_sell_price", entry.shop);
        CompoundTag tag = new CompoundTag();
        tag.put("item_data", data);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    static ItemStack named(ItemStack stack, String title) {
        stack.set(DataComponents.CUSTOM_NAME, upright(title));
        return stack;
    }

    static Component upright(String text) {
        return Component.literal(text).withStyle(style -> style.withItalic(false));
    }

    /** The item of the game with that name, or paper. */
    static Item like(String name) {
        return Looks.find(BuiltInRegistries.ITEM, name.replaceFirst("^enchanted ", "")).filter(item -> item != Items.AIR).orElse(Items.PAPER);
    }

    static String modern(String material) {
        return RENAMED.getOrDefault(material, material.replaceFirst("^gold_(?=helmet|chestplate|leggings|boots|sword|axe|pickaxe|spade|hoe)", "golden_").replaceFirst("^wood_(?=sword|axe|pickaxe|spade|hoe)", "wooden_").replaceFirst("_spade$", "_shovel"));
    }
}
