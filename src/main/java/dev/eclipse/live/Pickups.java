package dev.eclipse.live;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.SequencedMap;
import java.util.function.ObjIntConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Lists the items that just landed in the inventory. */
final class Pickups {
    private record Gain(int count, long ends) {}

    private static final Pattern PET = Pattern.compile("(\\[Lvl \\d+] )(.+)");
    /** Not the common ones, because white is also the colour of a name without one. */
    private static final Map<Integer, String> RARITIES = Map.of(0x55FF55, "Uncommon", 0x5555FF, "Rare", 0xAA00AA, "Epic", 0xFFAA00, "Legendary", 0xFF55FF, "Mythic");
    private static final int EVERY = 5;
    private static final int SETTLED = 60;
    private static final int SHOWN = 3;
    private static final long LASTS = 5000;

    private final ObjIntConsumer<String> gain;
    private final SequencedMap<String, Gain> gains = new LinkedHashMap<>();
    private Map<String, Integer> before;
    private int ticks;

    /** Tells about every gain, with the name and how many. */
    Pickups(ObjIntConsumer<String> gain) {
        this.gain = gain;
    }

    String update(Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        // Moving items around in a chest is not a pickup, and after joining the server fills the inventory.
        if (mc.player == null || mc.screen != null || mc.player.tickCount < SETTLED) return update(null, now);
        if (ticks++ % EVERY != 0) return text(now);
        Map<String, Integer> items = new HashMap<>();
        for (var stack : mc.player.getInventory()) {
            if (!stack.isEmpty()) items.merge(name(stack.getHoverName()), stack.getCount(), Integer::sum);
        }
        return update(items, now);
    }

    /** Without colours. Only the colour of a pet tells how rare it is, so that is written out: "[Lvl 1] Legendary Scatha". */
    static String name(Component title) {
        String name = Text.uncoloured(title.getString()).strip();
        Matcher pet = PET.matcher(name);
        String rarity = !pet.matches() ? null : RARITIES.get(DropScenes.colour(title, pet.group(2).toLowerCase(Locale.ROOT), pet.group(2)));
        return rarity == null ? name : pet.group(1) + rarity + " " + pet.group(2);
    }

    /** Takes all items by name, or null while they cannot be compared. */
    String update(Map<String, Integer> items, long now) {
        // With the same number of items the server only renamed one.
        if (items != null && before != null && total(items) > total(before)) {
            items.forEach((name, count) -> {
                int gained = count - before.getOrDefault(name, 0);
                if (gained <= 0) return;
                gain.accept(name, gained);
                Gain old = gains.remove(name);
                gains.putFirst(name, new Gain(gained + (old == null ? 0 : old.count), now + LASTS));
            });
        }
        before = items;
        return text(now);
    }

    private String text(long now) {
        gains.values().removeIf(gain -> gain.ends <= now);
        return gains.entrySet().stream().limit(SHOWN).map(gain -> "+" + gain.getValue().count + " " + gain.getKey()).collect(Collectors.joining(", "));
    }

    private static int total(Map<String, Integer> items) {
        return items.values().stream().mapToInt(Integer::intValue).sum();
    }
}
