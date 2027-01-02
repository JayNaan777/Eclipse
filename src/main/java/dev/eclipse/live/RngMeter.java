package dev.eclipse.live;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.eclipse.Eclipse;
import dev.eclipse.live.RngTargets.Activity;
import dev.eclipse.live.RngTargets.Target;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** What to set the RNG meter on, so that it earns you the most coins. */
final class RngMeter {
    /** Coins for one after the market's fee, where that is, and whether enough of them sell to trust it. */
    record Worth(double coins, String where, boolean sure) {}

    /** Coins it brings you for each boss, more than without a meter, and its chance without one. How many bosses the next one takes with what is on the meter, and how many each one after it. */
    record Pick(Target target, Worth worth, double coins, double chance, double next, double kills) {
        double kills(double count) {
            return next + (count - 1) * kills;
        }

        double value() {
            return worth.coins * target.amount();
        }

        /** Its chance for a boss with this many on the meter before it. */
        double chance(double filled) {
            return filled >= target.required() - 1 ? 1 : Math.min(1, chance * (target.capped() ? 1 : 1.1 + 0.15 * filled / target.required()));
        }
    }

    /** What to have on the meter now, and from how much on it another one is better, which is null when there is none. Sure is when the next boss gives it. The coins are for each boss when you always do that. */
    record Plan(Pick now, Pick then, long at, boolean sure, double coins) {}

    /** One item while the meter fills, and one to get from the full meter. The coins and bosses are what that brings and takes on average. */
    private record Round(Pick fill, Pick claim, double coins, double bosses) {}

    /** All about one meter, for a second, because the screens ask in every frame. */
    private record Table(int tier, long filled, long at, List<Pick> ranked, Plan plan) {}

    private record Asked(List<Double> sold, long at) {}

    static final List<String> WAYS = List.of("The best way", "Shop", "Bazaar, sell now", "Bazaar, sell offer", "Auctions");
    private static final String WAY = "rng_meter.sell";
    /** The last Pet Luck that was read, because it is not always on the screen. */
    private static final String LUCK = "rng_meter.pet_luck";
    /** Everyone has this much. */
    private static final int BASE_LUCK = 20;
    /** Pet Luck counts this many times as much as Magic Find, but only for pets. */
    private static final int LUCK_TIMES = 5;
    /** With fewer sales, one odd one would be the price. */
    private static final int SALES = 3;
    private static final int LATEST = 10;
    /** Asking for more than this many times what is offered is a joke, not a price. */
    private static final int JOKE = 4;
    /** A new one has to earn this much more of what a round earns, so that two alike do not take turns. */
    private static final double BETTER = 0.1;
    private static final long KEEP = 3_600_000;
    /** Between two questions to DragSim's site. */
    private static final long PAUSE = 1500;
    /** After the list of everything was last looked at. */
    private static final long LOOKED = 5000;
    private static final int MOST = 3;
    /** The site can still have the old meter for this long after it started over. */
    private static final long OLD = 60_000;
    private static final Pattern EMPTIED = Pattern.compile("\\W*RNG METER\\W+(?:Guaranteed (.+?) from the .+|(.+?) dropped on its own, the meter starts over.*)");
    /** How long what is on your meters stays true enough. */
    private static final long FILLED = 180_000;
    /** For someone who asks right now. */
    private static final long JUST = 20_000;
    /** Above the hotbar, like Widget.FIND. */
    private static final Pattern LUCK_BAR = Pattern.compile("([\\d,.]+)\\s*♣?\\s*Pet Luck");
    /** A whole line. One of armor says "+10 Pet Luck" or "Pet Luck: +10", which is not all you have. */
    private static final Pattern LUCK_LINE = Pattern.compile("[^\\w+]*(?:Pet Luck[^\\w+]*([\\d,.]+)|([\\d,.]+)[^\\w+]*Pet Luck)[^\\w+]*");
    private static final Pattern ASKED = Pattern.compile("(?:([\\d,.]+[kmb]?)x? )?(.+?)(?: x?([\\d,.]+[kmb]?))?(?: (?:at )?([\\d,.]+) ?(?:/|per |an ) ?h(?:our)?)?");

