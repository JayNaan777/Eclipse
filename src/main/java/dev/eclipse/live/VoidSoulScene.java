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

/** The Wormhole Core unlocks piece by piece. Out of the tunnel behind it comes a shy light, and that becomes a soul with stars in it. */
final class VoidSoulScene extends WormholeFilm {
    /** Somebody looks out between the bars. */
    private static final float PEEK = 1.0f;
    private static final float OPEN = 2.4f;
    private static final float COME = 3.1f;
    private static final float FORM = 5.2f;
    private static final float TITLE = 6.7f;
    private static final float OUT = 10.1f;
    private static final float SHUT = 11.3f;
    private static final float END = 12.6f;
    private static final float HIGH = 24;
    private static final int STAR = 0xFFF4FAFF;
    private static final int EYE = 0xFF9CF6FF;

    private final Voxels body = new Voxels();
    private final Voxels head = new Voxels();
    private final Voxels hand = new Voxels();
    private final float[] at = new float[3];

    VoidSoulScene() {
        for (int y = -17; y <= 5; y++) {
            // Shoulders, and a robe that gets wider and ends in rags.
            float wide = y > 2 ? 7.2f - (y - 2) * 1.1f : 6.6f + (2 - y) * 0.16f;
            for (int x = -11; x <= 11; x++) for (int z = -9; z <= 9; z++) {
                float far = (float) Math.sqrt(x * x + z * z * 1.7f);
                if (far > wide || far < wide - 1.6f) continue;
                float rag = -9 - 8 * noise((float) Math.atan2(z, x) * 2.2f + 20, 3, 7);
                if (y < rag) continue;
                float low = clamp((-y - 2) / 15f);
                int cloth = bright(blend(0xFF1C1140, 0xFF4B35B8, low), 0.8f + 0.35f * hash(x, y, z));
                body.put(x, y, z, hash(x, y, z + 50) < 0.055f ? STAR : cloth);
            }
        }
        body.done();
        head.ball(0, 0, 0, 7, 7.4f, 6.4f, (x, y, z) -> hash(x, y, z + 51) < 0.03f ? STAR : bright(0xFF24164F, 0.8f + 0.35f * hash(x, y, z)));
        // The tip of the hood falls back.
        head.bar(0, 6, -2, 0, 10, -5, 2.6f, 1.4f, Voxels.plain(0xFF2E1D62)).bar(0, 10, -5, 0, 9, -9, 1.4f, 0.6f, Voxels.plain(0xFF4B35B8));
        for (int x = -7; x <= 7; x++) for (int y = -8; y <= 7; y++) {
            float far = x * x / 25f + (y + 1) * (y + 1) / 27f;
            if (far < 1) {
                for (int z = 1; z <= 7; z++) head.take(x, y, z);
                head.put(x, y, 1, 0xFF030108);
            } else if (far < 1.75f) {
                // A bright seam around the face.
                for (int z = 7; z >= 0; z--) if (head.has(x, y, z)) {
                    head.put(x, y, z, 0xFF7C63F0);
                    break;
                }
            }
        }
        head.done();
        hand.ball(0, 0, 0, 1.9f, 1.6f, 1.9f, (x, y, z) -> bright(0xFF6E57E0, 0.85f + 0.3f * hash(x, y, z))).done();
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float tunnel = pop(t, OPEN + 0.1f, OPEN + 0.9f) * (1 - slow(t, OUT + 0.4f, SHUT));
        float near = smooth(t, FORM, TITLE);
        float shown = open(stage, t, 0.16f * sin(t * 0.45 - 0.6), 0.06f + 0.05f * near, 92 - 12 * smooth(t, 0.4f, PEEK + 0.9f) + 14 * smooth(t, OPEN, OPEN + 0.6f) - 10 * near, mix(HIGH, 20.5f, near), 0.012f * kick(t, OPEN, 4) + 0.008f * kick(t, SHUT, 6));
        stage.glow(stage.lightBehind, 0, HIGH, -60, 100, alpha(0xFF3420A0, 0.4f * shown));
        stars(stage, t, shown);
        tunnel(stage, t, tunnel);
        core(stage, t, shown);
        light(stage, t);
        soul(stage, t);
        burst(stage, 0, HIGH, 0, t - OPEN, 1, 130, 110, 4, 0.7f, 0xFFFFFFFF, PINK, 7);
        burst(stage, 0, HIGH, 2, t - FORM, 1.2f, 160, 90, 3, 0.7f, 0xFFFFFFFF, CYAN, 8);
        burst(stage, 0, HIGH, 0, t - SHUT - 0.55f, 0.8f, 110, 90, 0, 0.6f, 0xFFFFFFFF, VIOLET, 9);
        roar(stage, 0, HIGH, 0, t, FORM, FORM + 0.2f, 55, 0xFFB8F4FF);
        stage.flash(alpha(0xFFE8E0FF, 0.35f * kick(t, OPEN, 6) + 0.4f * kick(t, FORM, 6) + 0.35f * kick(t, SHUT, 8)));
        title(stage, label, "SOUL OF THE VOID", t, TITLE, OUT, 0xFFF2FDFF, 0xFF6C5CF0, Leave.PULL);
    }

