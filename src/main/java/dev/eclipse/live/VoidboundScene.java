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

/** The drops of the Voidbound Dragon: what is left where Nihil, the Eclipsed One, has been. */
abstract class VoidboundScene extends Story {
    private static final int VOID = 0xFF9A5CFF;
    private static final int STONE = 0xFF7A6CA0;
    private static final Voxels.Paint DARK = (x, y, z) -> bright(blend(0xFF241A3C, 0xFF3E2E66, noise(x * 0.2f + 9, y * 0.2f + 9, z * 0.2f + 9)), 0.8f + 0.4f * hash(x, y, z));
    private static final Voxels.Paint STEEL = (x, y, z) -> bright(0xFF8E88B4, 0.75f + 0.4f * hash(x, y, z));

    private VoidboundScene(Look look, double got, Leave leave) {
        super(look, got, leave);
    }

    /** The night, the ground and the light behind everything. */
    void night(Stage stage, float t, float light) {
        stage.glow(stage.lightBehind, 0, 36, -50, 85, alpha(look.light(), light * shown));
        sky(stage, t, look.light());
        floor(stage, STONE);
    }

    // ---- What they drop ----

    /** A closed helmet with a face in the dark of its visor. It looks along Z. */
    static Voxels helmet(Voxels.Paint metal, int eye, int crest, boolean horns) {
        Voxels helmet = new Voxels().ball(0, 0, 0, 7, 8, 7, metal).box(-5, -7, 2, 5, 5, 6, metal).box(-4, -6, 7, 4, -2, 7, metal).box(-5, 3, 7, 5, 4, 7, metal).box(0, -2, 7, 0, 3, 8, metal);
        helmet.box(-5, 0, 6, 5, 2, 6, (x, y, z) -> 0xFF08060E);
        for (int side = -1; side <= 1; side += 2) {
            pair(helmet, side, 2, 1, 6, 3, 1, 6, (x, y, z) -> eye);
            for (int hole = 0; hole < 3; hole++) helmet.put(side * (1 + hole), -4, 7, 0xFF08060E);
            if (horns) helmet.bar(side * 6, 4, 0, side * 11, 8, 0, 1.6f, 1.2f, (x, y, z) -> crest).bar(side * 11, 8, 0, side * 11, 14, 2, 1.2f, 0.6f, (x, y, z) -> bright(crest, 1.25f));
        }
        return helmet.bar(0, 8, 5, 0, 9, -7, 1.1f, 1.5f, (x, y, z) -> bright(crest, 0.8f + 0.4f * hash(x, y, z))).done();
    }

    static Voxels voidHelmet() {
        return helmet(DARK, 0xFFE08AFF, 0xFF8A3CE8, true);
    }

    static Voxels eclipsedHelmet() {
        return helmet((x, y, z) -> Math.abs(noise(x * 0.3f + 4, y * 0.3f + 4, z * 0.3f + 4) - 0.5f) < 0.03f ? 0xFFFFB03A : bright(0xFF2A2230, 0.7f + 0.5f * hash(x, y, z)), 0xFFFFD86A, 0xFFFFA82A, true);
    }

    /** The face of a warrior, half of it flames. */
    static Voxels soul() {
        Voxels soul = helmet((x, y, z) -> bright(blend(0xFF3A9AC0, 0xFFC8FBFF, clamp(0.5f + y / 14f)), 0.85f + 0.3f * hash(x, y, z)), 0xFFFFFFFF, 0xFF8AF4FF, false);
        for (int flame = -2; flame <= 2; flame++) soul.bar(flame * 3, 6, -2, flame * 3.6f, 15 - 2 * Math.abs(flame), -5, 1.8f, 0.5f, (x, y, z) -> blend(0xFF8AF4FF, 0xFF2A7AE0, clamp((y - 6) / 9f)));
        return soul.done();
    }

    /** A black ball in a ring of light. */
    static Voxels core() {
        Voxels core = new Voxels().ball(0, 0, 0, 5.4f, 5.4f, 5.4f, (x, y, z) -> hash(x, y, z) < 0.06f ? VOID : 0xFF0C0814);
        for (int x = -11; x <= 11; x++) for (int z = -11; z <= 11; z++) {
            float far = (float) Math.sqrt(x * x + z * z);
            if (far > 7.4f && far < 11.3f) core.put(x, Math.round(0.35f * x), z, blend(0xFFFFF0C0, far < 9.5f ? 0xFFFF8A3A : 0xFF8A3CE8, clamp((far - 7.4f) / 3)));
        }
        return core.done();
    }

    // ---- The films ----

    /** The moon leaves the sun, and the light of all the stars becomes a single one. */
    static final class Empyrean extends VoidboundScene {
        private final Voxels disc = new Voxels().ball(0, 0, 0, 9, 9, 3, Voxels.plain(0xFFFFFFFF)).done();

        Empyrean(Look look) {
            super(look, 3.7, Leave.BLOW);
        }

