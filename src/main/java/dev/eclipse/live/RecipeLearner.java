package dev.eclipse.live;

import com.google.gson.JsonParser;
import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.phys.Vec3;

/** Opens the recipes Eclipse does not know with /recipe item_name while you stand still, so it learns them. The list shows those that are left. */
final class RecipeLearner implements TextList {
    static final String KEY = "recipes.learn";
    /** What did not work is not asked for again, unless you press Learn. */
    private static final String FAILED = "recipes.failed";
    private static final long RETRY = 180_000;
    /** How long you have to do nothing first. */
    private static final long STILL = 5000;
    /** How long the server has to answer. */
    private static final long ANSWER = 3000;
    /** The items of a menu can come one after another. */
    private static final long SETTLE = 600;
    private static final long APART = 3000;
    /** After that many in a row the server has no such command. */
    private static final int MOST_FAILS = 3;

    /** What DragSim's site has recipes for, the names by id. Filled by the thread that asks. */
    private volatile Map<String, String> crafted = Map.of();
    private long nextAsk;
    /** The id of the one it opens, or empty. */
    private String job = "";
    /** What it still can type for that one. */
    private final List<String> ways = new ArrayList<>();
    private Set<String> names = Set.of();
    private boolean learned;
    private long until;
    private long next;
    private int fails;
    private Vec3 spot = Vec3.ZERO;
    private long since;

    void tick(Minecraft mc, long now) {
        if (mc.player == null || !Market.isDragSim(mc) || !Eclipse.CONFIG.on("recipes", true)) {
            job = "";
            since = now;
            return;
        }
        if (crafted.isEmpty() && now >= nextAsk) {
            nextAsk = now + RETRY;
            Market.get("../data/wiki/index.json").thenAccept(answer -> crafted = crafted(answer)).exceptionally(error -> {
                Eclipse.LOG.warn("Could not read which recipes DragSim has: {}", Market.why(error));
                return null;
            });
        }
        if (!job.isEmpty()) {
            work(mc, now);
            return;
        }
        if (mc.screen != null || !mc.player.position().equals(spot) || mc.options.keyAttack.isDown() || mc.options.keyUse.isDown() || Widget.SLAYER_TIMER.fighting() || Widget.METER_SWITCH.inMenus(now)) {
            spot = mc.player.position();
            since = now;
            return;
        }
        if (now - since < STILL || now < next || fails >= MOST_FAILS || !Eclipse.CONFIG.get(KEY, "On").equals("On")) return;
        // Not in every tick.
        next = now + APART;
        missing().keySet().stream().filter(id -> !failed().contains(id)).findFirst().ifPresent(id -> start(mc, now, id));
    }

    private void start(Minecraft mc, long now, String id) {
        job = id;
        String title = crafted.get(id);
        names = names(id, title);
        ways.clear();
        Stream.of(id, Prices.name(title).replaceAll("[^a-z0-9 -]", "").replace(' ', '_')).distinct().forEach(ways::add);
        learned = false;
        type(mc, now);
    }

    private void type(Minecraft mc, long now) {
        until = now + ANSWER;
        mc.player.connection.sendCommand("recipe " + ways.removeFirst());
    }

    private void work(Minecraft mc, long now) {
        if (!learned && names.stream().anyMatch(name -> Widget.RECIPES.of(name) != null)) {
            learned = true;
            until = now + SETTLE;
        }
        String title = mc.screen instanceof AbstractContainerScreen<?> screen ? screen.getTitle().getString() : "";
        boolean list = Recipes.isList(title);
        if (now < until && !list) return;
        // Not a chest you opened in the meantime.
        if (!title.isEmpty() && (learned || list || names.contains(Prices.name(title)))) mc.player.closeContainer();
        if (!learned && !ways.isEmpty() && mc.screen == null) {
            type(mc, now);
            return;
        }
        fails = learned ? 0 : fails + 1;
        Set<String> failed = failed();
        if (learned ? failed.remove(job) : failed.add(job)) {
            Eclipse.CONFIG.set(FAILED, String.join(",", failed));
            Settings.save();
        }
        job = "";
        next = now + APART;
    }

    private static Set<String> failed() {
        return Arrays.stream(Eclipse.CONFIG.get(FAILED, "").split(",")).filter(id -> !id.isEmpty()).collect(Collectors.toCollection(TreeSet::new));
    }

    /** What the result in the menu that is about to open can be called, or nothing. */
    Set<String> expected() {
        return job.isEmpty() ? Set.of() : names;
    }

    /** The site types some names with another apostrophe, and calls three different hearts just "Heart". */
    static Set<String> names(String id, String title) {
        return Stream.of(Prices.name(title), Prices.name(title.replace('’', '\'')), id.replace('_', ' ')).collect(Collectors.toSet());
    }

    /** The names of what has a recipe by id, from "forge-drill_motor" and "null_sphere-0dd66e6ba1". A conversion only turns one item into another one. */
    static Map<String, String> crafted(String json) {
        Map<String, String> found = new TreeMap<>();
        Market.each(JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("entries"), entry -> {
            if (Market.text(entry, "kind").equals("recipe") && !Market.text(entry, "summary").equals("conversion")) found.put(Market.text(entry, "id").replaceFirst("^forge-|-forge$|-[0-9a-f]{10}$", ""), Market.text(entry, "title"));
        });
        found.keySet().removeIf(id -> !id.matches("[a-z0-9_]+"));
        return found;
    }

    static Map<String, String> missing(Map<String, String> crafted, Predicate<String> known) {
        Map<String, String> missing = new TreeMap<>(crafted);
        missing.entrySet().removeIf(item -> names(item.getKey(), item.getValue()).stream().anyMatch(known));
        return missing;
    }

    private Map<String, String> missing() {
        return missing(crafted, name -> Widget.RECIPES.of(name) != null);
    }

    @Override
    public List<String> phrases() {
        return List.copyOf(missing().values());
    }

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

    @Override
    public String action() {
        return "Learn";
    }

    @Override
    public boolean use(String title) {
        Minecraft mc = Minecraft.getInstance();
        String id = missing().entrySet().stream().filter(item -> item.getValue().equals(title)).map(Map.Entry::getKey).findFirst().orElse("");
        if (id.isEmpty() || mc.player == null || !job.isEmpty()) return false;
        fails = 0;
        mc.setScreen(null);
        start(mc, System.nanoTime() / 1_000_000, id);
        return true;
    }
}
