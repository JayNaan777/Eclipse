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

/** The slime king hops in with something in its belly, bursts, and lightning wakes the handle. */
final class NecronsHandleScene extends Film {
    private static final float[] LANDS = {1, 1.9f, 3.2f};
    private static final float BURST = 3.45f;
    private static final float TITLE = 5.7f;
    private static final float OUT = 9.1f;
    private static final float END = 11;
    private static final float HIGH = 21;
    private static final int GREEN = 0xFF5BE04A;
    private static final int VIOLET = 0xFFB36BFF;

    private final Voxels slime = new Voxels();
    private final Voxels handle = new Voxels();
    private final Voxels blade = new Voxels();

    NecronsHandleScene() {
        for (int x = -11; x <= 11; x++) {
            for (int y = 0; y <= 22; y++) {
                for (int z = -11; z <= 11; z++) {
                    if (Math.abs(x) == 11 || y == 0 || y == 22 || Math.abs(z) == 11) slime.put(x, y, z, bright(0x6E58C94A, 0.85f + 0.3f * noise(x * 0.3f + 20, y * 0.3f, z * 0.3f + 20)));
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) slime.box(side * 6 - 1, 12, 11, side * 6 + 2, 16, 11, (x, y, z) -> y == 16 ? 0xFF2F6E26 : 0xFF102A0C);
        slime.box(-3, 5, 11, 4, 7, 11, (x, y, z) -> 0xFF102A0C);
        // A crown, because it is a king.
        slime.box(-6, 23, -6, 6, 25, 6, (x, y, z) -> y == 24 && (x % 3 == 0 && Math.abs(z) == 6 || z % 3 == 0 && Math.abs(x) == 6) ? 0xFFE0304A : 0xFFFFC93C);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int y = 23; y <= 25; y++) slime.take(x, y, z);
        for (int spike = 0; spike < 8; spike++) {
            int sx = Math.round(6 * Math.clamp(1.42f * cos(spike * Math.PI / 4), -1, 1));
            int sz = Math.round(6 * Math.clamp(1.42f * sin(spike * Math.PI / 4), -1, 1));
            slime.box(sx, 26, sz, sx, 28, sz, (x, y, z) -> 0xFFFFE27A);
        }
        slime.done();

        Voxels.Paint gold = Voxels.plain(0xFFE0A93A);
        handle.ball(0, -15, 0, 3.2f, 3.2f, 3.2f, gold).ball(0, -15, 2, 1.6f, 1.6f, 1.8f, Voxels.plain(0xFFB36BFF));
        handle.bar(0, -12, 0, 0, 6, 0, 1.9f, 1.9f, (x, y, z) -> bright(Math.floorMod(y + x, 4) < 2 ? 0xFF2B2438 : 0xFF6A4AA0, 0.9f + 0.2f * hash(x, y, z)));
        for (int side = -1; side <= 1; side += 2) {
            handle.bar(0, 8, 0, side * 8, 10, 0, 2.3f, 1.8f, Voxels.plain(0xFF3A3346)).bar(side * 8, 10, 0, side * 12, 15, 0, 1.8f, 0.6f, gold);
        }
        handle.ball(0, 8.5f, 1, 3.2f, 3.2f, 2.8f, gold).ball(0, 8.5f, 2.6f, 2, 2, 1.8f, Voxels.plain(0xFFD48BFF));
        // The blade is broken off.
        for (int x = -2; x <= 2; x++) handle.box(x, 11, -1, x, 13 + Math.round(3 * hash(x, 3, 3)), 1, Voxels.plain(0xFF8E8AA0));
        handle.done();
        for (int y = 13; y <= 37; y++) {
            int wide = y > 33 ? 37 - y : 3;
            for (int x = -wide; x <= wide; x++) blade.put(x, y, 0, Math.abs(x) == wide ? 0xFFF3E6FF : x == 0 ? 0xFF7A3FE0 : 0xFFB98CFF);
        }
        blade.done();
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float shake = 0;
        for (float land : LANDS) shake += 0.012f * kick(t, land, 7);
        for (int i = 0; i < 3; i++) shake += 0.012f * kick(t, strike(i), 8);
        float near = smooth(t, BURST, TITLE - 0.5f);
        float shown = open(stage, t, mix(0.3f, -0.25f, smooth(t, 0, END)), mix(0.2f, 0.06f, near), mix(104, 90, near), mix(19, 23, near), shake + 0.02f * kick(t, OUT + 0.4f, 6));
        shadow(stage, 42, shown);
        motes(stage, stage.light, t, 50, 0.06f, 0.25f, alpha(blend(GREEN, VIOLET, near), 0.45f * shown));

        // What is left of it on the ground.
        float goo = quick(t, BURST, BURST + 0.5f);
        stage.wave(stage.solid, 0, 0.1f, 34 * goo + 0.01f, alpha(0xFF3F9E34, 0.75f * goo * (1 - smooth(t, OUT - 1, OUT)) * shown));
        for (int i = 0; i < 2; i++) splash(stage, t - LANDS[i], hopX(LANDS[i]), i);
        if (t < BURST) king(stage, t);
        rubble(stage, 0, 12, 0, t - BURST, 2.6f, 330, 46, 40, 1, i -> bright(alpha(GREEN, 0.75f), 0.7f + 0.5f * hash(i, 2, 2)), 0.3f, 6);
        burst(stage, 0, 13, 0, t - BURST, 1.1f, 150, 130, 14, 0.8f, 0xFFC8FFB0, 0xFF2F9E28, 7);
        stage.flash(alpha(0xFFC8FFB0, 0.35f * kick(t, BURST, 9)));

        handle(stage, t);
        title(stage, label, "NECRON'S HANDLE", t, TITLE, OUT + 0.35f, 0xFFF4E6FF, 0xFF7B3FE0, Leave.FLICKER);
    }

    private static float hopX(float t) {
        return t < LANDS[0] ? mix(-86, -34, clamp((t - 0.35f) / (LANDS[0] - 0.35f))) : mix(-34, 0, clamp((t - LANDS[0] - 0.2f) / (LANDS[1] - LANDS[0] - 0.2f)));
    }

    private static void splash(Stage stage, float since, float at, int seed) {
        rubble(stage, at, 1, 0, since, 1.1f, 40, 28, 18, 0.7f, i -> bright(alpha(GREEN, 0.75f), 0.7f + 0.5f * hash(i, 2, 2)), 0.3f, seed + 20);
        stage.place(at, 0, 0, 0, 0, 0, 1);
        shock(stage, since, 0, 0.6f, 36, 7, 0xFF7BE86A);
        stage.still();
    }

    private void king(Stage stage, float t) {
        float up = 0;
        float squash = 0;
        float from = 0.35f;
        float[] heights = {20, 22, 44};
        for (int i = 0; i < LANDS.length; i++) {
            float share = (t - from) / (LANDS[i] - from);
            if (share > 0 && share < 1) up = heights[i] * 4 * share * (1 - share);
            float since = t - LANDS[i];
            if (since > 0) squash += 0.34f * (float) Math.exp(-since * 7) * cos(since * 17) * (i == 2 ? 1.6f : 1);
            // It ducks before it jumps.
            if (i < 2) squash += 0.2f * smooth(t, LANDS[i], LANDS[i] + 0.16f) * (1 - smooth(t, LANDS[i] + 0.2f, LANDS[i] + 0.26f));
            from = LANDS[i] + 0.2f;
        }
        if (up > 0) squash -= 0.1f;
        // The last time it swells up.
        float swell = 1 + 0.35f * slow(t, LANDS[2] + 0.05f, BURST);
        float flat = (1 - squash) * swell;
        float wide = swell / (float) Math.sqrt(Math.max(0.3f, 1 - squash));
        stage.place(hopX(t), up, 0, 0.12f, 0, 0, 1);
        show(stage, slime, 0.25f, i -> {
            y = (y + 0.5f) * flat;
            x *= wide;
            z *= wide;
            half *= Math.max(1, Math.max(flat, wide));
        });
        stage.place(hopX(t), up + 10 * flat, 0, t * 1.2f, 0, 0.5f, 0.5f);
        show(stage, handle, 0.5f);
        stage.still();
    }

    /** When lightning hits it. */
    private static float strike(int i) {
        return BURST + 0.95f + i * 0.5f;
    }

    private void handle(Stage stage, float t) {
        if (t < BURST) return;
        float awake = smooth(t, strike(0), strike(2) + 0.2f);
        float gone = slow(t, OUT + 0.4f, OUT + 0.9f);
        float cy = mix(10, HIGH, quick(t, BURST, BURST + 0.8f)) + sin(t * 2) * 0.7f + 130 * gone;
        float hit = 0;
        for (int i = 0; i < 3; i++) hit += kick(t, strike(i), 6);
        float flare = clamp(hit);
        float last = kick(t, OUT + 0.4f, 6);
        stage.glow(stage.lightBehind, 0, HIGH, -10, 46, alpha(0xFF6A25D8, (0.5f * awake + 0.3f * hit) * (1 - gone)));
        stage.rays(0, HIGH, -10, 66 * awake * (1 - gone), t * 0.16f, alpha(VIOLET, 0.22f));
        stage.place(0, cy, 0, t * 1.1f, 0, 0.12f * sin(t * 0.9), mix(0.5f, 0.98f, pop(t, BURST, BURST + 0.6f)));
        show(stage, handle, 0.2f + 0.5f * flare, i -> {
            boolean gem = (colour & 255) > 230 && (colour >> 16 & 255) < 230;
            if (gem) {
                glow = 1;
                colour = blend(0xFF4A2A70, blend(VIOLET, 0xFFFFFFFF, 0.4f + 0.4f * sin(t * 5)), awake);
            }
            colour = blend(colour, 0xFFFFFFFF, 0.7f * flare);
        });
        // For a moment you see the sword it could become.
        float ghost = smooth(t, strike(2), strike(2) + 0.35f) * (1 - smooth(t, OUT - 0.5f, OUT + 0.2f));
        if (ghost > 0) {
            show(stage, blade, 1, i -> {
                float run = 0.5f + 0.5f * sin(blade.y[i] * 0.35f - t * 7);
                float there = clamp(ghost * 30 - (blade.y[i] - 13));
                colour = alpha(colour, there * (0.28f + 0.42f * run) * (hash(blade.y[i], (int) (t * 14), 6) < 0.06f ? 0.2f : 1));
            });
        }
        stage.still();
        for (int i = 0; i < 3; i++) {
            float since = t - strike(i);
            if (since > 0 && since < 0.28f) {
                bolt(stage, t, (i - 1) * 24, 92, -6, 0, cy + 12, 0, 6, 0.35f, VIOLET, i * 7);
                bolt(stage, t + 5, (i - 1) * 14, 92, -6, 0, cy + 12, 0, 9, 0.2f, VIOLET, i * 7 + 3);
            }
            stage.flash(alpha(0xFFD8C0FF, 0.3f * kick(t, strike(i), 10)));
            burst(stage, 0, cy, 3, since, 0.8f, 60, 90, 12, 0.6f, 0xFFFFFFFF, 0xFF7B3FE0, i + 40);
        }
        // Small sparks jump around it while it is awake.
        for (int i = 0; i < 3 && t > strike(2) && t < OUT + 0.4f; i++) {
            int frame = (int) (t * 9);
            if (hash(i, frame, 50) > 0.45f) continue;
            float angle = (float) Math.TAU * hash(i, frame, 51);
            bolt(stage, t, 0, cy + 24 * (hash(i, frame, 52) - 0.4f), 0, cos(angle) * 17, cy + 26 * (hash(i, frame, 53) - 0.5f), 4, 2.5f, 0.13f, VIOLET, i + 60);
        }
        if (last > 0.02f) stage.line(stage.light, 0, 0, 0, 0, 100, 0, 7 * last, 4 * last, alpha(VIOLET, last), alpha(0xFFFFFFFF, last));
        stage.flash(alpha(0xFFE0CCFF, 0.7f * last));
        shock(stage, t, OUT + 0.4f, 0.7f, 80, 10, VIOLET);
    }

    @Override
    public List<Cue> cues() {
        return List.of(cue(0.35, SoundEvents.SLIME_JUMP, 1, 0.5), cue(LANDS[0], SoundEvents.SLIME_SQUISH, 1, 0.5), cue(LANDS[0] + 0.2, SoundEvents.SLIME_JUMP, 1, 0.55), cue(LANDS[1], SoundEvents.SLIME_SQUISH, 1, 0.5),
            cue(LANDS[1] + 0.2, SoundEvents.SLIME_JUMP, 1, 0.6), cue(LANDS[2], SoundEvents.SLIME_ATTACK, 1, 0.5), cue(BURST, SoundEvents.SLIME_DEATH, 1, 0.5), cue(BURST, SoundEvents.SLIME_BLOCK_BREAK, 1, 0.6),
            cue(strike(0), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8, 1), cue(strike(1), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8, 1.1), cue(strike(2), SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8, 1.2),
            cue(strike(2) + 0.1, SoundEvents.WITHER_SPAWN, 0.5, 1.5), cue(TITLE, SoundEvents.BEACON_ACTIVATE, 0.8, 1.2), cue(OUT, SoundEvents.BEACON_DEACTIVATE, 0.8, 1.3),
            cue(OUT + 0.4, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8, 1.4));
    }
}