    /** What sold in the last month, by id, for what the latest sales do not show. */
    private final Map<String, Asked> history = new ConcurrentHashMap<>();
    private final Map<String, Target> told = new HashMap<>();
    /** What is on each of your meters, by the site's id. */
    private Map<String, Long> filled = Map.of();
    private long filledAt = -FILLED;
    private CompletableFuture<Void> loading;
    private long emptied = -OLD;
    /** Bosses the profit tracker had counted a second ago, or -1. */
    private int counted = -1;
    private final Map<String, Table> tables = new HashMap<>();
    private Activity current;
    /** The one whose menu is open, or null. */
    private Activity listed;
    private int tier;
    private double magicFind;
    private long nextAsk;
    private long looked = -LOOKED;
    private int ticks;
    private String text = "";
    /** Prices of the auction house, once for each answer of the market. */
    private Market.Data read;
    private Map<String, List<Double>> asked = Map.of();
    private Map<String, List<Double>> sold = Map.of();

    void tick(Minecraft mc, long now) {
        if (ticks == 0) RngTargets.LEARNED.forEach(activity -> RngTargets.set(activity, RngTargets.load(Eclipse.CONFIG.get(saved(activity), ""))));
        if (ticks++ % 20 != 0 || mc.player == null) return;
        Matcher found = Widget.FIND.matcher(SkillXp.actionBar(mc));
        if (found.find()) magicFind = Math.max(0, Text.amount(found.group(1)));
        learn(mc);
        String boss = SlayerTimer.name(Widget.INFO.sidebar());
        if (!boss.isEmpty()) {
            Activity before = current;
            current = RngTargets.slayer(boss);
            tier = RngTargets.tier(boss);
            if (!Objects.equals(before, current)) counted = -1;
        }
        countBosses();
        boolean on = Eclipse.CONFIG.on("rng_meter", true);
        text = "";
        if (current != null && (on || Widget.RNG.shown())) {
            boolean filling = fill(mc, now);
            boolean waiting = ask(current.targets(), now) || filling;
            Plan plan = table(current).plan;
            if (plan != null) text = plan.now.target.name() + ", +" + Market.coins(plan.coins) + " a " + current.unit() + full(plan.now.target, current);
            // Not from half of the prices.
            if (on && !boss.isEmpty() && !waiting && !Widget.MARKET.bazaar().isEmpty() && plan != null) tell(mc, boss, plan);
        }
        if (now - looked < LOOKED) fill(mc, now);
        if (now - looked < LOOKED) ask(RngTargets.ALL.stream().flatMap(activity -> activity.targets().stream()).toList(), now);
    }

    String text() {
        return text;
    }

    /** From the text above the hotbar like your Magic Find, the tab list, or the menu of /stats. */
    // shortcut: nobody has shown us where DragSim writes it, so it goes by the words Pet Luck. Narrow it down with a screenshot of /stats
    private static void learn(Minecraft mc) {
        Stream<String> lines = Widget.INFO.listed().stream();
        if (mc.screen instanceof AbstractContainerScreen<?> screen) lines = Stream.concat(lines, screen.getMenu().slots.stream().filter(slot -> slot.hasItem() && !(slot.container instanceof Inventory)).map(Slot::getItem)
            .flatMap(stack -> Stream.concat(Stream.of(stack.getHoverName()), stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().stream())).map(Component::getString));
        double luck = petLuck(SkillXp.actionBar(mc), lines);
        if (luck < 0 || luck == Settings.number(LUCK, -1)) return;
        Eclipse.CONFIG.set(LUCK, luck % 1 == 0 ? String.valueOf((long) luck) : String.valueOf(luck));
        Settings.save();
    }

    /** Or -1 when it is nowhere. */
    static double petLuck(String actionBar, Stream<String> lines) {
        Matcher bar = LUCK_BAR.matcher(actionBar);
        if (bar.find()) return Text.amount(bar.group(1));
        return lines.map(Text::plain).map(LUCK_LINE::matcher).filter(Matcher::matches).mapToDouble(line -> Text.amount(line.group(1) != null ? line.group(1) : line.group(2))).findFirst().orElse(-1);
    }

    /** Bosses since the site was asked fill the meter too. */
    private void countBosses() {
        Trackers.Kind kind = current == null ? null : kind(current);
        if (kind == null) return;
        int kills = Widget.TRACKERS.stats(kind, true).kills;
        if (counted >= 0 && kills > counted && !filled.isEmpty()) filled.merge(current.id(), (long) kills - counted, Long::sum);
        counted = kills;
    }

    /** The meter starts over when it gave you something, or when that dropped by itself. */
    void chat(String line, long now) {
        String item = emptiedBy(line);
        if (item.isEmpty() || current == null || filled.isEmpty()) return;
        if (current.targets().stream().noneMatch(target -> key(target.name()).equals(key(item)))) return;
        filled.put(current.id(), 0L);
        emptied = now;
        // The boss itself can be counted after its loot is told.
        counted = -1;
    }

