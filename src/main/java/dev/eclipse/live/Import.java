package dev.eclipse.live;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What the files of another mod have that Eclipse has a place for. Knows no mod by its version, only what such files look like, so most drop lists fit. */
final class Import {
    static final String HIDDEN = "Hidden chat message";
    static final String KEYS = "Command key";
    static final String SHORT = "Short command";
    static final String BUTTONS = "Inventory button";
    static final String REPLIES = "Own reply";
    static final String PRICES = "Own price";

    private static final Pattern HEADING = Pattern.compile("(.{0,40}?)\\W*\\b(?:kills?|bosses|opened|stars|fights)\\b\\W*([\\d,]{1,12})\\W*", Pattern.CASE_INSENSITIVE);
    private static final Pattern COUNT_FIRST = Pattern.compile("\\W*([\\d,]{1,12})\\s*x?\\s+(\\[?[A-Za-z].*)");
    private static final Pattern COUNT_LAST = Pattern.compile("\\W*(\\[?[A-Za-z].*?)[\\s:=,;(]+x?([\\d,]{1,12})x?\\W*");
    /** Orion has kills too, but Eclipse counts its stars. */
    private static final List<String> KILLS = List.of("stars", "kills", "bosses", "opened", "fights");
    /** Each boss of these can have a file of its own. Two files about any other kind counted the same. */
    private static final Set<Trackers.Kind> SEVERAL = Set.of(Trackers.Kind.DRAGONS, Trackers.Kind.WARDENS);
    private static final long MOST = 1_000_000_000_000L;
    private static final int DEEPEST = 12;

    /** The world is empty when the file does not say it. */
    record Spot(String place, String name, int x, int y, int z) {}

    final Map<Trackers.Kind, Trackers.Stats> totals = new EnumMap<>(Trackers.Kind.class);
    /** Those of the file it reads. */
    private final Map<Trackers.Kind, Trackers.Stats> inFile = new EnumMap<>(Trackers.Kind.class);
    /** Entries to add, by the list they belong to. */
    final Map<String, Set<String>> lists = new LinkedHashMap<>();
    final List<Spot> spots = new ArrayList<>();
    /** Settings to switch on, and what the menu calls them. */
    final Map<String, String> switches = new LinkedHashMap<>();
    /** What it saw but could not use. */
    final Set<String> skipped = new LinkedHashSet<>();

    boolean isEmpty() {
        return totals.isEmpty() && lists.isEmpty() && spots.isEmpty() && switches.isEmpty();
    }

    /** One file, or what is on the clipboard. The name helps to know the boss and can be empty. */
    void read(String file, String text) {
        inFile.clear();
        parse(file.replaceFirst("\\.\\w+$", ""), text);
        inFile.forEach((kind, stats) -> totals.computeIfAbsent(kind, key -> new Trackers.Stats()).take(stats, SEVERAL.contains(kind)));
    }

    private void parse(String name, String text) {
        if (text.stripLeading().startsWith("{") || text.stripLeading().startsWith("[")) {
            try {
                walk(name, JsonParser.parseString(text), 0);
                return;
            } catch (JsonParseException e) {
                // "[Lvl 1] Scatha x2" is no JSON either.
            }
        }
        if (text.lines().anyMatch(line -> line.matches("(?:kill|drop)\\t.*"))) tabs(text);
        else plain(name, text);
    }

    /** From another mod. Both can have counted the same drops, so the higher number counts. */
    void join(Import other) {
        other.totals.forEach((kind, stats) -> totals.computeIfAbsent(kind, key -> new Trackers.Stats()).take(stats, false));
        other.lists.forEach((list, entries) -> lists.computeIfAbsent(list, key -> new LinkedHashSet<>()).addAll(entries));
        spots.addAll(other.spots);
        switches.putAll(other.switches);
        skipped.addAll(other.skipped);
    }

