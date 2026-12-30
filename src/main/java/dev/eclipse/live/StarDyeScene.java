package dev.eclipse.live;

import java.util.List;
import net.minecraft.sounds.SoundEvents;

import static dev.eclipse.live.Stage.*;

/** The dyes of Orion's lesser bosses, and the one of the stars themselves. */
final class StarDyeScene {
    private static final float TITLE = 3.8f;
    private static final float OUT = 7.8f;
    private static final float END = 9;

    private StarDyeScene() {}

    /** Scorpius climbs out of his constellation, and his sting goes into the ground. */
    static final class Antares extends StarfallScene {
        private static final float LAND = 1.35f;
        private static final float STRIKE = 2.5f;
        private static final float BURST = 3.4f;
        private static final int RED = 0xFFFF3A3A;
        private static final int[] COLOURS = {0xFFE01030, 0xFFFF5A2A, 0xFF8A0A3A, 0xFFFF9A5A, 0xFFC01858};
        /** The third star is Antares, his heart. */
        private static final float[] STARS = {-9, 9, -7, 5, -4, 3.4f, -2, -1, -1, -6, 3, -9, 7, -8.4f, 9, -5, 7.4f, -3};
        private final Voxels dye = dye();
        private final Voxels scorpion = new Voxels();
        private final Voxels link = link((x, y, z) -> bright(0xFF7A1426, 0.75f + 0.4f * hash(x, y, z)), 0xFF4A0A1C, 0xFFB02A3A);
        private final Voxels sting = new Voxels();

        Antares() {
            super("ANTARES DYE", TITLE, OUT, END, 0xFFFFE0D0, 0xFFD8183A, Leave.CUT);
            // Plates across his back.
            Voxels.Paint shell = (x, y, z) -> bright(Math.floorMod(z, 5) == 0 ? 0xFF3A0814 : 0xFF8A182A, 0.75f + 0.4f * hash(x, y, z));
            scorpion.ball(0, 0, -6, 10, 5, 13, shell).ball(0, 0, 9, 7, 4, 6, shell);
            for (int side = -1; side <= 1; side += 2) {
                for (int leg = 0; leg < 4; leg++) {
                    int at = -12 + leg * 6;
                    scorpion.bar(side * 8, 0, at, side * 17, 6, at - 4 + leg * 2, 1.3f, 1.1f, shell).bar(side * 17, 6, at - 4 + leg * 2, side * 24, -8, at - 6 + leg * 4, 1.1f, 0.6f, shell);
                }
                scorpion.bar(side * 5, 0, 12, side * 17, 3, 16, 1.5f, 1.8f, shell).bar(side * 17, 3, 16, side * 17, 3, 24, 1.8f, 2, shell).ball(side * 16, 3, 28, 4.2f, 3.2f, 5, shell);
                scorpion.bar(side * 19, 3, 31, side * 18, 3, 40, 1.8f, 0.7f, shell).bar(side * 13, 3, 31, side * 14, 3, 38, 1.4f, 0.6f, shell);
                pair(scorpion, side, 2, 3, 13, 3, 4, 14, (x, y, z) -> 0xFFFFC23A);
            }
            scorpion.done();
            sting.ball(0, 0, 0, 4, 4, 4.5f, shell).bar(0, 0, 3, 0, -4, 10, 2, 0.5f, (x, y, z) -> z > 5 ? RED : 0xFF3A0814).done();
        }

        /** From his back, over his head. */
        private static float[] tail(float share, float strike, float back, float t) {
            float a = 1 - share;
            float[] out = new float[3];
            float[][] by = {{0, 15, -22}, {3 * sin(t * 1.6) * (1 - strike), 52, -52 - 10 * back}, {0, 76 - 18 * strike, -16 - 14 * back + 28 * strike}, {2 * sin(t * 1.6) * (1 - strike), mix(46 + 8 * back, 8, strike), mix(12 - 12 * back, 38, strike)}};
            for (int i = 0; i < 3; i++) out[i] = a * a * a * by[0][i] + 3 * a * a * share * by[1][i] + 3 * a * share * share * by[2][i] + share * share * share * by[3][i];
            return out;
        }

