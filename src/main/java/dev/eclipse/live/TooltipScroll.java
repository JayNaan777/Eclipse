package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The mouse wheel moves an item description that is too long for the screen. The game itself would cut off its start. */
final class TooltipScroll {
    private static final int LINE = 10;
    private static final int EDGES = 20;

    private Event<?> attached;
    private Slot slot;
    private int first;
    /** How far the current one can go. 0 when all of it fits. */
    private int most;

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenMouseEvents.allowMouseScroll(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, x, y, sideways, up) -> LiveMod.ask("Tooltip scroll", true, () -> {
            if (most == 0 || slot == null || slot != hovered(screen)) return true;
            first = Math.clamp(first - (int) Math.signum(up) * 2, 0, most);
            return false;
        }));
    }

    private static Slot hovered(AbstractContainerScreen<?> screen) {
        return (Slot) ServerText.read(AbstractContainerScreen.class, "hoveredSlot", screen);
    }

    /** After everything else has added its lines. */
    void tooltip(Minecraft mc, ItemStack stack, List<Component> lines) {
        // The game also asks for descriptions it does not show.
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen) || !(hovered(screen) instanceof Slot now) || now.getItem() != stack) return;
        if (now != slot) first = 0;
        slot = now;
        int fit = Eclipse.CONFIG.on("tooltip_scroll", true) ? (mc.getWindow().getGuiScaledHeight() - EDGES) / LINE : lines.size();
        most = most(lines.size(), fit);
        first = Math.min(first, most);
        if (most > 0) cut(lines, first, fit);
    }

    static int most(int lines, int fit) {
        // The name and the last line do not move.
        return lines <= fit || fit < 3 ? 0 : lines - fit + 1;
    }

    /** Leaves the name, what fits below it, and a line about the rest. */
    static void cut(List<Component> lines, int first, int fit) {
        int end = first + fit - 1;
        int below = lines.size() - end;
        lines.subList(end, lines.size()).clear();
        lines.subList(1, 1 + first).clear();
        lines.add(Component.literal(below > 0 ? "Scroll for " + below + " more" : "Scroll up for the start").withStyle(ChatFormatting.DARK_GRAY));
    }
}
