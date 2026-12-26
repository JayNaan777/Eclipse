package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.clamp;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.mix;
import static dev.eclipse.live.Stage.noise;
import static dev.eclipse.live.Stage.smooth;

import java.util.List;
import net.minecraft.sounds.SoundEvents;

/** The end crystals bring a dragon back to life; it roars, and later comes apart in rays of light. */
final class EnderDragonScene extends Film {
    private static final float BEAMS = 1;
    private static final float FORM = 1.3f;
    private static final float ALIVE = 3.6f;
    private static final float ROAR = 4;
    private static final float TITLE = 5.3f;
    private static final float OUT = 8.6f;
    private static final float GONE = 10.7f;
    private static final float END = 11.8f;
    private static final float HIGH = 24;
    private static final int VIOLET = 0xFFD070FF;
    private static final int EYE = 0xFFF0A0FF;
    private static final float[][] PILLARS = {{-46, -22, 23}, {46, -22, 27}, {-29, -46, 38}, {29, -46, 34}};

    private final Voxels[] pillars = new Voxels[PILLARS.length];
    private final Voxels crystal = new Voxels();
    private final Voxels body = new Voxels();
    private final Voxels link = new Voxels();
    private final Voxels head = new Voxels();
    private final Voxels jaw = new Voxels();
    private final Voxels wing = new Voxels();

    EnderDragonScene() {
        for (int i = 0; i < pillars.length; i++) {
            pillars[i] = new Voxels().box(-4, 0, -4, 4, (int) PILLARS[i][2], 4, (x, y, z) -> bright(noise(x * 0.35f + 20, y * 0.35f, z * 0.35f + 20) > 0.6f ? 0xFF3C2A5C : 0xFF1A1228, 0.8f + 0.45f * hash(x, y, z))).done();
        }
        crystal.box(-1, -1, -1, 1, 1, 1, (x, y, z) -> 0xFFFFB0F4);
        for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) for (int z = -3; z <= 3; z++) {
            int edges = (Math.abs(x) == 3 ? 1 : 0) + (Math.abs(y) == 3 ? 1 : 0) + (Math.abs(z) == 3 ? 1 : 0);
            if (edges >= 2) crystal.put(x, y, z, 0xFFE6D8F0);
        }
        crystal.done();

