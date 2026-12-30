package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;

final class MusicTest {
    private static String named(String app, String title, String artist) {
        Song song = Song.of(app, title, artist, "", true, 0, 0, 0);
        return song.artist() + " | " + song.title() + " | " + song.plainTitle();
    }

    @Test
    void tidiesUpWhatVideosAreCalled() {
        assertEquals("Some Band | Blue Door | Blue Door", named("firefox", "Blue Door", "Some Band - Topic"));
        assertEquals("Some Band | Blue Door | Blue Door", named("chrome.exe", "Some Band - Blue Door (Official Video)", "SomeBandVEVO"));
        assertEquals("Some Band | Blue Door ft. Ann | Blue Door", named("chromium", "Some Band - Blue Door ft. Ann [Official Music Video]", "Label Records"));
        assertEquals("Some Band | Blue Door | Blue Door", named("firefox", "Blue Door - Some Band", "Some Band"));
        assertEquals("Some Band | Blue Door - Radio Edit | Blue Door", named("firefox", "Blue Door - Radio Edit", "Some Band"));
        assertEquals("Some Band | Blue - Door | Blue - Door", named("Spotify.exe", "Blue - Door", "Some Band"));
        assertEquals("Some Band | Blue Door - Remastered 2011 | Blue Door", named("spotify", "Blue Door - Remastered 2011", "Some Band"));
        assertEquals("Some Band | (Official Video) | (Official Video)", named("firefox", "(Official Video)", "Some Band"));
    }

    @Test
    void knowsWhereTheSongIs() {
        Song song = Song.of("spotify", "Blue Door", "Some Band", "", true, 60_000, 65_000, 1000);
        assertEquals(62_000, song.position(3000));
        assertEquals(65_000, song.position(60_000));
        assertEquals(60_000, Song.of("spotify", "Blue Door", "Some Band", "", false, 60_000, 65_000, 1000).position(3000));
        Song silent = Song.of("spotify", "Blue Door", "Some Band", "", true, 0, 65_000, 2000);
        assertEquals(61_000, silent.after(song).position());
        assertEquals(0, silent.after(null).position());
        assertEquals("1:05 1:01:01", Song.time(65_900) + " " + Song.time(3_661_000));
    }

    @Test
    void readsTheBus() {
        JsonObject state = JsonParser.parseString("""
            {"PlaybackStatus":{"type":"s","data":"Playing"},"Position":{"type":"x","data":61500000},"Metadata":{"type":"a{sv}","data":{
            "mpris:length":{"type":"x","data":180000000},"mpris:artUrl":{"type":"s","data":"file:///tmp/a.png"},"xesam:artist":{"type":"as","data":["Some Band","Ann"]},"xesam:title":{"type":"s","data":"Blue Door"}}}}""").getAsJsonObject();
        assertEquals(new Song("Blue Door", "Some Band, Ann", "file:///tmp/a.png", true, 61_500, 180_000, 5), NowPlaying.fromBus("spotify", state, 5));
        state.remove("Position");
        state.getAsJsonObject("Metadata").getAsJsonObject("data").remove("mpris:length");
        assertEquals(0, NowPlaying.fromBus("spotify", state, 5).length());
        state.getAsJsonObject("Metadata").getAsJsonObject("data").remove("xesam:title");
        assertNull(NowPlaying.fromBus("spotify", state, 5));
    }

    @Test
    void readsWhatWindowsSays() {
        NowPlaying player = new NowPlaying();
        assertTrue(player.heard("COVER|QUJD", 5));
        assertTrue(player.heard("SONG|" + coded("Spotify.exe") + "|" + coded("Blue | Döor") + "|" + coded("Some Band") + "|1|61500|180000", 5));
        assertFalse(player.heard("At line:1 char:1", 5));
        // One line, and nothing that Windows would read as the end of it.
        assertFalse(NowPlaying.SCRIPT.contains("\n") || NowPlaying.SCRIPT.contains("\""));
    }

