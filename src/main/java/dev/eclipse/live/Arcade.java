package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;

/** Games beside the menu of /afk. They are drawn into it, because the server would close it if another screen opened. A click on the tile of a game opens it on a screen of its own. */
final class Arcade {
    static final String KEY = "arcade";
    static final String SIDE = "arcade.side";
    private static final int LIST = 108;
    private static final int GAP = 6;
    private static final int HEADER = 20;
    private static final int SAVE_EVERY = 200;
    /** While no game is open, for what the crew of the Block Miner digs up. */
    private static final int SAVE_AWAY = 1200;

    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("eclipse-games.properties");
    private final Purse purse = new Purse();
    private final List<MiniGame> games = List.of(new BlockMiner(), new DungeonRun(), new FlappyPhantom(), new Snake(), new Merge(), new SlotMachine(purse), new Blackjack(purse), new Poker(purse), new Roulette(purse), new HigherLower(purse), new Mines(purse), new Rocket(purse));
    private Properties saved = new Properties();
    private Pad pad;
    private Pad list;
    private MiniGame playing;
    private Event<?> attached;
    private Event<?> tiled;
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
        boolean beside = mc.screen instanceof AbstractContainerScreen<?> screen && AutoAfk.isMenu(screen.getTitle().getString()) && Eclipse.CONFIG.on(KEY, true);
        boolean here = beside || mc.screen instanceof ArcadeScreen;
        if (open && !here || ++ticks % (here ? SAVE_EVERY : SAVE_AWAY) == 0) save();
        open = here;
        if (!beside) return;
        // Every new screen, and every resize, comes with a fresh event. The clock in the title makes a new one all the time.
        var event = ScreenEvents.afterExtract(mc.screen);
        if (event == attached) return;
        attached = event;
        var screen = (AbstractContainerScreen<?>) mc.screen;
        event.register((current, g, mouseX, mouseY, delta) -> LiveMod.guard("AFK games", () -> draw(g, screen, mouseX, mouseY)));
        ScreenKeyboardEvents.allowKeyPress(screen).register((current, key) -> LiveMod.ask("AFK games", true, () -> {
            if (playing == null) return true;
            // Esc goes back to the list first.
            if (key.isEscape()) playing = null;
            else key(key);
            return false;
        }));
        ScreenMouseEvents.allowMouseClick(screen).register((current, click) -> LiveMod.ask("AFK games", true, () -> !click(click.x(), click.y())));
    }

    /** Wherever the mouse is free, a click on the tile of a game opens it. */
    void tiles(Minecraft mc) {
        Screen screen = mc.screen;
        if (open || !(screen instanceof ChatScreen) && !(screen instanceof AbstractContainerScreen<?>)) return;
        var event = ScreenEvents.afterExtract(screen);
        if (event == tiled) return;
        tiled = event;
        event.register((current, g, mouseX, mouseY, delta) -> LiveMod.guard("AFK games", () -> {
            Widget tile = tile(mc, screen, mouseX, mouseY);
            if (tile != null) g.outline(tile.x(screen.width) - 1, tile.y(screen.height) - 1, tile.width + 2, tile.height + 2, 0xFFFFFFFF);
        }));
        ScreenMouseEvents.allowMouseClick(screen).register((current, click) -> LiveMod.ask("AFK games", true, () -> {
            Widget tile = click.button() == 0 ? tile(mc, screen, click.x(), click.y()) : null;
            if (tile == null) return true;
            // Not before this click is through with the old screen.
            mc.schedule(() -> play(mc, game(tile.label)));
            return false;
        }));
    }

    /** The one you see under the mouse, or null. */
    private static Widget tile(Minecraft mc, Screen screen, double mouseX, double mouseY) {
        if (mc.options.hideGui || mc.getDebugOverlay().showDebugScreen() || !Eclipse.CONFIG.on("hud.tiles", true) || screen.getChildAt(mouseX, mouseY).isPresent()) return null;
        // With an item on the mouse, a click beside the window throws it away.
        if (screen instanceof AbstractContainerScreen<?> chest && (!chest.getMenu().getCarried().isEmpty() || isOver(chest, mouseX, mouseY))) return null;
        for (Widget widget : Widget.values()) if (widget.game && widget.shown() && !widget.empty() && widget.isAt(mouseX, mouseY, screen.width, screen.height)) return widget;
        return null;
    }

    private static boolean isOver(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        double dx = mouseX - (int) ServerText.read(AbstractContainerScreen.class, "leftPos", screen);
        double dy = mouseY - (int) ServerText.read(AbstractContainerScreen.class, "topPos", screen);
        return dx >= 0 && dy >= 0 && dx < (int) ServerText.read(AbstractContainerScreen.class, "imageWidth", screen) && dy < (int) ServerText.read(AbstractContainerScreen.class, "imageHeight", screen);
    }

    private void play(Minecraft mc, MiniGame game) {
        if (mc.player == null) return;
        // The server has to know that you left its menu.
        if (mc.screen instanceof AbstractContainerScreen<?>) mc.player.closeContainer();
        playing = game;
        mc.setScreen(new ArcadeScreen(this));
    }

    MiniGame game(String name) {
        return games.stream().filter(game -> game.name.equals(name)).findFirst().orElseThrow();
    }

    /** For its tile. Empty while the games are on the screen anyway. */
    String info(String name) {
        return open || !Eclipse.CONFIG.on(KEY, true) ? "" : String.join("\n", game(name).info());
    }

    void key(KeyEvent key) {
        if (playing != null) playing.key(key.key());
    }

    /** Whether it was in the game. */
    boolean click(double mouseX, double mouseY) {
        // Nothing is drawn yet.
        if (pad == null) return false;
        boolean inGame = playing != null && mouseX >= x && mouseX < x + Pad.WIDTH && mouseY >= y - HEADER && mouseY < y + Pad.HEIGHT;
        if (inGame) pad.click(mouseX - x, mouseY - y);
        else list.click(mouseX, mouseY);
        return inGame;
    }

    private void begin(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (pad == null) {
            pad = new Pad(Minecraft.getInstance());
            list = new Pad(Minecraft.getInstance());
        }
        list.begin(g, mouseX, mouseY);
    }

    /** On a screen of its own, in the middle. */
    void draw(GuiGraphicsExtractor g, Screen screen, int mouseX, int mouseY) {
        begin(g, mouseX, mouseY);
        int left = (screen.width - LIST - GAP - Pad.WIDTH) / 2;
        int top = Math.max(2, (screen.height - listHeight()) / 2);
        // Without room for both, the game takes the place of the list.
        if (playing == null || left >= 2) drawList(Math.max(2, left), top);
        if (playing == null) return;
        x = left >= 2 ? left + LIST + GAP : (screen.width - Pad.WIDTH) / 2;
        y = top + HEADER;
        drawGame(g, mouseX, mouseY);
    }

    private void draw(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen, int mouseX, int mouseY) {
        int left = (int) ServerText.read(AbstractContainerScreen.class, "leftPos", screen);
        int top = (int) ServerText.read(AbstractContainerScreen.class, "topPos", screen);
        int width = (int) ServerText.read(AbstractContainerScreen.class, "imageWidth", screen);
        int height = (int) ServerText.read(AbstractContainerScreen.class, "imageHeight", screen);
        boolean onLeft = !Eclipse.CONFIG.get(SIDE, "").equals("Right");
        int at = onLeft ? Math.max(2, left - GAP - LIST) : Math.min(screen.width - 2 - LIST, left + width + GAP);
        boolean room = left - 2 * GAP >= Pad.WIDTH;

        begin(g, mouseX, mouseY);
        // With room the game takes the place of the list.
        if (playing == null || !room) drawList(at, Math.max(0, Math.min(top, screen.height - listHeight() - 1)));
        if (playing == null) return;
        x = !room ? Math.min(screen.width - Pad.WIDTH - 2, Math.max(left - 12, at + LIST + 2)) : onLeft ? left - GAP - Pad.WIDTH : left + width + GAP;
        if (!room && !onLeft) x = Math.max(2, at - 2 - Pad.WIDTH);
        y = top + HEADER + (room ? 0 : Math.max(0, (height - Pad.HEIGHT - HEADER) / 2));
        if (!room) hideTooltip(g);
        drawGame(g, mouseX, mouseY);
    }

    private int listHeight() {
        return games.size() * 16 + 20;
    }

    private void drawList(int at, int top) {
        int high = listHeight();
        list.fade(at, top, LIST, high, 0xFF000000 | list.scheme.panel, 0xFF000000 | Stage.blend(list.scheme.panel, list.scheme.end(), 0.2f));
        list.outline(at - 1, top - 1, LIST + 2, high + 2, list.scheme.accent());
        list.text("Arcade", at + 5, top + 5, list.scheme.accent());
        list.right(Market.coins(purse.chips), at + LIST - 16, top + 5, list.scheme.faint);
        list.item(Items.GOLD_NUGGET, at + LIST - 14, top + 3, 11);
        for (int i = 0; i < games.size(); i++) {
            MiniGame game = games.get(i);
            int row = top + 17 + i * 16;
            list.plate(at + 3, row, LIST - 6, 15, Stage.blend(list.scheme.card, 0xFF000000 | game.tint, 0.3f), true, playing == game);
            list.item(game.icon, at + 5, row + 2, 11);
            list.text(game.name, at + 19, row + 4, list.scheme.text);
            list.spot(at + 3, row, LIST - 6, 15, () -> {
                list.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1.2f);
                playing = game;
            });
        }
    }

    private void drawGame(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.nextStratum();
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        pad.begin(g, mouseX - x, mouseY - y);
        int tint = 0xFF000000 | playing.tint;
        int panel = 0xFF000000 | pad.scheme.panel;
        pad.fade(0, 0, Pad.WIDTH, Pad.HEIGHT, Stage.blend(panel, tint, 0.12f), Stage.blend(panel, tint, 0.42f));
        pad.fade(0, -HEADER, Pad.WIDTH, HEADER, Stage.blend(panel, tint, 0.6f), Stage.blend(panel, tint, 0.3f));
        pad.fill(0, -1, Pad.WIDTH, 1, pad.scheme.accent());
        pad.outline(-1, -HEADER - 1, Pad.WIDTH + 2, HEADER + Pad.HEIGHT + 2, pad.scheme.accent());
        pad.button("<", 3, -HEADER + 3, 14, true, () -> playing = null);
        pad.item(playing.icon, 20, -HEADER + 3, 14);
        pad.text(playing.name, 38, -HEADER + 6, pad.scheme.text);
        if (playing instanceof ChanceGame) {
            pad.right(purse.chips < 100_000 ? "%,d".formatted(purse.chips) : Market.coins(purse.chips), Pad.WIDTH - 36, -HEADER + 6, pad.scheme.text);
            pad.item(Items.GOLD_NUGGET, Pad.WIDTH - 34, -HEADER + 4, 12);
        }
        pin();
        playing.draw(pad, System.nanoTime() / 1_000_000);
        g.pose().popMatrix();
    }

    /** The button that keeps a tile of this game on your screen. */
    private void pin() {
        Widget tile = Stream.of(Widget.values()).filter(widget -> widget.game && widget.label.equals(playing.name)).findFirst().orElseThrow();
        int at = Pad.WIDTH - 18;
        pad.plate(at, -HEADER + 3, 15, 14, pad.scheme.card, true, tile.shown());
        pad.item(Items.ITEM_FRAME, at + 1.5f, -HEADER + 4, 12);
        pad.spot(at, -HEADER + 3, 15, 14, () -> {
            pad.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1);
            Eclipse.CONFIG.set(tile.key, !tile.shown());
            Settings.save();
        });
        if (!pad.over(at, -HEADER + 3, 15, 14)) return;
        String hint = tile.shown() ? "Its tile stays on your screen" : "Keep a tile of it on your screen";
        int wide = Minecraft.getInstance().font.width(hint) + 8;
        pad.above();
        pad.fill(Pad.WIDTH - wide, -HEADER - 15, wide, 13, 0xF0101018);
        pad.text(hint, Pad.WIDTH - wide + 4, -HEADER - 12, 0xFFFFFFFF);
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
        Disk.write(file, next, null);
    }
}
