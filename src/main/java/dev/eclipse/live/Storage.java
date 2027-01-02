package dev.eclipse.live;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;

/** Remembers what was in each storage when you last closed it, so it can be searched from anywhere. */
final class Storage {
    record Found(String item, int count, String where) {}

    // shortcut: servers build menus out of chests too, so only these and the titles added in the menu count
    private static final Pattern PAGE = Pattern.compile("(?i)ender chest|storage page|backpack|personal vault");
    private static final Pattern BUTTON = Pattern.compile("(?i)|close|go back|(first|previous|next|last) page.*");
    private static final Comparator<Found> MOST_FIRST = Comparator.comparingInt(Found::count).reversed();
    private static final long KEEP = 1000;
    private static final int PLACES = 3;
    private static final Gson GSON = new Gson();

    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("eclipse-storage.json");
    /** World, then storage, then item name and count. */
    // shortcut: one memory per server, split it if DragSim has several profiles per player
    private final Map<String, Map<String, Map<String, Integer>>> worlds = load();
    final PhraseList titles = new PhraseList("storage.titles");
    private AbstractContainerScreen<?> open;
    private final StoragePages pages = new StoragePages("eclipse-storage");
    private String world;
    private RegistryAccess registries;
    private String where;
    private String lookedUp = "";
    private long lookedUpAt;
    private String elsewhere = "";

    void tick(Minecraft mc) {
        // So they are there before you open the first one.
        pages(mc);
        if (mc.screen == open) return;
        if (open != null && where != null) remember(open.getMenu());
        open = mc.screen instanceof AbstractContainerScreen<?> screen ? screen : null;
        // Read now, because the player may have left the world by the time it closes.
        where = open == null || mc.level == null ? null : where(mc, open);
        world = where == null ? null : Waypoints.world(mc);
        registries = where == null ? null : mc.level.registryAccess();
    }

    /** Before you ask for another page, because DragSim empties this one before it opens the next. */
    void leave(Screen screen) {
        if (screen != null && screen == open && where != null) remember(open.getMenu());
    }

    /** Whether this is a storage, and not one of the server's menus. */
    boolean isOpen(AbstractContainerScreen<?> screen) {
        return screen == open && where != null;
    }

    List<Found> search(Minecraft mc, String query) {
        List<Found> found = new ArrayList<>(search(worlds.getOrDefault(Waypoints.world(mc), Map.of()), query));
        if (Eclipse.CONFIG.on("sacks", true)) found.addAll(Widget.SACKS.search(query));
        found.sort(MOST_FIRST);
        return found;
    }

    /** Where there is more of it, without the storage you are looking at. */
    void tooltip(Minecraft mc, ItemStack stack, List<Component> lines) {
        if (stack.isEmpty() || !Eclipse.CONFIG.on("stored_in", true)) return;
        String item = Prices.name(stack);
        long now = System.nanoTime() / 1_000_000;
        // A description is made anew in every frame.
        if (!item.equals(lookedUp) || now - lookedUpAt > KEEP) {
            lookedUp = item;
            lookedUpAt = now;
            elsewhere = elsewhere(worlds.getOrDefault(Waypoints.world(mc), Map.of()), item, open == null ? null : where);
        }
        if (!elsewhere.isEmpty()) lines.add(Component.literal(elsewhere).withStyle(ChatFormatting.DARK_AQUA));
    }

    /** "64 in Storage Page 3, 12 in Ender Chest", the most first, or an empty text. */
    static String elsewhere(Map<String, Map<String, Integer>> storages, String item, String here) {
        List<Found> found = new ArrayList<>();
        storages.forEach((where, items) -> {
            int count = where.equals(here) ? 0 : items.entrySet().stream().filter(each -> Prices.name(each.getKey()).equals(item)).mapToInt(Map.Entry::getValue).sum();
            if (count > 0) found.add(new Found(item, count, where));
        });
        found.sort(MOST_FIRST);
        return found.stream().limit(PLACES).map(each -> "%,d in %s".formatted(each.count, each.where)).collect(Collectors.joining(", ")) + (found.size() > PLACES ? " and " + (found.size() - PLACES) + " more" : "");
    }

    /** All storages together, with names as Prices has them. */
    Map<String, Integer> counts(Minecraft mc) {
        Map<String, Integer> counts = new HashMap<>();
        for (var items : worlds.getOrDefault(Waypoints.world(mc), Map.of()).values()) items.forEach((item, count) -> counts.merge(Prices.name(item), count, Integer::sum));
        return counts;
    }

    /** Items whose name has every word of the query, the biggest amounts first. */
    static List<Found> search(Map<String, Map<String, Integer>> storages, String query) {
        List<Found> found = new ArrayList<>();
        storages.forEach((where, items) -> items.forEach((item, count) -> {
            if (Text.hasWords(item, query)) found.add(new Found(item, count, where));
        }));
        found.sort(MOST_FIRST);
        return found;
    }