    private static String coded(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void findsTheRightCover() {
        var answer = JsonParser.parseString("""
            {"results":[{"artistName":"Another Band","trackName":"Blue Door","artworkUrl100":"https://a/100x100bb.jpg"},{"artistName":"Some Band & Ann","trackName":"Blue Door (feat. Ann)","artworkUrl100":"https://b/100x100bb.jpg"}]}""");
        assertEquals("https://b/300x300bb.jpg", Music.cover(answer, Song.of("spotify", "Blue Door", "Some Band", "", true, 0, 0, 0)));
        assertEquals("", Music.cover(answer, Song.of("spotify", "Red Door", "Some Band", "", true, 0, 0, 0)));
    }

    private static List<String> texts(List<Lyrics.Line> lines) {
        return lines.stream().map(line -> line.at() + " " + String.join("|", line.words().stream().map(Lyrics.Word::text).toList())).toList();
    }

    @Test
    void readsTheTimesOfLines() {
        List<Lyrics.Line> lines = Lyrics.read("[ti:Blue Door]\n[00:10.50] One two\n[00:20.00][01:00.00] Again\n[00:30.123]\n");
        assertEquals(List.of("10500 One |two", "20000 Again", "30123 ♪", "60000 Again"), texts(lines));
        // The second word starts after its share of the letters, and not only when the next line does.
        assertEquals(10_500 + 970 * 4 / 7, lines.getFirst().words().get(1).at());
        assertEquals(11_470, lines.getFirst().end());
    }

    @Test
    void readsTheTimesOfWords() {
        List<Lyrics.Line> lines = Lyrics.words("""
            version: '1.0'
            metadata:
              title: Blue Door
            lines:
            - text: It's 'one'
              start_ms: 1000
              end_ms: 2000
              words:
              - text: 'It''s '
                start_ms: 1100
              - text: '''one'''
                start_ms: 1500
                end_ms: 1900
            - text: ''
              start_ms: 2000
              end_ms: 5000
            - text: last
              start_ms: 5000
            plain: |-
              text: no
            """);
        assertEquals(List.of("1000 It's |'one'", "2000 ♪", "5000 last"), texts(lines));
        assertEquals(List.of(1100L, 1500L), lines.getFirst().words().stream().map(Lyrics.Word::at).toList());
        assertEquals(List.of(), Lyrics.words(""));
    }

    @Test
    void movesFromRowToRow() {
        List<Lyrics.Row> rows = Lyrics.rows(Lyrics.read("[00:10.00] one two three\n[00:20.00] abcdefghijkl\n[00:30.00] end"), 8, String::length);
        assertEquals(List.of("one two ", "three", "abcdefgh", "ijkl", "end"), rows.stream().map(row -> String.join("", row.parts().stream().map(Lyrics.Part::text).toList())).toList());
        assertEquals(List.of(0, 0, 1, 1, 2), rows.stream().map(Lyrics.Row::line).toList());
        assertEquals(-1, Lyrics.at(rows, 9_000));
        assertEquals(-0.5, Lyrics.at(rows, 10_000), 0.01);
        assertEquals(3.5, Lyrics.at(rows, 30_000), 0.01);
        assertEquals(4, Lyrics.at(rows, 90_000));
        assertEquals(-1, Lyrics.at(List.of(), 90_000));
        double before = -1;
        for (int ms = 9_000; ms < 31_000; ms += 5) {
            double at = Lyrics.at(rows, ms);
            assertTrue(at >= before && at - before < 0.1, "Jumps at " + ms);
            before = at;
        }
    }

    private static String best(String answer, double seconds) {
        return String.join(" ", texts(Lyrics.best(JsonParser.parseString(answer), seconds)));
    }

    @Test
    void picksTheRightRecording() {
        String answer = """
            [{"duration":300,"syncedLyrics":"[00:01.00]long"},{"duration":181,"syncedLyrics":null},{"duration":186,"syncedLyrics":"[00:01.00]near"},{"duration":183,"syncedLyrics":"[00:01.00]nearest"},{"duration":null,"syncedLyrics":"[00:01.00]unknown"},
            {"duration":184,"hasWordSync":true,"syncedLyrics":"[00:01.00]words","lyricsfile":"lines:\\n- text: words\\n  start_ms: 1000\\n  words:\\n  - text: wo\\n    start_ms: 1000\\n  - text: rds\\n    start_ms: 1200"}]""";
        assertEquals("1000 nearest", best(answer, 180));
        assertEquals("1000 wo|rds", best(answer, 182.5));
        assertEquals("1000 wo|rds", best(answer, 0));
        assertEquals("1000 long", best(answer, 299));
        assertEquals("1000 unknown", best(answer, 240));
        assertEquals("", best("{\"code\":404}", 180));
    }
}
