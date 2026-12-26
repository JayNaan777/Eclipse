package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.clamp;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.mix;
import static dev.eclipse.live.Stage.smooth;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.sounds.SoundEvents;

/** It rains gold, the coins become an egg, and somebody small lives in it. */
final class GoldenEggScene extends Film {
    private static final float FILL = 0.8f;
    private static final float FULL = 3.2f;
    private static final float[] KNOCKS = {3.7f, 4.15f, 4.5f};
    private static final float HATCH = 4.8f;
    private static final float TITLE = 5.5f;
    private static final float DUCK = 8.5f;
    private static final float OUT = 9.1f;
    private static final float END = 11.2f;
    private static final float MIDDLE = 19;
    private static final int TALL = 31;
    private static final int COINS = 150;
    private static final int GOLD = 0xFFF2B52C;
    private static final int EYE = 0xFF38F0B0;

    private final Voxels egg = new Voxels();
    private final Voxels coin = new Voxels();
    private final Voxels baby = new Voxels();

    GoldenEggScene() {
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) for (int y = -15; y <= 16; y++) {
            // Narrower at the top.
            float wide = 11.6f * (y > 0 ? 1 - 0.012f * y : 1);
            float high = y > 0 ? 16.4f : 14.6f;
            float far = (x * x + z * z) / (wide * wide) + y * y / (high * high);
            if (far > 1 || far < 0.66f) continue;
            float angle = (float) Math.atan2(z, x);
            // Bands that go around it in a zigzag.
            int band = Math.floorMod(Math.round(y + 2.2f * (float) Math.asin(sin(angle * 6))), 9);
            egg.put(x, y, z, far < 0.8f ? 0xFFFFE9A0 : bright(band < 2 ? 0xFFA8640C : band == 5 ? 0xFFFFF3C0 : GOLD, 0.92f + 0.12f * hash(z, x, y)));
        }
        egg.done();
        coin.picture(1, java.util.Map.of('g', GOLD, 'd', 0xFFB87A14, 'l', 0xFFFFEFA0), ".ggg.", "gldlg", "gdgdg", "gldlg", ".ggg.").done();

