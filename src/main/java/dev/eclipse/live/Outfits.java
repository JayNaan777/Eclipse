package dev.eclipse.live;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;

/** All your item looks and runes under a name, to change into with one click. */
final class Outfits implements TextList {
    private static final String KEY = "outfits";
    private final Looks looks;
    private final Map<String, Map<String, String>> saved;

    Outfits(Looks looks) {
        this.looks = looks;
        String json = Eclipse.CONFIG.get(KEY, "{}");
        Map<String, Map<String, String>> read = new TreeMap<>();
        try {
            read = Profiles.parse(json);
        } catch (JsonParseException e) {
            Eclipse.LOG.error("Could not read the saved outfits, kept them as outfits_broken", e);
            Eclipse.CONFIG.set("outfits_broken", json);
        }
        saved = read;
    }

    /** What you wear is kept too before you change, unless it is nothing or an outfit already. */
    static void keep(Map<String, Map<String, String>> saved, Map<String, String> worn) {
        if (saved.containsValue(worn) || worn.values().stream().allMatch(String::isEmpty)) return;
        String name = "Before";
        for (int i = 2; saved.containsKey(name); i++) name = "Before " + i;
        saved.put(name, worn);
    }

    private Map<String, String> worn() {
        return Map.of("looks", String.join("\n", looks.items.phrases()), "runes", String.join("\n", looks.runes.phrases()), "charms", String.join("\n", looks.charms.phrases()));
    }

    @Override
    public List<String> phrases() {
        return List.copyOf(saved.keySet());
    }

    /** A name that is taken gets replaced. */
    @Override
    public boolean add(String text) {
        String name = text.strip();
        if (name.isEmpty()) return false;
        saved.keySet().removeIf(name::equalsIgnoreCase);
        saved.put(name, worn());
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
        return "Wear";
    }

    @Override
    public boolean use(String name) {
        Map<String, String> outfit = saved.get(name);
        keep(saved, worn());
        save();
        looks.items.replace(outfit.getOrDefault("looks", "").lines().toList());
        looks.runes.replace(outfit.getOrDefault("runes", "").lines().toList());
        // Older ones have none saved, and leave yours.
        if (outfit.containsKey("charms")) looks.charms.replace(outfit.get("charms").lines().toList());
        // You see yourself there.
        Minecraft.getInstance().setScreen(new LookScreen(looks));
        return true;
    }

    private void save() {
        Eclipse.CONFIG.set(KEY, new Gson().toJson(saved));
        Settings.save();
    }

    static PhraseScreen screen(Looks looks) {
        return new PhraseScreen("Outfits", "Type a name to save the looks and runes you have now", new Outfits(looks));
    }
}