    /** The item, or nothing for other messages. */
    static String emptiedBy(String line) {
        Matcher found = EMPTIED.matcher(Text.uncoloured(line));
        return !found.matches() ? "" : found.group(1) != null ? found.group(1) : found.group(2);
    }

    /** Whether the first answer is still on its way. */
    private boolean fill(Minecraft mc, long now) {
        if (now - filledAt > FILLED) load(mc, now);
        return loading != null && filled.isEmpty();
    }

    /** Asks DragSim's site what is on your meters, once at a time. */
    private CompletableFuture<Void> load(Minecraft mc, long now) {
        if (loading != null) return loading;
        if (!Market.isDragSim(mc)) return CompletableFuture.completedFuture(null);
        filledAt = now;
        CompletableFuture<Void> asked = Market.get("player/" + mc.getUser().getProfileId()).thenApply(RngMeter::filled).handleAsync((found, error) -> {
            loading = null;
            if (error == null) {
                if (current != null && System.nanoTime() / 1_000_000 - emptied < OLD) found.put(current.id(), filled.getOrDefault(current.id(), 0L));
                filled = found;
            }
            else Eclipse.LOG.warn("Could not read your RNG meters: {}", Market.why(error));
            return null;
        }, mc);
        // Without a connection it can be over already.
        loading = asked.isDone() ? null : asked;
        return asked;
    }

    static Map<String, Long> filled(String json) {
        Map<String, Long> all = new HashMap<>();
        JsonObject meters = ProfilePage.object(ProfilePage.object(JsonParser.parseString(json).getAsJsonObject(), "profile"), "rng_meters");
        for (String id : meters.keySet()) all.put(id, Math.round(Market.number(ProfilePage.object(meters, id), "kills")));
        return all;
    }

    /** What is on the meter of an activity, or 0 when that is not known. */
    private long filled(Activity activity) {
        return filled.getOrDefault(activity.id(), 0L);
    }

    /** " Your meter is at 277 of 5,000." */
    private String at(Target target, Activity activity) {
        return filled.containsKey(activity.id()) ? " Your meter is at %,d of %,d.".formatted(Math.min(filled(activity), target.required()), target.required()) : "";
    }

    /** ", 5% full". */
    private String full(Target target, Activity activity) {
        return filled.containsKey(activity.id()) ? ", " + Math.min(100, 100 * filled(activity) / target.required()) + "% full" : "";
    }

    private void tell(Minecraft mc, String boss, Plan plan) {
        Pick best = plan.now;
        Target before = told.put(key(current), best.target);
        if (best.target.equals(before)) return;
        PriceCheck.say(mc, (before == null ? "Best RNG meter for " + boss + ": " : "Change your RNG meter for " + boss + " to ") + best.target.name() + ", worth " + Market.coins(best.worth.coins) + " (" + best.worth.where + "). "
            + (plan.sure ? "Your meter is at %,d, so the next %s gives it for sure.".formatted(filled(current), current.unit())
                : (count() == 1 ? "One takes" : "%,d take".formatted(count())) + " about " + takes(best.kills(count()), current) + "." + at(best.target, current) + (plan.then == null ? "" : " Change it to " + plan.then.target.name() + " at %,d.".formatted(plan.at)))
            + " Set it with /rng." + (before != null ? "" : " Doing that earns you about " + Market.coins(plan.coins) + " more a " + current.unit() + "." + (Eclipse.CONFIG.get(LUCK, "").isEmpty() ? " Open /stats once, so it knows your Pet Luck too." : "")));
    }

    /** Whether some prices are still on their way. Asks for one at a time. */
    private boolean ask(List<Target> targets, long now) {
        if (!Market.isDragSim(Minecraft.getInstance())) return false;
        read();
        Target next = targets.stream().filter(target -> !Widget.MARKET.bazaar().containsKey(target.id()) && sold.getOrDefault(target.id(), List.of()).size() < LATEST)
            .filter(target -> !history.containsKey(target.id()) || now - history.get(target.id()).at > KEEP).findFirst().orElse(null);
        if (next == null) return false;
        if (now >= nextAsk) {
            nextAsk = now + PAUSE;
            // First, so a question without an answer is not asked again at once.
            List<Double> old = history.containsKey(next.id()) ? history.get(next.id()).sold : List.of();
            history.put(next.id(), new Asked(old, now));
            Market.get("market/item/" + next.id() + "?days=30").thenAccept(answer -> history.put(next.id(), new Asked(latest(Market.sold(answer)), now))).exceptionally(error -> {
                Eclipse.LOG.warn("Could not read what {} sells for: {}", next.id(), Market.why(error));
                return null;
            });
        }
        return true;
    }

