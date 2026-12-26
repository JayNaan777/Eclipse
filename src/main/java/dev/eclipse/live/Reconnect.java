package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

/** Joins the last server again after the connection is lost. */
final class Reconnect {
    private static final int TRIES = 5;
    /** A restart can take a while, and nobody is there to click. */
    private static final int AFK_TRIES = 25;
    /** Then a person has to decide, or two of your games would throw each other out forever. */
    private static final Pattern FINAL = Pattern.compile("(?i)\\bban|blacklist|whitelist|another location|already (?:connected|logged|online)|outdated|version|you were kicked");

    private ServerData server;
    private DisconnectedScreen seen;
    private Button button;
    private long at;
    private int tries;

    void tick(Minecraft mc, boolean afk) {
        if (mc.level != null) {
            server = mc.getCurrentServer();
            // Only a connection that holds makes up for the failed ones.
            if (mc.player != null && mc.player.tickCount > 600) tries = 0;
        }
        if (!(mc.screen instanceof DisconnectedScreen screen)) return;
        long now = System.nanoTime() / 1_000_000;
        if (screen != seen) {
            seen = screen;
            button = null;
            if (server == null || tries >= (afk ? AFK_TRIES : TRIES) || !afk && !Eclipse.CONFIG.on("reconnect", false) || isFinal(screen.getNarrationMessage().getString())) return;
            at = now + wait(tries++);
            button = Button.builder(Component.empty(), pressed -> {
                button = null;
                pressed.setMessage(Component.literal("Stopped"));
                pressed.active = false;
            }).bounds(screen.width / 2 - 100, screen.height - 28, 200, 20).build();
        }
        if (button == null) return;
        var widgets = Screens.getWidgets(screen);
        if (!widgets.contains(button)) widgets.add(button);
        button.setMessage(Component.literal("Joining again in " + Math.max(0, (at - now + 999) / 1000) + " s, click to stop"));
        if (now >= at) ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(server.ip), server, false, null);
    }

    /** Longer every time: 10, 20, 40, 80, and from then on 160 seconds. */
    static long wait(int tries) {
        return 10_000L << Math.min(tries, 4);
    }

    static boolean isFinal(String reason) {
        return FINAL.matcher(reason).find();
    }
}
