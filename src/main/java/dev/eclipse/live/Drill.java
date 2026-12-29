package dev.eclipse.live;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** How much fuel is left in a drill. */
final class Drill {
    private static final Pattern FUEL = Pattern.compile("(?i)fuel\\s*:\\s*([\\d,.]*\\d[km]?)\\s*/\\s*([\\d,.]*\\d[km]?)");
    private static final Pattern CAPACITY = Pattern.compile("(\\d[\\d,]*) Fuel Capacity");

    private Drill() {}

    // Asked for every tick, and the server replaces a stack when it changes.
    private static ItemStack asked;
    private static String known = "";

    static String fuel(ItemStack drill) {
        if (drill == asked) return known;
        asked = drill;
        var data = drill.get(DataComponents.CUSTOM_DATA);
        // Where DragSim keeps what is left.
        long left = data == null ? -1 : data.copyTag().getCompoundOrEmpty("extra").getCompoundOrEmpty("drill").getLongOr("fuel", -1);
        return known = fuel(Lore.of(drill), left);
    }

    /** As a percentage, from the description and what the item itself says is left, which is -1 when it says nothing. */
    static String fuel(List<String> lore, long left) {
        String full = "";
        for (int i = 0; i < lore.size(); i++) {
            // The numbers can be on the line after it.
            String line = lore.get(i).matches("(?i)(?:drill )?fuel:?") && i + 1 < lore.size() ? "fuel: " + lore.get(i + 1) : lore.get(i);
            Matcher both = FUEL.matcher(line);
            Matcher size = CAPACITY.matcher(line);
            if (both.find()) return SkillXp.progress(both.group(1) + "/" + both.group(2));
            if (size.find()) full = size.group(1);
        }
        if (left < 0) return "";
        return full.isEmpty() ? "%,d".formatted(left) : SkillXp.progress(left + "/" + full);
    }
}