    private static void stars(Stage stage, float t, float shown) {
        for (int i = 0; i < 170; i++) {
            float px = (hash(i, 1, 95) - 0.5f) * 230;
            float py = HIGH + (hash(i, 2, 95) - 0.5f) * 130;
            float beat = 0.5f + 0.5f * sin(t * (1 + 2 * hash(i, 4, 95)) + i);
            stage.spark(stage.lightBehind, px, py, -40 - 50 * hash(i, 3, 95), 0.25f + 0.35f * hash(i, 5, 95), 0.78f, alpha(blend(STAR, i % 3 == 0 ? PINK : CYAN, 0.5f), (0.2f + 0.7f * beat) * shown));
        }
    }

    /** Rings one behind the other, that come towards you and wind like a snake. */
    private static void tunnel(Stage stage, float t, float open) {
        if (open <= 0.01f) return;
        int count = 22;
        // Less bright once the soul stands in front of it.
        float dim = 1 - 0.55f * smooth(t, FORM + 0.5f, FORM + 1.3f);
        for (int i = 0; i < count; i++) {
            float way = (i / (float) count + t * 0.16f) % 1;
            float back = 210 * (1 - way);
            float share = Math.min(1, way * 3) * clamp((1 - way) * 6);
            stage.place(bendX(back, t), HIGH + bendY(back, t), -10 - back, 0, (float) Math.PI / 2, 0, open);
            stage.wave(stage.lightBehind, 0, 25 + 3 * sin(way * 20 + t), 2.4f, alpha(blend(CYAN, blend(VIOLET, PINK, 0.5f + 0.5f * sin(way * 9)), way), 0.6f * share * dim));
        }
        stage.still();
        // Threads of light along its wall.
        for (int thread = 0; thread < 9; thread++) {
            float before = 0;
            for (int i = 0; i <= 14; i++) {
                float back = 210 * i / 14f;
                float angle = (float) Math.TAU * thread / 9 + back * 0.02f + t * 0.9f;
                float px = bendX(back, t) + cos(angle) * 25 * open;
                float py = HIGH + bendY(back, t) + sin(angle) * 25 * open;
                if (i > 0) {
                    float last = 210 * (i - 1) / 14f;
                    float was = (float) Math.TAU * thread / 9 + last * 0.02f + t * 0.9f;
                    float strong = (0.16f + 0.5f * clamp(1 - Math.abs((t * 1.3f + thread * 0.37f) % 1.6f - 1 + back / 210) * 5)) * open;
                    stage.line(stage.lightBehind, bendX(last, t) + cos(was) * 25 * open, HIGH + bendY(last, t) + sin(was) * 25 * open, -10 - last, px, py, -10 - back, 0.5f, 0.5f, alpha(CYAN, before), alpha(CYAN, strong));
                    before = strong;
                }
            }
        }
        stage.glow(stage.lightBehind, bendX(210, t), HIGH + bendY(210, t), -200, 60 * open, alpha(0xFFD8F4FF, 0.8f * dim));
        stage.glow(stage.lightBehind, 0, HIGH, -30, 34 * open, alpha(VIOLET, 0.35f));
    }

