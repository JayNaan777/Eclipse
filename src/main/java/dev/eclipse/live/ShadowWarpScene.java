package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.mix;
import static dev.eclipse.live.Stage.smooth;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvents;

/** A rift opens between tall shadows, and a scroll jumps out of it from place to place. */
final class ShadowWarpScene extends Film {
    private static final float RIFT = 0.5f;
    /** When and where the scroll is, one after the other. */
    private static final float[][] JUMPS = {{1.9f, 0, 25, -14}, {2.5f, -34, 33, -6}, {2.95f, 30, 17, 4}, {3.35f, -20, 14, 10}, {3.7f, 26, 37, -4}, {4.05f, -30, 24, 6}, {4.4f, 0, 25, 0}};
    private static final float WHOLE = 4.9f;
    private static final float TITLE = 5.4f;
    private static final float OUT = 8.8f;
    private static final float END = 10.9f;
    private static final int INK = 0xFF1E0A36;
    private static final int VIOLET = 0xFFA45CFF;

    private final Voxels scroll = scroll(0xFFCDBFE0, INK, 0xFF2A1840,
        "......#......",
        ".....###.....",
        "....#.#.#....",
        "...#..#..#...",
        "......#......",
        "..#########..",
        ".#...###...#.",
        "#...##.##...#",
        ".#...###...#.",
        "..#########..",
        "...#..#..#...",
        "....#.#.#....",
        "......#......");
    private final Voxels shade = new Voxels();

    ShadowWarpScene() {
        Voxels.Paint dark = (x, y, z) -> bright(0xFF17102A, 0.7f + 0.7f * hash(x, y, z));
        shade.box(-1, 0, 0, 0, 24, 1, (x, y, z) -> 0).box(-4, 0, -1, -2, 25, 1, dark).box(2, 0, -1, 4, 25, 1, dark);
        shade.box(-1, 0, 0, 1, 24, 1, dark);
        for (int x = -1; x <= 1; x++) for (int y = 0; y <= 24; y++) for (int z = -1; z <= 1; z++) shade.take(x, y, z);
        shade.box(-4, 26, -2, 4, 38, 2, dark).box(-7, 12, -1, -5, 37, 1, dark).box(5, 12, -1, 7, 37, 1, dark).box(-4, 40, -4, 4, 48, 4, dark);
        for (int side = -1; side <= 1; side += 2) shade.box(side * 3 - 1, 43, 4, side * 3 + 1, 43, 4, (x, y, z) -> VIOLET);
        shade.done();
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float shake = 0.014f * kick(t, WHOLE, 6);
        for (float[] jump : JUMPS) shake += 0.004f * kick(t, jump[0], 12);
        float shown = open(stage, t, mix(0.3f, -0.3f, smooth(t, 0, END)), 0.07f, mix(100, 90, smooth(t, WHOLE - 0.5f, TITLE)), 22, shake);
        shadow(stage, 50, shown);
        stage.wave(stage.lightBehind, 0, 0.1f, 50, alpha(0xFF4A1A90, 0.35f * shown));
        motes(stage, stage.light, t, 90, 0.08f, 0.26f, alpha(VIOLET, 0.6f * shown));
        shades(stage, t, shown);
        rift(stage, t);
        int here = -1;
        while (here < JUMPS.length - 1 && t >= JUMPS[here + 1][0]) here++;
        for (int i = 1; i <= here; i++) jump(stage, t, i);
        float whole = smooth(t, WHOLE - 0.1f, WHOLE + 0.3f) * (1 - smooth(t, OUT, OUT + 0.5f));
        circle(stage, 0, 25, -8, 27 * whole + 0.01f, -t * 0.4f, alpha(VIOLET, 0.5f * whole));
        stage.glow(stage.lightBehind, 0, 25, -8, 46, alpha(0xFF6A28D0, 0.45f * whole));
        if (here >= 0) scroll(stage, t, here, whole);
        burst(stage, 0, 25, 4, t - WHOLE, 1, 150, 120, 8, 0.7f, 0xFFF4E4FF, 0xFF5A1AB8, 2);
        stage.flash(alpha(0xFFD0A0FF, 0.45f * kick(t, WHOLE, 8)));
        title(stage, label, "SHADOW WARP SCROLL", t, TITLE, OUT + 0.4f, 0xFFF4E8FF, 0xFF6A2AD8, Leave.FLICKER);
    }

