package dev.eclipse.live;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What some program plays: times in ms, and when that was so. A length of 0 is not known. */
record Song(String title, String artist, String cover, boolean playing, long position, long length, long at) {
    private static final Pattern NOISE = Pattern.compile("(?i)\\s*[(\\[][^)\\]]*\\b(?:official|video|audio|lyrics?|visuali[sz]er|music|clip|mv|hd|hq|4k|remaster(?:ed)?|explicit)\\b[^)\\]]*[)\\]]");
    private static final Pattern VERSION = Pattern.compile("(?i).*\\b(?:remaster(?:ed)?|remix|edit|version|live|mix|acoustic|deluxe|mono|stereo)\\b.*");
    private static final Pattern GUESTS = Pattern.compile("(?i)\\s*[(\\[]?\\b(?:feat|ft)\\b\\.?.*");

    /** Videos are called "Artist - Song (Official Video)" and come from a channel, not from an artist. */
    static Song of(String app, String title, String artist, String cover, boolean playing, long position, long length, long at) {
        boolean topic = artist.endsWith(" - Topic");
        String by = artist.replaceFirst("(?:(?: - Topic)|VEVO)$", "").strip();
        String name = NOISE.matcher(title).replaceAll("").strip();
        if (name.isEmpty()) name = title.strip();
        int dash = name.indexOf(" - ");
        if (dash > 0 && !topic && !app.toLowerCase(Locale.ROOT).contains("spotify")) {
            String left = name.substring(0, dash).strip();
            String right = name.substring(dash + 3).strip();
            if (!right.isEmpty() && isSame(left, by) || !by.isEmpty() && !isSame(right, by) && !VERSION.matcher(right).matches()) {
                by = left;
                name = right;
            } else if (!by.isEmpty() && isSame(right, by)) {
                name = left;
            }
        }
        return new Song(name, by, cover, playing, position, Math.max(0, length), at);
    }

    private static boolean isSame(String one, String other) {
        String a = letters(one);
        String b = letters(other);
        return !a.isEmpty() && !b.isEmpty() && (a.contains(b) || b.contains(a));
    }

    private static String letters(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }

    /** As the lyrics know it, without guests and versions. */
    String plainTitle() {
        String plain = GUESTS.matcher(title).replaceFirst("");
        Matcher version = Pattern.compile(" - (.*)$").matcher(plain);
        if (version.find() && VERSION.matcher(version.group(1)).matches()) plain = plain.substring(0, version.start());
        return plain.isBlank() ? title : plain.strip();
    }

    boolean isSameAs(Song other) {
        return other != null && title.equals(other.title) && artist.equals(other.artist);
    }

    /** Some browsers never tell the time. Then it goes on from when Eclipse first saw the song. */
    Song after(Song before) {
        return playing && position == 0 && isSameAs(before) ? new Song(title, artist, cover, true, before.position(at), length, at) : this;
    }

    long position(long now) {
        long there = playing ? position + now - at : position;
        return Math.max(0, length > 0 ? Math.min(there, length) : there);
    }

    static String time(long ms) {
        long seconds = ms / 1000;
        return seconds < 3600 ? "%d:%02d".formatted(seconds / 60, seconds % 60) : "%d:%02d:%02d".formatted(seconds / 3600, seconds / 60 % 60, seconds % 60);
    }
}
