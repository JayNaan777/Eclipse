package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/** Party invites and trade requests: a banner, and one key that says yes to the newest one. */
final class Invites {
    static final String KEY = "accept_key";
    private static final String NONE = "";
    /** A whole line, so nobody can set it off by writing the words. */
    private static final Pattern PARTY = Pattern.compile("(?m)^\\W*(?:\\[[^]]*] ?)*(\\w{1,16})(?: [^\\w\\s]{1,3})? has invited you to join their party!\\W*$");
    /** The server gives a party invite this long. A later press does nothing. */
    private static final long LASTS = 60_000;

    /** Without a slash. Empty when there is nothing to accept. */
    private String command = NONE;
    private long ends;
    private boolean held;

    /** Who wants you in their party, or an empty text. */
    static String party(String line) {
        Matcher asked = PARTY.matcher(line);
        return asked.find() ? asked.group(1) : NONE;
    }

    /** The command that a click on the message runs, without a slash, or an empty text. */
    static String click(Component message) {
        Optional<String> run = message.visit((style, text) -> run(style), Style.EMPTY);
        return run.orElse(NONE);
    }

    private static Optional<String> run(Style style) {
        return style.getClickEvent() instanceof ClickEvent.RunCommand click ? Optional.of(click.command().replaceFirst("^/", "")) : Optional.empty();
    }

    /** What the banner says, or an empty text. */
    String chat(Component message, String plain, long now) {
        String host = party(plain);
        String trader = EventAlerts.trade(plain);
        if (host.isEmpty() && trader.isEmpty()) return NONE;
        offer(host, click(message), now);
        if (!Eclipse.CONFIG.on(host.isEmpty() ? "trade_alert" : "party_alert", true)) return NONE;
        String hint = Eclipse.CONFIG.on(KEY, false) && !command.isEmpty() ? " " + Keys.shown(Eclipse.CONFIG.get(KEY + ".key", "Y")) + " accepts" : "";
        return (host.isEmpty() ? "Trade with " + trader : "Party with " + host) + "?" + hint;
    }

    /** Remembers the newest one. The host is empty for a trade. */
    void offer(String host, String click, long now) {
        // shortcut: a trade request without a click has no known command, add it once DragSim's is known
        command = click.isEmpty() && !host.isEmpty() ? "p accept " + host : click;
        ends = now + LASTS;
    }

    /** What to send now, once per invite. */
    String press(boolean down, long now) {
        boolean pressed = down && !held;
        held = down;
        if (!pressed || now > ends) return NONE;
        String accepted = command;
        command = NONE;
        return accepted;
    }

    void tick(Minecraft mc) {
        if (mc.player == null) return;
        boolean down = Eclipse.CONFIG.on(KEY, false) && mc.screen == null && Keys.down(mc, KEY + ".key", "Y");
        String accepted = press(down, System.nanoTime() / 1_000_000);
        if (!accepted.isEmpty()) mc.player.connection.sendCommand(accepted);
    }
}