        Voxels.Paint skin = (x, y, z) -> bright(hash(x, y, z) < 0.18f ? 0xFF544C66 : 0xFF2C2638, 0.75f + 0.5f * hash(z, x, y));
        Voxels.Paint spike = (x, y, z) -> bright(0xFF8C8996, 0.8f + 0.3f * hash(x, y, z));
        body.ball(0, 0, -3, 6.2f, 5.6f, 12, skin);
        for (int z = -12; z <= 6; z += 6) body.box(0, 6, z, 0, 8, z + 2, spike);
        for (int side = -1; side <= 1; side += 2) {
            body.bar(side * 5, -3, 5, side * 7, -9, 8, 1.6f, 1.2f, skin).bar(side * 7, -9, 8, side * 7, -11, 12, 1.2f, 1, skin);
            body.bar(side * 5, -3, -9, side * 9, -9, -7, 2.6f, 1.8f, skin).bar(side * 9, -9, -7, side * 9, -13, -3, 1.6f, 1.4f, skin);
        }
        body.done();
        link.box(-2, -2, -2, 2, 2, 2, skin).box(0, 3, -1, 0, 4, 0, spike).done();
        head.box(-4, -3, -4, 4, 4, 3, skin).box(-3, -1, 4, 3, 1, 10, skin).box(-3, 2, 8, -2, 2, 9, spike).box(2, 2, 8, 3, 2, 9, spike);
        for (int side = -1; side <= 1; side += 2) {
            head.bar(side * 3, 5, -2, side * 4, 9, -7, 1, 0.6f, spike);
            head.box(Math.min(side * 4, side * 2), 1, 4, Math.max(side * 4, side * 2), 2, 4, (x, y, z) -> EYE).put(side * 4, 1, 3, EYE).put(side * 4, 2, 3, EYE);
        }
        for (int z = 5; z <= 10; z += 2) head.put(-3, -2, z, 0xFFE8E4EC).put(3, -2, z, 0xFFE8E4EC);
        head.done();
        jaw.box(-3, -1, 0, 3, 0, 9, skin).done();
        // Three long bones with skin between them; the edge at the back is cut in arcs.
        for (int x = 0; x <= 33; x++) {
            float across = x / 33f;
            int front = Math.round(3 * sin(across * Math.PI) - across * 4);
            float arc = Math.abs(sin(across * Math.PI * 3));
            int back = Math.round(-15 + 7 * across - 3.5f * arc + (across > 0.92f ? 6 : 0));
            for (int z = back; z <= front; z++) {
                boolean bone = z >= front - 1 || Math.abs(x - 11 - (front - z) * 0.15f) < 0.6f || Math.abs(x - 22 - (front - z) * 0.3f) < 0.6f;
                wing.put(x, 0, z, bone ? bright(0xFF77708A, 0.8f + 0.3f * hash(x, 1, z)) : bright(blend(0xFF6A4A9A, 0xFF3A2A5C, noise(x * 0.3f, 3, z * 0.3f)), 0.85f + 0.3f * hash(x, 2, z)));
                if (z >= front - 1 && x < 24) wing.put(x, 1, z, bright(0xFF8A8498, 0.8f + 0.3f * hash(x, 3, z)));
            }
        }
        wing.done();
    }

    @Override
    public float length() {
        return END;
    }

    private static float height(float t) {
        return HIGH + 2.4f * sin(t * 3.4 + 0.6) + 5 * smooth(t, OUT, GONE);
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float roaring = smooth(t, ROAR, ROAR + 0.15f) * (1 - smooth(t, ROAR + 0.9f, ROAR + 1.2f));
        float dying = smooth(t, OUT, GONE - 0.2f) * (1 - smooth(t, GONE, GONE + 0.2f));
        float shown = open(stage, t, mix(-0.45f, 0.4f, smooth(t, 0, END)), 0.08f, mix(120, 112, smooth(t, ALIVE, TITLE)) + 10 * dying, 23, 0.012f * roaring + 0.004f * dying + 0.03f * kick(t, GONE, 4));
        shadow(stage, 60, shown);
        ground(stage, 58 * quick(t, 0, 0.7f), 4, 0, far -> {
            int gx = Math.round(x);
            int gz = Math.round(z);
            y = 1.4f * noise(gx * 0.07f, 3, gz * 0.07f) - 1.2f;
            colour = alpha(bright(0xFFD6D99C, 0.32f + 0.26f * hash(gx, 9, gz)), shown * clamp((58 - far) * 0.09f));
        });
        motes(stage, stage.light, t, 90, 0.06f, 0.3f, alpha(VIOLET, 0.55f * shown));
        float there = smooth(t, FORM, ALIVE) * (1 - smooth(t, GONE, GONE + 0.3f));
        stage.glow(stage.lightBehind, 0, height(t), -20, 58, alpha(0xFF9A3CE0, 0.62f * there));
        stage.rays(0, height(t), -20, 74 * smooth(t, ALIVE, TITLE) * (1 - smooth(t, OUT, OUT + 0.4f)), t * 0.1f, alpha(VIOLET, 0.16f));
        pillars(stage, t, shown);
        if (t > FORM && t < GONE + 0.1f) dragon(stage, t, roaring);
        rays(stage, t, dying);
        roar(stage, 0, height(t) + 13, 24, t, ROAR, ROAR + 0.9f, 60, 0xFFE8B0FF);
        breath(stage, t);
        burst(stage, 0, height(GONE), 0, t - GONE, 1.1f, 240, 190, 4, 1, 0xFFFFFFFF, 0xFFA030F0, 7);
        shock(stage, t, GONE, 1, 120, 18, 0xFFE8B0FF);
        stage.flash(alpha(0xFFF4DCFF, 0.8f * kick(t, GONE, 5) + 0.25f * kick(t, ALIVE, 7)));
        title(stage, label, "ENDER DRAGON", t, TITLE, OUT + 0.6f, 0xFFFBEAFF, 0xFF9A30E8, Leave.PULL);
    }

    private void pillars(Stage stage, float t, float shown) {
        float middle = height(t);
        for (int i = 0; i < pillars.length; i++) {
            float up = quick(t, 0.15f + i * 0.1f, 0.9f + i * 0.1f);
            float px = PILLARS[i][0];
            float pz = PILLARS[i][1];
            float top = PILLARS[i][2];
            stage.place(px, -top * (1 - up) - 1, pz, 0, 0, 0, 1);
            show(stage, pillars[i], 0, cube -> {
                colour = alpha(colour, shown);
                if (y < top * (1 - up) - 1) half = 0;
            });
            float cy = top * up + 6 + sin(t * 3 + i);
            float blown = ALIVE + 0.1f * i;
            burst(stage, px, top + 6, pz, t - blown, 0.8f, 60, 70, 10, 0.9f, 0xFFFFFFFF, 0xFFD040E0, i + 20);
            if (t > blown) continue;
            stage.place(px, cy, pz, t * 2 + i, 0.6f, 0, pop(t, 0.6f + i * 0.08f, 1 + i * 0.08f));
            show(stage, crystal, 0.5f, cube -> glow = colour == 0xFFFFB0F4 ? 1 : 0.35f);
            stage.still();
            stage.glow(stage.light, px, cy, pz, 11, alpha(0xFFE070F0, 0.45f));
            float reach = quick(t, BEAMS + i * 0.1f, BEAMS + 0.4f + i * 0.1f);
            if (reach > 0) {
                float beat = 0.8f + 0.2f * sin(t * 30 + i);
                stage.line(stage.light, px, cy, pz, px * (1 - reach), mix(cy, middle, reach), pz * (1 - reach), 1.7f * beat, 1.2f * beat, alpha(0xFFC040F0, 0.4f), alpha(0xFFC040F0, 0.4f));
                stage.line(stage.light, px, cy, pz, px * (1 - reach), mix(cy, middle, reach), pz * (1 - reach), 0.5f, 0.4f, 0xFFFFE0FF, 0xFFFFE0FF);
            }
        }
        stage.still();
        float heap = smooth(t, BEAMS + 0.3f, FORM + 1) * (1 - smooth(t, ALIVE - 0.6f, ALIVE));
        stage.glow(stage.light, 0, middle, 4, 15 * heap + 0.01f, alpha(0xFFF0B0FF, 0.6f * heap));
        if (heap > 0) pull(stage, 0, middle, 0, t, 110, 46, 0.6f, alpha(VIOLET, 0.8f * heap));
    }

    private void dragon(Stage stage, float t, float roaring) {
        // Nose up, so that you look at it from the front and below.
        stage.place(0, height(t), 0, 0.16f * sin(t * 0.8), -0.34f - 0.1f * roaring - 0.2f * smooth(t, OUT, OUT + 0.8f), 0.05f * sin(t * 1.1), 1.12f);
        float flap = 0.34f + 0.42f * sin(t * 3.4) + 0.2f * roaring;
        show(stage, body, 0.06f, i -> life(i, 1, t));
        for (int side = -1; side <= 1; side += 2) {
            float turn = side;
            show(stage, wing, 0.07f, i -> {
                // The outer half follows a little later and bends more.
                float along = wing.x[i];
                float first = flap;
                float second = flap - 0.25f + 0.5f * sin(t * 3.4 - 0.9);
                float inner = Math.min(along, 14);
                float outer = Math.max(0, along - 14);
                // The skin hangs down behind the bones, so that you can see it from the front.
                float hang = wing.y[i] + 0.8f * wing.z[i];
                x = turn * (4 + inner * cos(first) + outer * cos(second) - hang * sin(first));
                y = 4 + inner * sin(first) + outer * sin(second) + hang * cos(first);
                z = 0.6f * wing.z[i] + 2;
                faces = Stage.ALL;
                life(i, turn > 0 ? 2 : 3, t);
            });
        }
        for (int part = 0; part < 14; part++) {
            boolean tail = part >= 5;
            int number = tail ? part - 5 : part;
            float way = (number + 0.5f) * 3.7f;
            float bend = sin(t * 2.2 - number * 0.55);
            float px = tail ? bend * number * 0.9f : 0.6f * bend * number * 0.5f;
            float py = tail ? 1 + 0.5f * number + cos(t * 2 - number * 0.5) * number * 0.2f : 2 + number * 0.9f;
            float pz = tail ? -15 - way : 7 + way * 0.9f;
            float size = tail ? 1 - number * 0.085f : 1;
            int seed = 10 + part;
            show(stage, link, 0.06f, i -> {
                x = px + x * size;
                y = py + y * size;
                z = pz + z * size;
                half *= size;
                life(i, seed, t);
            });
        }
        float nod = 0.5f * sin(t * 2.2 - 2.7);
        show(stage, head, 0.08f, i -> {
            boolean eye = colour == EYE;
            down(6, 24, nod);
            if (eye) {
                glow = 1;
                colour = blend(VIOLET, 0xFFFFFFFF, 0.35f + 0.65f * roaring);
            }
            life(i, 4, t);
        });
        float open = 0.12f + 0.6f * roaring + 0.06f * sin(t * 2);
        show(stage, jaw, 0.08f, i -> {
            float deep = z;
            z = 4 + deep * cos(open);
            y = y - 2 - deep * sin(open);
            down(6, 24, nod);
            life(i, 5, t);
        });
        stage.still();
    }

    /** Turns a cube of the head down again, so that the dragon looks at you, and puts it on the neck. */
    private void down(float py, float pz, float nod) {
        float deep = z;
        z = pz + deep * 0.87f + y * 0.5f;
        y = py + y * 0.87f - deep * 0.5f;
        x += 1.2f * nod;
    }

    /** How a cube of the dragon comes flying in, and how it leaves again. */
    private void life(int i, int seed, float t) {
        float start = FORM + 1.6f * (0.5f * hash(i, 1, seed) + 0.5f * clamp((Math.abs(x) + Math.abs(z)) / 60));
        if (t < start + 0.6f) {
            float in = quick(t, start, start + 0.6f);
            float left = 1 - in;
            float angle = left * 3;
            float px = x + left * 40 * (hash(i, 2, seed) - 0.5f);
            float pz = z + left * 40 * (hash(i, 3, seed) - 0.5f);
            x = px * cos(angle) - pz * sin(angle);
            z = px * sin(angle) + pz * cos(angle);
            y += left * 30 * (hash(i, 4, seed) - 0.5f);
            half *= smooth(in, 0, 0.4f);
            glow = Math.max(glow, left);
            colour = blend(colour, 0xFFE8A0FF, left);
            faces = Stage.ALL;
        }
        float since = t - OUT - 0.5f - 1.6f * hash(i, 5, seed);
        if (t < OUT + 0.4f) return;
        faces = Stage.ALL;
        if (since <= 0) {
            float near = clamp(1 + since * 3);
            glow = Math.max(glow, near * 0.8f);
            colour = blend(colour, 0xFFF0C0FF, near * 0.8f);
            return;
        }
        x += since * (x * 0.8f + 16 * (hash(i, 6, seed) - 0.5f));
        z += since * 16 * (hash(i, 7, seed) - 0.5f);
        y += since * (12 + 18 * hash(i, 8, seed));
        glow = 1;
        colour = blend(0xFFF8E0FF, 0xFF9A30E0, clamp(since * 1.6f));
        half *= 0.8f * (1 - smooth(since, 0.2f, 0.9f));
    }

    /** Rays of light that break out of it, more and more of them. */
    private static void rays(Stage stage, float t, float dying) {
        if (dying <= 0) return;
        stage.place(0, height(t) + 3, 0, t * 0.5f, t * 0.35f, 0, 1);
        for (int i = 0; i < 34; i++) {
            float at = OUT + 0.2f + 1.6f * i / 34f;
            float grown = quick(t, at, at + 0.7f) * (1 - smooth(t, GONE, GONE + 0.2f));
            if (grown <= 0) continue;
            float a = (float) Math.TAU * hash(i, 1, 41);
            float up = 2 * hash(i, 2, 41) - 1;
            float flat = (float) Math.sqrt(1 - up * up);
            float far = (34 + 44 * hash(i, 3, 41)) * grown;
            float wide = (3 + 5 * hash(i, 4, 41)) * grown;
            float dx = cos(a) * flat;
            float dz = sin(a) * flat;
            stage.triangle(stage.light, 0, 0, 0, dx * far - dz * wide, up * far, dz * far + dx * wide, dx * far + dz * wide, up * far, dz * far - dx * wide, alpha(0xFFFFF4FF, 0.75f), alpha(0xFFB030FF, 0), alpha(0xFFB030FF, 0));
        }
        stage.still();
        stage.glow(stage.light, 0, height(t) + 3, 4, 12 + 24 * dying, alpha(0xFFF8D8FF, 0.75f * dying));
    }

    /** Violet breath, down from the mouth to the ground and there to all sides. */
    private static void breath(Stage stage, float t) {
        float from = ROAR + 0.1f;
        if (t < from || t > from + 2.6f) return;
        for (int i = 0; i < 260; i++) {
            float since = t - from - 0.85f * hash(i, 1, 42);
            float life = 0.9f + 0.7f * hash(i, 2, 42);
            if (since <= 0 || since > life) continue;
            float fall = Math.min(1, since / 0.45f);
            float after = Math.max(0, since - 0.45f);
            float angle = (float) Math.TAU * hash(i, 3, 42);
            float out = 2 + 5 * fall * hash(i, 4, 42) + after * 52 * (0.4f + 0.6f * hash(i, 4, 42));
            float share = since / life;
            stage.spark(i % 3 == 0 ? stage.light : stage.solid, cos(angle) * out, mix(height(t) + 11, 1.5f, fall) + after * 6 * hash(i, 5, 42), 30 + 6 * fall + sin(angle) * out * 0.7f, (0.7f + 1.5f * share) * (0.5f + 0.8f * hash(i, 6, 42)), angle + t * 2, alpha(blend(0xFFFFD0FF, 0xFFA020D8, clamp(share * 1.5f)), 0.75f * (1 - share)));
        }
    }

    @Override
    public List<Cue> cues() {
        return List.of(cue(0.2, SoundEvents.STONE_PLACE, 1, 0.5), cue(0.7, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 0.7), cue(BEAMS, SoundEvents.BEACON_ACTIVATE, 1, 0.6), cue(FORM + 0.4, SoundEvents.PORTAL_TRIGGER, 0.5, 0.8),
            cue(FORM + 1.5, SoundEvents.ENDER_DRAGON_FLAP, 1, 0.8), cue(ALIVE, SoundEvents.GENERIC_EXPLODE, 0.6, 1.2), cue(ALIVE + 0.1, SoundEvents.ENDER_DRAGON_FLAP, 1, 0.8), cue(ROAR, SoundEvents.ENDER_DRAGON_GROWL, 1, 1),
            cue(ROAR + 0.2, SoundEvents.ENDER_DRAGON_SHOOT, 0.7, 0.7), cue(TITLE + 0.2, SoundEvents.ENDER_DRAGON_FLAP, 1, 0.9), cue(TITLE + 2, SoundEvents.ENDER_DRAGON_FLAP, 1, 0.9), cue(OUT, SoundEvents.ENDER_DRAGON_HURT, 1, 0.7),
            cue(OUT + 0.8, SoundEvents.BEACON_POWER_SELECT, 1, 0.6), cue(GONE, SoundEvents.DRAGON_FIREBALL_EXPLODE, 1, 0.7), cue(GONE, SoundEvents.TOTEM_USE, 0.5, 0.7));
    }
}
