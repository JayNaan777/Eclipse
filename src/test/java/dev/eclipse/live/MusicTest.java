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

    @Test
    void followsTheLyrics() {
        List<Lyrics.Line> lines = Lyrics.read("[ti:Blue Door]\n[00:10.50] One\n[00:20.00][01:00.00] Again\n[00:30.123]\n");
        assertEquals(List.of(new Lyrics.Line(10_500, "One"), new Lyrics.Line(20_000, "Again"), new Lyrics.Line(30_123, ""), new Lyrics.Line(60_000, "Again")), lines);
        assertEquals(-1, Lyrics.at(lines, 10_000));
        assertEquals(0, Lyrics.at(lines, 10_500));
        assertEquals(3, Lyrics.at(lines, 90_000));
        assertEquals(-1, Lyrics.at(List.of(), 90_000));
    }

    @Test
    void picksTheRightRecording() {
        var answer = JsonParser.parseString("""
            [{"duration":300,"syncedLyrics":"long"},{"duration":181,"syncedLyrics":null},{"duration":186,"syncedLyrics":"near"},{"duration":183,"syncedLyrics":"nearest"},{"duration":null,"syncedLyrics":"unknown"}]""");
        assertEquals("nearest", Lyrics.best(answer, 180));
        assertEquals("long", Lyrics.best(answer, 0));
        assertEquals("unknown", Lyrics.best(answer, 240));
        assertEquals("", Lyrics.best(JsonParser.parseString("{\"code\":404}"), 180));
    }
}
