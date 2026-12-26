package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.mix;
import static dev.eclipse.live.Stage.noise;
import static dev.eclipse.live.Stage.smooth;

import java.util.List;
import net.minecraft.sounds.SoundEvents;

/** A giant's fist comes down, and out of the crater its core builds itself from the rubble. */
final class GiantsCoreScene extends Film {
    private static final float HIT = 1.35f;
    private static final float LIFT = 2.4f;
    private static final float WHOLE = 5.2f;
    private static final float OUT = 8.9f;
    private static final float DOWN = OUT + 0.5f;
    private static final float END = 11;
    private static final float HIGH = 25;

    private final Voxels fist = new Voxels();
    private final Voxels core = new Voxels();

    GiantsCoreScene() {
        Voxels.Paint iron = (x, y, z) -> {
            float crack = Math.abs(noise(x * 0.16f + 60, y * 0.16f + 60, z * 0.16f + 60) - 0.5f);
            float vine = noise(x * 0.12f + 90, y * 0.12f, z * 0.12f + 90);
            int base = crack < 0.025f ? 0xFF7D756C : vine > 0.72f ? 0xFF6F8B45 : 0xFFD3C9BC;
            return bright(base, 0.86f + 0.18f * hash(x, y, z));
        };
        for (int finger = 0; finger < 4; finger++) {
            int left = -17 + finger * 9;
            fist.box(left, finger == 0 || finger == 3 ? 2 : 0, -9, left + 7, 20, 10, iron);
            // The line between two parts of a finger.
            fist.box(left, 11, 10, left + 7, 11, 10, Voxels.plain(0xFF6E665E));
        }
        // The hand's back, the thumb over the fingers, and an arm with a dark ring.
        fist.box(-17, 4, -8, 17, 23, 8, (x, y, z) -> (x + 17) % 9 == 8 && y < 20 ? 0xFF4A443F : iron.at(x, y, z)).box(-19, 13, 11, 5, 19, 16, iron).box(-21, 12, 0, -18, 21, 14, iron);
        fist.box(-8, 24, -7, 8, 80, 7, iron).box(-9, 26, -8, 9, 30, 8, Voxels.plain(0xFF5C5550)).done();
        core.ball(0, 0, 0, 10, 10, 10, (x, y, z) -> {
            float seam = Math.abs(noise(x * 0.2f + 5, y * 0.2f + 5, z * 0.2f + 5) - 0.5f);
            return seam < 0.05f ? 0xFFFF8A1C : bright(seam < 0.09f ? 0xFF6B6259 : 0xFFBFB6AA, 0.85f + 0.2f * hash(x, y, z));
        });
        core.ball(0, 0, 0, 7.4f, 7.4f, 7.4f, (x, y, z) -> 0xFFFFB03A);
        // A band of dark metal with bolts.
        for (int x = -11; x <= 11; x++) {
            for (int z = -11; z <= 11; z++) {
                float far = x * x + z * z;
                if (far <= 132 && far > 88) for (int y = -1; y <= 1; y++) core.put(x, y, z, y == 0 && Math.floorMod(x * 3 + z, 7) == 0 ? 0xFFFFC860 : 0xFF57504C);
            }
        }
        core.done();
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float shake = 0.03f * kick(t, HIT, 4) + 0.004f * smooth(t, LIFT, LIFT + 0.2f) * (1 - smooth(t, LIFT + 0.7f, LIFT + 1)) + 0.012f * kick(t, WHOLE, 6) + 0.025f * kick(t, DOWN, 5);
        float shown = open(stage, t, mix(0.45f, -0.35f, smooth(t, 0, END)), mix(0.32f, 0.12f, smooth(t, LIFT, WHOLE)), mix(122, 88, smooth(t, LIFT, WHOLE)), mix(24, 21, smooth(t, LIFT, WHOLE)), shake);
        // First only its shadow.
        shadow(stage, 40, shown);
        stage.wave(stage.back, -0.5f, 0.1f, 6 + 18 * smooth(t, 0.2f, HIT), alpha(0xE0000000, smooth(t, 0.2f, HIT) * (1 - smooth(t, LIFT + 0.4f, LIFT + 1.2f))));
        cracks(stage, t, shown);
        motes(stage, stage.solid, t, 60, -0.05f, 0.25f, alpha(0xFFB8ADA0, 0.5f * shown));

        if (t < LIFT + 1.3f) {
            float fall = 105 * (1 - slow(t, 0.55f, HIT));
            float rise = 110 * slow(t, LIFT, LIFT + 1.2f);
            stage.place(0, fall + rise - 1.5f, 0, 0.25f, 0, 0, 1);
            show(stage, fist, 0);
            stage.still();
        }
        rubble(stage, 0, 0.5f, 0, t - HIT, 3.8f, 230, 42, 40, 1.1f, i -> bright(hash(i, 9, 9) < 0.3f ? 0xFF8A6B4A : 0xFF8E8A85, 0.7f + 0.5f * hash(i, 1, 1)), 0, 2);
        shock(stage, t, HIT, 0.8f, 95, 14, 0xFFC9B79A);
        shock(stage, t, HIT + 0.1f, 1, 70, 8, 0xFFFFB45A);
        stage.flash(alpha(0xFFFFE8C8, 0.35f * kick(t, HIT, 10)));

        core(stage, t);
        stage.flash(alpha(0xFFFFD090, 0.4f * kick(t, WHOLE, 8)));
        burst(stage, 0, HIGH, 6, t - WHOLE, 1, 110, 110, 14, 0.7f, 0xFFFFE0A0, 0xFFFF5A10, 4);
        shock(stage, t, WHOLE, 0.9f, 80, 10, 0xFFFFA040);
        shock(stage, t, DOWN, 0.8f, 90, 14, 0xFFC9B79A);
        title(stage, label, "GIANT'S CORE", t, WHOLE + 0.3f, DOWN, 0xFFFFF0D8, 0xFFD0803A, Leave.FALL);
    }

