package dev.eclipse.live;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.authlib.GameProfile;
import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;

/** What DragSim's site tells about a player: who it is and what they wear, skills, slayers, coins, networth, items and pets. */
final class ProfilePage extends Screen {
    /** A maximum of 0 means that the levels are not known. */
    record Skill(String name, int level, int max, double progress, double xp) {}

    /** A name and a number. A heading of the Kills tab has no number. */
    record Line(String name, String number) {}

    /** One of the profiles a player has. */
    record Choice(String id, String name) {}

    /** Items where they are in their menu. The column that is marked is the armor set in use, or -1. */
    record Grid(String title, int columns, int rows, Map<Integer, JsonObject> slots, int marked) {}

    private record Pet(ItemStack stack, String about, boolean active) {}

    private record Tab(String name, Item icon) {}

    /** Apart from the rest, because the game has to be there first. */
    private static final class Icons {
        static final List<Tab> TABS = List.of(new Tab(OVERVIEW, Items.NETHER_STAR), new Tab("Inventory", Items.CRAFTING_TABLE), new Tab("Wardrobe", Items.LEATHER_CHESTPLATE), new Tab("Ender chest", Items.ENDER_CHEST),
            new Tab("Storage", Items.CHEST), new Tab("Accessories", Items.EMERALD), new Tab(PETS, Items.BONE), new Tab(KILLS, Items.DIAMOND_SWORD));
        static final Map<String, Item> SKILLS = Map.of("Combat", Items.DIAMOND_SWORD, "Mining", Items.DIAMOND_PICKAXE, "Fishing", Items.FISHING_ROD, "Taming", Items.BONE, "Catacombs", Items.WITHER_SKELETON_SKULL);
    }

    private static final String OVERVIEW = "Overview";
    private static final String PETS = "Pets";
    private static final String KILLS = "Kills";
    private static final List<String> WORN = List.of("helmet", "chestplate", "leggings", "boots");
    private static final List<String> RARITIES = List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE", "SPECIAL");
    private static final int CELL = 18;
    private static final int LINE = 12;
    private static final int GAP = 8;
    private static final int TAB = 20;

    private final String player;
    private List<Choice> choices = List.of();
    /** Who the site is asked about: the name, or your id when it does not know your name. */
    private String who;
    /** The profile that was asked for, or nothing for the one in use. */
    private String wanted = "";
    private JsonObject profile;
    private JsonObject owner = new JsonObject();
    private JsonObject networth = new JsonObject();
    private String told = "Loading...";
    private List<Line> facts = List.of();
    private List<Skill> skills = List.of();
    private String tab = OVERVIEW;
    private List<Grid> grids = List.of();
    private final Map<JsonObject, ItemStack> stacks = new IdentityHashMap<>();
    private List<Pet> pets = List.of();
    private List<Line> kills = List.of();
    private Model model;
    /** How far down you are, and how much there is, in pixels. */
    private int scroll;
    private int tall;
    private boolean levelled;

    ProfilePage(String player) {
        super(Component.literal(player));
        this.player = player;
        who = player;
        Widget.CATALOG.want();
        if (!player.matches("\\w{1,16}")) {
            told = "Not a player's name";
            return;
        }
        load("");
    }

    private void load(String id) {
        Minecraft mc = Minecraft.getInstance();
        String ask = id.isEmpty() ? "" : "?profile=" + id;
        wanted = id;
        profile = null;
        levelled = false;
        networth = new JsonObject();
        told = "Loading...";
        Market.get("player/" + who + ask).thenApply(answer -> JsonParser.parseString(answer).getAsJsonObject()).whenComplete((answer, error) -> mc.execute(() -> {
            // You have switched to another one since.
            if (!wanted.equals(id)) return;
            JsonObject found = error == null ? object(answer, "profile") : new JsonObject();
            if (error != null && who.equals(player) && player.equalsIgnoreCase(mc.getUser().getName())) {
                who = mc.getUser().getProfileId().toString();
                load(id);
                return;
            }
            if (error == null) choices = choices(answer);
            if (error != null) told = "Could not load dragsim.co/api/player/" + player + ": " + Market.why(error);
            else if (found.isEmpty() && id.isEmpty() && !choices.isEmpty()) load(choices.getFirst().id);
            else if (found.isEmpty()) told = "DragSim's site has no saved profile for " + player;
            else {
                profile = found;
                owner = object(answer, "player");
                read(() -> {
                    facts = facts(profile);
                    show(tab);
                });
            }
        }));
        Market.get("networth/" + who + ask).thenApply(answer -> JsonParser.parseString(answer).getAsJsonObject()).whenComplete((answer, error) -> mc.execute(() -> {
            if (wanted.equals(id) && error == null) networth = answer;
        }));
    }

