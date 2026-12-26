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
import java.util.Map;
import net.minecraft.sounds.SoundEvents;

/** Wither skulls dive at a scroll, a shield flares up at every hit, and golden hearts come out of it. */
final class WitherShieldScene extends Film {
    private static final float[] HITS = {2.3f, 2.85f, 3.35f, 3.8f};
    private static final float HEARTS = 4.5f;
    private static final float TITLE = 5.1f;
    private static final float OUT = 8.6f;
    private static final float BREAK = 9.1f;
    private static final float END = 10.9f;
    private static final float HIGH = 25;
    private static final float WIDE = 25;
    private static final int INK = 0xFF2A2030;
    private static final int GOLD = 0xFFFFC840;
    private static final int BLUE = 0xFF6FB8FF;

    private final Voxels scroll = scroll(0xFFE6DEC8, INK, 0xFF38323E,
        "..#########..",
        ".#.........#.",
        ".#..#...#..#.",
        ".#.###.###.#.",
        ".#.###.###.#.",
        ".#..#...#..#.",
        ".#....#....#.",
        ".#.........#.",
        "..#.#.#.#.#..",
        "..#.#.#.#.#..",
        "...#.....#...",
        "....#...#....",
        ".....###.....");
    private final Voxels skull = new Voxels();
    private final Voxels heart = new Voxels();
    /** The corners of the shield and its triangles. */
    private final List<float[]> corners = new ArrayList<>();
    private final List<int[]> plates = new ArrayList<>();

    WitherShieldScene() {
        skull.box(-4, -4, -4, 4, 4, 4, (x, y, z) -> bright(noise(x * 0.4f, y * 0.4f, z * 0.4f) > 0.6f ? 0xFF4A464E : 0xFF26232B, 0.8f + 0.4f * hash(x, y, z)));
        for (int side = -1; side <= 1; side += 2) skull.box(side * 2 - 1, 0, 4, side * 2 + 1, 1, 4, (x, y, z) -> 0xFFDCEBFF);
        skull.box(-3, -3, 4, 3, -2, 4, (x, y, z) -> x % 2 == 0 ? 0xFFDCEBFF : 0xFF0A090C).done();
        heart.picture(2, java.util.Map.of('g', 0xFFFFC22E, 'l', 0xFFFFF0A0, 'd', 0xFFD98A10), ".gg.gg.", "gllgggd", "glggggd", "gggggdd", ".gggdd.", "..gdd..", "...d...").done();
        // A ball out of triangles: an icosahedron, split twice.
        float g = (1 + (float) Math.sqrt(5)) / 2;
        for (int i = 0; i < 4; i++) {
            float a = i % 2 == 0 ? 1 : -1;
            float b = i < 2 ? g : -g;
            corner(a, b, 0);
            corner(0, a, b);
            corner(b, 0, a);
        }
        for (int i = 0; i < 12; i++) for (int j = i + 1; j < 12; j++) for (int k = j + 1; k < 12; k++) if (near(i, j) && near(j, k) && near(i, k)) plates.add(new int[] {i, j, k});
        for (int split = 0; split < 2; split++) {
            List<int[]> old = new ArrayList<>(plates);
            plates.clear();
            for (int[] plate : old) {
                int ab = between(plate[0], plate[1]);
                int bc = between(plate[1], plate[2]);
                int ca = between(plate[2], plate[0]);
                plates.addAll(List.of(new int[] {plate[0], ab, ca}, new int[] {ab, plate[1], bc}, new int[] {ca, bc, plate[2]}, new int[] {ab, bc, ca}));
            }
        }
    }

    private int corner(float cx, float cy, float cz) {
        float length = (float) Math.sqrt(cx * cx + cy * cy + cz * cz);
        corners.add(new float[] {cx / length, cy / length, cz / length});
        return corners.size() - 1;
    }

    private int between(int i, int j) {
        float[] a = corners.get(i);
        float[] b = corners.get(j);
        return corner(a[0] + b[0], a[1] + b[1], a[2] + b[2]);
    }

    private boolean near(int i, int j) {
        float[] a = corners.get(i);
        float[] b = corners.get(j);
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2] > 0.4f;
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float shake = 0.02f * kick(t, BREAK, 5);
        for (float hit : HITS) shake += 0.012f * kick(t, hit, 7);
        float shown = open(stage, t, mix(-0.35f, 0.35f, smooth(t, 0, END)), 0.1f, mix(112, 92, smooth(t, HITS[3], TITLE)), 21, shake);
        shadow(stage, 44, shown);
        motes(stage, stage.light, t, 60, 0.05f, 0.24f, alpha(blend(BLUE, GOLD, smooth(t, HITS[3], HEARTS)), 0.5f * shown));
        float calm = smooth(t, HEARTS, HEARTS + 0.5f) * (1 - smooth(t, OUT, OUT + 0.4f));
        stage.glow(stage.lightBehind, 0, HIGH, -10, 44, alpha(blend(0xFF3A6AC8, 0xFFE09020, calm), 0.4f * shown));
        stage.rays(0, HIGH, -12, 64 * calm, t * 0.13f, alpha(GOLD, 0.2f));
        circle(stage, 0, HIGH, -10, 26 * calm + 0.01f, t * 0.35f, alpha(GOLD, 0.45f * calm));

