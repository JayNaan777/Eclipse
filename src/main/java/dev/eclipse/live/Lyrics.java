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
import java.text.Bidi;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lyrics with the time of each word, from lrclib.net, which is free and needs no account. Where it only knows those of the lines, the words get their share. */
final class Lyrics {
    record Word(long at, String text) {}

    /** The words have the spaces between them. The end is that of the last word. */
    record Line(long at, long end, List<Word> words) {}

    /** What lights up in one go. */
    record Part(String text, long at, long end) {}

    /** What fits next to each other. */
    record Row(int line, List<Part> parts) {
        long at() {
            return parts.getFirst().at;
        }
    }

    private static final Pattern STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2}(?:\\.\\d{1,3})?)]");
    /** Another recording would run away from the song. */
    private static final double NEARLY = 15;
    /** It is the same recording. */
    private static final double SAME = 2;
    private static final Pattern FILE = Pattern.compile("((?: |-){2,4})(text|start_ms|end_ms): (.*)");
    /** How long one letter is sung, in ms. */
    private static final long LETTER = 110;
    private static final long PAUSE = 200;
    /** How long it takes to move on to the next row, in ms. */
    private static final int SLIDE = 450;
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
            return List.of();
        }).thenAccept(found);
    }

    private static String encoded(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    /** With times, and of the recording that is as long as this one. Of those that are the same, one that knows the words. */
    static List<Line> best(JsonElement answer, double seconds) {
        if (!(answer instanceof JsonArray all)) return List.of();
        return all.asList().stream().map(JsonElement::getAsJsonObject)
            .filter(one -> !Market.text(one, "syncedLyrics").isEmpty() && (seconds <= 0 || away(one, seconds) <= NEARLY))
            .min(Comparator.comparing((JsonObject one) -> !Market.text(one, "hasWordSync").equals("true") || seconds > 0 && away(one, seconds) > SAME).thenComparingDouble(one -> seconds <= 0 ? 0 : away(one, seconds)))
            .map(one -> {
                List<Line> words = words(Market.text(one, "lyricsfile"));
                return words.isEmpty() ? read(Market.text(one, "syncedLyrics")) : words;
            }).orElse(List.of());
    }

    private static double away(JsonObject one, double seconds) {
        return one.has("duration") && !one.get("duration").isJsonNull() ? Math.abs(one.get("duration").getAsDouble() - seconds) : NEARLY;
    }

    static List<Line> read(String text) {
        List<Word> lines = new ArrayList<>();
        for (String line : text.split("\n")) {
            Matcher stamp = STAMP.matcher(line);
            // A line that is sung more than once can have more than one time.
            String words = stamp.replaceAll("").strip();
            stamp.reset();
            while (stamp.find()) lines.add(new Word(Long.parseLong(stamp.group(1)) * 60_000 + Math.round(Double.parseDouble(stamp.group(2)) * 1000), words));
        }
        lines.sort(Comparator.comparingLong(Word::at));
        List<Line> all = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) all.add(shared(lines.get(i).at, i + 1 < lines.size() ? lines.get(i + 1).at : Long.MAX_VALUE, lines.get(i).text));
        return all;
    }

    // shortcut: YAML, but only the way this site writes it, use a real reader when it changes
    /** The site's own kind of file, which can have the time of each word. */
    static List<Line> words(String file) {
        List<Line> all = new ArrayList<>();
        String text = null;
        long at = 0;
        long end = 0;
        List<Word> words = new ArrayList<>();
        boolean inside = false;
        for (String line : (file + "\nend").split("\n")) {
            Matcher found = FILE.matcher(line);
            boolean next = !line.startsWith(" ");
            if (inside && next && text != null) {
                all.add(words.isEmpty() || isRightToLeft(text) ? shared(at, end, text) : new Line(at, end == Long.MAX_VALUE ? words.getLast().at + PAUSE + LETTER * words.getLast().text.length() : end, words));
                text = null;
            }
            if (next && !line.startsWith("-")) inside = line.equals("lines:");
            if (!inside || !found.matches()) continue;
            String value = found.group(3);
            switch (found.group(1).length() + found.group(2)) {
                case "2text" -> {
                    if (!next) continue;
                    text = unquoted(value);
                    words = new ArrayList<>();
                    end = Long.MAX_VALUE;
                }
                case "2start_ms" -> at = Long.parseLong(value);
                case "2end_ms" -> end = Long.parseLong(value);
                case "4text" -> words.add(new Word(at, unquoted(value)));
                case "4start_ms" -> words.add(new Word(Long.parseLong(value), words.removeLast().text));
                default -> {}
            }
        }
        return all;
    }

    private static String unquoted(String value) {
        if (value.length() > 1 && value.startsWith("'")) return value.substring(1, value.length() - 1).replace("''", "'");
        if (value.length() > 1 && value.startsWith("\"")) return value.substring(1, value.length() - 1).replace("\\\"", "\"");
        return value;
    }

    /** A line without the times of its words, up to the next one. */
    private static Line shared(long at, long next, String text) {
        if (text.isBlank()) return new Line(at, next, List.of(new Word(at, "♪")));
        // There can be a long pause before the next line, in which nobody sings.
        long end = Math.min(Math.max(at, next), at + PAUSE + LETTER * text.length());
        if (isRightToLeft(text)) return new Line(at, end, List.of(new Word(at, text)));
        List<Word> words = new ArrayList<>();
        int gone = 0;
        for (String word : text.split("(?<=\\s)(?=\\S)")) {
            words.add(new Word(at + (end - at) * gone / text.length(), word));
            gone += word.length();
        }
        return new Line(at, end, words);
    }

    // shortcut: those light up as a whole, because their pieces go next to each other the other way round
    static boolean isRightToLeft(String text) {
        return Bidi.requiresBidi(text.toCharArray(), 0, text.length());
    }

    /** Lines that are too long go on in the next row. */
    static List<Row> rows(List<Line> lines, int most, ToIntFunction<String> width) {
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            List<Word> words = lines.get(i).words;
            List<Part> parts = new ArrayList<>();
            int x = 0;
            for (int w = 0; w < words.size(); w++) {
                String rest = words.get(w).text;
                long at = words.get(w).at;
                long end = Math.max(at, w + 1 < words.size() ? words.get(w + 1).at : lines.get(i).end);
                while (!rest.isEmpty()) {
                    int fits = rest.length();
                    if (x + width.applyAsInt(rest.stripTrailing()) > most) {
                        if (x > 0) {
                            rows.add(new Row(i, parts));
                            parts = new ArrayList<>();
                            x = 0;
                            continue;
                        }
                        // One word that is longer than a row, or a whole line from right to left.
                        while (rest.codePointCount(0, fits) > 1 && width.applyAsInt(rest.substring(0, fits)) > most) fits = rest.offsetByCodePoints(fits, -1);
                        int space = rest.lastIndexOf(' ', fits - 1);
                        if (space > 0) fits = space + 1;
                    }
                    String part = rest.substring(0, fits);
                    long till = at + (end - at) * fits / rest.length();
                    parts.add(new Part(part, at, till));
                    x += width.applyAsInt(part);
                    rest = rest.substring(fits);
                    at = till;
                }
            }
            if (!parts.isEmpty()) rows.add(new Row(i, parts));
        }
        return rows;
    }

    /** The row that is sung then, with parts of it on the way from one to the next. It is -1 before the first. */
    static double at(List<Row> rows, double ms) {
        // It is half way there when the next one starts.
        double soon = ms + SLIDE / 2.0;
        int row = -1;
        while (row + 1 < rows.size() && rows.get(row + 1).at() <= soon) row++;
        if (row < 0) return row;
        long next = row + 1 < rows.size() ? rows.get(row + 1).at() - rows.get(row).at() : SLIDE;
        return row - 1 + Stage.smooth((float) (soon - rows.get(row).at()), 0, Math.clamp(next, 1, SLIDE));
    }
}
