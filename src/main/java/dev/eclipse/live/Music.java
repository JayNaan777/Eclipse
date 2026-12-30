package dev.eclipse.live;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import dev.eclipse.Eclipse;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;

/** The tile with the song you listen to. */
final class Music {
    /** A part of the lyrics that fits on the tile, and the line it is from. */
    private record Row(int line, FormattedCharSequence text) {}

    private static final Identifier COVER = Identifier.fromNamespaceAndPath("eclipse", "cover");
    private static final int PIXELS = 128;
    /** Some players tell the cover a moment after the song. */
    private static final long LATE = 3000;
    /** Only a test changes it. */
    private static String search = "https://itunes.apple.com/search?media=music&entity=song&limit=10&term=";
    private static final int WIDE = 190;
    private static final int LINE = 11;
    private static final int GREY = 0xFFB4B4C4;

    private final NowPlaying player = new NowPlaying();
    private Song song;
    private long since;
    /** The one whose cover was asked for last. */
    private Song pictured;
    private boolean hasCover;
    private int tint;
    private List<Lyrics.Line> lyrics = List.of();
    private List<Row> rows = List.of();
    /** So that they are asked for only once, also when they are switched on later. */
    private boolean asked;
    private boolean showCover;
    private boolean showTitle;
    private boolean showArtist;
    private boolean showTime;
    private int lyricRows;

    String tick(Minecraft mc) {
        Song now = player.song();
        if (now != null && !now.isSameAs(song)) {
            lyrics = List.of();
            rows = List.of();
            asked = false;
            since = NowPlaying.now();
        }
        song = now;
        showCover = has("cover");
        showTitle = has("title");
        showArtist = has("artist");
        showTime = has("time");
        lyricRows = has("lyrics") ? (int) Settings.number(Widget.MUSIC.key + ".rows", 4) : 0;
        if (now == null) return player.problem();
        boolean known = now.isSameAs(pictured) && (now.cover().equals(pictured.cover()) || now.cover().isEmpty());
        if (showCover && !known && (!now.cover().isEmpty() || NowPlaying.now() - since > LATE)) load(mc, now);
        // The length can come a moment after the name.
        if (lyricRows > 0 && !asked && (now.length() > 0 || now.position(NowPlaying.now()) > 3000)) {
            asked = true;
            Lyrics.find(now, found -> mc.execute(() -> {
                if (!now.isSameAs(song)) return;
                lyrics = found;
                rows = new ArrayList<>();
                for (int i = 0; i < found.size(); i++) for (var row : mc.font.split(FormattedText.of(found.get(i).text().isEmpty() ? "♪" : found.get(i).text()), WIDE - 12)) rows.add(new Row(i, row));
            }));
        }
        return now.playing() || has("paused") ? "shown" : "";
    }

    private static boolean has(String part) {
        return Eclipse.CONFIG.get(Widget.MUSIC.key + "." + part, "On").equals("On");
    }

    /** Before scaling. */
    int wide() {
        return WIDE;
    }

    int high() {
        return 6 + headHeight() + (rows.isEmpty() || lyricRows == 0 ? 0 : lyricRows * LINE + 2);
    }

    /** Without the lyrics. */
    private int headHeight() {
        int lines = song == null ? 1 : (showTitle ? 1 : 0) + (showArtist ? 1 : 0) + (showTime ? 1 : 0);
        return Math.max(lines * LINE, song != null && showCover ? 33 : LINE);
    }

    void draw(GuiGraphicsExtractor g, Minecraft mc, int from, int to) {
        if (song == null) {
            g.text(mc.font, player.problem().isEmpty() ? "Your song and its lyrics" : player.problem(), 7, 5, GREY);
            return;
        }
        long now = NowPlaying.now();
        long position = song.position(now);
        int head = headHeight();
        if (showCover && hasCover) g.fillGradient(2, 0, WIDE, high(), 0x90000000 | tint, 0x20000000 | tint);
        int x = 7;
        if (showCover) {
            if (hasCover) g.blit(COVER, x, 3, x + head, 3 + head, 0, 1, 0, 1);
            else g.fill(x, 3, x + head, 3 + head, 0x30FFFFFF);
            x += head + 5;
        }
        int lines = (showTitle ? 1 : 0) + (showArtist ? 1 : 0) + (showTime ? 1 : 0);
        int y = 3 + (head - lines * LINE) / 2 + 1;
        if (showTitle) {
            running(g, mc, song.title(), x, y, 0xFFFFFFFF, now);
            y += LINE;
        }
        if (showArtist) {
            running(g, mc, song.artist(), x, y, GREY, now);
            y += LINE;
        }
        if (showTime) {
            String gone = Song.time(position);
            g.text(mc.font, gone, x, y, song.playing() ? 0xFFFFFFFF : GREY);
            if (song.length() > 0) {
                String all = Song.time(song.length());
                int left = x + mc.font.width(gone) + 4;
                int right = WIDE - 6 - mc.font.width(all) - 4;
                g.text(mc.font, all, right + 4, y, song.playing() ? 0xFFFFFFFF : GREY);
                g.fill(left, y + 2, right, y + 5, 0x40FFFFFF);
                g.fillGradient(left, y + 2, left + Math.round((right - left) * (float) position / song.length()), y + 5, from, to);
            }
        }
        if (rows.isEmpty() || lyricRows == 0) return;
        int line = Lyrics.at(lyrics, position + Math.round(Settings.number(Widget.MUSIC.key + ".shift", 0) * 1000));
        int first = 0;
        while (first < rows.size() && rows.get(first).line < line) first++;
        // What was just sung stays for a moment where there is room for it.
        if (lyricRows > 2 && first > 0) first--;
        for (int i = 0; i < lyricRows && first + i < rows.size(); i++) {
            Row row = rows.get(first + i);
            g.text(mc.font, row.text, 7, 3 + head + 4 + i * LINE, row.line == line ? 0xFFFFFFFF : row.line < line ? 0x60FFFFFF : 0x90FFFFFF);
        }
    }