    /** Tall figures at the back. Only their eyes are bright. */
    private void shades(Stage stage, float t, float shown) {
        for (int i = 0; i < 7; i++) {
            float at = 0.9f + 0.22f * i;
            float there = smooth(t, at, at + 0.4f) * shown;
            // Now and then one is somewhere else.
            int moved = (int) (t * 1.3f + hash(i, 1, 1) * 9);
            float px = (i - 3) * 23 + 10 * (hash(i, moved, 2) - 0.5f);
            float pz = -34 - 12 * hash(i, moved, 3);
            float since = (t * 1.3f + hash(i, 1, 1) * 9) % 1;
            float blink = Math.min(1, Math.min(since, 1 - since) * 14);
            stage.place(px, -2, pz, -px * 0.012f, 0, 0, 0.82f + 0.2f * hash(i, 2, 1));
            show(stage, shade, 0.1f, cube -> {
                if (colour == VIOLET) {
                    glow = 1;
                    colour = alpha(0xFFE8B8FF, there);
                } else colour = alpha(colour, 0.86f * there * blink);
                if (blink < 1) x *= 0.3f + 0.7f * blink;
            });
        }
        stage.still();
    }

    /** A dark opening with light that turns around it. */
    private static void rift(Stage stage, float t) {
        float first = pop(t, RIFT, RIFT + 0.8f) * (1 - smooth(t, 2.7f, 3.2f));
        float again = pop(t, OUT, OUT + 0.6f) * (1 - smooth(t, OUT + 1.1f, OUT + 1.5f));
        float open = Math.max(first, again);
        if (open <= 0.01f) return;
        stage.place(0, 25, -16, 0, 0, 0, 1);
        stage.glow(stage.lightBehind, 0, 0, 0, 40 * open, alpha(0xFF7A30E0, 0.55f * open));
        float size = stage.project(0, 0, 0);
        float cx = stage.x;
        float cy = stage.y;
        stage.rings(stage.solid, cx, cy, size * 13 * open, size * 21 * open, new float[] {0, 0.86f, 1.05f}, new float[] {1, 1, 0}, 0xFF05010C);
        for (int arm = 0; arm < 5; arm++) {
            float px = 0;
            float py = 0;
            for (int i = 0; i <= 26; i++) {
                float share = i / 26f;
                float angle = arm * (float) Math.TAU / 5 + share * 4.2f - t * 2.6f;
                float nx = cos(angle) * 14.5f * share * open;
                float ny = sin(angle) * 23 * share * open;
                int colour = alpha(blend(0xFF5A1AC0, 0xFFE8C0FF, share), 0.75f * share * open);
                if (i > 0) stage.line(stage.light, px, py, 0, nx, ny, 0, 0.7f, 0.9f, colour, colour);
                px = nx;
                py = ny;
            }
        }
        stage.still();
        pull(stage, 0, 25, -14, again > 0 ? t : -t + 40, 90, 34, 0.5f, alpha(VIOLET, 0.8f * open));
    }

    /** The streak from the last place, and the shadow that stays there for a moment. */
    private void jump(Stage stage, float t, int i) {
        float since = t - JUMPS[i][0];
        float[] from = JUMPS[i - 1];
        float[] to = JUMPS[i];
        if (since < 0.3f) {
            float fade = 1 - since / 0.3f;
            stage.line(stage.light, from[1], from[2], from[3], to[1], to[2], to[3], 5 * fade, 8 * fade, alpha(VIOLET, 0.25f * fade), alpha(VIOLET, 0.6f * fade));
            stage.line(stage.light, from[1], from[2], from[3], to[1], to[2], to[3], 0.5f * fade, 1.2f * fade, alpha(0xFFFFFFFF, 0.3f * fade), alpha(0xFFFFFFFF, 0.9f * fade));
        }
        burst(stage, to[1], to[2], to[3], since, 0.6f, 40, 60, 0, 0.6f, 0xFFF0DCFF, 0xFF5A1AB8, i + 5);
        // All shadows go to the middle in the end.
        float join = slow(t, JUMPS[JUMPS.length - 1][0] + 0.05f, WHOLE);
        if (i < 2 || join >= 1) return;
        stage.place(from[1] * (1 - join), mix(from[2], 25, join), from[3] * (1 - join), 0.25f * sin(i * 2), 0, 0.05f * i * (1 - join), 0.92f);
        show(stage, scroll, 0.3f, cube -> {
            colour = alpha(blend(0xFF12081F, 0xFF5A2AA8, colour == INK ? 1 : 0.25f), 0.5f);
            z += sin(scroll.y[cube] * 0.4 + t * 5);
        });
        stage.still();
    }

