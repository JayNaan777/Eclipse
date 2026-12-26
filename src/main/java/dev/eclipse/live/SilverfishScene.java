package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.clamp;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.mix;
import static dev.eclipse.live.Stage.noise;
import static dev.eclipse.live.Stage.smooth;

import java.util.List;
import net.minecraft.sounds.SoundEvents;

/** A silverfish breaks out of its stone, races around, stands up, and hides in the stone again. */
final class SilverfishScene extends Film {
    private static final float BREAK = 2;
    private static final float STAND = 5;
    private static final float TITLE = 5.5f;
    private static final float OUT = 8.6f;
    private static final float CLOSED = 9.9f;
    private static final float END = 11.2f;
    private static final int PARTS = 9;

    private final Voxels stone = new Voxels();
    private final Voxels[] parts = new Voxels[PARTS];

    SilverfishScene() {
        stone.box(-8, 0, -8, 8, 16, 8, (x, y, z) -> {
            float spot = noise(x * 0.3f + 15, y * 0.3f + 15, z * 0.3f + 15);
            return bright(spot > 0.62f ? 0xFFC9CB8E : spot < 0.34f ? 0xFFF2F4C4 : 0xFFDFE2A8, 0.88f + 0.16f * hash(x, y, z));
        }).done();
        for (int i = 0; i < PARTS; i++) {
            float wide = new float[] {3.6f, 5, 6, 5.8f, 5, 4, 3, 2.2f, 1.4f}[i];
            float high = wide * 0.85f;
            Voxels part = new Voxels();
            part.ball(0, high * 0.5f, 0, wide, high, 2.6f, (x, y, z) -> bright(y > high * 0.8f ? 0xFFB9C0C8 : Math.floorMod(z, 3) == 0 ? 0xFF6E7680 : 0xFF929BA5, 0.84f + 0.28f * hash(x, y, z)));
            for (int x = -7; x <= 7; x++) for (int z = -3; z <= 3; z++) for (int y = -6; y < 0; y++) part.take(x, y, z);
            // A plate of thin spikes on every second part, as wide wings on the front one.
            if (i % 2 == 1) for (int spike = -2; spike <= 2; spike++) part.bar(spike * wide * 0.4f, high * 1.4f, 0, spike * wide * 0.62f, high * 1.4f + 4.5f - Math.abs(spike), -1.5f, 0.6f, 0.5f, Voxels.plain(0xFFDDE4EA));
            for (int side = -1; side <= 1; side += 2) if (i > 0 && i < 7) part.bar(side * wide * 0.9f, 1.5f, 0, side * (wide + 3), 0, 0.5f, 0.6f, 0.5f, Voxels.plain(0xFF59606A));
            if (i == 0) {
                for (int side = -1; side <= 1; side += 2) part.box(side * 2, 3, 2, side * 2, 4, 3, (x, y, z) -> 0xFF0A0A0C).put(side * 2, 4, 3, 0xFFFFFFFF).bar(side * 1.5f, 4, 2, side * 6, 9, 8, 0.6f, 0.5f, Voxels.plain(0xFFCBD3DA)).bar(side, 1, 3, side * 1.5f, 0, 6, 0.6f, 0.5f, Voxels.plain(0xFF59606A));
            }
            if (i == PARTS - 1) for (int side = -1; side <= 1; side++) part.bar(side, 1, -1, side * 4, 2, -8, 0.6f, 0.5f, Voxels.plain(0xFFCBD3DA));
            parts[i] = part.done();
        }
    }

    @Override
    public float length() {
        return END;
    }

    /** Its way: out of the stone, two eights around, to the middle, and round once more into the stone. */
    private static float way(float t) {
        return 1.5f * smooth(t, BREAK, BREAK + 0.6f) + 9.5f * smooth(t, BREAK + 0.3f, STAND) + 6.5f * smooth(t, OUT, CLOSED - 0.25f);
    }

