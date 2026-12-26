package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** What each kind of boss brought you: the items you picked up shortly after killing it. */
final class BossProfit implements TextList {
    record Total(int kills, double worth) {}

    private static final String KEY = "boss_profit";
    // shortcut: whatever you pick up in this time counts for the boss, shorten it if other loot gets mixed in
    private static final long LOOTING = 20_000;
    private static final Pattern LINE = Pattern.compile("(\\d{1,9}) (-?\\d{1,18}) (.+)");
    private static final Pattern PLACED = Pattern.compile("\\W*You placed an? (\\w+ Eye)\\b.*");
    /** "GOLDEN DRAGON DOWN!", "THE WARDEN DOWN!" and "THE DISTURBED DROPPED". */
    private static final Pattern DOWN = Pattern.compile("\\W*(?:THE )?(?:([A-Z][A-Z ]*) (?:DOWN!|DROPPED\\b)|(?:The )?(Endstone Protector|Warden) has been defeated)");
    /** A kill can show in chat and in the boss bar. */
    private static final long SAME = 10_000;

    /** The price of one item, or less than 0 when unknown. */
    private final ToDoubleFunction<String> price;
    private final Map<String, Total> totals;
    private String boss = "";
    private long killed;
    private double spent;
    /** Whether the last kill was a common mob, which must not get in the way of a boss. */
    private boolean common;

    BossProfit(ToDoubleFunction<String> price, String saved) {
        this.price = price;
        totals = load(saved);
    }

    /** What you put into the altar is paid by the dragon that comes. */
    void placed(String line) {
        Matcher eye = PLACED.matcher(line);
        if (eye.matches()) spent += Math.max(0, price.applyAsDouble(eye.group(1)));
    }

    void killed(String name, long now) {
        if (!boss.isEmpty() && !common && now - killed < SAME) return;
        boss = name;
        killed = now;
        common = false;
        boolean paid = name.endsWith("Dragon");
        totals.merge(name, new Total(1, paid ? -spent : 0), BossProfit::plus);
        if (paid) spent = 0;
        save();
    }

    /** Mobs you kill many of. What a boss drops still counts for the boss. */
    void killedCommon(String name, int kills, long now) {
        if (common || boss.isEmpty() || now - killed > LOOTING) {
            boss = name;
            killed = now;
            common = true;
        }
        // You could have sold the cache instead.
        double cost = name.equals("Crypt Cache") ? Math.max(0, price.applyAsDouble("crypt cache")) : 0;
        totals.merge(name, new Total(kills, -cost * kills), BossProfit::plus);
        save();
    }

    void gained(String item, int count, long now) {
        double each = price.applyAsDouble(item);
        // The boss may have been removed from the list since.
        if (each <= 0 || now - killed > LOOTING || !totals.containsKey(boss)) return;
        totals.merge(boss, new Total(0, each * count), BossProfit::plus);
        save();
    }

    private static Total plus(Total a, Total b) {
        return new Total(a.kills + b.kills, a.worth + b.worth);
    }

    /** The boss a server message says is dead, or an empty text. */
    static String defeated(String line) {
        Matcher found = DOWN.matcher(line);
        if (!found.lookingAt()) return "";
        String name = found.group(1) == null ? found.group(2) : found.group(1);
        return Pattern.compile("\\B[A-Z]").matcher(name).replaceAll(letter -> letter.group().toLowerCase(Locale.ROOT));
    }

    /** The heading above what a cache had in it. */
    static boolean isCache(String line) {
        return line.strip().matches("(?:Crypt Cache|Porier's Present)(?: \\(x\\d+\\))?");
    }

    /** The one that brought the most first. */
    @Override
    public List<String> phrases() {
        return totals.entrySet().stream().sorted(Comparator.comparingDouble(entry -> -entry.getValue().worth)).map(entry -> line(entry.getKey(), entry.getValue())).toList();
    }

    private static String line(String name, Total total) {
        return total.kills + "x " + name + ", " + coins(total.worth / total.kills) + " each, " + coins(total.worth);
    }

    private static String coins(double worth) {
        return (worth < 0 ? "-" : "") + DamageNumbers.compact(Math.abs(Math.round(worth)));
    }

    /** Only kills add bosses. */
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
        totals.entrySet().removeIf(entry -> line(entry.getKey(), entry.getValue()).equals(line));
        save();
    }

    private void save() {
        Eclipse.CONFIG.set(KEY, write());
        Eclipse.CONFIG.save();
    }

    String write() {
        return totals.entrySet().stream().map(entry -> entry.getValue().kills + " " + Math.round(entry.getValue().worth) + " " + entry.getKey()).collect(Collectors.joining("\n"));
    }

    /** One boss per line. Lines someone broke by hand are left out. */
    static Map<String, Total> load(String saved) {
        Map<String, Total> totals = new TreeMap<>();
        saved.lines().map(LINE::matcher).filter(Matcher::matches).filter(line -> Integer.parseInt(line.group(1)) > 0)
            .forEach(line -> totals.put(line.group(3), new Total(Integer.parseInt(line.group(1)), Long.parseLong(line.group(2)))));
        return totals;
    }
}
