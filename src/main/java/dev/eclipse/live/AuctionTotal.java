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

/** Above your auctions, what they make. */
final class AuctionTotal {
    private Event<?> attached;

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen) || !Text.clean(screen.getTitle().getString()).startsWith("manage auctions")) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenEvents.afterExtract(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, g, mouseX, mouseY, delta) -> draw(mc, g, screen));
    }

    private static void draw(Minecraft mc, GuiGraphicsExtractor g, AbstractContainerScreen<?> screen) {
        if (!Eclipse.CONFIG.on("auction_total", true)) return;
        String text = text(screen.getMenu().slots.stream().filter(slot -> !(slot.container instanceof Inventory)).map(slot -> slot.getItem().get(DataComponents.LORE)).filter(Objects::nonNull)
            .map(lore -> lore.lines().stream().map(line -> Text.plain(line.getString())).toList()).toList());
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