    /** Leaves its place there in x and z. */
    private void path(float s) {
        float wide = clamp(s / 2) * (1 - smooth(s, 8.6f, 11)) + clamp((s - 11) / 1.5f) * (1 - smooth(s, 15, 17.5f));
        x = 27 * sin(s * 1.28) * wide;
        z = 15 * sin(s * 2.56) * wide + 6 * smooth(s, 9, 11) * (1 - smooth(s, 14, 17));
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float rattle = smooth(t, 0.7f, BREAK) * (1 - smooth(t, BREAK, BREAK + 0.1f));
        float shown = open(stage, t, mix(-0.3f, 0.35f, smooth(t, 0, END)), mix(0.4f, 0.2f, smooth(t, STAND - 0.8f, STAND + 0.4f)), mix(88, 58, smooth(t, STAND - 0.8f, STAND + 0.4f)) + 30 * smooth(t, OUT, CLOSED), mix(8, 6, smooth(t, STAND - 0.5f, STAND + 0.4f)) + 3 * smooth(t, OUT, CLOSED), 0.003f * rattle + 0.014f * kick(t, BREAK, 6) + 0.012f * kick(t, CLOSED, 7));
        shadow(stage, 46, shown);
        ground(stage, 40 * quick(t, 0, 0.7f), 2.5f, 0, far -> {
            int gx = Math.round(x * 4);
            int gz = Math.round(z * 4);
            y = 1.1f * noise(gx * 0.04f, 3, gz * 0.04f) - 0.9f;
            colour = alpha(bright(0xFFD6D99C, 0.5f + 0.36f * hash(gx, 9, gz)), shown * clamp((40 - far) * 0.12f));
        });
        motes(stage, stage.solid, t, 60, 0.05f, 0.24f, alpha(0xFFE8EBC0, 0.5f * shown));
        stage.glow(stage.lightBehind, 0, 12, -16, 44, alpha(0xFF8FA6C8, 0.4f * smooth(t, STAND - 0.3f, STAND + 0.4f) * (1 - smooth(t, OUT, OUT + 0.5f))));
        stage.rays(0, 14, -16, 58 * smooth(t, STAND, TITLE) * (1 - smooth(t, OUT, OUT + 0.4f)), t * 0.13f, alpha(0xFFD8E8FF, 0.17f));
        stone(stage, t, rattle);
        rubble(stage, 0, 6, 0, t - BREAK, 2.8f, 130, 40, 30, 1, i -> bright(0xFFDFE2A8, 0.6f + 0.5f * hash(i, 2, 1)), 0, 3);
        shock(stage, t, BREAK, 0.7f, 60, 9, 0xFFE8EBC0);
        shock(stage, t, CLOSED, 0.7f, 60, 9, 0xFFE8EBC0);
        if (t > BREAK && t < CLOSED) fish(stage, t);
        title(stage, label, "SILVERFISH", t, TITLE, OUT, 0xFFFFFFFF, 0xFF7C93B0, Leave.BLOW);
    }

    private void stone(Stage stage, float t, float rattle) {
        float away = t < CLOSED - 0.9f ? smooth(t, BREAK, BREAK + 0.01f) : 1 - smooth(t, CLOSED - 0.9f, CLOSED);
        boolean back = t > STAND;
        float since = t - BREAK;
        if (!back && since > 1.3f || back && away >= 1) return;
        float low = -20 * slow(t, CLOSED + 0.5f, END);
        float knock = back ? kick(t, CLOSED, 8) : 0;
        stage.place(rattle * sin(t * 66) * 0.45f, low, rattle * cos(t * 59) * 0.45f, 0.45f, 0, 0, (back ? 1 : pop(t, 0.05f, 0.5f)) * (1 + 0.05f * knock));
        show(stage, stone, 0, i -> {
            float line = Math.abs(noise(stone.x[i] * 0.22f + 70, stone.y[i] * 0.22f + 70, stone.z[i] * 0.22f + 70) - 0.5f);
            // Dark cracks that get wider with each knock, and later close again.
            float cracked = back ? 0.03f * (1 - smooth(t, CLOSED, CLOSED + 0.5f)) : 0.009f * ((int) (clamp((t - 0.7f) / (BREAK - 0.7f)) * 4));
            if (line < cracked) colour = 0xFF2E2C1C;
            if (away <= 0) return;
            if (stone.faces[i] == 0) {
                half = 0;
                return;
            }
            int piece = Math.floorDiv(stone.x[i] + 1, 6) * 25 + Math.floorDiv(stone.y[i], 6) * 5 + Math.floorDiv(stone.z[i] + 1, 6);
            faces = Stage.ALL;
            if (back) {
                float angle = (float) Math.TAU * hash(piece, 1, 2) + away * 2;
                x += cos(angle) * 34 * away;
                z += sin(angle) * 34 * away;
                y = Math.max(0, y * (1 - away) + 24 * away * (1 - away) * hash(piece, 2, 2));
                half *= smooth(1 - away, 0, 0.35f);
            } else {
                x += since * (stone.x[i] * 2.4f + 14 * (hash(piece, 3, 2) - 0.5f));
                z += since * (stone.z[i] * 2.4f + 14 * (hash(piece, 4, 2) - 0.5f));
                y = Math.max(0, y + since * 24 * hash(piece, 5, 2) - 42 * since * since);
                half *= 1 - smooth(since, 0.5f, 1.2f);
            }
        });
        stage.still();
    }

