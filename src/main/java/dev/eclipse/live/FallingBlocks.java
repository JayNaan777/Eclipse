package dev.eclipse.live;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** Shapes of four blocks fall down. A full row goes away, and when they reach the top it is over. */
final class FallingBlocks extends MiniGame {
    static final int WIDE = 10;
    static final int HIGH = 18;
    private static final int CELL = 8;
    private static final int LEFT = 8;
    private static final int TOP = 8;
    private static final int SIDE = LEFT + WIDE * CELL + 10;
    /** Away from the window for this long, and it waits for you. */
    private static final long AWAY = 400;
    private static final long FLASH = 180;
    private static final int LINES_PER_LEVEL = 10;
    private static final int[] POINTS = {0, 100, 300, 500, 800};
    /** Each in a square it turns in. */
    private static final String[] SHAPES = {"....####........", "####", ".#.###...", "##..##...", ".####....", "#..###...", "..####..."};
    private static final Identifier[] BLOCKS = List.of("diamond_block", "gold_block", "amethyst_block", "redstone_block", "emerald_block", "lapis_block", "copper_block").stream().map(name -> Identifier.withDefaultNamespace("textures/block/" + name + ".png")).toArray(Identifier[]::new);

    private final Random random = new Random();
    private final List<Integer> bag = new ArrayList<>();
    /** From the top. 0 is empty, others are one more than the shape. */
    final int[][] board = new int[HIGH][WIDE];
    /** Rows that were full a moment ago. */
    private final List<Integer> cleared = new ArrayList<>();
    int shape;
    private int next;
    /** The square it turns in, row after row. */
    private boolean[] piece;
    int x;
    int y;
    long score;
    int lines;
    private long best;
    private boolean runs;
    private boolean dead;
    private boolean landed;
    private boolean swept;
    private long died;
    private long last;
    private long stepped;
    private long flashed;
    /** A key that is held comes again and again, but these do something once. */
    private boolean turnFree = true;
    private boolean dropFree = true;

    FallingBlocks() {
        super("Falling Blocks", Items.DIAMOND_BLOCK, 0x2E6E9A);
        pull();
        start();
    }

    @Override
    void load(Properties saved) {
        best = (long) number(saved, "blocks.best", 0);
    }

    @Override
    void save(Properties saved) {
        saved.setProperty("blocks.best", Long.toString(best));
    }

    void start() {
        for (int[] row : board) Arrays.fill(row, 0);
        cleared.clear();
        score = lines = 0;
        dead = runs = false;
        appear(pull());
    }

    /** Every shape once before one comes again. */
    private int pull() {
        if (bag.isEmpty()) {
            for (int i = 0; i < SHAPES.length; i++) bag.add(i);
            Collections.shuffle(bag, random);
        }
        int drawn = next;
        next = bag.removeLast();
        return drawn;
    }

    void appear(int which) {
        shape = which;
        piece = cells(which);
        x = (WIDE - side(piece)) / 2;
        y = which == 0 ? -1 : 0;
        dead = !fits(piece, x, y);
    }

    private static boolean[] cells(int shape) {
        boolean[] cells = new boolean[SHAPES[shape].length()];
        for (int i = 0; i < cells.length; i++) cells[i] = SHAPES[shape].charAt(i) == '#';
        return cells;
    }

    private static int side(boolean[] cells) {
        return (int) Math.sqrt(cells.length);
    }

    private boolean fits(boolean[] cells, int atX, int atY) {
        int side = side(cells);
        for (int i = 0; i < cells.length; i++) {
            if (!cells[i]) continue;
            int cellX = atX + i % side;
            int cellY = atY + i / side;
            if (cellX < 0 || cellX >= WIDE || cellY < 0 || cellY >= HIGH || board[cellY][cellX] != 0) return false;
        }
        return true;
    }

    boolean move(int dx, int dy) {
        if (!fits(piece, x + dx, y + dy)) return false;
        x += dx;
        y += dy;
        return true;
    }

    /** Clockwise. At a wall it moves aside for that, up to two fields. */
    boolean turn() {
        int side = side(piece);
        boolean[] turned = new boolean[piece.length];
        for (int i = 0; i < piece.length; i++) turned[i % side * side + side - 1 - i / side] = piece[i];
        for (int[] aside : new int[][] {{0, 0}, {-1, 0}, {1, 0}, {0, 1}, {-2, 0}, {2, 0}, {0, -1}}) {
            if (!fits(turned, x + aside[0], y + aside[1])) continue;
            piece = turned;
            x += aside[0];
            y += aside[1];
            return true;
        }
        return false;
    }

    /** One row down, or it stays and the next one comes. */
    void fall() {
        if (move(0, 1)) return;
        int side = side(piece);
        for (int i = 0; i < piece.length; i++) if (piece[i]) board[y + i / side][x + i % side] = shape + 1;
        landed = true;
        sweep();
        appear(pull());
    }

    /** As far as it goes. */
    void drop() {
        while (move(0, 1)) score += 2;
        fall();
    }

    private void sweep() {
        List<Integer> full = new ArrayList<>();
        for (int row = 0; row < HIGH; row++) if (Arrays.stream(board[row]).allMatch(cell -> cell != 0)) full.add(row);
        if (full.isEmpty()) return;
        for (int row : full) {
            System.arraycopy(board, 0, board, 1, row);
            board[0] = new int[WIDE];
        }
        score += (long) POINTS[full.size()] * level();
        lines += full.size();
        cleared.clear();
        cleared.addAll(full);
        swept = true;
    }

