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

/** The drops of Typhon, Father of Monsters: a giant in a storm, with fire under his skin. */
abstract class TyphonScene extends StarfallScene {
    private static final int STORM = 0xFF6FC8FF;
    private static final int LAVA = 0xFFFF7A1E;
    private static final int EYE = 0xFFFFD040;
    private static final Voxels.Paint SKIN = (x, y, z) -> Math.abs(noise(x * 0.2f + 20, y * 0.2f + 20, z * 0.2f + 20) - 0.5f) < 0.022f ? LAVA : bright(blend(0xFF3A4152, 0xFF566074, noise(x * 0.15f + 5, y * 0.15f + 5, z * 0.15f + 5)), 0.8f + 0.35f * hash(x, y, z));

    private final Voxels chest = new Voxels();
    private final Voxels arm = new Voxels().ball(0, 0, 0, 3.6f, 3.6f, 2.4f, SKIN).done();
    private final Voxels hand = new Voxels();
    private final Voxels head = new Voxels();

    private TyphonScene(String name, double title, double out, double end, int top, int bottom, Leave leave) {
        super(name, title, out, end, top, bottom, leave);
        chest.ball(0, 4, 0, 10, 12, 6.5f, SKIN).ball(0, 15, 0, 16, 8, 7.5f, SKIN).ball(-15, 18, 0, 5.5f, 5.5f, 5.5f, SKIN).ball(15, 18, 0, 5.5f, 5.5f, 5.5f, SKIN).ball(-6, 16, 5, 6, 4.5f, 3.5f, SKIN).ball(6, 16, 5, 6, 4.5f, 3.5f, SKIN).done();
        hand.ball(0, 0, 0, 4, 4, 3, SKIN);
        for (int i = -1; i <= 1; i++) hand.bar(i * 3, 2, 1, i * 4, 8, 3, 1.1f, 0.6f, SKIN);
        hand.bar(4, 0, 1, 7, 4, 3, 1.1f, 0.6f, SKIN).done();
        head.ball(0, 0, 0, 7, 8.5f, 7, SKIN).box(-6, 3, 5, 6, 4, 7, SKIN);
        for (int side = -1; side <= 1; side += 2) {
            head.box(side * 3 - 1, 0, 5, side * 3 + 1, 2, 7, (x, y, z) -> EYE);
            head.bar(side * 5, 6, 0, side * 11, 11, 0, 1.6f, 1.2f, (x, y, z) -> bright(0xFF2A2430, 0.8f + 0.4f * hash(x, y, z))).bar(side * 11, 11, 0, side * 10, 18, 2, 1.2f, 0.6f, (x, y, z) -> bright(0xFF4A4050, 0.8f + 0.4f * hash(x, y, z)));
        }
        head.box(-3, -5, 6, 3, -3, 7, (x, y, z) -> y == -4 ? LAVA : 0xFF16101A);
        for (int x = -4; x <= 4; x++) for (int y = -14 + Math.abs(x); y <= -6; y++) head.put(x, y, 5 + (y & 1), bright(0xFFB8C4D4, 0.75f + 0.4f * hash(x, y, 1)));
        head.done();
    }

    /** He stands in his clouds up to the waist. Raised is how high his arms are, and the move is for every cube of him. */
    void giant(Stage stage, float t, float cy, float cz, float raised, float nod, Move move) {
        Move skin = i -> {
            if (colour == EYE) glow = 1;
            // The fire under his skin comes and goes.
            if ((colour >> 16 & 255) > 180 && (colour & 255) < 60) glow = 0.7f + 0.3f * sin(t * 4 + y);
            move.at(i);
            colour = alpha(colour, shown);
        };
        stage.place(0, cy, cz, 0.08f * sin(t), -0.04f, 0, 1.25f);
        show(stage, chest, 0.1f, skin);
        for (int side = -1; side <= 1; side += 2) {
            float reach = side;
            Way way = share -> new float[] {
                reach * (20 + 20 * share * (1.2f - 0.5f * share)) , cy + 23 + mix(-20, 24, raised) * share + 5 * sin(share * Math.PI) + sin(t * 2 + reach) * share, cz + 10 * share};
            for (int part = 0; part < 9; part++) {
                float[] at = way.at(part / 9f);
                float[] next = way.at((part + 1) / 9f);
                aim(stage, at[0], at[1], at[2], next[0] - at[0], next[1] - at[1], next[2] - at[2], 1.25f - 0.03f * part);
                show(stage, arm, 0.1f, skin);
            }
            float[] end = way.at(1);
            stage.place(end[0], end[1], end[2], 0, -0.2f, reach * mix(2.6f, -0.2f, raised), 1.2f);
            if (reach < 0) show(stage, hand, 0.1f, i -> {
                x = -x;
                faces = Stage.ALL;
                skin.at(i);
            });
            else show(stage, hand, 0.1f, skin);
        }
        stage.place(0, cy + 37, cz + 5, 0.1f * sin(t * 1.3), nod, 0, 1.25f);
        show(stage, head, 0.12f, skin);
        stage.still();
    }

