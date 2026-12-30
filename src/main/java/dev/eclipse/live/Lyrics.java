package dev.eclipse.live;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.eclipse.Eclipse;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lyrics with the time of each line, from lrclib.net, which is free and needs no account. */
final class Lyrics {
    record Line(long at, String text) {}

    private static final Pattern STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2}(?:\\.\\d{1,3})?)]");
    /** Another recording would run away from the song. */
    private static final double NEARLY = 15;
    /** Only a test changes it. */
    private static String url = "https://lrclib.net/api/search?";

    private Lyrics() {}

    /** Gives an empty list when there are none. On another thread. */
    static void find(Song song, Consumer<List<Line>> found) {
        ask("track_name=" + encoded(song.plainTitle()) + "&artist_name=" + encoded(song.artist()), song, lines -> {
            if (lines.isEmpty()) ask("q=" + encoded((song.plainTitle() + " " + song.artist()).strip()), song, found);
            else found.accept(lines);
        });
    }

    private static void ask(String question, Song song, Consumer<List<Line>> found) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url + question)).timeout(Duration.ofSeconds(20)).build();
        Market.HTTP.sendAsync(request, BodyHandlers.ofString()).thenApply(answer -> best(JsonParser.parseString(answer.body()), song.length() / 1000.0)).exceptionally(e -> {
            Eclipse.LOG.warn("Could not get lyrics: {}", e.toString());
            return "";
        }).thenAccept(text -> found.accept(read(text)));
    }

    private static String encoded(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    /** With times, and of the recording that is as long as this one. */
    static String best(JsonElement answer, double seconds) {
        if (!(answer instanceof JsonArray all)) return "";
        return all.asList().stream().map(JsonElement::getAsJsonObject)
            .filter(one -> one.has("syncedLyrics") && !one.get("syncedLyrics").isJsonNull() && (seconds <= 0 || away(one, seconds) <= NEARLY))
            .min(Comparator.comparingDouble(one -> seconds <= 0 ? 0 : away(one, seconds))).map(one -> one.get("syncedLyrics").getAsString()).orElse("");
    }

    private static double away(JsonObject one, double seconds) {
        return one.has("duration") && !one.get("duration").isJsonNull() ? Math.abs(one.get("duration").getAsDouble() - seconds) : NEARLY;
    }

    static List<Line> read(String text) {
        List<Line> lines = new ArrayList<>();
        for (String line : text.split("\n")) {
            Matcher stamp = STAMP.matcher(line);
            // A line that is sung more than once can have more than one time.
            String words = stamp.replaceAll("").strip();
            stamp.reset();
            while (stamp.find()) lines.add(new Line(Long.parseLong(stamp.group(1)) * 60_000 + Math.round(Double.parseDouble(stamp.group(2)) * 1000), words));
        }
        lines.sort(Comparator.comparingLong(Line::at));
        return lines;
    }

    /** The one that is sung then, or -1 before the first. */
    static int at(List<Line> lines, long ms) {
        int line = -1;
        while (line + 1 < lines.size() && lines.get(line + 1).at <= ms) line++;
        return line;
    }
}