    private void walk(String name, JsonElement element, int depth) {
        if (depth > DEEPEST) return;
        if (element instanceof JsonArray all) for (JsonElement each : all) walk(name, each, depth + 1);
        if (!(element instanceof JsonObject from)) return;
        if (from.has("chatFilters") || from.has("commandBinds") || from.has("aliases")) {
            settings(from);
        } else if (from.get("drops") instanceof JsonObject drops) {
            totals(name, from, drops);
        } else if (number(from, "stars") != null && kind(name) != null) {
            totals(name, from, new JsonObject());
        } else if (isDrops(from)) {
            totals(name, new JsonObject(), from);
        } else if (number(from, "x") != null && number(from, "y") != null && number(from, "z") != null) {
            String called = text(from, "name").isEmpty() ? text(ProfilePage.object(from, "options"), "name") : text(from, "name");
            spots.add(new Spot(place(text(from, "where")), called.isEmpty() ? "Waypoint" : called, number(from, "x").intValue(), number(from, "y").intValue(), number(from, "z").intValue()));
        } else {
            // The same kills once more, by tier or only for one evening.
            from.asMap().forEach((key, value) -> {
                if (!key.toLowerCase(Locale.ROOT).matches("tiers|.*session.*")) walk(key.matches("(?i)totals?|all_?time|\\d+") ? name : key, value, depth + 1);
            });
        }
    }

    /** Whether it is a list of items with numbers, most of which some boss drops. */
    private static boolean isDrops(JsonObject from) {
        if (from.isEmpty() || !from.keySet().stream().allMatch(key -> amount(from.get(key)) != null)) return false;
        return from.keySet().stream().filter(key -> Arrays.stream(Trackers.Kind.values()).anyMatch(kind -> drops(kind, item(key)))).count() * 2 >= from.size();
    }

    private void totals(String name, JsonObject about, JsonObject drops) {
        JsonObject counts = ProfilePage.object(about, "counts");
        Trackers.Stats stats = new Trackers.Stats();
        drops.asMap().forEach((item, count) -> count(stats, item, amount(count)));
        String counted = KILLS.stream().filter(key -> number(about, key) != null || number(counts, key) != null).findFirst().orElse("");
        stats.kills = (int) Math.min(Integer.MAX_VALUE, whole(about, counts, counted));
        stats.fees = whole(about, counts, "fees");
        stats.active = whole(about, counts, "activeMs");
        cost(stats, "summoning eye", whole(about, counts, "eyes"));
        cost(stats, "golden eye", whole(about, counts, "goldenEyes"));
        cost(stats, "goop", whole(about, counts, "goop"));
        Trackers.Kind kind = kind(name);
        if (kind == null) kind = switch (counted) {
            case "opened" -> Trackers.Kind.CACHES;
            case "stars" -> Trackers.Kind.ORION;
            case "fights" -> Trackers.Kind.DISTURBED;
            default -> null;
        };
        // How many Zealots ago the last special one was, which always drops an eye.
        if (kind == Trackers.Kind.ZEALOTS && number(counts, "since") != null) stats.dropped.put("summoning eye", (int) Math.max(0, stats.kills - whole(about, counts, "since")));
        take(kind, name, stats);
    }

    /** Lines such as "drop, boss, item, 3" with tabs between them. */
    private void tabs(String text) {
        Map<String, Trackers.Stats> bosses = new LinkedHashMap<>();
        text.lines().map(line -> line.split("\t")).filter(parts -> parts.length > 2 && !parts[0].startsWith("#")).forEach(parts -> {
            Trackers.Stats stats = bosses.computeIfAbsent(parts[1], key -> new Trackers.Stats());
            Long last = whole(parts[parts.length - 1]);
            if (last == null) return;
            switch (parts[0]) {
                case "kill" -> stats.kills += (int) Math.min(Integer.MAX_VALUE - stats.kills, last);
                case "drop" -> count(stats, parts[2], last.doubleValue());
                case "cost" -> stats.fees += last;
                case "time" -> stats.active += last;
                default -> {}
            }
        });
        bosses.forEach((boss, stats) -> take(kind(boss), boss, stats));
    }

