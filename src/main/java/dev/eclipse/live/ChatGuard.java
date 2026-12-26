package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Asks before a message goes to the public chat: send it again to confirm. */
final class ChatGuard {
    private static final long CONFIRM = 10_000;
    private static String confirmed = "";
    private static long until;

    private ChatGuard() {}

    /** For messages the player has already agreed to, such as Auto GG. */
    static void send(Minecraft mc, String message) {
        confirm(message);
        mc.player.connection.sendChat(message);
    }

    static boolean allow(Minecraft mc, String message) {
        if (!Eclipse.CONFIG.on("chat_guard", false)) return true;
        if (message.equals(confirmed) && System.nanoTime() / 1_000_000 < until) {
            confirmed = "";
            return true;
        }
        confirm(message);
        mc.gui.getChat().addClientSystemMessage(Component.literal("Not sent. For the public chat, send it again (arrow up, then Enter).").withStyle(ChatFormatting.GOLD));
        return false;
    }

    private static void confirm(String message) {
        confirmed = message;
        until = System.nanoTime() / 1_000_000 + CONFIRM;
    }
}
