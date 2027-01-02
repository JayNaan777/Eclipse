package dev.eclipse.live;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.eclipse.Config;
import dev.eclipse.Eclipse;
import dev.eclipse.live.Executables.Rule;
import dev.eclipse.live.Executables.When;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;

/** Named sets of what is switched on, with its settings and the places of the tiles. Your own lists are the same in all of them. */
final class Profiles implements TextList {
    private static final String KEY = "profiles";
    private static final Gson GSON = new Gson();
    /** The profile for areas without one of their own. */
    static final String ELSEWHERE = "Everywhere else";
    /** What the area asked for last, and what is in use, which you can change by hand. */
    private static final String ASKED = "profiles.asked";
    static final String USED = "profiles.used";
    /** Ticks an area has to stay the same, because the sidebar is empty or old for a moment after a warp. */
    private static final int SETTLED = 40;
    /** What you do yourself is never wrong for that long. */
    private static final int SOON = 10;
    /** How many seconds it is still mining after the last block. */
    static final String STAY = "profiles.stay";

    /** What belongs to a profile. Nothing else is saved in one, above all not the GitHub token. */
    private final Supplier<Set<String>> keys;
    private final Map<String, Map<String, String>> saved;
    /** Which one to use in which area. */
    final Swaps areas = new Swaps(new PhraseList("profiles.areas"), (area, profile) -> true);
    /** Which one to use while something is true, the first one before the others. */
    final PhraseList rules = new PhraseList("profiles.rules");
    private List<String> read = List.of();
    private List<Rule> parsed = List.of();
    private String mined = " ";
    private long minedAt;
    private String next = "";
    private int settled;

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
        read.values().forEach(SlayerLine::move);
        read.values().forEach(Trackers::split);
        read.values().forEach(TileLook::move);
        saved = read;
    }

    static Map<String, Map<String, String>> parse(String json) {
        TreeMap<String, Map<String, String>> read = GSON.fromJson(json, new TypeToken<TreeMap<String, Map<String, String>>>() {});
        if (read == null || read.values().stream().anyMatch(values -> values == null || values.containsValue(null))) throw new JsonParseException("incomplete profile");
        return read;
    }

    /** The profile for an area, by the words that say the most about it. */
    static String wanted(String area, Map<String, String> areas) {
        String fits = Looks.fits(area, areas.keySet());
        return fits == null ? ELSEWHERE : areas.get(fits);
    }

    /** Changes to the profile of the area you are in. How everything was is saved in the one before it, so nothing you changed is lost. */
    void tick(Minecraft mc) {
        String area = Widget.INFO.area();
        // Not while you are changing settings.
        if (areas.pairs().isEmpty() && rules.phrases().isEmpty() || mc.player == null || mc.level == null || mc.screen != null) return;
        if (read != rules.phrases()) {
            read = rules.phrases();
            parsed = read.stream().map(Rule::parse).filter(Objects::nonNull).toList();
        }
        long now = System.nanoTime() / 1_000_000;
        String mining = Executables.now(When.MINE, mc);
        if (!mining.isBlank()) {
            mined = mining;
            minedAt = now;
        } else if (now - minedAt > Settings.number(STAY, 30) * 1000) {
            mined = " ";
        }
        String ruled = ruled(parsed, when -> when == When.MINE ? mined : Executables.now(when, mc));
        // Between two servers, nobody knows where you are.
        if (ruled == null && area.isEmpty() && !areas.pairs().isEmpty()) return;
        String wanted = ruled == null ? wanted(area, areas.pairs()) : ruled;
        settled = wanted.equals(next) ? settled + 1 : 0;
        next = wanted;
        if (settled != (ruled == null ? SETTLED : SOON) || wanted.equalsIgnoreCase(Eclipse.CONFIG.get(ASKED, ELSEWHERE))) return;
        String name = named(wanted);
        if (name == null) {
            PriceCheck.say(mc, wanted.equals(ELSEWHERE) ? "Your settings stay as they are, because there is no profile " + ELSEWHERE + "." : "There is no profile called " + wanted + ".");
            // Said once.
            if (wanted.equals(ELSEWHERE)) Eclipse.CONFIG.set(ASKED, ELSEWHERE);
            settled = SETTLED + 1;
            return;
        }
        String used = Eclipse.CONFIG.get(USED, ELSEWHERE);
        change(values(), saved, used, name, keys.get());
        Eclipse.CONFIG.set(ASKED, wanted);
        Eclipse.CONFIG.set(USED, name);
        save();
        PriceCheck.say(mc, "Using your settings " + name + ".");
    }

    /** The profile of the first rule that is true, or null. */
    static String ruled(List<Rule> rules, Function<When, String> now) {
        return rules.stream().filter(rule -> rule.fits(now.apply(rule.when()))).map(Rule::command).findFirst().orElse(null);
    }

    static void change(Properties values, Map<String, Map<String, String>> saved, String from, String to, Set<String> keys) {
        Map<String, String> now = pick(values, keys);
        saved.put(from, now);
        // Someone can have used a profile by hand before the first change.
        saved.putIfAbsent(ELSEWHERE, now);
        apply(values, saved.get(to), keys);
    }

    private String named(String name) {
        return saved.keySet().stream().filter(name.strip()::equalsIgnoreCase).findFirst().orElse(null);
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
        String name = named(text);
        if (name == null) return false;
        apply(values(), saved.get(name), keys.get());
        Eclipse.CONFIG.set(USED, name);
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
    static Properties values() {
        return (Properties) ServerText.read(Config.class, "values", Eclipse.CONFIG);
    }

    private void save() {
        Eclipse.CONFIG.set(KEY, GSON.toJson(saved));
        Settings.save();
    }
}