    /** Clouds that turn around him, with light in them. */
    void clouds(Stage stage, float t, float cz, float there) {
        for (int i = 0; i < 230; i++) {
            float ring = hash(i, 1, 70);
            float angle = (float) Math.TAU * hash(i, 2, 70) + t * (1.6f - ring);
            float far = 10 + 42 * ring;
            float flash = clamp(sin(t * 9 + i % 7 * 1.9) * 6 - 5);
            stage.cube(cos(angle) * far, 1 + 7 * hash(i, 3, 70) * (1.2f - ring), cz + sin(angle) * far * 0.6f, (1.4f + 2.4f * hash(i, 4, 70)) * there, angle, alpha(blend(bright(0xFF4A5468, 0.7f + 0.6f * hash(i, 5, 70)), 0xFFD8F0FF, 0.7f * flash), 0.92f * shown), 0.25f + 0.7f * flash, Stage.ALL);
        }
    }

    static void rain(Stage stage, float t, float share) {
        for (int i = 0; i < 90; i++) {
            float way = (hash(i, 1, 71) + t * (1.6f + hash(i, 2, 71))) % 1;
            float px = (hash(i, 3, 71) - 0.5f) * 170;
            float py = 74 - 80 * way;
            float pz = 30 - 80 * hash(i, 4, 71);
            stage.line(stage.lightBehind, px, py, pz, px + 1.4f, py + 5, pz, 0.12f, 0.12f, alpha(0xFF9CC8F0, 0.35f * share), alpha(0xFF9CC8F0, 0));
        }
    }

    /** A whirlwind picks up the light of three bolts and becomes a core. */
    static final class Core extends TyphonScene {
        private static final float[] BOLTS = {0.45f, 0.95f, 1.75f};
        private final Voxels core = new Voxels().ball(0, 0, 0, 8, 8, 8, (x, y, z) -> Math.abs(noise(x * 0.24f + 9, y * 0.24f + 9, z * 0.24f + 9) - 0.5f) < 0.06f ? 0xFFF4FCFF : bright(blend(0xFF1E4A9A, 0xFF49B4F4, noise(x * 0.12f + 3, y * 0.12f + 3, z * 0.12f + 3)), 0.8f + 0.3f * hash(x, y, z))).done();

        Core() {
            super("STORM CORE", 0.4, 2.7, 3.6, 0xFFF0FCFF, 0xFF3FA0F0, Leave.PULL);
        }

