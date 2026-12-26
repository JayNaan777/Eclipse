package dev.eclipse.live;

import com.mojang.blaze3d.platform.NativeImage;
import dev.eclipse.Eclipse;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** Shows a screenshot for a moment after you took it. */
final class ScreenshotPreview {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("eclipse", "screenshot_preview");
    private static final long TIME = 4000;
    private static final long SLIDE = 200;
    private static final int WIDTH = 120;

    private int height;
    /** 0 while there is none. */
    private long since;

    /** Minecraft says in chat where it saved one. */
    static File file(Component message) {
        if (!(message.getContents() instanceof TranslatableContents text) || !text.getKey().equals("screenshot.success") || text.getArgs().length == 0) return null;
        return text.getArgs()[0] instanceof Component name && name.getStyle().getClickEvent() instanceof ClickEvent.OpenFile open ? open.file() : null;
    }

    void chat(Minecraft mc, Component message) {
        File file = file(message);
        if (file == null || !Eclipse.CONFIG.on("screenshot_preview", true)) return;
        // A big picture takes a moment, and the game must not wait for it.
        Util.ioPool().execute(() -> {
            try (var in = Files.newInputStream(file.toPath())) {
                NativeImage image = NativeImage.read(in);
                mc.execute(() -> {
                    height = WIDTH * image.getHeight() / image.getWidth();
                    // Replaces and frees the one before.
                    mc.getTextureManager().register(TEXTURE, new DynamicTexture(TEXTURE::toString, image));
                    since = System.nanoTime() / 1_000_000;
                });
            } catch (IOException e) {
                Eclipse.LOG.warn("Could not read {}", file, e);
            }
        });
    }

    void draw(GuiGraphicsExtractor g, Minecraft mc) {
        if (since == 0) return;
        long age = System.nanoTime() / 1_000_000 - since;
        if (age > TIME) {
            since = 0;
            mc.getTextureManager().release(TEXTURE);
            return;
        }
        int x = g.guiWidth() - (int) ((WIDTH + 6) * Math.min(1, Math.min(age, TIME - age) / (double) SLIDE));
        int y = (g.guiHeight() - height) / 2;
        g.fill(x - 1, y - 1, x + WIDTH + 1, y + height + 1, 0xFFFFC46B);
        g.blit(TEXTURE, x, y, x + WIDTH, y + height, 0, 1, 0, 1);
    }
}