    int level() {
        return 1 + lines / LINES_PER_LEVEL;
    }

    /** Milliseconds for each row. */
    private long pace() {
        return Math.max(70, 720 - 65L * (level() - 1));
    }

    @Override
    void key(int key) {
        boolean left = key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_A;
        boolean right = key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_D;
        boolean down = key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_S;
        boolean up = key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W;
        boolean space = key == GLFW.GLFW_KEY_SPACE;
        if (!left && !right && !down && !up && !space) return;
        // The key you still press when it is over must not start the next round.
        if (dead && System.nanoTime() / 1_000_000 - died < 700) return;
        if (!runs || dead) {
            if (dead) start();
            runs = true;
            // The one that starts it does nothing else.
            turnFree = dropFree = false;
            return;
        }
        if (left) move(-1, 0);
        if (right) move(1, 0);
        if (down && move(0, 1)) score++;
        if (up && turnFree) turn();
        if (space && dropFree) drop();
        if (up) turnFree = false;
        if (space) dropFree = false;
    }

    @Override
    List<Score> scores() {
        return List.of(new Score("blocks.best", "Score", "Best score", Kind.COUNT, best));
    }

    @Override
    List<String> info() {
        return List.of("Best " + "%,d".formatted(best), (dead || score == 0 ? "Last " : "Waits at ") + "%,d".formatted(score));
    }

    @Override
    void draw(Pad pad, long now) {
        if (now - last > AWAY) runs = false;
        last = now;
        if (!pad.held(GLFW.GLFW_KEY_UP) && !pad.held(GLFW.GLFW_KEY_W)) turnFree = true;
        if (!pad.held(GLFW.GLFW_KEY_SPACE)) dropFree = true;
        if (runs && !dead && now - stepped >= pace()) {
            stepped = now;
            fall();
        }
        if (landed) {
            stepped = now;
            if (swept) flashed = now;
            pad.play(swept ? SoundEvents.PLAYER_LEVELUP : SoundEvents.STONE_PLACE, swept ? 0.3f : 0.4f, swept ? 1.4f : 1);
            if (dead) {
                died = now;
                pad.play(SoundEvents.PLAYER_HURT, 0.4f, 1);
            }
        }
        landed = swept = false;
        best = Math.max(best, score);

        pad.fill(LEFT - 2, TOP - 2, WIDE * CELL + 4, HIGH * CELL + 4, 0xFF4A4A60);
        for (int i = 0; i < WIDE; i++) pad.fill(LEFT + i * CELL, TOP, CELL, HIGH * CELL, i % 2 == 0 ? 0xFF14141E : 0xFF181824);
        for (int row = 0; row < HIGH; row++) for (int column = 0; column < WIDE; column++) if (board[row][column] != 0) block(pad, board[row][column] - 1, LEFT + column * CELL, TOP + row * CELL);
        int side = side(piece);
        int low = y;
        while (fits(piece, x, low + 1)) low++;
        for (int i = 0; i < piece.length; i++) if (piece[i]) pad.outline(LEFT + (x + i % side) * CELL, TOP + (low + i / side) * CELL, CELL, CELL, 0x70FFFFFF);
        for (int i = 0; i < piece.length; i++) if (piece[i]) block(pad, shape, LEFT + (x + i % side) * CELL, TOP + (y + i / side) * CELL);
        if (now - flashed < FLASH) for (int row : cleared) pad.fill(LEFT, TOP + row * CELL, WIDE * CELL, CELL, (int) (220 * (1 - (now - flashed) / (double) FLASH)) << 24 | 0xFFFFFF);

        pad.text("Next", SIDE, 8, pad.scheme.faint);
        boolean[] coming = cells(next);
        int wide = side(coming);
        for (int i = 0; i < coming.length; i++) if (coming[i]) block(pad, next, SIDE + i % wide * CELL, 21 + i / wide * CELL);
        fact(pad, "Score", "%,d".formatted(score), 52);
        fact(pad, "Best", "%,d".formatted(best), 76);
        fact(pad, "Rows", String.valueOf(lines), 100);
        fact(pad, "Level", String.valueOf(level()), 124);
        if (runs && !dead) return;
        pad.above();
        pad.fill(22, 48, 156, 58, 0xE0101018);
        pad.middle(dead ? "%,d".formatted(score) + " points" + (score >= best && best > 0 ? ", your best!" : "") : "Falling Blocks", 100, 54, dead ? Pad.BAD : Pad.GOOD);
        pad.middle("Arrows move, up turns it", 100, 67, pad.scheme.text);
        pad.middle("Space drops it", 100, 79, pad.scheme.text);
        pad.middle(dead ? "Any of them tries again" : "Any of them starts", 100, 92, pad.scheme.faint);
    }

    private static void fact(Pad pad, String name, String value, int y) {
        pad.text(name, SIDE, y, pad.scheme.faint);
        pad.text(value, SIDE, y + 10, pad.scheme.text);
    }

    private static void block(Pad pad, int shape, int x, int y) {
        pad.picture(BLOCKS[shape], x, y, CELL, CELL);
        pad.fill(x + CELL - 1, y, 1, CELL, 0x50000000);
        pad.fill(x, y + CELL - 1, CELL, 1, 0x50000000);
    }
}