        @Override
        void act(Stage stage, float t) {
            float off = smooth(t, 0.9f, 2.3f);
            float gather = smooth(t, 1.5f, got);
            look(stage, t, 0.16f * sin(t * 0.5), 0.03f, mix(122, 108, gather), 32, 0.012f * gather * (1 - smooth(t, got, got + 0.1f)) + 0.03f * kick(t, got, 5));
            night(stage, t, 0.15f + 0.35f * off);
            float there = pop(t, 0.1f, 0.7f) * (1 - smooth(t, got + 1, got + 1.8f));
            stage.glow(stage.lightBehind, 0, 62, -44, 34 + 22 * off, alpha(look.light(), 0.9f * there * shown));
            stage.rays(0, 62, -46, 62 * there, t * 0.2f, alpha(look.light(), (0.18f + 0.3f * off) * shown));
            stage.place(0, 62, -42, 0, 0, 0, 1.3f * there);
            show(stage, disc, 1, i -> colour = alpha(0xFFFFF6D0, shown));
            stage.place(mix(0, 46, off), 62 + 10 * off, -36, 0, 0, 0, 1.36f * there * (1 - smooth(off, 0.8f, 1)));
            show(stage, disc, 0, i -> colour = alpha(0xFF0A0812, shown));
            stage.still();
            if (t > 1.2f && t < got) {
                for (int i = 0; i < 190; i++) {
                    float way = (hash(i, 1, 400) + t * (0.5f + 0.4f * hash(i, 2, 400))) % 1;
                    float left = (1 - way) * (1 - way);
                    float angle = (float) Math.TAU * hash(i, 3, 400) + way * 4;
                    float reach = (30 + 60 * hash(i, 4, 400)) * left;
                    float px = cos(angle) * reach;
                    float py = 30 + sin(angle) * reach * 0.8f + 30 * left;
                    stage.spark(stage.light, px, py, mix(-30, 14, way), 1.2f * (0.4f + left), t * 4 + i, alpha(blend(look.paint(i), 0xFFFFFFFF, 0.5f), Math.min(1, way * 4) * gather));
                    if (i % 6 == 0) stage.line(stage.light, px, py, mix(-30, 14, way), px * 1.25f, py + 6 * left, -20, 0.3f, 0.05f, alpha(look.light(), 0.6f * gather), alpha(look.light(), 0));
                }
                stage.line(stage.light, 0, 62, -40, 0, 30, 14, 0.4f, 2.4f * gather, alpha(look.light(), 0.2f * off), alpha(0xFFFFFFFF, 0.8f * gather));
                star(stage, 0, 30, 14, 9 * gather * (1 + 0.15f * sin(t * 30)), blend(look.light(), 0xFFFFFFFF, 0.5f));
            }
            roar(stage, 0, 30, 10, t, got, got + 0.3f, 60, look.light());
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.1, SoundEvents.BEACON_AMBIENT, 1, 0.6), cue(1, SoundEvents.BEACON_POWER_SELECT, 0.8, 0.7), cue(1.6, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.7), cue(2.2, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1), cue(2.8, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.4), cue(got, SoundEvents.GENERIC_EXPLODE, 0.4, 1.6), cue(got + 0.1, SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 0.8));
        }
    }

    /** A shell as big as a house comes out of the ground. Three cuts, and it breaks. */
    static final class Carapace extends VoidboundScene {
        private static final float[] CUTS = {1.7f, 2.25f, 2.8f};
        private final Voxels shell = new Voxels();

        Carapace(Look look) {
            super(look, 3.3, Leave.CUT);
            Voxels.Paint plates = (x, y, z) -> {
                int row = Math.floorDiv(z + 20, 5);
                int across = Math.floorMod(x + 20 + row % 2 * 3, 6);
                boolean seam = across == 0 || Math.floorMod(z + 20, 5) == 0;
                return seam ? look.light() : bright(blend(look.bottom(), 0xFF1E1830, 0.55f), 0.7f + 0.5f * hash(Math.floorDiv(x + 20 + row % 2 * 3, 6), row, 3) + 0.2f * hash(x, y, z));
            };
            shell.ball(0, 0, 0, 15, 11, 12, plates);
            for (int spike = -2; spike <= 2; spike++) shell.bar(0, 10 - Math.abs(spike), spike * 4, 0, 15 - Math.abs(spike), spike * 4 - 2, 1.6f, 0.5f, (x, y, z) -> bright(0xFFD8CCFF, 0.8f + 0.3f * hash(x, y, z)));
            for (int x = -16; x <= 16; x++) for (int z = -13; z <= 13; z++) for (int y = -12; y < -2; y++) shell.take(x, y, z);
            shell.done();
        }

        @Override
        void act(Stage stage, float t) {
            float up = smooth(t, 0.3f, 1.4f);
            float hurt = (smooth(t, CUTS[0], CUTS[0] + 0.1f) + smooth(t, CUTS[1], CUTS[1] + 0.1f) + smooth(t, CUTS[2], CUTS[2] + 0.1f)) / 3;
            look(stage, t, 0.3f * sin(t * 0.5 - 0.5), 0.14f, 112, 25, 0.014f * smooth(t, 0.3f, 0.6f) * (1 - smooth(t, 1.2f, 1.5f)) + 0.03f * kicks(t, 8, CUTS) + 0.035f * kick(t, got, 5));
            night(stage, t, 0.16f + 0.3f * hurt);
            float since = t - got;
            if (since < 1.5f) {
                stage.place(0, mix(-38, 3, up) + 1.5f * sin(t * 2.4) * up, -6, 0.25f * sin(t * 0.6), 0, 0.1f * kicks(t, 6, CUTS) * sin(t * 40), 2.1f);
                show(stage, shell, 0.12f, i -> {
                    if (colour == look.light()) {
                        glow = 0.25f + 0.75f * hurt;
                        colour = blend(0xFF2A2440, blend(colour, 0xFFFFFFFF, 0.5f * kicks(t, 6, CUTS)), 0.3f + 0.7f * hurt);
                    }
                    apart(i, since, 34, 410);
                    colour = alpha(colour, shown);
                });
                stage.still();
            }
            rubble(stage, 0, 0, 4, t - 0.5f, 1.8f, 70, 46, 24, 1.6f, i -> bright(STONE, 0.5f + 0.4f * hash(i, 1, 411)), 0.1f, 412);
            for (int cut = 0; cut < CUTS.length; cut++) {
                float since2 = t - CUTS[cut];
                if (since2 < -0.06f || since2 > 0.4f) continue;
                float side = cut % 2 == 0 ? 1 : -1;
                float reach = quick(since2, -0.06f, 0.08f);
                float fade = 1 - smooth(since2, 0.08f, 0.4f);
                float high = cut == 2 ? 20 : 34;
                stage.line(stage.light, -side * 52, 20 + high, 26, mix(-side * 52, side * 52, reach), mix(20 + high, 20 - high, reach), 26, 0.2f, 1.8f, alpha(look.light(), 0.5f * fade), alpha(0xFFFFFFFF, fade));
                burst(stage, 0, 22, 26, since2, 0.5f, 60, 100, 20, 0.9f, 0xFFFFFFFF, look.light(), 413 + cut);
            }
            burst(stage, 0, 20, 4, since, 1, 120, 150, 24, 1.1f, 0xFFFFFFFF, look.light(), 417);
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.3, SoundEvents.WARDEN_DIG, 0.8, 0.7), cue(1.2, SoundEvents.RAVAGER_ROAR, 0.6, 0.5), cue(CUTS[0], SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.8), cue(CUTS[0] + 0.05, SoundEvents.TURTLE_EGG_CRACK, 1, 0.6), cue(CUTS[1], SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1), cue(CUTS[1] + 0.05, SoundEvents.TURTLE_EGG_CRACK, 1, 0.8), cue(CUTS[2], SoundEvents.PLAYER_ATTACK_CRIT, 1, 0.8),
                cue(got, SoundEvents.SHIELD_BREAK, 1, 0.6), cue(got + 0.05, SoundEvents.TURTLE_EGG_BREAK, 1, 0.6));
        }
    }

    /** Nobody knows whose swords these are. Their souls do not want to go alone. */
    static final class Forgotten extends VoidboundScene {
        private static final int SWORDS = 16;
        private final Voxels sword = new Voxels().box(-1, 2, 0, 1, 15, 0, STEEL).box(0, 2, 1, 0, 15, 1, STEEL).box(-4, 16, 0, 4, 16, 1, (x, y, z) -> 0xFF6A5A48).box(0, 17, 0, 0, 20, 0, (x, y, z) -> 0xFF4A3A34).ball(0, 21.5f, 0, 1.2f, 1.2f, 1.2f, (x, y, z) -> 0xFF8AF4FF).box(-1, -3, 0, 1, 1, 0, STEEL).done();

        Forgotten(Look look) {
            super(look, 3.9, Leave.FLICKER);
        }

        @Override
        void act(Stage stage, float t) {
            look(stage, t, mix(-0.5f, 0.1f, smooth(t, 0, 3)), 0.1f, mix(120, 106, smooth(t, 0, got)), 27, 0.012f * smooth(t, 2.6f, got) * (1 - smooth(t, got, got + 0.1f)) + 0.03f * kick(t, got, 5));
            night(stage, t, 0.14f);
            for (int i = 0; i < SWORDS; i++) {
                float angle = (float) Math.TAU * (i * 0.382f) + 0.6f;
                float far = 17 + 34 * (float) Math.sqrt((i + 0.5f) / SWORDS);
                float px = cos(angle) * far;
                float pz = sin(angle) * far * 0.8f - 8;
                // Not in front of what you get.
                if (pz > 4 && Math.abs(px) < 20) px += px < 0 ? -18 : 18;
                float there = pop(t, 0.1f + 0.04f * i, 0.5f + 0.04f * i);
                stage.place(px, 20 * (1 - there), pz, 3 * hash(i, 1, 420), 0.24f * (hash(i, 2, 420) - 0.5f), 0.4f * (hash(i, 3, 420) - 0.5f), 0.95f * Math.min(1, there * 2));
                show(stage, sword, 0.14f, c -> colour = alpha(blend(colour, 0xFF1A1430, 0.25f), shown));
                stage.still();
                float lit = 0.9f + 0.08f * i;
                float leave = 2.3f + 0.05f * i;
                if (t < lit || t > got) continue;
                float way = slow(t, leave, got);
                float turn = angle + way * 7;
                float wide = far * (1 - way);
                float sx = way == 0 ? px : cos(turn) * wide;
                float sy = mix(22 + 1.5f * sin(t * 3 + i), 30, way) + 16 * sin(way * Math.PI);
                float sz = way == 0 ? pz : mix(pz, 12 + sin(turn) * wide * 0.6f, Math.min(1, way * 2));
                fire(stage, sx, sy, sz, t + i, 9, 2.6f, 8, 0xFFE8FFFF, look.paint(i), 421 + i);
                if (way > 0) stage.glow(stage.light, sx, sy + 2, sz, 7, alpha(look.light(), 0.6f));
            }
            float near = smooth(t, 2.7f, got);
            if (near > 0 && t < got) {
                stage.glow(stage.lightBehind, 0, 30, -4, 44 * near, alpha(look.light(), 0.7f * near));
                item(stage, t, 0, 30 + 2 * sin(t * 9) * near, 10, 0, 0, 0.3f + 1.3f * near, i -> {
                    half *= hash(i, (int) (t * 20), 422) < near ? 1 : 0;
                    colour = blend(look.light(), colour, near);
                    glow = 0.9f;
                });
            }
            roar(stage, 0, 30, 12, t, got, got + 0.5f, 60, look.light());
            motes(stage, stage.lightBehind, t, 50, 0.25f, 0.8f, alpha(look.light(), 0.7f * shown));
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.2, SoundEvents.TRIDENT_HIT_GROUND, 0.7, 0.8), cue(0.5, SoundEvents.TRIDENT_HIT_GROUND, 0.7, 1), cue(0.9, SoundEvents.SOUL_ESCAPE, 1, 0.8), cue(1.4, SoundEvents.SOUL_ESCAPE, 1, 1), cue(2, SoundEvents.SOUL_ESCAPE, 1, 1.2), cue(2.5, SoundEvents.WARDEN_AGITATED, 0.5, 1.4), cue(got, SoundEvents.VEX_CHARGE, 0.8, 0.6), cue(got + 0.1, SoundEvents.TOTEM_USE, 0.5, 1.2));
        }
    }

    /** All around you eyes open. Then only one is left, and it has seen you. */
    static final class Eye extends VoidboundScene {
        private final Voxels ball = new Voxels();

        Eye(Look look) {
            super(look, 3.9, Leave.PULL);
            ball.ball(0, 0, 0, 11, 11, 11, (x, y, z) -> {
                float far = (float) Math.sqrt(x * x + y * y);
                if (z < 0 || far > 8.4f) return bright(0xFFE8DCF4, 0.8f + 0.2f * hash(x, y, z));
                if (Math.abs(x) < 1.6f - Math.abs(y) * 0.12f && Math.abs(y) < 7) return 0xFF08040E;
                return far > 7.2f ? 0xFF2A1040 : bright(blend(0xFFFFE8A0, look.bottom(), far / 7.2f), 0.8f + 0.4f * hash((int) (Math.atan2(y, x) * 6), 1, 5));
            }).done();
        }

        /** What lies under the lids is not there. */
        private void eye(Stage stage, float px, float py, float pz, float size, float open, float gaze, float lit) {
            if (size <= 0 || open <= 0.02f) return;
            stage.place(px, py, pz, gaze, 0, 0, size);
            show(stage, ball, lit, i -> {
                if (z < 0 || Math.abs(y) > 11.5f * open * (1 - x * x / 150)) half = 0;
                colour = alpha(colour, shown);
            });
            stage.still();
        }

        @Override
        void act(Stage stage, float t) {
            float open = Math.max(0, pop(t, 1.3f, 1.9f)) * (1 - 0.9f * kick(t, 2.55f, 14) * smooth(t, 2.5f, 2.55f));
            float come = slow(t, 3.2f, got);
            look(stage, t, 0.08f * sin(t * 0.7), 0.02f, mix(116, 106, smooth(t, 0, 3)), 30, 0.008f * smooth(t, 1.3f, 1.6f) + 0.02f * kick(t, 1.5f, 5) + 0.03f * kick(t, got, 5));
            night(stage, t, 0.1f + 0.25f * clamp(open));
            for (int i = 0; i < 26; i++) {
                float angle = (float) Math.TAU * hash(i, 1, 430);
                float far = 34 + 40 * hash(i, 2, 430);
                float from = 0.3f + 0.05f * i;
                float blink = Math.abs(sin(t * 1.1 + i * 2.3)) < 0.06f ? 0 : 1;
                float lid = smooth(t, from, from + 0.15f) * (1 - smooth(t, 2.6f + 0.02f * i, 2.75f + 0.02f * i)) * blink;
                float px = cos(angle) * far;
                eye(stage, px, Math.max(8, 32 + sin(angle) * far * 0.6f), -24 - 14 * hash(i, 3, 430), 0.24f + 0.2f * hash(i, 4, 430), 0.7f * lid, -px * 0.012f, 0.7f);
            }
            if (t < got) {
                float gaze = along(t, 1.9f, 0, 2.1f, -0.6f, 2.4f, -0.6f, 2.55f, 0.6f, 2.8f, 0.6f, 3, 0);
                stage.glow(stage.lightBehind, 0, 34, -38, 62, alpha(look.light(), 0.5f * clamp(open) * shown));
                eye(stage, 0, mix(34, 30, come), mix(-22, 14, come), mix(1.9f, 0.5f, come), Math.min(1.1f, open), gaze, 0.55f + 0.4f * come);
                for (int i = 0; i < 40; i++) {
                    float a = (float) Math.TAU * i / 40;
                    float lash = clamp(open) * (1 - come);
                    stage.line(stage.lightBehind, cos(a) * 24, 34 + sin(a) * 20, -30, cos(a) * (34 + 8 * sin(t * 3 + i * 2)), 34 + sin(a) * (30 + 8 * sin(t * 3 + i * 2)), -30, 1.2f, 0.1f, alpha(look.paint(i), 0.7f * lash * shown), alpha(look.paint(i), 0));
                }
            }
            shock(stage, t, 1.5f, 0.9f, 90, 12, look.light());
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.3, SoundEvents.ENDERMAN_AMBIENT, 0.6, 0.6), cue(0.7, SoundEvents.ENDER_EYE_LAUNCH, 0.6, 0.7), cue(1.4, SoundEvents.ENDERMAN_STARE, 0.5, 0.7), cue(1.5, SoundEvents.WARDEN_SONIC_CHARGE, 0.7, 0.7), cue(2.6, SoundEvents.ENDER_EYE_DEATH, 0.8, 0.6), cue(3.2, SoundEvents.WARDEN_HEARTBEAT, 1, 0.8), cue(got, SoundEvents.ENDERMAN_TELEPORT, 1, 0.6), cue(got + 0.05, SoundEvents.ENDER_EYE_DEATH, 1, 1));
        }
    }

    /** It eats the ground, the stones and the light. Then it is full. */
    static final class Singularity extends VoidboundScene {
        private static final float FULL = 3.5f;

        Singularity(Look look) {
            super(look, 3.95, Leave.PULL);
        }

        @Override
        void act(Stage stage, float t) {
            float grown = smooth(t, 0.3f, FULL - 0.3f);
            float there = grown * (1 - slow(t, FULL - 0.25f, FULL));
            float back = smooth(t, got, got + 0.9f);
            look(stage, t, 0.35f * sin(t * 0.45 - 0.6), 0.2f, mix(114, 104, grown), 28, 0.016f * there + 0.05f * kick(t, got, 4));
            stage.glow(stage.lightBehind, 0, 34, -50, 85, alpha(look.light(), (0.1f + 0.35f * there) * shown));
            sky(stage, t, look.light());
            shadow(stage, 62, shown);
            ground(stage, 58, 4, 0, far -> {
                int gx = Math.round(x);
                int gz = Math.round(z);
                // The closer, the sooner it goes. What is far away stays.
                float way = far > 40 ? 0 : slow(t, 0.9f + 0.045f * far + 0.35f * hash(gx, 1, gz), 1.9f + 0.045f * far + 0.35f * hash(gx, 1, gz)) * (1 - back);
                float turn = way * 4;
                float left = 1 - way;
                float wx = x;
                x = (wx * cos(turn) - z * sin(turn)) * left;
                z = (wx * sin(turn) + z * cos(turn)) * left;
                y = mix(1.4f * noise(gx * 0.07f, 3, gz * 0.07f) - 1.2f, 32, way);
                half *= left;
                colour = alpha(blend(bright(STONE, 0.32f + 0.26f * hash(gx, 9, gz)), look.light(), 0.6f * way), shown * clamp((58 - far) * 0.09f));
            });
            if (t < FULL) {
                for (int i = 0; i < 300; i++) {
                    float ring = hash(i, 1, 440);
                    float way = (ring + t * 0.3f) % 1;
                    float far = (9 + 27 * (1 - way)) * there;
                    float angle = (float) Math.TAU * hash(i, 2, 440) + t * (2.5f + 5 * way);
                    float px = cos(angle) * far;
                    float pz = sin(angle) * far;
                    stage.cube(px, 30 + 0.3f * px + (hash(i, 3, 440) - 0.5f) * 2, pz, (0.5f + 0.7f * hash(i, 4, 440)) * there, t * 5 + i, alpha(blend(blend(0xFF7A2CE0, 0xFFFF8A3A, clamp(way * 1.8f)), 0xFFFFF0C8, clamp(way * 1.8f - 0.8f)), shown), 1, Stage.ALL);
                }
                pull(stage, 0, 30, 0, t, 120, 70, 1.3f * there, look.light());
                // The light that it bends around itself.
                stage.place(0, 30, 2, 0, (float) Math.PI / 2, 0, 1);
                stage.wave(stage.light, 0, 11.5f * there, 2.2f, alpha(0xFFFFE8C0, 0.9f * shown * clamp(there * 3)));
                stage.still();
                item(stage, t, 0, 30, 0, 0, 0, 1.1f * there, i -> {
                    // Only the hole.
                    if (x * x + y * y + z * z > 33) half = 0;
                    colour = 0xFF050308;
                    glow = 0;
                });
            } else if (t < got) {
                // For a moment there is nothing but a point.
                star(stage, 0, 30, 0, 2 + 3 * smooth(t, FULL, got), 0xFFFFFFFF);
            }
            stage.flash(alpha(0xFF000000, 0.5f * smooth(t, FULL - 0.2f, FULL) * (1 - smooth(t, got - 0.05f, got))));
            burst(stage, 0, 30, 4, t - got, 1.3f, 220, 260, 10, 1.6f, 0xFFFFFFFF, look.paint(0), 441);
            roar(stage, 0, 30, 0, t, got, got + 0.45f, 90, look.light());
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.3, SoundEvents.PORTAL_TRIGGER, 0.5, 0.5), cue(1, SoundEvents.DEEPSLATE_BREAK, 1, 0.5), cue(1.5, SoundEvents.DEEPSLATE_BREAK, 1, 0.6), cue(2, SoundEvents.DEEPSLATE_BREAK, 1, 0.7), cue(2.4, SoundEvents.BEACON_DEACTIVATE, 1, 0.5), cue(FULL - 0.3, SoundEvents.RESPAWN_ANCHOR_DEPLETE, 1, 0.5), cue(got, SoundEvents.GENERIC_EXPLODE, 0.9, 0.6), cue(got, SoundEvents.WARDEN_SONIC_BOOM, 0.6, 0.7));
        }
    }

    /** A mountain grows out of nothing, and the sky hits its top until something lies there. */
    static final class Peak extends VoidboundScene {
        private static final float[] HITS = {2.2f, 2.8f};
        private final Voxels mountain = new Voxels();

        Peak(Look look) {
            super(look, 3.5, Leave.FALL);
            for (int x = -18; x <= 18; x++) for (int z = -18; z <= 18; z++) {
                float far = (float) Math.sqrt(x * x + z * z);
                int top = Math.round(21 * (float) Math.exp(-far * 0.1f) + 7 * (noise(x * 0.35f + 7, 2, z * 0.35f + 7) - 0.3f) * Math.min(1, far / 4) - far * 0.22f);
                for (int y = -1; y <= top; y++) mountain.put(x, y, z, y > 13 + 3 * hash(x, 1, z) ? bright(0xFFE4D8FF, 0.85f + 0.2f * hash(x, y, z)) : hash(x, y, z) < 0.05f ? VOID : DARK.at(x, y, z));
            }
            mountain.done();
        }

        @Override
        void act(Stage stage, float t) {
            float there = smooth(t, 0.2f, 2);
            look(stage, t, mix(-1.5f, 0, smooth(t, 0, 3.2f)), mix(0.02f, 0.1f, there), mix(96, 112, there), mix(16, 30, there), 0.016f * smooth(t, 0.3f, 0.6f) * (1 - smooth(t, 1.7f, 2)) + 0.03f * kicks(t, 7, HITS) + 0.04f * kick(t, got, 5));
            night(stage, t, 0.16f + 0.5f * kicks(t, 6, HITS) + 0.5f * kick(t, got, 5));
            stage.place(0, -1, -8, 0, 0, 0, 1.35f);
            show(stage, mountain, 0.1f, i -> {
                int column = (int) (x * 40 + z);
                float far = (float) Math.sqrt(x * x + z * z);
                float up = quick(t, 0.2f + 0.05f * far + 0.3f * hash(column, 1, 450), 1.3f + 0.05f * far + 0.3f * hash(column, 1, 450));
                y -= (1 - up) * 24;
                if (y < -1) half = 0;
                if (colour == VOID) glow = 0.6f + 0.4f * sin(t * 4 + column);
                // The hits light up the top.
                colour = alpha(blend(colour, look.light(), clamp(y / 16) * 0.7f * (kicks(t, 4, HITS) + kick(t, got, 2))), shown);
            });
            stage.still();
            for (int i = 0; i < 90; i++) {
                float angle = (float) Math.TAU * hash(i, 1, 451) + t * (0.5f + 0.3f * hash(i, 2, 451));
                float far = 25 + 16 * hash(i, 3, 451);
                stage.cube(cos(angle) * far, 7 + 5 * hash(i, 4, 451), sin(angle) * far - 8, (0.6f + 1.2f * hash(i, 5, 451)) * there, angle, alpha(bright(0xFF6A5A90, 0.8f + 0.5f * hash(i, 6, 451)), 0.85f * shown), 0.25f, Stage.ALL);
            }
            for (int hit = 0; hit < HITS.length + 1; hit++) {
                float at = hit < HITS.length ? HITS[hit] : got;
                if (t < at || t > at + 0.3f) continue;
                bolt(stage, t, (hit - 1) * 30, 100, -20, 0, 27, -8, 8, 0.9f + 0.3f * hit, look.light(), 452 + hit);
                burst(stage, 0, 28, -4, t - at, 0.3f, 50, 120, 20, 0.9f, 0xFFFFFFFF, look.light(), 455 + hit);
            }
            stage.flash(alpha(look.light(), 0.25f * kicks(t, 9, HITS)));
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.2, SoundEvents.WARDEN_EMERGE, 0.6, 0.6), cue(0.5, SoundEvents.DEEPSLATE_PLACE, 1, 0.5), cue(0.9, SoundEvents.DEEPSLATE_PLACE, 1, 0.6), cue(1.3, SoundEvents.DEEPSLATE_PLACE, 1, 0.7), cue(HITS[0], SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7, 1.1), cue(HITS[1], SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8, 0.9), cue(got, SoundEvents.LIGHTNING_BOLT_THUNDER, 1, 0.7), cue(got + 0.05, SoundEvents.ENDER_EYE_DEATH, 1, 0.8));
        }
    }

    /** Three tears in the world run up to one point, and pull themselves into it. */
    static final class Apex extends VoidboundScene {
        private static final float TOP = 54;
        private final Voxels rock = new Voxels().ball(0, 0, 0, 2.6f, 2, 2.3f, DARK).done();

        Apex(Look look) {
            super(look, 3.7, Leave.BLOW);
        }

        /** Where a tear is, so far along. It is never straight. */
        private static float[] tear(int i, float way, float top, float wide) {
            float angle = (float) Math.TAU * i / 3 + (float) Math.PI / 6;
            float off = 7 * (1 - way) * Math.min(1, way * 5) * wide;
            int knot = Math.round(way * 12);
            return new float[] {cos(angle) * 36 * (1 - way) * wide + (hash(knot, i, 460) - 0.5f) * off, mix(30 * (1 - wide), top, way), sin(angle) * 30 * (1 - way) * wide - 4 + (hash(knot, i, 461) - 0.5f) * off};
        }

        @Override
        void act(Stage stage, float t) {
            float grown = smooth(t, 0.4f, 2);
            float open = smooth(t, 1.6f, 2.5f);
            float in = slow(t, 2.9f, got);
            float wide = 1 - in;
            float top = mix(TOP, 30, in);
            look(stage, t, 0.9f * smooth(t, 0, got) - 0.9f, 0.12f, mix(122, 108, in), 30, 0.006f * grown + 0.016f * open * (1 - smooth(t, got, got + 0.1f)) + 0.035f * kick(t, got, 5));
            night(stage, t, 0.14f + 0.3f * open);
            if (t < got) for (int i = 0; i < 3; i++) {
                int parts = 12;
                float[] a = tear(i, 0, top, wide);
                for (int part = 0; part < parts && part / (float) parts < grown; part++) {
                    float[] b = tear(i, (part + 1f) / parts, top, wide);
                    // Widest in the middle.
                    float thick0 = (0.4f + 3.2f * open * sin(Math.PI * part / parts)) * (0.3f + 0.7f * wide);
                    float thick1 = (0.4f + 3.2f * open * sin(Math.PI * (part + 1) / parts)) * (0.3f + 0.7f * wide);
                    stage.line(stage.lightBehind, a[0], a[1], a[2], b[0], b[1], b[2], thick0 * 2.6f, thick1 * 2.6f, alpha(look.paint(i), 0.5f * shown), alpha(look.paint(i), 0.5f * shown));
                    stage.line(stage.light, a[0], a[1], a[2], b[0], b[1], b[2], thick0, thick1, alpha(look.light(), shown), alpha(look.light(), shown));
                    stage.line(stage.light, a[0], a[1], a[2], b[0], b[1], b[2], thick0 * 0.35f, thick1 * 0.35f, alpha(0xFFFFFFFF, shown), alpha(0xFFFFFFFF, shown));
                    a = b;
                }
                // The sides of the pyramid, like thin glass.
                float[] foot = tear(i, 0, top, wide);
                float[] next = tear((i + 1) % 3, 0, top, wide);
                float glass = smooth(t, 2, 2.6f) * shown;
                stage.triangle(stage.lightBehind, foot[0], foot[1], foot[2], next[0], next[1], next[2], 0, top, -4, alpha(look.paint(i), 0.05f * glass), alpha(look.paint(i), 0.05f * glass), alpha(look.light(), 0.5f * glass));
                stage.glow(stage.lightBehind, foot[0], foot[1] + 1, foot[2], 12 * open * wide, alpha(look.light(), 0.5f * shown));
            }
            if (t < got) {
                float point = smooth(t, 1.8f, 2.2f);
                star(stage, 0, top, -4, 6 * point * (1 + 0.2f * sin(t * 24)), blend(look.light(), 0xFFFFFFFF, 0.4f));
            }
            for (int i = 0; i < 22; i++) {
                float lift = smooth(t, 1 + 0.05f * i, 2 + 0.05f * i);
                float fly = Math.max(0, t - got);
                float angle = (float) Math.TAU * hash(i, 1, 462) + t * (0.5f + 0.6f * in);
                float far = (22 + 26 * hash(i, 2, 462)) * (1 - 0.45f * in) + 90 * fly;
                if (lift <= 0 || fly > 1) continue;
                stage.place(cos(angle) * far, mix(-6, 8 + 44 * hash(i, 3, 462), lift), sin(angle) * far * 0.8f - 6, t + i, t * 0.7f, 0, (0.5f + 0.9f * hash(i, 4, 462)) * (1 - fly));
                show(stage, rock, 0.12f, c -> colour = alpha(blend(colour, look.light(), 0.2f * open), shown));
                stage.still();
            }
            roar(stage, 0, 30, 8, t, got, got + 0.4f, 64, look.light());
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.4, SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.8, 0.6), cue(1, SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 0.6), cue(1.4, SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 0.7), cue(1.9, SoundEvents.END_PORTAL_SPAWN, 0.5, 1.4), cue(2.9, SoundEvents.BREEZE_WHIRL, 1, 0.7), cue(got, SoundEvents.WIND_CHARGE_BURST, 1, 0.6), cue(got + 0.05, SoundEvents.ENDERMAN_TELEPORT, 1, 0.5));
        }
    }

    /** He comes out of the void, and hits the ground with his sword. Only his helmet stays. */
    static final class VoidKnight extends VoidboundScene {
        private static final float SLAM = 2.5f;
        private final Voxels body = new Voxels();

        VoidKnight(Look look) {
            super(look, 3.7, Leave.CUT);
            for (int side = -1; side <= 1; side += 2) {
                pair(body, side, 1, 0, -2, 5, 11, 2, DARK);
                pair(body, side, 1, 0, 3, 5, 1, 4, STEEL);
                body.ball(side * 9, 22, 0, 4, 3.4f, 4, STEEL).bar(side * 9, 20, 0, side * 2, 15, 7, 1.9f, 1.6f, DARK);
            }
            body.box(-6, 10, -3, 6, 24, 3, DARK).box(-4, 16, 4, 4, 22, 4, STEEL).box(-6, 10, 3, 6, 11, 3, (x, y, z) -> look.light());
            body.box(-7, 2, -5, 7, 23, -5, (x, y, z) -> hash(x, 1, 3) * 5 > y - 1 ? 0xFF1A1030 : bright(0xFF5A2CA0, 0.7f + 0.4f * hash(x, y, z)));
            body.box(-1, 1, 8, 1, 13, 8, (x, y, z) -> x == 0 ? look.light() : 0xFF4A3C78).box(0, -1, 8, 0, 0, 8, (x, y, z) -> look.light()).box(-4, 14, 8, 4, 14, 9, STEEL).box(0, 15, 8, 0, 19, 8, (x, y, z) -> 0xFF2A1C40).done();
        }

        @Override
        void act(Stage stage, float t) {
            float up = smooth(t, 0.4f, 1.6f);
            float jump = 9 * smooth(t, 2, 2.3f) * (1 - slow(t, 2.3f, SLAM));
            float gone = smooth(t, 2.9f, got);
            look(stage, t, 0.35f * sin(t * 0.55 - 0.7), 0.1f, mix(116, 104, smooth(t, 0, SLAM)), 25, 0.008f * up * (1 - smooth(t, 1.5f, 1.7f)) + 0.05f * kick(t, SLAM, 5) + 0.02f * kick(t, got, 6));
            night(stage, t, 0.14f + 0.35f * kick(t, SLAM, 3));
            float pool = smooth(t, 0.1f, 0.6f) * (1 - smooth(t, 1.7f, 2.3f));
            for (int i = 0; i < 7 && pool > 0; i++) {
                float way = (i / 7f + t * 0.5f) % 1;
                stage.wave(stage.lightBehind, 0.4f, 2 + 24 * way * pool, 4, alpha(look.paint(i), 0.8f * (1 - way) * pool * shown));
            }
            if (pool > 0) fire(stage, 0, 0, -2, t, 40, 15 * pool, 12 * pool, look.light(), look.paint(0), 470);
            if (t < got) {
                float cy = mix(-46, 0.5f, up) + jump;
                stage.place(0, cy, 0, 0, 0, 0, 1);
                Move dust = i -> {
                    if (y + cy < -1) half = 0;
                    if (colour == look.light()) glow = smooth(t, 1.6f, 1.9f);
                    // He goes from his feet up.
                    float away = smooth(gone * 1.6f - y / 50 - 0.3f * hash(i, 1, 471), 0, 0.4f);
                    x += away * 14 * (hash(i, 2, 471) - 0.5f);
                    y += away * 26 * hash(i, 3, 471);
                    half *= 1 - away;
                    colour = alpha(blend(colour, look.light(), away), shown);
                };
                show(stage, body, 0.12f, dust);
                // His helmet, already on its way to where you get it.
                item(stage, t, 0, cy + mix(32, 29.5f, gone), mix(0, 14, gone), 0, 0.03f * sin(t * 40) * kick(t, SLAM, 4), 0.72f + 0.28f * gone, i -> {
                    if (y * look.size() + cy + 32 < -1) half = 0;
                    if (colour == 0xFFE08AFF) glow = smooth(t, 1.6f, 1.9f);
                    else glow = 0.16f;
                });
                if (t > 1.6f) for (int side = -1; side <= 1; side += 2) stage.glow(stage.light, side * 2.6f, cy + mix(33, 31, gone), 10, 4, alpha(0xFFE08AFF, 0.6f * smooth(t, 1.6f, 1.9f) * shown));
            }
            // Cracks run out from the sword.
            float crack = quick(t, SLAM, SLAM + 0.35f) * (1 - smooth(t, got + 0.8f, got + 1.5f));
            if (crack > 0) for (int i = 0; i < 9; i++) {
                float angle = (float) Math.TAU * (i + 0.6f * hash(i, 1, 472)) / 9;
                float px = 0;
                float pz = 8;
                for (int part = 1; part <= 5; part++) {
                    float far = 9 * part * crack;
                    float bent = angle + 0.5f * (hash(i, part, 473) - 0.5f);
                    float nx = cos(bent) * far;
                    float nz = 8 + sin(bent) * far;
                    stage.line(stage.light, px, 0.6f, pz, nx, 0.6f, nz, 0.7f - 0.12f * (part - 1), 0.7f - 0.12f * part, alpha(look.light(), 0.9f * crack * shown), alpha(look.light(), 0.9f * crack * shown));
                    px = nx;
                    pz = nz;
                }
            }
            rubble(stage, 0, 0, 8, t - SLAM, 1.5f, 80, 50, 34, 1.5f, i -> bright(STONE, 0.5f + 0.4f * hash(i, 1, 474)), 0.1f, 475);
            shock(stage, t, SLAM, 0.8f, 90, 14, look.light());
            stage.flash(alpha(look.light(), 0.35f * kick(t, SLAM, 8)));
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.2, SoundEvents.PORTAL_TRIGGER, 0.4, 0.7), cue(0.6, SoundEvents.WARDEN_EMERGE, 0.6, 0.9), cue(1.6, SoundEvents.ENDERMAN_STARE, 0.4, 0.6), cue(2, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.5), cue(SLAM, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, 0.7), cue(SLAM + 0.02, SoundEvents.GENERIC_EXPLODE, 0.5, 0.8), cue(3, SoundEvents.SOUL_ESCAPE, 1, 0.7), cue(got, SoundEvents.ARMOR_EQUIP_NETHERITE, 1, 0.8));
        }
    }

    /** One half is of the sun and the other one of the night. They meet when the moon covers the sun. */
    static final class EclipsedKnight extends VoidboundScene {
        private final Voxels disc = new Voxels().ball(0, 0, 0, 9, 9, 3, Voxels.plain(0xFFFFFFFF)).done();

        EclipsedKnight(Look look) {
            super(look, 3.9, Leave.FLICKER);
        }

        @Override
        void act(Stage stage, float t) {
            float covered = smooth(t, 1, 3);
            float near = slow(t, 3.1f, got);
            look(stage, t, 0.14f * sin(t * 0.6), 0.04f, mix(120, 106, smooth(t, 0, got)), 32, 0.014f * near * (1 - smooth(t, got, got + 0.1f)) + 0.04f * kick(t, got, 5));
            night(stage, t, 0.4f - 0.28f * covered + 0.3f * smooth(t, got, got + 0.2f));
            float there = pop(t, 0.1f, 0.6f) * (1 - smooth(t, got + 2.6f, got + 3.3f));
            float corona = covered * (0.9f + 0.1f * sin(t * 6));
            stage.glow(stage.lightBehind, 0, 62, -46, mix(56, 42, covered), alpha(look.light(), 0.9f * there * shown));
            for (int i = 0; i < 36; i++) {
                float angle = (float) Math.TAU * i / 36 + 0.1f * t;
                float far = 15 + (8 + 12 * hash(i, 1, 480)) * (0.4f + corona) * (0.8f + 0.2f * sin(t * 4 + i * 1.7));
                stage.line(stage.lightBehind, cos(angle) * 12, 62 + sin(angle) * 12, -46, cos(angle) * far, 62 + sin(angle) * far, -46, 1.3f * there, 0.05f, alpha(0xFFFFE8A0, 0.8f * there * shown), alpha(look.light(), 0));
            }
            stage.place(0, 62, -42, 0, 0, 0, 1.3f * Math.max(0, there));
            show(stage, disc, 1, i -> colour = alpha(0xFFFFF0B0, shown));
            stage.place(mix(60, 0, covered), mix(74, 62, covered), -36, 0, 0, 0, 1.34f * Math.max(0, there) * smooth(t, 0.8f, 1.2f));
            show(stage, disc, 0, i -> colour = alpha(0xFF0A0810, shown));
            stage.still();
            if (t < got) for (int side = -1; side <= 1; side += 2) {
                boolean sun = side < 0;
                float come = pop(t, sun ? 0.4f : 0.7f, sun ? 1 : 1.3f);
                float far = (mix(70, 26, come) + 2 * sin(t * 2)) * (1 - near);
                int light = sun ? 0xFFFFD86A : VOID;
                float px = side * far;
                stage.glow(stage.lightBehind, px, 30, -4, 24, alpha(light, 0.55f * shown));
                stage.place(px, 30 + 3 * sin(t * 2.2 + side) * (1 - near), 14 * near, side * -(0.6f + 0.2f * sin(t * 1.6)) * (1 - near), 0, side * 0.12f * (1 - near), (float) look.size());
                show(stage, item, 0.3f, i -> {
                    if (sun == x >= 0) half = 0;
                    // Where it has been cut.
                    if (x == 0 || x == -1) {
                        faces = Stage.ALL;
                        glow = 0.9f;
                        colour = light;
                    } else if (sun) colour = blend(colour, blend(0xFFFFC23A, 0xFFFFFFFF, 0.5f * hash(i, 1, 481)), 0.75f);
                    else colour = blend(colour, 0xFF1A1030, 0.5f);
                    colour = alpha(colour, shown);
                });
                stage.still();
                for (int i = 0; i < 46; i++) {
                    float way = (hash(i, 1, 482) + t * 0.8f) % 1;
                    float sy = 30 + (hash(i, 2, 482) - 0.5f) * 26;
                    stage.spark(stage.light, mix(px, 0, way), mix(sy, 30, way), 12, 0.9f * (1 - way), t * 4 + i, alpha(light, 0.9f * come * shown * Math.min(1, way * 5)));
                }
                if (near > 0.1f) bolt(stage, t, px, 34 + 6 * side, 14, 0, 30, 14, 4, 0.5f, light, 483 + side);
            }
            burst(stage, 0, 30, 14, t - got, 1, 130, 170, 8, 1.2f, 0xFFFFD86A, VOID, 486);
            roar(stage, 0, 30, 10, t, got, got + 0.35f, 60, look.light());
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.4, SoundEvents.BEACON_ACTIVATE, 0.8, 1.3), cue(0.8, SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.8, 0.5), cue(1.4, SoundEvents.BEACON_AMBIENT, 1, 0.6), cue(2.6, SoundEvents.BELL_RESONATE, 0.8, 0.6), cue(3.2, SoundEvents.BEACON_POWER_SELECT, 0.8, 0.6), cue(got, SoundEvents.ANVIL_LAND, 0.6, 0.7), cue(got, SoundEvents.GENERIC_EXPLODE, 0.4, 1.2), cue(got + 0.1, SoundEvents.ARMOR_EQUIP_NETHERITE, 1, 0.7));
        }
    }
}
