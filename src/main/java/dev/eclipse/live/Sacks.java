package dev.eclipse.live;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Remembers how much is in your sacks, from DragSim itself and from the last time you had them open. */
final class Sacks implements TextList {
    private static final Pattern STORED = Pattern.compile("Stored: ([\\d,]{1,18})\\s*/\\s*[\\d,.]+[kKmM]?");
    private static final Pattern PAGE = Pattern.compile("[\\s(\\[-]*(?:page )?\\d+\\s*/\\s*\\d+[)\\]]?$");
    private static final int EVERY = 5;
    /** What the storage search calls them. */
    static final String WHERE = "Sacks";
    private static final Gson GSON = new Gson();

    // shortcut: one memory for all servers and accounts, split it when someone uses several
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("eclipse-sacks.json");
    private final Map<String, Long> stored = load(file, new TypeToken<>() {});
    /** What fits into each sack, by its name. In the order of its menu. */
    private final Path kindsFile = file.resolveSibling("eclipse-sack-items.json");
    private final Map<String, Set<String>> kinds = load(kindsFile, new TypeToken<>() {});
    private ClientPacketListener server;
    private SackFeed feed = new SackFeed(0);
    private AbstractContainerScreen<?> open;
    private boolean changed;
    private int ticks;

    void tick(Minecraft mc) {
        if (!asks()) join(null, 0);
        else if (mc.player != null && Market.isDragSim(mc)) ask(mc, System.nanoTime() / 1_000_000);
        if (mc.level != null) Widget.CATALOG.seen.load(mc.level.registryAccess());
        if (mc.screen != open) {
            if (changed) save();
            changed = false;
            if (mc.level != null) Widget.CATALOG.seen.save(mc.level.registryAccess());
            open = mc.screen instanceof AbstractContainerScreen<?> screen ? screen : null;
        }
        if (open == null || ticks++ % EVERY != 0 || !Eclipse.CONFIG.on("sacks", true) && !Widget.SACK_PREVIEW.shown()) return;
        for (Slot slot : open.getMenu().slots) {
            long count = slot.container instanceof Inventory || !slot.hasItem() ? -1 : count(slot.getItem());
            if (count >= 0) Widget.CATALOG.seen.add(Prices.name(slot.getItem()), slot.getItem());
            // The list has the right kind of item, but no skin for it.
            else if (slot.getItem().get(DataComponents.PROFILE) != null && Widget.CATALOG.isFaceless(Prices.name(slot.getItem())) && Widget.CATALOG.seen.of(Prices.name(slot.getItem())) == null) Widget.CATALOG.seen.add(Prices.name(slot.getItem()), slot.getItem());
            if (count >= 0) Widget.TRACKERS.sack(slot.getItem().getHoverName().getString(), count, System.nanoTime() / 1_000_000);
            if (count >= 0) feed.ask();
            Long before = count < 0 ? null : stored.put(Prices.name(slot.getItem()), count);
            changed |= count >= 0 && (before == null || before != count);
            if (count >= 0) changed |= kinds.computeIfAbsent(sack(open.getTitle().getString()), name -> new LinkedHashSet<>()).add(Prices.name(slot.getItem()));
        }
    }

    private static boolean asks() {
        return (Eclipse.CONFIG.on("sacks", true) || Stream.of(Trackers.Kind.values()).anyMatch(Trackers.Kind::shown)) && Eclipse.CONFIG.get("sacks.ask", "On").equals("On");
    }

    private void ask(Minecraft mc, long now) {
        join(mc.player.connection, now);
        // It tells the ids, and the names are in the list of items.
        String command = Widget.CATALOG.isEmpty() ? "" : feed.next(now);
        if (!command.isEmpty()) server.sendCommand(command);
    }

    private void join(ClientPacketListener next, long now) {
        if (server == next) return;
        server = next;
        feed = new SackFeed(now);
        Widget.TRACKERS.toldNothing();
        Widget.ZEALOT_KILLS.toldNothing();
    }

    /** Whether the line is for mods and not for you. */
    boolean isAnswer(String line) {
        return asks() && feed.isAnswer(line, System.nanoTime() / 1_000_000);
    }

    void chat(String line) {
        long now = System.nanoTime() / 1_000_000;
        changed |= feed.chat(line, now, stored, Widget.CATALOG::name);
        SackFeed.Told told = SackFeed.read(line);
        if (told == null) return;
        LiveMod.guard("Profit tracker", () -> Widget.TRACKERS.told(told, now));
        LiveMod.guard("Drop scenes", () -> Widget.SCENES.told(told, open != null, Widget.CATALOG::name));
        if (told.type().equals("kill")) LiveMod.guard("Zealots", () -> Widget.ZEALOT_KILLS.told(Market.text(told.data(), "mob"), now));
    }

