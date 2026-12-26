package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Above your auctions, what they make, and above a storage, what is in it. */
final class AuctionTotal {
    private Event<?> attached;
    private String text = "";

    void tick(Minecraft mc, Storage storage) {
        text = mc.screen instanceof AbstractContainerScreen<?> open ? total(open, storage) : "";
        if (text.isEmpty()) return;
        var screen = (AbstractContainerScreen<?>) mc.screen;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenEvents.afterExtract(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, g, mouseX, mouseY, delta) -> draw(mc, g, screen));
    }

    private static String total(AbstractContainerScreen<?> screen, Storage storage) {
        List<ItemStack> items = screen.getMenu().slots.stream().filter(slot -> !(slot.container instanceof Inventory)).map(Slot::getItem).toList();
        if (storage.isOpen(screen)) {
            double worth = Eclipse.CONFIG.on("storage_total", true) ? items.stream().mapToDouble(item -> Math.max(0, Widget.PRICES.of(item))).sum() : 0;
            return worth > 0 ? "Worth " + Market.coins(worth) : "";
        }
        if (!Eclipse.CONFIG.on("auction_total", true) || !Text.clean(screen.getTitle().getString()).startsWith("manage auctions")) return "";
        return text(items.stream().map(item -> item.get(DataComponents.LORE)).filter(Objects::nonNull).map(lore -> lore.lines().stream().map(line -> Text.plain(line.getString())).toList()).toList());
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
            String status = lore.stream().filter(line -> line.startsWith("Status:")).findFirst().orElse("Status: Active").toLowerCase();
            if (price < 0) continue;
            if (status.contains("sold")) sold += price;
            else if (status.contains("active")) listed += price;
        }
        if (sold + listed == 0) return "";
        return (sold > 0 ? "Sold: " + DamageNumbers.compact(Math.round(sold)) + ", if" : "If") + " all sell: " + DamageNumbers.compact(Math.round(sold + listed));
    }
}
