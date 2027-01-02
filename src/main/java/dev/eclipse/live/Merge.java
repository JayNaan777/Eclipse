package dev.eclipse.live;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import java.util.stream.IntStream;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** 2048 with ores: the arrow keys push everything, and two of the same become the next one. */
final class Merge extends MiniGame {
    private record Move(int from, int to, int value) {}

    static final int SIDE = 4;
    private static final int CELL = 38;
    private static final long SLIDE = 90;
    private static final long POP = 120;
    /** For 2, 4, 8 and so on. */
    private static final List<Item> ITEMS = List.of(Items.COBBLESTONE, Items.COAL, Items.COPPER_INGOT, Items.IRON_INGOT, Items.LAPIS_LAZULI, Items.REDSTONE, Items.GOLD_INGOT, Items.EMERALD, Items.DIAMOND, Items.NETHERITE_INGOT, Items.NETHER_STAR, Items.DRAGON_EGG);
    private static final int[] COLOURS = {0xFF4A4A55, 0xFF33333B, 0xFF8A5232, 0xFF7C7C88, 0xFF2C489A, 0xFF962828, 0xFFB08A20, 0xFF1E8A46, 0xFF2A8FA0, 0xFF54404C, 0xFF8A86B8, 0xFF5A1FA0};

    private final Random random;
    /** 0 is empty, 1 is a 2, 2 is a 4 and so on. */
    int[] board = new int[SIDE * SIDE];
    long score;
    private long best;
    private boolean sure;
    private List<Move> moves = List.of();
    /** Cells that are new or just became more. */
    private final List<Integer> popped = new ArrayList<>();
    private boolean pushed;
    private boolean merged;
    private long pushedAt;

    Merge() {
        this(new Random());
    }

    Merge(Random random) {
        super("2048", Items.DIAMOND, 0xB0761E);
        this.random = random;
        start();
    }

    @Override
    void load(Properties saved) {
        best = (long) number(saved, "merge.best", 0);
        String[] cells = saved.getProperty("merge.board", "").split(",");
        if (cells.length != board.length) return;
        int[] read = new int[board.length];
        for (int i = 0; i < read.length; i++) {
            if (!cells[i].matches("1?\\d")) return;
            read[i] = Integer.parseInt(cells[i]);
        }
        if (Arrays.stream(read).allMatch(value -> value == 0)) return;
        board = read;
        score = (long) number(saved, "merge.score", 0);
        popped.clear();
    }

    @Override
    void save(Properties saved) {
        saved.setProperty("merge.best", Long.toString(best));
        saved.setProperty("merge.score", Long.toString(score));
        saved.setProperty("merge.board", String.join(",", Arrays.stream(board).mapToObj(Integer::toString).toList()));
    }

    private void start() {
        board = new int[board.length];
        score = 0;
        moves = List.of();
        popped.clear();
        add();
        add();
    }

    private void add() {
        int[] free = IntStream.range(0, board.length).filter(i -> board[i] == 0).toArray();
        int at = free[random.nextInt(free.length)];
        board[at] = random.nextInt(10) == 0 ? 2 : 1;
        popped.add(at);
    }

    /** Pushes everything to one side. False when nothing moves, which does not count as a turn. */
    boolean push(int dx, int dy) {
        int[] next = new int[board.length];
        List<Move> way = new ArrayList<>();
        List<Integer> more = new ArrayList<>();
        long won = 0;
        for (int line = 0; line < SIDE; line++) {
            int to = 0;
            int before = 0;
            for (int k = 0; k < SIDE; k++) {
                int from = cell(line, k, dx, dy);
                int value = board[from];
                if (value == 0) continue;
                boolean same = value == before;
                int target = cell(line, same ? to - 1 : to++, dx, dy);
                next[target] = same ? value + 1 : value;
                if (same) {
                    won += 1L << value + 1;
                    more.add(target);
                }
                // One that just became more waits for the next turn.
                before = same ? 0 : value;
                way.add(new Move(from, target, value));
            }
        }
        if (Arrays.equals(board, next)) return false;
        board = next;
        moves = way;
        popped.clear();
        popped.addAll(more);
        score += won;
        best = Math.max(best, score);
        merged = !more.isEmpty();
        add();
        return true;
    }

