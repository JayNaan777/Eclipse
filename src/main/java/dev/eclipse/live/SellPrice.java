package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** On the sign for an auction's price, a button that types a little less than the lowest price you have seen. */
final class SellPrice {
    /** Where the item to sell lies in DragSim's "Create Auction" menu. */
    private static final int ITEM = 13;
    /** From the menu to the sign. */
    private static final long SOON = 2000;

    private ItemStack item = ItemStack.EMPTY;
    private long seen;
    private Button button;

    void tick(Minecraft mc, long now) {
        if (mc.screen instanceof AbstractContainerScreen<?> screen) {
            String title = Text.clean(screen.getTitle().getString());
            item = title.contains("create") && title.contains("auction") ? screen.getMenu().getSlot(ITEM).getItem().copy() : ItemStack.EMPTY;
            seen = now;
        } else if (mc.screen instanceof AbstractSignEditScreen sign && Eclipse.CONFIG.on("sell_price", true)) {
            var widgets = Screens.getWidgets(sign);
            // A resized screen starts with its own buttons only, and may come back much later.
            if (widgets.contains(button) || now - seen > SOON && button == null) return;
            long price = price(Widget.PRICES.of(item), (long) Text.amount(Eclipse.CONFIG.get("sell_price.less", "1")));
            if (price <= 0) return;
            button = Button.builder(Component.literal("Type " + "%,d".formatted(price)), pressed -> {
                SignKeys.type(sign, String.valueOf(price));
                // Or the next key would press the button again.
                sign.setFocused(null);
            }).bounds(sign.width / 2 - 75, sign.height / 4 + 120, 150, 20).build();
            widgets.add(button);
        } else {
            button = null;
        }
    }

    /** In whole coins, or 0 when the price is unknown. */
    static long price(double worth, long less) {
        return worth <= 0 ? 0 : Math.max(1, Math.round(worth) - less);
    }
}
