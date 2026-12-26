package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Opening the forge sets a timer for everything in it. */
final class ForgeTimers {
    // shortcut: matches the usual SkyBlock wording, adjust if DragSim words it differently
    private static final Pattern LEFT = Pattern.compile("(?i)time (?:remaining|left): ((?:\\d{1,4} ?[dhms] ?)+)");
    private static final Pattern PART = Pattern.compile("(\\d+) ?([dhms])");
    private static final int EVERY = 10;

    private int ticks;

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0 || !(mc.screen instanceof AbstractContainerScreen<?> screen) || !Eclipse.CONFIG.on("forge_timers", true)) return;
        if (!Text.clean(screen.getTitle().getString()).contains("forge")) return;
        for (Slot slot : screen.getMenu().slots) {
            if (slot.container instanceof Inventory || !slot.hasItem()) continue;
            var lore = slot.getItem().get(DataComponents.LORE);
            if (lore == null) continue;
            for (var line : lore.lines()) {
                long left = left(Text.plain(line.getString()));
                if (left > 0) Widget.TIMES.follow(Text.plain(slot.getItem().getHoverName().getString()), System.currentTimeMillis() + left);
            }
        }
    }

    /** Milliseconds, or 0 when the line says something else. */
    static long left(String line) {
        Matcher found = LEFT.matcher(line);
        return found.lookingAt() ? millis(found.group(1)) : 0;
    }

    /** Of a time such as "3d 3h" or "95m 14s". */
    static long millis(String time) {
        Matcher part = PART.matcher(time.toLowerCase());
        long seconds = 0;
        while (part.find()) {
            seconds += Long.parseLong(part.group(1)) * switch (part.group(2)) {
                case "d" -> 86_400;
                case "h" -> 3600;
                case "m" -> 60;
                default -> 1;
            };
        }
        return seconds * 1000;
    }
}
