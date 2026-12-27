package dev.eclipse.live;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Remembers how much is in your sacks, from the last time you had them open. */
final class Sacks implements TextList {
    private static final Pattern STORED = Pattern.compile("Stored: ([\\d,]{1,18})\\s*/\\s*[\\d,.]+[kKmM]?");
    private static final int EVERY = 5;
    private static final Gson GSON = new Gson();

    // shortcut: one memory for all servers and accounts, split it when someone uses several
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("eclipse-sacks.json");
    private final Map<String, Long> stored = load();
    private AbstractContainerScreen<?> open;
    private boolean changed;
    private int ticks;

    void tick(Minecraft mc) {
        if (mc.screen != open) {
            if (changed) save();
            changed = false;
            open = mc.screen instanceof AbstractContainerScreen<?> screen ? screen : null;
        }
        if (open == null || ticks++ % EVERY != 0 || !Eclipse.CONFIG.on("sacks", true)) return;
        for (Slot slot : open.getMenu().slots) {
            long count = slot.container instanceof Inventory || !slot.hasItem() ? -1 : count(slot.getItem());
            if (count >= 0) Widget.TRACKERS.sack(slot.getItem().getHoverName().getString(), count, System.nanoTime() / 1_000_000);
            Long before = count < 0 ? null : stored.put(Prices.name(slot.getItem()), count);
            changed |= count >= 0 && (before == null || before != count);
        }
    }

    private static long count(ItemStack stack) {
        var lore = stack.get(DataComponents.LORE);
        return lore == null ? -1 : count(lore.lines().stream().map(line -> Text.plain(line.getString())).toList());
    }

    /** From an item's description in a sack, or -1 when it is not in one. */
    static long count(List<String> lore) {
        for (String line : lore) {
            Matcher found = STORED.matcher(line.strip());
            if (found.lookingAt()) return Long.parseLong(found.group(1).replace(",", ""));
        }
        return -1;
    }

    /** Items whose name has every word of the query. */
    List<Storage.Found> search(String query) {
        return stored.entrySet().stream().filter(entry -> entry.getValue() > 0 && Text.hasWords(entry.getKey(), query)).map(entry -> new Storage.Found(entry.getKey(), (int) Math.min(Integer.MAX_VALUE, entry.getValue()), "Sacks")).toList();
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
        try {
            Files.writeString(file, GSON.toJson(stored));
        } catch (IOException e) {
            Eclipse.LOG.error("Could not save the sacks", e);
        }
    }

    private Map<String, Long> load() {
        try {
            if (Files.exists(file)) return parse(Files.readString(file));
        } catch (IOException | JsonParseException e) {
            Eclipse.LOG.error("Could not read the sacks, they fill again as you open them", e);
        }
        return new TreeMap<>();
    }

    static Map<String, Long> parse(String json) {
        Map<String, Long> stored = GSON.fromJson(json, new TypeToken<TreeMap<String, Long>>() {});
        if (stored == null || stored.containsValue(null)) throw new JsonParseException("incomplete sacks");
        return stored;
    }
}