    private void read() {
        if (read == Widget.MARKET.data()) return;
        read = Widget.MARKET.data();
        asked = prices(read.auctions());
        sold = prices(read.sales());
    }

    private static Map<String, List<Double>> prices(List<Market.Auction> auctions) {
        return auctions.stream().filter(RngMeter::isNew).collect(Collectors.groupingBy(Market.Auction::entry, Collectors.mapping(Market.Auction::each, Collectors.toList())));
    }

    static List<Double> latest(List<Market.Auction> sales) {
        return sales.stream().filter(RngMeter::isNew).sorted(Comparator.comparingLong(sale -> -sale.ends())).limit(LATEST).map(Market.Auction::each).toList();
    }

    /** As it drops, without upgrades and levels. */
    private static boolean isNew(Market.Auction auction) {
        return auction.bin() && (auction.plain() || auction.item().startsWith("[lvl 1]"));
    }

    private Worth worth(Target target) {
        read();
        String name = target.name().toLowerCase(Locale.ROOT);
        String own = Widget.PRICES.own.pairs().get(name);
        if (own != null && Text.amount(own) > 0) return new Worth(Text.amount(own), "your price", true);
        List<Double> sales = sold.getOrDefault(target.id(), List.of());
        // A few sales can be far from the usual price.
        if (sales.size() < LATEST && history.containsKey(target.id()) && history.get(target.id()).sold.size() >= sales.size()) sales = history.get(target.id()).sold;
        return worth(Eclipse.CONFIG.on("ironman", false) ? "Shop" : Eclipse.CONFIG.get(WAY, WAYS.getFirst()), Widget.PRICES.shop(name), Widget.MARKET.bazaar().get(target.id()), asked.getOrDefault(target.id(), List.of()), sales, Market.fee());
    }

    /** What you get for one the way you sell, or the best way when it is not sold like that. Null when nobody buys it. */
    static Worth worth(String way, double shop, Market.Best bazaar, List<Double> asked, List<Double> sold, double fee) {
        Map<String, Worth> all = new HashMap<>();
        if (shop > 0) all.put(WAYS.get(1), new Worth(shop, "shop", true));
        if (bazaar != null && bazaar.bid() > 0) {
            all.put(WAYS.get(2), new Worth(bazaar.bid() * (1 - fee), "insta sell", true));
            if (bazaar.ask() > 0 && bazaar.ask() <= JOKE * bazaar.bid()) all.put(WAYS.get(3), new Worth(bazaar.ask() * (1 - fee), "sell offer", true));
        }
        double usual = sold.isEmpty() ? Double.MAX_VALUE : sold.stream().sorted().toList().get((sold.size() - 1) / 2);
        double lowest = asked.stream().min(Comparator.naturalOrder()).orElse(Double.MAX_VALUE);
        if (Math.min(usual, lowest) < Double.MAX_VALUE) all.put(WAYS.get(4), new Worth(Math.min(usual, lowest) * (1 - fee), "auctions", sold.size() >= SALES || !sold.isEmpty() && !asked.isEmpty()));
        Worth wanted = all.get(way);
        if (wanted != null || way.equals(WAYS.get(1))) return wanted;
        return all.values().stream().max(Comparator.comparing(Worth::sure).thenComparing(Worth::coins)).orElse(null);
    }

    /** The chance of each boss without a meter, or 0 when that tier never drops it. */
    static double chance(Target target, int tier, double find) {
        int odds = target.odds().get(Math.min(tier, target.odds().size()) - 1);
        return odds == 0 ? 0 : Math.min(1, find / odds);
    }

    /** How many bosses one takes when it is picked, with this many on the meter. The chance is a tenth higher then, a quarter when the meter is nearly full, and a full meter gives it for sure. One that drops by itself starts it over. */
    static double wait(Target target, double chance, long filled) {
        if (filled >= target.required()) return 1;
        double left = target.required() - filled;
        // In at most 500 steps, because some take millions.
        int steps = (int) Math.min(left, 500);
        double each = left / steps;
        double waited = 0;
        double without = 1;
        for (int i = 0; i < steps; i++) {
            double miss = 1 - Math.min(1, chance * (target.capped() ? 1 : 1.1 + 0.15 * (filled + i * each) / target.required()));
            double after = Math.pow(miss, each);
            waited += without * (miss == 1 ? each : (1 - after) / (1 - miss));
            without *= after;
        }
        return waited;
    }