        float gone = smooth(t, BREAK, BREAK + 0.4f);
        stage.place(0, HIGH + sin(t * 1.9) * 0.6f, 0, 0.3f * sin(t * 0.9), 0, 0, 1.05f * pop(t, 0.2f, 0.9f) * (1 - gone));
        unroll(stage, scroll, t, smooth(t, 0.4f, 1.2f), smooth(t, HITS[0] - 0.3f, HITS[0]), INK, blend(BLUE, GOLD, smooth(t, HEARTS - 0.2f, HEARTS + 0.2f)));
        stage.still();
        for (int i = 0; i < HITS.length; i++) skull(stage, t, i);
        shield(stage, t);
        hearts(stage, t);
        stage.flash(alpha(0xFFFFE8B0, 0.4f * kick(t, HEARTS, 8) + 0.5f * kick(t, BREAK, 8)));
        burst(stage, 0, HIGH, 0, t - BREAK, 1.2f, 180, 150, 14, 0.8f, 0xFFFFFFFF, 0xFFE08A18, 9);
        title(stage, label, "WITHER SHIELD SCROLL", t, TITLE, BREAK, 0xFFFFF6D8, 0xFFE09A1E, Leave.FALL);
    }

    /** Where a skull hits the shield, seen from its middle. */
    private static float[] side(int i) {
        float angle = new float[] {0.75f, 2.4f, 5.6f, 1.55f}[i];
        float up = new float[] {0.25f, 0.45f, 0.5f, 0.15f}[i];
        float flat = (float) Math.sqrt(1 - up * up);
        return new float[] {cos(angle) * flat, up, Math.abs(sin(angle)) * flat};
    }

    private void skull(Stage stage, float t, int i) {
        float hit = HITS[i];
        float[] to = side(i);
        burst(stage, to[0] * WIDE, HIGH + to[1] * WIDE, to[2] * WIDE, t - hit, 0.9f, 80, 100, 16, 0.8f, 0xFFFFFFFF, 0xFF2A5AC0, i + 3);
        rubble(stage, to[0] * WIDE, HIGH + to[1] * WIDE, to[2] * WIDE, t - hit, 1.8f, 34, 26, 16, 1, n -> bright(0xFF2A262E, 0.7f + 0.8f * hash(n, 1, 1)), 0, i + 30);
        if (t < 1 || t > hit) return;
        // Around the scroll at first, then straight at it.
        float dive = slow(t, hit - 0.75f, hit);
        float goal = (float) Math.atan2(to[2], to[0]);
        for (int late = 5; late >= 0; late--) {
            float then = t - late * 0.035f;
            float way = slow(then, hit - 0.75f, hit);
            float angle = goal - (hit - then) * 1.9f * (1 - way);
            float far = mix(46, WIDE * (float) Math.sqrt(1 - to[1] * to[1]) + 3, way);
            x = cos(angle) * far;
            z = sin(angle) * far * (1 - 0.45f * (1 - way));
            y = HIGH + mix(8 * sin(then * 2 + i * 2), to[1] * WIDE, way);
            if (late > 0) stage.spark(stage.light, x, y, z, 2.6f * (1 - late / 6f) * (0.5f + dive), then * 4, alpha(0xFF4A90FF, 0.4f * smooth(t, 1, 1.4f) * (1 - late / 6f)));
        }
        float yaw = (float) Math.atan2(-x, -z);
        stage.place(x, y, z, mix(yaw, yaw, dive), -0.2f * dive, 0, 0.95f * pop(t, 1, 1.4f));
        show(stage, skull, 0.12f, cube -> {
            if (colour == 0xFFDCEBFF) {
                glow = 1;
                colour = blend(0xFF5A9AF0, 0xFFFFFFFF, 0.4f + 0.6f * dive);
            }
        });
        stage.still();
    }

    private void shield(Stage stage, float t) {
        if (t < HITS[0]) return;
        float inwards = slow(t, HITS[3] + 0.3f, HEARTS);
        float again = smooth(t, OUT, OUT + 0.3f);
        float apart = t - BREAK;
        boolean second = t > OUT;
        if (!second && inwards >= 1 || apart > 1.5f) return;
        float size = second ? WIDE * (0.4f + 0.6f * pop(t, OUT, OUT + 0.35f)) : WIDE * (1 - inwards);
        float there = second ? again : smooth(t, HITS[0], HITS[0] + 0.1f);
        int main = blend(BLUE, GOLD, second ? 1 : inwards);
        for (int i = 0; i < plates.size(); i++) {
            int[] plate = plates.get(i);
            float[] a = corners.get(plate[0]);
            float[] b = corners.get(plate[1]);
            float[] c = corners.get(plate[2]);
            float mx = (a[0] + b[0] + c[0]) / 3;
            float my = (a[1] + b[1] + c[1]) / 3;
            float mz = (a[2] + b[2] + c[2]) / 3;
            float light = 0.05f + 0.05f * hash(i, 1, 7) + 0.03f * sin(t * 5 + i);
            for (int hit = 0; hit < HITS.length && !second; hit++) {
                float since = t - HITS[hit];
                if (since < 0) continue;
                float[] at = side(hit);
                float way = (float) Math.acos(Math.clamp(mx * at[0] + my * at[1] + mz * at[2], -1, 1)) - since * 4.5f;
                light += 0.75f * (float) Math.exp(-way * way * 14 - since * 2.2f) + 0.6f * (float) Math.exp(-since * 7 - way * way * 2);
            }
            light += 0.5f * inwards + (second ? 0.18f + 0.6f * smooth(t, BREAK - 0.25f, BREAK) : 0);
            float push = 0;
            float turnA = 0;
            if (apart > 0) {
                push = apart * (24 + 50 * hash(i, 2, 7));
                turnA = apart * 7 * (hash(i, 3, 7) - 0.5f);
                light = 0.7f * (1 - smooth(apart, 0.5f, 1.5f));
            }
            float cx = mx * (size + push);
            float cy = my * (size + push) - 22 * Math.max(0, apart) * Math.max(0, apart);
            float cz = mz * (size + push);
            stage.place(cx, HIGH + cy, cz, turnA, turnA * 0.7f, 0, size * (apart > 0 ? 1 - 0.4f * smooth(apart, 0, 1.5f) : 0.95f));
            int core = alpha(main, clamp(light) * there * 0.75f);
            int rim = alpha(blend(main, 0xFFFFFFFF, 0.35f), clamp(light * 1.6f + 0.1f) * there * (apart > 0 ? 1 - apart / 1.5f : 1));
            Stage.Mesh mesh = mz > 0 ? stage.light : stage.lightBehind;
            stage.triangle(mesh, a[0] - mx, a[1] - my, a[2] - mz, b[0] - mx, b[1] - my, b[2] - mz, c[0] - mx, c[1] - my, c[2] - mz, core, core, core);
            float thin = 0.25f / Math.max(1, size);
            stage.line(mesh, a[0] - mx, a[1] - my, a[2] - mz, b[0] - mx, b[1] - my, b[2] - mz, thin, thin, rim, rim);
            stage.line(mesh, b[0] - mx, b[1] - my, b[2] - mz, c[0] - mx, c[1] - my, c[2] - mz, thin, thin, rim, rim);
        }
        stage.still();
    }

    private void hearts(Stage stage, float t) {
        burst(stage, 0, HIGH, 4, t - HEARTS, 1, 120, 100, 10, 0.7f, 0xFFFFFFFF, 0xFFE89A18, 2);
        if (t < HEARTS) return;
        for (int i = 0; i < 8; i++) {
            float out = pop(t, HEARTS + i * 0.05f, HEARTS + 0.6f + i * 0.05f);
            float rise = slow(t, OUT - 0.1f, OUT + 0.5f);
            float angle = (float) Math.TAU * i / 8 + t * 0.9f;
            float far = 22 * out * (1 - rise);
            stage.place(cos(angle) * far, HIGH + 2.5f * sin(t * 2.4 + i * 0.8) - 2, sin(angle) * far, 0.5f * sin(t * 1.6 + i), 0, 0, out * (0.75f + 0.12f * kick((t + i * 0.12f) % 1, 0, 6)) * (1 - rise));
            show(stage, heart, 0.45f);
        }
        stage.still();
    }

    @Override
    public List<Cue> cues() {
        List<Cue> cues = new ArrayList<>(List.of(cue(0.3, SoundEvents.BOOK_PAGE_TURN, 1, 0.7), cue(0.7, SoundEvents.BOOK_PAGE_TURN, 1, 0.9), cue(1, SoundEvents.WITHER_AMBIENT, 0.8, 1.2), cue(HEARTS - 0.3, SoundEvents.BEACON_POWER_SELECT, 1, 1),
            cue(HEARTS, SoundEvents.TOTEM_USE, 0.6, 1.3), cue(TITLE, SoundEvents.PLAYER_LEVELUP, 0.7, 1), cue(OUT, SoundEvents.BEACON_ACTIVATE, 1, 1.4), cue(BREAK, SoundEvents.SHIELD_BREAK, 1, 0.7), cue(BREAK, SoundEvents.GLASS_BREAK, 1, 0.8)));
        for (int i = 0; i < HITS.length; i++) {
            cues.add(cue(HITS[i] - 0.6, SoundEvents.WITHER_SHOOT, 0.6, 1 + i * 0.1));
            cues.add(cue(HITS[i], SoundEvents.SHIELD_BLOCK, 1, 0.8 + i * 0.08));
            cues.add(cue(HITS[i], SoundEvents.GENERIC_EXPLODE, 0.5, 1.3));
        }
        return cues;
    }
}
