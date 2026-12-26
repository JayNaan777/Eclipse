package dev.eclipse.live;

import com.mojang.blaze3d.platform.NativeImage;
import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** Your screenshots, newest first. A click opens one in the program you use for pictures. */
final class Gallery extends Screen {
    private record Picture(Identifier texture, int width, int height) {}

    private static final int COLUMNS = 3;
    private static final int TOP = 32;
    private static final int GAP = 6;

    private final Path folder;
    private List<Path> files = List.of();
    /** Pictures in view. Null while one is still being read, or cannot be read. */
    private final Map<Path, Picture> pictures = new HashMap<>();
    private int cellWidth;
    private int cellHeight;
    private int first;

    Gallery(Path gameFolder) {
        super(Component.literal("Screenshots"));
        folder = gameFolder.resolve(Screenshot.SCREENSHOT_DIR);
    }

    @Override
    protected void init() {
        cellWidth = Math.min(160, (width - 20 - (COLUMNS - 1) * GAP) / COLUMNS);
        cellHeight = cellWidth * 9 / 16;
        List<Path> found = new ArrayList<>();
        try {
            Files.createDirectories(folder);
            try (var all = Files.newDirectoryStream(folder, "*.png")) {
                all.forEach(found::add);
            }
        } catch (IOException e) {
            Eclipse.LOG.error("Could not list the screenshots", e);
        }
        // Minecraft names them after the date.
        files = found.stream().sorted(Comparator.comparing((Path file) -> file.getFileName().toString()).reversed()).toList();
        addRenderableWidget(Button.builder(Component.literal("Open folder"), button -> Util.getPlatform().openPath(folder)).bounds(width - 90, 6, 80, 20).build());
        show();
    }

    private int rows() {
        return Math.max(1, (height - TOP) / (cellHeight + GAP));
    }

    /** Reads what came into view and frees the rest. */
    private void show() {
        int lines = (files.size() + COLUMNS - 1) / COLUMNS;
        first = Math.clamp(first, 0, Math.max(0, lines - rows()));
        List<Path> view = files.stream().skip((long) first * COLUMNS).limit((long) rows() * COLUMNS).toList();
        for (Path old : List.copyOf(pictures.keySet())) if (!view.contains(old)) release(pictures.remove(old));
        for (Path file : view) {
            if (pictures.containsKey(file)) continue;
            pictures.put(file, null);
            // A big picture takes a moment, and the game must not wait for it.
            Util.ioPool().execute(() -> {
                try (var in = Files.newInputStream(file)) {
                    NativeImage image = NativeImage.read(in);
                    minecraft.execute(() -> add(file, image));
                } catch (IOException e) {
                    Eclipse.LOG.warn("Could not read {}", file, e);
                }
            });
        }
    }

    private void add(Path file, NativeImage image) {
        // Scrolled away or closed in the meantime.
        if (minecraft.screen != this || !pictures.containsKey(file) || pictures.get(file) != null) {
            image.close();
            return;
        }
        Identifier id = Identifier.fromNamespaceAndPath("eclipse", "screenshot/" + Integer.toHexString(file.hashCode()));
        pictures.put(file, new Picture(id, image.getWidth(), image.getHeight()));
        minecraft.getTextureManager().register(id, new DynamicTexture(id::toString, image));
    }

    private void release(Picture picture) {
        if (picture != null) minecraft.getTextureManager().release(picture.texture);
    }

    @Override
    public void removed() {
        pictures.values().forEach(this::release);
        pictures.clear();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 12, Scheme.title());
        if (files.isEmpty()) g.centeredText(font, "Press F2 to take one", width / 2, TOP + 6, 0xFF9A9AAE);
        int pointed = at(mouseX, mouseY);
        for (int i = first * COLUMNS; i < Math.min(files.size(), (first + rows()) * COLUMNS); i++) {
            int x = x(i);
            int y = y(i);
            g.fill(x - 1, y - 1, x + cellWidth + 1, y + cellHeight + 1, i == pointed ? Scheme.title() : 0xFF1C1C28);
            Picture picture = pictures.get(files.get(i));
            if (picture == null) continue;
            // The whole picture, whatever its shape.
            float scale = Math.min((float) cellWidth / picture.width, (float) cellHeight / picture.height);
            int w = Math.max(1, Math.round(picture.width * scale));
            int h = Math.max(1, Math.round(picture.height * scale));
            int left = x + (cellWidth - w) / 2;
            int top = y + (cellHeight - h) / 2;
            g.blit(picture.texture, left, top, left + w, top + h, 0, 1, 0, 1);
        }
        if (pointed >= 0) g.setTooltipForNextFrame(Component.literal(files.get(pointed).getFileName().toString()), mouseX, mouseY);
    }

    private int x(int i) {
        return (width - COLUMNS * (cellWidth + GAP) + GAP) / 2 + i % COLUMNS * (cellWidth + GAP);
    }

    private int y(int i) {
        return TOP + (i / COLUMNS - first) * (cellHeight + GAP);
    }

    /** The picture at that place, or -1. */
    private int at(double x, double y) {
        for (int i = first * COLUMNS; i < Math.min(files.size(), (first + rows()) * COLUMNS); i++) {
            if (x >= x(i) && x < x(i) + cellWidth && y >= y(i) && y < y(i) + cellHeight) return i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int clicked = event.button() == 0 ? at(event.x(), event.y()) : -1;
        if (clicked < 0) return super.mouseClicked(event, doubled);
        Util.getPlatform().openPath(files.get(clicked));
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        first -= (int) Math.signum(scrollY);
        show();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
