package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.clamp;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.mix;
import static dev.eclipse.live.Stage.noise;
import static dev.eclipse.live.Stage.smooth;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.sounds.SoundEvents;

/** A Scatha rushes through tunnels, each time another one, until it is close enough for a lasso. Its way is a different one each time. */
final class ScathaScene extends Film {
    private static final int TUNNELS = 6;
    /** When it comes into each tunnel. In the last one it is caught. */
    private static final float[] PASSES = {0.6f, 1.75f, 2.9f, 4.05f};
    private static final float SPEED = 155;
    private static final float THROW = 5.1f;
    private static final float CATCH = 5.95f;
    private static final float PULL = 6.5f;
    private static final float TITLE = 7.5f;
    private static final float OUT = 10.5f;
    private static final float END = 12.2f;
    private static final int PURPLE = 0xFFB168FF;
    private static final int PARTS = 16;
    private static final float GAP = 5;

    private final Voxels rock = new Voxels();
    private final Voxels crystals = new Voxels();
    private final Voxels part = new Voxels();
    private final Voxels head = new Voxels();
    /** The tunnels it takes, 0 is the closest. */
    final int[] way = new int[PASSES.length + 1];
    private final int first;

    // Where the camera looks, and which way a piece of the worm looks.
    private float eye;
    private float yaw;
    private float pitch;

    ScathaScene() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        first = random.nextBoolean() ? 1 : -1;
        // It stays more than three tunnels away, then one to three.
        way[0] = random.nextInt(3, TUNNELS);
        for (int i = 1; i < PASSES.length; i++) way[i] = 3 + (way[i - 1] - 3 + random.nextInt(1, 3)) % 3;
        way[PASSES.length] = random.nextInt(3);

        for (int i = 0; i < TUNNELS; i++) {
            for (int x = -20; x <= 20; x++) {
                if (Math.abs(x) > 18.5f - i * 0.4f + 2.5f * hash(x, i, 3)) continue;
                for (int high = 0; high < 6; high++) for (int deep = 0; deep < 6; deep++) {
                    float dy = high - 2.5f;
                    float dz = 2 - deep;
                    boolean closed = deep == 0 && (Math.abs(x) > 13 || noise(x * 0.42f + 50, i * 7 + 3, 1) > 0.66f && (Math.abs(x) > 4 || i > 2));
                    if (high > 0 && high < 5 && !closed && dy * dy + dz * dz < 6.3f + 0.9f * hash(x, high, i)) continue;
                    boolean gem = hash(x, high + i * 6, deep) < 0.07f;
                    int stone = blend(0xFF3E3750, 0xFF675A80, noise(x * 0.3f + 30, high * 0.3f + i * 2, deep * 0.3f));
                    rock.put(x, i * 6 + high, -i * 5 - deep, bright(gem ? 0xFF9A55E8 : stone, (0.82f + 0.3f * hash(x, high, deep + i * 9)) * (deep > 0 && high < 5 ? 0.42f : 1)));
                }
            }
        }
        rock.done();
        for (int spire = 0; spire < 34; spire++) {
            int i = spire % (TUNNELS + 1);
            float px = (spire * 37 % 101 - 50) * 1.02f;
            if (Math.abs(px) < 14 && i < 3) px += px < 0 ? -20 : 20;
            float base = i * 18;
            float pz = axisZ(i) + 6;
            float tall = 3 + 5 * hash(spire, 3, 1);
            crystals.bar(px, base - 1, pz, px + 4 * (hash(spire, 4, 1) - 0.5f), base + tall, pz + 1.5f, 1.4f, 0.5f, (x, y, z) -> blend(blend(0xFF5A2A9A, 0xFFA65CF5, clamp((y - base) / tall + 0.1f)), 0xFFF0CCFF, hash(x, y, z) < 0.12f ? 0.8f : clamp((y - base) / tall - 0.5f)));
        }
        crystals.done();