    private static float bendX(float back, float t) {
        return back * back * 0.0011f * sin(t * 0.7);
    }

    private static float bendY(float back, float t) {
        return back * back * 0.0007f * cos(t * 0.9);
    }

    /** Eight corners that unlock, circle around the soul and close again. */
    private void core(Stage stage, float t, float shown) {
        float up = pop(t, 0.15f, 0.8f) * (1 - slow(t, SHUT + 0.2f, SHUT + 0.6f));
        if (up <= 0) return;
        float unlock = quick(t, OPEN - 0.45f, OPEN - 0.3f) * (1 - smooth(t, SHUT - 0.05f, SHUT));
        float apart = pop(t, OPEN, OPEN + 0.8f) * (1 - slow(t, OUT + 0.5f, SHUT));
        float shiver = 0.4f * smooth(t, PEEK + 0.9f, OPEN) * (t < OPEN ? 1 : 0);
        float py = HIGH + sin(t * 1.8) * 0.7f * (1 - apart);
        float turn = 0.5f * sin(t * 0.8) * (1 - apart) + apart * (t - OPEN) * 0.45f;
        float size = up * 1.15f;
        if (t < OPEN || t > SHUT - 0.1f) {
            stage.glow(stage.lightBehind, 0, py, -8, 27 * up, alpha(VIOLET, 0.5f + 0.5f * kick(t, SHUT, 3)));
            stage.rays(0, py, -10, 42 * up * smooth(t, PEEK + 0.9f, OPEN), t * 0.6f, alpha(PINK, 0.5f));
        }
        stage.place(sin(t * 61) * shiver, py + cos(t * 53) * shiver, -20 * apart, turn, 0.12f, 0, size);
        show(stage, frame, 0.12f, i -> {
            lit(0.5f * kick(t, OPEN - 0.45f, 5) + 0.6f * kick(t, SHUT, 5));
            int sx = side(frame.x[i], frame.y[i] + 2 * frame.z[i]);
            int sy = side(frame.y[i], frame.z[i] + 2 * frame.x[i]);
            int sz = side(frame.z[i], frame.x[i] + 2 * frame.y[i]);
            // First a gap with light in it, then far out, each corner turning on its own.
            float spin = apart * (t - OPEN) * 0.9f * sx * sy;
            float lx = x - sx * 6;
            float lz = z - sz * 6;
            float gap = 1.3f * unlock;
            x = sx * (6 + gap + 15 * apart) + lx * cos(spin) - lz * sin(spin);
            z = sz * (6 + gap + 9 * apart) + lx * sin(spin) + lz * cos(spin);
            y += sy * (gap + 10 * apart + apart * sin(t * 2 + sx + 2 * sz));
            colour = alpha(colour, shown);
            if (apart > 0 || unlock > 0) faces = Stage.ALL;
        });
        stage.still();
        if (t < OPEN || t > SHUT - 0.05f) peek(stage, t, py, up);
        if (unlock > 0 && apart < 0.3f) stage.glow(stage.light, 0, py, 10, 17 * up, alpha(0xFFF0D0FF, 0.7f * unlock));
    }

    /** Which half a cube belongs to. The middle ones are shared out. */
    private static int side(int at, int other) {
        return at != 0 ? Integer.signum(at) : (other & 1) == 0 ? 1 : -1;
    }

