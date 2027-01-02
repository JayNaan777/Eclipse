package dev.eclipse.live;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** Eat, get longer, and do not bite yourself. */
final class Snake extends MiniGame {
    static final int WIDE = 20;
    static final int HIGH = 14;
    private static final int CELL = 10;
    private static final int TOP = 20;
    /** Away from the window for this long, and it waits for you. */
    private static final long AWAY = 400;
    /** One in so many is golden and makes you three longer. */
    private static final int GOLDEN = 6;

    private final Random random = new Random();
    /** The head is first. */
    final Deque<Integer> body = new ArrayDeque<>();
    /** What was pressed since the last step, because two keys can come between two steps. */
    private final Deque<int[]> turns = new ArrayDeque<>();
    int food;
    boolean golden;
    private int[] way = {1, 0};
    private int growing;
    private int best;
    private boolean runs;
    private boolean dead;
    private boolean ate;
    private long died;
    private long last;
    private long stepped;

    Snake() {
        super("Snake", Items.SLIME_BALL, 0x2E8A3E);
        start();
    }

    @Override
    void load(Properties saved) {
        best = (int) number(saved, "snake.best", 0);
    }

    @Override
    void save(Properties saved) {
        saved.setProperty("snake.best", Integer.toString(best));
    }

    void start() {
        body.clear();
        for (int x = 7; x > 3; x--) body.add(HIGH / 2 * WIDE + x);
        turns.clear();
        way = new int[] {1, 0};
        growing = 0;
        dead = runs = false;
        feed();
    }

    private void feed() {
        do food = random.nextInt(WIDE * HIGH);
        while (body.contains(food));
        golden = random.nextInt(GOLDEN) == 0;
    }

    int score() {
        return body.size() - 4;
    }

    void turn(int dx, int dy) {
        int[] before = turns.isEmpty() ? way : turns.getLast();
        // Not back into itself, and not the same way again.
        if (turns.size() < 3 && dx * before[0] + dy * before[1] == 0) turns.add(new int[] {dx, dy});
    }

    /** One field further. False when that hits something. */
    boolean step() {
        if (!turns.isEmpty()) way = turns.poll();
        int x = body.getFirst() % WIDE + way[0];
        int y = body.getFirst() / WIDE + way[1];
        int next = y * WIDE + x;
        // The end moves away at the same time.
        int end = growing > 0 ? -1 : body.removeLast();
        if (x < 0 || y < 0 || x >= WIDE || y >= HIGH || body.contains(next)) {
            if (end >= 0) body.addLast(end);
            return false;
        }
        growing = Math.max(0, growing - 1);
        body.addFirst(next);
        if (next != food) return true;
        growing += golden ? 3 : 1;
        ate = true;
        // Nobody gets this far, but then there would be no place for more.
        if (body.size() < WIDE * HIGH) feed();
        return true;
    }

    @Override
    void key(int key) {
        int[] turn = switch (key) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> new int[] {-1, 0};
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> new int[] {1, 0};
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> new int[] {0, -1};
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> new int[] {0, 1};
            default -> null;
        };
        if (turn == null && key != GLFW.GLFW_KEY_SPACE) return;
        // The key you still press when you hit something must not start the next round.
        if (dead && System.nanoTime() / 1_000_000 - died < 500) return;
        if (dead) start();
        runs = true;
        if (turn != null) turn(turn[0], turn[1]);
    }

    @Override
    List<Score> scores() {
        return List.of(new Score("snake.best", "Length", "Longest snake", Kind.COUNT, best == 0 ? 0 : best + 4));
    }

    @Override
    List<String> info() {
        return List.of("Best length " + (best + 4), (dead || score() == 0 ? "Last " : "Waits at ") + body.size());
    }

    @Override
    void draw(Pad pad, long now) {
        if (now - last > AWAY) runs = false;
        last = now;
        if (runs && !dead && now - stepped >= Math.max(65, 150 - 2 * score())) {
            stepped = now;
            if (!step()) {
                dead = true;
                died = now;
                pad.play(SoundEvents.PLAYER_HURT, 0.4f, 1);
            }
            best = Math.max(best, score());
        }
        if (ate) pad.play(SoundEvents.GENERIC_EAT.value(), 0.4f, 1.2f);
        ate = false;
        pad.text("Length " + body.size(), 6, 6, pad.scheme.text);
        pad.right("Best " + (best + 4), Pad.WIDTH - 6, 6, pad.scheme.faint);
        for (int i = 0; i < WIDE * HIGH; i++) pad.fill(i % WIDE * CELL, TOP + i / WIDE * CELL, CELL, CELL, (i % WIDE + i / WIDE) % 2 == 0 ? 0xFF23402A : 0xFF274730);
        float size = 11 + (float) Math.sin(now / 200d);
        pad.item(golden ? Items.GOLDEN_APPLE : Items.APPLE, food % WIDE * CELL + 5 - size / 2, TOP + food / WIDE * CELL + 5 - size / 2, size);
        pad.above();
        int part = 0;
        for (int at : body) {
            int colour = dead ? Stage.blend(0xFFE05050, 0xFF7A2020, part / (float) body.size()) : Stage.blend(0xFF9CF08A, 0xFF2A9A50, part / (float) body.size());
            int x = at % WIDE * CELL;
            int y = TOP + at / WIDE * CELL;
            // Without its corners it looks round.
            pad.fill(x + 1, y, CELL - 2, CELL, colour);
            pad.fill(x, y + 1, CELL, CELL - 2, colour);
            if (part++ == 0) for (int side = -1; side <= 1; side += 2) pad.fill(x + 4 + 2 * way[0] + side * 2 * Math.abs(way[1]), y + 4 + 2 * way[1] + side * 2 * Math.abs(way[0]), 2, 2, 0xFF101018);
        }
        if (runs && !dead) return;
        pad.fill(30, 30, 140, 34, 0xD0101018);
        pad.middle(dead ? "Length " + body.size() + (score() >= best && best > 0 ? ", your best!" : "") : "Snake", 100, 36, dead ? Pad.BAD : Pad.GOOD);
        pad.middle("Arrow keys to " + (dead ? "try again" : "start"), 100, 49, pad.scheme.text);
    }
}
