package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Above your auctions, what they make, above a storage, what is in it, and above a trade, what each of you gives. */
final class AuctionTotal {
    // shortcut: the usual SkyBlock trade menu with your side on the left, adjust if DragSim has another
    private static final Pattern TRADE = Pattern.compile("You\\s+\\w{1,16}");
    private static final Pattern COINS = Pattern.compile("(?i)coins?: ?([\\d,.]+[kmb]?)|([\\d,.]+[kmb]?) coins?");
    private static final int MIDDLE = 4;

    private Event<?> attached;
    private String text = "";
    private Screen summed;
    private int ticks;

    void tick(Minecraft mc, Storage storage) {
        // Four times a second is enough for a sum of so many items, and at once in another menu.
        if (mc.screen == summed && ++ticks % 5 != 0) return;
        summed = mc.screen;
        text = mc.screen instanceof AbstractContainerScreen<?> open ? total(open, storage) : "";
        if (mc.screen instanceof StorageView view) {
            view.worth = text;
            return;
        }
        if (text.isEmpty()) return;
        var screen = (AbstractContainerScreen<?>) mc.screen;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenEvents.afterExtract(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, g, mouseX, mouseY, delta) -> LiveMod.guard("Auction total", () -> draw(mc, g, screen)));
    }

    private static String total(AbstractContainerScreen<?> screen, Storage storage) {
        List<ItemStack> items = screen.getMenu().slots.stream().filter(slot -> !(slot.container instanceof Inventory)).map(Slot::getItem).toList();
        if (storage.isOpen(screen)) {
            double worth = Eclipse.CONFIG.on("storage_total", true) ? items.stream().mapToDouble(item -> Math.max(0, Widget.PRICES.of(item))).sum() : 0;
            return worth > 0 ? "Worth " + Market.coins(worth) : "";
        }
        if (Eclipse.CONFIG.on("trade_total", true) && TRADE.matcher(Text.plain(screen.getTitle().getString()).strip()).matches()) {
            double give = 0;
            double get = 0;
            int unknown = 0;
            for (int i = 0; i < items.size(); i++) {
                ItemStack item = items.get(i);
                double worth = Math.max(0, worth(item));
                // The buttons are in the last row.
                if (worth == 0 && i % 9 != MIDDLE && i < items.size() - 9 && !item.isEmpty() && !item.getHoverName().getString().isBlank()) unknown++;
                if (i % 9 < MIDDLE) give += worth;
                else if (i % 9 > MIDDLE) get += worth;
            }
            return trade(give, get, unknown);
        }
        if (!Eclipse.CONFIG.on("auction_total", true) || !isYours(screen)) return "";
        return text(items.stream().filter(item -> !item.isEmpty()).map(Lore::of).toList());
    }

    /** Whether it is the menu with your own auctions. */
    static boolean isYours(AbstractContainerScreen<?> screen) {
        return Text.clean(screen.getTitle().getString()).startsWith("manage auctions");
    }

    /** "status: active" for an auction that does not say. */
    static String status(List<String> lore) {
        return lore.stream().filter(line -> line.startsWith("Status:")).findFirst().orElse("Status: Active").toLowerCase();
    }

    private static double worth(ItemStack item) {
        double coins = coins(Text.plain(item.getHoverName().getString()));
        return coins >= 0 ? coins : Widget.PRICES.of(item);
    }

    /** Coins in a trade are an item with a name such as "Coins: 6,720,000,000" or "1.5M coins". Anything else is -1. */
    static double coins(String name) {
        Matcher found = COINS.matcher(name.strip());
        return found.matches() ? Text.amount(found.group(1) == null ? found.group(2) : found.group(1)) : -1;
    }

    static String trade(double give, double get, int unknown) {
        if (give + get + unknown == 0) return "";
        return "You give " + Market.coins(give) + ", you get " + (get < give ? "§c" : "§a") + Market.coins(get) + (unknown == 0 ? "" : "§7, " + unknown + " without a price");
    }

    private void draw(Minecraft mc, GuiGraphicsExtractor g, AbstractContainerScreen<?> screen) {
        if (text.isEmpty()) return;
        int x = (int) ServerText.read(AbstractContainerScreen.class, "leftPos", screen);
        int y = Math.max(0, (int) ServerText.read(AbstractContainerScreen.class, "topPos", screen) - 14);
        g.fill(x, y, x + mc.font.width(text) + 8, y + 13, 0xE0101018);
        g.text(mc.font, text, x + 4, y + 3, 0xFFFFC46B);
    }

    /** From the descriptions of the auctions. Empty when none is running or sold. */
    static String text(List<List<String>> auctions) {
        double sold = 0;
        double listed = 0;
        for (List<String> lore : auctions) {
            double price = Prices.read(lore);
            String status = status(lore);
            if (price < 0) continue;
            if (status.contains("sold")) sold += price;
            else if (status.contains("active")) listed += price;
        }
        if (sold + listed == 0) return "";
        return (sold > 0 ? "Sold: " + DamageNumbers.compact(Math.round(sold)) + ", if" : "If") + " all sell: " + DamageNumbers.compact(Math.round(sold + listed));
    }
}
