package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;

/** Point at a chat message to see when it came. */
final class ChatTimes {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int TICK = 50;

    private Event<?> attached;

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof ChatScreen screen)) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenEvents.afterExtract(screen);
        if (event == attached) return;
        attached = event;
        event.register((current, g, mouseX, mouseY, delta) -> LiveMod.guard("Chat times", () -> draw(g, mc, mouseX, mouseY)));
    }

    private static void draw(GuiGraphicsExtractor g, Minecraft mc, int x, int y) {
        GuiMessage message = Eclipse.CONFIG.on("chat_times", true) ? CopyChat.at(mc, x, y) : null;
        if (message == null) return;
        String time = CLOCK.format(came(LocalTime.now(), mc.gui.getGuiTicks() - message.addedTime()));
        int left = CopyChat.width(mc) + 4;
        g.fill(left, y - 6, left + mc.font.width(time) + 8, y + 6, 0xE0101018);
        g.text(mc.font, time, left + 4, y - 4, 0xFFFFC46B);
    }

    // shortcut: counts back in game ticks, so it is a little off after the game froze or was paused
    static LocalTime came(LocalTime now, int ticks) {
        return now.minusNanos(ticks * TICK * 1_000_000L);
    }
}