    /** What Magic Find does to a chance, and Pet Luck to that of a pet. Mining starts at twice, and dungeons have none of it. */
    static double find(Activity activity, Target target, double magicFind, double petLuck) {
        if (activity.unit().endsWith("run")) return 1;
        return (activity.unit().matches("block|node") ? 2 : 1) + (magicFind + (target.isPet() ? LUCK_TIMES * petLuck : 0)) / 100;
    }

    private double find(Activity activity, Target target) {
        return find(activity, target, magicFind, Settings.number(LUCK, BASE_LUCK));
    }

    /** How many you want of it, for the time that takes. */
    private static int count() {
        return (int) Math.max(1, Settings.number("rng_meter.count", 1));
    }

    /** "3,400 bosses, 28h 10m". */
    private static String takes(double kills, Activity activity) {
        return takes(kills, activity.unit(), hourly(activity));
    }

    static String takes(double kills, String unit, double hourly) {
        long all = Math.max(1, Math.round(kills));
        double hours = hourly <= 0 ? 0 : kills / hourly;
        return "%,d ".formatted(all) + (all == 1 ? unit : unit.equals("boss") ? "bosses" : unit + "s") + (hours == 0 ? "" : ", " + (hours < 100 ? SkillXp.time(hours) : "%,d hours".formatted(Math.round(hours))));
    }

    /** What the profit tracker counts it as, or null. A single kind of dragon has none, because you do not choose it. */
    private static Trackers.Kind kind(Activity activity) {
        String name = activity.name();
        return name.startsWith("Revenant") ? Trackers.Kind.REVENANT : name.endsWith("Seraph") ? Trackers.Kind.VOIDGLOOM : name.startsWith("Endermauler") || name.startsWith("Nihil") ? Trackers.Kind.VOIDBOUND : name.startsWith("Sven") || name.equals("Fenrir") ? Trackers.Kind.SVEN : name.equals("The Disturbed") ? Trackers.Kind.DISTURBED : null;
    }

    /** How many you do per hour, from the profit tracker, or 0 when it does not count them. */
    // shortcut: all tiers of a slayer count the same
    private static double hourly(Activity activity) {
        Trackers.Kind kind = kind(activity);
        if (kind == null) return 0;
        double now = hourly(Widget.TRACKERS.stats(kind, false));
        return now > 0 ? now : hourly(Widget.TRACKERS.stats(kind, true));
    }

    private static double hourly(Trackers.Stats stats) {
        return stats.kills < 3 || stats.active < 600_000 ? 0 : stats.kills * 3_600_000.0 / stats.active;
    }

    /** "5 judgement core" or "judgement core 5 at 60/h". Without a pace that is 0. */
    record Asking(double count, String name, double pace) {
        static Asking of(String text) {
            Matcher parts = ASKED.matcher(Text.clean(text));
            if (!parts.matches()) return new Asking(1, "", 0);
            String number = parts.group(1) != null ? parts.group(1) : parts.group(3);
            String name = parts.group(2);
            // Recombobulator 3000 is one item, and not 3000 of them.
            if (parts.group(3) != null && target(name + " " + parts.group(3)) != null) {
                name += " " + parts.group(3);
                number = parts.group(1);
            }
            return new Asking(number == null ? 1 : Math.max(1, Text.amount(number)), name.strip(), parts.group(4) == null ? 0 : Math.max(0, Text.amount(parts.group(4))));
        }
    }

    /** The one with all these words, the shortest because it is the closest. */
    private static Target target(String words) {
        return RngTargets.ALL.stream().flatMap(activity -> activity.targets().stream()).filter(target -> Text.hasWords(key(target.name()), key(words))).min(Comparator.comparingInt(target -> target.name().length())).orElse(null);
    }

    /** What to say to someone who asks how long that takes. */
    void estimate(Minecraft mc, String asked) {
        long now = System.nanoTime() / 1_000_000;
        (now - filledAt < JUST ? CompletableFuture.completedFuture(null) : load(mc, now)).thenRun(() -> estimate(asked).forEach(line -> PriceCheck.say(mc, line)));
    }

