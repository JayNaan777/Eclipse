package dev.eclipse.live;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;

/** Your friends, from the server's own list. It comes line by line, and nobody has to see it in chat when Eclipse asked. */
final class Friends {
    /** The place is empty for somebody who is offline. */
    record Friend(String name, String place) {}

    private static final Pattern RULE = Pattern.compile("[-=▬]{10,}");
    private static final Pattern HEADER = Pattern.compile("Friends \\((\\d+)\\)");
    private static final Pattern ENTRY = Pattern.compile("(?:\\[[^\\]]*] ?)*(\\w{1,16})(?:\\s+\\W{1,3})?\\s+is (?:in (.+?)|currently offline)\\.?");
    private static final long REPLY = 4000;

    /** Null until the first list is there. */
    private List<Friend> all;
    private List<Friend> coming;
    private long asked = -REPLY;
    private Object server;

    /** Those who are online first. Null while it is not known. */
    List<Friend> all() {
        return all;
    }

    /** Without having to ask for them: the first time on a server, this does. */
    Set<String> names(Minecraft mc) {
        if (all == null && Market.isDragSim(mc) && server != mc.player.connection) {
            server = mc.player.connection;
            ask(mc);
        }
        return all == null ? Set.of() : all.stream().map(Friend::name).collect(Collectors.toSet());
    }

    void ask(Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        if (mc.player == null || now - asked < REPLY) return;
        start(now);
        mc.player.connection.sendCommand("f list");
    }

    void start(long now) {
        asked = now;
        coming = null;
    }

    /** Whether this is a part of the list we asked for. */
    boolean isAnswer(String message, long now) {
        if (now - asked >= REPLY) return false;
        boolean ours = false;
        for (String line : message.split("\n")) ours |= read(Text.uncoloured(line).strip(), now);
        return ours;
    }

    private boolean read(String line, long now) {
        if (RULE.matcher(line).matches()) {
            // There is one before the list too.
            if (coming == null) return true;
            all = coming.stream().sorted(Comparator.comparing((Friend friend) -> friend.place.isEmpty())).toList();
            asked = now - REPLY;
            return true;
        }
        if (HEADER.matcher(line).matches()) {
            coming = new ArrayList<>();
            return true;
        }
        Matcher entry = ENTRY.matcher(line);
        if (coming == null || !entry.matches()) return false;
        coming.add(new Friend(entry.group(1), entry.group(2) == null ? "" : entry.group(2)));
        return true;
    }
}
