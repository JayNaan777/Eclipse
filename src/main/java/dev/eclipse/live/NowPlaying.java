package dev.eclipse.live;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.eclipse.Eclipse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.ProcessBuilder.Redirect;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

/**
 * The song your computer plays, whatever program or website it comes from: Linux and Windows both keep track of it for their media keys.
 * Asks on a thread of its own, and only as long as somebody wants to know.
 */
final class NowPlaying {
    private static final long EVERY = 1000;
    private static final long WANTED = 5000;
    private static final long RETRY = 30_000;
    private static final String BUS = "org.mpris.MediaPlayer2.";

    /** In one line and without double quotes, so that Windows passes it on as it is. PowerShell ends with the game. */
    static final String SCRIPT = """
        $ErrorActionPreference = 'Stop';
        Add-Type -AssemblyName System.Runtime.WindowsRuntime;
        $Manager = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime];
        $About = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime];
        $Stream = [Windows.Storage.Streams.IRandomAccessStreamWithContentType,Windows.Storage.Streams,ContentType=WindowsRuntime];
        $Bytes = [Windows.Storage.Streams.IInputStream,Windows.Storage.Streams,ContentType=WindowsRuntime];
        $Picture = [Windows.Storage.Streams.IRandomAccessStreamReference,Windows.Storage.Streams,ContentType=WindowsRuntime];
        $asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' } | Select-Object -First 1;
        function Await($operation, $type) { $task = $asTask.MakeGenericMethod($type).Invoke($null, @($operation)); if (-not $task.Wait(3000)) { throw 'No answer' }; $task.Result };
        function Coded($text) { [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes([string]$text)) };
        function Say($line) { [Console]::Out.WriteLine($line); [Console]::Out.Flush() };
        $sessions = Await ($Manager::RequestAsync()) $Manager;
        $last = ''; $sent = ''; $turns = 0;
        while (Get-Process -Id $env:ECLIPSE_GAME -ErrorAction SilentlyContinue) {
            try {
                $session = $null;
                foreach ($one in $sessions.GetSessions()) { if (-not $session -and [string]$one.GetPlaybackInfo().PlaybackStatus -eq 'Playing') { $session = $one } };
                if (-not $session) { $session = $sessions.GetCurrentSession() };
                if (-not $session) { Say 'NONE' } else {
                    $song = Await ($session.TryGetMediaPropertiesAsync()) $About;
                    $time = $session.GetTimelineProperties();
                    $playing = [string]$session.GetPlaybackInfo().PlaybackStatus -eq 'Playing';
                    $at = $time.Position.TotalMilliseconds;
                    if ($playing -and $time.LastUpdatedTime.Year -gt 2000) { $at += ([DateTimeOffset]::UtcNow - $time.LastUpdatedTime).TotalMilliseconds };
                    $key = $song.Title + '|' + $song.Artist;
                    if ($key -ne $last) { $last = $key; $turns = 0 };
                    $turns++;
                    if ($turns -eq 1 -or $turns -eq 4) {
                        $picture = '';
                        try {
                            if ($song.Thumbnail) {
                                $open = Await ($Picture.GetMethod('OpenReadAsync').Invoke($song.Thumbnail, @())) $Stream;
                                $from = [System.IO.WindowsRuntimeStreamExtensions].GetMethod('AsStreamForRead', [Type[]]@($Bytes)).Invoke($null, @($open));
                                $to = New-Object System.IO.MemoryStream;
                                $from.CopyTo($to);
                                $from.Dispose();
                                $picture = [Convert]::ToBase64String($to.ToArray())
                            }
                        } catch { Say ('NOTE|' + (Coded $_)) };
                        if ($picture -ne $sent -or $turns -eq 1) { $sent = $picture; Say ('COVER|' + $picture) }
                    };
                    Say ((@('SONG', (Coded $session.SourceAppUserModelId), (Coded $song.Title), (Coded $song.Artist), [int]$playing, [long]$at, [long]($time.EndTime - $time.StartTime).TotalMilliseconds) -join '|'))
                }
            } catch { Say ('ERROR|' + (Coded $_)) };
            Start-Sleep -Milliseconds 1000
        }
        """.replaceAll("\\s*\n\\s*", " ").strip();

    private volatile Song song;
    private volatile String problem = "";
    private volatile long wanted;
    private Thread reader;
    private long started = -RETRY;
    /** Of the song on Windows, as a data link. */
    private String cover = "";

    /** Null when nothing plays. Has to be asked again and again. */
    Song song() {
        long now = now();
        wanted = now;
        if ((reader == null || !reader.isAlive()) && now - started > (problem.isEmpty() ? EVERY : RETRY)) {
            started = now;
            reader = Thread.ofPlatform().daemon().name("Eclipse music").start(this::read);
        }
        return song;
    }

    /** Why there is no song to be had here, or an empty text. */
    String problem() {
        return problem;
    }

