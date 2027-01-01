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

/** The drops of Sven and Fenrir: the wolves, the moon, and the chain that was to hold them. */
abstract class FenrirScene extends Story {
    private static final int EYE = 0xFFFF3A2A;
    private static final Voxels.Paint FUR = (x, y, z) -> bright(blend(0xFF4A505E, 0xFF8A92A2, noise(x * 0.25f + 9, y * 0.25f + 9, z * 0.14f + 9)), 0.72f + 0.45f * hash(x, y, z / 2));

    private FenrirScene(Look look, double got, Leave leave) {
        super(look, got, leave);
    }

    /** The head of a wolf that looks along Z, with the lower jaw that opens. */
    static Maw wolf() {
        Voxels head = new Voxels().ball(0, 1, -1, 6, 5.2f, 5.5f, FUR).ball(0, -1, -6, 7.5f, 6.5f, 4, FUR);
        for (int z = 3; z <= 12; z++) {
            int wide = z < 7 ? 3 : 2;
            head.box(-wide, -1, z, wide, z < 5 ? 3 : 1, z, FUR).box(-wide + 1, -1, z, wide - 1, -1, z, (x, y, a) -> 0xFF5A1420);
        }
        head.box(-1, 1, 12, 1, 2, 13, (x, y, z) -> 0xFF14141A);
        for (int side = -1; side <= 1; side += 2) {
            head.bar(side * 4, 5, -2, side * 5, 12, -3, 2.2f, 0.7f, FUR).put(side * 4, 7, 0, 0xFF9A6A74).put(side * 4, 8, 0, 0xFF9A6A74);
            pair(head, side, 2, 3, 4, 4, 3, 5, (x, y, z) -> EYE).box(side * 3, 4, 5, side * 3, 4, 5, (x, y, z) -> 0xFF22242C);
            head.box(side * 2, -4, 11, side * 2, -2, 11, (x, y, z) -> 0xFFFFF6E0).put(side * 2, -2, 8, 0xFFFFF6E0).put(side * 3, -2, 5, 0xFFFFF6E0);
        }
        Voxels jaw = new Voxels();
        for (int z = -2; z <= 10; z++) {
            int wide = z < 6 ? 3 : 2;
            jaw.box(-wide, -3, z, wide, -2, z, (x, y, a) -> y == -2 && Math.abs(x) < wide ? 0xFFB03A4A : FUR.at(x, y, a));
        }
        return new Maw(head.done(), jaw.put(-2, -1, 10, 0xFFFFF6E0).put(2, -1, 10, 0xFFFFF6E0).put(-2, -1, 7, 0xFFFFF6E0).put(2, -1, 7, 0xFFFFF6E0).done());
    }

    /** As big as in the old stories, and with a few craters. */
    static Voxels moon() {
        return new Voxels().ball(0, 0, 0, 14, 14, 14, (x, y, z) -> bright(blend(0xFFB8BCD0, 0xFFFFFBEA, smooth(noise(x * 0.2f + 20, y * 0.2f + 20, z * 0.2f + 20), 0.38f, 0.56f)), 0.92f + 0.1f * hash(x, y, z))).done();
    }

    /** A big tooth, bent, and darker where it was in the jaw. */
    static Voxels fang() {
        Voxels.Paint bone = (x, y, z) -> bright(blend(0xFFF6EAD0, 0xFF9A7468, smooth(y + 3 * hash(x, 1, z), 2, 15)), 0.86f + 0.2f * hash(x, y / 2, z));
        return new Voxels().bar(-2, 13, 0, 1, 2, 0, 5, 3.9f, bone).bar(1, 2, 0, 0, -8, 1, 3.9f, 2, bone).bar(0, -8, 1, -3, -14, 2, 2, 0.5f, bone).done();
    }

    /** The head somewhere, with a wild look. */
    void head(Stage stage, Maw wolf, float px, float py, float pz, float yaw, float pitch, float roll, float size, float open) {
        if (size <= 0) return;
        stage.place(px, py, pz, yaw, pitch, roll, size);
        bite(stage, wolf, open, 0.14f, EYE, i -> {});
    }

    // ---- The films ----

    /** One howls at the moon, then all of them. And the moon answers. */
    static final class Howl extends FenrirScene {
        private static final float[] HOWLS = {1, 1.9f, 2.7f};
        private final Maw wolf = wolf();
        private final Voxels moon = moon();
        private final Voxels body = new Voxels();
        private final Voxels rock = new Voxels().ball(0, 0, 0, 20, 9, 11, (x, y, z) -> bright(y > 6 ? 0xFFDCE6F0 : 0xFF5A6070, 0.75f + 0.35f * hash(x, y, z))).done();