    /** The one that is so far from the side everything is pushed to. */
    private static int cell(int line, int k, int dx, int dy) {
        int along = dx + dy < 0 ? k : SIDE - 1 - k;
        return dx != 0 ? line * SIDE + along : along * SIDE + line;
    }

    boolean isOver() {
        for (int i = 0; i < board.length; i++) {
            if (board[i] == 0 || i % SIDE < SIDE - 1 && board[i] == board[i + 1] || i + SIDE < board.length && board[i] == board[i + SIDE]) return false;
        }
        return true;
    }

    @Override
    void key(int key) {
        pushed |= switch (key) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> push(-1, 0);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> push(1, 0);
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> push(0, -1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> push(0, 1);
            default -> false;
        };
        sure = false;
    }

    @Override
    List<Score> scores() {
        return List.of(new Score("merge.best", "Score", "Best score", Kind.COUNT, best));
    }

    @Override
    List<String> info() {
        return List.of("Score " + Market.coins(score) + (isOver() ? ", no more moves" : ""), "Best " + Market.coins(best));
    }

    @Override
    void draw(Pad pad, long now) {
        if (pushed) {
            pushedAt = now;
            pad.play(merged ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.STONE_PLACE, 0.25f, merged ? 1.2f : 1.5f);
        }
        pushed = false;
        for (int i = 0; i < board.length; i++) pad.fill(x(i), y(i), CELL - 2, CELL - 2, pad.scheme.inner);
        long since = now - pushedAt;
        if (since < SLIDE) {
            float share = Stage.smooth(since / (float) SLIDE, 0, 1);
            for (Move move : moves) tile(pad, Math.round(Stage.mix(x(move.from), x(move.to), share)), Math.round(Stage.mix(y(move.from), y(move.to), share)), CELL - 2, move.value);
        } else {
            for (int i = 0; i < board.length; i++) {
                if (board[i] == 0) continue;
                float pop = popped.contains(i) && since < SLIDE + POP ? (since - SLIDE) / (float) POP : 1;
                int size = Math.round((CELL - 2) * (0.6f + 0.4f * pop));
                int off = (CELL - 2 - size) / 2;
                tile(pad, x(i) + off, y(i) + off, size, board[i]);
            }
        }
        pad.middle("Score", 178, 8, pad.scheme.faint);
        pad.middle(Market.coins(score), 178, 19, pad.scheme.accent());
        pad.middle("Best", 178, 36, pad.scheme.faint);
        pad.middle(Market.coins(best), 178, 47, pad.scheme.text);
        pad.middle("Arrow", 178, 76, pad.scheme.faint);
        pad.middle("keys", 178, 87, pad.scheme.faint);
        pad.button(sure ? "Sure?" : "New", 160, 140, 36, true, () -> {
            if (sure || isOver()) start();
            sure = !sure && !isOver();
        });
        if (!isOver()) return;
        pad.above();
        pad.fill(4, 62, 4 * CELL - 2, 34, 0xD0101018);
        pad.big("No more moves", 4 + 2 * CELL, 72, 1.4f, Pad.BAD);
    }

    private static int x(int cell) {
        return 4 + cell % SIDE * CELL;
    }

    private static int y(int cell) {
        return 4 + cell / SIDE * CELL;
    }

    private static void tile(Pad pad, int x, int y, int size, int value) {
        int kind = Math.min(value, ITEMS.size()) - 1;
        pad.plate(x, y, size, size, COLOURS[kind], false, false);
        pad.item(ITEMS.get(kind), x + size / 2f - 9, y + 3, 18);
        String number = value < 14 ? String.valueOf(1 << value) : (1 << value - 10) + "k";
        pad.middle(number, x + size / 2, y + size - 11, 0xFFFFFFFF);
    }
}
