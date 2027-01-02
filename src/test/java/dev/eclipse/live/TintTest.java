package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Style;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.Mth;
import net.minecraft.util.StringDecomposer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TintTest {
    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void readsWhatItWrites() {
        for (String text : List.of("#FFC46B", "#FFC46B > #E0572F", "#00000A >> #FFFFFF")) assertEquals(text, Tint.read(text).toString());
        assertEquals(new Tint(0xFFC46B, 0xE0572F, false), Tint.read("Amber"));
        for (String text : List.of("", "Like all tiles", "#12345", "#123456 > ", "None")) assertNull(Tint.read(text), text);
    }

    @Test
    void lettersFadeAndKeepTheirOwnColour() {
        List<Integer> colours = new ArrayList<>();
        new Tint(0xFF0000, 0x0000FF, true).faded(sink -> StringDecomposer.iterateFormatted("ab§ac§rd", Style.EMPTY, sink), 4).accept((index, style, code) -> colours.add(style.getColor().getValue()));
        assertEquals(List.of(0xFF0000, 0xAA0055, 0x55FF55, 0x0000FF), colours);
    }

    @Test
    void theSquareFindsEveryColour() {
        for (int rgb : new int[] {0, 0xFFFFFF, 0x808080, 0xFF0000, 0x00FF00, 0x0000FF, 0xFF00FF, 0xFFC46B, 0x2F6FE0, 0x123456}) {
            float[] parts = HudCustomizer.hsv(rgb);
            int back = Mth.hsvToRgb(parts[0], parts[1], parts[2]);
            for (int shift = 0; shift <= 16; shift += 8) assertEquals(rgb >> shift & 255, back >> shift & 255, 1, "%06X".formatted(rgb));
        }
        assertArrayEquals(new float[] {0, 0, 1}, HudCustomizer.hsv(0xFFFFFF));
    }

    @Test
    void picturesAreCopiedSmallAndNeverOverwritten(@TempDir Path from, @TempDir Path folder) throws IOException {
        BufferedImage wide = new BufferedImage(1000, 500, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < 1000; x++) for (int y = 0; y < 500; y++) wide.setRGB(x, y, 0xFF8800);
        Path file = from.resolve("My (logo).v2.png");
        ImageIO.write(wide, "png", file.toFile());
        assertEquals("My logov2.png", HudIcons.add(file, folder));
        assertEquals("My logov2 2.png", HudIcons.add(file, folder));
        BufferedImage icon = ImageIO.read(folder.resolve("My logov2.png").toFile());
        assertEquals(HudIcons.SIDE, icon.getWidth());
        assertEquals(HudIcons.SIDE, icon.getHeight());
        assertEquals(0, icon.getRGB(5, 2) >>> 24);
        assertEquals(0xFFFF8800, icon.getRGB(32, 32));
        Path text = Files.writeString(from.resolve("no.png"), "no picture");
        assertThrows(IOException.class, () -> HudIcons.add(text, folder));
    }

    @Test
    void settingsOfOthersOnlyNamePicturesInTheFolder() {
        assertTrue(HudIcons.isName("me 2.png"));
        for (String file : List.of("../me.png", "..\\me.png", "C:me.png", "/etc/me.png", "..", "")) assertFalse(HudIcons.isName(file), file);
    }
}
