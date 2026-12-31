package dev.eclipse.live;

import com.mojang.blaze3d.platform.NativeImage;
import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** What you did since the game started, as a card that can be copied as a picture. */
final class RecapScreen extends Screen {
    private static final int WIDE = 260;
    private static final int EDGE = 10;
    private static final int ROW = 13;
    /** Down to the first row. */
    private static final int HEAD = 66;
    private static final float BIG = 2.5f;
    private static final int GREEN = 0xFF3FBF5F;
    private static final int RED = 0xFFE0504A;

    private final Recap recap;
    private final DropLog log;
    private final Screen back;
    private Recap.Card card;
    private int ticks;
    private Button copy;

    RecapScreen(Recap recap, DropLog log, Screen back) {
        super(Component.literal("Since the game started"));
        this.recap = recap;
        this.log = log;
        this.back = back;
    }

    @Override
    protected void init() {
        card = recap.card(log);
        copy = addRenderableWidget(Sleek.of(Component.literal("Copy as picture"), button -> copy()).bounds(width / 2 - 60, 0, 120, 20).build());
        place();
    }

    @Override
    public void tick() {
        if (++ticks % 20 != 0) return;
        card = recap.card(log);
        place();
    }

    private void place() {
        copy.setY(top() + high() + 6);
    }

    private int wide() {
        return Math.min(WIDE, width - 20);
    }

    /** As many drops as there is room for, but always the line above them. */
    private int drops() {
        int room = (height - 40 - HEAD - EDGE) / ROW - card.rows().size() - 1;
        return Math.clamp(card.drops().size(), 0, Math.max(0, room));
    }

    private int high() {
        return HEAD + (card.rows().size() + 1 + drops()) * ROW + EDGE;
    }

    private int top() {
        return Math.max(4, (height - high() - 26) / 2);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        Scheme scheme = Scheme.now();
        int left = (width - wide()) / 2;
        int right = left + wide();
        int y = top();
        // Nothing of the game behind it, because it can become a picture.
        int solid = 0xFF000000 | scheme.panel;
        g.fill(left, y, right, y + high(), solid);
        g.fillGradient(left, y, right, y + 3, scheme.accent(), scheme.end());
        write(g, scheme, title.getString(), left + EDGE, y + 11, scheme.accent());
        String played = "Played " + card.played();
        write(g, scheme, played, right - EDGE - font.width(played), y + 11, scheme.faint);

        String profit = Trackers.signed(card.profit());
        g.pose().pushMatrix();
        g.pose().translate(width / 2f - font.width(profit) * BIG / 2, y + 27);
        g.pose().scale(BIG);
        write(g, scheme, profit, 0, 0, colour(card.profit()));
        g.pose().popMatrix();
        String about = card.purse().isEmpty() ? "coins of profit" : "coins of profit, purse " + card.purse();
        write(g, scheme, about, (width - font.width(about)) / 2, y + 51, scheme.faint);

        y += HEAD;
        for (Recap.Row row : card.rows()) {
            row(g, scheme, left, right, y, row.name(), row.about(), Trackers.signed(row.profit()), colour(row.profit()));
            y += ROW;
        }
        int shown = drops();
        int more = card.drops().size() - shown;
        write(g, scheme, card.drops().isEmpty() ? "No rare drops yet" : "Rare drops: " + card.drops().size() + (more > 0 ? ", the newest" : ""), left + EDGE, y + 3, scheme.accent());
        y += ROW;
        for (String drop : card.drops().subList(0, shown)) {
            String[] parts = drop.split("  ", 2);
            row(g, scheme, left, right, y, parts[parts.length - 1], "", parts.length > 1 ? parts[0] : "", scheme.faint);
            y += ROW;
        }
    }

    private void row(GuiGraphicsExtractor g, Scheme scheme, int left, int right, int y, String name, String about, String value, int colour) {
        g.fill(left + 6, y, right - 6, y + ROW - 1, scheme.card);
        int at = right - EDGE - font.width(value);
        write(g, scheme, font.plainSubstrByWidth(name, at - left - EDGE - 4), left + EDGE, y + 2, scheme.text);
        int from = left + EDGE + font.width(name) + 6;
        write(g, scheme, font.plainSubstrByWidth(about, Math.max(0, at - from - 4)), from, y + 2, scheme.faint);
        write(g, scheme, value, at, y + 2, colour);
    }

    private void write(GuiGraphicsExtractor g, Scheme scheme, String text, int x, int y, int colour) {
        g.text(font, text, x, y, colour, scheme.shadow());
    }

    private static int colour(double coins) {
        return coins < 0 ? RED : GREEN;
    }

    /** What is on the screen right now, without anything around the card. */
    private void copy() {
        Minecraft mc = minecraft;
        double scale = mc.getWindow().getGuiScale();
        int x = (int) ((width - wide()) / 2 * scale);
        int y = (int) (top() * scale);
        int wide = (int) (wide() * scale);
        int high = (int) (high() * scale);
        Screenshot.takeScreenshot(mc.getMainRenderTarget(), all -> Util.ioPool().execute(() -> {
            String done = "Could not save it";
            Path file = mc.gameDirectory.toPath().resolve(Screenshot.SCREENSHOT_DIR).resolve("recap_" + Util.getFilenameFormattedDateTime() + ".png");
            try (all; NativeImage part = new NativeImage(Math.min(wide, all.getWidth() - x), Math.min(high, all.getHeight() - y), false)) {
                all.copyRect(part, x, y, 0, 0, part.getWidth(), part.getHeight(), false, false);
                Files.createDirectories(file.getParent());
                part.writeToFile(file);
                done = ScreenshotCopy.copy(file.toAbsolutePath().toString()) ? "Copied and saved" : "Saved in Screenshots";
            } catch (IOException e) {
                Eclipse.LOG.warn("Could not save {}", file, e);
            }
            Component text = Component.literal(done);
            mc.execute(() -> copy.setMessage(text));
        }));
    }

    @Override
    public void onClose() {
        minecraft.setScreen(back);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