    /** A list somebody typed or copied: "Null Ovoid x3" or "3x Null Ovoid", under lines such as "Voidgloom kills: 214". */
    private void plain(String name, String text) {
        String boss = name;
        Trackers.Stats stats = new Trackers.Stats();
        for (String raw : text.lines().toList()) {
            String line = Text.uncoloured(raw).strip();
            Matcher heading = HEADING.matcher(line);
            if (heading.matches() || kind(line) != null && !line.matches(".*\\d.*")) {
                String called = heading.matches() ? heading.group(1) : line;
                if (!stats.isEmpty() && kind(called) != null) {
                    take(kind(boss), boss, stats);
                    stats = new Trackers.Stats();
                }
                if (kind(called) != null) boss = called;
                if (heading.matches()) stats.kills = (int) Math.min(Integer.MAX_VALUE, whole(heading.group(2)));
                continue;
            }
            Matcher first = COUNT_FIRST.matcher(line);
            Matcher last = COUNT_LAST.matcher(line);
            if (last.matches()) count(stats, last.group(1), whole(last.group(2)).doubleValue());
            else if (first.matches()) count(stats, first.group(2), whole(first.group(1)).doubleValue());
        }
        // Any text has a number somewhere. It is a drop list when a boss drops something of it.
        Trackers.Stats found = stats;
        if (kind(boss) != null || guess(found) != null) take(kind(boss), boss, found);
    }

    private void take(Trackers.Kind known, String name, Trackers.Stats stats) {
        if (stats.isEmpty()) return;
        Trackers.Kind kind = known == null ? guess(stats) : known;
        if (kind == null) {
            skipped.add("Drops of " + (name.isBlank() ? "an unknown boss" : name));
            return;
        }
        if (kind == Trackers.Kind.CACHES) cost(stats, "crypt cache", stats.kills);
        // Wardens and Protectors are one tracker.
        inFile.computeIfAbsent(kind, key -> new Trackers.Stats()).take(stats, true);
    }

    static Trackers.Kind kind(String boss) {
        String name = boss.toLowerCase(Locale.ROOT);
        // The Protector Dragon comes before the Protector, and Revenants before their Crypt Caches.
        if (name.matches(".*(?:revenant|zombie|horror).*")) return Trackers.Kind.REVENANT;
        if (name.matches(".*(?:voidgloom|enderman|seraph).*")) return Trackers.Kind.VOIDGLOOM;
        if (name.matches(".*(?:voidbound|riftborn|enderling).*")) return Trackers.Kind.VOIDBOUND;
        if (name.contains("dragon")) return Trackers.Kind.DRAGONS;
        if (name.matches(".*(?:warden|protector).*")) return Trackers.Kind.WARDENS;
        if (name.contains("disturbed")) return Trackers.Kind.DISTURBED;
        if (name.contains("cache")) return Trackers.Kind.CACHES;
        if (name.matches(".*(?:orion|starfall).*")) return Trackers.Kind.ORION;
        return name.contains("zealot") ? Trackers.Kind.ZEALOTS : null;
    }

    /** The one that drops the most of it, or null. */
    private static Trackers.Kind guess(Trackers.Stats stats) {
        Trackers.Kind most = Arrays.stream(Trackers.Kind.values()).max(Comparator.comparingLong(kind -> fitting(kind, stats))).orElseThrow();
        return fitting(most, stats) == 0 ? null : most;
    }

    private static long fitting(Trackers.Kind kind, Trackers.Stats stats) {
        return stats.drops.keySet().stream().filter(item -> drops(kind, item)).count();
    }

    private static boolean drops(Trackers.Kind kind, String item) {
        return kind.drops(item) || kind.drops(Trackers.species(item));
    }

    /** "[Lvl 1] Scatha (Legendary)" is a legendary scatha to one mod and a scatha to the next. */
    private static String item(String name) {
        return Trackers.item(name.strip().replaceFirst(" \\([A-Za-z ]+\\)$", ""));
    }

    private static void count(Trackers.Stats stats, String name, Double count) {
        // "SLAYER QUEST STARTED!" and "» Slay 13,750 Combat XP worth of Zombies." are lines of the chat that Zenith took for drops.
        if (name.strip().matches("».*|.*[!.]")) return;
        String item = item(name);
        if (count != null && count >= 1 && !item.isEmpty() && item.length() < 60) stats.drops.merge(item, (long) Math.min(MOST, count), Long::sum);
    }

    private static void cost(Trackers.Stats stats, String item, long count) {
        if (count > 0) stats.costs.merge(item, count, Long::sum);
    }