        Howl(Look look) {
            super(look, 3.7, Leave.BLOW);
            // It sits and looks along Z.
            body.bar(0, 4, -8, 0, 17, 3, 5.5f, 5, FUR).ball(0, 3, -8, 6.5f, 5.5f, 6, FUR).bar(0, 1, -12, 4, 2, -20, 2.4f, 1.4f, FUR);
            for (int side = -1; side <= 1; side += 2) body.bar(side * 3, 13, 5, side * 3, 0, 6, 1.9f, 1.5f, FUR).bar(side * 5, 2, -5, side * 5, -1, 2, 2.2f, 1.4f, FUR);
            body.done();
        }

        @Override
        void act(Stage stage, float t) {
            float howl = 0;
            for (float at : HOWLS) howl += smooth(t, at - 0.15f, at) * (1 - smooth(t, at + 0.5f, at + 0.7f));
            float answer = smooth(t, HOWLS[2], got);
            look(stage, t, mix(-0.12f, 0.06f, smooth(t, 0, got)), 0.05f, mix(122, 112, smooth(t, 0, got)), 33, 0.005f * howl + 0.03f * kick(t, got, 5));
            night(stage, t, 0.12f + 0.2f * answer);
            float gone = 1 - slow(t, out, out + 0.5f);
            stage.glow(stage.lightBehind, 20, 54, -46, 58, alpha(0xFFDCE8FF, (0.55f + 0.35f * answer) * shown));
            stage.place(20, mix(40, 54, smooth(t, 0, 2)), -46, t * 0.06f, 0, 0, 1.55f);
            show(stage, moon, 0.85f, i -> colour = alpha(blend(colour, look.light(), 0.4f * answer), shown));
            // The pack looks over the hill, and joins in.
            float all = smooth(t, HOWLS[2] - 0.15f, HOWLS[2]) * (1 - smooth(t, HOWLS[2] + 0.7f, HOWLS[2] + 0.9f));
            for (int i = 0; i < 8; i++) {
                float up = pop(t, HOWLS[1] + 0.07f * i, HOWLS[1] + 0.3f + 0.07f * i) * gone;
                float ex = -18 + i * 12 + 4 * hash(i, 1, 700);
                head(stage, wolf, ex, -14 + 15 * up, -34 - 9 * hash(i, 2, 700), (20 - ex) * 0.02f, -0.8f * all, 0, (0.55f + 0.2f * hash(i, 3, 700)) * up, 0.5f * all);
            }
            stage.place(-34, -1, -6, 0.3f, 0, 0, gone);
            show(stage, rock, 0.1f, i -> colour = alpha(colour, shown));
            stage.place(-34, 9, -6, 1.15f, 0, 0, 1.1f * gone);
            show(stage, body, 0.1f, i -> colour = alpha(colour, shown));
            stage.join(0, 20, 6, 0, -0.95f * howl, 0, 0.85f);
            bite(stage, wolf, 0.5f * howl, 0.14f, EYE, i -> {});
            for (float at : HOWLS) for (int ring = 0; ring < 5; ring++) {
                // The sound goes up to the moon.
                float way = (t - at - 0.1f * ring) / 0.9f;
                if (way <= 0 || way >= 1) continue;
                stage.place(mix(-20, 20, way), mix(42, 54, way), mix(-2, -30, way), 1.1f, (float) Math.PI / 2 - 0.35f, 0, 1);
                stage.wave(stage.light, 0, 3 + 15 * way, 1.6f, alpha(look.light(), 0.6f * (1 - way) * shown));
                stage.still();
            }
            if (t > HOWLS[2] + 0.3f && t < got) {
                float way = slow(t, HOWLS[2] + 0.3f, got);
                stage.line(stage.light, 20, 54, -30, mix(20, 0, way), mix(54, 30, way), mix(-30, 12, way), 0.3f, 2.5f, alpha(look.light(), 0.2f), 0xFFFFFFFF);
                star(stage, mix(20, 0, way), mix(54, 30, way), mix(-30, 12, way), 4 + 6 * way, 0xFFFFFFFF);
            }
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.2, SoundEvents.SNOW_STEP, 1, 0.8), cue(0.5, SoundEvents.SNOW_STEP, 1, 0.9), cue(HOWLS[0], SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0), 0.35, 1.3), cue(HOWLS[0], SoundEvents.GHAST_WARN, 0.25, 0.7), cue(HOWLS[1], SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0), 0.35, 1.5), cue(HOWLS[2], SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0), 0.35, 1.7), cue(HOWLS[2] + 0.3, SoundEvents.BEACON_POWER_SELECT, 0.8, 1.4), cue(got, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.8));
        }
    }

    /** Six impossible things hold the wolf. This time it is one too few. */
    static final class Gleipnir extends FenrirScene {
        private static final float[] PULLS = {0.9f, 1.7f, 2.4f};
        private static final float SNAP = 3.05f;
        private static final float[][] STAKES = {{-62, 6, 10}, {62, 6, 10}, {-50, 66, -30}, {50, 66, -30}};
        private final Maw wolf = wolf();
        private final Voxels ring = new Voxels();

        Gleipnir(Look look) {
            super(look, 3.7, Leave.CUT);
            for (int i = 0; i < 40; i++) ring.put(Math.round(2 * cos(i * 0.157)), 0, Math.round(3.4f * sin(i * 0.157)), 0xFF8A90A4);
            ring.done();
        }

        @Override
        void act(Stage stage, float t) {
            float pulls = smooth(t, SNAP - 0.3f, SNAP);
            for (float at : PULLS) pulls += smooth(t, at, at + 0.15f) * (1 - smooth(t, at + 0.3f, at + 0.7f));
            float pull = Math.min(1, pulls);
            float free = quick(t, SNAP, SNAP + 0.5f);
            look(stage, t, 0.08f * sin(t * 0.7), 0.04f, mix(116, 104, smooth(t, 0, SNAP)), 31, 0.006f * pull + 0.02f * kicks(t, 7, PULLS) + 0.035f * kick(t, SNAP, 5) + 0.03f * kick(t, got, 5));
            night(stage, t, 0.14f + 0.2f * pull);
            float hx = 7 * sin(t * 2.1) * (1 - free) + 2 * pull * sin(t * 37);
            float hy = 34 + 10 * free;
            float hz = mix(-26, -12, pull) - 30 * slow(t, got - 0.1f, got + 0.5f);
            float there = 1 - smooth(t, got + 0.2f, got + 0.8f);
            stage.glow(stage.lightBehind, hx, hy, -40, 56, alpha(EYE, 0.3f * shown * there));
            head(stage, wolf, hx, hy, hz, 0.25f * sin(t * 2.1) * (1 - pull), -0.3f * free, 0.12f * pull * sin(t * 9), 2.5f * there, 0.25f + 0.7f * pull);
            for (int chain = 0; chain < STAKES.length; chain++) {
                float[] stake = STAKES[chain];
                boolean first = chain == 1;
                float loose = first ? free : 0.7f * free;
                int links = 15;
                for (int i = 0; i <= links; i++) {
                    float share = i / (float) links;
                    // The one on the right gives the link away.
                    if (first && i == 9 && t >= SNAP) continue;
                    float nx = mix(stake[0], hx + Math.signum(stake[0]) * 15, share);
                    float ny = mix(stake[1], hy - 6, share) - (1 - pull) * 9 * sin(share * Math.PI) - loose * 40 * share * (first ? share : 0.5f);
                    float nz = mix(stake[2], hz - 4, share);
                    aim(stage, nx, Math.max(1, ny), nz, hx - stake[0], hy - stake[1], hz - stake[2], 1.05f * there);
                    int number = i;
                    show(stage, ring, 0.2f, c -> {
                        // Every other link stands across.
                        if (number % 2 == 0) {
                            y = x;
                            x = 0;
                        }
                        faces = Stage.ALL;
                        float runes = clamp(sin(number * 0.9 - t * 7) * 2 - 0.8f) * 0.5f + pull * 0.5f;
                        colour = alpha(blend(colour, look.light(), runes), shown);
                        glow = 0.2f + 0.7f * runes;
                    });
                    stage.still();
                }
            }
            if (t >= SNAP && t < got) {
                float way = smooth(t, SNAP, got);
                item(stage, t, mix(36, 0, way), 30 + 20 * sin(way * Math.PI), mix(-6, 14, way), t * 12 * (1 - way), t * 9 * (1 - way), mix(0.35f, 1, way), i -> {});
            }
            burst(stage, 34, 28, 4, t - SNAP, 0.8f, 90, 120, 30, 1, 0xFFFFFFFF, look.light(), 710);
            roar(stage, hx, hy, hz + 30, t, SNAP, SNAP + 0.5f, 55, look.light());
            shock(stage, t, SNAP, 0.8f, 100, 12, look.light());
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.2, SoundEvents.CHAIN_PLACE, 1, 0.7), cue(0.4, SoundEvents.WOLF_SOUNDS.values().iterator().next().adultSounds().growlSound(), 1, 0.5), cue(PULLS[0], SoundEvents.CHAIN_HIT, 1, 0.6), cue(PULLS[1], SoundEvents.CHAIN_HIT, 1, 0.7), cue(PULLS[1], SoundEvents.RAVAGER_AMBIENT, 0.8, 0.8), cue(PULLS[2], SoundEvents.CHAIN_HIT, 1, 0.8), cue(PULLS[2] + 0.2, SoundEvents.ANVIL_LAND, 0.2, 1.8), cue(SNAP, SoundEvents.CHAIN_BREAK, 1, 0.6), cue(SNAP, SoundEvents.SHIELD_BREAK, 1, 0.7), cue(SNAP + 0.1, SoundEvents.RAVAGER_ROAR, 1, 0.8), cue(got, SoundEvents.CHAIN_PLACE, 1, 1.2));
        }
    }

    /** Something wants to have it back, and the door does not hold. */
    static final class Claw extends FenrirScene {
        private static final float[] SLASHES = {0.9f, 1.7f, 2.5f};
        /** Each leans another way: the middle, and how far it goes across on its way up. */
        private static final float[][] CUTS = {{-16, 0.5f}, {17, -0.45f}, {0, 0.1f}};

        Claw(Look look) {
            super(look, 3.3, Leave.CUT);
        }

        /** How far a place is from the closest of the three claws, and 99 if they have not been there. */
        private static float cut(float px, float py, float t) {
            float least = 99;
            for (int i = 0; i < SLASHES.length; i++) {
                float reached = mix(66, -6, quick(t, SLASHES[i], SLASHES[i] + 0.16f));
                if (t < SLASHES[i] || py < reached) continue;
                for (int claw = -1; claw <= 1; claw++) least = Math.min(least, Math.abs(px - CUTS[i][0] - claw * 9 - CUTS[i][1] * (py - 30)));
            }
            return least;
        }

        @Override
        void act(Stage stage, float t) {
            float since = t - got + 0.15f;
            look(stage, t, 0.12f * sin(t * 0.7), 0.04f, mix(108, 100, smooth(t, 0, got)), 30, 0.035f * kicks(t, 7, SLASHES) + 0.035f * kick(t, got, 5));
            float wild = (smooth(t, SLASHES[0], SLASHES[0] + 0.2f) + smooth(t, SLASHES[1], SLASHES[1] + 0.2f) + smooth(t, SLASHES[2], SLASHES[2] + 0.2f)) / 3;
            stage.glow(stage.lightBehind, 0, 32, -40, 90, alpha(0xFFFF2A1A, (0.2f + 0.6f * wild) * shown));
            stage.rays(0, 30, -40, 110 * wild, t * 0.4f, alpha(0xFFFF5A3A, 0.4f * shown * (1 - smooth(t, got, got + 1))));
            floor(stage, look.ground());
            if (since < 1.5f) for (int gx = -18; gx <= 18; gx++) for (int gy = 0; gy < 23; gy++) {
                float px = gx * 3;
                float py = gy * 3 + 1;
                // Round above, like the door of a hall.
                if (py > 42 && Math.hypot(px, (py - 42) * 1.9f) > 55) continue;
                float gap = cut(px, py, t);
                if (gap < 1.9f) continue;
                boolean iron = gy == 4 || gy == 15;
                int wood = iron ? 0xFF3A3C48 : Math.floorMod(gx, 5) == 0 ? 0xFF3A2618 : 0xFF7A5030;
                x = px;
                y = py;
                z = -4 + 1.5f * kicks(t, 9, SLASHES) * hash(gx, gy, 720);
                half = 1.52f;
                roll = 0;
                faces = Stage.ALL;
                apart(gx * 31 + gy, since, 1.1f, 721);
                if (since > 0) {
                    z += since * 90 * hash(gx, gy, 722);
                    x += since * px * 1.6f;
                }
                stage.cube(x, y, z, half, roll, alpha(blend(bright(wood, 0.7f + 0.4f * hash(gx, iron ? gy : gy / 4, 723)), 0xFFFF4A2A, gap < 4.6f ? 0.45f : 0), shown), gap < 4.6f ? 0.5f : 0.1f, faces);
            }
            for (int i = 0; i < SLASHES.length; i++) {
                float way = quick(t, SLASHES[i], SLASHES[i] + 0.16f);
                float fade = kick(t, SLASHES[i] + 0.1f, 5) * (way > 0 ? 1 : 0) + (t < SLASHES[i] + 0.1f && way > 0 ? 1 : 0);
                if (fade <= 0.02f) continue;
                for (int claw = -1; claw <= 1; claw++) {
                    float high = mix(66, -4, way);
                    float from = CUTS[i][0] + claw * 9;
                    stage.line(stage.light, from + CUTS[i][1] * 36, 66, 2, from + CUTS[i][1] * (high - 30), high, 2, 0.3f, 1.8f, alpha(0xFFFF2A1A, 0.6f * Math.min(1, fade)), alpha(0xFFFFE0D0, Math.min(1, fade)));
                }
                rubble(stage, CUTS[i][0], 26, 4, t - SLASHES[i], 1.3f, 40, 34, 20, 1, k -> bright(0xFF7A5030, 0.6f + 0.5f * hash(k, 1, 724)), 0.15f, 725 + i);
            }
            if (t > SLASHES[2] + 0.2f && t < got) {
                float come = slow(t, SLASHES[2] + 0.2f, got);
                item(stage, t, 0, 30, mix(-34, 14, come), 0, 0.3f * sin(t * 22) * (1 - come), 0.8f, i -> glow = 0.5f);
            }
            burst(stage, 0, 30, 4, since, 0.9f, 120, 150, 30, 1.1f, 0xFFFFE0A0, 0xFFFF2A1A, 729);
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.3, SoundEvents.RAVAGER_AMBIENT, 0.7, 0.7), cue(SLASHES[0], SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.7), cue(SLASHES[0], SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 0.6, 0.9), cue(SLASHES[1], SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.8), cue(SLASHES[1], SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 0.6, 1), cue(SLASHES[2], SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.9), cue(SLASHES[2], SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 0.6, 1.1), cue(got - 0.15, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.8, 0.8), cue(got, SoundEvents.RAVAGER_ROAR, 0.8, 1.1));
        }
    }

    /** It jumps at the moon and bites. The moon is harder. */
    static final class Fang extends FenrirScene {
        private static final float BITE = 1.9f;
        private static final float CRACK = 2.7f;
        private final Maw wolf = wolf();
        private final Voxels moon = moon();
        /** What it has in its mouth is missing for good. */
        private final Voxels bitten = new Voxels();

        Fang(Look look) {
            super(look, 3.6, Leave.FALL);
            for (int i = 0; i < moon.size; i++) {
                int x = moon.x[i];
                int y = moon.y[i];
                int z = moon.z[i];
                float deep = (float) Math.sqrt((x + 12) * (x + 12) + (y + 2) * (y + 2) + (z - 8) * (z - 8)) + 1.8f * hash(x, y, z);
                if (deep > 11) bitten.put(x, y, z, deep < 13 ? bright(blend(0xFFB07A3A, 0xFFFFD890, clamp((z + 9) / 15f)), 0.8f + 0.3f * hash(z, x, y)) : moon.colour[i]);
            }
            bitten.done();
        }

        @Override
        void act(Stage stage, float t) {
            float leap = smooth(t, 0.9f, BITE);
            float fall = slow(t, CRACK + 0.1f, got + 0.4f);
            float chew = t > BITE && t < CRACK ? 1 : 0;
            look(stage, t, 0.1f * sin(t * 0.6), 0.02f, mix(124, 104, smooth(t, 0.8f, BITE)), mix(34, 36, leap), 0.04f * kick(t, BITE, 6) + 0.02f * kick(t, CRACK, 6) + 0.03f * kick(t, got, 5));
            night(stage, t, 0.12f);
            stage.glow(stage.lightBehind, 24, 50, -44, 66, alpha(0xFFFFF6DC, 0.6f * shown));
            stage.place(24, 50, -40, 0.3f, 0, 0.02f * kick(t, BITE, 4) * sin(t * 50), 2);
            show(stage, t > BITE ? bitten : moon, 0.7f, i -> colour = alpha(colour, shown));
            stage.still();
            float mx = mix(-46, -14, leap) - 40 * fall;
            float my = mix(-34, 42, leap) + 10 * sin(leap * Math.PI) - 90 * fall;
            head(stage, wolf, mx, my, -8 - 4 * leap, mix(0.5f, 1.25f, leap), -0.35f + 0.25f * leap + 0.5f * fall, 0.07f * chew * sin(t * 34), 2.1f, t < BITE ? 1.1f * smooth(t, 1, 1.5f) : t < CRACK ? 0.15f + 0.15f * Math.abs(sin(t * 12)) : 0.9f);
            for (int i = 0; i < 2; i++) rubble(stage, 6, 44, -8, t - BITE - 0.02f * i, 1.7f, 70, 50, 24, 1.8f - 0.6f * i, k -> bright(0xFFFFF4D8, 0.7f + 0.35f * hash(k, 1, 730)), 0.6f, 731 + i);
            burst(stage, 8, 44, -6, t - BITE, 0.9f, 120, 130, 20, 1.1f, 0xFFFFFFFF, 0xFFFFE8A8, 733);
            shock(stage, t, BITE, 0.9f, 110, 12, 0xFFFFF0C0);
            if (t >= CRACK && t < got) {
                float way = (t - CRACK) / (got - CRACK);
                item(stage, t, mix(4, 0, way), mix(40, 30, way) + 26 * sin(way * Math.PI), mix(-2, 14, way), 0, 14 * (1 - way), mix(0.35f, 1, way), i -> glow = 0.5f);
                burst(stage, 4, 40, 0, t - CRACK, 0.5f, 40, 80, 20, 0.8f, 0xFFFFFFFF, 0xFFF2E2C4, 734);
            }
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.3, SoundEvents.RAVAGER_AMBIENT, 0.8, 0.7), cue(0.9, SoundEvents.PHANTOM_FLAP, 1, 0.6), cue(BITE, SoundEvents.EVOKER_FANGS_ATTACK, 1, 0.5), cue(BITE, SoundEvents.DEEPSLATE_BREAK, 1, 0.5), cue(BITE + 0.05, SoundEvents.GENERIC_EXPLODE, 0.4, 0.8), cue(2.2, SoundEvents.STONE_HIT, 1, 0.6), cue(2.45, SoundEvents.STONE_HIT, 1, 0.7), cue(CRACK, SoundEvents.TURTLE_EGG_BREAK, 1, 0.5), cue(CRACK + 0.1, SoundEvents.RAVAGER_HURT, 1, 0.7), cue(got, SoundEvents.BONE_BLOCK_PLACE, 1, 0.8));
        }
    }

    /** It jumps and jumps. The bear has waited for that all day. */
    static final class Salmon extends FenrirScene {
        private static final float[] JUMPS = {0.35f, 1.15f, 1.95f};
        private static final float LONG = 0.75f;
        private static final float HIT = 2.45f;
        private final Voxels paw = new Voxels();

        Salmon(Look look) {
            super(look, 3.1, Leave.FALL);
            Voxels.Paint fur = (x, y, z) -> bright(0xFF7A4A2A, 0.7f + 0.45f * hash(x, y, z));
            paw.bar(0, 0, -34, 0, 0, 0, 8, 6.5f, fur).ball(0, 0, 3, 8, 6.5f, 7, fur).ball(0, -5, 4, 4, 2, 3.5f, (x, y, z) -> 0xFF2E1A12);
            for (int toe = -2; toe <= 2; toe++) paw.ball(toe * 3.2f, 0, 8, 2.2f, 3, 2.6f, fur).bar(toe * 3.2f, 0, 10, toe * 3.4f, -4, 14, 1, 0.5f, (x, y, z) -> 0xFFEFE6D0);
            paw.done();
        }

        @Override
        void act(Stage stage, float t) {
            look(stage, t, 0.1f * sin(t * 0.6), 0.14f, mix(112, 102, smooth(t, 1, HIT)), 25, 0.035f * kick(t, HIT, 7) + 0.03f * kick(t, got, 5));
            stage.glow(stage.lightBehind, 0, 40, -50, 85, alpha(0xFFFFB45A, 0.34f * shown));
            shadow(stage, 62, shown);
            ground(stage, 60, 4, 0.15f, far -> {
                int gx = Math.round(x);
                int gz = Math.round(z);
                boolean bank = Math.abs(z + 2 - 5 * sin(x * 0.05)) > 25;
                if (bank) {
                    y = 2 + 2 * noise(gx * 0.07f, 3, gz * 0.07f);
                    colour = bright(0xFF7A9A52, 0.45f + 0.25f * hash(gx, 9, gz));
                } else {
                    // The river runs to the left.
                    float wave = noise((x + t * 46) * 0.08f + 90, 1, z * 0.16f + 90);
                    y = -3 + 3 * wave;
                    colour = blend(0xFF1E5A8A, 0xFFD8F4FF, smooth(wave, 0.5f, 0.78f));
                    glow = 0.35f;
                }
                colour = alpha(colour, shown * clamp((60 - far) * 0.09f));
            });
            for (int i = 0; i < 9; i++) {
                // Firs on the other side.
                float px = (i - 4) * 17 + 6 * hash(i, 1, 740);
                for (int up = 0; up < 11; up++) stage.cube(px, 4 + up * 3, -44 - 6 * hash(i, 2, 740), (11 - up) * 0.55f * (1 - 0.25f * (up % 2)), 0, alpha(bright(0xFF2A5A3A, 0.55f + 0.3f * hash(i, up, 741)), shown), 0.05f, 21);
            }
            for (int i = 0; i < JUMPS.length; i++) {
                float way = (t - JUMPS[i]) / LONG;
                float side = i % 2 == 0 ? 1 : -1;
                float from = -36 * side;
                rubble(stage, from, 0, 2, t - JUMPS[i], 0.8f, 26, 18, 24, 0.9f, k -> k % 3 == 0 ? 0xFFFFFFFF : 0xFF7AC8F0, 0.5f, 742 + i);
                if (i < 2) rubble(stage, -from, 0, 2, t - JUMPS[i] - LONG, 0.8f, 26, 18, 24, 0.9f, k -> k % 3 == 0 ? 0xFFFFFFFF : 0xFF7AC8F0, 0.5f, 745 + i);
                if (way <= 0 || way >= 1 || i == 2 && t > HIT) continue;
                // Nose first: up, over the top and down again.
                float turn = mix(0.5f, -1.9f, way) + 0.25f * sin(t * 30);
                item(stage, t, from + 72 * side * way, 130 * way * (1 - way) * (0.8f + 0.1f * i), 4, side > 0 ? 0 : (float) Math.PI, turn, 0.75f, c -> {});
            }
            // It comes from the right and only hits once.
            float strike = slow(t, HIT - 0.35f, HIT) * (1 - smooth(t, HIT + 0.35f, HIT + 0.9f));
            float through = quick(t, HIT, HIT + 0.3f);
            if (strike > 0) {
                stage.place(mix(96, 16, strike) - 20 * through, mix(66, 36, strike) - 14 * through, 2, -1.35f, 0.25f + 0.5f * through, 0, 1.25f);
                show(stage, paw, 0.16f, i -> colour = alpha(colour, shown));
                stage.still();
            }
            burst(stage, 6, 30, 8, t - HIT, 0.6f, 70, 110, 30, 1, 0xFFFFFFFF, 0xFF9AE0FF, 748);
            if (t >= HIT && t < got) {
                float way = quick(t, HIT, got);
                item(stage, t, mix(4, 0, way), 30 + 14 * sin(way * Math.PI), mix(4, 14, way), 0, 19 * (1 - way), mix(0.75f, 1, way), i -> {});
            }
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.05, SoundEvents.WATER_AMBIENT, 1, 1), cue(JUMPS[0], SoundEvents.FISH_SWIM, 1, 1), cue(JUMPS[0], SoundEvents.DOLPHIN_JUMP, 0.7, 1.3), cue(JUMPS[0] + LONG, SoundEvents.DOLPHIN_SPLASH, 0.7, 1.3), cue(JUMPS[1], SoundEvents.DOLPHIN_JUMP, 0.7, 1.4), cue(JUMPS[1] + LONG, SoundEvents.DOLPHIN_SPLASH, 0.7, 1.4), cue(JUMPS[2], SoundEvents.DOLPHIN_JUMP, 0.7, 1.5), cue(HIT - 0.3, SoundEvents.POLAR_BEAR_WARNING, 1, 0.7), cue(HIT, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, 0.7), cue(HIT, SoundEvents.SLIME_ATTACK, 1, 0.9), cue(got, SoundEvents.SALMON_FLOP, 1, 1));
        }
    }

    /** The house is full of gold, and for once it does not win. */
    static final class Dice extends FenrirScene {
        private static final float[] BOUNCES = {0.55f, 1.05f, 1.4f, 1.6f};
        private static final float SIX = 1.9f;
        private static final int GOLD = 0xFFFFC83A;
        private final Voxels coin = new Voxels();

        Dice(Look look) {
            super(look, 3.1, Leave.FALL);
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) if (x * x + z * z < 11) coin.put(x, 0, z, x * x + z * z < 5 ? 0xFFFFE69A : GOLD);
            coin.done();
        }

        private void coin(Stage stage, float px, float py, float pz, float yaw, float pitch, float size) {
            stage.place(px, py, pz, yaw, pitch, 0, size);
            show(stage, coin, 0.35f, i -> colour = alpha(bright(colour, 0.85f + 0.2f * hash(i, 1, 750)), shown));
            stage.still();
        }

        @Override
        void act(Stage stage, float t) {
            float near = smooth(t, SIX - 0.2f, SIX + 0.4f) * (1 - smooth(t, got - 0.1f, got + 0.3f));
            look(stage, t, 0.16f * sin(t * 0.6), mix(0.22f, 0.1f, near), mix(108, 74, near), mix(28, 17, near), 0.012f * kicks(t, 9, BOUNCES) + 0.02f * smooth(t, 2.4f, got) * (1 - smooth(t, got, got + 0.1f)) + 0.035f * kick(t, got, 5));
            stage.glow(stage.lightBehind, 0, 30, -46, 80, alpha(0xFFE0203A, 0.34f * shown));
            stage.rays(0, 30, -46, 90, t * 0.15f, alpha(GOLD, 0.16f * shown));
            shadow(stage, 62, shown);
            // The cloth of the table, with a golden line.
            ground(stage, 58, 4, 0.1f, far -> colour = alpha(bright(far >= 44 && far < 48 ? GOLD : 0xFF8A1230, 0.5f + 0.16f * hash(Math.round(x), 9, Math.round(z))), shown * clamp((58 - far) * 0.09f)));
            float gone = 1 - slow(t, out, out + 0.5f);
            for (int i = 0; i < 13; i++) {
                float px = (i - 6) * 10.5f + 3 * hash(i, 1, 751);
                float pz = -30 - 9 * hash(i, 2, 751) + 0.35f * Math.abs(px);
                int high = 3 + (int) (9 * hash(i, 3, 751));
                for (int k = 0; k < high; k++) {
                    float from = 0.03f * k + 0.02f * i;
                    if (t > from) coin(stage, px + 0.7f * sin(k * 1.7 + i), 0.9f + k * 1.9f + 30 * slow(from + 0.25f - t, 0, 0.25f), pz, k, 0, 1.75f * gone);
                }
            }
            float over = smooth(t, 2.4f, got);
            if (t < got) {
                float high = 0;
                float from = -0.3f;
                float top = 44;
                for (float to : BOUNCES) {
                    if (t >= from && t < to) high = 4 * top * ((t - from) / (to - from)) * (1 - (t - from) / (to - from));
                    from = to;
                    top *= 0.28f;
                }
                float left = 1 - quick(t, 0, SIX);
                // Its six lies opposite the one, so this is the side from below.
                item(stage, t, 70 * left, 11 + high + 19 * over, 8 + 6 * over, left * 8, left * 6, 1, i -> {
                    boolean pip = (colour >> 8 & 255) > 90;
                    // From so close the six would be two bars.
                    if (pip && y < -7 && (Math.abs(x + 2.5f) < 1.1f || Math.abs(x - 1.5f) < 1.1f)) {
                        pip = false;
                        colour = 0xFF7E0026;
                    }
                    float deep = z;
                    float turn = left * 13;
                    z = -(y + 0.5f) - 0.5f;
                    y = deep;
                    float up = y * cos(turn) - z * sin(turn);
                    z = y * sin(turn) + z * cos(turn);
                    y = up;
                    faces = left > 0.001f ? Stage.ALL : (faces & 3) | (faces & 4) << 3 | (faces & 8) << 1 | (faces & 16) >> 2 | (faces & 32) >> 2;
                    if (pip) {
                        colour = blend(colour, 0xFFFFE9A0, smooth(t, SIX, SIX + 0.2f));
                        glow = 0.4f + 0.6f * smooth(t, SIX, SIX + 0.2f);
                    }
                });
                stage.glow(stage.light, 0, 11 + 19 * over, 24, 30 * over, alpha(GOLD, 0.5f * over));
            }
            // What you have won.
            for (int i = 0; i < 46; i++) {
                float since = t - SIX - 0.35f - 0.035f * i;
                if (since < 0 || gone <= 0) continue;
                float angle = (float) Math.TAU * hash(i, 1, 752);
                float far = 16 + 34 * hash(i, 2, 752);
                float flown = Math.min(1, since / 0.9f);
                coin(stage, cos(angle) * far * flown, Math.max(0.7f, 4 * 40 * flown * (1 - flown) * (0.6f + 0.4f * hash(i, 3, 752))), -12 + sin(angle) * far * flown * 0.7f, i, flown < 1 ? since * 15 : 0, 1.15f * gone);
            }
            stage.flash(alpha(0xFFFFE0A0, 0.3f * kick(t, SIX, 6)));
            shock(stage, t, SIX, 0.8f, 90, 11, GOLD);
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.1, SoundEvents.CHAIN_PLACE, 0.6, 1.8), cue(BOUNCES[0], SoundEvents.WOOD_HIT, 1, 0.9), cue(BOUNCES[1], SoundEvents.WOOD_HIT, 0.9, 1.1), cue(BOUNCES[2], SoundEvents.WOOD_HIT, 0.7, 1.3), cue(BOUNCES[3], SoundEvents.WOOD_HIT, 0.5, 1.5), cue(SIX, SoundEvents.NOTE_BLOCK_BELL, 1, 1), cue(SIX + 0.15, SoundEvents.NOTE_BLOCK_BELL, 1, 1.26), cue(SIX + 0.3, SoundEvents.NOTE_BLOCK_BELL, 1, 1.5), cue(2.4, SoundEvents.AMETHYST_CLUSTER_FALL, 1, 1.6), cue(2.7, SoundEvents.AMETHYST_CLUSTER_FALL, 1, 1.8), cue(got, SoundEvents.FIRECHARGE_USE, 0.8, 0.8));
        }
    }
}