    /** Two eyes in the dark of the core, that look to one side, then the other, and blink. */
    private static void peek(Stage stage, float t, float py, float up) {
        float seen = smooth(t, PEEK, PEEK + 0.2f) * (1 - smooth(t, OPEN - 0.4f, OPEN - 0.2f));
        float look = along(t, PEEK + 0.3f, 0, PEEK + 0.45f, -1.6f, PEEK + 0.75f, -1.6f, PEEK + 0.9f, 1.6f);
        eyes(stage, look, py, 9.6f, seen * up * open(t, PEEK + 0.62f), 1.5f, seen);
        if (t < OPEN) stage.glow(stage.light, 0, py, 0, 12 * up * (1 - seen * 0.7f), alpha(PINK, 0.4f + 0.2f * sin(t * 5)));
    }

    /** Lower than 1 while the eyes are closed. */
    private static float open(float t, float... blinks) {
        float open = 1;
        for (float blink : blinks) open *= 1 - smooth(t, blink - 0.09f, blink) * (1 - smooth(t, blink + 0.03f, blink + 0.12f));
        return open;
    }

    private static void eyes(Stage stage, float cx, float cy, float cz, float high, float size, float seen) {
        if (seen <= 0.01f) return;
        for (int side = -1; side <= 1; side += 2) {
            float px = cx + side * size * 1.75f;
            stage.glow(stage.light, px, cy, cz, size * 3, alpha(EYE, 0.55f * seen * Math.min(1, high + 0.2f)));
            for (int row = -2; row <= 2; row++) stage.line(stage.light, px - size * 0.45f, cy + row * 0.42f * size * high, cz + 0.2f, px + size * 0.45f, cy + row * 0.42f * size * high, cz + 0.2f, 0.36f * size, 0.36f * size, alpha(0xFFFFFFFF, seen), alpha(EYE, seen));
        }
    }

    /** Where the light is: far away in the tunnel, out past you, around, and to the middle. */
    private void way(float t) {
        float share = clamp((t - COME) / (FORM - COME));
        float back = 200 * (1 - share) * (1 - share) * (1 - smooth(share, 0.45f, 0.75f));
        float wild = (float) Math.sin(Math.PI * Math.min(1, share * 1.02f));
        float angle = share * 13;
        at[0] = bendX(back, t) + cos(angle) * 24 * wild;
        at[1] = HIGH + bendY(back, t) + sin(angle * 0.8) * 13 * wild;
        at[2] = -back + 22 * sin(angle) * wild * smooth(share, 0.4f, 0.7f);
    }

    private void light(Stage stage, float t) {
        // At the end it goes home the same way it came: as a light.
        float home = smooth(t, OUT + 0.45f, OUT + 0.7f) * (1 - smooth(t, SHUT, SHUT + 0.15f));
        if (home > 0) {
            stage.glow(stage.light, 0, HIGH, 2, 13 * home, alpha(CYAN, 0.8f));
            stage.glow(stage.light, 0, HIGH, 2, 5 * home, 0xFFFFFFFF);
            pull(stage, 0, HIGH, 2, t, 90, 24, 0.7f, alpha(CYAN, home));
        }
        if (t < COME || t > FORM + 0.5f) return;
        for (int i = 60; i >= 0; i--) {
            float then = t - i * 0.012f;
            if (then < COME || then > FORM) continue;
            way(then);
            float left = 1 - i / 61f;
            stage.spark(at[2] < -14 ? stage.lightBehind : stage.light, at[0] + (hash(i, 1, 96) - 0.5f) * i * 0.05f, at[1] + (hash(i, 2, 96) - 0.5f) * i * 0.05f, at[2], 1.7f * left, then * 6 + i, alpha(blend(VIOLET, CYAN, left), 0.75f * left));
        }
        if (t > FORM) return;
        way(t);
        var mesh = at[2] < -14 ? stage.lightBehind : stage.light;
        stage.glow(mesh, at[0], at[1], at[2], 11, alpha(CYAN, 0.8f));
        stage.glow(mesh, at[0], at[1], at[2], 4.5f, 0xFFFFFFFF);
    }

