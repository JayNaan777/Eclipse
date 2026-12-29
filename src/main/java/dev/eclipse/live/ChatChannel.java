package dev.eclipse.live;

import java.util.Locale;
import java.util.regex.Pattern;

/** The chat that what you type goes to, and the way into another one. */
final class ChatChannel {
    private static final Pattern NOW_IN = Pattern.compile("(?i)\\W*(?:you are now (?:chatting |talking )?in (?:the )?(\\w+)(?: chat)?(?: channel)?\\W*|(party|global|guild|instance) chat enabled\\b.*)");
    private static final long REPLY = 3000;

    /** Empty until the server names it. */
    private String current = "";
    private String wanted = "";
    private String asked = "";
    private int tries;
    private long until;
    private String failed = "";

    /** The chat a server message says you are in now, or an empty text. */
    static String named(String line) {
        var found = NOW_IN.matcher(line);
        if (!found.matches()) return "";
        String name = (found.group(1) == null ? found.group(2) : found.group(1)).toLowerCase(Locale.ROOT);
        return name.matches("all|public") ? "global" : name;
    }

    void want(String channel) {
        wanted = channel;
        tries = 0;
        failed = "";
    }

    void chat(String line) {
        String name = named(line);
        if (name.isEmpty()) return;
        current = name;
        asked = "";
    }

    /** Whether the server has yet to answer a switch of ours. */
    boolean waiting() {
        return !asked.isEmpty();
    }

    /** Whether what you type can be read by everyone. */
    boolean isPublic() {
        return current.isEmpty() || current.equals("global") || !wanted.isEmpty();
    }

    /** The chat to ask the server for now, or an empty text. */
    String next(long now) {
        if (waiting() && now < until) return "";
        boolean ignored = asked.equals(wanted);
        asked = "";
        if (wanted.isEmpty()) return "";
        // The commands switch back when you were in that chat already, so the second try puts that right.
        if (current.equals(wanted) || ignored || tries == 2) {
            if (!current.equals(wanted)) failed = wanted;
            wanted = "";
            return "";
        }
        tries++;
        until = now + REPLY;
        return asked = wanted;
    }

    /** The chat you could not get into, once. */
    String failed() {
        String name = failed;
        failed = "";
        return name;
    }
}
