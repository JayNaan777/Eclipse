package dev.eclipse.live;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToLongFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;

/** Items you are collecting, counted in your inventory, sacks and storages. For one with a known recipe it lists what is missing. */
final class Goals {
    private static final int EVERY = 20;
    /** More would not fit on a small screen. */
    private static final int LINES = 12;

    final Swaps wanted = new Swaps(new PhraseList("goals"), (item, count) -> Text.amount(count) >= 1);
    /** Not reached yet. Only these can be reached. */
    private final Set<String> open = new HashSet<>();
    private String text = "";
    private int ticks;

    void tick(Minecraft mc, Storage storage, ChatAlerts alerts) {
        // While one is open, what you take out would be counted twice.
        if (ticks++ % EVERY != 0 || mc.player == null || mc.screen instanceof AbstractContainerScreen<?>) return;
        if (wanted.pairs().isEmpty()) {
            text = "";
            return;
        }
        Map<String, Integer> stored = storage.counts(mc);
        ToLongFunction<String> have = item -> {
            if (item.equals("coins")) return (long) Math.max(0, Text.amount(Widget.INFO.purse()));
            long count = Widget.SACKS.of(item) + stored.getOrDefault(item, 0);
            for (var stack : mc.player.getInventory()) if (!stack.isEmpty() && Prices.name(stack).equals(item)) count += stack.getCount();
            return count;
        };
        text = String.join("\n", lines(wanted.pairs(), have, Widget.RECIPES::of, Widget.PRICES::cost));
        wanted.pairs().forEach((item, count) -> {
            if (have.applyAsLong(item) < Text.amount(count)) open.add(item);
            else if (open.remove(item)) {
                alerts.show(Component.literal("Goal reached: " + item).withColor(0x55FF55));
                ChatAlerts.play(mc, "goals.sound", "Level up");
            }
        });
    }

    /** One line per goal, one for each part of what is still to be crafted, and what all that is missing costs. */
    static List<String> lines(Map<String, String> wanted, ToLongFunction<String> have, java.util.function.Function<String, Recipes.Recipe> recipes, ToDoubleBiFunction<String, Long> price) {
        List<String> lines = new ArrayList<>();
        double[] rest = {0};
        wanted.entrySet().forEach(goal -> {
            String item = goal.getKey();
            long need = (long) Text.amount(goal.getValue());
            lines.add(line(item, have.applyAsLong(item), need));
            Recipes.Recipe recipe = recipes.apply(item);
            long missing = need - have.applyAsLong(item);
            if (missing <= 0) return;
            if (recipe == null) {
                if (!item.equals("coins")) rest[0] += Math.max(0, price.applyAsDouble(item, missing));
                return;
            }
            long times = Math.ceilDiv(missing, (long) recipe.makes());
            recipe.from().forEach((part, count) -> {
                lines.add("  " + line(part, have.applyAsLong(part), count * times));
                long lacking = count * times - have.applyAsLong(part);
                if (lacking > 0) rest[0] += Math.max(0, price.applyAsDouble(part, lacking));
            });
        });
        List<String> shown = new ArrayList<>(lines.subList(0, Math.min(LINES, lines.size())));
        if (rest[0] > 0) shown.add("§7The rest costs " + Market.coins(rest[0]));
        return shown;
    }

    private static String line(String item, long have, long need) {
        return (have >= need ? "§a" : "§f") + item + " " + DamageNumbers.compact(have) + "/" + DamageNumbers.compact(need);
    }

    String text() {
        return text;
    }
}
