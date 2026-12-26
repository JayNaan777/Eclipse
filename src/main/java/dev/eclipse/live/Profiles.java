package dev.eclipse.live;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.eclipse.Config;
import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;

/** Named sets of what is switched on, with its settings and the places of the tiles. Your own lists are the same in all of them. */
final class Profiles implements TextList {
    private static final String KEY = "profiles";
    private static final Gson GSON = new Gson();

    /** What belongs to a profile. Nothing else is saved in one, above all not the GitHub token. */
    private final Supplier<Set<String>> keys;
    private final Map<String, Map<String, String>> saved;

    Profiles(Supplier<Set<String>> keys) {
        this.keys = keys;
        String json = Eclipse.CONFIG.get(KEY, "{}");
        Map<String, Map<String, String>> read = new TreeMap<>();
        try {
            read = parse(json);
        } catch (JsonParseException e) {
            Eclipse.LOG.error("Could not read the saved profiles, kept them as profiles_broken", e);
            Eclipse.CONFIG.set("profiles_broken", json);
        }
        saved = read;
    }

    static Map<String, Map<String, String>> parse(String json) {
        TreeMap<String, Map<String, String>> read = GSON.fromJson(json, new TypeToken<TreeMap<String, Map<String, String>>>() {});
        if (read == null || read.values().stream().anyMatch(values -> values == null || values.containsValue(null))) throw new JsonParseException("incomplete profile");
        return read;
    }

    @Override
    public List<String> phrases() {
        return List.copyOf(saved.keySet());
    }

    /** Saves how everything is right now. A name that is taken gets replaced. */
    @Override
    public boolean add(String text) {
        String name = text.strip();
        if (name.isEmpty()) return false;
        saved.keySet().removeIf(name::equalsIgnoreCase);
        saved.put(name, pick(values(), keys.get()));
        save();
        return true;
    }

    @Override
    public void remove(String name) {
        saved.remove(name);
        save();
    }

    @Override
    public String action() {
        return "Use";
    }

    /** False when there is no such profile. */
    @Override
    public boolean use(String text) {
        String name = saved.keySet().stream().filter(text.strip()::equalsIgnoreCase).findFirst().orElse(null);
        if (name == null) return false;
        apply(values(), saved.get(name), keys.get());
        save();
        // To see what changed.
        Minecraft.getInstance().setScreen(null);
        return true;
    }

    /** How everything is right now, as a text to share. Tells how it went. */
    String copy(Minecraft mc) {
        mc.keyboardHandler.setClipboard(GSON.toJson(pick(values(), keys.get())));
        return "Your settings are on your clipboard. Your lists, commands and token are not part of it.";
    }

    /** Saves the settings on the clipboard as a profile, without using them yet. */
    String paste(Minecraft mc) {
        Map<String, String> settings = read(mc.keyboardHandler.getClipboard(), keys.get());
        if (settings.isEmpty()) return "There are no Eclipse settings on your clipboard.";
        String name = "Pasted";
        for (int i = 2; saved.containsKey(name); i++) name = "Pasted " + i;
        saved.put(name, settings);
        save();
        return "Saved as the profile " + name + ". Press Use to try it.";
    }

    /** Someone else wrote it, so only what belongs to a profile gets in. */
    static Map<String, String> read(String text, Set<String> keys) {
        try {
            Map<String, String> read = GSON.fromJson(text, new TypeToken<TreeMap<String, String>>() {});
            if (read == null) return Map.of();
            read.entrySet().removeIf(entry -> !keys.contains(entry.getKey()) || entry.getValue() == null || !entry.getValue().matches(".{0,60}"));
            return read;
        } catch (JsonParseException e) {
            return Map.of();
        }
    }

    static Map<String, String> pick(Properties values, Set<String> keys) {
        Map<String, String> picked = new TreeMap<>();
        for (String key : keys) if (values.getProperty(key) instanceof String value) picked.put(key, value);
        return picked;
    }

    /** What the profile does not have goes back to how it is without a setting. */
    static void apply(Properties values, Map<String, String> profile, Set<String> keys) {
        for (String key : keys) {
            if (profile.get(key) instanceof String value) values.setProperty(key, value);
            else values.remove(key);
        }
    }

    // Reflection, because the host has no way to remove a setting and is not updated live.
    private static Properties values() {
        return (Properties) ServerText.read(Config.class, "values", Eclipse.CONFIG);
    }

    private void save() {
        Eclipse.CONFIG.set(KEY, GSON.toJson(saved));
        Eclipse.CONFIG.save();
    }
}