        Voxels.Paint skin = (x, y, z) -> bright(0xFFFFDF80, 0.88f + 0.16f * hash(y, x, z));
        Voxels.Paint pale = (x, y, z) -> bright(0xFFFF9A2E, 0.86f + 0.18f * hash(x, y, z));
        baby.box(-3, -14, -3, 3, -5, 2, skin).box(-2, -14, 3, 2, -6, 3, pale).box(-5, -4, -4, 5, 4, 4, skin).box(-3, -4, 5, 3, -1, 8, skin).box(-2, -4, 8, 2, -4, 8, pale);
        baby.put(-2, -1, 8, 0xFF7A4A08).put(2, -1, 8, 0xFF7A4A08);
        for (int side = -1; side <= 1; side += 2) {
            baby.bar(side * 3, 5, -2, side * 5, 9, -5, 1, 0.6f, pale);
            for (int y = 0; y <= 2; y++) for (int x = 2; x <= 4; x++) baby.put(side * x, y, 5, x == 2 && y == 2 ? 0xFFFFFFFF : x == 4 ? 0xFF1C7A5C : EYE);
            for (int i = 0; i < 4; i++) baby.bar(side * 6, 1 - i, -2, side * (10 - i), 3 - i * 1.6f, -4, 0.6f, 0.5f, i % 2 == 0 ? pale : skin);
        }
        for (int z = -4; z <= 2; z += 2) baby.box(0, 5, z, 0, 6, z, pale);
        baby.done();
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float shake = 0.01f * kick(t, HATCH, 6);
        for (float knock : KNOCKS) shake += 0.006f * kick(t, knock, 9);
        float shown = open(stage, t, mix(-0.35f, 0.3f, smooth(t, 0, END)), 0.14f, mix(94, 88, smooth(t, FULL, TITLE)), mix(20, 23, smooth(t, FULL, TITLE)), shake);
        shadow(stage, 44, shown);
        motes(stage, stage.light, t, 80, 0.05f, 0.26f, alpha(0xFFFFE08A, 0.7f * shown));
        treasure(stage, t, shown);
        rain(stage, t);
        float open = pop(t, HATCH, HATCH + 0.35f) * (1 - smooth(t, DUCK + 0.15f, DUCK + 0.45f));
        float lit = smooth(t, HATCH, HATCH + 0.4f) * (1 - smooth(t, DUCK, OUT));
        stage.glow(stage.lightBehind, 0, MIDDLE + 6, -10, 46, alpha(0xFFE09A20, (0.3f + 0.35f * lit) * shown));
        stage.rays(0, MIDDLE + 12, -12, 66 * lit, t * 0.12f, alpha(0xFFFFE08A, 0.24f));
        egg(stage, t, open);
        baby(stage, t);
        shock(stage, t, FULL, 0.8f, 70, 10, 0xFFFFE08A);
        burst(stage, 0, MIDDLE + 4, 6, t - HATCH, 1, 110, 100, 18, 0.7f, 0xFFFFFFFF, 0xFFE09A18, 2);
        rubble(stage, 0, MIDDLE + 5, 0, t - HATCH, 2, 50, 34, 26, 0.9f, i -> bright(GOLD, 0.7f + 0.5f * hash(i, 1, 1)), 0.2f, 4);
        burst(stage, 0, MIDDLE, 0, t - OUT, 1, 100, 90, 14, 0.7f, 0xFFFFFFFF, 0xFFE09A18, 5);
        stage.flash(alpha(0xFFFFF0C0, 0.35f * kick(t, FULL, 7) + 0.45f * kick(t, HATCH, 8) + 0.25f * kick(t, OUT, 8)));
        title(stage, label, "GOLDEN EGG", t, TITLE, OUT, 0xFFFFFBE0, 0xFFE8A018, Leave.FALL);
    }

    private static int gold(int i) {
        return bright(blend(0xFFD8941C, 0xFFFFD24A, hash(i, 1, 31)), 0.7f + 0.4f * hash(i, 2, 31));
    }

    /** A flat heap of gold with some gems in it. */
    private void treasure(Stage stage, float t, float shown) {
        float grown = smooth(t, 0.4f, FULL);
        ground(stage, 40, 2, 0.05f, far -> {
            int gx = Math.round(x);
            int gz = Math.round(z);
            float reach = 40 * (0.25f + 0.75f * grown) * (1 - 0.1f * hash(gx, 1, gz)) * quick(t, 0, 0.8f);
            float high = 5 * grown * (float) Math.exp(-far * far / 260f) + 1.2f * hash(gx, 2, gz) - 1;
            y = high;
            boolean gem = hash(gx, 3, gz) > 0.975f;
            colour = alpha(gem ? hash(gx, 4, gz) < 0.5f ? 0xFF38D890 : 0xFFE0405A : bright(gold(gx * 97 + gz), 0.72f), shown * clamp((reach - far) * 0.2f));
            // A gleam runs over it from time to time.
            float gleam = (float) Math.pow(Math.max(0, sin(t * 2.2 + hash(gx, 5, gz) * 40)), 30);
            glow = 0.05f + gleam;
            colour = blend(colour, alpha(0xFFFFFFFF, (colour >>> 24) / 255f), gleam * 0.7f);
        });
    }

    /** The height, from 0 to 1, up to which the egg is finished. */
    private static float level(float t) {
        return smooth(t, FILL + 0.35f, FULL);
    }

    /** Coins come down in a wide spiral and end where the egg grows. */
    private void rain(Stage stage, float t) {
        if (t > FULL + 0.4f) return;
        for (int i = 0; i < COINS; i++) {
            float land = FILL + 0.3f + (FULL - FILL - 0.3f) * i / COINS;
            float way = 1 - (land - t) / 1.1f;
            if (way <= 0 || way >= 1) continue;
            float left = 1 - way;
            float angle = (float) Math.TAU * hash(i, 1, 32) + left * 3.2f;
            float top = level(land) * TALL - 15;
            float wide = 11 * (float) Math.sqrt(Math.max(0.03f, 1 - top * top / 270));
            float far = wide * hash(i, 2, 32) * 0.4f + wide * 0.6f + 26 * left * left + 6 * left;
            float py = mix(MIDDLE + top, 74, left * left * 0.6f + left * 0.4f);
            stage.place(cos(angle) * far, py, sin(angle) * far, t * (5 + 6 * hash(i, 3, 32)) + i, t * 4 + i, 0, 0.62f);
            if (way < 0.98f) show(stage, coin, 0.35f + 0.5f * (float) Math.pow(Math.abs(sin(t * 6 + i)), 8));
        }
        stage.still();
    }

    private void egg(Stage stage, float t, float open) {
        if (t < FILL || t > OUT + 1.6f) return;
        float wobble = 0.05f * sin(t * 2) * smooth(t, FULL, FULL + 0.3f);
        for (int i = 0; i < KNOCKS.length; i++) wobble += (i % 2 == 0 ? 0.2f : -0.2f) * kick(t, KNOCKS[i], 5) * cos((t - KNOCKS[i]) * 22);
        wobble *= 1 - smooth(t, HATCH, HATCH + 0.3f);
        float roll = wobble;
        float edge = level(t) * (TALL + 2) - 15;
        int knocks = 0;
        for (float knock : KNOCKS) if (t >= knock) knocks++;
        boolean knocked = knocks > 0;
        float cracked = knocks / 3f;
        float closed = smooth(t, DUCK + 0.4f, OUT);
        float since = t - OUT;
        float gleam = (t * 26) % 80 - 40;
        stage.place(0, 4.2f, 0, 0, 0, 0, 1);
        show(stage, egg, 0.08f, i -> {
            float mx = egg.x[i];
            float my = egg.y[i];
            float mz = egg.z[i];
            if (my > edge) {
                half = 0;
                return;
            }
            float fresh = clamp(1 - (edge - my) / 3) * (1 - smooth(t, FULL, FULL + 0.2f));
            // The crack goes around in a zigzag.
            float angle = (float) Math.atan2(mz, mx);
            float line = 4 + 2.4f * (float) Math.asin(sin(angle * 7)) + 1.2f * sin(angle * 3 + 1);
            boolean lid = my > line;
            float near = Math.abs(my - line);
            float front = clamp((cracked * 3.3f - Math.abs(angle - 1.57f)) * 4);
            if (knocked && near < 0.8f && front > 0 && closed < 1) {
                fresh = Math.max(fresh, front * (1 - closed));
            }
            y = my + 15;
            if (open > 0 || t > HATCH && t < DUCK + 0.5f) faces = Stage.ALL;
            if (lid && open > 0) {
                // It wears the lid as a hat.
                float tip = 0.22f * open * sin(t * 1.9);
                float ay = my - 4;
                x = mx * cos(tip) - ay * sin(tip);
                y = 19 + mx * sin(tip) + ay * cos(tip) + open * (17.5f + 0.9f * sin(t * 2.6));
            }
            float px = x;
            float py = y;
            x = px * cos(roll) - py * sin(roll);
            y = px * sin(roll) + py * cos(roll);
            float run = clamp(1 - Math.abs(mx + my - gleam) / 3) * smooth(t, FULL, FULL + 0.1f);
            glow = Math.max(0.08f, Math.max(fresh, run * 0.6f));
            colour = blend(blend(colour, 0xFFFFFFFF, run * 0.6f), 0xFFFFFBE0, fresh);
            if (since <= 0) return;
            // Back to gold: from top to bottom everything runs down the sides.
            float late = since - 0.75f * (1 - (my + 15) / TALL) - 0.12f * hash(i, 1, 33);
            if (late <= 0) return;
            faces = Stage.ALL;
            float out = 5 + 26 * hash(i, 2, 33);
            x += cos(angle) * out * late;
            z += sin(angle) * out * late;
            y = Math.max(-1, y + 8 * late * hash(i, 3, 33) - 70 * late * late);
            half *= 1 - smooth(late, 0.45f, 0.85f);
            glow = 0.25f;
        });
        stage.still();
        float light = Math.max(cracked * 0.35f * (1 - smooth(t, HATCH, HATCH + 0.5f)), 0.3f * open);
        stage.glow(stage.light, 0, MIDDLE + 5, 10, 17, alpha(0xFFFFE8A0, light));
    }

    private void baby(Stage stage, float t) {
        float up = pop(t, HATCH + 0.05f, HATCH + 0.55f) * (1 - slow(t, DUCK, DUCK + 0.4f));
        if (up <= 0.02f) return;
        // It looks left, right, and then at you.
        float look = 0.75f * smooth(t, 5.7f, 6) - 1.5f * smooth(t, 6.4f, 6.75f) + 0.75f * smooth(t, 7.2f, 7.5f);
        boolean blink = t % 1.7f > 1.58f;
        stage.place(0, 13 + 17 * up + 0.9f * sin(t * 2.6), 1, look, 0.12f * sin(t * 2.6) - 0.05f, 0.12f * sin(t * 1.7), 1.02f);
        show(stage, baby, 0.1f, i -> {
            boolean eye = colour == EYE || colour == 0xFF1C7A5C || colour == 0xFFFFFFFF;
            if (eye) glow = 0.9f;
            if (eye && blink) colour = baby.y[i] == 1 ? 0xFF7A4A08 : 0xFFFFDF80;
            // The lower part is still in the egg.
            if (baby.y[i] < -4 && 13 + 17 * up + baby.y[i] < 16) half = 0;
            // The ears flap a little.
            if (Math.abs(baby.x[i]) > 5) y += (Math.abs(baby.x[i]) - 5) * 0.25f * sin(t * 6);
        });
        stage.still();
        // A small hiccup of fire.
        float puff = t - 7.7f;
        if (puff > 0 && puff < 0.8f) for (int i = 0; i < 46; i++) {
            float age = puff - 0.25f * hash(i, 1, 34);
            if (age <= 0 || age > 0.5f) continue;
            float out = 9 + age * 34;
            stage.spark(stage.light, (hash(i, 2, 34) - 0.5f) * 22 * age, 13 + 17 * up - 2 + age * 14 * hash(i, 3, 34), out, 1.1f * (1 - age * 1.7f), i + t * 4, alpha(blend(0xFFFFF4B0, 0xFFFF7A18, age * 2), 0.8f));
        }
    }

    @Override
    public List<Cue> cues() {
        List<Cue> cues = new ArrayList<>(List.of(cue(FULL, SoundEvents.PLAYER_LEVELUP, 0.7, 0.8), cue(KNOCKS[0], SoundEvents.SNIFFER_EGG_CRACK, 1, 0.8), cue(KNOCKS[1], SoundEvents.SNIFFER_EGG_CRACK, 1, 0.95), cue(KNOCKS[2], SoundEvents.SNIFFER_EGG_CRACK, 1, 1.1),
            cue(HATCH, SoundEvents.SNIFFER_EGG_HATCH, 1, 1), cue(HATCH + 0.2, SoundEvents.ENDER_DRAGON_GROWL, 0.4, 1.9), cue(TITLE, SoundEvents.PLAYER_LEVELUP, 0.8, 1.2), cue(6.5, SoundEvents.PARROT_IMITATE_ENDER_DRAGON, 0.8, 1.6), cue(7.7, SoundEvents.BLAZE_SHOOT, 0.4, 1.7),
            cue(DUCK, SoundEvents.SNIFFER_EGG_PLOP, 1, 1.2), cue(OUT - 0.1, SoundEvents.SNIFFER_EGG_CRACK, 1, 0.6)));
        for (int i = 0; i < 9; i++) cues.add(cue(FILL + 0.3 + i * 0.25, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.35, 0.7 + i * 0.12));
        for (int i = 0; i < 5; i++) cues.add(cue(OUT + 0.15 + i * 0.15, SoundEvents.CHAIN_STEP, 0.7, 1.7 - i * 0.12));
        return cues;
    }
}
