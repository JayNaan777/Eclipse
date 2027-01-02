package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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
    private final RockSimulator rock = new RockSimulator();
    private final List<MiniGame> games = List.of(new BlockMiner(), new DungeonRun(), rock, new FlappyPhantom(), new Snake(), new Merge(), new FallingBlocks(), new SlotMachine(purse), new Blackjack(purse), new Poker(purse), new Roulette(purse), new HigherLower(purse), new Mines(purse), new Rocket(purse));
    final Leaderboards boards = new Leaderboards();
    private final LeaderboardPage best = new LeaderboardPage(this, games);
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
        purse.most = Math.max(purse.chips, (long) MiniGame.number(saved, "chips.most", 0));
        for (MiniGame game : games) game.load(saved);
    }

    void tick(Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        for (MiniGame game : games) game.tick(now);
        boolean beside = mc.screen instanceof AbstractContainerScreen<?> screen && AutoAfk.isMenu(screen.getTitle().getString()) && Eclipse.CONFIG.on(KEY, true);
        boolean here = beside || mc.screen instanceof ArcadeScreen;
        if (open && !here || ++ticks % (here ? SAVE_EVERY : SAVE_AWAY) == 0) save();
        if (open && !here) boards.left(mc, this::scores);
        open = here;
        rock.listen(mc, here && playing == rock);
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

    /** Its game on a screen of its own. */
    ArcadeScreen screen(String name) {
        playing = game(name);
        return new ArcadeScreen(this);
    }

    /** Who is best at the games. */
    ArcadeScreen leaderboards() {
        playing = best.open(null);
        return new ArcadeScreen(this);
    }

    /** Your best of everything, by the key of its board. */
    Map<String, Double> scores() {
        return games.stream().flatMap(game -> game.scores().stream()).filter(score -> score.value() > 0).collect(Collectors.toMap(MiniGame.Score::board, MiniGame.Score::value, Math::max));
    }

    MiniGame game(String name) {
        return games.stream().filter(game -> game.name.equals(name)).findFirst().orElseThrow();
    }

    /** One of the saved numbers, or 0. It can be a minute old. */
    double number(String key) {
        return MiniGame.number(saved, key, 0);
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
        boolean inGame = playing != null && (playing.alone() || mouseX >= x && mouseX < x + playing.width && mouseY >= y - HEADER && mouseY < y + playing.height);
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
        if (big(g, screen, mouseX, mouseY)) return;
        int left = (screen.width - LIST - GAP - Pad.WIDTH) / 2;
        int top = Math.max(2, (screen.height - listHeight()) / 2);
        // Without room for both, the game takes the place of the list.
        if (playing == null || left >= 2) drawList(Math.max(2, left), top);
        if (playing == null) return;
        x = left >= 2 ? left + LIST + GAP : (screen.width - Pad.WIDTH) / 2;
        y = top + HEADER;
        drawGame(g, mouseX, mouseY);
    }

    /** The big games are in the middle of the screen, over everything else. */
    private boolean big(GuiGraphicsExtractor g, Screen screen, int mouseX, int mouseY) {
        if (playing == null) return false;
        playing.fit(screen.width - 8, screen.height - HEADER - 6);
        if (playing.width <= Pad.WIDTH) return false;
        x = (screen.width - playing.width) / 2;
        y = Math.max(HEADER + 1, (screen.height - playing.height + HEADER) / 2);
        if (playing.alone()) x = y = 0;
        drawGame(g, mouseX, mouseY);
        return true;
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
        if (big(g, screen, mouseX, mouseY)) {
            hideTooltip(g);
            return;
        }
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
        return (games.size() + 1) * row() + 20;
    }

    /** Lower on a small screen, so the last game is on it too. */
    private int row() {
        return Math.clamp((Minecraft.getInstance().getWindow().getGuiScaledHeight() - 24) / (games.size() + 1), 11, 16);
    }

    private void drawList(int at, int top) {
        int high = listHeight();
        list.fade(at, top, LIST, high, 0xFF000000 | list.scheme.panel, 0xFF000000 | Stage.blend(list.scheme.panel, list.scheme.end(), 0.2f));
        list.outline(at - 1, top - 1, LIST + 2, high + 2, list.scheme.accent());
        list.text("Arcade", at + 5, top + 5, list.scheme.accent());
        list.right(Market.coins(purse.chips), at + LIST - 16, top + 5, list.scheme.faint);
        list.item(Items.GOLD_NUGGET, at + LIST - 14, top + 3, 11);
        int each = row();
        for (int i = 0; i <= games.size(); i++) {
            MiniGame game = i == 0 ? best : games.get(i - 1);
            int row = top + 17 + i * each;
            list.plate(at + 3, row, LIST - 6, each - 1, Stage.blend(list.scheme.card, 0xFF000000 | game.tint, 0.3f), true, playing == game);
            list.item(game.icon, at + 5, row + 2, each - 5);
            list.text(game.name, at + 19, row + (each - 8) / 2, list.scheme.text);
            list.spot(at + 3, row, LIST - 6, each - 1, () -> {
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
        if (playing.alone()) {
            playing.draw(pad, System.nanoTime() / 1_000_000);
            g.pose().popMatrix();
            return;
        }
        int tint = 0xFF000000 | playing.tint;
        int panel = 0xFF000000 | pad.scheme.panel;
        pad.fade(0, 0, playing.width, playing.height, Stage.blend(panel, tint, 0.12f), Stage.blend(panel, tint, 0.42f));
        pad.fade(0, -HEADER, playing.width, HEADER, Stage.blend(panel, tint, 0.6f), Stage.blend(panel, tint, 0.3f));
        pad.fill(0, -1, playing.width, 1, pad.scheme.accent());
        pad.outline(-1, -HEADER - 1, playing.width + 2, HEADER + playing.height + 2, pad.scheme.accent());
        pad.button("<", 3, -HEADER + 3, 14, true, () -> playing = null);
        pad.item(playing.icon, 20, -HEADER + 3, 14);
        pad.text(playing.name, 38, -HEADER + 6, pad.scheme.text);
        if (playing instanceof ChanceGame) {
            pad.right(purse.chips < 10_000 ? "%,d".formatted(purse.chips) : Market.coins(purse.chips), playing.width - 53, -HEADER + 6, pad.scheme.text);
            pad.item(Items.GOLD_NUGGET, playing.width - 51, -HEADER + 4, 12);
        }
        if (playing != best) {
            pin();
            int cup = playing.width - 35;
            pad.plate(cup, -HEADER + 3, 15, 14, pad.scheme.card, true, false);
            pad.item(best.icon, cup + 1.5f, -HEADER + 4, 12);
            MiniGame game = playing;
            pad.spot(cup, -HEADER + 3, 15, 14, () -> {
                pad.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1);
                playing = best.open(game);
            });
            if (pad.over(cup, -HEADER + 3, 15, 14)) hint("Leaderboards of this game");
        }
        playing.draw(pad, System.nanoTime() / 1_000_000);
        g.pose().popMatrix();
    }

    /** The button that keeps a tile of this game on your screen. */
    private void pin() {
        Widget tile = Stream.of(Widget.values()).filter(widget -> widget.game && widget.label.equals(playing.name)).findFirst().orElseThrow();
        int at = playing.width - 18;
        pad.plate(at, -HEADER + 3, 15, 14, pad.scheme.card, true, tile.shown());
        pad.item(Items.ITEM_FRAME, at + 1.5f, -HEADER + 4, 12);
        pad.spot(at, -HEADER + 3, 15, 14, () -> {
            pad.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1);
            Eclipse.CONFIG.set(tile.key, !tile.shown());
            Settings.save();
        });
        if (!pad.over(at, -HEADER + 3, 15, 14)) return;
        hint(tile.shown() ? "Its tile stays on your screen" : "Keep a tile of it on your screen");
    }

    /** Above the buttons of a game. */
    private void hint(String hint) {
        int wide = Minecraft.getInstance().font.width(hint) + 8;
        pad.above();
        pad.fill(playing.width - wide, -HEADER - 15, wide, 13, 0xF0101018);
        pad.text(hint, playing.width - wide + 4, -HEADER - 12, 0xFFFFFFFF);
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
        next.setProperty("chips.most", Long.toString(purse.most));
        for (MiniGame game : games) game.save(next);
        if (next.equals(saved)) return;
        saved = next;
        Disk.write(file, next, null);
    }
}
