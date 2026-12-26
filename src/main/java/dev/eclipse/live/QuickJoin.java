package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.util.Util;

/** A button on the title screen for the server you played on last. */
final class QuickJoin {
    private final ServerStatusPinger pinger = new ServerStatusPinger();
    private ServerData server;
    private Button button;

    void tick(Minecraft mc) {
        if (mc.level != null) {
            ServerData server = mc.getCurrentServer();
            if (server == null || server.ip.equals(Eclipse.CONFIG.get("quick_join.address", ""))) return;
            Eclipse.CONFIG.set("quick_join.address", server.ip);
            Eclipse.CONFIG.set("quick_join.name", server.name);
            Eclipse.CONFIG.save();
        } else if (mc.screen instanceof TitleScreen screen && Eclipse.CONFIG.on("quick_join", true)) {
            String address = Eclipse.CONFIG.get("quick_join.address", "");
            pinger.tick();
            // A new or resized screen starts with its own buttons only.
            var widgets = Screens.getWidgets(screen);
            if (address.isEmpty()) return;
            if (widgets.contains(button)) {
                if (server.players != null) label(mc, screen, server.name + " · " + server.players.online() + " online");
                return;
            }
            String name = Eclipse.CONFIG.get("quick_join.name", address);
            server = new ServerData(mc.font.plainSubstrByWidth(name, 120), address, ServerData.Type.OTHER);
            button = Button.builder(Component.empty(), pressed ->
                ConnectScreen.startConnecting(screen, mc, ServerAddress.parseString(address), new ServerData(name, address, ServerData.Type.OTHER), false, null))
                .bounds(0, 6, 0, 20).build();
            label(mc, screen, server.name);
            widgets.add(button);
            ping(mc, server);
        }
    }

    private void label(Minecraft mc, TitleScreen screen, String text) {
        button.setMessage(Component.literal("Join " + text));
        button.setWidth(mc.font.width(button.getMessage()) + 16);
        button.setX(screen.width - button.getWidth() - 6);
    }

    /** Asks how many are online, as the server list does. Without an answer the button only has the name. */
    private void ping(Minecraft mc, ServerData asked) {
        // Looking up the address can take seconds.
        Util.ioPool().execute(() -> {
            try {
                pinger.pingServer(asked, () -> {}, () -> {}, EventLoopGroupHolder.remote(mc.options.useNativeTransport()));
            } catch (Exception e) {
                // All of them, because a server that is down throws one the method does not declare, and that would crash the game.
                Eclipse.LOG.info("No answer from {}", asked.ip);
            }
        });
    }
}