    /** Goes to and fro when it is too long. */
    private static void running(GuiGraphicsExtractor g, Minecraft mc, String text, int x, int y, int colour, long now) {
        int over = mc.font.width(text) - (WIDE - 5 - x);
        if (over <= 0) {
            g.text(mc.font, text, x, y, colour);
            return;
        }
        // One pixel every 40 ms, and a stop of a second at both ends.
        long turn = over + 25;
        long step = now / 40 % (2 * turn);
        long gone = Math.clamp((step < turn ? step : 2 * turn - step) - 12, 0, over);
        g.enableScissor(x, y - 1, WIDE - 5, y + 9);
        g.text(mc.font, text, x - (int) gone, y, colour);
        g.disableScissor();
    }

    private void load(Minecraft mc, Song from) {
        if (!from.isSameAs(pictured)) hasCover = false;
        pictured = from;
        Util.ioPool().execute(() -> {
            BufferedImage picture = from.cover().isEmpty() ? null : read(from.cover());
            if (picture == null) picture = read(find(from));
            if (picture == null) return;
            BufferedImage square = square(picture);
            mc.execute(() -> {
                if (from != pictured) return;
                NativeImage image = new NativeImage(PIXELS, PIXELS, false);
                for (int x = 0; x < PIXELS; x++) for (int y = 0; y < PIXELS; y++) image.setPixel(x, y, 0xFF000000 | square.getRGB(x, y));
                mc.getTextureManager().register(COVER, new DynamicTexture(COVER::toString, image));
                tint = average(square);
                hasCover = true;
            });
        });
    }

    /** Null when there is no picture, or none that Java can read, such as WebP. */
    private static BufferedImage read(String from) {
        if (from.isEmpty()) return null;
        try {
            BufferedImage picture = ImageIO.read(new ByteArrayInputStream(bytes(from)));
            if (picture == null) Eclipse.LOG.warn("The cover is no picture Eclipse can read: {}", from.substring(0, Math.min(from.length(), 100)));
            return picture;
        } catch (IOException | IllegalArgumentException e) {
            Eclipse.LOG.warn("Could not read the cover: {}", e.toString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return null;
    }

    /** Where Apple has the cover, for players that do not give one. */
    private static String find(Song song) {
        try {
            byte[] answer = bytes(search + URLEncoder.encode((song.plainTitle() + " " + song.artist()).strip(), StandardCharsets.UTF_8));
            return cover(JsonParser.parseString(new String(answer, StandardCharsets.UTF_8)), song);
        } catch (IOException | RuntimeException e) {
            Eclipse.LOG.warn("Could not look for the cover: {}", e.toString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return "";
    }

    /** The cover of the first song that is really this one, or an empty text. */
    static String cover(JsonElement answer, Song song) {
        return answer.getAsJsonObject().getAsJsonArray("results").asList().stream().map(JsonElement::getAsJsonObject)
            .filter(one -> Song.isSame(Market.text(one, "trackName"), song.plainTitle()) && (song.artist().isEmpty() || Song.isSame(Market.text(one, "artistName"), song.artist())))
            .map(one -> Market.text(one, "artworkUrl100").replace("100x100", "300x300")).filter(link -> !link.isEmpty()).findFirst().orElse("");
    }

    private static byte[] bytes(String from) throws IOException, InterruptedException {
        if (from.startsWith("data:")) return Base64.getDecoder().decode(from.substring(from.indexOf(',') + 1));
        if (from.startsWith("file:")) return Files.readAllBytes(Path.of(URI.create(from)));
        if (!from.startsWith("https://") && !from.startsWith("http://")) throw new IOException("Not a link to a picture");
        var answer = Market.HTTP.send(HttpRequest.newBuilder(URI.create(from)).timeout(Duration.ofSeconds(15)).build(), BodyHandlers.ofByteArray());
        if (answer.statusCode() != 200) throw new IOException("Answer " + answer.statusCode() + " from " + answer.uri().getHost());
        return answer.body();
    }

    /** The middle of it, because videos have wide ones. */
    static BufferedImage square(BufferedImage picture) {
        int side = Math.min(picture.getWidth(), picture.getHeight());
        BufferedImage square = new BufferedImage(PIXELS, PIXELS, BufferedImage.TYPE_INT_RGB);
        var paint = square.createGraphics();
        paint.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        int x = (picture.getWidth() - side) / 2;
        int y = (picture.getHeight() - side) / 2;
        paint.drawImage(picture, 0, 0, PIXELS, PIXELS, x, y, x + side, y + side, null);
        paint.dispose();
        return square;
    }

    private static int average(BufferedImage picture) {
        long red = 0;
        long green = 0;
        long blue = 0;
        for (int x = 0; x < PIXELS; x++) for (int y = 0; y < PIXELS; y++) {
            int pixel = picture.getRGB(x, y);
            red += pixel >> 16 & 255;
            green += pixel >> 8 & 255;
            blue += pixel & 255;
        }
        int all = PIXELS * PIXELS;
        return (int) (red / all) << 16 | (int) (green / all) << 8 | (int) (blue / all);
    }
}
