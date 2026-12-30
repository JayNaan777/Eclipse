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
import java.util.Map;
import net.minecraft.sounds.SoundEvents;

/** The drops of the Lernaean Hydra: many heads out of one swamp, and one of them cannot die. */
abstract class HydraScene extends StarfallScene {
    static final int VENOM = 0xFF8CF04A;
    private static final int EYE = 0xFFFFC83A;
    private static final int SWAMP = 0xFF6E8A5E;
    private static final Voxels.Paint SKIN = (x, y, z) -> bright(blend(0xFF1E5A56, 0xFF3E8F6A, noise(x * 0.3f + 9, y * 0.3f + 9, z * 0.3f + 9)), 0.75f + 0.45f * hash(x, y, z));
    private static final Voxels.Paint GILDED = (x, y, z) -> bright(blend(0xFFB8861E, 0xFFFFD84A, noise(x * 0.3f + 9, y * 0.3f + 9, z * 0.3f + 9)), 0.8f + 0.4f * hash(x, y, z));
    /** Where the heads are when nothing happens. The one in the middle is the last. */
    static final float[][] HEADS = {{-40, 26, -14}, {40, 28, -14}, {-23, 44, -22}, {24, 46, -22}, {0, 40, -10}};

    private final Voxels link = link(SKIN, 0xFFB8D88A, 0xFF17403E);
    private final Voxels goldLink = link(GILDED, 0xFFFFF0B0, 0xFFFFE27A);
    private final Maw maw = maw(SKIN, 0xFF8A2A4A, EYE, 0xFFD8D0A8, true);
    final Maw golden = maw(GILDED, 0xFF8A2A4A, 0xFFFF5A3A, 0xFFFFF0B0, true);

    private HydraScene(String name, double title, double out, double end, int top, int bottom, Leave leave) {
        super(name, title, out, end, top, bottom, leave);
    }

    /** One neck, from the water to a head that looks at you. Cut is how much of it is gone, from the top. */
    void neck(Stage stage, float t, int i, float[] head, float up, float open, float cut, boolean gold) {
        float hx = head[0] + 2.4f * sin(t * 1.5 + i * 2);
        float hy = mix(-30, head[1] + 1.8f * sin(t * 1.9 + i * 1.3), up);
        float hz = head[2];
        float rootX = head[0] * 0.25f;
        Way way = share -> {
            float a = share;
            // Out of the water, back, and forward again with the head.
            float bend = 16 * sin(a * Math.PI * 1.15) * (1 - 0.4f * a);
            return new float[] {mix(rootX, hx, smooth(a, 0, 1)) + 1.4f * sin(t * 2 + a * 6 + i), mix(-6, hy, a) + 2 * sin(a * Math.PI), mix(-34, hz, a * a) - bend + 5 * Math.max(0, a - 0.9f) / 0.1f};
        };
        if (cut >= 1) return;
        body(stage, gold ? goldLink : link, 26, 1.35f, 1.1f, 0.12f, way, cube -> {
            if (along > 1 - cut) half = 0;
            else if (cut > 0 && along > 0.94f - cut) {
                colour = 0xFFC83A4A;
                glow = 0.4f;
            }
        });
        if (cut > 0) return;
        float[] at = way.at(1);
        stage.place(at[0], at[1], at[2], -0.012f * hx + 0.1f * sin(t * 1.4 + i), 0.1f + 0.1f * sin(t * 1.7 + i), 0, 1.45f);
        bite(stage, gold ? golden : maw, open, 0.16f, gold ? 0xFFFF5A3A : EYE, cube -> {});
    }