    List<String> estimate(String asked) {
        Asking wanted = Asking.of(asked);
        if (wanted.name.isEmpty()) return List.of("Type how many and what, such as /eclipse rng 5 judgement core. Your own pace goes at the end, such as at 60/h.");
        Target named = target(wanted.name);
        if (named == null) return List.of("The RNG meter has no " + wanted.name + ".");
        List<String> lines = new ArrayList<>();
        Stream.concat(Stream.ofNullable(current), RngTargets.ALL.stream().filter(activity -> !activity.equals(current))).forEach(activity -> activity.targets().stream().filter(target -> target.name().equals(named.name())).forEach(target -> {
            double chance = chance(target, tier(activity), find(activity, target));
            if (chance == 0 && !target.capped() || lines.size() == MOST) return;
            double hourly = wanted.pace > 0 ? wanted.pace : hourly(activity);
            lines.add("%,d ".formatted(Math.round(wanted.count)) + target.name() + " from " + activity.name() + ": about " + takes(wait(target, chance, filled(activity)) + (wanted.count - 1) * wait(target, chance, 0), activity.unit(), hourly) + " with the RNG meter on it" + (chance == 0 ? "" : ", " + takes(wanted.count / chance, activity.unit(), hourly) + " without")
                + (hourly > 0 ? "." + at(target, activity) : "." + at(target, activity) + " Add your pace for a time, such as at 60/h."));
        }));
        return lines.isEmpty() ? List.of("That tier never drops " + named.name() + ".") : lines;
    }

    private List<Pick> ranked(Activity activity, int tier) {
        return ranked(activity, tier, filled(activity), this::find, this::worth);
    }

    private Table table(Activity activity) {
        long now = System.nanoTime() / 1_000_000;
        Table before = tables.get(activity.id());
        if (before != null && now - before.at < 1000 && before.tier == tier(activity) && before.filled == filled(activity)) return before;
        List<Pick> ranked = ranked(activity, tier(activity));
        Table table = new Table(tier(activity), filled(activity), now, ranked, plan(ranked, filled(activity), told.get(key(activity))));
        tables.put(activity.id(), table);
        return table;
    }

    /**
     * The meter keeps what is on it when you pick something else, and only starts over when you get what is picked. So one item is best while it fills,
     * for its higher chance, and another as soon as a full meter gives that for sure. This tries every pair of them, and both can be the same.
     */
    // Before is what you were told to set, or null. It stays until another one is clearly better.
    // shortcut: a third item in between would earn a few percent more, but nobody wants to change it that often
    static Plan plan(List<Pick> ranked, long filled, Target before) {
        List<Pick> picks = ranked.stream().filter(pick -> pick.worth.sure).toList();
        List<Round> rounds = rounds(picks, 0);
        if (rounds.isEmpty()) return null;
        Round usual = rounds.stream().max(Comparator.comparingDouble(round -> round.coins / round.bosses)).orElseThrow();
        double each = usual.coins / usual.bosses;
        // What is on it now is spent only once, so a round that takes longer has to be worth that.
        ToDoubleFunction<Round> left = round -> round.coins - each * round.bosses;
        List<Round> now = rounds(picks, filled);
        Round best = now.stream().max(Comparator.comparingDouble(left)).orElseThrow();
        boolean sure = filled >= best.fill.target.required() - 1;
        Round same = now.stream().filter(round -> round.fill.target.equals(before)).max(Comparator.comparingDouble(left)).orElse(null);
        if (!sure && same != null && left.applyAsDouble(best) - left.applyAsDouble(same) < BETTER * usual.coins) best = same;
        boolean changes = !best.claim.equals(best.fill);
        return new Plan(best.fill, changes ? best.claim : null, changes ? best.claim.target.required() - 1L : 0, sure, each);
    }

    /** Every way to go on from what is on the meter until it starts over. */
    private static List<Round> rounds(List<Pick> picks, long filled) {
        List<Round> all = new ArrayList<>();
        for (Pick claim : picks) if (filled >= claim.target.required() - 1) all.add(new Round(claim, claim, (1 - claim.chance) * claim.value(), 1));
        List<Pick> later = picks.stream().filter(pick -> filled < pick.target.required() - 1).sorted(Comparator.comparingInt(pick -> pick.target.required())).toList();
        for (Pick fill : later) {
            double coins = 0;
            double bosses = 0;
            double without = 1;
            double at = filled;
            for (Pick claim : later) {
                // Its own full meter gives it, so it never gets further.
                if (claim.target.required() > fill.target.required()) break;
                double end = claim.target.required() - 1;
                // In at most 100 steps, because some take millions.
                double step = Math.max(1, (end - at) / 100);
                while (end - at > 0.5) {
                    double chance = fill.chance(at + (step - 1) / 2);
                    double after = Math.pow(1 - chance, step);
                    double tries = without * (chance == 0 ? step : (1 - after) / chance);
                    coins += tries * (chance - fill.chance) * fill.value();
                    bosses += tries;
                    without *= after;
                    at += step;
                    step = Math.min(step, Math.max(1, end - at));
                }
                all.add(new Round(fill, claim, coins + without * (1 - claim.chance) * claim.value(), bosses + without));
            }
        }
        return all;
    }

