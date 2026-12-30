package dev.eclipse.live;

import java.util.List;
import java.util.Properties;
import java.util.Random;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** Space or a click flaps. Do not touch the pillars. */
final class FlappyPhantom extends MiniGame {
    static final int PHANTOM = 46;
    static final int PILLAR = 22;
    private static final int GROUND = 150;
    private static final double GRAVITY = 430;
    private static final double FLAP = 145;
    private static final int BETWEEN = 92;
    /** Away from the window for this long, and it waits for you. */
    private static final long AWAY = 400;

    private final Random random = new Random();
    /** The left side of each pillar and the middle of its gap. */
    final double[][] pillars = new double[4][2];
    double y;
    double speed;
    int score;
    private int best;
    private boolean flying;
    private boolean dead;
    private boolean flapped;
    private long last;
    private long died;

    FlappyPhantom() {
        super("Flappy Phantom", Items.PHANTOM_MEMBRANE, 0x3A4AB0);
        start();
    }

    @Override
    void load(Properties saved) {
        best = (int) number(saved, "phantom.best", 0);
    }

    @Override
    void save(Properties saved) {
        saved.setProperty("phantom.best", Integer.toString(best));
    }

    void start() {
        y = 70;
        speed = 0;
        score = 0;
        dead = false;
        flying = false;
        for (int i = 0; i < pillars.length; i++) pillars[i] = new double[] {Pad.WIDTH + 40 + i * BETWEEN, middle()};
    }

    private double middle() {
        return 40 + random.nextInt(70);
    }

    /** Half the gap. It gets a little smaller as you go. */
    double gap() {
        return Math.max(24, 31 - score * 0.2);
    }

    void flap() {
        // The key you still press when you hit something must not start the next round.
        if (dead && System.nanoTime() / 1_000_000 - died < 500) return;
        if (dead) start();
        flying = true;
        speed = -FLAP;
        flapped = true;
    }

    /** Moves on, and says whether it hit something. */
    boolean move(double seconds) {
        speed += GRAVITY * seconds;
        y = Math.max(4, y + speed * seconds);
        for (double[] pillar : pillars) {
            boolean ahead = pillar[0] + PILLAR >= PHANTOM;
            pillar[0] -= (62 + Math.min(40, score)) * seconds;
            if (ahead && pillar[0] + PILLAR < PHANTOM) score++;
            if (pillar[0] < -PILLAR) {
                pillar[0] += pillars.length * BETWEEN;
                pillar[1] = middle();
            }
            if (pillar[0] < PHANTOM + 6 && pillar[0] + PILLAR > PHANTOM - 6 && Math.abs(y - pillar[1]) > gap() - 4) return true;
        }
        return y > GROUND - 4;
    }

    @Override
    void key(int key) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W) flap();
    }

    @Override
    List<String> info() {
        return List.of("Best " + best, (dead || score == 0 ? "Last " : "Waits at ") + score);
    }

    @Override
    void draw(Pad pad, long now) {
        if (now - last > AWAY) flying = false;
        if (flying && !dead && move(Math.min(now - last, 50) / 1000.0)) {
            dead = true;
            died = now;
            best = Math.max(best, score);
            pad.play(SoundEvents.PHANTOM_DEATH, 0.5f, 1);
        }
        last = now;
        if (flapped) pad.play(SoundEvents.PHANTOM_FLAP, 0.4f, 1.3f);
        flapped = false;
        pad.fill(0, 0, Pad.WIDTH, Pad.HEIGHT, 0xFF0B1030);
        for (int i = 0; i < 30; i++) pad.fill((int) (Stage.hash(i, 1, 1) * Pad.WIDTH), (int) (Stage.hash(i, 2, 1) * 130), 1, 1, i % 4 == 0 ? 0xFFFFFFFF : 0xFF7C86B8);
        pad.fill(160, 14, 20, 20, 0xFFE8E8F4);
        pad.fill(164, 19, 4, 4, 0xFFC4C6D8);
        pad.fill(172, 26, 5, 5, 0xFFC4C6D8);
        for (double[] pillar : pillars) {
            pillar(pad, (int) pillar[0], 0, (int) (pillar[1] - gap()), false);
            pillar(pad, (int) pillar[0], (int) (pillar[1] + gap()), GROUND, true);
        }
        pad.fill(0, GROUND, Pad.WIDTH, Pad.HEIGHT - GROUND, 0xFF3E3750);
        pad.fill(0, GROUND, Pad.WIDTH, 2, 0xFF6E5F92);
        phantom(pad, (int) y, dead ? 0 : (int) Math.round(3 * Math.sin(now / 70.0)));
        pad.big(String.valueOf(score), Pad.WIDTH / 2, 8, 2, 0xFFFFFFFF);
        if (flying && !dead) {
            pad.spot(0, 0, Pad.WIDTH, Pad.HEIGHT, this::flap);
            return;
        }
        pad.middle(dead ? "Best: " + best : "Space or click to flap", Pad.WIDTH / 2, 56, 0xFFFFFFFF);
        if (dead) pad.middle("Space or click to fly again", Pad.WIDTH / 2, 70, 0xFFB8BEDC);
        pad.spot(0, 0, Pad.WIDTH, Pad.HEIGHT, this::flap);
    }

    /** Cut off at the edges of the game. */
    private static void pillar(Pad pad, int x, int from, int to, boolean below) {
        part(pad, x, from, PILLAR, to - from, 0xFF4B4560);
        part(pad, x + 2, from, 4, to - from, 0xFF6A6186);
        part(pad, x - 2, below ? from : to - 6, PILLAR + 4, 6, 0xFF7E6A98);
    }

    private static void part(Pad pad, int x, int y, int width, int height, int argb) {
        int from = Math.max(0, x);
        int to = Math.min(Pad.WIDTH, x + width);
        if (from < to && height > 0) pad.fill(from, y, to - from, height, argb);
    }

    private static void phantom(Pad pad, int y, int wing) {
        pad.fill(PHANTOM - 14, y - 1 - wing, 9, 3, 0xFF43548E);
        pad.fill(PHANTOM - 7, y - 2, 13, 5, 0xFF5268B0);
        pad.fill(PHANTOM - 4, y - 4 + wing, 8, 3, 0xFF7288D0);
        pad.fill(PHANTOM - 2, y - 6 + 2 * wing, 5, 3, 0xFF8CA0E4);
        pad.fill(PHANTOM + 5, y - 2, 5, 4, 0xFF6078C4);
        pad.fill(PHANTOM + 7, y - 1, 2, 1, 0xFF7CFF6A);
    }
}