        @Override
        void act(Stage stage, float t) {
            look(stage, t, mix(0.5f, 0.12f, smooth(t, 0.6f, 5)), 0.2f, 122, 25, 0.03f * kick(t, LAND, 6) + 0.05f * kick(t, STRIKE, 5) + 0.04f * kick(t, BURST, 5));
            sky(stage, t, 0xFFFFB0A0);
            floor(stage, 0xFF9A6A78);
            float there = shown * (1 - 0.75f * smooth(t, LAND, LAND + 0.6f));
            constellation(stage, smooth(t, 0, 0.8f), 0, 50, -56, 3.6f, alpha(0xFFFFC0B0, there), STARS);
            star(stage, -4 * 3.6f, 50 + 3.4f * 3.6f, -56, 8 * smooth(t, 0.3f, 0.8f) * (0.8f + 0.2f * sin(t * 12)), alpha(RED, there));
            stage.glow(stage.lightBehind, 0, 20, -40, 66, alpha(0xFFC01030, 0.4f * shown));

            float down = slow(t, 0.75f, LAND);
            float gone = t - BURST;
            float strike = slow(t, STRIKE - 0.16f, STRIKE);
            float back = smooth(t, 1.9f, STRIKE - 0.18f) * (1 - strike);
            float drop = mix(60, 0, down);
            if (t > 0.75f && gone < 1.4f) {
                stage.place(0, 11 + drop, 0, 0, 0.05f * back, 0, mix(0.3f, 1, down));
                show(stage, scorpion, 0.14f, i -> {
                    if (colour == 0xFFFFC23A) glow = 1;
                    colour = alpha(colour, shown);
                    apart(i, gone, 26, 200);
                });
                stage.still();
                if (gone < 0) {
                    body(stage, link, 26, 1.35f, 0.9f, 0.14f, share -> {
                        float[] at = tail(share, strike, back, t);
                        at[1] += drop;
                        return at;
                    }, i -> glow = Math.max(glow, 0.8f * smooth(t, STRIKE, BURST) * smooth(along, 0.2f, 1)));
                    float[] end = tail(1, strike, back, t);
                    float[] near = tail(0.96f, strike, back, t);
                    aim(stage, end[0], end[1] + drop, end[2], end[0] - near[0], end[1] - near[1], end[2] - near[2], 1.1f);
                    show(stage, sting, 0.2f, i -> {
                        if (colour == RED) glow = 1;
                        colour = alpha(colour, shown);
                    });
                    stage.still();
                    stage.glow(stage.light, end[0], end[1] + drop, end[2] + 6, 7 + 5 * back, alpha(RED, 0.6f * shown));
                }
            }
            shock(stage, t, LAND, 0.7f, 90, 10, 0xFFB08090);
            shock(stage, t, STRIKE, 0.9f, 110, 14, RED);
            // His venom runs through the ground, and his heart beats faster.
            float run = quick(t, STRIKE, BURST - 0.1f) * (1 - smooth(t, BURST, BURST + 0.8f));
            for (int i = 0; i < 9 && run > 0; i++) {
                float angle = (float) Math.TAU * (i + 0.6f * hash(i, 1, 201)) / 9;
                float px = 0;
                float pz = 38;
                for (int k = 1; k <= 6; k++) {
                    float reach = 8 * k * run;
                    float nx = cos(angle + 0.7f * (hash(i, k, 202) - 0.5f)) * reach;
                    float nz = 38 + sin(angle + 0.7f * (hash(i, k, 203) - 0.5f)) * reach * 0.8f;
                    stage.line(stage.light, px, 0.8f, pz, nx, 0.8f, nz, 0.7f, 0.5f, alpha(RED, 0.8f * run), alpha(0xFFFF9A3A, 0.6f * run));
                    px = nx;
                    pz = nz;
                }
            }
            float beat = smooth(t, STRIKE, BURST) * (t < BURST ? 1 : 0) * (0.7f + 0.3f * sin(t * t * 6));
            stage.glow(stage.light, 0, 15, 8, 26 * beat + 0.01f, alpha(RED, 0.9f * beat));
            burst(stage, 0, 4, 38, t - STRIKE, 0.8f, 80, 80, 20, 0.8f, 0xFFFFFFFF, RED, 204);
            stage.flash(alpha(0xFFFFB0A0, 0.3f * kick(t, STRIKE, 7) + 0.5f * kick(t, BURST, 6)));
            splash(stage, 20, t - BURST, 205, COLOURS);
            prize(stage, dye, t, BURST, 30, 1, sway(t), RED, i -> flow(t, COLOURS));
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.1, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.6), cue(0.45, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.8), cue(LAND, SoundEvents.GENERIC_EXPLODE, 0.5, 0.7), cue(LAND + 0.1, SoundEvents.SPIDER_AMBIENT, 1, 0.5), cue(2, SoundEvents.SPIDER_HURT, 0.8, 0.6),
                cue(STRIKE, SoundEvents.TRIDENT_HIT_GROUND, 1, 0.7), cue(STRIKE, SoundEvents.GENERIC_EXPLODE, 0.6, 1.2), cue(STRIKE + 0.3, SoundEvents.WARDEN_HEARTBEAT, 1, 1), cue(STRIKE + 0.55, SoundEvents.WARDEN_HEARTBEAT, 1, 1.2), cue(STRIKE + 0.75, SoundEvents.WARDEN_HEARTBEAT, 1, 1.4),
                cue(BURST, SoundEvents.GENERIC_SPLASH, 1, 0.7), cue(BURST + 0.1, SoundEvents.TOTEM_USE, 0.6, 1.2), cue(BURST + 0.5, SoundEvents.DYE_USE, 1, 0.8), cue(OUT + 0.1, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.2));
        }
    }

    /** Ariadne's thread finds the way through the maze, and around Asterion in the middle of it. */
    static final class Labyrinth extends StarfallScene {
        private static final float FOUND = 2.4f;
        private static final float BURST = 3.4f;
        private static final float CELL = 4;
        private static final int THREAD = 0xFFFFD75A;
        private static final int EYE = 0xFFFF3020;
        private static final int[] COLOURS = {0xFFFFD75A, 0xFFC8944A, 0xFF7A6AA0, 0xFF4A4468, 0xFFF0E0B0};
        /** In by the front, then around one ring after the other. Each point is an X and a Z in cells. */
        private static final int[] PATH = {0, 11, 0, 7, -7, 7, -7, -7, 0, -7, 0, -5, 5, -5, 5, 5, 0, 5, 0, 3, -3, 3, -3, -3, 0, -3, 0, -1};
        private final Voxels dye = dye();
        private final Voxels bull = new Voxels();

        Labyrinth() {
            super("LABYRINTH DYE", TITLE, OUT, END, 0xFFFFF0C8, 0xFFB07A2A, Leave.FALL);
            Voxels.Paint hide = (x, y, z) -> bright(blend(0xFF5A3A28, 0xFF3A2218, noise(x * 0.25f + 9, y * 0.25f + 9, z * 0.25f + 9)), 0.8f + 0.4f * hash(x, y, z));
            bull.ball(0, 0, 0, 8, 8, 7, hide).box(-4, -8, 5, 4, -2, 10, hide).box(-5, -9, 8, 5, -5, 11, (x, y, z) -> bright(0xFFC09A80, 0.85f + 0.3f * hash(x, y, z))).ball(0, -14, -3, 13, 8, 7, hide);
            for (int side = -1; side <= 1; side += 2) {
                pair(bull, side, 2, -7, 12, 3, -6, 12, (x, y, z) -> 0xFF201010);
                pair(bull, side, 3, 1, 6, 5, 2, 8, (x, y, z) -> EYE);
                bull.bar(side * 7, 4, 0, side * 15, 6, 1, 2.4f, 2, (x, y, z) -> 0xFFE8DCC0).bar(side * 15, 6, 1, side * 18, 15, 4, 2, 0.6f, (x, y, z) -> 0xFFF6F0E0).bar(side * 7, 1, -1, side * 12, 0, -2, 1.6f, 0.8f, hide);
            }
            // The ring through his nose.
            for (int i = 0; i < 14; i++) bull.put(Math.round(3 * cos(i * Math.PI / 7)), -9 + Math.round(2.5f * sin(i * Math.PI / 7)), 13, 0xFFFFC23A);
            bull.done();
        }

        /** Rings of walls, each with one way through. */
        private static boolean wall(int gx, int gz) {
            int ring = Math.max(Math.abs(gx), Math.abs(gz));
            if (ring == 0 || ring > 8) return false;
            if (ring % 2 == 1) return gz == 0 && (ring == 7 || ring == 3 ? gx > 0 : ring == 5 && gx < 0);
            return !(gx == 0 && gz == (ring % 4 == 0 ? ring : -ring));
        }

        /** How far along the path, from 0 to 1. */
        private static float[] path(float share) {
            float all = 0;
            for (int i = 2; i < PATH.length; i += 2) all += Math.abs(PATH[i] - PATH[i - 2]) + Math.abs(PATH[i + 1] - PATH[i - 1]);
            float left = share * all;
            for (int i = 2; i < PATH.length; i += 2) {
                float part = Math.abs(PATH[i] - PATH[i - 2]) + Math.abs(PATH[i + 1] - PATH[i - 1]);
                if (left <= part) return new float[] {mix(PATH[i - 2], PATH[i], left / part) * CELL, mix(PATH[i - 1], PATH[i + 1], left / part) * CELL};
                left -= part;
            }
            return new float[] {0, -CELL};
        }

        @Override
        void act(Stage stage, float t) {
            float low = smooth(t, 1.9f, 3);
            look(stage, t, mix(0.35f, 0.08f, smooth(t, 0, 3)), mix(0.95f, 0.13f, low), mix(118, 108, low), mix(2, 26, low), 0.02f * kick(t, FOUND, 5) + 0.012f * smooth(t, 2.7f, BURST) * (t < BURST ? 1 : 0) + 0.045f * kick(t, BURST, 5));
            sky(stage, t, 0xFFFFE8B0);
            floor(stage, 0xFF8A84A8);
            float sink = slow(t, FOUND - 0.1f, FOUND + 0.7f);
            for (int gx = -8; gx <= 8; gx++) {
                for (int gz = -8; gz <= 8; gz++) {
                    if (!wall(gx, gz)) continue;
                    int ring = Math.max(Math.abs(gx), Math.abs(gz));
                    float up = pop(t, 0.05f + 0.07f * (8 - ring), 0.55f + 0.07f * (8 - ring)) * (1 - sink);
                    for (int high = 0; high < 2 && up > 0.02f; high++) {
                        float shade = 0.55f + 0.4f * hash(gx, high, gz) + 0.2f * high;
                        stage.cube(gx * CELL, (high * 2 + 1) * CELL / 2 * up - 8 * (1 - up), gz * CELL, CELL / 2, 0, alpha(bright(high == 1 && hash(gx, 7, gz) > 0.7f ? 0xFF6A8A5A : 0xFF9A92B8, shade), shown), 0.12f, Stage.ALL);
                    }
                }
            }
            // The thread, and the light that pulls it.
            float way = smooth(t, 0.7f, FOUND);
            float there = shown * (1 - smooth(t, BURST - 0.05f, BURST + 0.2f));
            float[] from = path(0);
            for (int i = 1; i <= 110 && way > 0 && there > 0; i++) {
                float[] to = path(way * i / 110);
                float high = 2.5f + 0.6f * sin(i * 0.5 + t * 5);
                stage.line(stage.light, from[0], high, from[1], to[0], high, to[1], 0.55f, 0.55f, alpha(THREAD, there), alpha(THREAD, there));
                from = to;
            }
            if (t < FOUND + 0.2f) {
                stage.glow(stage.light, from[0], 3, from[1], 9, alpha(THREAD, there * clamp(way * 9)));
                star(stage, from[0], 4, from[1], 4 * clamp(way * 9), alpha(0xFFFFF4C0, there));
            }

            float rise = pop(t, FOUND, FOUND + 0.5f);
            float gone = t - BURST;
            if (rise > 0 && gone < 1.4f) {
                stage.glow(stage.lightBehind, 0, 26, -16, 50, alpha(0xFF6A3AC0, 0.5f * shown * (1 - smooth(gone, 0, 1))));
                stage.place(0, mix(-30, 26, rise), 0, 0.14f * sin(t * 9) * (1 - smooth(t, BURST - 0.4f, BURST)), 0.1f, 0.05f * sin(t * 23), 1.25f);
                show(stage, bull, 0.16f, i -> {
                    if (colour == EYE) glow = 1;
                    if (colour == 0xFFFFC23A) glow = 0.8f;
                    colour = alpha(colour, shown);
                    apart(i, gone, 24, 210);
                });
                stage.still();
                // Round and round him, tighter and tighter.
                float wound = smooth(t, FOUND + 0.25f, BURST);
                float px = 0;
                float py = 0;
                float pz = 0;
                for (int i = 0; i <= 150 * wound && gone < 0; i++) {
                    float angle = i * 0.25f - (float) Math.PI / 2;
                    float reach = mix(34, 21, wound) + 2 * sin(i * 0.9);
                    float nx = cos(angle) * reach;
                    float ny = 8 + i * 0.24f;
                    float nz = sin(angle) * reach * 0.8f;
                    if (i > 0) stage.line(nz > 0 ? stage.light : stage.lightBehind, px, py, pz, nx, ny, nz, 0.5f, 0.5f, alpha(THREAD, there), alpha(THREAD, there));
                    px = nx;
                    py = ny;
                    pz = nz;
                }
            }
            shock(stage, t, FOUND, 0.8f, 100, 12, 0xFFB0A0E0);
            shock(stage, t, BURST, 0.9f, 110, 12, THREAD);
            stage.flash(alpha(0xFFFFF0C0, 0.55f * kick(t, BURST, 6)));
            splash(stage, 26, t - BURST, 211, COLOURS);
            prize(stage, dye, t, BURST, 30, 1, sway(t), THREAD, i -> flow(t, COLOURS));
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.05, SoundEvents.PISTON_EXTEND, 0.7, 0.5), cue(0.25, SoundEvents.PISTON_EXTEND, 0.7, 0.6), cue(0.45, SoundEvents.PISTON_EXTEND, 0.7, 0.7), cue(0.8, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1), cue(1.2, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.2), cue(1.6, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.4),
                cue(2, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.6), cue(FOUND, SoundEvents.RAVAGER_ROAR, 0.9, 0.7), cue(FOUND, SoundEvents.PISTON_CONTRACT, 0.8, 0.5), cue(2.8, SoundEvents.CROSSBOW_LOADING_MIDDLE, 1, 0.8), cue(3.1, SoundEvents.CROSSBOW_LOADING_END, 1, 0.8),
                cue(BURST, SoundEvents.GENERIC_EXPLODE, 0.7, 1.2), cue(BURST, SoundEvents.GENERIC_SPLASH, 0.8, 0.8), cue(BURST + 0.1, SoundEvents.TOTEM_USE, 0.6, 1.2), cue(BURST + 0.5, SoundEvents.DYE_USE, 1, 0.8), cue(OUT + 0.1, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.2));
        }
    }

    /** The Nemean Lion roars, and all that is left is his golden heart. */
    static final class Lionheart extends StarfallScene {
        private static final float ROAR = 1.05f;
        private static final float HEART = 2.6f;
        private static final float BURST = 3.5f;
        private static final int EYE = 0xFFFFF2A0;
        private static final int GLOW = 0xFFFFB02A;
        private static final int[] COLOURS = {0xFFFFC23A, 0xFFFF8A1E, 0xFFFFE88A, 0xFFD8581A, 0xFFFFA83A};
        private final Voxels dye = dye();
        private final Voxels heart = new Voxels();
        private final Maw lion;

        Lionheart() {
            super("LIONHEART DYE", TITLE, OUT, END, 0xFFFFF4C0, 0xFFF08A1A, Leave.FALL);
            Voxels.Paint fur = (x, y, z) -> bright(0xFFE0A040, 0.85f + 0.3f * hash(x, y, z));
            Voxels.Paint pale = (x, y, z) -> bright(0xFFF6E0B0, 0.88f + 0.2f * hash(x, y, z));
            Voxels.Paint dark = (x, y, z) -> 0xFF3A1810;
            Voxels head = new Voxels();
            for (int ring = 0; ring < 3; ring++) {
                int tuft = ring;
                for (int i = 0; i < 22; i++) {
                    float angle = (float) Math.TAU * (i + 0.5f * ring) / 22;
                    float far = 17 - 2.2f * ring + 2 * hash(i, ring, 220);
                    head.bar(cos(angle) * 7, sin(angle) * 7, 1 - ring * 2, cos(angle) * far, sin(angle) * far, 1 - ring * 4, 2.6f, 1.2f, (x, y, z) -> bright(tuft == 0 ? 0xFFB05A1C : tuft == 1 ? 0xFF8A3E14 : 0xFF6A2A10, 0.75f + 0.5f * hash(x, y, z)));
                }
            }
            head.ball(0, 0, 0, 9, 9, 7, fur).box(-3, -3, 6, 3, 1, 11, pale).box(-2, 0, 11, 2, 1, 12, dark).box(-1, 2, 6, 1, 6, 8, fur);
            for (int side = -1; side <= 1; side += 2) {
                pair(head, side, 3, 1, 6, 6, 3, 6, dark);
                pair(head, side, 4, 2, 7, 5, 3, 7, (x, y, z) -> EYE);
                pair(head, side, 3, 4, 6, 7, 4, 7, (x, y, z) -> 0xFF8A4A18);
                head.ball(side * 8, 9, 0, 3, 3, 2, fur).put(side * 8, 9, 2, 0xFF6A2A10);
                head.box(side * 2, -6, 10, side * 2, -4, 10, (x, y, z) -> 0xFFFFFFF0);
            }
            Voxels jaw = new Voxels().box(-3, -6, 0, 3, -4, 10, (x, y, z) -> y == -4 && Math.abs(x) < 3 ? 0xFFA02A28 : pale.at(x, y, z)).box(-2, -9, 4, 2, -7, 8, (x, y, z) -> bright(0xFF8A3E14, 0.8f + 0.4f * hash(x, y, z)));
            jaw.put(-2, -3, 10, 0xFFFFFFF0).put(2, -3, 10, 0xFFFFFFF0);
            lion = new Maw(head.done(), jaw.done());
            Voxels.Paint gold = (x, y, z) -> bright(0xFFFFC23A, 0.75f + 0.35f * hash(x, y, z) + 0.02f * y);
            heart.ball(-5, 4, 0, 6.4f, 6, 4.5f, gold).ball(5, 4, 0, 6.4f, 6, 4.5f, gold);
            for (int down = 0; down <= 14; down++) heart.ball(0, 3 - down, 0, 10.6f * (1 - down / 15.5f), 1.4f, 4.4f * (1 - down / 20f), gold);
            heart.done();
        }

        @Override
        void act(Stage stage, float t) {
            float open = smooth(t, ROAR, ROAR + 0.25f) * (1 - smooth(t, 2, 2.3f));
            float beats = kicks(t, 6, HEART + 0.1f, HEART + 0.5f);
            look(stage, t, mix(0.45f, 0, smooth(t, 0, ROAR)) + 0.1f * smooth(t, 3, 8), 0.05f, mix(112, 100, open), 27, 0.03f * open + 0.015f * beats + 0.04f * kick(t, BURST, 5));
            sky(stage, t, 0xFFFFE0A0);
            floor(stage, 0xFFD8B070);
            stage.glow(stage.lightBehind, 0, 30, -40, 74, alpha(0xFFE07A1A, 0.45f * shown));
            stage.rays(0, 30, -44, 86 * shown, t * 0.2f, alpha(0xFFFFC04A, 0.15f + 0.2f * open));
            float leave = smooth(t, 2.1f, HEART);
            if (t < HEART) {
                float up = quick(t, 0.1f, 0.9f);
                stage.place(0, mix(-34, 30, up), 0, 0.12f * sin(t * 1.4) * (1 - open), -0.1f + 0.12f * open, 0.03f * open * sin(t * 50), 1.35f);
                bite(stage, lion, open, 0.24f, EYE, i -> {
                    float far = (float) Math.sqrt(x * x + y * y);
                    // The wind of it goes through his mane.
                    if (far > 9) {
                        z -= 3 * open + 0.8f * sin(t * (4 + 26 * open) + x * 0.5 + y * 0.3) * (far - 8) * 0.12f;
                        colour = blend(colour, 0xFFFFA83A, 0.5f * open * hash(i, (int) (t * 20), 221));
                    }
                    if (leave > 0) {
                        // Hair by hair, into the middle.
                        float in = smooth(leave * 1.6f - 0.6f * hash(i, 1, 222), 0, 1);
                        x *= 1 - in;
                        y *= 1 - in;
                        z *= 1 - in;
                        half *= 1 - 0.7f * in;
                        glow = Math.max(glow, in);
                        colour = blend(colour, 0xFFFFD86A, in);
                    }
                });
                if (open > 0) roar(stage, 0, 26, 16, t, ROAR + 0.05f, 2.1f, 74, alpha(0xFFFFD890, 0.55f));
            }
            if (t > HEART - 0.25f && t < BURST) {
                stage.glow(stage.lightBehind, 0, 30, -8, 40 + 26 * beats, alpha(GLOW, 0.7f));
                stage.place(0, 31, 4, 0.25f * sin(t * 2), 0, 0, 1.15f * pop(t, HEART - 0.25f, HEART + 0.1f) * (1 + 0.16f * beats + 0.12f * smooth(t, BURST - 0.3f, BURST)));
                show(stage, heart, 0.45f, i -> {
                    glow = Math.min(1, glow + 0.5f * beats);
                    colour = alpha(blend(colour, 0xFFFFFFFF, 0.3f * beats), shown);
                });
                stage.still();
            }
            motes(stage, stage.light, t, 50, 0.6f + 2 * open, 0.7f, alpha(0xFFFFD070, 0.8f * shown));
            shock(stage, t, ROAR + 0.1f, 1, 120, 14, 0xFFFFD890);
            for (float at : new float[] {HEART + 0.1f, HEART + 0.5f}) shock(stage, t, at, 0.7f, 80, 8, GLOW);
            stage.flash(alpha(0xFFFFE8A0, 0.35f * kick(t, HEART, 7) + 0.55f * kick(t, BURST, 6)));
            splash(stage, 30, t - BURST, 223, COLOURS);
            prize(stage, dye, t, BURST, 30, 1, sway(t), GLOW, i -> flow(t, COLOURS));
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.1, SoundEvents.RAVAGER_STEP, 1, 0.6), cue(0.5, SoundEvents.RAVAGER_STEP, 1, 0.6), cue(ROAR, SoundEvents.RAVAGER_ROAR, 1, 0.9), cue(ROAR, SoundEvents.ENDER_DRAGON_GROWL, 0.5, 1.4), cue(2.1, SoundEvents.BEACON_ACTIVATE, 0.6, 1.4), cue(HEART + 0.1, SoundEvents.WARDEN_HEARTBEAT, 1, 1),
                cue(HEART + 0.5, SoundEvents.WARDEN_HEARTBEAT, 1, 1.2), cue(BURST, SoundEvents.GENERIC_EXPLODE, 0.6, 1.3), cue(BURST, SoundEvents.GENERIC_SPLASH, 0.8, 0.8), cue(BURST + 0.1, SoundEvents.TOTEM_USE, 0.6, 1.3), cue(BURST + 0.5, SoundEvents.DYE_USE, 1, 0.8), cue(OUT + 0.1, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.2));
        }
    }

    /** The nail comes out of Talos, his ichor runs out, and he melts. */
    static final class Bronze extends StarfallScene {
        private static final float NAIL = 1.3f;
        private static final float MELT = 2.1f;
        private static final float BURST = 3.6f;
        private static final int HOT = 0xFFFFC04A;
        private static final int EYE = 0xFF8AF0FF;
        private static final int[] COLOURS = {0xFFCD7F32, 0xFF8A4A1E, 0xFFFFB45A, 0xFF4A9A86, 0xFFE8A050};
        /** From his middle down to the ground, before he is made bigger. */
        private static final float LOW = -22;
        private final Voxels dye = dye();
        private final Voxels talos = new Voxels();
        private final Voxels nail = new Voxels().box(-1, -5, -1, 1, 5, 1, (x, y, z) -> bright(0xFFFFD75A, 0.8f + 0.3f * hash(x, y, z))).box(-3, 6, -3, 3, 7, 3, (x, y, z) -> 0xFFFFE890).done();

        Bronze() {
            super("BRONZE DYE", TITLE + 0.2, OUT + 0.1, END + 0.1, 0xFFFFE0B0, 0xFFB0662A, Leave.FALL);
            // Green where the rain has been at it.
            Voxels.Paint bronze = (x, y, z) -> bright(noise(x * 0.17f + 9, y * 0.17f + 9, z * 0.17f + 9) > 0.62f ? 0xFF4A9A86 : 0xFFB8702E, 0.72f + 0.35f * hash(x, y, z) + (Math.floorMod(y, 6) == 0 ? -0.15f : 0));
            Voxels.Paint light = (x, y, z) -> bright(0xFFE0A050, 0.85f + 0.3f * hash(x, y, z));
            talos.ball(0, -13, 0, 17, 10, 8, bronze).ball(-17, -9, 0, 7, 6, 7, light).ball(17, -9, 0, 7, 6, 7, light).box(-4, -6, -4, 4, 0, 4, bronze).ball(0, 7, 0, 8, 10, 8, bronze);
            // A helmet with a slit in the shape of a T.
            talos.box(-7, 7, 6, 7, 10, 9, (x, y, z) -> 0xFF241008).box(-1, -3, 6, 1, 7, 9, (x, y, z) -> 0xFF241008).box(-7, 11, 5, 7, 13, 9, light).box(-7, -4, 5, -2, 6, 8, light).box(2, -4, 5, 7, 6, 8, light);
            for (int side = -1; side <= 1; side += 2) pair(talos, side, 3, 8, 9, 5, 9, 9, (x, y, z) -> EYE);
            for (int i = 0; i <= 16; i++) {
                float angle = (float) Math.PI * i / 16;
                talos.bar(0, 9 + 8 * sin(angle), 8 * cos(angle), 0, 9 + 15 * sin(angle), 12 * cos(angle) - 2, 1.3f, 1, (x, y, z) -> bright(0xFF9A2A20, 0.75f + 0.4f * hash(x, y, z)));
            }
            talos.done();
        }

        @Override
        void act(Stage stage, float t) {
            look(stage, t, mix(-0.4f, 0.1f, smooth(t, 0, 3)), 0.12f, 118, 27, 0.02f * kick(t, 0.6f, 5) + 0.03f * kick(t, NAIL, 6) + 0.04f * kick(t, BURST, 5));
            sky(stage, t, 0xFFFFD0A0);
            floor(stage, 0xFFA08870);
            stage.glow(stage.lightBehind, 0, 26, -40, 66, alpha(0xFFC0702A, 0.4f * shown));
            float up = quick(t, 0, 0.8f);
            float crack = smooth(t, NAIL, MELT + 0.3f);
            float size = 1.35f;
            float high = -LOW * size * up - 40 * (1 - up);
            if (t < BURST) {
                stage.place(0, high, 0, 0.05f * sin(t * 1.5) * (1 - crack), 0.05f * crack, 0.02f * crack * sin(t * 40), size);
                show(stage, talos, 0.16f, i -> {
                    if (colour == EYE) {
                        glow = 1;
                        colour = blend(colour, 0xFF302018, smooth(t, MELT, MELT + 0.4f));
                    }
                    float vein = Math.abs(noise(x * 0.2f + 40, y * 0.2f + 40, z * 0.2f + 40) - 0.5f);
                    if (vein < 0.05f * crack) {
                        colour = HOT;
                        glow = 1;
                    }
                    // From the top down. What has run off lies around him as a pool.
                    float run = clamp((t - MELT - 0.9f * (25 - y) / 48 - 0.12f * hash(i, 1, 230)) / 0.42f);
                    if (run > 0) {
                        colour = blend(colour, blend(HOT, 0xFFFF7A1E, hash(i, 2, 230)), Math.min(1, run * 3));
                        glow = Math.max(glow, Math.min(1, run * 2));
                        float reach = 1 + run * run * (0.3f + 0.8f * hash(i, 3, 230));
                        x *= reach;
                        z = z * reach + 6 * run;
                        y = mix(y, LOW + 1.5f * hash(i, 4, 230), run * run);
                        // The inside comes to light.
                        faces = faces == 0 ? 0 : Stage.ALL;
                    }
                    colour = alpha(colour, shown);
                });
                stage.still();
            }
            float pool = smooth(t, NAIL + 0.4f, BURST) * (1 - smooth(t, BURST + 0.1f, BURST + 1.2f));
            for (int i = 0; i < 170 && pool > 0.01f; i++) {
                float angle = (float) Math.TAU * hash(i, 1, 231);
                float far = 44 * (float) Math.sqrt(hash(i, 2, 231)) * pool;
                stage.cube(cos(angle) * far, 0.7f + 0.5f * sin(t * 4 + i), 4 + sin(angle) * far * 0.8f, 1.9f * Math.min(1, pool * 3), i, alpha(blend(HOT, 0xFFFF6A1A, hash(i, 3, 231)), shown), 1, Stage.ALL);
            }
            stage.glow(stage.lightBehind, 0, 2, 0, 60 * pool + 0.01f, alpha(0xFFFF8A2A, 0.6f * pool));
            // Out of his neck, and all he has inside comes after it.
            float out = t - NAIL;
            if (t > 0.8f && out < 1.5f) {
                float fly = Math.max(0, out);
                stage.place(9 + 44 * fly, high + 1 + 46 * fly - 62 * fly * fly, 13 + 14 * fly, 0, 0, -1.2f - fly * 9, 0.9f * (1 - smooth(out, 1.1f, 1.5f)));
                show(stage, nail, 0.7f, i -> colour = alpha(colour, shown));
                stage.still();
            }
            for (int i = 0; i < 110 && out > 0 && t < MELT + 0.8f; i++) {
                float way = (hash(i, 1, 232) + t * 1.4f) % 1;
                if (way > out * 1.4f) continue;
                float wide = 1 + 3 * way;
                stage.cube(9 + 26 * way + wide * (hash(i, 2, 232) - 0.5f), Math.max(1, high + 1 + 10 * way - 44 * way * way), 12 + 14 * way + wide * (hash(i, 3, 232) - 0.5f), 0.9f + 0.5f * hash(i, 4, 232), t * 4 + i, blend(0xFFFFF0B0, 0xFFFF9A2A, way), 1, Stage.ALL);
            }
            burst(stage, 9, high + 1, 14, out, 0.7f, 60, 70, 20, 0.7f, 0xFFFFFFFF, HOT, 233);
            shock(stage, t, 0.6f, 0.8f, 90, 10, 0xFFB09070);
            shock(stage, t, BURST, 1, 110, 14, HOT);
            stage.flash(alpha(0xFFFFE0A0, 0.2f * kick(t, NAIL, 8) + 0.5f * kick(t, BURST, 6)));
            splash(stage, 8, t - BURST, 234, COLOURS);
            prize(stage, dye, t, BURST, 30, 1, sway(t), 0xFFFFA04A, i -> flow(t, COLOURS));
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.1, SoundEvents.IRON_GOLEM_STEP, 1, 0.5), cue(0.6, SoundEvents.ANVIL_LAND, 0.6, 0.5), cue(NAIL, SoundEvents.ANVIL_USE, 0.7, 1.4), cue(NAIL, SoundEvents.IRON_GOLEM_DAMAGE, 1, 0.7), cue(NAIL + 0.1, SoundEvents.LAVA_POP, 1, 0.8), cue(1.8, SoundEvents.IRON_GOLEM_HURT, 1, 0.5),
                cue(MELT, SoundEvents.FIRECHARGE_USE, 0.8, 0.6), cue(2.6, SoundEvents.LAVA_POP, 1, 0.6), cue(3, SoundEvents.LAVA_EXTINGUISH, 0.7, 0.7), cue(BURST, SoundEvents.GENERIC_EXPLODE, 0.6, 1), cue(BURST, SoundEvents.GENERIC_SPLASH, 1, 0.7), cue(BURST + 0.1, SoundEvents.TOTEM_USE, 0.6, 1.1),
                cue(BURST + 0.5, SoundEvents.DYE_USE, 1, 0.8), cue(OUT + 0.2, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.2));
        }
    }

    /** All the stars come down at once, and what they shine with runs together. */
    static final class Starfall extends StarfallScene {
        private static final int STARS = 26;
        private static final float FALL = 0.55f;
        private static final float GATHER = 2.3f;
        private static final float BURST = 3.4f;
        private static final int[] COLOURS = {0xFFFFE06A, 0xFFFF8AF0, 0xFF9AC4FF, 0xFFFFFFFF, 0xFFB07AFF};
        private final Voxels dye = dye();

        Starfall() {
            super("STARFALL DYE", TITLE, OUT, END, 0xFFFFFFFF, 0xFFFFA0F0, Leave.PULL);
        }

        @Override
        void act(Stage stage, float t) {
            float hits = 0;
            for (int i = 0; i < STARS; i++) hits += kick(t, lands(i), 9);
            look(stage, t, 0.12f * sin(t * 0.6), mix(0.24f, 0.08f, smooth(t, GATHER, BURST)), 112, 27, 0.012f * Math.min(2, hits) + 0.04f * kick(t, BURST, 5));
            sky(stage, t, 0xFFFFC0F0);
            floor(stage, 0xFFE8E6A8);
            stage.glow(stage.lightBehind, -20, 44, -46, 60, alpha(0xFF5A3AD0, 0.4f * shown));
            stage.glow(stage.lightBehind, 24, 24, -46, 56, alpha(0xFFD03AB0, 0.3f * shown));
            for (int i = 0; i < STARS; i++) {
                float land = lands(i);
                float gx = 104 * (hash(i, 1, 240) - 0.5f);
                float gz = 62 * (hash(i, 2, 240) - 0.55f);
                int argb = COLOURS[i % COLOURS.length];
                float fall = (t - land + FALL) / FALL;
                if (fall > 0 && fall < 1) {
                    float left = 1 - fall;
                    float px = gx - 56 * left;
                    float py = 2 + 84 * left;
                    float more = Math.min(1, fall * 3) * 26;
                    stage.line(stage.light, px, py, gz, px - 0.55f * more, py + 0.83f * more, gz, 1.5f, 0.1f, 0xFFFFFFFF, alpha(argb, 0));
                    star(stage, px, py, gz, 4.5f, alpha(argb, shown));
                }
                float since = t - land;
                if (since <= 0) continue;
                shock(stage, gx, gz, since, argb);
                burst(stage, gx, 2, gz, since, 0.6f, 18, 46, 22, 0.7f, 0xFFFFFFFF, argb, 241 + i);
                // It lies there and shines, until it is called.
                float call = clamp((t - GATHER - 0.35f * hash(i, 3, 240)) / 0.7f);
                if (call >= 1) continue;
                float in = call * call;
                float turn = in * 5;
                float ox = gx * cos(turn) - gz * sin(turn);
                float oz = gx * sin(turn) + gz * cos(turn);
                float cx = ox * (1 - in);
                float cy = mix(2.2f, 30, smooth(call, 0, 1));
                float cz = mix(oz, 8, in);
                float size = 2.1f * Math.min(1, since * 6);
                stage.cube(cx, cy, cz, size, t * 2 + i, alpha(blend(argb, 0xFFFFFFFF, 0.25f), shown), 1, Stage.ALL);
                stage.cube(cx, cy, cz, size * 0.75f, -t * 2 + i + 0.8f, alpha(0xFFFFFFFF, shown), 1, Stage.ALL);
                stage.glow(stage.light, cx, cy, cz, 8 + 3 * sin(t * 5 + i), alpha(argb, 0.65f * shown));
                if (call > 0) stage.line(stage.light, cx, cy, cz, cx + (ox - cx) * 0.3f, cy - 9 * (1 - call), cz + (oz - cz) * 0.3f, 1, 0.1f, alpha(argb, 0.8f), alpha(argb, 0));
            }
            float ball = smooth(t, GATHER + 0.5f, BURST) * (t < BURST ? 1 : 0);
            if (ball > 0) {
                star(stage, 0, 30, 10, 16 * ball * (0.9f + 0.1f * sin(t * 40)), 0xFFFFF0FF);
                stage.glow(stage.light, 0, 30, 10, 26 * ball, alpha(0xFFFFB0F0, 0.8f * ball));
                pull(stage, 0, 30, 8, t, 90, 46, 0.9f, alpha(0xFFFFD0FF, ball));
            }
            shock(stage, t, BURST, 1, 120, 14, 0xFFFFA0F0);
            shock(stage, t, BURST + 0.15f, 1, 95, 9, 0xFF9AC4FF);
            stage.flash(alpha(0xFFFFF0FF, 0.6f * kick(t, BURST, 6)));
            splash(stage, 30, t - BURST, 242, COLOURS);
            prize(stage, dye, t, BURST, 30, 1, sway(t), 0xFFFFB0F0, i -> flow(t, COLOURS));
        }

        /** More and more of them. */
        private static float lands(int star) {
            return 0.45f + 1.6f * (float) Math.sqrt(star / (float) STARS) + 0.1f * hash(star, 4, 240);
        }

        /** A small ring on the ground where one came down. */
        private static void shock(Stage stage, float gx, float gz, float since, int argb) {
            if (since > 0.5f) return;
            float reach = 14 * quick(since, 0, 0.5f);
            for (int i = 0; i < 16; i++) {
                double from = Math.TAU * i / 16;
                double to = Math.TAU * (i + 1) / 16;
                stage.line(stage.light, gx + cos(from) * reach, 0.8f, gz + sin(from) * reach, gx + cos(to) * reach, 0.8f, gz + sin(to) * reach, 0.7f, 0.7f, alpha(argb, 1 - since * 2), alpha(argb, 1 - since * 2));
            }
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.7, 0.7), cue(lands(0), SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 0.8), cue(lands(3), SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 1), cue(lands(7), SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 1.2), cue(lands(11), SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 0.9),
                cue(lands(15), SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 1.1), cue(lands(19), SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 1.3), cue(lands(23), SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 1.5), cue(GATHER, SoundEvents.BEACON_ACTIVATE, 0.8, 1.3), cue(GATHER + 0.5, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.5),
                cue(BURST, SoundEvents.GENERIC_EXPLODE, 0.6, 1.3), cue(BURST, SoundEvents.GENERIC_SPLASH, 0.8, 0.9), cue(BURST + 0.1, SoundEvents.PLAYER_LEVELUP, 0.7, 1.2), cue(BURST + 0.5, SoundEvents.DYE_USE, 1, 0.8), cue(OUT + 0.1, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.3));
        }
    }
}
