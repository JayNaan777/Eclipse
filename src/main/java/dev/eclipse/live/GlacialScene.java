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

/** The drops of the Glacial Dragon: what the ice has kept, and what it lets go. */
abstract class GlacialScene extends DragonStory {
    private GlacialScene(Look look, double got, Leave leave) {
        super(look, got, leave, scales(0xFF5AB4D8), 0xFF0A1420, 0xFFF0FCFF, 0xFF8AD4F0, 0xFF3A7AA8);
    }

    // ---- What they drop ----

    /** Grey, and open above. Inside it is as dark as the deepest ice. */
    static Voxels heart() {
        Voxels heart = new Voxels().box(-8, -8, -8, 7, 5, 7, (x, y, z) -> y == 5 && Math.abs(x + 0.5f) < 7 && Math.abs(z + 0.5f) < 7 ? hash(x, y, z) < 0.12f ? 0xFF7AE0FF : 0xFF101A28 : bright(blend(0xFF76858E, 0xFFB0BEC6, clamp((y + 8) / 15f)), 0.88f + 0.2f * hash(x, y, z)));
        for (int a = -8; a < 8; a++) for (int y = 6; y < 8; y++) for (int edge = -8; edge < 8; edge++) {
            if (a < -6 || a > 5 || edge < -6 || edge > 5) heart.put(a, y, edge, y == 7 ? 0xFFCFE0EA : 0xFFB0BEC6);
        }
        return heart.done();
    }

    static Voxels globe() {
        return cube((x, y, z) -> {
            if (y == 7) return bright(blend(0xFF8AC8F4, 0xFFFFFFFF, smooth(noise(x * 0.3f + 9, 3, z * 0.3f + 9), 0.4f, 0.6f)), 0.95f + 0.1f * hash(x, y, z));
            float spot = noise(x * 0.22f + 30, y * 0.22f + 30, z * 0.22f + 30);
            return bright(spot > 0.56f ? 0xFF3A88B0 : spot > 0.5f ? 0xFF7AC0DC : 0xFFE0E8EE, 0.9f + 0.15f * hash(x, y, z));
        });
    }

    /** A dragon that is a few minutes old. */
    static Voxels whelp() {
        return new Voxels().add(cube((x, y, z) -> {
            if (z == 7) {
                int side = x < 0 ? -1 - x : x;
                if (y >= 0 && y < 4 && side > 1 && side < 6) return y > 1 && side < 4 ? 0xFFFFFFFF : 0xFF081420;
                if (y < -2 && y > -7 && side < 6) return y == -3 || y == -6 ? side % 2 == 0 ? 0xFFFFFFFF : 0xFF0A2A4A : 0xFF0A2A4A;
            }
            int ice = blend(0xFF1E6AA8, 0xFF6AD0F8, clamp(0.5f + y / 16f + 0.5f * (noise(x * 0.3f + 9, y * 0.2f + 9, z * 0.3f + 9) - 0.5f)));
            return bright(y == 7 && hash(x / 2, 1, z / 2) < 0.3f ? 0xFFE8FCFF : ice, 0.88f + 0.22f * hash(x, y, z));
        }), 0, 0, 0).bar(-5, 7, -3, -7, 12, -6, 1.5f, 0.7f, (x, y, z) -> 0xFFF0FCFF).bar(4, 7, -3, 6, 12, -6, 1.5f, 0.7f, (x, y, z) -> 0xFFF0FCFF).done();
    }

