package dev.eclipse.live;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Remembers which mob drops what, and how often, from the drop pages you open in /bestiary and /slayer. */
final class LearnedDrops {
    /** "Bestiary ➜ Crypt Ghoul Drops". */
    private static final Pattern PAGE = Pattern.compile("(?:Bestiary[^A-Za-z]+)?(.+) Drops");
    private static final Pattern CHANCE = Pattern.compile("Drop Chance:? *(\\S.{0,30})");
    private static final Pattern SHARE = Pattern.compile("([\\d,.]+) ?%|\\b1 ?(?:/|in) ?([\\d,]+)");
    private static final int EVERY = 5;
    private static final Gson GSON = new Gson();

    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("eclipse-drops.json");
    /** Item, then mob, then chance. */
    // shortcut: the tiers of a boss share one page name, so the chance is of the tier you looked at last
    private final Map<String, Map<String, String>> drops = load();
    private AbstractContainerScreen<?> open;
    private boolean changed;
    private int ticks;

    void tick(Minecraft mc) {
        if (mc.screen != open) {
            if (changed) save();
            changed = false;
            open = mc.screen instanceof AbstractContainerScreen<?> screen ? screen : null;
        }
        String mob = open == null || ticks++ % EVERY != 0 ? "" : mob(open.getTitle().getString());
        if (mob.isEmpty()) return;
        for (Slot slot : open.getMenu().slots) {
            var lore = slot.container instanceof Inventory || !slot.hasItem() ? null : slot.getItem().get(DataComponents.LORE);
            String chance = lore == null ? "" : chance(lore.lines().stream().map(line -> Text.plain(line.getString())).toList());
            if (!chance.isEmpty()) changed |= !chance.equals(drops.computeIfAbsent(Prices.name(slot.getItem()), item -> new TreeMap<>()).put(mob, chance));
        }
    }

    /** Whose drops a menu shows, or empty when it is another one. */
    static String mob(String title) {
        Matcher found = PAGE.matcher(Text.uncoloured(title).strip());
        return found.matches() ? found.group(1) : "";
    }

    static String chance(List<String> lore) {
        for (String line : lore) {
            Matcher found = CHANCE.matcher(line);
            if (found.find()) return found.group(1).strip();
        }
        return "";
    }

    /** "0.5%", "1/200" and "1 in 200" are all 0.005. Anything else is -1. */
    static double share(String chance) {
        Matcher found = SHARE.matcher(chance);
        if (!found.find()) return -1;
        double number = Text.amount(found.group(1) != null ? found.group(1) : found.group(2));
        return number <= 0 ? -1 : found.group(1) != null ? number / 100 : 1 / number;
    }

    /** Mobs and their chances, or an empty map. */
    Map<String, String> of(String item) {
        return drops.getOrDefault(item, Map.of());
    }

    private void save() {
        Disk.write(file, GSON.toJson(drops));
    }

    private Map<String, Map<String, String>> load() {
        try {
            if (Files.exists(file)) return parse(Files.readString(file));
        } catch (IOException | JsonParseException e) {
            Eclipse.LOG.error("Could not read the drops, they fill again as you open the bestiary", e);
        }
        return new HashMap<>();
    }

    static Map<String, Map<String, String>> parse(String json) {
        Map<String, Map<String, String>> read = GSON.fromJson(json, new TypeToken<HashMap<String, Map<String, String>>>() {});
        if (read == null || read.values().stream().anyMatch(mobs -> mobs == null || mobs.containsValue(null))) throw new JsonParseException("incomplete drops");
        return read;
    }
}