    private void soul(Stage stage, float t) {
        if (t < FORM - 0.05f || t > OUT + 0.75f) return;
        float made = t - FORM;
        float gone = smooth(t, OUT + 0.1f, OUT + 0.75f);
        // It looks around, and then at you.
        float look = along(t, FORM + 1, 0, FORM + 1.3f, -0.55f, FORM + 1.8f, -0.55f, FORM + 2.2f, 0.5f, FORM + 2.7f, 0.5f, FORM + 3.1f, 0);
        float bow = 0.35f * smooth(t, OUT - 0.55f, OUT - 0.2f) * (1 - smooth(t, OUT, OUT + 0.25f));
        float tip = 0.16f * sin(t * 1.1) * smooth(t, FORM + 3, FORM + 3.5f);
        float py = HIGH - 3 + 1.4f * sin(t * 1.9);
        float sway = 0.12f * sin(t * 1.3);
        stage.glow(stage.lightBehind, 0, py, -8, 42 * pop(t, FORM, FORM + 0.6f) * (1 - gone), alpha(0xFF6C5CF0, 0.7f));
        stage.rays(0, py + 4, -14, 60 * smooth(t, FORM + 0.4f, TITLE) * (1 - gone), t * 0.12f, alpha(CYAN, 0.25f));

        stage.place(0, py, 0, sway + look * 0.35f, 0.05f, 0.05f * sin(t * 1.3 + 1), 1.2f);
        show(stage, body, 0.3f, i -> {
            float low = clamp((4 - y) / 20);
            float wave = low * low * 5;
            x += wave * sin(t * 2.6 + y * 0.32);
            z += wave * 0.7f * cos(t * 2.1 + y * 0.28) - low * 2;
            star(t, i);
            colour = alpha(blend(colour, CYAN, 0.55f * low * low), 1 - 0.5f * low * low);
            gather(made, gone, i, 1 - low);
        });
        float[] neck = stage.world(0, 11, 0.5f);
        stage.place(neck[0], neck[1], neck[2], sway + look, 0.04f + bow, tip, 1.2f);
        show(stage, head, 0.28f, i -> {
            star(t, i);
            gather(made, gone, i, 1);
        });
        float awake = smooth(made, 0.75f, 0.95f) * (1 - gone);
        eyes(stage, 0, -0.8f, 2.6f, open(t, FORM + 1.55f, FORM + 2.9f, FORM + 3.15f, OUT - 0.35f), 1.55f, awake);
        stage.still();

        // It holds a small star between its hands.
        float held = pop(t, FORM + 0.9f, FORM + 1.4f) * (1 - gone);
        float beat = kick((t * 0.9f) % 1, 0, 4);
        float sy = py - 2 + 0.5f * sin(t * 2.4);
        for (int side = -1; side <= 1; side += 2) {
            stage.place(side * (5.2f + 0.5f * sin(t * 2)), sy - 1.4f, 11.5f, 0, 0, side * 0.3f, held);
            show(stage, hand, 0.45f);
        }
        stage.still();
        stage.glow(stage.light, 0, sy, 12, (9 + 5 * beat) * held, alpha(CYAN, 0.6f));
        for (int point = 0; point < 4; point++) {
            float angle = (float) Math.PI / 4 * point + t * 0.6f;
            float long1 = (point % 2 == 0 ? 5.2f : 2.8f) * (1 + 0.3f * beat) * held;
            stage.line(stage.light, 0, sy, 12.5f, cos(angle) * long1, sy + sin(angle) * long1, 12.5f, 0.6f, 0.05f, 0xFFFFFFFF, alpha(CYAN, 0));
            stage.line(stage.light, 0, sy, 12.5f, -cos(angle) * long1, sy - sin(angle) * long1, 12.5f, 0.6f, 0.05f, 0xFFFFFFFF, alpha(CYAN, 0));
        }
        // Small stars rise out of it.
        for (int i = 0; i < 40; i++) {
            float way = (hash(i, 1, 97) + t * (0.25f + 0.2f * hash(i, 2, 97))) % 1;
            float angle = (float) Math.TAU * hash(i, 3, 97) + way * 2;
            float far = 9 + 9 * hash(i, 4, 97);
            stage.spark(stage.light, cos(angle) * far, py - 20 + 44 * way, sin(angle) * far, 0.5f, 0.78f, alpha(i % 3 == 0 ? PINK : CYAN, 4 * way * (1 - way) * (1 - gone) * smooth(made, 0.4f, 1)));
        }
    }