    /** The lists and switches of a whole mod. Only what somebody typed in, or switched on although it starts off. */
    private void settings(JsonObject from) {
        for (JsonElement phrase : array(from, "chatFilters")) if (phrase instanceof JsonPrimitive plain) entry(HIDDEN, plain.getAsString());
        for (JsonObject bind : objects(from, "commandBinds")) {
            String key = key(bind);
            String command = text(bind, "command");
            if (key.isEmpty() || command.isEmpty()) continue;
            if (command.startsWith("/")) entry(KEYS, key + " " + command);
            else skipped.add("Key that says " + command);
        }
        for (JsonObject alias : objects(from, "aliases")) pair(SHORT, text(alias, "from").replaceFirst("^/", ""), slash(text(alias, "to")).substring(1));
        for (JsonObject own : objects(from, "customCommands")) pair(REPLIES, text(own, "name"), text(own, "reply"));
        ProfilePage.object(from, "inventoryButtons").asMap().values().forEach(each -> {
            if (each instanceof JsonObject button) pair(BUTTONS, text(button, "name"), slash(text(button, "command")));
        });
        ProfilePage.object(from, "dropPrices").asMap().forEach((item, price) -> {
            if (price instanceof JsonPrimitive plain) pair(PRICES, item, plain.getAsString());
        });
        for (JsonObject spot : objects(from, "savedWaypoints")) walk("", spot, 1);
        if (!array(from, "petBinds").isEmpty()) skipped.add("Pet keys, which know only the slot of a pet and not its name");
        if (text(from, "fullbright").equals("true")) switches.put("fullbright", "Fullbright");
        if (text(from, "offhandBlock").equals("true")) switches.put("offhand_guard", "Offhand guard");
        if (text(from, "damageNumbers").equals("true")) switches.put("damage_numbers", "Damage numbers");
    }

    private static String slash(String command) {
        return command.startsWith("/") ? command : "/" + command;
    }

    /** The name of a key that a file has as its number, or nothing. */
    private static String key(JsonObject bind) {
        Double code = number(bind, "key");
        if (code == null || code < 32 || code > 400) return "";
        String name = InputConstants.Type.KEYSYM.getOrCreate(code.intValue()).getName();
        return name.startsWith("key.keyboard.") && name.substring(13).matches("[\\w.]+") ? name.substring(13) : "";
    }

    /** The two sides are kept with a > between them, so neither can have one. */
    private void pair(String list, String left, String right) {
        if (left.isBlank() || right.isBlank() || right.equals("/") || (left + right).contains(">")) return;
        entry(list, left + " > " + right);
    }

    /** A line of its own is an entry of its own. */
    private void entry(String list, String text) {
        String line = text.replaceAll("\\R", " ").strip();
        if (!line.isEmpty() && line.length() <= 200) lists.computeIfAbsent(list, key -> new LinkedHashSet<>()).add(line);
    }

    /** "dragsim.co|ResourceKey[minecraft:dimension / minecraft:overworld]" as Eclipse writes it. */
    private static String place(String where) {
        Matcher known = Pattern.compile("([^|]+)\\|(?:ResourceKey\\[.* / )?([\\w.-]+:[\\w./-]+)]?").matcher(where);
        return known.matches() ? known.group(1) + "|" + known.group(2) : "";
    }

    private static long whole(JsonObject about, JsonObject counts, String key) {
        Double found = number(about, key) == null ? number(counts, key) : number(about, key);
        return found == null ? 0 : (long) Math.clamp(found, 0, MOST);
    }

    private static Long whole(String text) {
        String digits = text.strip().replace(",", "");
        return digits.matches("\\d{1,12}") ? Long.valueOf(digits) : null;
    }

    /** A number, or an object that has it. */
    private static Double amount(JsonElement value) {
        if (!(value instanceof JsonObject more)) return number(value);
        return number(more, "count") == null ? number(more, "amount") : number(more, "count");
    }

    private static Double number(JsonObject from, String key) {
        return number(from.get(key));
    }

    private static Double number(JsonElement value) {
        return value instanceof JsonPrimitive plain && plain.isNumber() ? Double.valueOf(plain.getAsDouble()) : null;
    }

    private static String text(JsonObject from, String key) {
        return from.get(key) instanceof JsonPrimitive plain ? plain.getAsString().strip() : "";
    }

    private static JsonArray array(JsonObject from, String key) {
        return from.get(key) instanceof JsonArray all ? all : new JsonArray();
    }

    private static List<JsonObject> objects(JsonObject from, String key) {
        List<JsonObject> found = new ArrayList<>();
        for (JsonElement each : array(from, key)) if (each instanceof JsonObject one) found.add(one);
        return found;
    }
}