    /** Black water with rings on it. */
    void swamp(Stage stage, float t) {
        floor(stage, SWAMP);
        stage.wave(stage.back, 0.1f, 0.1f, 40, alpha(0xFF0E2A1E, 0.8f * shown));
        for (int i = 0; i < 3; i++) {
            float share = (t * 0.4f + i / 3f) % 1;
            stage.wave(stage.lightBehind, 0.3f, 6 + 34 * share, 2.4f, alpha(0xFF6FD08A, 0.3f * (1 - share) * shown));
        }
        for (int i = 0; i < 34; i++) {
            float way = (hash(i, 1, 160) + t * 0.5f) % 1;
            float angle = (float) Math.TAU * hash(i, 2, 160);
            float far = 38 * hash(i, 3, 160);
            stage.cube(cos(angle) * far, 0.4f + 5 * way, sin(angle) * far * 0.8f, 0.9f * way * (1 - slow(way, 0.8f, 1)), 0, alpha(VENOM, 0.6f * shown), 0.5f, Stage.ALL);
        }
    }

    /** Scale lies on scale; one of them comes loose. */
    static final class Scale extends HydraScene {
        private static final float LOOSE = 0.75f;
        private final Voxels small = new Voxels().picture(1, Map.of('a', 0xFF2E7A68, 'b', 0xFF4FB08A, 'c', 0xFF1C4A46), ".aaa.", "abbba", "abbba", "aabaa", "caaac", ".cac.", "..c..").done();
        private final Voxels scale = new Voxels();

        Scale() {
            super("LERNAEAN SCALE", 0.45, 2.7, 3.6, 0xFFF0FFF4, 0xFF3FC08A, Leave.CUT);
            for (int x = -12; x <= 12; x++) for (int y = -15; y <= 13; y++) {
                float wide = y > 0 ? 12 * (float) Math.sqrt(1 - y / 13.5f * (y / 13.5f)) : 12 * (1 - (float) Math.pow(-y / 15.5f, 1.7));
                if (Math.abs(x) > wide) continue;
                boolean rim = Math.abs(x) > wide - 1.8f;
                int arch = Math.round(3.2f * (1 - x * x / 150f));
                int argb = rim ? 0xFFE8D88A : bright(blend(0xFF1E6A60, 0xFF6FE0A8, (y + 15) / 28f), (int) Math.hypot(x * 1.15, y - 15) % 5 == 0 ? 0.68f : 1);
                scale.put(x, y, arch, argb).put(x, y, arch - 1, bright(argb, 0.6f));
            }
            scale.done();
        }