    /** A profile with something unexpected in it must not take the game down. */
    private void read(Runnable part) {
        try {
            part.run();
        } catch (RuntimeException e) {
            Eclipse.LOG.warn("Could not read the profile of {}", player, e);
            profile = null;
            told = "Eclipse cannot read this profile";
            rebuildWidgets();
        }
    }

    private void show(String name) {
        tab = name;
        scroll = 0;
        stacks.clear();
        boolean hidden = isHidden(profile);
        grids = hidden ? List.of() : grids(profile, name);
        pets = hidden || !name.equals(PETS) ? List.of() : pets(profile);
        kills = name.equals(KILLS) ? lines(profile) : List.of();
        model = model(owner, player, hidden ? new JsonObject() : object(profile, "inventory"));
        rebuildWidgets();
    }

    static boolean isHidden(JsonObject profile) {
        return Market.text(profile, "inventory_hidden").equals("true");
    }

    /** Never null. */
    static JsonObject object(JsonObject from, String key) {
        return from.get(key) instanceof JsonObject found ? found : new JsonObject();
    }

    static List<Choice> choices(JsonObject answer) {
        if (!(answer.get("profiles") instanceof JsonArray all)) return List.of();
        List<Choice> choices = new ArrayList<>();
        for (JsonElement each : all) {
            if (!(each instanceof JsonObject one) || !Market.text(one, "id").matches("[\\w-]{1,64}")) continue;
            String mode = Market.text(one, "mode");
            choices.add(new Choice(Market.text(one, "id"), Text.plain(Market.text(one, "name")) + (mode.isEmpty() || mode.equals("NORMAL") ? "" : " (" + Catalog.words(mode) + ")")));
        }
        return choices;
    }

    static List<Line> facts(JsonObject profile) {
        List<Line> facts = new ArrayList<>();
        for (String key : List.of("coins", "bank_balance", "bank", "bits", "motes")) if (Market.number(profile, key) > 0) facts.add(new Line(Catalog.words(key), Market.coins(Market.number(profile, key))));
        if (Market.number(profile, "dragon_essence") > 0) facts.add(new Line("Essence", Market.coins(Market.number(profile, "dragon_essence"))));
        facts.addAll(slayers(profile));
        int tier = (int) Market.number(object(profile, "hotd"), "tier");
        if (tier > 0) facts.add(new Line("HotD tier", "" + tier));
        JsonObject dungeons = object(profile, "dungeons");
        if (!Market.text(dungeons, "class").isEmpty()) facts.add(new Line("Class", Catalog.words(Market.text(dungeons, "class"))));
        JsonObject runs = object(dungeons, "completions");
        for (String floor : runs.keySet()) {
            int best = (int) Market.number(object(dungeons, "best_score"), floor);
            facts.add(new Line(floor + (best > 0 ? ", best " + best : ""), "%,.0f runs".formatted(Market.number(runs, floor))));
        }
        return facts;
    }

    /** The level of each slayer. */
    static List<Line> slayers(JsonObject profile) {
        JsonObject slayer = object(profile, "slayer");
        return slayer.keySet().stream().filter(key -> key.endsWith("_level")).map(key -> new Line(switch (key) {
            case "zombie_level" -> "Revenant";
            case "enderman_level" -> "Voidgloom";
            default -> Catalog.words(key.substring(0, key.length() - 6));
        }, "" + (int) Market.number(slayer, key))).toList();
    }

    /** What a player killed and mined, the most first. */
    static List<Line> lines(JsonObject profile) {
        List<Line> lines = new ArrayList<>();
        JsonObject kills = object(profile, "bestiary");
        add(lines, "Kills", kills, mob -> Market.number(object(kills, mob), "kills"));
        JsonObject collections = object(profile, "collections");
        add(lines, "Collections", collections, item -> Market.number(collections, item));
        return lines;
    }

    private static void add(List<Line> lines, String heading, JsonObject all, ToDoubleFunction<String> number) {
        List<String> names = all.keySet().stream().filter(name -> number.applyAsDouble(name) > 0).sorted(Comparator.comparingDouble(number).reversed()).toList();
        if (names.isEmpty()) return;
        lines.add(new Line(heading, ""));
        for (String name : names) lines.add(new Line(Catalog.words(name.replaceFirst("_MOB$", "")), String.format(Locale.ROOT, "%,.0f", number.applyAsDouble(name))));
    }