    private static void cracks(Stage stage, float t, float shown) {
        float open = quick(t, HIT, HIT + 0.25f);
        if (open == 0) return;
        float hot = smooth(t, LIFT, LIFT + 0.8f) * (1 - 0.7f * smooth(t, WHOLE - 1, WHOLE));
        stage.wave(stage.lightBehind, 0, 0.1f, 26, alpha(0xFFFF7A1E, 0.6f * hot * shown));
        for (int crack = 0; crack < 12; crack++) {
            float angle = (float) Math.TAU * (crack + 0.6f * hash(crack, 1, 30)) / 12;
            float px = 0;
            float pz = 0;
            for (int part = 1; part <= 6; part++) {
                angle += (hash(crack, part, 31) - 0.5f) * 0.7f;
                float far = 7.5f * part * (0.7f + 0.5f * hash(crack, 2, 30)) * open;
                float nx = cos(angle) * far;
                float nz = sin(angle) * far;
                float thick = 1.5f * (1 - part / 7f);
                stage.line(stage.back, px, -0.4f, pz, nx, -0.4f, nz, thick * 1.6f, thick * 1.3f, alpha(0xF0000000, shown), alpha(0xF0000000, shown));
                int glow = alpha(0xFFFF8A2A, hot * shown * (1 - part / 8f));
                stage.line(stage.lightBehind, px, 0, pz, nx, 0, nz, thick, thick * 0.8f, glow, glow);
                px = nx;
                pz = nz;
            }
        }
    }