    /** The name of a sack without the number of its page. */
    static String sack(String title) {
        return PAGE.matcher(Text.clean(title)).replaceFirst("").strip();
    }

    /** What fits into that sack, or nothing when nobody knows yet. */
    Collection<String> in(String sack, List<String> lore) {
        // The item may have its size in front: Large Slayer Sack.
        return kinds.entrySet().stream().filter(known -> sack.endsWith(known.getKey())).max(Comparator.comparingInt(known -> known.getKey().length())).<Collection<String>>map(Map.Entry::getValue).orElseGet(() -> told(lore));
    }

    /** A sack also lists its items itself, though not always all: "Items: Null Ovoid, Goop" up to the next empty line. */
    static List<String> told(List<String> lore) {
        int from = 0;
        while (from < lore.size() && !lore.get(from).strip().startsWith("Items:")) from++;
        int to = from;
        while (to < lore.size() && !lore.get(to).isBlank()) to++;
        return Stream.of(String.join(" ", lore.subList(from, to)).replaceFirst("Items:", "").replaceAll("&[0-9a-fk-or]", "").split(",")).map(Prices::name).filter(name -> !name.isEmpty()).toList();
    }

    private static long count(ItemStack stack) {
        return count(Lore.of(stack));
    }

    /** From an item's description in a sack, or -1 when it is not in one. */
    static long count(List<String> lore) {
        for (String line : lore) {
            Matcher found = STORED.matcher(line.strip());
            if (found.lookingAt()) return Text.whole(found.group(1));
        }
        return -1;
    }

    /** Items whose name has every word of the query. */
    List<Storage.Found> search(String query) {
        return stored.entrySet().stream().filter(entry -> entry.getValue() > 0 && Text.hasWords(entry.getKey(), query)).map(entry -> new Storage.Found(entry.getKey(), (int) Math.min(Integer.MAX_VALUE, entry.getValue()), WHERE)).toList();
    }

    double worth() {
        return stored.entrySet().stream().mapToDouble(entry -> entry.getValue() * Math.max(0, Widget.PRICES.of(entry.getKey()))).sum();
    }

    Map<String, Long> all() {
        return stored;
    }

    long of(String item) {
        return stored.getOrDefault(item, 0L);
    }

    void tooltip(ItemStack stack, List<Component> lines) {
        Long count = stack.isEmpty() || !Eclipse.CONFIG.on("sacks", true) ? null : stored.get(Prices.name(stack));
        // In the sack itself it says so already.
        if (count != null && count > 0 && count(stack) < 0) lines.add(Component.literal("%,d in your sacks".formatted(count)).withStyle(ChatFormatting.DARK_AQUA));
    }

    /** What is worth the most first. */
    @Override
    public List<String> phrases() {
        return stored.entrySet().stream().filter(entry -> entry.getValue() > 0).sorted(Comparator.comparingDouble(entry -> -worth(entry.getKey(), entry.getValue()))).map(entry -> line(entry.getKey(), entry.getValue())).toList();
    }

    private static double worth(String item, long count) {
        return Math.max(0, Widget.PRICES.of(item)) * count;
    }

    private static String line(String item, long count) {
        double worth = worth(item, count);
        return "%,dx ".formatted(count) + item + (worth == 0 ? "" : ", " + DamageNumbers.compact(Math.round(worth)));
    }

    /** Only your sacks add to it. */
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
        stored.entrySet().removeIf(entry -> line(entry.getKey(), entry.getValue()).equals(line));
        save();
    }

    private void save() {
        Disk.write(file, GSON.toJson(stored));
        Disk.write(kindsFile, GSON.toJson(kinds));
    }

    private static <T> Map<String, T> load(Path file, TypeToken<TreeMap<String, T>> type) {
        try {
            if (Files.exists(file)) return parse(Files.readString(file), type);
        } catch (IOException | JsonParseException e) {
            Eclipse.LOG.error("Could not read the sacks, they fill again as you open them", e);
        }
        return new TreeMap<>();
    }

    static <T> Map<String, T> parse(String json, TypeToken<TreeMap<String, T>> type) {
        Map<String, T> stored = GSON.fromJson(json, type);
        if (stored == null || stored.containsValue(null)) throw new JsonParseException("incomplete sacks");
        return stored;
    }
}