    static List<Skill> skills(JsonObject profile, Function<String, double[]> levels) {
        JsonObject slayer = object(profile, "slayer");
        List<Skill> skills = new ArrayList<>();
        object(profile, "skills").asMap().forEach((name, value) -> {
            if (!value.isJsonPrimitive()) return;
            // Slayer levels above 4 raise the end of Combat, up to five each.
            int most = name.equals("combat") ? 50 + Math.clamp((int) Market.number(slayer, "zombie_level") - 4, 0, 5) + Math.clamp((int) Market.number(slayer, "enderman_level") - 4, 0, 5) : 50;
            skills.add(skill(Catalog.words(name), Market.number(object(profile, "skills"), name), levels.apply(name), most));
        });
        return skills;
    }

    static Skill skill(String name, double xp, double[] levels, int most) {
        int max = Math.min(most, levels.length);
        int level = 0;
        while (level < max && xp >= levels[level]) level++;
        double from = level == 0 ? 0 : levels[level - 1];
        return new Skill(name, level, max, level >= max ? 1 : (xp - from) / (levels[level] - from), xp);
    }

    /** All items in there, whatever they are sorted into. */
    static List<JsonObject> items(JsonElement in) {
        List<JsonObject> found = new ArrayList<>();
        if (in instanceof JsonObject item && item.has("entry")) found.add(item);
        else if (in instanceof JsonObject more) more.asMap().values().forEach(each -> found.addAll(items(each)));
        else if (in != null && in.isJsonArray()) in.getAsJsonArray().forEach(each -> found.addAll(items(each)));
        return found;
    }

    /** The items of a menu by their slot. */
    static Map<Integer, JsonObject> slots(JsonElement in) {
        if (in instanceof JsonObject all && all.get("items") instanceof JsonObject inside) return slots(inside);
        Map<Integer, JsonObject> slots = new TreeMap<>();
        if (in instanceof JsonObject all) all.asMap().forEach((slot, item) -> {
            if (slot.matches("\\d{1,3}") && item instanceof JsonObject found && found.has("entry")) slots.put(Integer.parseInt(slot), found);
        });
        // Nothing gets lost when it is sorted in another way.
        List<JsonObject> all = items(in);
        if (slots.size() < all.size()) {
            slots.clear();
            for (JsonObject item : all) slots.put(slots.size(), item);
        }
        return slots;
    }

    static List<Grid> grids(JsonObject profile, String tab) {
        List<Grid> grids = new ArrayList<>();
        switch (tab) {
            case "Inventory" -> {
                Map<Integer, JsonObject> bag = new TreeMap<>();
                Map<Integer, JsonObject> worn = new TreeMap<>();
                // The hotbar comes first there, and last on the screen.
                slots(profile.get("inventory")).forEach((slot, item) -> {
                    if (slot < 36) bag.put(slot < 9 ? 27 + slot : slot - 9, item);
                    else worn.put(worn.size(), item);
                });
                if (!worn.isEmpty()) grids.add(new Grid("Armor", worn.size(), 1, worn, -1));
                if (!bag.isEmpty()) grids.add(new Grid("Inventory", 9, 4, bag, -1));
            }
            case "Wardrobe" -> {
                JsonObject sets = object(object(profile, "wardrobe"), "slots");
                int equipped = (int) Market.number(object(profile, "wardrobe"), "equipped");
                Map<Integer, Map<Integer, JsonObject>> pages = new TreeMap<>();
                sets.asMap().forEach((number, set) -> {
                    if (!number.matches("[1-9]\\d{0,2}") || !(set instanceof JsonObject pieces)) return;
                    int at = Integer.parseInt(number) - 1;
                    for (int row = 0; row < WORN.size(); row++) if (pieces.get(WORN.get(row)) instanceof JsonObject piece && piece.has("entry")) pages.computeIfAbsent(at / 9, page -> new TreeMap<>()).put(row * 9 + at % 9, piece);
                });
                pages.forEach((page, slots) -> grids.add(new Grid("Page " + (page + 1), 9, 4, slots, equipped > 0 && (equipped - 1) / 9 == page ? (equipped - 1) % 9 : -1)));
            }
            case "Ender chest" -> add(grids, tab, 9, 3, slots(profile.get("ender_chest")));
            case "Accessories" -> add(grids, tab, 12, 1, slots(profile.get("accessory_bag")));
            case "Storage" -> {
                if (profile.get("storage") instanceof JsonObject pages) pages.asMap().forEach((page, inside) -> add(grids, page.matches("\\d{1,3}") ? "Page " + (Integer.parseInt(page) + 1) : Catalog.words(page), 9, 3, slots(inside)));
                else add(grids, tab, 9, 3, slots(profile.get("storage")));
            }
            default -> { }
        }
        return grids;
    }

