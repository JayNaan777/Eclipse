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

/** The drops of the Astral Dragon: stars, and what somebody does with them. */
final class AstralScene {
    private static final int BLUE = 0xFF7AB0FF;
    private static final int VIOLET = 0xFFB06AFF;

    private AstralScene() {}

    /** Dark metal with a violet strip over the top, and a dial on each side. */
    static Voxels orrery() {
        return DragonStory.cube((x, y, z) -> {
            if (y == 7) return Math.abs(x + z + 1) < 3 ? blend(0xFFFFF0FF, 0xFFD050F0, Math.abs(x + z + 1) / 3f) : bright(0xFF4A4070, 0.8f + 0.4f * hash(x, y, z));
            float far = (float) Math.hypot((x == -8 || x == 7 ? z : x) + 0.5f, y + 0.5f);
            if (far > 2.4f && far < 4.4f) return bright(0xFF8A3CB0, 0.8f + 0.4f * hash(x, y, z));
            if (far < 2.4f) return 0xFF1A1230;
            return far > 9 && y < 0 ? 0xFFC858E8 : bright(blend(0xFF2A2A4C, 0xFF35566E, noise(x * 0.3f + 9, y * 0.3f + 9, z * 0.3f + 9)), 0.8f + 0.35f * hash(x, y, z));
        });
    }

    /** The dragon egg, with a few stars that never go out. */
    static Voxels egg() {
        Voxels egg = Textures.egg();
        for (int i = 0; i < egg.size; i++) if (hash(i, 1, 573) < 0.05f) egg.colour[i] = blend(0xFFFFFFFF, 0xFFB07AFF, hash(i, 2, 573));
        return egg;
    }

    /** A lightning rod as you hold it. The game has no flat picture of one. */
    static Voxels rod() {
        Voxels.Paint copper = (x, y, z) -> bright(blend(0xFFB85A38, 0xFFF0A080, clamp(0.5f + (y / 2 - x) / 22f)), 0.88f + 0.2f * hash(x / 2, y / 2, z / 2));
        return new Voxels().box(-2, -16, -2, 1, 8, 1, copper).box(-4, 8, -4, 3, 15, 3, copper).done();
    }

    /** The stars draw a dragon, and it wakes. What beats in its chest is the core. */
    static final class Core extends DragonStory {
        private static final float WAKE = 1.6f;
        private static final float GONE = 3.3f;
        private static final float[] LINES = {-3, 0.1f, -2.1f, -0.5f, -1.2f, -0.2f, -1.9f, 1.3f, -0.6f, 0.5f, 0, 0, 0.6f, 0.5f, 1.9f, 1.3f, 1.2f, -0.2f, 0.4f, 0.6f, 0.5f, 1.3f, 0, 1.7f, -0.4f, 1.2f, 0, 0.9f};

        Core(Look look) {
            super(look, 3.9, Leave.BLOW, scales(0xFF2E3E8C), 0xFFFFFFFF, 0xFFA8C8FF, 0xFF4A5CC8, 0xFF2A1E5C);
        }

