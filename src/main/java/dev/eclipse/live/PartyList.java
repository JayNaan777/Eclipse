package dev.eclipse.live;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;

/** Who is in your party, from what the server says about it. Only the server's own list has everyone, so it is asked for when that is not enough. */
final class PartyList {
    private static final String WHO = "(?:\\[[^\\]]*] ?)?(\\w{1,16})(?: \\W{1,3})?";
    private static final String HEADER = "Party Members (";
    private static final String NONE = "You are not in a party.";
    private static final Pattern ROLE = Pattern.compile("Party (Leader|Moderators?|Members?): (.*)");
    private static final Pattern JOINED = Pattern.compile(WHO + " joined the party\\.?");
    private static final Pattern LEFT = Pattern.compile(WHO + " (?:has left|left|(?:has been|was) (?:removed|kicked) from) the party\\b.*");
    private static final Pattern MOVED = Pattern.compile("The party was transferred to " + WHO + " (?:by|because) .*");
    private static final Pattern RANKED = Pattern.compile(WHO + " has (?:promoted|demoted) .*");
    private static final Pattern OVER = Pattern.compile("You (?:left the party\\b|(?:have been|were) (?:kicked|removed) from the party\\b|are not in a party\\b).*|(?:" + WHO + "|The party) (?:has disbanded the party|was disbanded|has been disbanded)\\b.*");
    private static final long SETTLE = 2000;
    private static final long REPLY = 4000;

    private final Set<String> members = new LinkedHashSet<>();
    private final Set<String> moderators = new HashSet<>();
    private String leader = "";
    private boolean listing;
    /** The list has to be asked for. */
    private boolean unsure = true;
    private long askFrom = -1;
    private long asked = -REPLY;

    void chat(String message, String me) {
        for (String line : message.split("\n")) read(Text.plain(line), me);
    }

    /** Who the server says came in, or an empty text. */
    static String joined(String message, String me) {
        return message.lines().map(line -> JOINED.matcher(Text.plain(line))).filter(Matcher::matches).map(found -> found.group(1)).filter(name -> !name.equals(me)).findFirst().orElse("");
    }

    private void read(String line, String me) {
        if (line.isEmpty() || line.matches("[-=]{5,}")) return;
        if (line.startsWith(HEADER)) {
            clear();
            listing = true;
            return;
        }
        Matcher found = ROLE.matcher(line);
        if (listing && found.matches()) {
            for (String name : found.group(2).replaceAll("\\[[^\\]]*]", " ").split("\\W+")) if (!name.isEmpty()) {
                members.add(name);
                if (found.group(1).equals("Leader")) leader = name;
                if (found.group(1).startsWith("Moderator")) moderators.add(name);
            }
            return;
        }
        listing = false;
        if ((found = JOINED.matcher(line)).matches()) {
            // The message does not say who was in it before.
            if (found.group(1).equals(me)) clear();
            if (members.isEmpty()) {
                unsure = true;
                members.add(me);
            }
            members.add(found.group(1));
        } else if (OVER.matcher(line).matches()) {
            clear();
        } else if ((found = LEFT.matcher(line)).matches()) {
            if (found.group(1).equals(me)) clear();
            else members.remove(found.group(1));
        } else if ((found = MOVED.matcher(line)).matches()) {
            leader = found.group(1);
            // The old leader has another rank now, and only the list tells which.
            unsure = true;
        } else if (RANKED.matcher(line).matches()) {
            unsure = true;
        }
    }

    private void clear() {
        members.clear();
        moderators.clear();
        leader = "";
        unsure = false;
    }

    /** Whether to ask the server for the list now. */
    boolean asks(long now) {
        if (!unsure) askFrom = -1;
        else if (askFrom < 0) askFrom = now + SETTLE;
        if (!unsure || now < askFrom || now - asked < REPLY) return false;
        unsure = false;
        asked = now;
        return true;
    }

    /** Whether this is the list we asked for, which nobody has to see in chat. */
    boolean isAnswer(String message, long now) {
        if (now - asked >= REPLY || !message.contains(HEADER) && message.lines().noneMatch(line -> Text.plain(line).equals(NONE))) return false;
        // When each line is a message of its own, the rest would stay in chat without its first line.
        if (message.contains(HEADER) && !message.contains("\n")) return false;
        asked = now - REPLY;
        return true;
    }

    /** For the tile, one name on each line. Empty without a party. */
    String shown(Minecraft mc) {
        if (mc.player != null && Market.isDragSim(mc) && asks(System.nanoTime() / 1_000_000)) mc.player.connection.sendCommand("p list");
        return lines();
    }

    /** The server says what came of it, but not always who has which rank now. */
    void run(Minecraft mc, String command) {
        if (mc.player == null) return;
        mc.player.connection.sendCommand("p " + command);
        ask();
    }

    void ask() {
        unsure = true;
        askFrom = -1;
    }

    Set<String> members() {
        return members;
    }

    /** Leader, Moderator or Member. */
    String rank(String name) {
        return name.equals(leader) ? "Leader" : moderators.contains(name) ? "Moderator" : "Member";
    }

    boolean isLeader(String name) {
        return leader.equals(name);
    }

    /** Whether the server lets this player invite. Yes without a party, and until the list says otherwise. */
    boolean mayInvite(String name) {
        return leader.isEmpty() || !rank(name).equals("Member");
    }

    /** Everybody else asks in the party chat, where the leader's Eclipse does it. */
    void invite(Minecraft mc, String name) {
        if (mayInvite(mc.getUser().getName())) run(mc, "invite " + name);
        else if (mc.player != null) mc.player.connection.sendCommand("pc !invite " + name);
    }

    String lines() {
        return members.stream().map(name -> rank(name).equals("Member") ? name : name + " (" + rank(name).toLowerCase(Locale.ROOT) + ")").collect(Collectors.joining("\n"));
    }
}
