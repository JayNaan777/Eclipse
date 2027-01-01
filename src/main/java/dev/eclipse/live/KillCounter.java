package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** What each of your weapons has killed in your hand, for all time. */
final class KillCounter implements TextList {
    static final String KEY = "kill_counter";
    static final List<String> COLOURS = List.of("By kills", "White", "Off");
    /** From how many on the number has the colour of the next medal. */
    static final int[] STEPS = {100, 1_000, 5_000, 25_000, 100_000};
    private static final String SAVED = KEY + ".all";
    private static final int SAVE_EVERY = 200;

    private final Map<String, Integer> counts = read(Eclipse.CONFIG.get(SAVED, ""));
    private final Kills kills = new Kills((mob, now) -> add(Minecraft.getInstance().player.getMainHandItem()));
    private boolean changed;
    private int ticks;
    // Asked for in every frame, and the server replaces a stack when it changes.
    private ItemStack asked;
    private String known;

    static boolean on() {
        return Eclipse.CONFIG.on(KEY, true);
    }

    /** "hyperion > 120" in each line. */
    static Map<String, Integer> read(String saved) {
        return saved.lines().map(line -> line.split(" > ")).filter(parts -> parts.length == 2 && parts[1].matches("\\d{1,9}"))
            .collect(Collectors.toMap(parts -> parts[0], parts -> Integer.parseInt(parts[1]), Integer::sum, LinkedHashMap::new));
    }

    static String write(Map<String, Integer> counts) {
        return counts.entrySet().stream().map(entry -> entry.getKey() + " > " + entry.getValue()).collect(Collectors.joining("\n"));
    }

    static int colour(int kills) {
        int rank = 0;
        while (rank < STEPS.length && kills >= STEPS[rank]) rank++;
        return rank == 0 ? 0xFFFFFFFF : Achievements.COLOURS[rank - 1];
    }

    void tick(Minecraft mc) {
        if (on()) kills.tick(mc, System.nanoTime() / 1_000_000);
        if (++ticks % SAVE_EVERY == 0 && changed) save();
    }

    private void add(ItemStack held) {
        if (weapon(held) instanceof String weapon) {
            counts.merge(weapon, 1, Integer::sum);
            changed = true;
        }
    }

    private void save() {
        changed = false;
        Eclipse.CONFIG.set(SAVED, write(counts));
        Settings.save();
    }

    /** Reforges and stars change the name of an item, but not what it is. */
    static String name(ItemStack stack) {
        String id = Upgrades.id(stack).replace('_', ' ').strip();
        return id.isEmpty() ? Prices.name(stack) : id;
    }

    /** Under which name its kills are, or null for what is no weapon. */
    private String weapon(ItemStack stack) {
        if (stack == asked) return known;
        asked = stack;
        known = null;
        if (stack.isEmpty() || !fights(Runes.Kind.of(stack))) return null;
        return known = name(stack);
    }

    static boolean fights(Runes.Kind kind) {
        return kind == Runes.Kind.SWORD || kind == Runes.Kind.BOW || kind == Runes.Kind.AXE || kind == Runes.Kind.WAND;
    }

    /** How many, or -1 when it has no counter. */
    int of(ItemStack stack) {
        String weapon = on() ? weapon(stack) : null;
        return weapon == null ? -1 : counts.getOrDefault(weapon, 0);
    }

    void tooltip(ItemStack stack, List<Component> lines) {
        int count = of(stack);
        if (count > 0) lines.add(Component.literal("☠ " + "%,d".formatted(count) + (count == 1 ? " kill" : " kills")).withColor(colour(count) & 0xFFFFFF));
    }

    private static String line(Map.Entry<String, Integer> entry) {
        return entry.getKey() + ": " + "%,d".formatted(entry.getValue());
    }

    @Override
    public List<String> phrases() {
        return counts.entrySet().stream().sorted(Map.Entry.comparingByValue(Comparator.reverseOrder())).map(KillCounter::line).toList();
    }

    /** Only kills add to it. */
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
        counts.entrySet().removeIf(entry -> line(entry).equals(line));
        save();
    }
}