    private void star(float t, int i) {
        if (colour != STAR) return;
        glow = 1;
        colour = blend(0xFF6A7CFF, 0xFFFFFFFF, 0.5f + 0.5f * sin(t * (2 + 3 * hash(i, 1, 98)) + i));
    }

    /** A cube comes flying to its place, from below to above, and leaves as light into the middle. */
    private void gather(float made, float gone, int i, float high) {
        float here = quick(made, 0.35f * high + 0.25f * hash(i, 2, 98), 0.55f + 0.35f * high + 0.25f * hash(i, 2, 98));
        if (here <= 0) {
            half = 0;
            return;
        }
        float away = clamp(gone * 1.6f - 0.6f * hash(i, 3, 98));
        if (here >= 1 && away <= 0) return;
        float off = 1 - here;
        float angle = (float) Math.TAU * hash(i, 4, 98) + off * 5;
        x += cos(angle) * 18 * off;
        z += sin(angle) * 18 * off;
        y -= 12 * off;
        x *= 1 - away;
        y *= 1 - away;
        z *= 1 - away;
        float bright = Math.max(off, away);
        colour = blend(colour, 0xFFC8F8FF, bright);
        glow = Math.max(glow, bright);
        half *= 1 - 0.75f * bright;
        faces = Stage.ALL;
    }

    @Override
    public List<Cue> cues() {
        return List.of(cue(0.2, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.6), cue(PEEK, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 0.7, 1.4), cue(PEEK + 0.6, SoundEvents.AMETHYST_BLOCK_HIT, 1, 1.4), cue(OPEN - 0.45, SoundEvents.IRON_TRAPDOOR_OPEN, 1, 1.3), cue(OPEN - 0.3, SoundEvents.VAULT_INSERT_ITEM, 1, 1),
            cue(OPEN, SoundEvents.VAULT_OPEN_SHUTTER, 1, 0.9), cue(OPEN, SoundEvents.END_PORTAL_FRAME_FILL, 1, 0.8), cue(OPEN + 0.15, SoundEvents.PORTAL_TRIGGER, 0.4, 1.7), cue(COME + 0.2, SoundEvents.SOUL_ESCAPE, 1, 1.3), cue(COME + 0.7, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 1, 1.2),
            cue(COME + 1.3, SoundEvents.ALLAY_ITEM_GIVEN, 1, 1.2), cue(FORM, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, 0.7, 1.4), cue(FORM + 0.3, SoundEvents.SOUL_ESCAPE, 1, 0.8), cue(FORM + 0.9, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.2), cue(TITLE, SoundEvents.BEACON_ACTIVATE, 0.8, 1.5),
            cue(TITLE + 0.3, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.8), cue(TITLE + 0.6, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1), cue(TITLE + 0.9, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.3), cue(TITLE + 2, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 0.8, 0.9),
            cue(OUT, SoundEvents.SOUL_ESCAPE, 1, 1), cue(OUT + 0.4, SoundEvents.ALLAY_ITEM_TAKEN, 1, 0.9), cue(SHUT - 0.1, SoundEvents.VAULT_CLOSE_SHUTTER, 1, 1), cue(SHUT, SoundEvents.IRON_TRAPDOOR_CLOSE, 1, 1.2), cue(SHUT + 0.5, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.6));
    }
}
