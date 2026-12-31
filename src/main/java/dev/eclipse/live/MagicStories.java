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
import java.util.stream.IntStream;
import net.minecraft.sounds.SoundEvents;

/** Drops that are called, conjured or blown here. */
final class MagicStories {
    private MagicStories() {}

    /** Twelve stones make a gate, and it comes through from the other side. */
    static final class Portal extends Story {
        private static final int STONES = 12;
        private static final float WIDE = 30;
        private static final float OPEN = 2.15f;
        private final Voxels stone = new Voxels();

        Portal(Look look) {
            super(look, 3.4, Leave.PULL);
            stone.box(-6, -4, -4, 6, 4, 4, (x, y, z) -> z == 4 && Math.abs(x) + Math.abs(y) < 4 ? look.light() : bright(Math.abs(x) > 5 || Math.abs(y) > 3 ? look.bottom() : 0xFF2C2A3A, 0.6f + 0.4f * hash(x, y, z))).done();
        }

        @Override
        void act(Stage stage, float t) {
            float open = pop(t, OPEN, OPEN + 0.5f) * (1 - slow(t, got + 1.2f, got + 1.7f));
            look(stage, t, 0.22f * sin(t * 0.5 - 0.4), 0.05f, mix(114, 104, smooth(t, 0, OPEN)), 29, 0.004f * smooth(t, 1.2f, OPEN) + 0.03f * kick(t, OPEN, 5) + 0.025f * kick(t, got, 6));
            stage.glow(stage.lightBehind, 0, 30, -50, 80, alpha(look.light(), (0.1f + 0.35f * clamp(open)) * shown));
            floor(stage, look.ground());
            if (open > 0) surface(stage, t, open);
            for (int i = 0; i < STONES; i++) {
                float come = quick(t, 0.12f + 0.09f * i, 0.55f + 0.09f * i);
                float lit = smooth(t, 1.25f + 0.07f * i, 1.32f + 0.07f * i) * (1 - smooth(t, got + 1.5f, got + 1.8f));
                float fall = Math.max(0, t - got - 1.7f - 0.08f * hash(i, 1, 350));
                float angle = (float) Math.TAU * i / STONES + (float) Math.PI / 2 + 0.25f * t;
                float reach = WIDE + 90 * (1 - come);
                float py = 30 + sin(angle) * reach - 60 * fall * fall;
                if (come <= 0 || py < -12) continue;
                float flash = kick(t, 1.25f + 0.07f * i, 4);
                stage.place(cos(angle) * reach, py, -16 + 30 * (1 - come), 3 * (1 - come), 0, angle + (float) Math.PI / 2 + fall * 3 * (hash(i, 2, 350) - 0.5f), 1.05f);
                show(stage, stone, 0.12f, c -> {
                    if (colour == look.light()) {
                        glow = lit;
                        colour = blend(0xFF3A3848, colour, lit);
                    }
                    colour = alpha(blend(colour, look.light(), 0.35f * flash), shown);
                });
                stage.still();
                if (lit > 0) stage.glow(stage.light, cos(angle) * reach, py, -8, 9, alpha(look.light(), 0.5f * lit));
            }
            // What shoots out when it opens, and is pulled back in.
            float since = t - OPEN;
            if (since > 0 && since < 0.9f) for (int i = 0; i < 130; i++) {
                float far = sin(Math.min(1, since / 0.9f) * Math.PI) * (20 + 40 * hash(i, 1, 351));
                float angle = (float) Math.TAU * hash(i, 2, 351);
                float off = WIDE * 0.7f * (float) Math.sqrt(hash(i, 3, 351)) * (1 - 0.008f * far);
                stage.cube(cos(angle) * off, 30 + sin(angle) * off, -14 + far, 1.3f, t * 4 + i, alpha(blend(look.paint(i), 0xFFFFFFFF, 0.4f), shown), 0.9f, Stage.ALL);
            }
            if (t > 2.5f && t < got) {
                float way = slow(t, 2.3f, got);
                item(stage, t, 8 * sin(way * 5) * (1 - way), 30 + 6 * cos(way * 6) * (1 - way), mix(-90, 14, way), 9 * (1 - way), 0, 0.15f + 0.8f * way, i -> {
                    colour = blend(look.light(), colour, way);
                    glow = 0.9f;
                });
            }
            roar(stage, 0, 30, -8, t, got, got + 0.3f, 50, look.light());
            prize(stage, t);
        }