    /** Northern lights in a jar with a pink lid. */
    static Voxels dyePot() {
        return cube((x, y, z) -> {
            float far = (float) Math.hypot(x + 0.5f, z + 0.5f);
            if (y > 4) return y == 7 && far < 6.5f ? far < 2.6f ? 0xFF8A7A94 : bright(blend(0xFFFFC8F4, 0xFFE02AB0, clamp(Math.abs(far - 3.6f) / 2)), 0.95f) : bright(0xFF2A1A2E, 0.8f + 0.4f * hash(x, y, z));
            float at = clamp(0.5f + 0.9f * (noise(x * 0.14f + 9, y * 0.14f + 9, z * 0.14f + 9) - 0.5f) * 2) * 3;
            int[] light = {0xFF2A62C0, 0xFF3AA8C8, 0xFF5ACCA8, 0xFF9AE0F0};
            return bright(blend(light[(int) Math.min(2, at)], light[(int) Math.min(2, at) + 1], at - (int) Math.min(2, at)), 0.9f + 0.16f * hash(x, y, z));
        });
    }

    // ---- The films ----

    /** It still beats, deep in the ice. Each beat is a crack. */
    static final class Heart extends GlacialScene {
        private static final float[] BEATS = {0.9f, 1.6f, 2.2f, 2.7f, 3.05f};
        private final Voxels block = new Voxels();

        Heart(Look look) {
            super(look, 3.4, Leave.FALL);
            for (int x = -6; x <= 6; x++) for (int y = 0; y <= 15; y++) for (int z = -5; z <= 4; z++) {
                boolean edge = Math.abs(x) + Math.abs(y - 7.5f) * 0.7f + Math.abs(z) * 0.6f > 9.4f + 1.4f * hash(x, y, z);
                if (!edge && (Math.abs(x) > 4 || y < 1 || y > 13 || Math.abs(z) > 3)) block.put(x, y, z, bright(blend(0xFF7AC8EE, 0xFFDDF6FF, noise(x * 0.4f + 9, y * 0.4f + 9, z * 0.4f + 9)), 0.85f + 0.25f * hash(x, y, z)));
            }
            block.done();
        }

        @Override
        void act(Stage stage, float t) {
            float beat = kicks(t, 6, BEATS);
            look(stage, t, mix(-0.45f, 0.15f, smooth(t, 0, got)), 0.07f, mix(116, 96, smooth(t, 0, got)), 27, 0.014f * beat + 0.035f * kick(t, got, 5));
            night(stage, t, 0.14f + 0.2f * beat);
            snow(stage, t, 90, 0.7f);
            float since = t - got;
            if (since < 0) {
                item(stage, t, 0, 24, 0, 0, 0, 0.8f * (1 + 0.14f * beat), i -> {
                    colour = blend(colour, 0xFF8AF0FF, 0.5f * beat);
                    glow = 0.4f + 0.6f * beat;
                });
                stage.glow(stage.light, 0, 24, 10, 16 + 20 * beat, alpha(0xFF6AE0FF, 0.25f + 0.5f * clamp(beat)));
            }
            if (since < 1.5f) {
                stage.place(0, 0, 0, 0, 0, 0, 3.1f);
                show(stage, block, 0.25f, i -> {
                    // The cracks run on with each beat.
                    float crack = Math.abs(noise(x * 0.33f + 40, y * 0.33f + 40, z * 0.33f + 40) - 0.5f);
                    float run = 0.022f * kicksSoFar(t);
                    boolean open = crack < run;
                    colour = alpha(open ? 0xFFFFFFFF : colour, (open ? 0.85f : 0.34f) * shown);
                    glow = open ? 0.5f + 0.5f * clamp(beat) : 0.25f;
                    apart(i, since, 14, 600);
                });
                stage.still();
            }
            for (int i = 0; i < BEATS.length; i++) {
                shock(stage, t, BEATS[i], 0.7f, 60 + 8 * i, 8, look.light());
                rubble(stage, 0, 30, 14, t - BEATS[i], 1, 14, 26, 10, 0.9f, k -> 0xFFBFEBFF, 0.4f, 601 + i);
            }
            burst(stage, 0, 26, 8, since, 1, 130, 130, 24, 1, 0xFFFFFFFF, look.light(), 607);
            prize(stage, t);
        }