    private void core(Stage stage, float t) {
        if (t < LIFT + 0.5f) return;
        float fallen = Math.max(0, t - OUT);
        float cy = Math.max(13, HIGH + sin(t * 1.4) * 0.9f * (1 - smooth(t, OUT - 0.5f, OUT)) - 64 * fallen * fallen);
        float after = t - DOWN;
        float turn = Math.min(t, OUT) * 0.45f;
        float warm = smooth(t, LIFT + 0.6f, WHOLE) * (1 - smooth(t, DOWN, DOWN + 0.8f));
        float breath = 0.75f + 0.25f * sin(t * 3.4);
        stage.glow(stage.lightBehind, 0, cy, -10, 44, alpha(0xFFE8650E, 0.5f * warm * breath));
        if (after < 0) stage.rays(0, cy, -10, 62 * smooth(t, WHOLE, WHOLE + 0.4f), t * 0.12f, alpha(0xFFFFA048, 0.2f * warm));
        stage.place(0, cy, 0, turn, 0.18f, 0, 1.4f);
        show(stage, core, 0.12f, i -> {
            if (faces == 0) return;
            float start = LIFT + 0.5f + 1.6f * hash(i, 1, 21) * (0.5f + 0.5f * (core.y[i] + 11) / 22f);
            float way = smooth(t, start, start + 0.95f);
            if ((colour >> 16 & 255) == 255) {
                glow = 1;
                colour = blend(0xFFB03A08, blend(colour, 0xFFFFF0C0, 0.4f * breath), breath);
            }
            if (way < 1) {
                // From where the rubble lay, around the middle and up.
                float angle = (float) Math.TAU * hash(i, 2, 21) + 3.5f * way;
                float far = (14 + 26 * hash(i, 3, 21)) * (1 - way);
                x = x * way + cos(angle) * far;
                z = z * way + sin(angle) * far;
                y = mix(-cy / 1.4f + 0.6f, y, way);
                faces = Stage.ALL;
                half *= smooth(t, LIFT + 0.4f, LIFT + 0.9f);
                roll = (1 - way) * 6;
            } else if (after > 0) {
                faces = Stage.ALL;
                float angle = (float) Math.TAU * hash(i, 4, 21);
                float out = 40 * hash(i, 5, 21) * (1 - (float) Math.exp(-after * 2.5));
                x += cos(angle) * out;
                z += sin(angle) * out;
                y = Math.max(-cy / 1.4f + 0.6f, y + after * 26 * hash(i, 6, 21) - 50 * after * after);
                half *= 1 - smooth(after, 0.6f, 1.3f);
            }
        });
        stage.still();
        // Rocks that its weight keeps around it.
        float bound = smooth(t, WHOLE - 0.6f, WHOLE + 0.3f) * (1 - smooth(t, OUT, OUT + 0.3f));
        for (int i = 0; i < 22; i++) {
            float angle = (float) Math.TAU * hash(i, 1, 23) + t * (0.5f + 0.4f * hash(i, 2, 23));
            float far = 22 + 10 * hash(i, 3, 23);
            stage.cube(cos(angle) * far, cy + sin(angle + i) * 5 + (hash(i, 4, 23) - 0.5f) * 6, sin(angle) * far, (0.5f + 1.1f * hash(i, 5, 23)) * bound, t + i, bright(0xFF9A948C, 0.7f + 0.5f * hash(i, 6, 23)), 0.1f, Stage.ALL);
        }
    }

    @Override
    public List<Cue> cues() {
        return List.of(cue(0.5, SoundEvents.ELYTRA_FLYING, 0.25, 1.6), cue(HIT, SoundEvents.ANVIL_LAND, 1, 0.5), cue(HIT, SoundEvents.GENERIC_EXPLODE, 1, 0.6), cue(HIT + 0.15, SoundEvents.STONE_BREAK, 1, 0.5),
            cue(LIFT, SoundEvents.IRON_GOLEM_STEP, 1, 0.5), cue(LIFT + 0.6, SoundEvents.GRAVEL_BREAK, 1, 0.6), cue(LIFT + 1.1, SoundEvents.STONE_PLACE, 1, 0.6), cue(LIFT + 1.5, SoundEvents.STONE_PLACE, 1, 0.7),
            cue(LIFT + 1.9, SoundEvents.STONE_PLACE, 1, 0.85), cue(LIFT + 2.3, SoundEvents.STONE_PLACE, 1, 1), cue(WHOLE, SoundEvents.IRON_GOLEM_REPAIR, 1, 0.6), cue(WHOLE, SoundEvents.BEACON_ACTIVATE, 0.8, 0.7),
            cue(DOWN, SoundEvents.ANVIL_LAND, 1, 0.6), cue(DOWN + 0.05, SoundEvents.STONE_BREAK, 1, 0.6));
    }
}
