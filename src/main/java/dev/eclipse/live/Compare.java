package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Hold Shift over armor or a weapon to see what it changes compared with what you use now. */
final class Compare {
    // shortcut: the usual SkyBlock wording, such as "Crit Damage: +50% (+10%)", adjust if DragSim words it differently
    private static final Pattern STAT = Pattern.compile("([A-Z][A-Za-z ]{2,30}): ([+-][\\d,]*\\d(?:\\.\\d+)?)(%?)(?: .*)?");

    record Stat(BigDecimal amount, String unit) {}

    private Compare() {}

    static void tooltip(Minecraft mc, ItemStack stack, List<Component> lines) {
        if (stack.isEmpty() || mc.player == null || !mc.hasShiftDown() || !Eclipse.CONFIG.on("compare", true)) return;
        var wearable = stack.get(DataComponents.EQUIPPABLE);
        ItemStack now = wearable == null ? mc.player.getMainHandItem() : mc.player.getItemBySlot(wearable.slot());
        if (now == stack || now.isEmpty()) return;
        Map<String, Stat> mine = stats(now);
        Map<String, Stat> other = stats(stack);
        // A tool or a menu button has nothing to compare.
        if (mine.isEmpty() || other.isEmpty()) return;
        lines.add(Component.literal("Instead of " + Text.plain(now.getHoverName().getString())).withStyle(ChatFormatting.GOLD));
        List<String> changes = changes(mine, other);
        if (changes.isEmpty()) lines.add(Component.literal("  the same stats").withStyle(ChatFormatting.GRAY));
        for (String change : changes) lines.add(Component.literal("  " + change).withStyle(change.startsWith("+") ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    private static Map<String, Stat> stats(ItemStack stack) {
        var lore = stack.get(DataComponents.LORE);
        return lore == null ? Map.of() : stats(lore.lines().stream().map(line -> Text.plain(line.getString())).toList());
    }

    static Map<String, Stat> stats(List<String> lore) {
        Map<String, Stat> stats = new LinkedHashMap<>();
        for (String line : lore) {
            Matcher found = STAT.matcher(line);
            if (found.matches()) stats.putIfAbsent(found.group(1), new Stat(new BigDecimal(found.group(2).replace(",", "")), found.group(3)));
        }
        return stats;
    }

    /** "+20 Health" for everything that changes. */
    static List<String> changes(Map<String, Stat> now, Map<String, Stat> other) {
        Map<String, Stat> all = new LinkedHashMap<>(other);
        now.forEach(all::putIfAbsent);
        List<String> changes = new ArrayList<>();
        all.forEach((name, stat) -> {
            Stat before = now.get(name);
            Stat after = other.get(name);
            BigDecimal change = (after == null ? BigDecimal.ZERO : after.amount).subtract(before == null ? BigDecimal.ZERO : before.amount);
            if (change.signum() != 0) changes.add((change.signum() > 0 ? "+" : "") + change.stripTrailingZeros().toPlainString() + stat.unit + " " + name);
        });
        return changes;
    }
}