        private void surface(Stage stage, float t, float open) {
            for (int i = 0; i < 9; i++) {
                float way = (i / 9f + t * 0.45f) % 1;
                stage.place(0, 30, -17, 0, (float) Math.PI / 2, 0, open);
                stage.wave(stage.lightBehind, 0, WIDE * 0.92f * (1 - way), 5, alpha(look.paint(i), 0.55f * Math.min(1, 4 * way * (1 - way)) * shown));
                stage.still();
            }
            for (int i = 0; i < 90; i++) {
                float way = (hash(i, 1, 352) + t * 0.6f) % 1;
                float angle = (float) Math.TAU * hash(i, 2, 352) + way * 5;
                float off = WIDE * 0.9f * (1 - way) * open;
                stage.spark(stage.lightBehind, cos(angle) * off, 30 + sin(angle) * off, -17, 1.1f * (1 - 0.5f * way), t * 3 + i, alpha(i % 3 == 0 ? 0xFFFFFFFF : look.paint(i), Math.min(1, way * 5) * shown));
            }
            stage.glow(stage.lightBehind, 0, 30, -18, WIDE * 1.1f * open, alpha(look.light(), 0.8f * shown));
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.3, SoundEvents.STONE_PLACE, 1, 0.6), cue(0.6, SoundEvents.STONE_PLACE, 1, 0.7), cue(0.9, SoundEvents.STONE_PLACE, 1, 0.8), cue(1.2, SoundEvents.STONE_PLACE, 1, 0.9), cue(1.3, SoundEvents.END_PORTAL_FRAME_FILL, 1, 0.8), cue(1.6, SoundEvents.END_PORTAL_FRAME_FILL, 1, 1), cue(1.9, SoundEvents.END_PORTAL_FRAME_FILL, 1, 1.2),
                cue(OPEN, SoundEvents.END_PORTAL_SPAWN, 0.6, 1.3), cue(OPEN + 0.4, SoundEvents.PORTAL_TRIGGER, 0.4, 1.6), cue(got, SoundEvents.ENDERMAN_TELEPORT, 1, 0.8), cue(got + 1.6, SoundEvents.BEACON_DEACTIVATE, 0.7, 1.2));
        }
    }

    /** Six fires light one after the other, and heaven answers. */
    static final class Ritual extends Story {
        private static final float BEAM = 2.45f;
        private final Voxels pillar = new Voxels();

        Ritual(Look look) {
            super(look, 3.6, Leave.BLOW);
            Voxels.Paint rock = (x, y, z) -> bright(blend(look.ground(), 0xFF585868, 0.5f), 0.55f + 0.35f * hash(x, y, z));
            pillar.box(-4, 0, -4, 4, 1, 4, rock).box(-2, 2, -2, 2, 11, 2, (x, y, z) -> y == 6 ? look.bottom() : rock.at(x, y, z)).box(-3, 12, -3, 3, 12, 3, rock).box(-4, 13, -4, 4, 14, 4, rock).box(-3, 14, -3, 3, 14, 3, (x, y, z) -> 0xFF1A1420).done();
        }

        private static float lit(int i) {
            return 0.45f + 0.28f * i;
        }

        @Override
        void act(Stage stage, float t) {
            float beam = quick(t, BEAM, BEAM + 0.25f) * (1 - smooth(t, got + 0.5f, got + 1.1f));
            look(stage, t, mix(-0.35f, 0.25f, smooth(t, 0, out)), mix(0.34f, 0.16f, smooth(t, 1.2f, got)), mix(118, 108, smooth(t, 0, got)), mix(18, 27, smooth(t, 1, got)), 0.03f * kick(t, BEAM, 5) + 0.006f * beam);
            sky(stage, t, look.light());
            floor(stage, look.ground());
            float low = 0.7f * shown * (1 - smooth(t, got, got + 0.6f));
            float gone = 1 - slow(t, out, out + 0.5f);
            float ring = smooth(t, 0.4f, 2.1f);
            stage.wave(stage.light, 0.4f, 42 * ring, 1.6f, alpha(look.light(), 0.8f * low));
            stage.wave(stage.light, 0.4f, 34 * ring, 0.8f, alpha(look.light(), 0.5f * low));
            for (int i = 0; i < 6; i++) {
                float angle = (float) Math.TAU * i / 6;
                float px = cos(angle) * 42;
                float pz = sin(angle) * 42 - 8;
                float on = smooth(t, lit(i), lit(i) + 0.25f);
                stage.place(px, -1, pz, -angle, 0, 0, gone);
                show(stage, pillar, 0.1f, c -> {
                    if (colour == look.bottom()) glow = on;
                    colour = alpha(colour, shown);
                });
                stage.still();
                if (on > 0) fire(stage, px, 12, pz, t, (int) (26 * on * gone), 5.5f, 16, blend(look.light(), 0xFFFFFFFF, 0.5f), look.paint(i), 360 + i);
                burst(stage, px, 16, pz, t - lit(i), 0.6f, 26, 50, 10, 0.6f, 0xFFFFFFFF, look.light(), 361 + i);
                // From fire to fire, over the middle.
                for (int step = 2; step <= 3; step++) {
                    int other = (i + step) % 6;
                    float line = smooth(t, lit(Math.max(i, other)), lit(Math.max(i, other)) + 0.4f);
                    float to = (float) Math.TAU * other / 6;
                    if (line > 0 && (step == 2 || i < 3)) stage.line(stage.light, px, 0.6f, pz, mix(px, cos(to) * 42, line), 0.6f, mix(pz, sin(to) * 42 - 8, line), 0.7f, 0.7f, alpha(look.light(), 0.7f * low), alpha(look.light(), 0.7f * low));
                }
            }
            if (beam > 0) {
                for (float wide : new float[] {20, 11, 4}) stage.line(stage.lightBehind, 0, -2, -8, 0, 130, -8, wide * beam, wide * 1.3f * beam, alpha(blend(look.light(), 0xFFFFFFFF, wide < 5 ? 0.8f : 0.2f), 0.4f * shown), alpha(look.light(), 0.4f * shown));
                for (int i = 0; i < 50; i++) {
                    float way = (hash(i, 1, 367) + t * 0.9f) % 1;
                    float angle = (float) Math.TAU * hash(i, 2, 367) + way * 7;
                    stage.spark(stage.light, cos(angle) * 14, way * 90, sin(angle) * 14 - 8, 0.8f, t * 2 + i, alpha(look.paint(i), Math.min(1, 5 * way * (1 - way)) * beam));
                }
            }
            if (t > BEAM && t < got) {
                float down = smooth(t, BEAM, got);
                item(stage, t, 0, mix(105, 32, down), 2, 6 * (1 - down), 0, 0.9f, i -> {
                    colour = blend(colour, 0xFFFFFFFF, 0.7f - 0.4f * down);
                    glow = 1;
                });
            }
            shock(stage, t, BEAM, 0.8f, 100, 14, look.light());
            stage.flash(alpha(look.light(), 0.35f * kick(t, BEAM, 6)));
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            Cue[] own = new Cue[8];
            for (int i = 0; i < 6; i++) own[i] = cue(lit(i), SoundEvents.FIRECHARGE_USE, 0.6, 0.7 + 0.1 * i);
            own[6] = cue(BEAM, SoundEvents.BEACON_ACTIVATE, 1, 0.8);
            own[7] = cue(BEAM, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.4, 1.4);
            return cues(own);
        }
    }

    /** Words leave the bookshelves and go into it, until it has all of them. */
    static final class Enchant extends Story {
        private static final float[] LEVELS = {1.25f, 2, 2.75f};
        private static final int[][] SHELVES = {{-56, -14}, {56, -14}, {-27, -48}, {27, -48}};
        private static final int[] BOOKS = {0xFF8A3A2A, 0xFF3A5A8A, 0xFF4A7A3A, 0xFF8A7A3A, 0xFF5A3A7A};
        private final Voxels shelf = new Voxels();
        private final Voxels table = new Voxels();

        Enchant(Look look) {
            super(look, 3.5, Leave.PULL);
            Voxels.Paint wood = (x, y, z) -> bright(0xFF8A6238, 0.75f + 0.3f * hash(x, y, z));
            shelf.box(-11, 0, -2, 11, 36, 2, (x, y, z) -> {
                boolean board = y % 12 < 2 || Math.abs(x) > 9 || z < 2 && (x + y) % 2 == 0;
                int book = Math.floorDiv(x + 40, 2);
                return board ? wood.at(x, y, z) : y % 12 > 8 + 2 * hash(book, y / 12, 370) ? 0xFF1E1410 : bright(BOOKS[(int) (hash(book, y / 12, 371) * BOOKS.length)], 0.8f + 0.3f * hash(x, y, z));
            }).done();
            table.box(-10, 0, -10, 10, 11, 10, (x, y, z) -> Math.abs(x) > 7 && Math.abs(z) > 7 && y > 8 ? 0xFF5CE8E0 : y > 9 ? bright(look.bottom(), 0.7f + 0.3f * hash(x, y, z)) : bright(0xFF1E1830, 0.8f + 0.5f * hash(x, y, z))).done();
        }

        @Override
        void act(Stage stage, float t) {
            float level = 0;
            for (float at : LEVELS) level += smooth(t, at, at + 0.15f) / 3;
            float full = level;
            look(stage, t, 0.25f * sin(t * 0.5 + 0.8), 0.12f, mix(112, 100, smooth(t, 0, got)), 28, 0.014f * kicks(t, 8, LEVELS) + 0.03f * kick(t, got, 5));
            stage.glow(stage.lightBehind, 0, 32, -60, 80, alpha(look.light(), (0.15f + 0.3f * full) * shown));
            floor(stage, look.ground());
            float gone = 1 - slow(t, out, out + 0.5f);
            Move here = i -> colour = alpha(colour, shown);
            for (int[] at : SHELVES) {
                stage.place(at[0], -1, at[1], at[0] * -0.009f, 0, 0, gone);
                show(stage, shelf, 0.12f, here);
            }
            stage.place(0, -1, -4, 0.3f, 0, 0, gone);
            show(stage, table, 0.12f, here);
            stage.still();
            for (int i = 0; i < 56; i++) {
                float at = 0.2f + 2.5f * hash(i, 1, 372);
                float way = (t - at) / 0.95f;
                if (way <= 0 || way >= 1) continue;
                int[] from = SHELVES[i % 4];
                float in = way * way;
                float px = mix(from[0] + 16 * (hash(i, 2, 372) - 0.5f), 0, in);
                float py = mix(8 + 28 * hash(i, 3, 372), 34, in) + 16 * sin(way * Math.PI);
                float pz = mix(from[1] + 4, 6, in);
                int shape = (int) (hash(i, 4, 372) * 0xFFFF) | 0x92;
                int ink = alpha(blend(look.paint(i), 0xFFFFFFFF, 0.45f), Math.min(1, way * 5) * shown);
                for (int dot = 0; dot < 15; dot++) if ((shape >> dot & 1) == 1) stage.cube(px + (dot % 3 - 1) * 1.1f, py + (2 - dot / 3) * 1.1f, pz, 0.52f * (1 - 0.6f * in), 0, ink, 1, Stage.ALL);
            }
            float turn = t * 0.8f + 2 * full;
            float ready = shown * (1 - smooth(t, got, got + 0.3f));
            for (int i = 0; i < 3; i++) {
                float grown = pop(t, LEVELS[i], LEVELS[i] + 0.35f);
                if (grown > 0 && ready > 0) circle(stage, 0, 33, -10 - 5 * i, (22 + 9 * i) * grown, i % 2 == 0 ? turn : -turn, alpha(look.paint(i), 0.75f * ready));
                shock(stage, t, LEVELS[i], 0.6f, 70, 8, look.light());
                burst(stage, 0, 33, 10, t - LEVELS[i], 0.7f, 40 + 20 * i, 80, 4, 0.7f, 0xFFFFFFFF, look.light(), 373 + i);
            }
            if (t < got) {
                float up = smooth(t, 0.2f, 1);
                item(stage, t, 0, mix(20, 33, up) + sin(t * 3), 6, 0.5f * sin(t * 1.6), 0, 0.85f * up + 0.1f * kicks(t, 6, LEVELS), i -> {
                    colour = blend(blend(colour, 0xFF585064, 0.7f * (1 - full)), 0xFFFFFFFF, 0.6f * kicks(t, 5, LEVELS));
                    glow = 0.2f + 0.7f * full;
                });
            }
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.2, SoundEvents.BOOK_PAGE_TURN, 1, 0.8), cue(0.6, SoundEvents.BOOK_PAGE_TURN, 1, 1), cue(LEVELS[0], SoundEvents.ENCHANTMENT_TABLE_USE, 1, 0.7), cue(1.6, SoundEvents.BOOK_PAGE_TURN, 1, 1.1), cue(LEVELS[1], SoundEvents.ENCHANTMENT_TABLE_USE, 1, 0.9), cue(2.4, SoundEvents.BOOK_PAGE_TURN, 1, 1.2), cue(LEVELS[2], SoundEvents.ENCHANTMENT_TABLE_USE, 1, 1.1),
                cue(LEVELS[2], SoundEvents.EVOKER_CAST_SPELL, 0.8, 1.1), cue(got, SoundEvents.TOTEM_USE, 0.5, 1.3));
        }
    }

    /** The night draws its outline with stars, and then it comes down. */
    static final class Outline extends Story {
        private static final int POINTS = 26;
        private static final float DRAWN = 1.7f;
        private static final float FAR = -44;
        private final float[] points;
        /** So big that it fills the sky. */
        private final float big = 62f / (item.y[item.size - 1] - item.y[0] + 1);

        Outline(Look look) {
            super(look, 3, Leave.BLOW);
            // In each direction the cube that is furthest away.
            float[] most = new float[POINTS];
            int[] cube = new int[POINTS];
            for (int i = 0; i < item.size; i++) {
                float far = (float) Math.hypot(item.x[i], item.y[i]);
                int at = Math.floorMod((int) Math.floor(Math.atan2(item.y[i], item.x[i]) / Math.TAU * POINTS), POINTS);
                if (far <= most[at]) continue;
                most[at] = far;
                cube[at] = i;
            }
            // Something thin has nothing in some directions.
            int[] all = IntStream.rangeClosed(0, POINTS).map(i -> i % POINTS).filter(at -> most[at] > 0).map(at -> cube[at]).toArray();
            points = new float[2 * all.length];
            for (int i = 0; i < all.length; i++) {
                points[2 * i] = item.x[all[i]];
                points[2 * i + 1] = item.y[all[i]];
            }
        }

        @Override
        void act(Stage stage, float t) {
            float near = smooth(t, 2.45f, got);
            look(stage, t, 0.12f * sin(t * 0.7), 0.03f, 106, 29, 0.03f * kick(t, got, 5));
            sky(stage, t, look.light());
            floor(stage, look.ground());
            // Some fall while you look.
            for (int i = 0; i < 5; i++) {
                float since = t - 0.4f - 1.1f * i;
                if (since <= 0 || since > 0.6f) continue;
                float px = -70 + 150 * hash(i, 1, 380) + 90 * since;
                float py = 78 - 60 * since;
                stage.line(stage.lightBehind, px, py, -60, px - 26, py + 17, -60, 0.6f, 0.05f, alpha(0xFFFFFFFF, (1 - since / 0.6f) * shown), 0);
            }
            stage.glow(stage.lightBehind, 0, 40, FAR - 4, 60, alpha(look.light(), 0.4f * smooth(t, DRAWN, 2.4f) * (1 - near) * shown));
            constellation(stage, smooth(t, 0.1f, DRAWN), 0, 40, FAR, big, alpha(blend(look.light(), 0xFFFFFFFF, 0.3f), shown * (1 - smooth(t, 2.3f, 2.8f))), points);
            stage.flash(alpha(look.light(), 0.25f * kick(t, DRAWN, 6)));
            if (t > DRAWN && t < got) item(stage, t, 0, mix(40, 30, near), mix(FAR, 14, near), 0, 0, mix(big / (float) look.size(), 1, near), i -> {
                // Stardust fills it from all sides.
                float there = quick(t, DRAWN + 0.45f * hash(i, 1, 381), DRAWN + 0.35f + 0.45f * hash(i, 1, 381));
                x += (1 - there) * 60 * (hash(i, 2, 381) - 0.5f);
                y += (1 - there) * 60 * (hash(i, 3, 381) - 0.5f);
                if (there < 1) faces = Stage.ALL;
                half *= there;
                colour = blend(blend(look.light(), 0xFFFFFFFF, 0.5f), colour, 0.35f * there + 0.65f * near);
                glow = 1 - 0.4f * near;
            });
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.15, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.6), cue(0.5, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.8), cue(0.85, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1), cue(1.2, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.25), cue(DRAWN, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.4), cue(DRAWN + 0.1, SoundEvents.BEACON_ACTIVATE, 0.6, 1.6),
                cue(2.5, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 0.7), cue(got, SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 0.8));
        }
    }

    /** A storm wanders in and drops it at your feet. */
    static final class Whirl extends Story {
        private static final float[] FLASHES = {1.1f, 1.95f, 2.7f};
        private static final int CUBES = 340;

        Whirl(Look look) {
            super(look, 3.4, Leave.BLOW);
        }

        @Override
        void act(Stage stage, float t) {
            float wind = smooth(t, 0.1f, 0.9f);
            float since = t - got;
            look(stage, t, 0.2f * sin(t * 0.5), 0.06f, 110, 29, 0.007f * wind * (1 - smooth(t, got, got + 0.2f)) + 0.02f * kicks(t, 8, FLASHES) + 0.03f * kick(t, got, 5));
            stage.glow(stage.lightBehind, 0, 40, -50, 90, alpha(look.light(), (0.18f + 0.5f * kicks(t, 6, FLASHES)) * shown));
            floor(stage, look.ground());
            float cx = mix(-70, 0, smooth(t, 0, 1.9f));
            if (since < 1.1f) for (int i = 0; i < CUBES; i++) {
                float high = (hash(i, 1, 390) + t * 0.22f) % 1;
                float wide = 3 + 34 * (float) Math.pow(high, 1.3) * (0.75f + 0.5f * hash(i, 2, 390));
                float angle = (float) Math.TAU * hash(i, 3, 390) + t * (9 - 4.5f * high);
                // When it ends, everything flies on.
                wide += Math.max(0, since) * (60 + 90 * hash(i, 4, 390));
                float py = 84 * high - 30 * Math.max(0, since) * Math.max(0, since);
                float bend = cx * (1 - 0.25f * high) + 6 * sin(t * 2.2 + high * 5) * high;
                stage.cube(bend + cos(angle) * wide, py, sin(angle) * wide - 6, (0.6f + 1.2f * hash(i, 5, 390)) * wind * (1 - smooth(since, 0.5f, 1.1f)), t * 5 + i, alpha(bright(look.paint(i), 0.6f + 0.5f * hash(i, 6, 390)), shown), 0.25f, Stage.ALL);
            }
            float blow = wind * (1 - smooth(since, 0, 0.3f)) * shown;
            for (int i = 0; i < 26 && blow > 0; i++) {
                float high = (i + 0.5f) / 26;
                float wide = 4 + 36 * (float) Math.pow(high, 1.3);
                float from = t * (10 - 5 * high) + i * 2.4f;
                float bend = cx * (1 - 0.25f * high) + 6 * sin(t * 2.2 + high * 5) * high;
                for (int k = 0; k < 6; k++) {
                    float a = from + k * 0.28f;
                    float b = a + 0.28f;
                    stage.line(sin(a) > 0 ? stage.light : stage.lightBehind, bend + cos(a) * wide, 84 * high, sin(a) * wide - 6, bend + cos(b) * wide, 84 * high, sin(b) * wide - 6, 1.1f, 1.1f, alpha(look.light(), 0.09f * k * blow), alpha(look.light(), 0.09f * (k + 1) * blow));
                }
            }
            if (t > 0.5f && t < got) {
                float down = smooth(t, 2.5f, got);
                float high = mix(0.5f + 0.35f * sin(t * 2.6), 0.36f, down);
                float angle = t * 6.5f;
                float wide = (6 + 22 * high) * (1 - down);
                item(stage, t, cx * (1 - 0.25f * high) + cos(angle) * wide, 84 * high, sin(angle) * wide - 6 + 20 * down, 0, t * 6 * (1 - down), 0.45f + 0.45f * down, i -> glow = 0.8f);
            }
            for (int i = 0; i < FLASHES.length; i++) {
                float flash = t - FLASHES[i];
                if (flash < 0 || flash > 0.28f) continue;
                float px = cx + (i - 1) * 44;
                bolt(stage, t, px + 16, 100, -30, px, 0, -14, 9, 0.8f, blend(look.light(), 0xFFFFFFFF, 0.4f), 391 + i);
            }
            stage.flash(alpha(look.light(), 0.3f * kicks(t, 9, FLASHES)));
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.1, SoundEvents.ELYTRA_FLYING, 0.5, 0.9), cue(0.3, SoundEvents.BREEZE_WHIRL, 1, 0.7), cue(FLASHES[0], SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6, 1.2), cue(1.5, SoundEvents.BREEZE_WHIRL, 1, 0.8), cue(FLASHES[1], SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6, 1), cue(FLASHES[2], SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8, 0.9),
                cue(got, SoundEvents.WIND_CHARGE_BURST, 1, 0.7), cue(got + 0.1, SoundEvents.GENERIC_EXPLODE, 0.4, 1.3));
        }
    }

    /** Many small ones hop in from both sides, and climb onto each other until there is a big one. */
    static final class Swarm extends Story {
        private static final int COUNT = 40;
        private static final float WAY = 1.1f;
        private final Voxels small = coarse(item, 4);
        private final float low;
        private final float high;

        Swarm(Look look) {
            super(look, 3.5, Leave.FALL);
            low = item.y[0];
            high = item.y[item.size - 1];
        }

        private static float start(int i) {
            return 0.1f + 0.055f * i;
        }

        @Override
        void act(Stage stage, float t) {
            float size = (float) look.size();
            float floor = -low * size * 0.95f;
            float all = 0;
            for (int i = 0; i < COUNT; i++) all += smooth(t, start(i) + WAY, start(i) + WAY + 0.12f) / COUNT;
            float grown = all;
            look(stage, t, 0.2f * sin(t * 0.6 - 0.3), 0.12f, mix(102, 106, grown), mix(20, 27, grown), 0.004f * smooth(t, 1, got) + 0.03f * kick(t, got, 5));
            stage.glow(stage.lightBehind, 0, 24, -40, 70, alpha(look.light(), (0.12f + 0.3f * grown) * shown));
            floor(stage, look.ground());
            motes(stage, stage.lightBehind, t, 40, 0.12f, 0.45f, alpha(look.light(), 0.6f * shown));
            for (int i = 0; i < COUNT; i++) {
                float way = (t - start(i)) / WAY;
                if (way <= 0 || way >= 1) continue;
                float side = i % 2 == 0 ? -1 : 1;
                float own = t + i;
                float hops = way * 5 + hash(i, 1, 400);
                float hop = Math.abs(sin(hops * Math.PI));
                // The last hop goes up to where the others are.
                float top = grown * (high - low) * size * smooth(way, 0.8f, 1);
                float px = side * mix(88, 0, way);
                float pz = mix(34 * hash(i, 2, 400) - 10, 0, way * way);
                stage.place(px, 4 + 6 * hop + top, pz, side * -0.5f, 0, side * 0.35f * cos(hops * Math.PI), size * 0.95f);
                show(stage, small, 0.3f, c -> {
                    finish(look, own);
                    colour = alpha(colour, shown);
                });
                stage.still();
                if (hop < 0.25f) stage.glow(stage.lightBehind, px, 1, pz, 5, alpha(look.light(), 0.4f * shown));
            }
            if (grown > 0 && t < got) {
                float fresh = 0.12f * sin(t * 30) * (1 - smooth(t, got - 0.3f, got));
                item(stage, t, 0, floor + 1.5f, 0, 0.12f * sin(t * 13), 0.03f * sin(t * 17), 0.95f + 0.1f * smooth(t, got - 0.3f, got), i -> {
                    float at = (y - low) / (high - low + 1) + 0.12f * (hash(Math.floorDiv(Math.round(x), 4), Math.floorDiv(Math.round(y), 4), 401) - 0.5f);
                    float there = clamp((grown * 1.15f - at) * 9);
                    if (there < 1) faces = Stage.ALL;
                    half *= there;
                    glow = Math.max(glow, 1 - there);
                    colour = blend(look.light(), colour, there + fresh);
                });
            }
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            Cue[] own = new Cue[13];
            for (int i = 0; i < 12; i++) own[i] = cue(0.4 + 0.24 * i, i % 3 == 0 ? look.voice().get() : SoundEvents.ITEM_PICKUP, i % 3 == 0 ? 0.35 : 0.5, i % 3 == 0 ? 1.6 : 0.6 + 0.08 * i);
            own[12] = cue(got, SoundEvents.TOTEM_USE, 0.5, 1.3);
            return cues(own);
        }
    }
}
