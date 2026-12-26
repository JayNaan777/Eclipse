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
    private static final float[] PASSES = {0.6f, 1.9f, 3.2f, 4.5f};
    private static final float SPEED = 72;
    private static final float THROW = 5.65f;
    private static final float CATCH = 6.5f;
    private static final float PULL = 7.05f;
    private static final float TITLE = 8.05f;
    private static final float OUT = 11.05f;
    private static final float END = 12.75f;
    private static final int PURPLE = 0xFFB168FF;
    /** A head and nine pieces behind it, as in the game. */
    private static final int PARTS = 10;
    private static final float SIZE = 1.05f;
    private static final float GAP = 9.4f * SIZE;
    /** How it slithers: a wave from side to side that runs to its tail. It stays at the same height, and every piece looks ahead. */
    private static final double WAVE_SECONDS = 1.26;
    private static final double WAVE_PARTS = 13;
    /** Where it looks when it hangs in front of you: not quite at you. */
    private static final float ASIDE = 0.55f;

    // As on the real one: 8 by 8 on every side. The top starts at the back, the sides start at the top and in front.
    private static final String[] HEAD_TOP = {"32344E 3F4162 3F4162 0C0D17 3F4162 32344E 3F4162 2F3149", "373954 1F2133 22253C 1F2133 1F2133 22253C 1F2133 373954", "1F2133 181A2A 1F2133 22253C 22253C 1F2133 181A2A 1F2133", "181A2A 181A2A 181A2A 181A2A 181A2A 181A2A 181A2A 181A2A", "313249 0F101D 181A2A 0F101D 0F101D 181A2A 0F101D 313249", "373954 3B3D5A 0F101D 3B3D5A 3B3D5A 0F101D 3B3D5A 373954", "3B3D5A 373954 3B3D5A 373954 373954 3B3D5A 373954 3B3D5A", "4F5179 3B3D5A 4F5179 3F4162 3F4162 4F5179 3B3D5A 4F5179"};
    private static final String[] HEAD_FACE = {"0F101D 181A2A 181A2A 0F101D 0F101D 181A2A 181A2A 0F101D", "181A2A 262737 373042 262737 262737 373042 262737 181A2A", "373042 303142 413448 373042 373042 413448 303142 373042", "E6E5E8 413448 E6E5E8 2D0808 2D0808 E6E5E8 413448 E6E5E8", "1E0909 2D0808 E6E5E8 480808 480808 E6E5E8 2D0808 1E0909", "E6E5E8 1E0909 3D0809 520608 3D0809 3D0809 2D0808 E6E5E8", "181A2A 262737 E6E5E8 2C2D3C 2C2D3C E6E5E8 262737 181A2A", "181A2A 262737 262737 2C2D3C 2C2D3C 262737 262737 181A2A"};
    private static final String[] HEAD_SIDE = {"4E527A 3A3E5A 373953 323449 171B2A 20212F 535782 3F4162", "3F4162 373953 323449 171B2A 202339 323449 202339 373953", "373953 323449 252637 252637 323449 3A3E5A 282B46 2D3044", "2A2B3E 252637 A01414 171B2A 171B2A 0F111C 191B30 252637", "171B2A 171B2A 171B2A 121423 0F111C 121423 141626 121423", "121423 0F111C 171B2A 121423 0F111C 121423 141626 0F111C", "0F111C 0F111C 0F111C 0F111C 0F111C 0F111C 0F111C 0F111C", "0F111C 0F111C 0F111C 0F111C 0F111C 0F111C 0F111C 0F111C"};
    private static final String[] BODY_TOP = {"373954 1F2133 22253C 1F2133 1F2133 22253C 1F2133 373954", "1F2133 181A2A 1F2133 22253C 22253C 1F2133 181A2A 1F2133", "181A2A 181A2A 1F2133 1F2133 1F2133 1F2133 181A2A 181A2A", "313249 0F101D 181A2A 1F2133 1F2133 181A2A 0F101D 313249", "373954 3B3D5A 0F101D 181A2A 181A2A 0F101D 3B3D5A 373954", "3B3D5A 373954 0F101D 181A2A 181A2A 0F101D 373954 3B3D5A", "3B3D5A 3B3D5A 3B3D5A 181A2A 181A2A 3B3D5A 3B3D5A 3B3D5A", "4F5179 3F4162 3B3D5A 0F101D 0F101D 3B3D5A 3F4162 4F5179"};
    private static final String[] BODY_SIDE = {"4E527A 3A3E5A 3A3E5A 373953 323449 323449 202339 20212F", "3F4162 373953 373953 323449 323449 171B2A 323449 323449", "373953 323449 323449 323449 171B2A 252637 3A3E5A 3A3E5A", "2D3044 2A2B3E 2A2B3E 171B2A 252637 20212F 171B2A 0F111C", "252637 171B2A 171B2A 20212F 20212F 121423 121423 171B2A", "171B2A 121423 121423 0F111C 171B2A 121423 121423 121423", "121423 0F111C 0F111C 0F111C 0F111C 0F111C 0F111C 121423", "0F111C 0F111C 0F111C 0F111C 0F111C 0F111C 0F111C 0F111C"};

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

        // The face stands out a little, and so do the plates on top.
        worm(head, HEAD_TOP, HEAD_SIDE);
        for (int column = 0; column < 8; column++) for (int row = 0; row < 8; row++) head.put(column - 4, 3 - row, 4, pixel(HEAD_FACE, row, column));
        head.done();
        worm(part, BODY_TOP, BODY_SIDE);
        for (int column = 0; column < 8; column++) for (int row = 0; row < 8; row++) {
            int dark = bright(pixel(BODY_SIDE, row, 7), 0.8f);
            part.put(column - 4, 3 - row, 4, dark).put(column - 4, 3 - row, -5, dark);
        }
        part.done();
    }

    private static int pixel(String[] picture, int row, int column) {
        return 0xFF000000 | Integer.parseInt(picture[row].substring(column * 7, column * 7 + 6), 16);
    }

    private static void worm(Voxels model, String[] top, String[] side) {
        model.box(-4, -4, -4, 3, 3, 3, (px, py, pz) -> px == -4 || px == 3 ? pixel(side, 3 - py, 3 - pz) : py == 3 ? pixel(top, pz + 4, px + 4) : pixel(side, 7, 4));
        for (int row = 0; row < 8; row++) for (int column = 0; column < 8; column++) {
            int argb = pixel(top, row, column);
            if ((argb & 255) > 0x48) model.put(column - 4, 4, row - 4, argb);
        }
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
        for (int i = 0; i < PASSES.length; i++) rumble += (1.3f - way[i] * 0.16f) * smooth(t, PASSES[i], PASSES[i] + 0.2f) * (1 - smooth(t, PASSES[i] + 1.3f, PASSES[i] + 1.6f));
        // The camera goes after it.
        float level = way[0];
        for (int i = 1; i < way.length; i++) level = mix(level, way[i], i < PASSES.length ? smooth(t, PASSES[i] - 0.3f, PASSES[i] + 0.35f) : smooth(t, THROW - 0.2f, CATCH - 0.1f));
        eye = mix(mix(36, axisY(0) + 18 * level, 0.55f), 20.5f, close);
        float shown = open(stage, t, mix(-0.16f, 0.16f, smooth(t, 0, END)), mix(0.1f, 0.42f, close), mix(100 - 6 * level, 92, close), eye, 0.003f * rumble + 0.016f * kick(t, CATCH, 6) + 0.01f * kick(t, PULL, 5) + 0.008f * roaring);
        shadow(stage, 50, shown);
        mountain(stage, t, shown, close);
        motes(stage, stage.light, t, 70, 0.05f, 0.28f, alpha(PURPLE, 0.6f * shown));

        for (int i = 0; i < PASSES.length; i++) pass(stage, t, i);
        if (t > CATCH - 0.6f) {
            stage.glow(stage.lightBehind, 0, 24, 10, 46 * close + 0.01f, alpha(0xFF7A2FD0, 0.45f * close * shown));
            for (int i = PARTS - 1; i >= 0; i--) {
                caught(i, t);
                if (Math.abs(x) < 50) piece(stage, i == 0 ? head : part, SIZE * (i == 0 ? 1 + 0.08f * roaring : 1), 1.4f);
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
    private void piece(Stage stage, Voxels model, float size, float shade) {
        stage.place(x, y, z, yaw, pitch, 0, size);
        show(stage, model, 0.25f, i -> {
            boolean red = (colour >> 16 & 255) > 3 * (colour >> 8 & 255);
            colour = bright(colour, shade);
            if (red) glow = 0.9f;
        });
        stage.still();
    }

    /** Through a tunnel from one side to the other. The next time it comes from the side where it went in. */
    private void pass(Stage stage, float t, int number) {
        float since = t - PASSES[number];
        if (since < 0 || since > 2.8f) return;
        int to = number % 2 == 0 ? first : -first;
        int tunnel = way[number];
        for (int side = -1; side <= 1; side += 2) {
            float at = side < 0 ? 0.15f : 1.2f;
            rubble(stage, side * to * 37, axisY(tunnel), axisZ(tunnel) + 6, since - at, 1.3f, 34, 22, 14, 0.9f, i -> bright(0xFF5A5070, 0.7f + 0.6f * hash(i, 1, 1)), 0.1f, number * 2 + side);
        }
        float front = since * SPEED - 52;
        if (front < 60) stage.glow(stage.light, to * front, axisY(tunnel), axisZ(tunnel) + 3, 15, alpha(PURPLE, 0.35f * (1 - smooth(front, 36, 48)) * smooth(front, -48, -36)));
        for (int i = PARTS - 1; i >= 0; i--) {
            along(tunnel, to, front - i * GAP, i, t);
            if (Math.abs(x) < 50) piece(stage, i == 0 ? head : part, SIZE, 1.8f - 0.08f * tunnel);
        }
    }

    private static float wave(int piece, float t) {
        return sin(Math.TAU * (t / WAVE_SECONDS - piece / WAVE_PARTS));
    }

    /** Puts a piece in a tunnel. */
    private void along(int tunnel, int to, float far, int piece, float t) {
        x = to * far;
        y = axisY(tunnel);
        z = axisZ(tunnel) + 1 + 3.4f * wave(piece, t);
        yaw = to * (float) Math.PI / 2;
        pitch = 0;
    }

    /** The last time: it runs into the lasso, is pulled out of its tunnel, and hangs in front of you. */
    private void caught(int i, float t) {
        int to = PASSES.length % 2 == 0 ? first : -first;
        float after = t - CATCH;
        // The pieces behind run into the ones in front.
        float jam = 1 - 0.3f * smooth(after, 0, 0.12f) * (1 - 0.6f * smooth(after, 0.12f, 0.5f));
        along(way[PASSES.length], to, (after < 0 ? after * SPEED : 5 * sin(after * 9) * (float) Math.exp(-after * 5)) - i * GAP * jam, i, t);
        if (after < 0) return;
        float wild = smooth(after, 0, 0.1f) * (1 - 0.8f * smooth(t, TITLE, TITLE + 1)) * Math.max(0.15f, 1 - i * 0.09f);
        y += wild * 1.6f * sin(t * 23 - i * 0.7);
        float out = smooth(t, PULL + i * 0.022f, PULL + 0.75f + i * 0.022f);
        float leave = slow(t, OUT + i * 0.012f, OUT + 0.7f + i * 0.012f);
        // In front of you it slithers on, with its body behind it. You see it from above, or the wave would not show.
        float back = i * GAP;
        float side = 5.2f * wave(i, t) + wild * sin(t * 17 - i * 0.6);
        x = mix(x, to * (15 - back * sin(ASIDE)) + side * cos(ASIDE), out);
        y = mix(y, 37 - 75 * leave, out) + 7 * sin(out * Math.PI);
        z = mix(z, 42 - back * cos(ASIDE) - to * side * sin(ASIDE), out);
        yaw = mix(yaw, to * ASIDE, out);
        pitch = (i == 0 ? 0.05f * sin(t * 2.3) : 0) * out + 0.4f * leave;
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
        float wide = mix(mix(8, 9.5f, fly), 7.2f, tight);
        // The loop lies flat above you, then stands around its neck.
        float ux = 1 - fly;
        float uy = fly;
        float u = (float) Math.sqrt(ux * ux + uy * uy);
        float vy = 0.35f * (1 - fly) + 0.12f * sin(spin) * (1 - fly);
        float vx = out * cos(ASIDE);
        float vz = 1 - out + out * -(PASSES.length % 2 == 0 ? first : -first) * sin(ASIDE);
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
            cues.add(cue(PASSES[i] + 0.15, SoundEvents.GRAVEL_BREAK, near, 0.5));
            cues.add(cue(PASSES[i] + 0.5, SoundEvents.SILVERFISH_AMBIENT, near, 0.5));
            cues.add(cue(PASSES[i] + 1.2, SoundEvents.GRAVEL_BREAK, near, 0.6));
        }
        return cues;
    }
}
