package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** Shows a rare drop big on the screen, as the game does with a totem. */
final class DropPopup {
    /** A slayer's reward comes a few seconds after its message. */
    private static final long WAIT = 5000;

    private String wanted = "";
    private long until;

    void drop(String message, long now) {
        wanted = Text.clean(message);
        until = now + WAIT;
    }

    void tick(Minecraft mc, long now) {
        if (wanted.isEmpty()) return;
        if (now > until || mc.player == null || !Eclipse.CONFIG.on("drop_popup", false)) {
            wanted = "";
            return;
        }
        ItemStack found = ItemStack.EMPTY;
        for (ItemStack stack : mc.player.getInventory()) {
            if (stack.isEmpty() || !names(wanted, Prices.name(stack))) continue;
            // "Goop Bait" also has "Goop" in it, so the longest name is the right one.
            if (found.isEmpty() || Prices.name(stack).length() > Prices.name(found).length()) found = stack;
        }
        if (found.isEmpty()) return;
        mc.gameRenderer.displayItemActivation(found.copyWithCount(1));
        wanted = "";
    }

    static boolean names(String message, String item) {
        int at = item.length() < 3 ? -1 : message.indexOf(item, message.indexOf("drop!") + 5);
        if (at < 0) return false;
        int end = at + item.length();
        return !Character.isLetter(message.charAt(at - 1)) && (end == message.length() || !Character.isLetter(message.charAt(end)));
    }
}
