package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Asks before you click an auction that costs far more than its item usually does. */
final class OverpriceGuard {
    private static final long ASKS = 5_000;
    private static String asked = "";
    private static long until;

    private OverpriceGuard() {}

    static boolean allow(Minecraft mc, int slot) {
        if (slot < 0 || !(mc.screen instanceof AbstractContainerScreen<?> screen) || slot >= screen.getMenu().slots.size()) return true;
        var place = screen.getMenu().slots.get(slot);
        if (place.container instanceof Inventory || times(place.getItem()) == 0 || isAsked(place.getItem())) return true;
        asked = offer(place.getItem());
        until = System.nanoTime() / 1_000_000 + ASKS;
        ChatAlerts.play(mc, "overprice.sound", "Pling");
        return false;
    }

    /** Chat is hard to read behind a menu, so the item itself says it. */
    static void tooltip(ItemStack stack, List<Component> lines) {
        double times = times(stack);
        if (times == 0) return;
        lines.add(Component.literal("%.1f times the usual price, without its upgrades".formatted(times)).withStyle(ChatFormatting.RED));
        if (isAsked(stack)) lines.add(Component.literal("Click again to go on").withStyle(ChatFormatting.RED));
    }

    private static String offer(ItemStack stack) {
        return stack.getHoverName().getString() + stack.get(DataComponents.LORE);
    }

    private static boolean isAsked(ItemStack stack) {
        return System.nanoTime() / 1_000_000 < until && offer(stack).equals(asked);
    }

    /** How many times the usual price an auction costs, or 0 when that is fine, unknown or no auction. */
    private static double times(ItemStack stack) {
        var lore = stack.get(DataComponents.LORE);
        if (lore == null || !Eclipse.CONFIG.on("overprice", false)) return 0;
        var lines = lore.lines().stream().map(line -> Text.plain(line.getString())).toList();
        // The bazaar has prices in its descriptions too.
        if (lines.stream().noneMatch(line -> line.toLowerCase(Locale.ROOT).startsWith("buy it"))) return 0;
        return times(Prices.read(lines) / stack.getCount(), Widget.PRICES.of(Prices.name(stack)), Settings.number("overprice.percent", 100));
    }

    static double times(double price, double usual, double percent) {
        return price <= 0 || usual <= 0 || price < usual * (1 + percent / 100) ? 0 : price / usual;
    }
}