    /** The best first. */
    static List<Pick> ranked(Activity activity, int tier, long filled, ToDoubleBiFunction<Activity, Target> find, Function<Target, Worth> worth) {
        return activity.targets().stream().map(target -> {
            Worth each = worth.apply(target);
            double chance = chance(target, tier, find.applyAsDouble(activity, target));
            if (each == null || chance == 0 && !target.capped()) return null;
            double wait = wait(target, chance, 0);
            return new Pick(target, each, each.coins * target.amount() * (1 / wait - chance), chance, wait(target, chance, filled), wait);
        }).filter(Objects::nonNull).filter(pick -> pick.coins > 0).sorted(Comparator.comparingDouble(pick -> -pick.coins)).toList();
    }

    /** One line for each meter, and a button that lists all it can be set on. */
    PhraseScreen screen() {
        return new PhraseScreen("Best RNG meters, coins for each boss or kill", "Loading. Nothing comes when you are not on DragSim", new Lines() {
            @Override
            public List<String> phrases() {
                looked = System.nanoTime() / 1_000_000;
                return RngTargets.ALL.stream().map(activity -> {
                    Plan plan = table(activity).plan;
                    return plan == null ? null : "§6" + activity.name() + "§f: " + plan.now.target.name() + " §a+" + Market.coins(plan.coins) + "§7, " + soon(plan.now, activity);
                }).filter(Objects::nonNull).toList();
            }

            @Override
            public String action() {
                return "All";
            }

            @Override
            public boolean use(String line) {
                String name = Text.uncoloured(line).split(":", 2)[0];
                RngTargets.ALL.stream().filter(activity -> activity.name().equals(name)).findFirst().ifPresent(activity -> Minecraft.getInstance().setScreen(screen(activity)));
                return true;
            }
        });
    }

    private PhraseScreen screen(Activity activity) {
        return new PhraseScreen(activity.name() + ", coins for each " + activity.unit(), "No prices yet", new Lines() {
            @Override
            public List<String> phrases() {
                looked = System.nanoTime() / 1_000_000;
                Table table = table(activity);
                List<String> lines = new ArrayList<>();
                if (filled.containsKey(activity.id())) lines.add("§6On your meter: §f%,d".formatted(filled(activity)));
                if (table.plan != null) lines.add("§6Now: §f" + table.plan.now.target.name() + (table.plan.then == null ? "" : "§6, from %,d: §f".formatted(table.plan.at) + table.plan.then.target.name()));
                if (table.plan != null) lines.add("§6Always the same one earns:");
                table.ranked.forEach(pick -> lines.add(line(pick, soon(pick, activity))));
                return lines;
            }
        });
    }

    /** The time when that is known, because both do not fit in a line. */
    private static String soon(Pick pick, Activity activity) {
        String takes = takes(pick.kills(count()), activity);
        return takes.substring(takes.lastIndexOf(", ") + 1).strip();
    }

    static String line(Pick pick, String soon) {
        return "§f" + pick.target.name() + " §a+" + Market.coins(pick.coins) + "§7, " + soon + ", " + Market.coins(pick.worth.coins) + " " + pick.worth.where + (pick.worth.sure ? "" : " §c(rare)");
    }

    /** The tier you are doing, or else the highest. */
    private int tier(Activity activity) {
        return activity.equals(current) ? tier : 5;
    }

    private String key(Activity activity) {
        return activity.id() + " " + tier(activity);
    }

    /** The slot of the best one in a menu of /rng, or -1. */
    // shortcut: nobody has shown us these menus, so it goes by the word RNG in the title and the names of the items
    int slot(AbstractContainerScreen<?> screen) {
        listed = null;
        if (!Eclipse.CONFIG.on("rng_meter", true) || !Text.uncoloured(screen.getTitle().getString()).toLowerCase(Locale.ROOT).contains("rng")) return -1;
        looked = System.nanoTime() / 1_000_000;
        Map<String, Integer> shown = new HashMap<>();
        for (Slot slot : screen.getMenu().slots) if (slot.hasItem() && !(slot.container instanceof Inventory)) shown.putIfAbsent(key(slot.getItem()), slot.index);
        List<Activity> learned = RngTargets.learned(screen.getTitle().getString());
        if (!learned.isEmpty()) learn(screen, learned);
        Activity activity = learned.isEmpty() ? shown(shown.keySet()) : learned.contains(current) ? current : learned.getLast();
        listed = activity;
        Plan plan = activity == null ? null : table(activity).plan;
        return plan == null ? -1 : shown.getOrDefault(key(plan.now.target.name()), -1);
    }