        @Override
        void act(Stage stage, float t) {
            float hit = kicks(t, 9, BOLTS);
            look(stage, t, 0, 0.12f, 100, 24, 0.012f * hit);
            float spin = shown * (1 - smooth(t, out, out + 0.4f));
            for (int i = 0; i < 220; i++) {
                float high = hash(i, 1, 72);
                float far = (5 + 26 * high * high) * (0.85f + 0.3f * hash(i, 2, 72));
                float angle = (float) Math.TAU * hash(i, 3, 72) + t * (9 - 4 * high);
                stage.cube(cos(angle) * far + 4 * sin(t * 2 + high * 4) * (1 - high), 4 + 56 * high, sin(angle) * far * 0.8f - 4, (0.5f + 1.1f * hash(i, 4, 72)) * spin, angle, alpha(blend(0xFF56627A, 0xFFD0EAFF, hash(i, 5, 72)), 0.75f * shown), 0.35f, Stage.ALL);
            }
            for (int i = 0; i < BOLTS.length; i++) {
                if (t > BOLTS[i] && t < BOLTS[i] + 0.25f) bolt(stage, t, (i - 1) * 40, 82, -6, 0, 32, 10, 7, 0.32f, STORM, i * 7);
            }
            stage.flash(alpha(0xFFC8E8FF, 0.16f * clamp(hit)));
            prize(stage, core, t, 0.35f, 32, 1.1f, t * 2.4f, STORM, i -> {
                if (colour == 0xFFF4FCFF) glow = 1;
            });
            float there = pop(t, 0.5f, 0.9f) * (1 - slow(t, out, out + 0.35f));
            for (int ring = 0; ring < 2; ring++) for (int i = 0; i < 26; i++) {
                stage.place(0, 32 + 1.2f * sin(t * 1.7), 14, t * 1.6f, ring == 0 ? 0.5f : -0.7f, ring == 0 ? 0.4f : -0.5f, there);
                float angle = (float) Math.TAU * i / 26 + t * (ring == 0 ? 4 : -3);
                stage.cube(cos(angle) * (14 + 3 * ring), 0, sin(angle) * (14 + 3 * ring), i % 4 == 0 ? 1 : 0.6f, 0, i % 4 == 0 ? 0xFFFFFFFF : 0xFF8FA8C8, 0.7f, Stage.ALL);
            }
            stage.still();
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.05, SoundEvents.ELYTRA_FLYING, 0.25, 1.6), cue(BOLTS[0], SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5, 1.2), cue(BOLTS[1], SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5, 1.4), cue(BOLTS[2], SoundEvents.LIGHTNING_BOLT_THUNDER, 0.4, 1.5), cue(2.75, SoundEvents.TRIDENT_RIPTIDE_1, 0.7, 1.4));
        }
    }

    /** He rises, you look him in the face, and one of his eyes bursts out. It still looks around. */
    static final class Eye extends TyphonScene {
        private static final float POP = 3.2f;
        private final Voxels eye = Textures.flat(Textures.game("item/ender_eye"), 2);

        Eye() {
            super("EYE OF TYPHON", 3.9, 7.5, 8.7, 0xFFFFF0C0, 0xFFFF6A1E, Leave.FLICKER);
        }

        @Override
        void act(Stage stage, float t) {
            float up = quick(t, 0.3f, 1.7f);
            float near = smooth(t, 1.5f, POP - 0.3f) * (1 - smooth(t, POP, POP + 0.6f));
            float strain = smooth(t, POP - 1, POP) * (1 - smooth(t, POP, POP + 0.1f));
            look(stage, t, 0.1f * sin(t * 0.7), mix(-0.06f, 0, near), mix(118, 62, near), mix(27, 39, near), 0.01f * up * (1 - near) * kick(t, 0.3f, 1) + 0.012f * strain + 0.03f * kick(t, POP, 5));
            sky(stage, t, STORM);
            rain(stage, t, shown);
            floor(stage, 0xFF8A93A8);
            stage.glow(stage.lightBehind, 0, 42, -46, 64, alpha(0xFFB8481A, 0.4f * up * shown));
            float back = smooth(t, POP, POP + 0.8f);
            giant(stage, t, mix(-52, 2, up) + 13 * back, -26 - 8 * back, 0.25f + 0.55f * strain, -0.1f - 0.25f * back + 0.05f * strain * sin(t * 50), i -> {
                if (colour != EYE || x < 0) return;
                colour = t < POP ? blend(EYE, 0xFFFFFFFF, strain) : 0xFF0C0608;
                if (t > POP) glow = 0;
                half *= 1 + 0.4f * strain;
            });
            fire(stage, 0, mix(-52, 2, up) + 46 + 13 * back, -28 - 8 * back, t, (int) (110 * up), 9, 17, 0xFFFFE27A, 0xFFE0401A, 73);
            clouds(stage, t, -26, 1);
            if (t < POP + 0.05f) stage.glow(stage.light, 4.5f, mix(-52, 2, up) + 38, -10, 5 + 14 * strain, alpha(EYE, 0.25f + 0.6f * strain));
            burst(stage, 4, 40, -10, t - POP, 1, 130, 110, 14, 0.7f, 0xFFFFFFFF, LAVA, 74);
            stage.flash(alpha(0xFFFFE0A0, 0.6f * kick(t, POP, 7)));
            // It looks to the side, and sometimes right at you.
            float gaze = along(t, 4.3f, 0, 4.6f, 0.7f, 5.2f, 0.7f, 5.4f, -0.7f, 6, -0.7f, 6.2f, 0);
            prize(stage, eye, t, POP, 24, 0.85f, gaze + 0.1f * sin(t * 1.5), 0xFFFF8A2A, i -> {
                shimmer(eye.x[i] + eye.y[i], t);
                colour = blend(colour, LAVA, 0.18f + 0.18f * sin(t * 5));
            });
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.1, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7, 0.6), cue(0.4, SoundEvents.WARDEN_EMERGE, 0.7, 0.8), cue(1.6, SoundEvents.RAVAGER_ROAR, 0.8, 0.6), cue(POP - 0.9, SoundEvents.BEACON_POWER_SELECT, 0.8, 0.6), cue(POP, SoundEvents.SLIME_BLOCK_BREAK, 1, 0.6),
                cue(POP, SoundEvents.GENERIC_EXPLODE, 0.6, 1.3), cue(POP + 0.1, SoundEvents.RAVAGER_HURT, 0.9, 0.6), cue(POP + 0.4, SoundEvents.ENDER_EYE_LAUNCH, 1, 0.7), cue(5.3, SoundEvents.ENDER_EYE_LAUNCH, 0.5, 1.2), cue(7.6, SoundEvents.ENDER_EYE_DEATH, 1, 0.9));
        }
    }

    /** He roars at the sky, and Zeus answers. */
    static final class Thunderbolt extends TyphonScene {
        private static final float ROAR = 1.3f;
        private static final float HIT = 2.7f;
        private static final float LIFT = 4.2f;
        private static final int LIGHT = 0xFFFFF08A;
        private final Voxels bolt = new Voxels();

        Thunderbolt() {
            super("THUNDERBOLT OF ZEUS", 4.6, 8.3, 9.6, 0xFFFFFFF0, 0xFFFFC020, Leave.CUT);
            Voxels.Paint gold = (x, y, z) -> z > 1 || z < -1 ? 0xFFFFFBE0 : bright(GOLD, 0.9f + 0.2f * hash(x, y, z));
            bolt.bar(7, 22, 0, -4, 5, 0, 1.6f, 2.6f, gold).bar(-4, 5, 0, 5, 4, 0, 2.4f, 2.4f, gold).bar(5, 4, 0, -2, -7, 0, 2.6f, 2.2f, gold).bar(-2, -7, 0, 3, -8, 0, 2, 1.8f, gold).bar(3, -8, 0, -6, -24, 0, 1.9f, 0.5f, gold).done();
        }

        @Override
        void act(Stage stage, float t) {
            float up = quick(t, 0.1f, 1.1f);
            float roar = smooth(t, ROAR, ROAR + 0.3f) * (1 - smooth(t, HIT, HIT + 0.05f));
            look(stage, t, mix(-0.25f, 0.2f, smooth(t, 0, 9)), 0.04f, 118, 28, 0.008f * roar + 0.05f * kick(t, HIT, 3.5f) + 0.012f * kick(t, LIFT, 6));
            sky(stage, t, STORM);
            rain(stage, t, shown * (1 - smooth(t, HIT, HIT + 1)));
            floor(stage, 0xFF8A93A8);
            // The sky opens over him.
            float open = smooth(t, ROAR + 0.5f, HIT) * (1 - smooth(t, HIT + 0.6f, HIT + 1.6f));
            stage.glow(stage.lightBehind, 0, 78, -40, 50 * open + 0.01f, alpha(LIGHT, 0.9f * open));
            stage.rays(0, 80, -40, 90 * open, t * 0.2f, alpha(LIGHT, 0.4f));
            float since = t - HIT - 0.25f;
            if (since < 1.5f) giant(stage, t, mix(-52, 2, up), -26, up * (0.3f + 0.7f * roar), -0.3f * roar, i -> {
                float cracks = clamp((t - HIT) * 5);
                if (cracks > 0 && Math.abs(noise(x * 0.3f + 40, y * 0.3f + 40, z * 0.3f + 40) - 0.5f) < 0.06f * cracks) {
                    colour = LIGHT;
                    glow = 1;
                }
                apart(i, since - 0.3f * hash(i, 1, 75), 46, 76);
            });
            if (t < HIT + 0.25f) fire(stage, 0, mix(-52, 2, up) + 46, -28, t, (int) (90 * up), 9, 15, 0xFFFFE27A, 0xFFE0401A, 73);
            clouds(stage, t, -26, 1 - smooth(t, HIT + 0.3f, HIT + 1.3f));
            // It comes down, sticks in the ground, and rises again.
            float down = slow(t, HIT - 0.35f, HIT);
            float lift = smooth(t, HIT + 1, LIFT);
            if (t > HIT - 0.35f && t < LIFT) {
                float cy = mix(mix(150, 14, down), 28, lift);
                stage.glow(stage.light, 0, cy, -8, 26, alpha(LIGHT, 0.6f));
                stage.place(0, cy, mix(-10, 14, lift), 0.4f * (1 - lift), 0, 0.1f * (1 - lift), mix(1.3f, 1.1f, lift));
                show(stage, bolt, 0.9f);
                stage.still();
            }
            for (int i = 0; i < 5; i++) if (t > HIT - 0.05f && t < HIT + 0.4f) bolt(stage, t, (i - 2) * 14, 92, -30, (i - 2) * 5, 12, -12, 12, 0.4f, LIGHT, i * 5);
            stage.flash(alpha(0xFFFFFCE8, 0.7f * kick(t, HIT, 4.5f)));
            shock(stage, t, HIT, 1, 120, 16, LIGHT);
            shock(stage, t, HIT + 0.2f, 1, 90, 10, STORM);
            burst(stage, 0, 26, -14, t - HIT, 1.3f, 220, 170, 10, 0.9f, 0xFFFFFFFF, LIGHT, 77);
            prize(stage, bolt, t, LIFT - 0.02f, 28, 1.1f, sway(t), LIGHT, i -> glow = 0.65f + 0.35f * sin(t * 13 + y * 0.3f));
            for (int i = 0; i < 4 && t > LIFT && t < out; i++) {
                int frame = (int) (t * 10);
                if (hash(i, frame, 78) > 0.5f) continue;
                float angle = (float) Math.TAU * hash(i, frame, 79);
                bolt(stage, t, 0, 28 + 20 * (hash(i, frame, 77) - 0.5f), 14, cos(angle) * 26, 28 + sin(angle) * 24, 14, 4, 0.16f, LIGHT, i * 3);
            }
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.1, SoundEvents.WARDEN_EMERGE, 0.7, 0.8), cue(ROAR, SoundEvents.RAVAGER_ROAR, 1, 0.5), cue(ROAR + 0.6, SoundEvents.BEACON_ACTIVATE, 1, 0.6), cue(HIT, SoundEvents.LIGHTNING_BOLT_IMPACT, 1, 0.7), cue(HIT, SoundEvents.LIGHTNING_BOLT_THUNDER, 1, 0.9),
                cue(HIT + 0.05, SoundEvents.GENERIC_EXPLODE, 0.9, 0.6), cue(HIT + 0.3, SoundEvents.RAVAGER_DEATH, 0.9, 0.5), cue(HIT + 0.9, SoundEvents.STONE_BREAK, 1, 0.5), cue(LIFT - 0.4, SoundEvents.TRIDENT_RETURN, 1, 0.7), cue(LIFT, SoundEvents.TRIDENT_THUNDER, 0.7, 1.3),
                cue(LIFT + 0.4, SoundEvents.TOTEM_USE, 0.5, 1.1), cue(8.35, SoundEvents.TRIDENT_RIPTIDE_3, 0.9, 1.1));
        }
    }

    /** Draco and Typhon both drop it: a whole nebula turns, falls into itself and becomes a dye. */
    static final class Nebula extends StarfallScene {
        private static final float CLOSE = 2.9f;
        private static final int[] COLOURS = {0xFFFF5AD0, 0xFF8A4CFF, 0xFF3A6CFF, 0xFF4CE0FF, 0xFFB03CF0};
        private final Voxels dye = dye();

        Nebula() {
            super("NEBULA DYE", 3.6, 7.8, 9, 0xFFFFE0FA, 0xFF7A4CFF, Leave.PULL);
        }

        @Override
        void act(Stage stage, float t) {
            float close = slow(t, 1.2f, CLOSE);
            float again = quick(t, CLOSE + 0.1f, CLOSE + 1.6f) * (1 - smooth(t, out, out + 0.7f));
            // It never gets smaller than a glowing ball.
            float size = t < CLOSE ? quick(t, 0, 0.9f) * (1 - 0.93f * close) : Math.max(0.07f * (1 - smooth(t, out, out + 0.5f)), 1.25f * again);
            look(stage, t, 0, 0, 100, 26, 0.012f * close * (1 - smooth(t, CLOSE, CLOSE + 0.2f)) + 0.03f * kick(t, CLOSE, 5));
            sky(stage, t, 0xFFE0B0FF);
            constellation(stage, smooth(t, 0.2f, 1.6f) * shown, 0, 40, -56, 2.4f, alpha(0xFFB0A0FF, 0.5f), DracoScene.STARS);
            stage.glow(stage.lightBehind, -14, 40, -40, 60, alpha(0xFFB02CE0, 0.4f * shown));
            stage.glow(stage.lightBehind, 26, 20, -40, 54, alpha(0xFF2C50F0, 0.45f * shown));
            for (int i = 0; i < 620; i++) {
                float far = (float) Math.sqrt(hash(i, 1, 100));
                // Two arms that wind up while it falls into itself.
                float angle = (i & 1) * (float) Math.PI + far * 4.6f + 0.8f * (hash(i, 2, 100) - 0.5f) + t * (0.9f - 0.5f * far) + close * 7;
                float reach = 62 * far * size;
                float cx = cos(angle) * reach;
                float cy = 30 + sin(angle) * reach * 0.42f + 5 * size * (hash(i, 3, 100) - 0.5f);
                float cz = sin(angle) * reach * 0.45f - 14;
                int argb = blend(COLOURS[i % 5], 0xFFFFFFFF, 0.5f * (1 - far));
                if (i % 3 == 0) stage.cube(cx, cy, cz, (0.4f + 0.7f * hash(i, 4, 100)) * Math.min(1, size * 3), t * 2 + i, alpha(argb, shown), 1, Stage.ALL);
                else stage.spark(stage.lightBehind, cx, cy, cz, 0.5f + 1.3f * hash(i, 4, 100), t + i, alpha(argb, 0.75f * shown * Math.min(1, size * 4)));
            }
            float heart = smooth(t, 0.4f, CLOSE) * (1 - smooth(t, CLOSE, CLOSE + 0.3f));
            stage.glow(stage.light, 0, 30, -4, 6 + 18 * heart, alpha(0xFFFFE8FF, 0.9f * heart));
            stage.flash(alpha(0xFFF0D0FF, 0.7f * kick(t, CLOSE, 5)));
            for (int i = 0; i < 3; i++) {
                float share = (t - CLOSE - i * 0.12f) / 1.1f;
                if (share <= 0 || share >= 1) continue;
                stage.place(0, 30, 0, 0, 1.25f, 0.3f, 1);
                stage.wave(stage.light, 0, 90 * quick(share, 0, 1) + 1, 9, alpha(COLOURS[i], 0.7f * (1 - share)));
                stage.still();
            }
            prize(stage, dye, t, CLOSE + 0.1f, 30, 1, sway(t), 0xFFB060FF, i -> {
                flow(t, COLOURS);
                if (hash(dye.x[i], dye.y[i], (int) (t * 3)) < 0.03f) colour = 0xFFFFFFFF;
            });
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.05, SoundEvents.BEACON_AMBIENT, 1, 0.6), cue(0.3, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 0.6), cue(1.4, SoundEvents.PORTAL_TRIGGER, 0.4, 1.2), cue(CLOSE, SoundEvents.GENERIC_EXPLODE, 0.7, 1.4), cue(CLOSE + 0.05, SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 0.6),
                cue(CLOSE + 0.4, SoundEvents.TOTEM_USE, 0.6, 1.3), cue(4.2, SoundEvents.DYE_USE, 1, 0.8), cue(7.9, SoundEvents.PORTAL_TRAVEL, 0.2, 1.8));
        }
    }
}
