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

/** Drops that somebody brings, that grow, or that are mixed. */
final class WildStories {
    private WildStories() {}

    /** Something long jumps over you, comes up again, and spits it out. */
    static final class Serpent extends Story {
        private static final float UP = 0.35f;
        private static final float AGAIN = 2;
        private final Maw maw;
        private final Voxels link;

        Serpent(Look look) {
            super(look, 3.4, Leave.FALL);
            Voxels.Paint skin = (x, y, z) -> bright(blend(look.paint(0), look.paint(1), noise(x * 0.3f + 9, y * 0.3f + 9, z * 0.3f + 9)), 0.55f + 0.45f * hash(x, y, z));
            maw = maw(skin, 0xFF8A2A4A, look.light(), blend(look.bottom(), 0xFFE8E0D0, 0.5f), true);
            link = link(skin, blend(look.paint(1), 0xFFF0E8D0, 0.6f), look.bottom());
        }

        /** Where its head is on its way over the stage. */
        private static float[] jump(float t) {
            float way = (t - UP) / 1.35f;
            return new float[] {mix(-56, 56, way), way < 0 || way > 1 ? -30 : 74 * sin(way * Math.PI) - 8, -30 + 18 * sin(way * Math.PI)};
        }

        @Override
        void act(Stage stage, float t) {
            float up = quick(t, AGAIN, AGAIN + 0.6f) * (1 - slow(t, got + 1.1f, got + 1.8f));
            look(stage, t, 0.18f * sin(t * 0.6), 0.06f, 110, 28, 0.02f * kick(t, UP + 0.05f, 6) + 0.02f * kick(t, UP + 1.3f, 6) + 0.03f * kick(t, AGAIN, 5) + 0.03f * kick(t, got, 5));
            stage.glow(stage.lightBehind, 0, 34, -56, 80, alpha(look.light(), 0.25f * shown));
            floor(stage, look.ground());
            motes(stage, stage.lightBehind, t, 40, 0.15f, 0.5f, alpha(look.light(), 0.6f * shown));
            if (t < UP + 2.3f) {
                body(stage, link, 30, 0.9f, 1.5f, 0.14f, share -> jump(t - (1 - share) * 0.85f), i -> {});
                float[] at = jump(t);
                float[] next = jump(t + 0.02f);
                if (at[1] > -8 && next[1] > -30) {
                    aim(stage, at[0], at[1], at[2], next[0] - at[0], next[1] - at[1], next[2] - at[2], 1.9f);
                    bite(stage, maw, 0.35f, 0.16f, look.light(), i -> {});
                }
            }
            if (up > 0) {
                float open = 0.1f + 0.9f * smooth(t, 2.8f, got - 0.1f) * (1 - smooth(t, got + 0.35f, got + 0.8f));
                float back = 9 * kick(t, got, 4) - 7 * smooth(t, 2.8f, got - 0.1f) * (1 - smooth(t, got, got + 0.1f));
                float hx = 3 * sin(t * 1.6);
                float hy = mix(-34, 48, up) + 1.5f * sin(t * 2.1);
                float hz = -14 - back;
                body(stage, link, 24, 2, 1.7f, 0.14f, share -> new float[] {mix(0, hx, share) + 5 * sin(share * Math.PI * 2 + t) * (1 - share), mix(-8, hy, share), mix(-44, hz, share * share) - 14 * sin(share * Math.PI) * (1 - share)}, i -> {
                    // You see how it comes up.
                    float bulge = clamp(1 - Math.abs(along - (t - 2.3f)) * 7);
                    half *= 1 + 0.35f * bulge;
                    x *= 1 + 0.35f * bulge;
                    y *= 1 + 0.35f * bulge;
                });
                stage.place(hx, hy, hz, 0.12f * sin(t * 1.3), 0.12f, 0, 2.3f);
                bite(stage, maw, open, 0.16f, look.light(), i -> {});
                if (t > got - 0.35f && t < got) stage.glow(stage.light, hx, hy - 2, hz + 20, 26 * smooth(t, got - 0.35f, got), alpha(look.light(), 0.9f));
            }
            for (float[] hole : new float[][] {{-52, UP + 0.05f}, {52, UP + 1.3f}, {0, AGAIN}}) {
                stage.place(hole[0], 0, -30, 0, 0, 0, 1);
                shock(stage, t, hole[1], 0.7f, 50, 8, look.light());
                stage.still();
                rubble(stage, hole[0], 1, -30, t - hole[1], 1.5f, 60, 30, 40, 1.3f, i -> bright(i % 4 == 0 ? look.paint(i) : look.ground(), 0.4f + 0.4f * hash(i, 1, 410)), 0.1f, 411 + (int) hole[0]);
            }
            roar(stage, 0, 44, 4, t, got - 0.1f, got + 0.4f, 55, look.light());
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(UP, SoundEvents.GRAVEL_BREAK, 1, 0.5), cue(UP, SoundEvents.GENERIC_EXPLODE, 0.4, 1), cue(UP + 0.3, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8, 0.5), cue(UP + 1.3, SoundEvents.GRAVEL_BREAK, 1, 0.6), cue(AGAIN, SoundEvents.GENERIC_EXPLODE, 0.6, 0.8), cue(AGAIN + 0.2, SoundEvents.RAVAGER_AMBIENT, 1, 0.6),
                cue(got - 0.1, SoundEvents.RAVAGER_ROAR, 0.9, 0.9), cue(got, SoundEvents.LLAMA_SPIT, 1, 0.7));
        }
    }

    /** It looks out of one pot after the other, and then it has seen you. */
    static final class Peek extends Story {
        private static final float[] LOOKS = {0.45f, 1.1f, 1.75f, 2.4f};
        private static final int CLAY = 0xFF9A5438;
        private static final float LEAP = 3.5f;
        /** Where it is at each look: left, right, and always in the middle at the end. */
        private final int first = Math.random() < 0.5 ? -1 : 1;
        private final int[] places = {first, -first, first, 0};
        private final Voxels pot = new Voxels();

        Peek(Look look) {
            super(look, 4.1, Leave.FALL);
            for (int y = 0; y <= 20; y++) {
                float wide = y > 17 ? 13 : 11 + 4 * sin(y / 17.0 * Math.PI);
                for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) {
                    float far = (float) Math.sqrt(x * x + z * z);
                    if (far <= wide && (far > wide - 2 || y == 0)) pot.put(x, y, z, y == 7 || y == 13 || y == 10 && (int) (Math.atan2(z, x) * 5 + 40) % 2 == 0 ? bright(look.light(), 0.8f + 0.2f * hash(x, y, z)) : bright(CLAY, 0.75f + 0.3f * hash(x, y, z)));
                }
            }
            pot.done();
        }

        @Override
        void act(Stage stage, float t) {
            float tremble = smooth(t, 3, LEAP) * (t < LEAP ? 1 : 0);
            look(stage, t, 0.1f * sin(t * 0.7), 0.13f, mix(112, 96, smooth(t, 2.7f, LEAP)) + 10 * smooth(t, got, got + 0.3f), 24, 0.005f * tremble + 0.03f * kick(t, LEAP, 7) + 0.03f * kick(t, got, 6));
            stage.glow(stage.lightBehind, 0, 26, -50, 70, alpha(look.light(), 0.22f * shown));
            floor(stage, look.ground());
            motes(stage, stage.lightBehind, t, 40, 0.1f, 0.45f, alpha(look.light(), 0.6f * shown));
            float gone = 1 - slow(t, out, out + 0.5f);
            for (int place = -1; place <= 1; place++) {
                if (place == 0 && t >= LEAP) continue;
                float bump = 0;
                for (int i = 0; i < LOOKS.length; i++) if (places[i] == place) bump += kick(t, LOOKS[i] - 0.1f, 7);
                float shake = tremble * (place == 0 ? 1 : 0.3f) + bump * 0.7f;
                stage.place(place * 44, 1.5f * tremble * Math.abs(sin(t * 23 + place)), place == 0 ? -4 : -14, 0, 0, 0.09f * shake * sin(t * 40), gone);
                show(stage, pot, 0.12f, i -> colour = alpha(colour, shown));
                stage.still();
            }
            for (int i = 0; i < LOOKS.length; i++) {
                float up = pop(t, LOOKS[i], LOOKS[i] + 0.16f) * (1 - smooth(t, LOOKS[i] + 0.42f, LOOKS[i] + 0.54f));
                if (up <= 0.02f) continue;
                // A look to both sides, then at you.
                item(stage, t, places[i] * 44, mix(8, 28, up), places[i] == 0 ? -4 : -14, i == 3 ? 0 : 0.8f * sin((t - LOOKS[i]) * 14), 0, 0.72f, c -> {});
            }
            if (t >= LEAP && t < got) {
                float way = slow(t, LEAP - 0.2f, got);
                item(stage, t, 0, 14 + 12 * way + 26 * sin(way * Math.PI), mix(-4, 66, way), 0.25f * sin(t * 20) * (1 - way), 0.3f * sin(t * 12) * (1 - way), 0.75f + 0.5f * way, i -> glow = 0.5f);
            }
            rubble(stage, 0, 10, -4, t - LEAP, 2.4f, 110, 56, 40, 1.5f, i -> i % 5 == 0 ? look.light() : bright(CLAY, 0.6f + 0.5f * hash(i, 1, 420)), 0.15f, 421);
            shock(stage, t, LEAP, 0.7f, 80, 12, look.light());
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(LOOKS[0], SoundEvents.DECORATED_POT_STEP, 1, 1), cue(LOOKS[0] + 0.05, look.voice().get(), 0.5, 1.5), cue(LOOKS[1], SoundEvents.DECORATED_POT_STEP, 1, 1.1), cue(LOOKS[1] + 0.05, look.voice().get(), 0.5, 1.6), cue(LOOKS[2], SoundEvents.DECORATED_POT_STEP, 1, 1.2), cue(LOOKS[2] + 0.05, look.voice().get(), 0.5, 1.7), cue(LOOKS[3], look.voice().get(), 0.7, 1.3),
                cue(3.05, SoundEvents.DECORATED_POT_HIT, 1, 0.8), cue(3.25, SoundEvents.DECORATED_POT_HIT, 1, 1), cue(LEAP, SoundEvents.DECORATED_POT_SHATTER, 1, 0.8), cue(LEAP + 0.1, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8, 0.7), cue(got, SoundEvents.GENERIC_EXPLODE, 0.35, 1.5));
        }
    }

    /** A seed falls, and what blooms has it in the middle. */
    static final class Bloom extends Story {
        private static final float SEED = 0.6f;
        private static final float BUD = 1.9f;
        private static final int PETALS = 7;
        private static final float HIGH = 22;
        private final Voxels leaf = blade(18, 4, (x, y, z) -> bright(x == 0 ? 0xFF8AC85A : 0xFF4E9A3E, 0.8f + 0.3f * hash(x, y, z)));
        private final Voxels[] petals = new Voxels[2];

        Bloom(Look look) {
            super(look, 3.1, Leave.BLOW);
            for (int i = 0; i < 2; i++) {
                int from = look.paint(i);
                int to = look.paint(i + 1);
                petals[i] = blade(22, 6.5f, (x, y, z) -> x == 0 ? blend(from, 0xFFFFFFFF, 0.5f) : bright(blend(from, to, clamp(y / 22f)), 0.85f + 0.2f * hash(x, y, z)));
            }
        }

        /** Something long and flat that bends outwards at the end. */
        private static Voxels blade(int tall, float wide, Voxels.Paint paint) {
            Voxels blade = new Voxels();
            for (int y = 0; y <= tall; y++) {
                int half = Math.round(wide * (float) Math.pow(Math.sin(Math.PI * Math.min(1, 0.12 + 0.88 * y / tall)), 0.7));
                for (int x = -half; x <= half; x++) for (int deep = 0; deep < 2; deep++) blade.put(x, y, Math.round(0.012f * y * y - 0.1f * x * x) - deep, paint.at(x, y, deep));
            }
            return blade.done();
        }

        @Override
        void act(Stage stage, float t) {
            float open = pop(t, got - 0.35f, got + 0.3f);
            look(stage, t, 0.25f * sin(t * 0.5 + 0.3), 0.2f, mix(88, 106, smooth(t, SEED, BUD)), mix(14, 28, smooth(t, SEED, BUD)), 0.012f * kick(t, SEED, 7) + 0.02f * kick(t, got, 5));
            stage.glow(stage.lightBehind, 0, 30, -44, 70, alpha(look.light(), (0.15f + 0.3f * smooth(t, BUD, got)) * shown));
            floor(stage, look.ground());
            float gone = 1 - slow(t, out, out + 0.5f);
            // Grass grows where the seed has fallen.
            for (int i = 0; i < 80; i++) {
                float far = 5 + 46 * (float) Math.sqrt(hash(i, 1, 430));
                float angle = (float) Math.TAU * hash(i, 2, 430);
                float tall = (2 + 5 * hash(i, 3, 430)) * quick(t, SEED + far * 0.02f, SEED + 0.5f + far * 0.02f) * gone;
                float px = cos(angle) * far;
                float pz = sin(angle) * far - 4;
                int green = alpha(bright(0xFF6AB04A, 0.6f + 0.5f * hash(i, 4, 430)), shown);
                for (int k = 0; k < tall; k++) stage.cube(px + 0.25f * k * sin(t * 2 + i), k + 0.2f, pz, 0.55f, 0, green, 0.15f, Stage.ALL);
                if (i % 5 == 0 && tall > 2) stage.cube(px + 0.25f * tall * sin(t * 2 + i), tall + 0.8f, pz, 1.1f * smooth(t, BUD, got), t + i, alpha(look.paint(i), shown), 0.5f, Stage.ALL);
            }
            if (t < SEED) {
                float high = 80 * (1 - slow(t, 0, SEED));
                star(stage, 3 * sin(t * 12), high + 2, 0, 4 + 2 * sin(t * 30), alpha(look.light(), shown));
            }
            float stem = quick(t, SEED + 0.1f, BUD) * gone;
            for (int i = 0; i < 34; i++) {
                float share = i / 34f;
                if (share > stem) break;
                stage.cube(3 * sin(share * 3 + 0.5) - 1.4f, share * HIGH - 1, -4, 1.7f - 0.6f * share, 0, alpha(bright(0xFF5AA046, 0.7f + 0.4f * hash(i, 1, 431)), shown), 0.12f, Stage.ALL);
            }
            Move here = i -> colour = alpha(colour, shown);
            for (int i = 0; i < 4; i++) {
                stage.place(0, 2 + 2 * i, -4, 1.1f + i * 2.1f, 0.7f + 0.05f * sin(t * 2 + i), 0, quick(t, 1 + 0.15f * i, 1.7f + 0.15f * i) * gone);
                show(stage, leaf, 0.15f, here);
            }
            float bud = pop(t, BUD - 0.4f, BUD + 0.3f) * gone * (1 + 0.05f * sin(t * 9) * smooth(t, BUD, got) * (1 - clamp(open)));
            // Two rows of petals. The outer one opens first and further.
            for (int row = 0; row < 2; row++) for (int i = 0; i < PETALS; i++) {
                float angle = (float) Math.TAU * (i + row * 0.5f) / PETALS;
                float wide = mix(0.16f, row == 0 ? 1.35f : 0.95f, row == 0 ? open : pop(t, got - 0.25f, got + 0.4f)) + 0.03f * sin(t * 2 + i);
                stage.place(2.5f * sin(angle), HIGH - 2, -4 + 2.5f * cos(angle), angle, wide, 0, bud * (row == 0 ? 1.15f : 0.95f));
                show(stage, petals[row], 0.3f, here);
            }
            stage.still();
            if (t > BUD && t < got) stage.glow(stage.light, 0, HIGH + 12, 6, 24, alpha(look.light(), (0.3f + 0.3f * sin(t * 12)) * smooth(t, BUD, got)));
            // Pollen.
            for (int i = 0; i < 60 && t > got; i++) {
                float way = ((t - got) * 0.35f + hash(i, 1, 432)) % 1;
                if (way > (t - got) * 0.35f) continue;
                float angle = (float) Math.TAU * hash(i, 2, 432) + t * 0.5f;
                stage.spark(stage.light, cos(angle) * (8 + 44 * way), HIGH + 8 + 50 * way, sin(angle) * (8 + 34 * way), 0.9f, t + i, alpha(look.paint(i), Math.min(1, 5 * way * (1 - way)) * shown));
            }
            rubble(stage, 0, 0.5f, 0, t - SEED, 1, 40, 20, 22, 0.8f, i -> bright(0xFF5E7A3A, 0.6f + 0.5f * hash(i, 1, 433)), 0.1f, 434);
            shock(stage, t, SEED, 1, 60, 8, 0xFF9AE06A);
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.1, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.5), cue(SEED, SoundEvents.GRASS_BREAK, 1, 0.8), cue(SEED + 0.2, SoundEvents.BONE_MEAL_USE, 1, 0.9), cue(1.2, SoundEvents.AZALEA_LEAVES_PLACE, 1, 0.9), cue(1.6, SoundEvents.AZALEA_LEAVES_PLACE, 1, 1.1), cue(BUD, SoundEvents.BONE_MEAL_USE, 1, 1.2), cue(got - 0.3, SoundEvents.AZALEA_LEAVES_BREAK, 1, 0.8),
                cue(got, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.3));
        }
    }

    /** Three things fall into the cauldron. It should have been two. */
    static final class Cauldron extends Story {
        private static final float[] DROPS = {0.75f, 1.35f, 1.95f};
        private static final float TOP = 23;
        private final Voxels pot = new Voxels();
        private final Voxels thing = new Voxels();

        Cauldron(Look look) {
            super(look, 3.4, Leave.FALL);
            for (int y = 0; y <= 20; y++) {
                float wide = y > 17 ? 18 : 12 + 7 * sin(y / 19.0 * Math.PI * 0.8);
                for (int x = -19; x <= 19; x++) for (int z = -19; z <= 19; z++) {
                    float far = (float) Math.sqrt(x * x + z * z);
                    if (far <= wide && (far > wide - 2.2f || y < 2)) pot.put(x, y, z, bright(y > 17 ? 0xFF4E4E5C : 0xFF2C2C36, 0.75f + 0.45f * hash(x, y, z)));
                }
            }
            for (int side = -1; side <= 1; side += 2) pot.bar(side * 10, 2, 8, side * 12, -5, 10, 2, 1.4f, Voxels.plain(0xFF2C2C36)).bar(side * 10, 2, -8, side * 12, -5, -10, 2, 1.4f, Voxels.plain(0xFF2C2C36)).box(side * 19, 12, -3, side * 19, 15, 3, (x, y, z) -> look.bottom());
            pot.done();
            thing.ball(0, 0, 0, 3.4f, 3.4f, 3.4f, (x, y, z) -> x + y > 2 ? 0xFFFFFFFF : 0xFFE0E0E0).done();
        }

        @Override
        void act(Stage stage, float t) {
            float boil = smooth(t, DROPS[2], got);
            float since = t - got;
            look(stage, t, 0.2f * sin(t * 0.6 + 0.2), 0.24f, mix(100, 108, smooth(t, 2.4f, got)), mix(20, 27, smooth(t, 2.4f, got)), 0.008f * kicks(t, 8, DROPS) + 0.006f * boil * (1 - smooth(since, 0, 0.8f)) + 0.03f * kick(t, got, 5));
            int brew = 0xFF3A4A5A;
            for (int i = 0; i < DROPS.length; i++) brew = blend(brew, look.paint(i), smooth(t, DROPS[i], DROPS[i] + 0.3f));
            if (t > DROPS[2] + 0.3f) brew = blend(look.paint((int) (t * 2.5f)), look.paint((int) (t * 2.5f) + 1), t * 2.5f % 1);
            int now = brew;
            stage.glow(stage.lightBehind, 0, 26, -44, 70, alpha(now, (0.2f + 0.3f * boil) * shown));
            floor(stage, look.ground());
            float gone = 1 - slow(t, out, out + 0.5f);
            fire(stage, 0, -2, -6, t, (int) (70 * shown * gone), 15, 13, 0xFFFFD25A, 0xFFE0401A, 440);
            float shake = boil * (since < 0 ? 1 : kick(t, got, 3));
            stage.place(0, 4 + shake * Math.abs(sin(t * 21)), -6, 0.05f * shake * sin(t * 33), 0, 0.05f * shake * sin(t * 27), gone);
            show(stage, pot, 0.1f, i -> colour = alpha(blend(colour, now, y > 17 ? 0.25f : 0), shown));
            stage.still();
            for (int gx = -8; gx <= 8; gx++) for (int gz = -8; gz <= 8; gz++) {
                float far = (float) Math.sqrt(gx * gx + gz * gz) * 2;
                if (far > 16.5f) continue;
                float wave = noise(gx * 0.4f + 20, t * 2, gz * 0.4f + 20);
                stage.cube(gx * 2, TOP - 3 + (1 + 4 * boil) * (wave - 0.5f), gz * 2 - 6, 1.02f * gone, 0, alpha(bright(now, 0.7f + 0.6f * wave), shown), 0.7f, Stage.ALL);
            }
            for (int i = 0; i < 40; i++) {
                float way = (hash(i, 1, 441) + t * (0.8f + 0.6f * hash(i, 2, 441))) % 1;
                float angle = (float) Math.TAU * hash(i, 3, 441);
                float far = 14 * hash(i, 4, 441);
                stage.cube(cos(angle) * far + 2 * sin(t * 3 + i), TOP - 2 + way * (10 + 20 * boil), sin(angle) * far - 6, (0.4f + 1.1f * hash(i, 5, 441)) * (1 - slow(way, 0.7f, 1)) * (0.3f + 0.7f * boil) * gone, 0, alpha(blend(look.paint(i), now, 0.5f), 0.9f * shown), 0.8f, Stage.ALL);
            }
            for (int i = 0; i < DROPS.length; i++) {
                float way = (t - DROPS[i] + 0.55f) / 0.55f;
                float side = (i - 1) * 40 + (i == 1 ? 6 : 0);
                if (way > 0 && way < 1) {
                    int k = i;
                    stage.place(side * (1 - way), mix(62, TOP, way * way) + 14 * sin(way * Math.PI), mix(20, -6, way), t * 6, t * 4, 0, 1.2f);
                    show(stage, thing, 0.5f, c -> colour = alpha(blend(colour, look.paint(k), 0.75f), shown));
                    stage.still();
                }
                rubble(stage, 0, TOP, -6, t - DROPS[i], 1, 34, 26, 34, 0.8f, k -> look.paint(k), 0.6f, 442 + i);
                burst(stage, 0, TOP + 2, 0, t - DROPS[i], 0.6f, 40, 60, 16, 0.7f, 0xFFFFFFFF, look.paint(i), 445 + i);
            }
            // It boils over.
            if (since > 0 && since < 1.6f) for (int i = 0; i < 170; i++) {
                float at = since - 0.35f * hash(i, 1, 448);
                if (at <= 0) continue;
                float angle = (float) Math.TAU * hash(i, 2, 448);
                float far = 4 + (7 + 26 * hash(i, 3, 448)) * at;
                float py = TOP + 78 * at * (0.5f + 0.6f * hash(i, 4, 448)) - 62 * at * at;
                if (py > 0) stage.cube(cos(angle) * far, py, sin(angle) * far - 6, 0.8f + 1.1f * hash(i, 5, 448), t * 4 + i, alpha(look.paint(i), shown), 0.6f, Stage.ALL);
            }
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.1, SoundEvents.FIRE_AMBIENT, 1, 1), cue(DROPS[0], SoundEvents.GENERIC_SPLASH, 0.6, 1.2), cue(DROPS[1], SoundEvents.GENERIC_SPLASH, 0.6, 1.1), cue(DROPS[1] + 0.2, SoundEvents.BREWING_STAND_BREW, 1, 0.9), cue(DROPS[2], SoundEvents.GENERIC_SPLASH, 0.7, 0.9), cue(DROPS[2] + 0.3, SoundEvents.BREWING_STAND_BREW, 1, 0.7), cue(2.6, SoundEvents.LAVA_POP, 1, 0.7), cue(3, SoundEvents.LAVA_POP, 1, 0.9),
                cue(got, SoundEvents.GENERIC_EXPLODE, 0.6, 1.2), cue(got, SoundEvents.GENERIC_SPLASH, 1, 0.7));
        }
    }

    /** Somebody paints the air in its colours, and the paint runs together. */
    static final class Brush extends Story {
        private static final int STROKES = 4;
        private static final int ACROSS = 46;
        private static final float TAKES = 0.5f;
        private static final float PULL = 2.65f;
        private final Voxels brush = new Voxels();

        Brush(Look look) {
            super(look, 3.4, Leave.PULL);
            brush.bar(0, 12, 0, 0, 44, 0, 1.3f, 2, (x, y, z) -> bright(0xFF9A6A3A, 0.8f + 0.3f * hash(x, y, z))).box(-5, 6, -2, 5, 12, 2, (x, y, z) -> bright(0xFFC8CCD8, 0.75f + 0.3f * hash(x, y, z)));
            for (int x = -5; x <= 5; x++) for (int z = -2; z <= 2; z++) for (int y = -5 + (int) (4 * hash(x, z, 450)); y < 6; y++) brush.put(x, y, z, 0xFFF0E8D8);
            brush.done();
        }

        private static float begin(int stroke) {
            return 0.2f + 0.6f * stroke;
        }

        private static float high(int stroke, float share) {
            return 60 - 15 * stroke + 5 * sin(share * 5 + stroke * 2);
        }

        @Override
        void act(Stage stage, float t) {
            float pull = slow(t, PULL - 0.2f, got);
            look(stage, t, 0.1f * sin(t * 0.8), 0.03f, 108, 29, 0.006f * smooth(t, PULL, got) * (t < got ? 1 : 0) + 0.03f * kick(t, got, 5));
            stage.glow(stage.lightBehind, 0, 30, -40, 90, alpha(look.light(), (0.1f + 0.35f * pull) * shown));
            floor(stage, look.ground());
            if (t < got) for (int s = 0; s < STROKES; s++) {
                float done = smooth(t, begin(s), begin(s) + TAKES) * (ACROSS + 2);
                for (int column = 0; column < ACROSS && column < done; column++) {
                    int c = s % 2 == 0 ? column : ACROSS - 1 - column;
                    float share = c / (ACROSS - 1f);
                    float since = t - begin(s) - TAKES * column / ACROSS;
                    int rows = 5 + (hash(c, s, 451) < 0.3f ? (int) Math.min(9 * hash(c, s, 452), since * 7) : 0);
                    for (int row = 0; row < rows; row++) {
                        // Bristles leave gaps at the ends.
                        if (row < 5 && column > ACROSS - 9 && hash(row, s, 453) < (column - ACROSS + 9) / 9f) continue;
                        float px = mix(-68, 68, share);
                        float py = high(s, share) + 6 - row * 3;
                        float turn = pull * (3 + 2 * hash(c, row, 454));
                        float dx = px * (1 - pull);
                        float dy = (py - 30) * (1 - pull);
                        float streak = 0.75f + 0.5f * hash(row, s, 455) * noise(c * 0.3f, row, s);
                        stage.cube(dx * cos(turn) - dy * sin(turn), 30 + dx * sin(turn) + dy * cos(turn), 2 * sin(c * 0.4 + s) + 8 * pull, (row < 5 ? 1.55f : 1) * (1 - 0.4f * pull), turn, alpha(bright(blend(look.paint(s), look.paint(s + 1), share * share * 0.7f), streak), shown), 0.45f + 0.4f * pull, Stage.ALL);
                    }
                }
            }
            int now = Math.clamp((int) ((t - 0.1f) / 0.6f), 0, STROKES - 1);
            float way = smooth(t, begin(now), begin(now) + TAKES);
            float share = now % 2 == 0 ? way : 1 - way;
            float away = 70 * smooth(t, begin(STROKES - 1) + TAKES, PULL + 0.2f) + 70 * (1 - smooth(t, 0, 0.25f));
            if (away < 70) {
                float down = high(now, share) - 15 * smooth(t, begin(now) + TAKES, begin(now) + 0.6f) * (now < STROKES - 1 ? 1 : 0);
                stage.place(mix(-68, 68, share), down + 4 + away, 7, 0, 0, (now % 2 == 0 ? 0.45f : -0.45f) * (1 - Math.abs(2 * way - 1)) + 0.1f, 1.1f);
                show(stage, brush, 0.25f, i -> {
                    if (y < 6) colour = blend(colour, look.paint(now), clamp((5 - y) * 0.2f));
                    colour = alpha(colour, shown);
                });
                stage.still();
            }
            if (pull > 0 && t < got) stage.glow(stage.light, 0, 30, 12, 34 * pull, alpha(look.light(), 0.7f * pull));
            splash(stage, 30, t - got, 456, look.paint());
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(begin(0), SoundEvents.BRUSH_GENERIC, 1, 0.8), cue(begin(1), SoundEvents.BRUSH_GENERIC, 1, 0.9), cue(begin(2), SoundEvents.BRUSH_GENERIC, 1, 1), cue(begin(3), SoundEvents.BRUSH_GENERIC, 1, 1.1), cue(PULL, SoundEvents.DYE_USE, 1, 0.6), cue(PULL + 0.3, SoundEvents.PORTAL_TRIGGER, 0.3, 1.9), cue(got, SoundEvents.GENERIC_SPLASH, 1, 0.8), cue(got + 0.3, SoundEvents.DYE_USE, 1, 1));
        }
    }
}