        @Override
        void act(Stage stage, float t) {
            float awake = smooth(t, WAKE, WAKE + 0.7f) * (1 - smooth(t, GONE - 0.2f, got));
            float roaring = smooth(t, 2.4f, 2.55f) * (1 - smooth(t, 3, 3.2f));
            look(stage, t, 0.18f * sin(t * 0.6), 0.03f, mix(122, 110, smooth(t, 0, got)), 30, 0.012f * roaring + 0.03f * kick(t, got, 5));
            night(stage, t, 0.14f + 0.25f * awake);
            constellation(stage, smooth(t, 0.2f, WAKE), 0, 34, -42, 20, alpha(look.light(), shown * (1 - smooth(t, WAKE, WAKE + 0.5f))), LINES);
            if (awake > 0) {
                dragon(stage, t, 0, 32, -12, 0.14f * sin(t * 0.9), -0.3f, 1.05f, roaring, i -> {
                    // It is made of stars, so you see through it here and there.
                    float there = hash(i, 3, 500);
                    half *= there < awake ? 1 : 0;
                    if (there < 0.16f) {
                        colour = blend(0xFFFFFFFF, look.light(), hash(i, (int) (t * 8), 501));
                        glow = 1;
                    }
                    colour = alpha(colour, shown);
                });
                float beat = kicks(t, 6, 1.9f, 2.4f, 2.9f);
                star(stage, 0, 32, 8, awake * (4 + 3 * beat), blend(look.light(), 0xFFFFFFFF, 0.5f));
                stage.glow(stage.light, 0, 32, 8, 14 + 16 * beat, alpha(look.light(), 0.5f * awake));
                roar(stage, 0, 46, 22, t, 2.4f, 3, 60, look.light());
            }
            if (t > GONE && t < got) {
                // All its stars go into the one.
                pull(stage, 0, 30, 10, t, 150, 64, 0.9f, alpha(look.light(), smooth(t, GONE, GONE + 0.2f)));
                star(stage, 0, mix(32, 30, smooth(t, GONE, got)), 12, 5 + 5 * smooth(t, GONE, got), 0xFFFFFFFF);
            }
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.3, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.7), cue(0.7, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1), cue(1.1, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.3), cue(WAKE, SoundEvents.BEACON_ACTIVATE, 0.9, 1.3), cue(1.9, SoundEvents.WARDEN_HEARTBEAT, 1, 1.1), cue(2.4, SoundEvents.ENDER_DRAGON_GROWL, 0.6, 1.3), cue(2.9, SoundEvents.WARDEN_HEARTBEAT, 1, 1.3), cue(got, SoundEvents.BEACON_POWER_SELECT, 1, 1.5));
        }
    }

    /** A comet writes a sign on a stone. Who can read it gets what is inside. */
    static final class Rune extends Story {
        private static final float[] SIGN = {-6, -13, -6, 13, 6, 5, -6, -2, 7, -13};
        private static final float FROM = 0.5f;
        private static final float DONE = 2.7f;
        private final Voxels stone = new Voxels();

        Rune(Look look) {
            super(look, 3.5, Leave.BLOW);
            for (int x = -13; x <= 13; x++) for (int y = -19; y <= 21; y++) for (int z = -2; z <= 2; z++) {
                // Round above, and chipped at the edge.
                if (y > 12 && Math.hypot(x, y - 10) > 13.5f || Math.abs(x) + 1.2f * hash(y / 3, x < 0 ? 1 : 2, 510) > 13) continue;
                stone.put(x, y, z, bright(blend(0xFF5A5C86, 0xFF3A3A5E, noise(x * 0.2f + 9, y * 0.2f + 9, z + 9)), 0.8f + 0.3f * hash(x, y, z)));
            }
            stone.done();
        }

        /** Where the comet is after this share of the sign. */
        private static float[] at(float share) {
            float way = share * (SIGN.length / 2 - 1);
            int i = Math.min((int) way, SIGN.length / 2 - 2) * 2;
            return new float[] {mix(SIGN[i], SIGN[i + 2], way - i / 2), 24 + mix(SIGN[i + 1], SIGN[i + 3], way - i / 2)};
        }

        @Override
        void act(Stage stage, float t) {
            float up = pop(t, 0, 0.5f);
            float written = clamp((t - FROM) / (DONE - FROM));
            float read = smooth(t, DONE, got);
            look(stage, t, 0.2f * sin(t * 0.6 - 0.4), 0.05f, mix(104, 96, read), 25, 0.004f * (written > 0 && written < 1 ? 1 : 0) + 0.014f * read * (1 - smooth(t, got, got + 0.1f)) + 0.03f * kick(t, got, 5));
            night(stage, t, 0.14f + 0.35f * read);
            float since = t - got;
            if (since < 1.5f) {
                stage.place(0, mix(-22, 24, up), 0, 0, 0, 0, 1);
                show(stage, stone, 0.12f, i -> {
                    colour = alpha(blend(colour, look.light(), 0.5f * read * hash(i, 1, 511)), shown);
                    apart(i, since, 30, 512);
                });
                stage.still();
            }
            if (written > 0 && since < 0) {
                float[] from = at(0);
                for (int i = 1; i <= 60 * written; i++) {
                    float[] to = at(i / 60f);
                    float fresh = kick(t, FROM + (DONE - FROM) * i / 60, 3);
                    int light = alpha(blend(look.light(), 0xFFFFFFFF, Math.max(fresh, read)), 0.9f);
                    stage.line(stage.light, from[0], from[1], 3.2f, to[0], to[1], 3.2f, 1.5f + read, 1.5f + read, light, light);
                    from = to;
                }
                if (written < 1) {
                    float[] pen = at(written);
                    star(stage, pen[0], pen[1], 6, 5 + sin(t * 40), 0xFFFFFFFF);
                    for (int i = 0; i < 40; i++) {
                        float age = hash(i, 1, 513) * 0.5f;
                        if (t - age < FROM) continue;
                        float[] was = at(clamp((t - age - FROM) / (DONE - FROM)));
                        stage.spark(stage.light, was[0] + 14 * age * (hash(i, 2, 513) - 0.5f), was[1] - 30 * age * age * 2, 6 + 8 * age, 1.1f * (1 - 2 * age), t * 5 + i, alpha(look.paint(i), 1 - 2 * age));
                    }
                }
            }
            circle(stage, 0, 27, -8, 34 * quick(t, DONE, DONE + 0.5f), t * 0.8f, alpha(look.light(), 0.8f * read * (1 - smooth(t, got, got + 0.4f))));
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.1, SoundEvents.STONE_PLACE, 1, 0.6), cue(FROM, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.7, 1.5), cue(1.05, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 0.8), cue(1.6, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1), cue(2.15, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.2), cue(DONE, SoundEvents.ENCHANTMENT_TABLE_USE, 1, 1), cue(got, SoundEvents.DEEPSLATE_BREAK, 1, 0.7), cue(got + 0.05, SoundEvents.EVOKER_CAST_SPELL, 0.8, 1.3));
        }
    }

    /** A star does not want to be caught. The crystals are faster. */
    static final class Starlight extends Story {
        private static final int CRYSTALS = 11;
        private static final float SHUT = 2.7f;
        private final Voxels crystal = new Voxels().bar(0, 0, 0, 0, 0, 16, 2.6f, 3.4f, Starlight::ice).bar(0, 0, 16, 0, 0, 30, 3.2f, 0.5f, Starlight::ice).done();

        Starlight(Look look) {
            super(look, 3.8, Leave.PULL);
        }

        private static int ice(int x, int y, int z) {
            return bright(blend(0xFF0E5A66, 0xFF2AC8D0, noise(x * 0.3f + 9, y * 0.3f + 9, z * 0.16f)), 0.75f + 0.5f * hash(x, y, z));
        }

        /** It flies to and fro in less and less room. */
        private static float[] flight(float t) {
            float room = 1 - smooth(t, 1.1f, SHUT + 0.3f);
            return new float[] {(38 * room + 3.5f) * sin(t * 5.1), 30 + (20 * room + 4) * sin(t * 7.3 + 1), (18 * room + 2) * cos(t * 4.3)};
        }

        @Override
        void act(Stage stage, float t) {
            float calm = smooth(t, SHUT + 0.4f, got);
            look(stage, t, mix(-0.5f, 0.3f, smooth(t, 0, got)), 0.1f, mix(118, 102, smooth(t, 1, SHUT)), 27, 0.01f * kicks(t, 8, 2.75f, 2.95f, 3.15f, 3.35f) + 0.03f * kick(t, got, 5));
            night(stage, t, 0.16f);
            float since = t - got;
            if (since < 1.5f) for (int i = 0; i < CRYSTALS; i++) {
                float from = 0.9f + 0.12f * i;
                float up = pop(t, from, from + 0.35f);
                if (up <= 0) continue;
                float lean = smooth(t, 1.6f, SHUT);
                float angle = (float) Math.TAU * i * 0.382f;
                float far = mix(30, 15, lean) + 4 * hash(i, 1, 520);
                float px = cos(angle) * far;
                float pz = sin(angle) * far * 0.9f - 2;
                // Those in front are shorter, so that you can see it between them.
                float size = up * (pz > 4 ? 0.9f : 1.5f);
                int seed = 521 + i;
                aim(stage, px, -2, pz, -px * lean * 0.55f, 26, -pz * lean * 0.55f, size);
                show(stage, crystal, 0.3f, c -> {
                    glow = 0.3f + 0.6f * calm;
                    colour = alpha(blend(colour, 0xFFFFFFFF, 0.5f * kicks(t, 9, 2.75f, 2.95f, 3.15f, 3.35f)), shown);
                    apart(c, since, 20, seed);
                });
                stage.still();
                if (t > from) rubble(stage, px, 0, pz, t - from, 0.8f, 8, 16, 16, 0.8f, k -> look.paint(k), 0.3f, seed);
            }
            if (t < got) {
                for (int i = 24; i >= 0; i--) {
                    float[] was = flight(Math.min(t, SHUT + 1) - i * 0.016f);
                    float[] next = flight(Math.min(t, SHUT + 1) - (i - 1) * 0.016f);
                    float fade = (1 - i / 25f) * (1 - calm);
                    stage.line(stage.light, was[0], was[1], was[2], next[0], next[1], next[2], 1.6f * fade, 1.7f * fade, alpha(look.light(), fade * shown), alpha(look.light(), fade * shown));
                }
                float[] now = flight(Math.min(t, SHUT + 1));
                star(stage, mix(now[0], 0, calm), mix(now[1], 30, calm), mix(now[2], 8, calm), (5 + 2 * sin(t * 30)) * shown, 0xFFFFFFFF);
                if (calm > 0) item(stage, t, 0, 30, 8, 0, 0.1f * sin(t * 40) * (1 - calm), calm, i -> {
                    colour = blend(0xFFFFFFFF, colour, calm);
                    glow = 1;
                });
            }
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.2, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 1, 1.5), cue(0.9, SoundEvents.AMETHYST_CLUSTER_PLACE, 1, 0.7), cue(1.3, SoundEvents.AMETHYST_CLUSTER_PLACE, 1, 0.9), cue(1.7, SoundEvents.AMETHYST_CLUSTER_PLACE, 1, 1.1), cue(2.1, SoundEvents.AMETHYST_CLUSTER_PLACE, 1, 1.3), cue(SHUT, SoundEvents.IRON_TRAPDOOR_CLOSE, 1, 0.7), cue(2.75, SoundEvents.GLASS_HIT, 1, 1.3), cue(2.95, SoundEvents.GLASS_HIT, 1, 1.5), cue(3.15, SoundEvents.GLASS_HIT, 1, 1.7), cue(3.35, SoundEvents.GLASS_HIT, 0.7, 1.9),
                cue(got, SoundEvents.GLASS_BREAK, 1, 0.8), cue(got + 0.05, SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 1));
        }
    }

    /** Planets on their rings. When all of them stand in one line, it opens. */
    static final class Orrery extends Story {
        private static final int[] PLANETS = {0xFFD8A87A, 0xFF6AB0E8, 0xFFE0603A, 0xFFF0D890, 0xFF9A6AE0};
        private static final float LINE = 2.9f;
        private final Voxels ball = new Voxels().ball(0, 0, 0, 4, 4, 4, Voxels.plain(0xFFFFFFFF)).done();

        Orrery(Look look) {
            super(look, 3.7, Leave.PULL);
        }

        @Override
        void act(Stage stage, float t) {
            float line = smooth(t, LINE - 0.2f, LINE + 0.1f);
            float in = slow(t, LINE + 0.25f, got);
            look(stage, t, 0.12f * sin(t * 0.6), mix(0.34f, 0.12f, smooth(t, 0.5f, LINE)), mix(126, 108, smooth(t, 0, LINE)), 30, 0.012f * smooth(t, 2, LINE) * (1 - line) + 0.02f * kick(t, LINE, 6) + 0.03f * kick(t, got, 5));
            night(stage, t, 0.16f + 0.2f * line);
            if (t < got) {
                stage.glow(stage.lightBehind, 0, 30, -4, 30 + 8 * sin(t * 5), alpha(look.light(), 0.6f * shown));
                item(stage, t, 0, 30, 0, t * (1 + 4 * smooth(t, 0.5f, LINE)), 0, 0.7f * pop(t, 0.1f, 0.6f), i -> glow = 0.4f + 0.5f * line);
                for (int i = 0; i < PLANETS.length; i++) {
                    float there = pop(t, 0.3f + 0.15f * i, 0.8f + 0.15f * i) * (1 - in);
                    if (there <= 0) continue;
                    float far = (19 + 9 * i) * there;
                    // So that all arrive on the right at the same moment, after some whole turns.
                    float left = LINE - Math.min(t, LINE);
                    float angle = (5 - i) * left * left * 1.1f + left * 0.5f;
                    stage.place(0, 30, 0, 0, mix(0.45f * (i % 2 == 0 ? 1 : -0.7f), 0.1f, line), mix(0.3f * sin(i * 2.1), 0, line), 1);
                    stage.wave(stage.lightBehind, 0, far, 0.8f, alpha(blend(look.light(), 0xFFFFFFFF, line), 0.75f * shown));
                    float[] at = stage.world(cos(angle) * far, 0, sin(angle) * far);
                    stage.place(at[0], at[1], at[2], t, 0, 0, (0.7f + 0.18f * (i * 2 % 5)) * there);
                    int paint = PLANETS[i];
                    show(stage, ball, 0.2f + 0.5f * line, c -> colour = alpha(bright(paint, 0.7f + 0.5f * noise(x * 0.15f + 9, y * 0.8f + 9, 3)), shown));
                    stage.still();
                }
                if (line > 0) stage.line(stage.light, 62 * (1 - in), 30, 4, 0, 30, 4, 0.5f, 2.2f * line, alpha(0xFFFFFFFF, 0.3f), alpha(look.light(), 0.9f * line));
            }
            stage.flash(alpha(look.light(), 0.25f * kick(t, LINE, 6)));
            roar(stage, 0, 30, 10, t, got, got + 0.3f, 60, look.light());
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.3, SoundEvents.NOTE_BLOCK_CHIME, 0.8, 0.6), cue(0.45, SoundEvents.NOTE_BLOCK_CHIME, 0.8, 0.75), cue(0.6, SoundEvents.NOTE_BLOCK_CHIME, 0.8, 0.9), cue(0.75, SoundEvents.NOTE_BLOCK_CHIME, 0.8, 1.05), cue(0.9, SoundEvents.NOTE_BLOCK_CHIME, 0.8, 1.2), cue(1.1, SoundEvents.BEACON_AMBIENT, 1, 1.2), cue(1.8, SoundEvents.GRINDSTONE_USE, 0.4, 0.6), cue(LINE, SoundEvents.BELL_RESONATE, 1, 1.2), cue(LINE, SoundEvents.BEACON_POWER_SELECT, 0.9, 1), cue(got, SoundEvents.ENDER_CHEST_OPEN, 1, 0.8), cue(got, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.7, 0.8));
        }
    }

    /** The whole sky was only painted. Somebody forgets to hold the rope. */
    static final class Binding extends Story {
        private static final float[] SNAPS = {2, 2.25f, 2.45f, 2.6f, 2.7f};
        private static final float[][] PROPS = {{-44, 48}, {-23, 30}, {24, 32}, {45, 50}, {0, 54}};
        private final Voxels board = new Voxels();
        private final Voxels moon = new Voxels();

        Binding(Look look) {
            super(look, 3.5, Leave.CUT);
            // A star out of cardboard, and a moon.
            for (int x = -8; x <= 8; x++) for (int y = -8; y <= 8; y++) {
                double angle = Math.atan2(x, y);
                if (Math.hypot(x, y) < 5.5 + 3 * Math.cos(5 * angle)) for (int z = 0; z < 2; z++) board.put(x, y, z, z == 1 ? bright(0xFFFFD86A, 0.85f + 0.2f * hash(x, y, z)) : 0xFF8A6A4A);
                if (Math.hypot(x, y) < 8.5 && Math.hypot(x - 4, y - 2) > 7) for (int z = 0; z < 2; z++) moon.put(x, y, z, z == 1 ? bright(0xFFE8F0FF, 0.85f + 0.2f * hash(x, y, z)) : 0xFF8A6A4A);
            }
            board.done();
            moon.done();
        }

        @Override
        void act(Stage stage, float t) {
            float open = smooth(t, 0.35f, 1.3f);
            float down = quick(t, 2.5f, got);
            look(stage, t, 0.06f * sin(t * 0.8), 0.04f, mix(112, 104, smooth(t, 0.4f, 2)), 31, 0.01f * kicks(t, 8, SNAPS[0] + 0.4f, SNAPS[1] + 0.35f, SNAPS[3] + 0.4f) + 0.03f * kick(t, got, 5));
            // The backdrop, with a hill and painted stars.
            for (int gx = -14; gx <= 14; gx++) for (int gy = 0; gy < 14; gy++) {
                boolean hill = gy < 3 + 2 * sin(gx * 0.4) + 1.5 * sin(gx * 0.17 + 2);
                int paint = hill ? 0xFF3A2A6A : hash(gx, gy, 530) < 0.07f ? 0xFFE8E0A0 : blend(0xFF2A2E7A, 0xFF121A44, gy / 14f);
                stage.cube(gx * 5.2f, gy * 5.2f + 2, -36, 2.6f, 0, alpha(bright(paint, 0.85f + 0.2f * hash(gx, gy, 531)), shown), 0.25f, 16);
            }
            ground(stage, 60, 4, 0.1f, far -> colour = z < -34 ? 0 : alpha(bright(0xFF9A6A42, 0.5f + 0.25f * hash(0, 3, Math.round(z))), shown * clamp((60 - far) * 0.1f)));
            for (int i = 0; i < PROPS.length; i++) {
                float since = t - SNAPS[i];
                boolean last = i == PROPS.length - 1;
                float px = PROPS[i][0] + (since < 0 ? 1.5f * sin(t * 1.7 + i) : 0);
                float drop = since < 0 ? 0 : 60 * since * since;
                float py = Math.max(7, PROPS[i][1] - drop);
                float lying = since < 0 ? 0 : smooth(since, 0.3f, 0.7f);
                float gone = 1 - smooth(since, 1.2f, 1.5f);
                if (last ? t < got : gone > 0) {
                    // The moon hangs on yours.
                    stage.place(px, last && lying > 0 ? mix(py, 2, lying) : mix(py, 2, lying), -12, 0, -1.4f * lying, 0.1f * sin(t * 2 + i), last ? 1.3f * gone : gone);
                    show(stage, last ? moon : board, 0.3f, c -> colour = alpha(colour, shown));
                    stage.still();
                }
                float top = since < 0 ? PROPS[i][1] + 8 : PROPS[i][1] + 8 + 130 * since;
                if (top < 90 && !(last && since >= 0)) rope(stage, px, top, -12, px, 92, 0.2f);
                rubble(stage, px, 3, -10, since - 0.5f, 0.8f, 12, 20, 14, 0.8f, k -> 0xFF8A6A4A, 0.2f, 532 + i);
            }
            // The end of the last rope comes down, and rolls up to what you get.
            if (t >= SNAPS[4] && t < got) {
                for (int i = 0; i < 46; i++) {
                    float share = i / 45f;
                    float turn = share * 11 + t * 9;
                    float wide = 9 * share * down;
                    float px = mix(3 * sin(share * 6 + t * 8) * (1 - down), cos(turn) * wide, down);
                    float py = mix(40 + 50 * share, 30 + sin(turn) * wide, down);
                    stage.cube(px, py, mix(-12, 12, down), 0.9f, turn, alpha(bright(0xFFB8703E, i % 2 == 0 ? 1.1f : 0.8f), shown), 0.35f, Stage.ALL);
                }
            }
            // A light from above on whoever gets the applause.
            float spot = smooth(t, 1.3f, 1.5f) * (1 - smooth(t, out, out + 0.4f)) * shown;
            stage.triangle(stage.light, mix(-40, 0, smooth(t, 1.3f, 2.9f)), 96, -4, -22, 0, 6, 22, 0, 6, alpha(0xFFFFF0C8, 0.32f * spot), alpha(0xFFFFF0C8, 0.06f * spot), alpha(0xFFFFF0C8, 0.06f * spot));
            stage.wave(stage.lightBehind, 0.3f, 12, 12, alpha(0xFFFFF0C8, 0.3f * spot));
            // The curtain, which gathers at both sides.
            for (int side = -1; side <= 1; side += 2) for (int fold = 0; fold < 15; fold++) for (int row = 0; row < 15; row++) {
                float px = side * mix(fold * 4.6f + 2, 54 + fold * 1.6f, open);
                float wave = sin(fold * 1.5 + t * 2 * open) * (1.5f + 2 * open);
                float high = row * 5.6f + 2;
                stage.cube(px, high, 20 + wave, 2.9f, 0, alpha(bright(row == 0 ? 0xFFE8B84A : 0xFF7A1E7E, 0.62f + 0.1f * wave + 0.1f * hash(fold, row, 533)), shown), 0.12f, 16 | 3);
            }
            prize(stage, t);
        }

        private void rope(Stage stage, float x0, float y0, float pz, float x1, float y1, float thick) {
            for (float high = y0; high < y1; high += 1.8f) stage.cube(mix(x0, x1, (high - y0) / (y1 - y0)), high, pz, 0.55f, 0.6f, alpha(bright(0xFFB8703E, 0.7f + 0.5f * hash((int) high, 1, 534)), shown), thick, 19);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.3, SoundEvents.WOOL_PLACE, 1, 0.6), cue(0.7, SoundEvents.ARMOR_EQUIP_LEATHER, 1, 0.6), cue(1.3, SoundEvents.LEVER_CLICK, 1, 0.8), cue(SNAPS[0], SoundEvents.LEAD_BREAK, 1, 0.9), cue(SNAPS[1], SoundEvents.LEAD_BREAK, 1, 1), cue(SNAPS[2], SoundEvents.LEAD_BREAK, 1, 1.1), cue(SNAPS[3], SoundEvents.LEAD_BREAK, 1, 1.2), cue(SNAPS[4], SoundEvents.LEAD_BREAK, 1, 1.3),
                cue(SNAPS[0] + 0.5, SoundEvents.WOOD_PLACE, 1, 0.7), cue(SNAPS[1] + 0.5, SoundEvents.WOOD_PLACE, 1, 0.8), cue(SNAPS[2] + 0.5, SoundEvents.WOOD_PLACE, 1, 0.7), cue(got - 0.3, SoundEvents.FISHING_BOBBER_RETRIEVE, 1, 0.8), cue(got, SoundEvents.LEAD_TIED, 1, 0.8));
        }
    }

    /** Two coils fill it up, ring by ring. It was not meant for so much. */
    static final class Capacitor extends Story {
        private static final float[] BOLTS = {1, 1.6f, 2.2f};
        private static final float SKY = 2.9f;
        private final Voxels coil = new Voxels().bar(0, 0, 0, 0, 24, 0, 2, 2, (x, y, z) -> bright(0xFF4A4468, 0.8f + 0.4f * hash(x, y, z)));

        Capacitor(Look look) {
            super(look, 3.5, Leave.FLICKER);
            for (int y = 2; y < 24; y += 2) for (int i = 0; i < 40; i++) coil.put(Math.round(3.4f * cos(i * 0.157)), y, Math.round(3.4f * sin(i * 0.157)), bright(0xFFD87A4A, 0.8f + 0.3f * hash(i, y, 1)));
            coil.ball(0, 27, 0, 5, 4, 5, (x, y, z) -> bright(0xFFE8A07A, 0.8f + 0.3f * hash(x, y, z))).box(-5, -2, -5, 5, 0, 5, (x, y, z) -> bright(0xFF3A3458, 0.8f + 0.3f * hash(x, y, z))).done();
        }

        @Override
        void act(Stage stage, float t) {
            float full = (smooth(t, BOLTS[0], BOLTS[0] + 0.2f) + smooth(t, BOLTS[1], BOLTS[1] + 0.2f) + smooth(t, BOLTS[2], BOLTS[2] + 0.2f)) / 3;
            float over = smooth(t, BOLTS[2] + 0.2f, got) * (1 - smooth(t, got, got + 0.1f));
            look(stage, t, 0.25f * sin(t * 0.5 - 0.3), 0.1f, mix(112, 102, full), 30, 0.015f * kicks(t, 8, BOLTS) + 0.016f * over + 0.03f * kick(t, SKY, 5) + 0.03f * kick(t, got, 5));
            night(stage, t, 0.12f + 0.25f * full);
            float there = pop(t, 0.1f, 0.6f);
            float gone = 1 - slow(t, out, out + 0.5f);
            for (int side = -1; side <= 1; side += 2) {
                stage.place(side * 42, 0, -10, 0, 0, 0, 1.35f * there * gone);
                show(stage, coil, 0.12f, i -> {
                    if (y > 22) glow = 0.2f + 0.8f * clamp(kicks(t, 4, BOLTS) + over);
                    colour = alpha(colour, shown);
                });
                stage.still();
            }
            if (t < got) {
                item(stage, t, 0, 28, 0, 0.3f * sin(t), 0.06f * over * sin(t * 60), 1.15f * there, i -> {
                    colour = blend(colour, blend(look.light(), 0xFFFFFFFF, over), 0.55f * full);
                    glow = 0.3f + 0.7f * full;
                });
                for (int ring = 0; ring < 3; ring++) {
                    float lit = smooth(t, BOLTS[ring], BOLTS[ring] + 0.15f);
                    stage.place(0, 16 + 12 * ring + 1.5f * over * sin(t * 50 + ring), 0, 0, 0.1f * sin(t * 2 + ring), 0, 1);
                    stage.wave(stage.lightBehind, 0, 17 + 2 * over * sin(t * 30 + ring), 1.4f, alpha(blend(0xFF6A6090, look.light(), lit), (0.35f + 0.65f * lit) * shown * there));
                    stage.still();
                }
                for (float at : BOLTS) if (t > at && t < at + 0.35f) for (int side = -1; side <= 1; side += 2) bolt(stage, t, side * 42, 37, -10, 0, 30, 2, 5, 0.5f, look.light(), 540 + side);
                if (t > BOLTS[2] + 0.35f) for (int side = -1; side <= 1; side += 2) bolt(stage, t, side * 42, 37, -10, 0, 30, 2, 7, 0.3f + 0.3f * over, look.paint(side + 1), 544 + side);
                if (t > SKY) bolt(stage, t, 14, 110, -20, 0, 40, 2, 9, 1.1f, look.light(), 548);
                stage.glow(stage.light, 0, 30, 6, 12 + 26 * over, alpha(look.light(), 0.5f * full));
            }
            stage.flash(alpha(0xFFE8E0FF, 0.16f * kicks(t, 9, BOLTS) + 0.5f * kick(t, SKY, 7)));
            for (int i = 0; i < BOLTS.length; i++) burst(stage, 0, 30, 6, t - BOLTS[i], 0.5f, 40, 80, 30, 0.7f, 0xFFFFFFFF, look.light(), 550 + i);
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.2, SoundEvents.COPPER_PLACE, 1, 0.7), cue(0.5, SoundEvents.BEACON_AMBIENT, 0.8, 0.6), cue(BOLTS[0], SoundEvents.FIREWORK_ROCKET_TWINKLE, 1, 0.8), cue(BOLTS[0], SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.8, 0.8), cue(BOLTS[1], SoundEvents.FIREWORK_ROCKET_TWINKLE, 1, 1), cue(BOLTS[1], SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.8, 1), cue(BOLTS[2], SoundEvents.FIREWORK_ROCKET_TWINKLE, 1, 1.2), cue(BOLTS[2], SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.8, 1.2),
                cue(2.5, SoundEvents.WARDEN_SONIC_CHARGE, 0.7, 1.6), cue(SKY, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8, 1.2), cue(SKY, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8, 1), cue(got, SoundEvents.GENERIC_EXPLODE, 0.5, 1.5));
        }
    }

    /** A whole galaxy turns, faster and faster, until there is only a drop of colour left of it. */
    static final class Dye extends Story {
        private static final float FALL = 3;

        Dye(Look look) {
            super(look, 3.8, Leave.BLOW);
        }

        @Override
        void act(Stage stage, float t) {
            float small = slow(t, 1.5f, FALL);
            float drop = slow(t, FALL, got);
            look(stage, t, 0.1f * sin(t * 0.5), 0.1f, mix(124, 104, smooth(t, 0.4f, got)), 32, 0.01f * small * (1 - drop) + 0.03f * kick(t, got, 5));
            night(stage, t, 0.14f);
            if (t < FALL + 0.1f) {
                float turn = t * 1.3f + 9 * small * small;
                stage.place(0, 42, -16, 0, 0.95f, 0.25f, mix(0.2f, 1, quick(t, 0, 0.9f)) * (1 - 0.96f * small));
                stage.glow(stage.lightBehind, 0, 0, 0, 34, alpha(look.light(), 0.7f * shown));
                for (int i = 0; i < 620; i++) {
                    float far = (float) Math.sqrt(hash(i, 1, 560));
                    // Two arms, and the further out the more they are behind.
                    float angle = (i % 2) * (float) Math.PI + far * 4.6f - turn * (1.6f - 0.6f * far) + 0.9f * (hash(i, 2, 560) - 0.5f);
                    float reach = 58 * far;
                    int argb = alpha(blend(0xFFFFFFFF, look.paint(i), clamp(far * 1.8f)), shown);
                    float high = (hash(i, 3, 560) - 0.5f) * 8 * (1 - far);
                    if (i % 3 == 0) stage.cube(cos(angle) * reach, high, sin(angle) * reach, 0.7f + 0.9f * hash(i, 4, 560), angle, argb, 0.9f, Stage.ALL);
                    else stage.spark(stage.light, cos(angle) * reach, high, sin(angle) * reach, 0.5f + 0.9f * hash(i, 4, 560), t + i, argb);
                }
                stage.still();
            }
            if (t > FALL - 0.4f && t < got) {
                // A drop that runs in all the colours.
                float py = mix(42, 30, drop) + 7 * sin(drop * Math.PI);
                float size = 9 * smooth(t, FALL - 0.4f, FALL);
                for (int i = 0; i < 260; i++) {
                    float up = 2 * (i + 0.5f) / 260 - 1;
                    float angle = i * 2.4f + t * 3;
                    float flat = (float) Math.sqrt(1 - up * up) * size * (up > 0 ? 1 - 0.55f * up : 1);
                    x = cos(angle) * flat;
                    y = up * size * (up > 0 ? 1.5f : 1) + 0.6f * sin(t * 14 + angle);
                    z = sin(angle) * flat;
                    colour = 0xFFFFFFFF;
                    flow(t * 2, look.paint());
                    stage.cube(x, py + y, mix(-16, 12, drop) + z, 1.1f, 0, alpha(colour, shown), 0.6f, Stage.ALL);
                }
                stage.glow(stage.lightBehind, 0, py, 0, 30, alpha(look.light(), 0.6f));
            }
            splash(stage, 30, t - got, 561, look.paint());
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.1, SoundEvents.PORTAL_TRIGGER, 0.3, 1.6), cue(0.8, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.8), cue(1.5, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1), cue(2.2, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.3), cue(2.6, SoundEvents.ELYTRA_FLYING, 0.3, 1.8), cue(FALL, SoundEvents.BUBBLE_POP, 1, 0.6), cue(got, SoundEvents.GENERIC_SPLASH, 0.8, 0.9), cue(got + 0.3, SoundEvents.DYE_USE, 1, 1));
        }
    }

    /** Its mother gives it all the stars that she has, and then she trusts you with it. */
    static final class Egg extends DragonStory {
        private static final float FIRE = 1.5f;
        private static final float FULL = 2.9f;

        Egg(Look look) {
            super(look, 3.9, Leave.BLOW, scales(0xFF2E3E8C), 0xFFFFFFFF, 0xFFA8C8FF, 0xFF4A5CC8, 0xFF2A1E5C);
        }

        @Override
        void act(Stage stage, float t) {
            float come = quick(t, 0, 1.1f);
            float leave = slow(t, FULL + 0.1f, got + 0.6f);
            float full = smooth(t, FIRE + 0.3f, FULL);
            float open = smooth(t, FIRE - 0.3f, FIRE) * (1 - smooth(t, FULL - 0.1f, FULL + 0.2f));
            look(stage, t, 0.14f * sin(t * 0.5 - 0.2), 0.08f, 116, 32, 0.008f * open + 0.03f * kick(t, got, 5));
            night(stage, t, 0.14f + 0.2f * full);
            dragon(stage, t, mix(-60, 0, come) + 50 * leave, mix(96, 52, come) + 60 * leave, mix(-60, -38, come), mix(0.9f, 0, come) + 0.9f * leave, 0.28f * (1 - leave) - 0.5f * leave, 1.1f, open, i -> {
                if (hash(i, 3, 570) < 0.1f) {
                    colour = blend(0xFFFFFFFF, look.light(), hash(i, (int) (t * 8), 571));
                    glow = 1;
                }
                colour = alpha(colour, shown);
            });
            breath(stage, 0, 50, -8, 0, 18, 8, t, FIRE, FULL - 0.15f, 15, 0xFFFFFFFF, look.light(), 572);
            if (t < got) {
                float beat = smooth(t, FULL, got);
                item(stage, t, 0, 15 + 15 * smooth(t, FULL + 0.3f, got), 6, 0.3f * sin(t), 0.1f * beat * sin(t * 34), 0.9f, i -> {
                    // The stars stay on its shell.
                    boolean lit = hash(i, 1, 573) < 0.04f + 0.13f * full;
                    colour = lit ? blend(0xFFFFFFFF, look.paint(i), 0.5f + 0.5f * sin(t * 6 + i)) : blend(colour, look.light(), 0.35f * open * full);
                    glow = lit ? 1 : 0.3f + 0.2f * full;
                });
                stage.glow(stage.lightBehind, 0, 18, 0, 20 + 16 * full, alpha(look.light(), 0.6f * full));
                shock(stage, t, FIRE + 0.5f, 0.8f, 60, 9, look.light());
                shock(stage, t, FIRE + 1, 0.8f, 60, 9, look.light());
            }
            prize(stage, t);
        }

        @Override
        public List<Cue> cues() {
            return cues(cue(0.1, SoundEvents.ENDER_DRAGON_FLAP, 1, 0.8), cue(0.7, SoundEvents.ENDER_DRAGON_FLAP, 1, 0.9), cue(FIRE - 0.3, SoundEvents.ENDER_DRAGON_AMBIENT, 0.7, 1.2), cue(FIRE, SoundEvents.ENDER_DRAGON_SHOOT, 0.8, 1.3), cue(FIRE + 0.5, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.8), cue(FIRE + 1, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.1), cue(FULL + 0.1, SoundEvents.ENDER_DRAGON_FLAP, 1, 0.8), cue(FULL + 0.3, SoundEvents.TURTLE_EGG_CRACK, 1, 0.7), cue(got, SoundEvents.BEACON_ACTIVATE, 0.9, 1.4));
        }
    }
}
