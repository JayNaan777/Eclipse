package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.lang.reflect.Method;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;

/** A right-click on a chat message copies it. */
final class CopyChat {
    /** Between the bottom of the chat and of the screen, fixed by Minecraft. */
    private static final int BELOW = 40;

    private Event<?> attached;

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof ChatScreen screen)) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenMouseEvents.allowMouseClick(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, click) -> LiveMod.ask("Copy chat", true, () -> click.button() != 1 || !copy(mc, click.x(), click.y())));
    }

    private static boolean copy(Minecraft mc, double x, double y) {
        GuiMessage message = Eclipse.CONFIG.on("copy_chat", true) ? at(mc, x, y) : null;
        if (message == null) return false;
        mc.keyboardHandler.setClipboard(Text.uncoloured(message.content().getString()));
        mc.gui.setOverlayMessage(Component.literal("Message copied").withColor(0xFFC46B), false);
        return true;
    }

    /** Where the chat ends on the right. */
    static int width(Minecraft mc) {
        return (int) read(mc.gui.getChat(), "getWidth") + 8;
    }

    /** The message at a spot on the screen, or null. */
    static GuiMessage at(Minecraft mc, double x, double y) {
        ChatComponent chat = mc.gui.getChat();
        double scale = ((Number) read(chat, "getScale")).doubleValue();
        List<?> lines = ServerText.read(ChatComponent.class, "trimmedMessages", chat) instanceof List<?> list ? list : List.of();
        int line = lineAt(y, mc.getWindow().getGuiScaledHeight(), scale, (int) read(chat, "getLineHeight"));
        if (line < 0 || line >= chat.getLinesPerPage() || x > width(mc)) return null;
        int at = line + (int) ServerText.read(ChatComponent.class, "chatScrollbarPos", chat);
        return at < lines.size() ? ((GuiMessage.Line) lines.get(at)).parent() : null;
    }

    /** Counted from the bottom, where the newest line is 0. */
    static int lineAt(double y, int screenHeight, double scale, int lineHeight) {
        return (int) Math.floor((Math.floor((screenHeight - BELOW) / scale) - y / scale) / lineHeight);
    }

    // Reflection, because a mixin accessor could not be updated live.
    private static Object read(ChatComponent chat, String name) {
        try {
            Method method = ChatComponent.class.getDeclaredMethod(name);
            method.setAccessible(true);
            return method.invoke(chat);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