        @Override
        void act(Stage stage, float t) {
            look(stage, t, 0.1f * sin(t * 1.4), 0, 94, 25, 0.008f * kick(t, LOOSE, 7));
            for (int row = 0; row < 7; row++) for (int column = -6; column <= 6; column++) {
                if (row == 3 && column == 0 && t > LOOSE) continue;
                float cx = (column + (row % 2) * 0.5f) * 10.4f;
                float cy = 56 - row * 8;
                float far = (float) Math.hypot(cx, cy - 32);
                float in = pop(t, far * 0.007f, 0.35f + far * 0.007f);
                float since = t - LOOSE - 0.25f - far * 0.006f - 0.12f * hash(row, column, 1);
                float lift = clamp(sin(t * 7 - far * 0.16) * 2 - 1);
                float fall = Math.max(0, since);
                if (in <= 0 || fall > 1) continue;
                stage.place(cx + fall * cx * 0.8f, cy - 90 * fall * fall + 12 * fall, -14 + row * 0.7f + 2.5f * lift + 30 * fall, fall * 5 * (hash(row, column, 2) - 0.5f), -0.3f - 0.5f * lift - 5 * fall, fall * 4 * (hash(row, column, 3) - 0.5f), 2 * in * (1 - slow(fall, 0.4f, 1)));
                show(stage, small, 0.15f + 0.4f * lift, cube -> colour = alpha(colour, 0.95f * shown));
            }
            stage.still();
            prize(stage, scale, t, LOOSE, 31, 1.1f, sway(t) + 6.283f * (1 - quick(t, LOOSE, LOOSE + 0.9f)), 0xFF5FE0A8, i -> {
                float gleam = clamp(1 - Math.abs(scale.x[i] + scale.y[i] - (t * 44) % 90 + 40) / 5);
                colour = blend(colour, 0xFFFFFFFF, 0.8f * gleam);
                glow = Math.max(glow, gleam);
            });
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.05, SoundEvents.TURTLE_EGG_CRACK, 0.8, 0.6), cue(0.3, SoundEvents.TURTLE_EGG_CRACK, 0.8, 0.8), cue(LOOSE, SoundEvents.SHIELD_BREAK, 0.7, 1.3), cue(LOOSE + 0.35, SoundEvents.DEEPSLATE_TILES_BREAK, 1, 0.8), cue(LOOSE + 0.5, SoundEvents.PLAYER_LEVELUP, 0.6, 1.5), cue(2.7, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.8));
        }
    }

    /** Head after head falls to your blade. The golden one falls last, and it still snaps at you. */
    static final class Head extends HydraScene {
        private static final float[] CUTS = {1.3f, 1.65f, 2, 2.35f, 3.1f};
        private static final float RISE = 3.9f;
        private static final int BLADE = 0xFFD8F8FF;

        Head() {
            super("IMMORTAL HEAD", 4.3, 8.2, 9.4, 0xFFFFFBE0, 0xFFE8A41E, Leave.CUT);
        }

        @Override
        void act(Stage stage, float t) {
            float up = quick(t, 0.1f, 1.1f);
            look(stage, t, 0.12f * sin(t * 0.8), 0.07f, 112, 27, 0.022f * kicks(t, 9, CUTS) + 0.02f * kick(t, RISE, 6));
            sky(stage, t, VENOM);
            swamp(stage, t);
            stage.glow(stage.lightBehind, 0, 34, -48, 58, alpha(0xFF2F8A6A, 0.45f * shown));
            for (int i = 0; i < 5; i++) {
                float since = t - CUTS[i];
                float cut = since < 0 ? 0 : 0.12f + 0.9f * smooth(since, 0.3f, 1.3f);
                float open = 0.35f + 0.3f * sin(t * 3 + i * 1.7) + 0.5f * smooth(t, CUTS[i] - 0.4f, CUTS[i]);
                neck(stage, t, i, HEADS[i], up, open, cut, i == 4);
                if (since <= 0) continue;
                float[] at = HEADS[i];
                burst(stage, at[0], at[1], at[2] + 4, since, 0.8f, 70, 80, 30, 0.8f, 0xFFFFFFFF, i == 4 ? GOLD : VENOM, 161 + i);
                float fade = clamp(1 - since / 0.28f);
                float across = 0.5f + at[0] / 150;
                float high = 0.5f - (at[1] - 27) / 90;
                float lean = i % 2 == 0 ? 0.2f : -0.2f;
                stage.slash(stage.light, across - 0.34f, high - lean, across + 0.34f, high + lean, 0.04f * fade, alpha(BLADE, 0.8f * fade));
                stage.slash(stage.light, across - 0.34f, high - lean, across + 0.34f, high + lean, 0.011f * fade, alpha(0xFFFFFFFF, fade));
                if (i == 4) continue;
                // The head turns over and falls into the water.
                float py = at[1] + 14 * since - 52 * since * since;
                if (py > -8) {
                    stage.place(at[0] * (1 + 0.5f * since), py, at[2] + 8 * since, since * 3, 0, since * (at[0] < 0 ? 5 : -5), 1.45f);
                    bite(stage, maw(), 0.7f, 0.16f, EYE, cube -> {});
                }
                float splash = since - 0.98f;
                rubble(stage, at[0] * 1.5f, 1, at[2] + 8, splash, 0.9f, 26, 22, 30, 0.8f, k -> alpha(0xFF3F9A6A, 0.9f), 0.3f, 166 + i);
            }
            float last = t - CUTS[4];
            if (last > 0 && t < RISE) {
                // The last one stops in the air.
                float stop = smooth(last, 0, 0.7f);
                stage.glow(stage.light, 0, 40 - 10 * stop, 4, 26, alpha(GOLD, 0.4f * stop));
                stage.place(0, 40 + 6 * sin(stop * Math.PI) - 10 * stop, mix(-6, 14, stop), 6.283f * stop, 0, 0, mix(1.45f, 1.75f, stop));
                bite(stage, golden, 0.5f * (1 - stop), 0.3f, 0xFFFF5A3A, cube -> {});
            }
            stage.flash(alpha(0xFFFFF4D0, 0.35f * kick(t, CUTS[4], 7)));
            trophy(stage, t);
        }

        /** Two models at once, so it does by itself what prize() does. */
        private void trophy(Stage stage, float t) {
            if (t < RISE) return;
            float left = 1 - slow(t, out, out + 0.4f);
            float cy = 30 + 1.2f * sin(t * 1.7);
            // It blinks, and bites twice.
            float snap = 0;
            for (float at : new float[] {5.3f, 5.65f, 7.1f}) snap += smooth(t, at - 0.18f, at - 0.05f) * (1 - smooth(t, at, at + 0.06f));
            boolean blink = t % 1.9f < 0.13f;
            stage.glow(stage.lightBehind, 0, cy, -4, 44, alpha(GOLD, 0.5f * left));
            stage.rays(0, cy, -6, 66 * left * smooth(t, RISE, RISE + 0.4f), t * 0.25f, alpha(GOLD, 0.26f));
            if (left > 0.01f) {
                stage.place(0, cy, 14 + 5 * snap, sway(t), 0.05f * sin(t * 2.1), 0.05f * sin(t * 1.3), 1.75f * left * (1 + 0.12f * kick(t, RISE, 6)));
                bite(stage, golden, snap, 0.35f, 0xFFFF5A3A, i -> {
                    if (blink && glow == 1) {
                        colour = 0xFF9A7018;
                        glow = 0.2f;
                    }
                });
            }
            burst(stage, 0, cy, 14, t - RISE, 1, 130, 110, 8, 0.9f, 0xFFFFFFFF, GOLD, 172);
            shock(stage, t, RISE, 0.9f, 80, 10, GOLD);
            for (float at : new float[] {5.3f, 5.65f, 7.1f}) burst(stage, 0, cy - 3, 34, t - at, 0.4f, 16, 40, 14, 0.5f, 0xFFFFFFFF, 0xFFFFE27A, 173);
            float gone = t - out - 0.3f;
            if (gone > 0 && gone < 0.6f) star(stage, 0, cy + 380 * gone * gone, 14, 8 * (1 - gone), 0xFFFFF0B0);
            burst(stage, 0, cy, 14, gone, 0.6f, 60, 80, 4, 0.6f, 0xFFFFFFFF, GOLD, 174);
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.1, SoundEvents.GENERIC_SPLASH, 0.8, 0.6), cue(0.3, SoundEvents.ENDER_DRAGON_GROWL, 0.6, 1.4), cue(CUTS[0], SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.8), cue(CUTS[0], SoundEvents.PLAYER_ATTACK_CRIT, 1, 0.8), cue(CUTS[1], SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.9), cue(CUTS[2], SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1),
                cue(CUTS[3], SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.1), cue(2.3, SoundEvents.GENERIC_SPLASH, 0.6, 0.9), cue(2.7, SoundEvents.GENERIC_SPLASH, 0.6, 1), cue(CUTS[4], SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.6), cue(CUTS[4], SoundEvents.TRIDENT_HIT, 1, 0.7), cue(CUTS[4] + 0.1, SoundEvents.ENDER_DRAGON_HURT, 0.8, 1.2),
                cue(RISE, SoundEvents.TOTEM_USE, 0.6, 1), cue(5.3, SoundEvents.PHANTOM_BITE, 1, 0.8), cue(5.65, SoundEvents.PHANTOM_BITE, 1, 0.9), cue(7.1, SoundEvents.PHANTOM_BITE, 1, 0.7), cue(8.3, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.2));
        }
    }

    Maw maw() {
        return maw;
    }

    /** One head comes right at you. When you see again, you hold its fang. */
    static final class Fang extends HydraScene {
        private static final float LUNGE = 1.7f;
        private static final float BITE = 2.25f;
        private static final float FREE = 3;
        private final Voxels fang = new Voxels();

        Fang() {
            super("FANG OF LERNA", 3.7, 7.7, 8.9, 0xFFFBFFE8, 0xFF7AE03A, Leave.FALL);
            for (int i = 0; i <= 38; i++) {
                float share = i / 38f;
                float cx = 7 * sin(share * 2.2) - 4;
                float cy = 17 - 36 * share;
                float thick = 5 * (1 - (float) Math.pow(share, 1.5)) + 0.4f;
                fang.ball(cx, cy, 0, thick, 1, thick * 0.8f, (x, y, z) -> y > 14 ? bright(0xFFB04A5A, 0.8f + 0.3f * hash(x, y, z)) : bright(blend(0xFFFFFBEA, 0xFFD8C890, clamp((y + 4) / 18f)), 0.88f + 0.16f * hash(x, y / 2, z)));
                // A channel for the venom.
                if (i > 8 && i < 34) fang.put(Math.round(cx), Math.round(cy), Math.round(thick * 0.8f), VENOM);
            }
            fang.done();
        }

        /** Rows of teeth above and below, as big as the screen. */
        private static void teeth(Stage stage, float shut, float fade) {
            float w = stage.width;
            float h = stage.height;
            // The gums first, so that all teeth lie on them.
            for (int row = 0; row < 4; row++) {
                boolean above = row % 2 == 0;
                float edge = above ? h * (0.5f * shut - 0.32f * (1 - shut)) : h * (1 - 0.5f * shut + 0.32f * (1 - shut));
                if (row < 2) {
                    int gum = alpha(0xFF6A1A2E, fade);
                    int deep = alpha(0xFF1E0610, fade);
                    float back = above ? 0 : h;
                    stage.text.quad(0, back, w, back, w, edge, 0, edge, deep, deep, gum, gum, 0);
                    continue;
                }
                for (int i = 0; i < 9; i++) {
                    float middle = w * (i + (above ? 0.5f : 0)) / 8.5f;
                    float wide = w * 0.052f;
                    float size = h * (i % 3 == 1 ? 0.3f : 0.2f) * (above ? 1 : -1);
                    int pale = alpha(0xFFFFFBEA, fade);
                    int dark = alpha(0xFFB8A878, fade);
                    stage.text.quad(middle - wide, edge, middle, edge, middle, edge + size, middle, edge + size, dark, pale, pale, pale, 0);
                    stage.text.quad(middle, edge, middle + wide, edge, middle, edge + size, middle, edge + size, pale, dark, pale, pale, 0);
                }
            }
        }

        @Override
        void act(Stage stage, float t) {
            float up = quick(t, 0.1f, 1.1f);
            float lunge = slow(t, LUNGE, BITE);
            look(stage, t, 0.1f * sin(t * 0.9), 0.05f, 110, 28, 0.004f + 0.05f * kick(t, BITE, 5) + 0.02f * kick(t, FREE, 6));
            sky(stage, t, VENOM);
            swamp(stage, t);
            stage.glow(stage.lightBehind, 0, 34, -48, 58, alpha(0xFF3F9A3A, 0.45f * shown));
            float hurt = smooth(t, FREE - 0.1f, FREE + 0.6f);
            for (int i = 0; i < 5; i++) {
                float[] at = HEADS[i];
                float back = i == 4 ? smooth(t, LUNGE - 0.5f, LUNGE) * (1 - smooth(t, LUNGE, LUNGE + 0.2f)) : 0;
                float[] head = i == 4 ? new float[] {0, mix(at[1] + 8 * back, 28, lunge) + 6 * hurt, mix(at[2] - 12 * back, 74, lunge * (1 - hurt)) - 26 * hurt} : new float[] {at[0], at[1], at[2] - 14 * hurt};
                neck(stage, t, i, head, up, i == 4 ? mix(0.2f, 1.3f, smooth(t, LUNGE, BITE - 0.15f)) * (1 - 0.7f * hurt) : 0.3f + 0.25f * sin(t * 3 + i * 1.7), 0, false);
            }
            if (t > BITE - 0.14f && t < FREE + 0.3f) teeth(stage, smooth(t, BITE - 0.14f, BITE) * (1 - quick(t, FREE - 0.12f, FREE + 0.12f)), 1 - smooth(t, FREE + 0.05f, FREE + 0.25f));
            // You hit back from inside the mouth.
            for (int i = 0; i < 2; i++) {
                float since = t - FREE + 0.25f - 0.12f * i;
                float fade = since < 0 ? 0 : clamp(1 - since / 0.3f);
                stage.slash(stage.text, 0.05f + 0.9f * i, 0.1f, 0.95f - 0.9f * i, 0.9f, 0.03f * fade, alpha(0xFFF0FFD8, fade));
            }
            burst(stage, 0, 30, 14, t - FREE, 1.1f, 160, 130, 14, 1, 0xFFFFFFFF, VENOM, 180);
            shock(stage, t, FREE, 0.9f, 90, 12, VENOM);
            prize(stage, fang, t, FREE, 30, 1.05f, sway(t) + 9.4f * (1 - quick(t, FREE, FREE + 0.8f)), VENOM, i -> {
                if (colour == VENOM) glow = 0.7f + 0.3f * sin(fang.y[i] * 0.4 + t * 7);
            });
            // Venom drips from its point.
            for (int i = 0; i < 4 && t > FREE + 0.8f && t < out; i++) {
                float since = (t * 1.1f + i * 0.25f) % 1;
                float py = 10 - 34 * since * since;
                if (py > 0.5f) stage.cube(1.5f, py, 14, 0.9f * Math.min(1, since * 5), 0, VENOM, 0.8f, Stage.ALL);
                float ring = clamp((since - 0.55f) / 0.45f);
                stage.place(1.5f, 0, 14, 0, 0, 0, 1);
                if (ring > 0) stage.wave(stage.lightBehind, 0.4f, 1 + 10 * ring, 1.4f, alpha(VENOM, 0.8f * (1 - ring)));
                stage.still();
            }
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.1, SoundEvents.GENERIC_SPLASH, 0.8, 0.6), cue(0.3, SoundEvents.ENDER_DRAGON_AMBIENT, 0.7, 1.3), cue(LUNGE - 0.4, SoundEvents.SPIDER_AMBIENT, 1, 0.4), cue(LUNGE, SoundEvents.ENDER_DRAGON_GROWL, 0.9, 1.5), cue(BITE, SoundEvents.PHANTOM_BITE, 1, 0.5), cue(BITE, SoundEvents.EVOKER_FANGS_ATTACK, 1, 0.6),
                cue(FREE - 0.25, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.8), cue(FREE - 0.13, SoundEvents.PLAYER_ATTACK_CRIT, 1, 0.9), cue(FREE, SoundEvents.POINTED_DRIPSTONE_BREAK, 1, 0.6), cue(FREE + 0.05, SoundEvents.ENDER_DRAGON_HURT, 0.9, 1.3), cue(FREE + 0.1, SoundEvents.TOTEM_USE, 0.6, 1.2),
                cue(4.6, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 1, 0.8), cue(5.6, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 1, 0.9), cue(6.6, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 1, 0.8), cue(7.8, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.2));
        }
    }

    /** Heads out of nothing but venom rise from the swamp and drown in each other. */
    static final class Dye extends HydraScene {
        private static final float DROWN = 2.1f;
        private static final float DONE = 3.2f;
        private static final int[] COLOURS = {0xFF8CF04A, 0xFF2FB87A, 0xFF1E8FA0, 0xFFD8FF6A, 0xFF3AD0A0};
        private final Voxels dye = dye();

        Dye() {
            super("HYDRA DYE", 3.6, 7.6, 8.8, 0xFFF4FFE0, 0xFF3FC07A, Leave.FALL);
        }

        @Override
        void act(Stage stage, float t) {
            look(stage, t, mix(-0.2f, 0.15f, smooth(t, 0, 8)), 0.1f, 108, 26, 0.03f * kick(t, DONE, 5));
            sky(stage, t, VENOM);
            swamp(stage, t);
            stage.glow(stage.lightBehind, 0, 30, -40, 60, alpha(0xFF3FB04A, 0.45f * shown));
            float drown = slow(t, DROWN, DONE);
            for (int i = 0; i < 5 && t < DONE; i++) {
                float up = pop(t, 0.2f + 0.16f * i, 0.9f + 0.16f * i);
                float[] at = HEADS[i];
                float angle = drown * 4;
                float hx = at[0] * (1 - drown);
                float cx = hx * cos(angle);
                float cz = -14 + (at[2] + 14) * (1 - drown) + hx * sin(angle);
                float hy = mix(mix(-12, at[1], up), 28, drown);
                int paint = COLOURS[i];
                // A column of drops that never stand still.
                for (int k = 0; k < 90; k++) {
                    float way = (hash(k, i, 190) + t * 0.6f) % 1;
                    float wide = (3.2f - 1.2f * way) * (0.4f + 0.6f * hash(k, i, 191));
                    float round = (float) Math.TAU * hash(k, i, 192) + way * 6;
                    stage.cube(mix(at[0] * 0.3f * (1 - drown), cx, way) + cos(round) * wide + 3 * sin(way * 5 + t * 2 + i), way * hy, mix(-26, cz, way) + sin(round) * wide, 1.3f * Math.min(1, up) * (1.1f - 0.4f * way), 0, alpha(blend(paint, 0xFF0E4A3A, 0.4f * (1 - way)), 0.85f * shown), 0.55f, Stage.ALL);
                }
                stage.place(cx, hy + 2 * sin(t * 2.2 + i), cz, -0.012f * cx + drown * 6, 0.1f, 0, 1.45f * Math.min(1, up) * (1 - 0.6f * drown));
                bite(stage, maw(), 0.45f + 0.35f * sin(t * 3 + i * 1.7), 0.5f, EYE, cube -> {
                    if (glow == 1) return;
                    float shade = (colour >> 8 & 255) / 255f;
                    colour = alpha(bright(paint, 0.4f + 1.1f * shade), 0.9f);
                    y += 0.5f * sin(z * 0.8 + t * 9);
                });
            }
            float ball = smooth(t, DROWN + 0.3f, DONE) * (t < DONE ? 1 : 0);
            stage.glow(stage.light, 0, 29, 4, 20 * ball + 0.01f, alpha(VENOM, 0.7f * ball));
            if (ball > 0) pull(stage, 0, 29, 4, t, 90, 40, 0.9f, alpha(VENOM, ball));
            splash(stage, 30, t - DONE, 193, COLOURS);
            stage.flash(alpha(0xFFE8FFD0, 0.4f * kick(t, DONE, 6)));
            shock(stage, t, DONE, 1, 100, 14, VENOM);
            prize(stage, dye, t, DONE, 30, 1, sway(t), VENOM, i -> flow(t, COLOURS));
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.1, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 0.6, 0.7), cue(0.3, SoundEvents.SLIME_SQUISH, 1, 0.5), cue(0.55, SoundEvents.SLIME_SQUISH, 1, 0.6), cue(0.8, SoundEvents.SLIME_SQUISH, 1, 0.7), cue(1.1, SoundEvents.SPIDER_AMBIENT, 1, 0.4), cue(DROWN, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 1, 0.8),
                cue(DONE, SoundEvents.GENERIC_SPLASH, 1, 0.7), cue(DONE, SoundEvents.SLIME_BLOCK_BREAK, 1, 0.6), cue(DONE + 0.1, SoundEvents.TOTEM_USE, 0.6, 1.3), cue(DONE + 0.5, SoundEvents.DYE_USE, 1, 0.8), cue(7.7, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.2));
        }
    }
}