    static long now() {
        return System.nanoTime() / 1_000_000;
    }

    private boolean isWanted() {
        return now() - wanted < WANTED;
    }

    private void read() {
        try {
            String system = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            if (system.startsWith("windows")) windows();
            else if (system.startsWith("linux")) linux();
            else problem = "Only on Windows and Linux";
        } catch (IOException | RuntimeException e) {
            problem = "Could not ask your computer";
            Eclipse.LOG.warn("Could not ask for the song", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        song = null;
    }

    private void linux() throws IOException, InterruptedException {
        while (isWanted()) {
            Song found = null;
            for (JsonElement name : call("org.freedesktop.DBus", "/org/freedesktop/DBus", "org.freedesktop.DBus", "ListNames").getAsJsonArray()) {
                if (!name.getAsString().startsWith(BUS)) continue;
                JsonElement state = call(name.getAsString(), "/org/mpris/MediaPlayer2", "org.freedesktop.DBus.Properties", "GetAll", "s", "org.mpris.MediaPlayer2.Player");
                Song one = state == null ? null : fromBus(name.getAsString().substring(BUS.length()), state.getAsJsonObject(), now());
                // Without one that plays, the one that was there before stays.
                if (one != null && (found == null || one.playing() && !found.playing() || one.playing() == found.playing() && one.isSameAs(song))) found = one;
            }
            song = found == null ? null : found.after(song);
            problem = "";
            Thread.sleep(EVERY);
        }
    }

    /** What a program on the bus answers, or null. Everything is there already: this comes with the system. */
    private static JsonElement call(String... question) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>(List.of("busctl", "--user", "--json=short", "--timeout=2", "call"));
        command.addAll(List.of(question));
        Process running = new ProcessBuilder(command).redirectError(Redirect.DISCARD).start();
        String answer = new String(running.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (running.waitFor() == 0) return JsonParser.parseString(answer).getAsJsonObject().getAsJsonArray("data").get(0);
        // A program can end between two questions, but the bus itself has to be there.
        if (question[0].startsWith(BUS)) return null;
        throw new IOException("busctl ended with " + running.exitValue());
    }

    static Song fromBus(String app, JsonObject state, long now) {
        if (!(value(state, "Metadata") instanceof JsonObject about)) return null;
        String title = text(value(about, "xesam:title"));
        if (title.isBlank()) return null;
        JsonElement artists = value(about, "xesam:artist");
        String artist = artists != null && artists.isJsonArray() ? String.join(", ", artists.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList()) : text(artists);
        return Song.of(app, title, artist, text(value(about, "mpris:artUrl")), text(value(state, "PlaybackStatus")).equals("Playing"), number(value(state, "Position")) / 1000, number(value(about, "mpris:length")) / 1000, now);
    }

    /** Each value comes with its type. */
    private static JsonElement value(JsonObject of, String key) {
        return of.get(key) instanceof JsonObject typed ? typed.get("data") : null;
    }

    private static String text(JsonElement value) {
        return value == null || !value.isJsonPrimitive() ? "" : value.getAsString();
    }

    private static long number(JsonElement value) {
        return value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber() ? 0 : value.getAsLong();
    }

    private void windows() throws IOException {
        ProcessBuilder program = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-Command", SCRIPT).redirectErrorStream(true);
        program.environment().put("ECLIPSE_GAME", Long.toString(ProcessHandle.current().pid()));
        Process running = program.start();
        // PowerShell waits for the end of what it is given.
        running.getOutputStream().close();
        String said = "";
        boolean worked = false;
        try (var in = new BufferedReader(new InputStreamReader(running.getInputStream(), StandardCharsets.UTF_8))) {
            for (String line; isWanted() && (line = in.readLine()) != null; ) {
                if (heard(line, now())) worked = true;
                else said = line;
            }
        } finally {
            running.destroy();
        }
        problem = worked || !isWanted() ? "" : "Could not ask Windows";
        if (!problem.isEmpty()) Eclipse.LOG.warn("Windows did not tell the song: {}", said);
    }

    /** One line of the script. Whether it was an answer. */
    boolean heard(String line, long now) {
        String[] parts = line.split("\\|", -1);
        switch (parts[0]) {
            case "NOTE" -> Eclipse.LOG.warn("Windows did not give the cover: {}", decoded(parts[1]));
            case "NONE" -> song = null;
            case "COVER" -> cover = parts[1].isEmpty() ? "" : "data:image;base64," + parts[1];
            case "SONG" -> song = decoded(parts[2]).isBlank() ? null : Song.of(decoded(parts[1]), decoded(parts[2]), decoded(parts[3]), cover, parts[4].equals("1"), Long.parseLong(parts[5]), Long.parseLong(parts[6]), now).after(song);
            default -> {
                return false;
            }
        }
        return true;
    }

    private static String decoded(String text) {
        return new String(Base64.getDecoder().decode(text), StandardCharsets.UTF_8);
    }
}