    /** What the list beside the open meter says. The best is first, and not always the one to set, as the meter can have something on it already. */
    record Menu(String title, String set, List<Row> rows) {}

    record Row(String name, String earns, String sell) {}

    /** Null without a meter in front of you, or without prices. */
    Menu menu() {
        if (listed == null) return null;
        Table table = table(listed);
        if (table.ranked.isEmpty()) return null;
        String set = table.plan == null ? "" : table.plan.now.target.name() + (table.plan.then == null ? "" : ", from %,d ".formatted(table.plan.at) + table.plan.then.target.name());
        return new Menu(listed.name(), set, table.ranked.stream().map(RngMeter::row).toList());
    }

    static Row row(Pick pick) {
        String where = switch (pick.worth.where) {
            case "insta sell" -> "Bazaar, sell now";
            case "sell offer" -> "Bazaar, sell offer";
            case "auctions" -> "Auction house";
            case "shop" -> "Shop";
            default -> "Your price";
        };
        return new Row(pick.target.name(), "+" + Market.coins(pick.coins), where + " " + Market.coins(pick.worth.coins) + (pick.worth.sure ? "" : ", few sold"));
    }

    private static String saved(Activity activity) {
        return "rng_meter.drops." + activity.id();
    }

    /** All that can be picked there, with the odds it shows. */
    private void learn(AbstractContainerScreen<?> screen, List<Activity> activities) {
        List<Target> seen = screen.getMenu().slots.stream().filter(slot -> slot.hasItem() && !(slot.container instanceof Inventory)).map(slot -> read(slot.getItem())).filter(Objects::nonNull).toList();
        // Not while its items are still on their way.
        if (seen.size() < 3) return;
        for (Activity activity : activities) {
            if (seen.equals(activity.targets())) continue;
            RngTargets.set(activity, seen);
            tables.remove(activity.id());
            Eclipse.CONFIG.set(saved(activity), RngTargets.save(seen));
            Settings.save();
        }
    }

    private static Target read(ItemStack stack) {
        String name = Text.plain(stack.getHoverName().getString());
        String key = key(stack);
        // "Epic Bal", as all other pets here.
        if (name.startsWith("[Lvl ")) return key.startsWith("[") ? null : RngTargets.read(Market.id(key.substring(key.indexOf(' ') + 1)) + "_pet_" + key.substring(0, key.indexOf(' ')), Market.name(key.replace(' ', '_')), Lore.of(stack));
        String known = RngTargets.LEARNED.stream().flatMap(activity -> activity.targets().stream()).filter(target -> key(target.name()).equals(key)).map(Target::id).findFirst().orElse("");
        String id = Upgrades.id(stack);
        return RngTargets.read(!known.isEmpty() ? known : Market.id(id.isEmpty() ? name : id), name, Lore.of(stack));
    }

    /** The one with most of its targets there, and the fewest missing. */
    static Activity shown(Set<String> names) {
        Function<Activity, Long> fits = activity -> activity.targets().stream().filter(target -> names.contains(key(target.name()))).count();
        return RngTargets.ALL.stream().filter(activity -> fits.apply(activity) >= 3).max(Comparator.comparingLong(activity -> 2 * fits.apply(activity) - activity.targets().size())).orElse(null);
    }

    static String key(String name) {
        return name.toLowerCase(Locale.ROOT).replace("'", "").strip();
    }

    /** A pet does not have its rarity in its name. */
    static String key(ItemStack stack) {
        String name = Prices.name(stack);
        String pet = name.replaceFirst("^\\[lvl \\d+] ?", "").replaceFirst(" pet$", "");
        Rarity rarity = Stream.of(Rarity.values()).filter(each -> each.colour == Rarity.colour(stack)).findFirst().orElse(null);
        return key(pet.equals(name) || rarity == null ? name : rarity.name() + " " + pet);
    }

    /** A list you cannot change. */
    abstract static class Lines implements TextList {
        @Override
        public boolean canAdd() {
            return false;
        }

        @Override
        public boolean canRemove() {
            return false;
        }

        @Override
        public boolean add(String text) {
            return false;
        }

        @Override
        public void remove(String phrase) {}
    }
}
