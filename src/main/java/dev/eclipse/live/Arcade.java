package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** Games beside the menu of /afk. They are drawn into it, because the server would close it if another screen opened. */
final class Arcade {
    static final String KEY = "arcade";
    static final String SIDE = "arcade.side";
    private static final int LIST = 92;
    private static final int GAP = 6;
    private static final int HEADER = 20;
    private static final int SAVE_EVERY = 200;

    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("eclipse-games.properties");
    private final Purse purse = new Purse();
    private final List<MiniGame> games = List.of(new BlockMiner(), new DungeonRun(), new FlappyPhantom(), new SlotMachine(purse), new Blackjack(purse), new Poker(purse), new Roulette(purse), new HigherLower(purse), new Mines(purse), new Rocket(purse));
    private Properties saved = new Properties();
    private Pad pad;
    private Pad list;
    private MiniGame playing;
    private Event<?> attached;
    private boolean open;
    private int ticks;
    // Where the game is on the screen.
    private int x;
    private int y;

    Arcade() {
        try {
            if (Files.exists(file)) try (var in = Files.newBufferedReader(file)) {
                saved.load(in);
            }
        } catch (IOException | IllegalArgumentException e) {
            Eclipse.LOG.error("Could not read the saved games", e);
        }
        purse.chips = (long) MiniGame.number(saved, "chips", Purse.START);
        for (MiniGame game : games) game.load(saved);
    }

    void tick(Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        for (MiniGame game : games) game.tick(now);
        boolean here = mc.screen instanceof AbstractContainerScreen<?> screen && AutoAfk.isMenu(screen.getTitle().getString()) && Eclipse.CONFIG.on(KEY, true);
        if (open && !here || here && ++ticks % SAVE_EVERY == 0) save();
        open = here;
        if (!here) return;
        // Every new screen, and every resize, comes with a fresh event. The clock in the title makes a new one all the time.
        var event = ScreenEvents.afterExtract(mc.screen);
        if (event == attached) return;
        attached = event;
        var screen = (AbstractContainerScreen<?>) mc.screen;
        if (pad == null) {
            pad = new Pad(mc);
            list = new Pad(mc);
        }
        event.register((current, g, mouseX, mouseY, delta) -> LiveMod.guard("AFK games", () -> draw(g, screen, mouseX, mouseY)));
        ScreenKeyboardEvents.allowKeyPress(screen).register((current, key) -> LiveMod.ask("AFK games", true, () -> {
            if (playing == null) return true;
            // Esc goes back to the list first.
            if (key.isEscape()) playing = null;
            else playing.key(key.key());
            return false;
        }));
        ScreenMouseEvents.allowMouseClick(screen).register((current, click) -> LiveMod.ask("AFK games", true, () -> {
            boolean inGame = playing != null && click.x() >= x && click.x() < x + Pad.WIDTH && click.y() >= y - HEADER && click.y() < y + Pad.HEIGHT;
            if (inGame) pad.click(click.x() - x, click.y() - y);
            else list.click(click.x(), click.y());
            return !inGame;
        }));
    }

    private void draw(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen, int mouseX, int mouseY) {
        int left = (int) ServerText.read(AbstractContainerScreen.class, "leftPos", screen);
        int top = (int) ServerText.read(AbstractContainerScreen.class, "topPos", screen);
        int width = (int) ServerText.read(AbstractContainerScreen.class, "imageWidth", screen);
        int height = (int) ServerText.read(AbstractContainerScreen.class, "imageHeight", screen);
        boolean onLeft = !Eclipse.CONFIG.get(SIDE, "").equals("Right");
        int at = onLeft ? Math.max(2, left - GAP - LIST) : Math.min(screen.width - 2 - LIST, left + width + GAP);
        boolean room = left - 2 * GAP >= Pad.WIDTH;

        list.begin(g, mouseX, mouseY);
        // With room the game takes the place of the list.
        if (playing == null || !room) {
            list.fill(at, top, LIST, games.size() * 16 + 18, list.scheme.panel);
            list.text("Games", at + 5, top + 5, list.scheme.accent());
            for (int i = 0; i < games.size(); i++) {
                MiniGame game = games.get(i);
                list.button(game.name, at + 3, top + 17 + i * 16, LIST - 6, true, () -> playing = game);
            }
        }
        if (playing == null) return;
        x = !room ? Math.min(screen.width - Pad.WIDTH - 2, Math.max(left - 12, at + LIST + 2)) : onLeft ? left - GAP - Pad.WIDTH : left + width + GAP;
        if (!room && !onLeft) x = Math.max(2, at - 2 - Pad.WIDTH);
        y = top + HEADER + (room ? 0 : Math.max(0, (height - Pad.HEIGHT - HEADER) / 2));
        if (!room) hideTooltip(g);
        g.nextStratum();
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        pad.begin(g, mouseX - x, mouseY - y);
        pad.fill(0, -HEADER, Pad.WIDTH, HEADER + Pad.HEIGHT, 0xFF000000 | pad.scheme.panel);
        pad.button("<", 3, -HEADER + 3, 14, true, () -> playing = null);
        pad.text(playing.name, 22, -HEADER + 6, pad.scheme.accent());
        if (playing instanceof ChanceGame) pad.right("%,d chips".formatted(purse.chips), Pad.WIDTH - 6, -HEADER + 6, pad.scheme.text);
        playing.draw(pad, System.nanoTime() / 1_000_000);
        g.pose().popMatrix();
    }

    /** Of the slot behind the game. */
    private static void hideTooltip(GuiGraphicsExtractor g) {
        try {
            Field tooltip = GuiGraphicsExtractor.class.getDeclaredField("deferredTooltip");
            tooltip.setAccessible(true);
            tooltip.set(g, null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private void save() {
        Properties next = new Properties();
        next.setProperty("chips", Long.toString(purse.chips));
        for (MiniGame game : games) game.save(next);
        if (next.equals(saved)) return;
        saved = next;
        try (var out = Files.newBufferedWriter(file)) {
            next.store(out, null);
        } catch (IOException e) {
            Eclipse.LOG.error("Could not save the games", e);
        }
    }
}