        private static float kicksSoFar(float t) {
            float all = 0;
            for (float at : BEATS) all += smooth(t, at, at + 0.1f);
            return all;
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(BEATS[0], SoundEvents.WARDEN_HEARTBEAT, 1, 0.8), cue(BEATS[0] + 0.05, SoundEvents.GLASS_HIT, 0.6, 0.6), cue(BEATS[1], SoundEvents.WARDEN_HEARTBEAT, 1, 0.9), cue(BEATS[1] + 0.05, SoundEvents.TURTLE_EGG_CRACK, 1, 0.7), cue(BEATS[2], SoundEvents.WARDEN_HEARTBEAT, 1, 1), cue(BEATS[2] + 0.05, SoundEvents.TURTLE_EGG_CRACK, 1, 0.9), cue(BEATS[3], SoundEvents.WARDEN_HEARTBEAT, 1, 1.1), cue(BEATS[3] + 0.05, SoundEvents.TURTLE_EGG_CRACK, 1, 1.1), cue(BEATS[4], SoundEvents.WARDEN_HEARTBEAT, 1, 1.2),
                cue(got, SoundEvents.GLASS_BREAK, 1, 0.5), cue(got + 0.05, SoundEvents.PLAYER_HURT_FREEZE, 0.8, 0.7));
        }
    }

    /** A quiet little village under glass. Then somebody shakes it. */
    static final class Globe extends GlacialScene {
        private static final float SHAKE = 1.2f;
        private final Voxels glass = new Voxels();
        private final Voxels village = new Voxels();

        Globe(Look look) {
            super(look, 3.6, Leave.BLOW);
            for (int x = -15; x <= 15; x++) for (int y = -15; y <= 15; y++) for (int z = -15; z <= 15; z++) {
                float far = (float) Math.sqrt(x * x + y * y + z * z);
                if (far <= 15 && far > 14 && y > -11) glass.put(x, y, z, 0xFFBFE8FF);
            }
            glass.done();
            village.ball(0, -14.5f, 0, 13, 3, 13, (x, y, z) -> bright(y > -14 ? 0xFFE8B84A : 0xFF6A3A22, 0.8f + 0.3f * hash(x, y, z)));
            village.ball(0, -12, 0, 10.5f, 3.4f, 10.5f, (x, y, z) -> bright(0xFFF0FAFF, 0.9f + 0.1f * hash(x, y, z)));
            // A house with a light in its window.
            village.box(-7, -9, -3, 0, -3, 3, (x, y, z) -> z == 3 && y > -8 && y < -5 && (x == -5 || x == -2) ? 0xFFFFD86A : bright(0xFF8A5A3A, 0.8f + 0.3f * hash(0, y, 1)));
            for (int up = 0; up < 5; up++) village.box(-8 + up, -2 + up, -4, 1 - up, -2 + up, 4, (x, y, z) -> bright(0xFFF4FCFF, 0.9f + 0.1f * hash(x, y, z)));
            // And a fir.
            village.box(6, -9, 1, 6, -7, 1, (x, y, z) -> 0xFF5A3A22);
            for (int up = 0; up < 9; up++) {
                int wide = 3 - up / 3 - up % 3 / 2;
                for (int x = -wide; x <= wide; x++) for (int z = -wide; z <= wide; z++) if (x * x + z * z <= wide * wide + 1) village.put(6 + x, -6 + up, 1 + z, bright(up % 3 == 2 ? 0xFFEAF8FF : 0xFF2E7A4A, 0.8f + 0.3f * hash(x, up, z)));
            }
            village.done();
        }

        @Override
        void act(Stage stage, float t) {
            float wild = smooth(t, SHAKE, SHAKE + 0.5f);
            float worse = smooth(t, SHAKE, got);
            float shaking = worse * (t < got ? 1 : 0);
            look(stage, t, 0.16f * sin(t * 0.6), 0.1f, mix(64, 86, smooth(t, 0.3f, SHAKE + 0.3f)) + 18 * smooth(t, got - 0.2f, got + 0.4f), mix(22, 28, smooth(t, 0.3f, SHAKE)), 0.006f * shaking + 0.035f * kick(t, got, 5));
            night(stage, t, 0.14f + 0.25f * worse);
            snow(stage, t, 60, 0.6f);
            float gone = 1 - slow(t, got + 0.9f, got + 1.3f);
            float since = t - got;
            float roll = shaking * 0.3f * sin(t * 21);
            float px = shaking * 9 * sin(t * 17);
            float py = 23 + shaking * 5 * Math.abs(sin(t * 15));
            if (gone > 0) {
                stage.place(px, py, 0, 0.3f * sin(t * 0.8), 0, roll, 1.35f * gone);
                show(stage, village, 0.2f, i -> {
                    if (colour == 0xFFFFD86A) glow = 1;
                    // Under the prize only the foot stays.
                    if (since > 0 && y > -12) apart(i, since, 26, 610);
                    colour = alpha(colour, shown);
                });
                for (int i = 0; i < 130 && since < 0; i++) {
                    // They fall, and once it is shaken they run in circles.
                    float fall = (hash(i, 1, 611) + t * 0.16f) % 1;
                    float angle = (float) Math.TAU * hash(i, 2, 611) + t * 9 * wild * (0.5f + hash(i, 4, 611));
                    float high = mix(13 - 23 * fall, -9 + 22 * hash(i, 3, 611) + 3 * sin(t * 9 + i), wild);
                    float room = (float) Math.sqrt(Math.max(0, 170 - high * high)) * (float) Math.sqrt(hash(i, 5, 611));
                    stage.cube(cos(angle) * room, high, sin(angle) * room, 0.42f, angle, alpha(0xFFFFFFFF, shown), 0.9f, Stage.ALL);
                }
                show(stage, glass, 0.5f, i -> {
                    float shine = clamp(1 - Math.abs(x + y * 0.8f - 14 * sin(t * 0.9)) / 3);
                    colour = alpha(blend(colour, 0xFFFFFFFF, shine), (0.1f + 0.3f * shine + 0.35f * worse * (hash(i, 1, 612) < 0.25f * worse ? 1 : 0)) * shown);
                    apart(i, since, 30, 613);
                });
                stage.still();
            }
            if (t > SHAKE + 0.9f && since < 0) {
                float near = smooth(t, SHAKE + 0.9f, got);
                item(stage, t, px, mix(py, 30, near), 4, 0, roll, 0.75f * near, i -> glow = 0.6f);
                stage.glow(stage.light, px, py, 12, 30 * near, alpha(look.light(), 0.6f * near));
            }
            burst(stage, 0, 28, 6, since, 1.1f, 220, 150, 10, 1.3f, 0xFFFFFFFF, 0xFFD0F0FF, 614);
            stage.flash(alpha(0xFFFFFFFF, 0.5f * kick(t, got, 4)));
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.2, SoundEvents.NOTE_BLOCK_CHIME, 0.7, 1.2), cue(0.5, SoundEvents.NOTE_BLOCK_CHIME, 0.7, 1.5), cue(0.8, SoundEvents.NOTE_BLOCK_CHIME, 0.7, 1.35), cue(SHAKE, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7, 1.3), cue(1.5, SoundEvents.SNOW_BREAK, 1, 1), cue(1.8, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7, 1.4), cue(2.1, SoundEvents.SNOW_BREAK, 1, 1.2), cue(2.4, SoundEvents.GLASS_HIT, 1, 1), cue(2.7, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8, 1.5), cue(3, SoundEvents.GLASS_HIT, 1, 1.3), cue(3.3, SoundEvents.TURTLE_EGG_CRACK, 1, 1.3),
                cue(got, SoundEvents.GLASS_BREAK, 1, 0.8), cue(got, SoundEvents.SNOW_PLACE, 1, 0.6));
        }
    }

    /** Its mother flies past. It wanted to be out by then. */
    static final class Whelp extends GlacialScene {
        private static final float[] CRACKS = {1, 1.7f, 2.3f};
        private static final float OPEN = 2.9f;
        private final Voxels egg = new Voxels();
        private final Voxels spike = new Voxels().bar(0, 0, 0, 0, 0, 18, 3, 0.5f, (x, y, z) -> bright(blend(0xFF4A9AC8, 0xFFE4F8FF, clamp(z / 18f)), 0.85f + 0.25f * hash(x, y, z))).done();

        Whelp(Look look) {
            super(look, 3.9, Leave.BLOW);
            for (int y = -14; y <= 17; y++) {
                float wide = 12 * (float) Math.sqrt(Math.max(0, 1 - Math.pow(y / (y < 0 ? 14.5 : 17.5), 2)));
                for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
                    float far = (float) Math.hypot(x, z);
                    if (far > wide || far < wide - 2.6f && Math.abs(y) < 12) continue;
                    boolean spot = noise(x * 0.24f + 50, y * 0.24f + 50, z * 0.24f + 50) > 0.58f;
                    egg.put(x, y, z, bright(spot ? 0xFF3A8EC8 : 0xFFCDEEFB, 0.88f + 0.2f * hash(x, y, z)));
                }
            }
            egg.done();
        }

        @Override
        void act(Stage stage, float t) {
            look(stage, t, 0.12f * sin(t * 0.6), 0.12f, mix(112, 98, smooth(t, 0.5f, OPEN)), 27, 0.012f * kicks(t, 8, CRACKS) + 0.02f * kick(t, OPEN, 6) + 0.03f * kick(t, got, 5));
            night(stage, t, 0.16f);
            snow(stage, t, 110, 0.7f);
            float pass = (t - 0.1f) / 2;
            if (pass < 1) dragon(stage, t, mix(-120, 120, pass), 58 + 6 * sin(pass * 4), -50, 1.5f, -0.1f, 0.9f, smooth(t, 0.9f, 1.1f) * (1 - smooth(t, 1.5f, 1.7f)), i -> colour = alpha(blend(colour, 0xFF16304A, 0.3f), shown));
            float gone = 1 - slow(t, out, out + 0.5f);
            for (int i = 0; i < 16; i++) {
                float angle = (float) Math.TAU * i / 16;
                float size = (0.8f + 0.5f * hash(i, 1, 620)) * (sin(angle) > 0.2f ? 0.55f : 1) * gone;
                aim(stage, cos(angle) * 21, -3, sin(angle) * 19, cos(angle) * 0.7f, 1, sin(angle) * 0.7f, Math.max(0.01f, size));
                show(stage, spike, 0.2f, c -> colour = alpha(colour, shown));
                stage.still();
            }
            float broken = (smooth(t, CRACKS[0], CRACKS[0] + 0.1f) + smooth(t, CRACKS[1], CRACKS[1] + 0.1f) + smooth(t, CRACKS[2], CRACKS[2] + 0.1f)) / 3;
            float off = t - OPEN;
            float wobble = kicks(t, 5, CRACKS) * sin(t * 32) * 0.16f;
            if (t < got + 1) {
                float left = 1 - smooth(t, got + 0.5f, got + 1);
                stage.place(0, 14, 0, 0.2f, 0, wobble, left);
                show(stage, egg, 0.22f, i -> {
                    float jag = 2 + 2.6f * Math.abs(((float) Math.atan2(z, x) * 3.2f + 20) % 2 - 1);
                    boolean above = y > jag;
                    if (Math.abs(y - jag) < 1 && hash((int) (Math.atan2(z, x) * 5 + 20), 1, 621) < broken) {
                        colour = blend(0xFF1A4A78, 0xFFFFFFFF, clamp(kicks(t, 6, CRACKS)));
                        glow = 0.8f;
                    }
                    if (above && off > 0) {
                        // The lid flies off to the back.
                        y += 70 * off - 60 * off * off;
                        x += 34 * off;
                        z -= 40 * off;
                        faces = Stage.ALL;
                        half *= 1 - smooth(off, 0.7f, 1);
                    }
                    colour = alpha(colour, shown);
                });
                stage.still();
            }
            if (t > OPEN - 0.05f && t < got) {
                // It looks around, and sneezes.
                float up = pop(t, OPEN, OPEN + 0.35f);
                float leap = slow(t, got - 0.25f, got);
                float sneeze = kick(t, OPEN + 0.62f, 9);
                item(stage, t, 0, mix(mix(10, 22, up), 30, leap), mix(0, 12, leap), 0.5f * sin((t - OPEN) * 8) * (1 - smooth(t, OPEN + 0.5f, OPEN + 0.6f)), 0, mix(0.62f, 1, leap) * (1 + 0.1f * sneeze), i -> {});
                burst(stage, 0, 20, 12, t - OPEN - 0.62f, 0.5f, 60, 70, 20, 1, 0xFFFFFFFF, 0xFF9AE4FF, 622);
            }
            for (int i = 0; i < 3; i++) rubble(stage, 0, 18, 8, t - CRACKS[i], 0.9f, 10, 20, 12, 0.7f, k -> k % 2 == 0 ? 0xFFCDEEFB : 0xFF3A8EC8, 0.3f, 623 + i);
            rubble(stage, 0, 18, 4, off, 1.2f, 50, 34, 26, 1, k -> k % 3 == 0 ? 0xFF3A8EC8 : 0xFFCDEEFB, 0.3f, 627);
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.2, SoundEvents.ENDER_DRAGON_FLAP, 0.7, 1), cue(0.9, SoundEvents.ENDER_DRAGON_AMBIENT, 0.6, 1.3), cue(CRACKS[0], SoundEvents.TURTLE_EGG_CRACK, 1, 0.8), cue(1.4, SoundEvents.ENDER_DRAGON_FLAP, 0.6, 1), cue(CRACKS[1], SoundEvents.TURTLE_EGG_CRACK, 1, 1), cue(CRACKS[2], SoundEvents.TURTLE_EGG_CRACK, 1, 1.2), cue(OPEN, SoundEvents.TURTLE_EGG_HATCH, 1, 0.8), cue(OPEN + 0.1, SoundEvents.PARROT_AMBIENT, 1, 0.7), cue(OPEN + 0.62, SoundEvents.PANDA_SNEEZE, 1, 1.5), cue(OPEN + 0.64, SoundEvents.SNOW_BREAK, 1, 1.4), cue(got, SoundEvents.PHANTOM_FLAP, 1, 1.4));
        }
    }

    /** Northern lights over the ice. They come down one after the other and go into the pot. */
    static final class Dye extends GlacialScene {
        private static final int[] LIGHTS = {0xFF5AF0B0, 0xFF3AA8FF, 0xFFFF6AD8, 0xFF7AF0FF};
        private static final float DOWN = 1.7f;
        private final Voxels mountain = new Voxels();

        Dye(Look look) {
            super(look, 3.8, Leave.BLOW);
            for (int y = 0; y < 15; y++) for (int x = -14; x <= 14; x++) for (int z = -5; z <= 5; z++) {
                float far = Math.abs(x) + Math.abs(z) * 1.6f + 2.5f * hash(x, 1, z);
                if (far < 15 - y && far > 11 - y) mountain.put(x, y, z, bright(y > 8 + 2 * hash(x, 2, z) ? 0xFFF4FCFF : 0xFF5A9AC4, 0.75f + 0.3f * hash(x, y, z)));
            }
            mountain.done();
        }

        @Override
        void act(Stage stage, float t) {
            float in = smooth(t, DOWN, got);
            look(stage, t, 0.14f * sin(t * 0.5), 0.05f, mix(122, 104, in), mix(36, 30, in), 0.01f * in * (1 - smooth(t, got, got + 0.1f)) + 0.03f * kick(t, got, 5));
            night(stage, t, 0.1f);
            snow(stage, t, 60, 0.6f);
            for (int i = 0; i < 4; i++) {
                stage.place(-66 + 42 * i, -2, -50 - 6 * (i % 2), 0, 0, 0, 2.1f + 0.7f * hash(i, 1, 630));
                int lit = LIGHTS[(int) ((t * 0.5f + i) % 4)];
                show(stage, mountain, 0.1f, c -> colour = alpha(blend(colour, lit, 0.16f), shown));
            }
            stage.still();
            if (t < got) {
                item(stage, t, 0, 30, 4, 0.5f * sin(t), 0.05f * in * sin(t * 40), 0.8f * pop(t, 0.7f, 1.2f), i -> {
                    // Without the lights it is only a grey pot.
                    int grey = ((colour >> 16 & 255) + (colour >> 8 & 255) + (colour & 255)) / 3;
                    colour = blend(0xFF000000 | grey * 0x10101, colour, in);
                    glow = 0.3f + 0.5f * in;
                });
                for (int ribbon = 0; ribbon < LIGHTS.length; ribbon++) {
                    float drawn = slow(t, DOWN + 0.25f * ribbon, DOWN + 1.2f + 0.25f * ribbon);
                    float there = smooth(t, 0.1f + 0.1f * ribbon, 0.9f + 0.1f * ribbon) * shown;
                    for (int i = 0; i < 70; i++) {
                        float share = i / 69f;
                        // What is on the left goes first.
                        float gone = clamp(drawn * 2 - share);
                        gone *= gone;
                        float angle = gone * 7 + ribbon * 1.6f;
                        float wide = 15 * sin(gone * Math.PI);
                        float px = mix((share - 0.5f) * 170, 0, gone) + cos(angle) * wide;
                        float py = mix(52 + 8 * ribbon * 0.6f + 5 * sin(share * 9 + t * 1.3 + ribbon * 2), 36, gone);
                        float pz = mix(-44 + 6 * ribbon + 6 * sin(share * 6 + t + ribbon), 6, gone) + sin(angle) * wide;
                        float high = (17 + 7 * sin(share * 23 + t * 4 + ribbon)) * (1 - 0.85f * gone);
                        float fade = there * (1 - smooth(gone, 0.9f, 1));
                        stage.line(stage.lightBehind, px, py, pz, px, py + high, pz, 1.7f, 1.7f, alpha(LIGHTS[ribbon], 0.55f * fade), alpha(blend(LIGHTS[ribbon], 0xFF8A4AFF, 0.5f), 0));
                        if (gone > 0.05f && gone < 1) stage.spark(stage.light, px, py, pz, 1.1f, t * 3 + i, alpha(LIGHTS[ribbon], fade));
                    }
                }
                stage.glow(stage.light, 0, 32, 12, 24 * in, alpha(LIGHTS[(int) (t * 8) % 4], 0.5f * in));
            }
            splash(stage, 30, t - got, 631, look.paint());
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.1, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.6), cue(0.6, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.9), cue(0.8, SoundEvents.DECORATED_POT_PLACE, 1, 1.2), cue(DOWN, SoundEvents.BOTTLE_FILL, 1, 0.7), cue(DOWN + 0.4, SoundEvents.BOTTLE_FILL, 1, 0.9), cue(DOWN + 0.8, SoundEvents.BOTTLE_FILL, 1, 1.1), cue(DOWN + 1.2, SoundEvents.BOTTLE_FILL, 1, 1.3), cue(DOWN + 1.6, SoundEvents.BEACON_POWER_SELECT, 0.6, 1.5), cue(got, SoundEvents.GENERIC_SPLASH, 0.8, 1.1), cue(got + 0.3, SoundEvents.DYE_USE, 1, 1));
        }
    }
}