    private void remember(AbstractContainerMenu menu) {
        // Closed before the server sent the items, which is not the same as empty.
        if (!isFilled(menu)) return;
        Map<String, Integer> items = new TreeMap<>();
        List<ItemStack> stacks = menu.slots.stream().filter(slot -> !(slot.container instanceof Inventory)).map(slot -> slot.getItem().copy()).toList();
        for (Slot slot : menu.slots) {
            if (slot.container instanceof Inventory || !slot.hasItem()) continue;
            String name = name(slot.getItem().getHoverName());
            if (!BUTTON.matcher(name).matches()) items.merge(name, slot.getItem().getCount(), Integer::sum);
        }
        // Before the check below, because the same names can be in other places.
        // An empty page of /pv is still one you have looked into.
        if (items.isEmpty() && StorageView.number(where) < 0) pages.forget(world, where);
        else if (!sameItems(stacks, pages.of(registries, world).get(where))) pages.save(registries, world, where, stacks);
        var storages = worlds.computeIfAbsent(world, key -> new TreeMap<>());
        if (items.equals(items.isEmpty() ? storages.getOrDefault(where, items) : storages.get(where))) return;
        if (items.isEmpty()) storages.remove(where);
        else storages.put(where, items);
        save();
    }

    /** Whether the server has sent the items. Some servers do not number their menus, and then the buttons tell. */
    static boolean isFilled(AbstractContainerMenu menu) {
        return menu.getStateId() != 0 || menu.slots.stream().anyMatch(slot -> !(slot.container instanceof Inventory) && slot.hasItem());
    }

    private static boolean sameItems(List<ItemStack> now, List<ItemStack> before) {
        return before != null && ItemStack.listMatches(now, before);
    }

    /** Every storage with its items, by name. */
    Map<String, List<ItemStack>> pages(Minecraft mc) {
        return mc.level == null ? Map.of() : pages.of(mc.level.registryAccess(), Waypoints.world(mc));
    }

    void forget(Minecraft mc, String where) {
        pages.forget(Waypoints.world(mc), where);
        if (worlds.getOrDefault(Waypoints.world(mc), Map.of()).remove(where) != null) save();
    }

    private void save() {
        Map<String, Map<String, Map<String, Integer>>> copy = new TreeMap<>(worlds);
        copy.replaceAll((world, storages) -> new TreeMap<>(storages));
        Disk.write(file, () -> GSON.toJson(copy));
    }

    /** What to call this storage, or null when it is just a menu. */
    private String where(Minecraft mc, AbstractContainerScreen<?> screen) {
        if (!(screen.getMenu() instanceof ChestMenu) && !(screen.getMenu() instanceof ShulkerBoxMenu)) return null;
        String title = name(screen.getTitle());
        // shortcut: takes the block under the crosshair, wrong if you turn to another chest before this one opens
        if (vanilla(screen.getTitle()) && mc.hitResult instanceof BlockHitResult hit
                && mc.level.getBlockEntity(hit.getBlockPos()) instanceof BaseContainerBlockEntity) {
            BlockPos at = hit.getBlockPos();
            var state = mc.level.getBlockState(at);
            // Both halves of a large chest are the same storage.
            if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                BlockPos other = ChestBlock.getConnectedBlockPos(at, state);
                if (other.compareTo(at) < 0) at = other;
            }
            return title + " at " + at.toShortString() + " (" + mc.level.dimension().identifier().getPath() + ")";
        }
        boolean enderChest = screen.getTitle().getContents() instanceof TranslatableContents text && text.getKey().equals("container.enderchest");
        return enderChest || isPage(title) || titles.in(title) ? page(title) : null;
    }

    /** "Storage Page (3/7)" without the 7, which changes when you unlock more. */
    static String page(String title) {
        return title.replaceFirst("^(Storage Page) \\((\\d+)\\s*/\\s*\\d+\\)$", "$1 $2");
    }

    static boolean isButton(String name) {
        return BUTTON.matcher(Text.uncoloured(name).strip()).matches();
    }

    static boolean isPage(String title) {
        return PAGE.matcher(title).find();
    }

    private static boolean vanilla(Component title) {
        return title.getContents() instanceof TranslatableContents text ? text.getKey().startsWith("container.") : title.getString().matches("(Large )?Chest");
    }

    private static String name(Component text) {
        return Text.uncoloured(text.getString()).strip();
    }

    private Map<String, Map<String, Map<String, Integer>>> load() {
        try {
            if (Files.exists(file)) return parse(Files.readString(file));
        } catch (IOException | JsonParseException e) {
            Eclipse.LOG.error("Could not read the storage search, it fills again as you open storages", e);
        }
        return new TreeMap<>();
    }

    static Map<String, Map<String, Map<String, Integer>>> parse(String json) {
        TreeMap<String, Map<String, Map<String, Integer>>> worlds = GSON.fromJson(json, new TypeToken<TreeMap<String, Map<String, Map<String, Integer>>>>() {});
        if (worlds == null || worlds.values().stream().anyMatch(storages -> storages == null
                || storages.values().stream().anyMatch(items -> items == null || items.containsValue(null)))) throw new JsonParseException("incomplete storage");
        return worlds;
    }
}