    private static void add(List<Grid> grids, String title, int columns, int least, Map<Integer, JsonObject> slots) {
        if (!slots.isEmpty()) grids.add(new Grid(title, columns, Math.max(least, slots.keySet().stream().mapToInt(slot -> slot).max().orElse(0) / columns + 1), slots, -1));
    }

    /** What they see in their menu, as far as the site tells. Its list of items does not have the new ones. */
    private static ItemStack stack(JsonObject item) {
        JsonObject about = object(item, "item_data");
        JsonObject extra = object(item, "extra");
        String tier = Market.text(about, "rarity");
        String known = Widget.CATALOG.name(Market.text(item, "entry"));
        ItemStack stack = Widget.CATALOG.stack(known, Market.text(item, "material")).copyWithCount(Math.clamp((int) Market.number(item, "count"), 1, 99));

        String name = Market.text(about, "item_name");
        if (name.isEmpty()) name = Catalog.words(known);
        String reforge = Market.text(about, "reforge");
        JsonObject modifiers = object(item, "item_modifiers");
        // Pets have their level and colours in their name.
        Catalog.named(stack, name.contains("\u00a7") ? name : Catalog.colour(tier) + (reforge.isEmpty() ? "" : reforge + " ") + name + stars((int) Market.number(modifiers, "star_level")));
        List<String> lore = new ArrayList<>();
        JsonObject stats = object(object(item, "item_stats"), "base");
        for (String stat : stats.keySet()) if (Market.number(stats, stat) != 0) lore.add("\u00a77" + Catalog.words(stat) + ": " + (Market.number(stats, stat) < 0 ? "\u00a7c" : "\u00a7a+") + Market.text(stats, stat));
        if (!lore.isEmpty()) lore.add("");
        for (String key : modifiers.keySet()) {
            if (key.equals("star_level") || key.equals("golden_hot_potato_books")) continue;
            String value = Market.text(modifiers, key);
            if (key.equals("hot_potato_books")) value = "" + (int) (Market.number(modifiers, key) + Market.number(modifiers, "golden_hot_potato_books"));
            if (!value.isEmpty() && !value.equals("0") && !value.equals("false")) lore.add("\u00a78" + Catalog.words(key) + (value.equals("true") ? "" : ": " + Catalog.words(value.replaceFirst("_enrichment$", ""))));
        }
        if (!lore.isEmpty() && !lore.getLast().isEmpty()) lore.add("");
        lore.addAll(Widget.CATALOG.about(known));
        String type = Market.text(about, "item_type").replace('_', ' ');
        if (!tier.isEmpty()) lore.add(Catalog.colour(tier) + "\u00a7l" + tier + (type.isEmpty() || type.equals("ITEM") || type.equals("NONE") ? "" : " " + type));
        stack.set(DataComponents.LORE, new ItemLore(lore.stream().map(Catalog::upright).toList()));

        String colour = Market.text(about, "color");
        Dyes.Dye dye = Dyes.ALL.get(Catalog.words(Market.text(object(extra, "item_dye"), "dyeId").replaceFirst("^dye_", "")));
        if (dye != null) Catalog.dyed(stack, dye.colours()[0]);
        else if (colour.matches("#[0-9A-Fa-f]{6}")) Catalog.dyed(stack, Integer.parseInt(colour.substring(1), 16));
        String skin = Catalog.words(Market.text(object(extra, "item_skin"), "skinId"));
        if (!skin.isEmpty()) Skins.all().stream().filter(each -> each.name().equalsIgnoreCase(skin) && !each.pictures().isEmpty()).findFirst().ifPresent(each -> stack.set(DataComponents.PROFILE, Skins.profile(Skins.value(each.pictures().getFirst()))));

        // The stamps of the real one, so the prices know its upgrades.
        CompoundTag data = new CompoundTag();
        data.putDouble("npc_sell_price", Market.number(about, "npc_sell_price"));
        CompoundTag stamps = new CompoundTag();
        modifiers.asMap().forEach((key, value) -> {
            if (!(value instanceof JsonPrimitive plain)) return;
            if (plain.isBoolean()) stamps.putBoolean(key, plain.getAsBoolean());
            else if (plain.isNumber()) stamps.putInt(key, plain.getAsInt());
        });
        CompoundTag tag = new CompoundTag();
        tag.put("item_data", data);
        tag.put("item_modifiers", stamps);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    /** Five golden ones, and then a red number. */
    static String stars(int count) {
        if (count <= 0) return "";
        return " \u00a76" + "\u272a".repeat(Math.min(5, count)) + (count > 5 ? "\u00a7c" + (char) ('\u278a' + Math.min(count, 10) - 6) : "");
    }

    /** The one that is out first, then the rarest. */
    private static List<Pet> pets(JsonObject profile) {
        List<JsonObject> all = new ArrayList<>();
        if (profile.get("pets") instanceof JsonArray some) for (JsonElement each : some) if (each instanceof JsonObject pet) all.add(pet);
        all.sort(Comparator.comparing((JsonObject pet) -> !Market.text(pet, "active").equals("true")).thenComparing(pet -> -RARITIES.indexOf(Market.text(pet, "rarity").toUpperCase(Locale.ROOT))).thenComparing(pet -> -Market.number(pet, "totalXp")));
        List<Pet> pets = new ArrayList<>();
        for (JsonObject pet : all) {
            double xp = Market.number(pet, "totalXp");
            String held = Market.text(pet, "equippedItem");
            String about = (xp > 0 ? Market.coins(xp) + " XP" : "") + (xp > 0 && !held.isEmpty() ? ", " : "") + (held.isEmpty() ? "" : Catalog.words(held.replaceFirst("^pet_item_", "").replaceFirst("_(common|uncommon|rare|epic|legendary|mythic)$", "")));
            pets.add(new Pet(Widget.CATALOG.pet(Market.text(pet, "type"), Market.text(pet, "rarity").toUpperCase(Locale.ROOT)), about, Market.text(pet, "active").equals("true")));
        }
        return pets;
    }

    /** The player with their own skin, wherever they are. */
    private static final class Model extends RemotePlayer {
        private final ResolvableProfile skin;

        private Model(ClientLevel level, GameProfile profile, ResolvableProfile skin) {
            super(level, profile);
            this.skin = skin;
            // The game writes a name above players who are close.
            setPos(0, 100_000, 0);
        }

        @Override
        public PlayerSkin getSkin() {
            return Minecraft.getInstance().playerSkinRenderCache().getOrDefault(skin).playerSkin();
        }
    }

    private static Model model(JsonObject owner, String player, JsonObject inventory) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        String name = Market.text(owner, "player").matches("\\w{1,16}") ? Market.text(owner, "player") : player;
        String id = Market.text(owner, "uuid").replace("-", "");
        UUID uuid = id.matches("[0-9a-fA-F]{32}") ? UUID.fromString(id.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5")) : null;
        Model model = new Model(mc.level, new GameProfile(uuid == null ? UUID.nameUUIDFromBytes(name.getBytes()) : uuid, name), uuid == null ? ResolvableProfile.createUnresolved(name) : ResolvableProfile.createUnresolved(uuid));
        slots(inventory).forEach((slot, item) -> {
            EquipmentSlot at = switch (Market.text(object(item, "item_data"), "item_type")) {
                case "HELMET" -> EquipmentSlot.HEAD;
                case "CHESTPLATE" -> EquipmentSlot.CHEST;
                case "LEGGINGS" -> EquipmentSlot.LEGS;
                case "BOOTS" -> EquipmentSlot.FEET;
                default -> null;
            };
            if (slot == 0) model.setItemSlot(EquipmentSlot.MAINHAND, stack(item));
            else if (slot >= 36 && at != null) model.setItemSlot(at, stack(item));
        });
        return model;
    }

    // ---- The page ----

    private int wide() {
        return Math.min(width - 16, 760);
    }

    private int high() {
        return Math.min(height - 16, 440);
    }

    private int panelX() {
        return (width - wide()) / 2;
    }

    private int panelY() {
        return (height - high()) / 2;
    }

    /** How wide the card with the player is. */
    private int card() {
        return Math.clamp(wide() / 4, 100, 170);
    }

    private int left() {
        return panelX() + card() + 2 * GAP;
    }

    private int right() {
        return panelX() + wide() - GAP;
    }

    private int top() {
        return panelY() + TAB + 2 * GAP;
    }

    private int bottom() {
        return panelY() + high() - GAP;
    }

    @Override
    protected void init() {
        if (profile == null) return;
        String shown = Market.text(profile, "id");
        int at = 0;
        while (at < choices.size() && !choices.get(at).id.equals(shown)) at++;
        if (choices.size() > 1 && at < choices.size()) {
            Choice next = choices.get((at + 1) % choices.size());
            addRenderableWidget(Sleek.of(Component.literal(choices.get(at).name), pressed -> {
                load(next.id);
                rebuildWidgets();
            }).bounds(panelX() + GAP + 4, bottom() - 20, card() - 8, 16).tooltip(Tooltip.create(Component.literal("Click for the profile " + next.name))).build());
        }
        int x = left();
        for (Tab each : Icons.TABS) {
            int size = labelled() ? 24 + font.width(each.name) : TAB + 4;
            Button button = Sleek.of(Component.empty(), pressed -> read(() -> show(each.name))).bounds(x, panelY() + GAP, size, TAB).tooltip(labelled() ? null : Tooltip.create(Component.literal(each.name))).build();
            Sleek.choose(button, each.name.equals(tab));
            addRenderableWidget(button);
            x += size + 3;
        }
    }

    /** Whether there is room for the names of the tabs. */
    private boolean labelled() {
        return Icons.TABS.stream().mapToInt(each -> 27 + font.width(each.name)).sum() <= right() - left();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        Scheme scheme = Scheme.now();
        Plate.draw(g, panelX(), panelY(), panelX() + wide(), panelY() + high(), scheme, scheme.panel, 0, false);
        if (profile != null) Plate.draw(g, panelX() + GAP, panelY() + GAP, panelX() + GAP + card(), bottom(), scheme, scheme.card, 0, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        Scheme scheme = Scheme.now();
        if (profile == null) {
            int y = height / 2 - LINE;
            g.centeredText(font, title, width / 2, y - 16, Scheme.title());
            for (FormattedCharSequence line : font.split(Component.literal(told), wide() - 20)) {
                g.centeredText(font, line, width / 2, y, scheme.faint);
                y += LINE;
            }
            return;
        }
        // The list with the levels and the icons can come after the profile.
        if (!levelled && !Widget.CATALOG.isEmpty()) {
            levelled = true;
            read(() -> {
                skills = skills(profile, Widget.CATALOG::levels);
                facts = facts(profile);
                show(tab);
            });
            if (profile == null) return;
        }
        int x = left();
        for (Tab each : Icons.TABS) {
            g.item(each.icon.getDefaultInstance(), x + 3, panelY() + GAP + 2);
            if (labelled()) g.text(font, each.name, x + 21, panelY() + GAP + 6, each.name.equals(tab) ? scheme.accent() : scheme.text, scheme.shadow());
            x += (labelled() ? 24 + font.width(each.name) : TAB + 4) + 3;
        }
        drawCard(g, scheme, mouseX, mouseY);

        scroll = Math.clamp(scroll, 0, Math.max(0, tall - (bottom() - top())));
        boolean inside = mouseX >= left() && mouseX < right() && mouseY >= top() && mouseY < bottom();
        int mx = inside ? mouseX : -1;
        int my = inside ? mouseY : -1;
        g.enableScissor(left(), top(), right(), bottom());
        int start = top() - scroll;
        int end = switch (tab) {
            case OVERVIEW -> drawOverview(g, scheme, start);
            case PETS -> drawPets(g, scheme, start, mx, my);
            case KILLS -> drawKills(g, scheme, start);
            default -> drawGrids(g, scheme, start, mx, my);
        };
        g.disableScissor();
        tall = end - start;
        int seen = bottom() - top();
        if (tall <= seen) return;
        int bar = Math.max(12, seen * seen / tall);
        int y = top() + (seen - bar) * scroll / (tall - seen);
        g.fill(right() + 2, y, right() + 4, y + bar, scheme.accent());
    }

    /** Who it is, what they wear and what they own. */
    private void drawCard(GuiGraphicsExtractor g, Scheme scheme, int mouseX, int mouseY) {
        int x = panelX() + GAP;
        int y = panelY() + GAP;
        int end = x + card();
        int middle = x + card() / 2;
        g.centeredText(font, Component.literal(Market.text(owner, "player").isEmpty() ? player : Market.text(owner, "player")), middle, y + 7, Scheme.title());
        String rank = Text.plain(Market.text(owner, "rank"));
        if (!rank.isEmpty()) g.centeredText(font, Component.literal(Catalog.words(rank)), middle, y + 18, scheme.faint);
        int under = bottom() - (choices.size() > 1 ? 24 : 4);
        int floor = under - 38;
        if (model != null) {
            int size = Math.min((floor - y - 34) / 2 - 4, card() / 2 - 8);
            g.fillGradient(x + 2, y + 30, end - 2, floor, 0, scheme.accent() & 0xFFFFFF | 0x38000000);
            InventoryScreen.extractEntityInInventoryFollowsMouse(g, x + 4, y + 30, end - 4, floor, size, 0.0625f, mouseX, mouseY, model);
        }
        boolean hidden = Market.text(networth, "hidden").equals("true");
        double total = Market.number(networth, "total");
        g.centeredText(font, Component.literal("Networth"), middle, floor + 6, scheme.faint);
        g.centeredText(font, Component.literal(hidden ? "Hidden" : total > 0 ? Market.coins(total) : "Unknown"), middle, floor + 17, Scheme.title());
        double saved = Market.number(profile, "updated_at");
        if (saved > 0) g.centeredText(font, Component.literal("Saved " + SkillXp.time(Math.max(0, System.currentTimeMillis() - saved) / 3_600_000) + " ago"), middle, floor + 28, scheme.faint);
    }

    private int heading(GuiGraphicsExtractor g, String text, int x, int y) {
        g.text(font, text, x, y + 2, Scheme.title());
        return y + 14;
    }

    private int drawOverview(GuiGraphicsExtractor g, Scheme scheme, int y) {
        int x = left();
        int room = right() - x;
        if (!skills.isEmpty()) {
            y = heading(g, "Skills", x, y);
            int columns = Math.clamp(room / 130, 1, 3);
            int each = (room - (columns - 1) * 4) / columns;
            for (int i = 0; i < skills.size(); i++) {
                Skill skill = skills.get(i);
                int at = x + i % columns * (each + 4);
                int up = y + i / columns * 30;
                Plate.draw(g, at, up, at + each, up + 26, scheme, scheme.card, 0, false);
                g.item(Icons.SKILLS.getOrDefault(skill.name, Items.BOOK).getDefaultInstance(), at + 4, up + 5);
                String xp = Market.coins(skill.xp) + " XP";
                g.text(font, skill.name + (skill.max == 0 ? "" : " " + skill.level), at + 25, up + 6, scheme.text, scheme.shadow());
                if (font.width(skill.name + " 100" + xp) + 36 < each) g.text(font, xp, at + each - 5 - font.width(xp), up + 6, scheme.faint, scheme.shadow());
                g.fill(at + 25, up + 18, at + each - 5, up + 21, scheme.track);
                g.fill(at + 25, up + 18, at + 25 + (int) ((each - 30) * skill.progress), up + 21, skill.progress >= 1 ? Scheme.title() : 0xFF55DD66);
            }
            y += Math.ceilDiv(skills.size(), columns) * 30 + 2;
        }
        y = chips(g, scheme, "Progress", facts, x, y, room);
        List<Line> places = new ArrayList<>();
        if (networth.get("locations") instanceof JsonArray all) for (JsonElement each : all) if (each instanceof JsonObject place && Market.number(place, "value") > 0) places.add(new Line(Text.plain(Market.text(place, "location")), Market.coins(Market.number(place, "value"))));
        y = chips(g, scheme, "Networth by place", places, x, y, room);
        List<Line> most = Market.most(networth, 12).stream().map(item -> new Line(item.getKey(), Market.coins(item.getValue()))).toList();
        return most.isEmpty() ? y : table(g, scheme, "Worth the most", most, x, y, room);
    }

    /** Small cards with a number each. */
    private int chips(GuiGraphicsExtractor g, Scheme scheme, String title, List<Line> facts, int x, int y, int room) {
        if (facts.isEmpty()) return y;
        y = heading(g, title, x, y);
        int columns = Math.max(1, room / 92);
        int each = (room - (columns - 1) * 4) / columns;
        for (int i = 0; i < facts.size(); i++) {
            int at = x + i % columns * (each + 4);
            int up = y + i / columns * 30;
            Plate.draw(g, at, up, at + each, up + 26, scheme, scheme.card, 0, false);
            g.text(font, font.plainSubstrByWidth(facts.get(i).name, each - 8), at + 5, up + 4, scheme.faint, scheme.shadow());
            g.text(font, facts.get(i).number, at + 5, up + 14, scheme.text, scheme.shadow());
        }
        return y + Math.ceilDiv(facts.size(), columns) * 30 + 2;
    }

    /** Names on the left, numbers on the right, in two columns when there is room. */
    private int table(GuiGraphicsExtractor g, Scheme scheme, String title, List<Line> lines, int x, int y, int room) {
        y = heading(g, title, x, y);
        int columns = room >= 340 ? 2 : 1;
        int each = (room - (columns - 1) * GAP) / columns;
        int rows = Math.ceilDiv(lines.size(), columns);
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            int at = x + i / rows * (each + GAP);
            int up = y + i % rows * LINE;
            if (i % rows % 2 == 0) g.fill(at, up, at + each, up + LINE, scheme.card & 0xFFFFFF | 0xA0000000);
            int start = at + each - 4 - font.width(line.number);
            g.text(font, font.plainSubstrByWidth(line.name, start - at - 12), at + 4, up + 2, scheme.text, scheme.shadow());
            g.text(font, line.number, start, up + 2, scheme.faint, scheme.shadow());
        }
        return y + rows * LINE + GAP;
    }

    private int nothing(GuiGraphicsExtractor g, Scheme scheme, int y) {
        g.centeredText(font, Component.literal(isHidden(profile) && !tab.equals(KILLS) ? "Hidden by this player" : "Nothing in here"), (left() + right()) / 2, y + 30, scheme.faint);
        return y + 50;
    }

    private int drawKills(GuiGraphicsExtractor g, Scheme scheme, int y) {
        if (kills.isEmpty()) return nothing(g, scheme, y);
        for (int i = 0; i < kills.size(); ) {
            int end = i + 1;
            while (end < kills.size() && !kills.get(end).number.isEmpty()) end++;
            y = table(g, scheme, kills.get(i).name, kills.subList(i + 1, end), left(), y, right() - left());
            i = end;
        }
        return y;
    }

    private int drawPets(GuiGraphicsExtractor g, Scheme scheme, int y, int mouseX, int mouseY) {
        if (pets.isEmpty()) return nothing(g, scheme, y);
        int room = right() - left();
        int columns = Math.max(1, room / 140);
        int each = (room - (columns - 1) * 4) / columns;
        FirstDraw pictures = new FirstDraw();
        for (int i = 0; i < pets.size(); i++) {
            Pet pet = pets.get(i);
            int x = left() + i % columns * (each + 4);
            int up = y + i / columns * 32;
            boolean over = mouseX >= x && mouseX < x + each && mouseY >= up && mouseY < up + 28;
            Plate.draw(g, x, up, x + each, up + 28, scheme, scheme.card, over ? 1 : 0, pet.active);
            if (pictures.allows(pet.stack)) g.item(pet.stack, x + 6, up + 6);
            g.text(font, pet.stack.getHoverName(), x + 28, up + 5, 0xFFFFFFFF);
            g.text(font, font.plainSubstrByWidth(pet.active && pet.about.isEmpty() ? "Out right now" : pet.about, each - 32), x + 28, up + 16, scheme.faint, scheme.shadow());
        }
        return y + Math.ceilDiv(pets.size(), columns) * 32;
    }

    private int drawGrids(GuiGraphicsExtractor g, Scheme scheme, int y, int mouseX, int mouseY) {
        if (grids.isEmpty()) return nothing(g, scheme, y);
        int x = left();
        int below = y;
        FirstDraw pictures = new FirstDraw();
        for (Grid grid : grids) {
            int wide = grid.columns * CELL;
            if (x > left() && x + wide > right()) {
                x = left();
                y = below;
            }
            int from = heading(g, grid.title, x, y);
            below = Math.max(below, from + grid.rows * CELL + GAP);
            // What is not on the screen costs nothing.
            if (from < bottom() && from + grid.rows * CELL > top()) drawGrid(g, scheme, grid, x, from, mouseX, mouseY, pictures);
            x += wide + GAP;
        }
        return below;
    }

    private void drawGrid(GuiGraphicsExtractor g, Scheme scheme, Grid grid, int x, int y, int mouseX, int mouseY, FirstDraw pictures) {
        for (int slot = 0; slot < grid.columns * grid.rows; slot++) {
            int left = x + slot % grid.columns * CELL;
            int top = y + slot / grid.columns * CELL;
            JsonObject item = grid.slots.get(slot);
            ItemStack stack = item == null ? ItemStack.EMPTY : stacks.computeIfAbsent(item, ProfilePage::stack);
            g.fill(left, top, left + CELL - 1, top + CELL - 1, scheme.card);
            if (stack.isEmpty()) continue;
            int rarity = Rarity.colour(stack);
            if (rarity != 0) g.fill(left, top, left + CELL - 1, top + CELL - 1, rarity & 0xFFFFFF | 0x48000000);
            if (pictures.allows(stack)) g.item(stack, left + 1, top + 1);
            g.itemDecorations(font, stack, left + 1, top + 1);
            if (mouseX >= left && mouseX < left + CELL && mouseY >= top && mouseY < top + CELL) {
                g.fill(left, top, left + CELL - 1, top + CELL - 1, 0x40FFFFFF);
                g.setTooltipForNextFrame(font, stack, mouseX, mouseY);
            }
        }
        if (grid.marked >= 0) g.outline(x + grid.marked * CELL - 1, y - 1, CELL + 1, grid.rows * CELL + 1, scheme.accent());
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY) * 24;
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