    private void fish(Stage stage, float t) {
        float s = way(t);
        float up = smooth(t, STAND - 0.1f, STAND + 0.4f) * (1 - smooth(t, OUT - 0.2f, OUT));
        float speed = Math.abs(way(t + 0.02f) - way(t - 0.02f)) / 0.04f;
        float run = clamp(speed / 3);
        for (int i = PARTS - 1; i >= 0; i--) {
            float at = Math.max(0, s - i * 0.155f);
            path(at + 0.02f);
            float nx = x;
            float nz = z;
            path(at);
            float yaw = (float) Math.atan2(nx - x, nz - z);
            // Standing: the back on the ground, the front up and to you.
            float share = i / (PARTS - 1f);
            float px = mix(x, 1.3f * sin(t * 2.2 - i * 0.7), up);
            float pz = mix(z, 11 - i * 4.4f + 6 * share, up);
            float py = 0.2f + up * 15 * (float) Math.pow(1 - share, 2.2) + run * 0.5f * Math.abs(sin(t * 22 - i));
            float turn = mix(yaw, 0.12f * sin(t * 2.2 - i * 0.7), up);
            float wiggle = run * 0.35f * sin(t * 20 - i * 1.1);
            stage.place(px, py, pz, turn + wiggle, -up * 0.75f * (1 - share) * (1 - share) * (i == 0 ? 0.25f : 1), 0, 1);
            boolean chatter = i == 0;
            show(stage, parts[i], 0.08f, cube -> {
                if (chatter && parts[0].z[cube] > 4) x += 0.35f * sin(t * 26) * Math.signum(x);
            });
        }
        stage.still();
        if (run > 0.3f) for (int i = 0; i < 26; i++) {
            float age = hash(i, 1, 9) * 0.6f;
            path(Math.max(0, way(t - age) - PARTS * 0.155f));
            stage.cube(x + (hash(i, 2, 9) - 0.5f) * 6, 0.5f + 5 * age * hash(i, 3, 9), z + (hash(i, 4, 9) - 0.5f) * 6, 0.7f * (1 - age / 0.6f), i, 0xFFC9CC94, 0, Stage.ALL);
        }
    }

    @Override
    public List<Cue> cues() {
        return List.of(cue(0.7, SoundEvents.STONE_HIT, 1, 0.8), cue(1.05, SoundEvents.STONE_HIT, 1, 0.9), cue(1.4, SoundEvents.STONE_HIT, 1, 1), cue(1.7, SoundEvents.STONE_HIT, 1, 1.1), cue(BREAK, SoundEvents.STONE_BREAK, 1, 0.7),
            cue(BREAK + 0.1, SoundEvents.SILVERFISH_AMBIENT, 1, 0.8), cue(BREAK + 0.6, SoundEvents.SILVERFISH_STEP, 1, 1), cue(BREAK + 1.1, SoundEvents.SILVERFISH_AMBIENT, 1, 1.1), cue(BREAK + 1.6, SoundEvents.SILVERFISH_STEP, 1, 1.1),
            cue(BREAK + 2.2, SoundEvents.SILVERFISH_STEP, 1, 1), cue(STAND + 0.2, SoundEvents.SILVERFISH_HURT, 1, 0.6), cue(TITLE + 0.2, SoundEvents.PLAYER_LEVELUP, 0.6, 1.2), cue(TITLE + 1.5, SoundEvents.SILVERFISH_AMBIENT, 1, 0.7),
            cue(OUT, SoundEvents.SILVERFISH_STEP, 1, 1.2), cue(CLOSED - 0.7, SoundEvents.GRAVEL_PLACE, 1, 0.7), cue(CLOSED, SoundEvents.STONE_PLACE, 1, 0.5), cue(CLOSED, SoundEvents.SILVERFISH_AMBIENT, 0.4, 1.4));
    }
}