        Voxels.Paint hide = (x, y, z) -> bright(y > 1 ? blend(0xFF4B4258, 0xFF7E6A98, noise(x * 0.5f, y * 0.5f, z * 0.5f)) : 0xFFC9B79C, 0.86f + 0.26f * hash(x, y, z));
        part.ball(0, 0, 0, 3.7f, 3.7f, 2.6f, hide).bar(0, 3, 0, 0, 5.6f, -1, 1.1f, 0.5f, Voxels.plain(0xFFC98BFF)).done();
        head.ball(0, 0, 0, 5.4f, 5.2f, 5, hide);
        head.ball(0, -0.5f, 4, 3.7f, 3.5f, 1.6f, Voxels.plain(0xFF3A0A1C)).ball(0, -0.5f, 5, 2.2f, 2, 1.2f, Voxels.plain(0xFF12020A));
        for (int tooth = 0; tooth < 10; tooth++) {
            double angle = Math.TAU * tooth / 10;
            head.bar(3.8f * cos(angle), -0.5f + 3.6f * sin(angle), 5, 2.7f * cos(angle), -0.5f + 2.5f * sin(angle), 7, 0.6f, 0.5f, (x, y, z) -> 0xFFF6EED6);
        }
        for (int side = -1; side <= 1; side += 2) {
            head.box(side * 4 - 1, 3, 3, side * 4 + 1, 4, 4, (x, y, z) -> 0xFFFFE24A).put(side * 4, 5, 3, 0xFFFFE24A);
            head.bar(side * 3, 4, -1, side * 7, 9, -4, 1.1f, 0.5f, Voxels.plain(0xFFC98BFF));
        }
        head.bar(0, 5, 0, 0, 10, -4, 1.2f, 0.5f, Voxels.plain(0xFFE2B4FF)).done();
    }

    private static float axisY(int tunnel) {
        return tunnel * 18 + 9;
    }

    private static float axisZ(int tunnel) {
        return 8 - tunnel * 15;
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float roaring = smooth(t, TITLE - 0.3f, TITLE - 0.2f) * (1 - smooth(t, TITLE + 0.5f, TITLE + 0.8f));
        float close = smooth(t, PULL - 0.1f, TITLE - 0.1f);
        float rumble = 0;
        for (int i = 0; i < PASSES.length; i++) rumble += (1.3f - way[i] * 0.16f) * smooth(t, PASSES[i], PASSES[i] + 0.2f) * (1 - smooth(t, PASSES[i] + 0.8f, PASSES[i] + 1.1f));
        // The camera goes after it.
        float level = way[0];
        for (int i = 1; i < way.length; i++) level = mix(level, way[i], i < PASSES.length ? smooth(t, PASSES[i] - 0.3f, PASSES[i] + 0.35f) : smooth(t, THROW - 0.2f, CATCH - 0.1f));
        eye = mix(mix(36, axisY(0) + 18 * level, 0.55f), 22, close);
        float shown = open(stage, t, mix(-0.16f, 0.16f, smooth(t, 0, END)), 0.1f, mix(100 - 6 * level, 92, close), eye, 0.003f * rumble + 0.016f * kick(t, CATCH, 6) + 0.01f * kick(t, PULL, 5) + 0.008f * roaring);
        shadow(stage, 50, shown);
        mountain(stage, t, shown, close);
        motes(stage, stage.light, t, 70, 0.05f, 0.28f, alpha(PURPLE, 0.6f * shown));

        for (int i = 0; i < PASSES.length; i++) pass(stage, t, i);
        if (t > CATCH - 0.6f) {
            stage.glow(stage.lightBehind, 0, 24, 10, 46 * close + 0.01f, alpha(0xFF7A2FD0, 0.45f * close * shown));
            for (int i = PARTS - 1; i >= 0; i--) {
                caught(i, t);
                if (Math.abs(x) < 50) piece(stage, i == 0 ? head : part, (i == 0 ? 1.25f + 0.1f * roaring : 1.2f) * (1 - i * 0.022f), t, i, 1);
            }
            int last = way[PASSES.length];
            rubble(stage, 0, axisY(last), axisZ(last) + 6, t - CATCH, 1.6f, 50, 30, 18, 0.9f, i -> bright(hash(i, 2, 2) < 0.3f ? 0xFF7E48C0 : 0xFF4A4354, 0.7f + 0.6f * hash(i, 1, 1)), 0, 8);
        }
        lasso(stage, t);
        roar(stage, 0, 26, 40, t, TITLE - 0.3f, TITLE + 0.5f, 55, 0xFFD9A8FF);
        title(stage, label, "SCATHA", t, TITLE, OUT + 0.1f, 0xFFF8E4FF, 0xFF8A3FE0, Leave.FALL);
    }

    private void mountain(Stage stage, float t, float shown, float close) {
        float dark = 1 - 0.5f * close;
        stage.place(0, 1.5f, 14, 0, 0, 0, 3);
        show(stage, rock, 0.12f, i -> {
            float grown = pop(t, 0.012f * Math.abs(rock.x[i]) + 0.01f * rock.y[i], 0.35f + 0.012f * Math.abs(rock.x[i]) + 0.01f * rock.y[i]);
            half *= grown;
            // The further away, the more it is in the haze.
            colour = alpha(bright(blend(colour, 0xFF2A2144, 0.1f * Math.floorDiv(rock.y[i], 6)), dark), shown);
        });
        stage.still();
        show(stage, crystals, 0.4f, i -> {
            float grown = pop(t, 0.4f + 0.004f * crystals.y[i], 0.8f + 0.004f * crystals.y[i]);
            half *= grown;
            float ring = 0.5f + 0.5f * sin(t * 4 - crystals.x[i] * 0.12f + crystals.y[i] * 0.2f);
            colour = alpha(bright(blend(colour, 0xFFFFE8FF, 0.3f * ring), dark), shown);
        });
    }

    /** Draws a piece of the worm at x, y and z, which looks along the way it goes. */
    private void piece(Stage stage, Voxels model, float size, float t, int number, float shade) {
        stage.place(x, y, z, yaw, pitch, 0, size);
        show(stage, model, 0.12f, i -> {
            boolean light = (colour >> 16 & 255) > 190 && (colour & 255) != 0x9C && model.y[i] > 2;
            colour = bright(colour, shade);
            if (light) glow = 0.8f + 0.2f * sin(t * 6 - number * 0.5f);
        });
        stage.still();
    }

    /** Through a tunnel from one side to the other. The next time it comes from the side where it went in. */
    private void pass(Stage stage, float t, int number) {
        float since = t - PASSES[number];
        if (since < 0 || since > 2) return;
        int to = number % 2 == 0 ? first : -first;
        int tunnel = way[number];
        for (int side = -1; side <= 1; side += 2) {
            float at = side < 0 ? 0.07f : 0.6f;
            rubble(stage, side * to * 37, axisY(tunnel), axisZ(tunnel) + 6, since - at, 1.3f, 34, 22, 14, 0.9f, i -> bright(0xFF5A5070, 0.7f + 0.6f * hash(i, 1, 1)), 0.1f, number * 2 + side);
        }
        float front = since * SPEED - 52;
        if (front < 60) stage.glow(stage.light, to * front, axisY(tunnel), axisZ(tunnel) + 3, 15, alpha(PURPLE, 0.35f * (1 - smooth(front, 36, 48)) * smooth(front, -48, -36)));
        for (int i = PARTS - 1; i >= 0; i--) {
            along(tunnel, to, front - i * GAP);
            if (Math.abs(x) < 50) piece(stage, i == 0 ? head : part, (i == 0 ? 1.25f : 1.2f) * (1 - i * 0.022f), t, i, 1.1f - 0.06f * tunnel);
        }
    }

    /** Puts a piece in a tunnel. It winds a little on its way. */
    private void along(int tunnel, int to, float far) {
        x = to * far;
        y = axisY(tunnel) + 1.1f * sin(far * 0.16);
        z = axisZ(tunnel) + 0.9f * cos(far * 0.13);
        yaw = to * (float) Math.PI / 2;
        pitch = -0.17f * cos(far * 0.16);
    }

    /** The last time: it runs into the lasso, is pulled out of its tunnel, and hangs in front of you. */
    private void caught(int i, float t) {
        int to = PASSES.length % 2 == 0 ? first : -first;
        float after = t - CATCH;
        // The pieces behind run into the ones in front.
        float jam = 1 - 0.3f * smooth(after, 0, 0.12f) * (1 - 0.6f * smooth(after, 0.12f, 0.5f));
        along(way[PASSES.length], to, (after < 0 ? after * 105 : 5 * sin(after * 9) * (float) Math.exp(-after * 5)) - i * GAP * jam);
        if (after < 0) return;
        float wild = smooth(after, 0, 0.1f) * (1 - 0.8f * smooth(t, TITLE, TITLE + 1)) * Math.max(0.15f, 1 - i * 0.09f);
        y += wild * 1.6f * sin(t * 23 - i * 0.7);
        float out = smooth(t, PULL + i * 0.022f, PULL + 0.75f + i * 0.022f);
        float share = 1 - i / (PARTS - 1f);
        float angle = share * 7.6f + 1.4f;
        float wide = 13 * (1 - 0.62f * share) * (1 - slow(share, 0.7f, 1));
        float sway = sin(t * 1.9 - share * 2.5) * 2 * share + wild * 1.4f * sin(t * 17 - i * 0.6);
        float leave = slow(t, OUT + i * 0.012f, OUT + 0.7f + i * 0.012f);
        float toX = cos(angle) * wide + sway + 10 * leave;
        float toY = -8 + 35 * share + (share > 0.85f ? (share - 0.85f) * -20 : 0) - 60 * leave;
        float toZ = 30 + sin(angle) * wide + 7 * slow(share, 0.72f, 1) + 12 * leave;
        x = mix(x, toX, out);
        y = mix(y, toY, out) + 7 * sin(out * Math.PI);
        z = mix(z, toZ, out);
        yaw = mix(yaw, i == 0 ? 0.05f * sway : (float) Math.IEEEremainder(-angle - yaw, Math.TAU) + yaw, out);
        pitch = mix(pitch, i == 0 ? 0.08f + 0.07f * sin(t * 2.3) + 0.4f * leave : -0.55f * (1 - slow(share, 0.7f, 1)), out);
    }

    /** A rope from your hand: it turns above you, flies out, closes around the worm's neck, and pulls. */
    private void lasso(Stage stage, float t) {
        if (t < THROW - 0.75f) return;
        float in = smooth(t, THROW - 0.75f, THROW - 0.35f);
        float fly = slow(t, THROW + 0.2f, CATCH);
        float tight = quick(t, CATCH - 0.03f, CATCH + 0.12f);
        float out = smooth(t, PULL + 0.04f, PULL + 0.8f);
        caught(2, Math.max(t, CATCH));
        float spin = t * 15;
        float cx = mix(7 + 2 * cos(spin), x, fly);
        float cy = mix(eye + 9 - 24 * (1 - in), y, fly) + 9 * sin(fly * Math.PI) * (1 - tight);
        float cz = mix(42, z, fly);
        float wide = mix(mix(8, 9.5f, fly), 5.3f, tight);
        // The loop lies flat above you, stands across the tunnel, and faces you in the end.
        float ux = 1 - fly;
        float uy = fly;
        float u = (float) Math.sqrt(ux * ux + uy * uy);
        float vy = 0.35f * (1 - fly) + 0.12f * sin(spin) * (1 - fly);
        float vx = out;
        float vz = 1 - out;
        float v = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
        int knots = 46;
        for (int i = 0; i < knots; i++) {
            float angle = (float) Math.TAU * i / knots + spin * (1 - fly);
            float a = cos(angle) * wide;
            float b = sin(angle) * wide;
            rope(stage, cx + a * ux / u + b * vx / v, cy + a * uy / u + b * vy / v, cz + b * vz / v, i);
        }
        // From the loop's lowest point to your hand, loose at first.
        float fromX = cx - ux / u * wide;
        float fromY = cy - uy / u * wide;
        float handX = 15 - 1.5f * kick(t, PULL, 4);
        float handY = eye - 17 - 3 * kick(t, PULL, 4);
        float handZ = 62;
        float loose = 7 * (1 - smooth(t, CATCH, CATCH + 0.1f)) + 2.2f * smooth(t, TITLE, TITLE + 0.6f) + 0.5f * sin(t * 40) * kick(t, CATCH, 3);
        float length = (float) Math.sqrt((fromX - handX) * (fromX - handX) + (fromY - handY) * (fromY - handY) + (cz - handZ) * (cz - handZ));
        int count = Math.max(1, Math.round(length));
        for (int i = 0; i <= count; i++) {
            float s = i / (float) count;
            rope(stage, mix(fromX, handX, s), mix(fromY, handY, s) - loose * sin(s * Math.PI) + loose * 0.4f * sin(s * 9 - t * 9) * (1 - s) * s * 4, mix(cz, handZ, s), i);
        }
    }

    private static void rope(Stage stage, float px, float py, float pz, int i) {
        stage.cube(px, py, pz, 0.66f, 0.5f * i, i % 3 == 0 ? 0xFF8A5A2C : 0xFFD8A860, 0.45f, Stage.ALL);
    }

    @Override
    public List<Cue> cues() {
        List<Cue> cues = new ArrayList<>(List.of(cue(0.2, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.7), cue(THROW - 0.6, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6, 1.4), cue(THROW - 0.2, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6, 1.5), cue(THROW + 0.2, SoundEvents.FISHING_BOBBER_THROW, 1, 0.7),
            cue(CATCH - 0.4, SoundEvents.GRAVEL_BREAK, 1, 0.6), cue(CATCH, SoundEvents.LEAD_TIED, 1, 0.8), cue(CATCH, SoundEvents.SILVERFISH_HURT, 1, 0.5), cue(CATCH + 0.3, SoundEvents.SILVERFISH_HURT, 1, 0.6), cue(PULL, SoundEvents.STONE_BREAK, 1, 0.5),
            cue(PULL + 0.1, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.6), cue(TITLE - 0.3, SoundEvents.RAVAGER_ROAR, 1, 1.2), cue(TITLE + 0.3, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.4), cue(OUT, SoundEvents.SILVERFISH_AMBIENT, 1, 0.6), cue(OUT + 0.1, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.5)));
        for (int i = 0; i < PASSES.length; i++) {
            // Louder the closer it is.
            float near = 1.1f - 0.14f * way[i];
            cues.add(cue(PASSES[i] + 0.05, SoundEvents.GRAVEL_BREAK, near, 0.5));
            cues.add(cue(PASSES[i] + 0.3, SoundEvents.SILVERFISH_AMBIENT, near, 0.5));
            cues.add(cue(PASSES[i] + 0.65, SoundEvents.GRAVEL_BREAK, near, 0.6));
        }
        return cues;
    }
}