    private void scroll(Stage stage, float t, int here, float whole) {
        float[] place = JUMPS[here];
        float came = quick(t, place[0], place[0] + 0.18f);
        float next = here < JUMPS.length - 1 ? smooth(t, JUMPS[here + 1][0] - 0.08f, JUMPS[here + 1][0]) : 0;
        float swallowed = slow(t, OUT + 0.3f, OUT + 1.15f);
        if (swallowed >= 1) return;
        float real = smooth(t, WHOLE - 0.05f, WHOLE + 0.15f);
        float size = (here == 0 ? came * 0.9f : 0.55f + 0.45f * came) * 1.05f * (1 - 0.95f * swallowed);
        stage.place(place[1], place[2] + sin(t * 2) * 0.7f * whole, mix(place[3], -14, swallowed), 0.3f * sin(t * 0.9) + swallowed * 5, 0, swallowed * 4, size);
        float narrow = Math.max(0.06f, (here == 0 ? 1 : came) * (1 - next));
        unroll(stage, t, real, narrow, whole);
        // Two shadows stay with it.
        for (int side = -1; side <= 1; side += 2) {
            if (whole <= 0) continue;
            float away = whole * (9 + 3 * sin(t * 1.4 + side));
            stage.place(place[1] + side * away, place[2] + sin(t * 2 - 0.8) * 1.2f, -6, 0.3f * sin(t * 0.9 - 0.4), 0, side * -0.06f, 0.98f * size);
            show(stage, scroll, 0.4f, cube -> colour = alpha(blend(0xFF1A0C2C, VIOLET, colour == INK ? 0.8f : 0.2f), 0.42f * whole));
        }
        stage.still();
    }

    private void unroll(Stage stage, float t, float real, float narrow, float whole) {
        show(stage, scroll, 0.25f, i -> {
            boolean ink = colour == INK;
            int seen = ink ? blend(INK, 0xFFE8B8FF, whole * (0.7f + 0.3f * sin(t * 6 - scroll.y[i] * 0.5))) : colour;
            if (ink) glow = 1;
            colour = blend(ink ? 0xFFB070FF : 0xFF1A0E2C, seen, real);
            x *= narrow;
            if (Math.abs(scroll.y[i]) <= 11) z += 0.5f * sin(scroll.y[i] * 0.35 + t * 2.4);
        });
    }

    @Override
    public List<Cue> cues() {
        List<Cue> cues = new ArrayList<>(List.of(cue(RIFT, SoundEvents.PORTAL_TRIGGER, 0.5, 1.2), cue(1.2, SoundEvents.ENDERMAN_STARE, 0.35, 1.2), cue(1.9, SoundEvents.PORTAL_TRAVEL, 0.25, 1.6), cue(WHOLE, SoundEvents.ENDERMAN_SCREAM, 0.5, 0.7),
            cue(WHOLE, SoundEvents.BEACON_ACTIVATE, 0.9, 1.5), cue(TITLE, SoundEvents.EVOKER_CAST_SPELL, 1, 0.8), cue(OUT, SoundEvents.PORTAL_TRIGGER, 0.5, 1.5), cue(OUT + 1.1, SoundEvents.ENDERMAN_TELEPORT, 1, 0.6)));
        for (int i = 1; i < JUMPS.length; i++) cues.add(cue(JUMPS[i][0], SoundEvents.ENDERMAN_TELEPORT, 0.8, 0.8 + i * 0.1));
        return cues;
    }
}
