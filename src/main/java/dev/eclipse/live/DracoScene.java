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

/** The drops of Draco, the Starbound Wyrm: a dragon out of the night sky that guards a tree with golden apples. */
abstract class DracoScene extends StarfallScene {
    private static final int BLUE = 0xFF7FB4FF;
    private static final int EYE = 0xFFFFE27A;
    private static final int STAR = 0xFFE4F0FF;
    /** The stars of Draco as they are in the sky, from the tail to the head. */
    static final float[] STARS = {30, 9, 21, 15, 12, 13, 3, 7, -3, -2, -12, -8, -21, -6, -23, 2, -15, 6, -13, 14, -21, 17, -24, 11, -15, 6};
    private static final Voxels.Paint SKIN = (x, y, z) -> hash(x, y, z) < 0.07f ? STAR : bright(blend(0xFF1C2458, 0xFF3C3490, noise(x * 0.3f + 9, y * 0.3f + 9, z * 0.3f + 9)), 0.8f + 0.4f * hash(z, x, y));

    private final Voxels link = link(SKIN, 0xFF6F62C8, GOLD);
    private final Maw maw = maw(SKIN, 0xFF7A2A6A, EYE, GOLD, true);

    private DracoScene(String name, double title, double out, double end, int top, int bottom, Leave leave) {
        super(name, title, out, end, top, bottom, leave);
    }

    /** The wyrm along its way, with its mouth so far open. */
    void wyrm(Stage stage, int parts, float size, float open, Way way) {
        body(stage, link, parts, 0.35f * size, size, 0.16f, way, i -> {
            if (colour == STAR || colour == GOLD) glow = 1;
        });
        float[] head = way.at(1);
        float[] neck = way.at(0.97f);
        if (head[1] < -5) return;
        aim(stage, head[0], head[1], head[2], head[0] - neck[0], head[1] - neck[1], head[2] - neck[2], size * 1.35f);
        bite(stage, maw, open, 0.2f, EYE, i -> {
            if (colour == STAR) glow = 1;
        });
    }

    /** A trunk that parts into branches, with leaves out of light gold and apples. The apples are redder than anything else. */
    static Voxels tree() {
        Voxels tree = new Voxels();
        Voxels.Paint bark = (x, y, z) -> bright(0xFF7A5230, 0.7f + 0.5f * hash(x, y / 3, z));
        tree.bar(0, -1, 0, 1, 16, 0, 3.4f, 2.2f, bark).bar(1, 14, 0, -10, 25, 2, 1.8f, 1, bark).bar(1, 15, 0, 11, 26, -2, 1.8f, 1, bark).bar(1, 15, 0, 1, 30, 1, 1.7f, 1, bark);
        for (int i = 0; i < 5; i++) tree.bar(0, 2, 0, 7 * cos(i * 1.257), -1, 7 * sin(i * 1.257), 1.6f, 0.8f, bark);
        float[][] crowns = {{-11, 27, 2, 8}, {12, 28, -2, 8}, {1, 34, 0, 9}, {-3, 27, -6, 6}, {5, 27, 6, 6}};
        for (float[] crown : crowns) {
            tree.ball(crown[0], crown[1], crown[2], crown[3], crown[3] * 0.72f, crown[3], (x, y, z) -> bright(blend(0xFF3E8A3C, 0xFFD8B83A, noise(x * 0.25f + 9, y * 0.25f, z * 0.25f + 9)), 0.7f + 0.5f * hash(x, y, z)));
        }
        for (float[] crown : crowns) for (int i = 0; i < 4; i++) {
            float angle = i * 1.7f + crown[0];
            tree.ball(crown[0] + 0.8f * crown[3] * cos(angle), crown[1] - 0.35f * crown[3], crown[2] + 0.8f * crown[3] * sin(angle), 1.5f, 1.5f, 1.5f, (x, y, z) -> GOLD);
        }
        return tree.done();
    }

    /** The heart beats in the middle of its constellation. */
    static final class Heart extends DracoScene {
        private static final float[] BEATS = {0.75f, 0.97f, 1.6f, 1.82f, 2.4f};
        private final Voxels heart = new Voxels();

        Heart() {
            super("HEART OF DRACO", 0.35, 2.7, 3.6, 0xFFF0E8FF, 0xFF6C62F0, Leave.FLICKER);
            for (int x = -12; x <= 12; x++) for (int y = -12; y <= 13; y++) for (int z = -6; z <= 6; z++) {
                float px = x / 9.4f;
                float py = y / 9.4f;
                float pz = z / 8f;
                float in = px * px + 2.25f * pz * pz + py * py - 1;
                if (in * in * in - px * px * py * py * py - 0.1125f * pz * pz * py * py * py > 0) continue;
                boolean vein = Math.abs(noise(x * 0.22f + 5, y * 0.22f + 5, z * 0.22f + 5) - 0.5f) < 0.035f;
                heart.put(x, y, z, vein ? GOLD : hash(x, y, z) < 0.05f ? STAR : bright(blend(0xFF5A2CB8, 0xFF2A56D8, (y + 12) / 25f), 0.8f + 0.35f * hash(z, y, x)));
            }
            heart.done();
        }

        @Override
        void act(Stage stage, float t) {
            float beat = kicks(t, 7, BEATS);
            look(stage, t, 0.12f * sin(t), 0.03f, 100, 22, 0.004f * beat);
            constellation(stage, smooth(t, 0.05f, 1.3f) * (1 - smooth(t, out, out + 0.3f)), 0, 34, -20, 1.7f, alpha(BLUE, shown), STARS);
            for (float at : BEATS) {
                float share = (t - at) / 0.6f;
                if (share <= 0 || share >= 1) continue;
                stage.place(0, 32, 0, 0, (float) Math.PI / 2, 0, 1);
                stage.wave(stage.light, 0, 10 + 40 * share, 5, alpha(BLUE, 0.55f * (1 - share)));
                stage.still();
            }
            prize(stage, heart, t, 0.25f, 32, 1.15f * (1 + 0.16f * beat), sway(t), 0xFF6A70FF, i -> {
                if (colour == GOLD || colour == STAR) glow = 1;
                colour = blend(colour, 0xFFB8D0FF, 0.35f * clamp(beat));
            });
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.05, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.8), cue(BEATS[0], SoundEvents.WARDEN_HEARTBEAT, 1, 1.1), cue(BEATS[1], SoundEvents.WARDEN_HEARTBEAT, 1, 1.3), cue(BEATS[2], SoundEvents.WARDEN_HEARTBEAT, 1, 1.1),
                cue(BEATS[3], SoundEvents.WARDEN_HEARTBEAT, 1, 1.3), cue(2.7, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.5));
        }
    }

    /** It sleeps around the tree. An apple falls, and it wakes up too late. */
    static final class Apple extends DracoScene {
        private static final float FALL = 1.5f;
        private static final float WAKE = 2.2f;
        private static final float DROP = 3.6f;
        private final Voxels tree = tree();
        private final Voxels apple = Textures.flat(Textures.game("item/golden_apple"), 2);

        Apple() {
            super("HESPERIAN APPLE", 3.9, 7.6, 8.8, 0xFFFFF6D0, 0xFFE8A020, Leave.FALL);
        }

        @Override
        void act(Stage stage, float t) {
            float awake = smooth(t, WAKE, WAKE + 0.5f);
            float roar = smooth(t, WAKE + 0.3f, WAKE + 0.5f) * (1 - smooth(t, WAKE + 1.1f, WAKE + 1.4f));
            look(stage, t, mix(-0.35f, 0.25f, smooth(t, 0, 8)), 0.12f, mix(112, 100, smooth(t, 0, DROP)), 24, 0.01f * roar + 0.01f * kick(t, DROP, 6));
            sky(stage, t, BLUE);
            floor(stage, 0xFFD6D99C);
            motes(stage, stage.light, t, 50, 0.05f, 0.3f, alpha(GOLD, 0.6f * shown));
            stage.glow(stage.lightBehind, 0, 30, -34, 50, alpha(0xFFE8B030, 0.35f * shown));
            float shake = 0.5f * kick(t, FALL - 0.3f, 3) * sin(t * 40);
            stage.place(0, -30 * (1 - quick(t, 0, 0.6f)), -20, 0.4f, 0, 0, 1.3f);
            show(stage, tree, 0.12f, i -> {
                if (colour == GOLD) glow = 1;
                x += shake * y * 0.03f;
                colour = alpha(colour, shown);
            });
            stage.still();
            wyrm(stage, 72, 1.25f, roar, share -> {
                float angle = share * 13.5f + t * 0.35f + 1.2f;
                float far = 25 - 9 * share + 1.2f * sin(t * 1.6 + share * 9);
                float[] coil = {far * sin(angle), 2.5f + 14 * share * share + 0.4f * sin(t * 2), -20 + far * cos(angle)};
                // Awake it holds its neck away from the tree and looks at you.
                float neck = smooth(share, 0.8f, 1) * awake;
                float side = 26 + 3 * sin(t * 1.3);
                return new float[] {mix(coil[0], side, neck), mix(coil[1], 30 + 2 * sin(t * 2.1) - 3 * smooth(share, 0.93f, 1), neck), mix(coil[2], -16 + 32 * Math.max(0, share - 0.88f) / 0.12f, neck)};
            });
            if (t > FALL && t < DROP) {
                float fall = Math.min(1, (t - FALL) / 0.5f);
                float hop = clamp((t - FALL - 0.5f) / 0.7f);
                float cy = fall < 1 ? mix(26, 3, fall * fall) : 3 + 12 * 4 * hop * (1 - hop);
                float cz = mix(-8, 14, hop);
                float up = slow(t, DROP - 0.6f, DROP);
                stage.glow(stage.light, -4 * (1 - hop), cy + 26 * up, cz, 8 + 10 * up, alpha(GOLD, 0.8f));
                stage.place(-4 * (1 - hop), cy + 26 * up, cz, 0, 0, t * 7, 0.32f);
                show(stage, apple, 0.6f);
                stage.still();
                burst(stage, -4, 1, -8, t - FALL - 0.5f, 0.5f, 30, 40, 20, 0.5f, 0xFFFFF0B0, GOLD, 3);
            }
            roar(stage, 26, 28, 12, t, WAKE + 0.4f, WAKE + 1.1f, 34, BLUE);
            prize(stage, apple, t, DROP, 28, 0.85f, sway(t), GOLD, i -> shimmer(apple.x[i] + apple.y[i], t));
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.1, SoundEvents.AZALEA_LEAVES_PLACE, 1, 0.6), cue(0.5, SoundEvents.ENDER_DRAGON_AMBIENT, 0.4, 0.5), cue(FALL - 0.3, SoundEvents.AZALEA_LEAVES_BREAK, 1, 0.8), cue(FALL + 0.5, SoundEvents.AMETHYST_BLOCK_HIT, 1, 1.4),
                cue(WAKE + 0.3, SoundEvents.ENDER_DRAGON_GROWL, 0.8, 1.2), cue(DROP, SoundEvents.TOTEM_USE, 0.5, 1.4), cue(DROP + 0.3, SoundEvents.PLAYER_LEVELUP, 0.8, 1), cue(7.7, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.3));
        }
    }

    /** It dives out of the sky into the ground. Where it hits, the golden tree grows, and gives you a bough. */
    static final class Bough extends DracoScene {
        private static final float HIT = 2.4f;
        private static final float SNAP = 4;
        private final Voxels tree = tree();
        private final Voxels bough = new Voxels();

        Bough() {
            super("BOUGH OF THE HESPERIDES", 4.3, 8, 9.2, 0xFFFFFBE0, 0xFF8FD04A, Leave.BLOW);
            Voxels.Paint wood = (x, y, z) -> bright(0xFFC08A3A, 0.8f + 0.35f * hash(x, y, z));
            bough.bar(-3, -18, 0, 1, -2, 0, 1.4f, 1.1f, wood).bar(1, -2, 0, 0, 16, 0, 1.1f, 0.6f, wood).bar(1, -4, 0, 8, 6, 1, 0.9f, 0.6f, wood).bar(0, 2, 0, -8, 11, -1, 0.9f, 0.6f, wood);
            int[][] leaves = {{0, 17}, {3, 13}, {-3, 13}, {9, 7}, {6, 9}, {10, 3}, {-9, 12}, {-6, 14}, {-10, 8}, {4, 5}, {-4, 4}, {3, -1}, {-2, -5}};
            for (int[] leaf : leaves) {
                int side = leaf[0] < 0 ? -1 : 1;
                for (int i = 0; i < 5; i++) {
                    int wide = i == 0 || i == 4 ? 0 : 1;
                    for (int w = -wide; w <= wide; w++) bough.put(leaf[0] + side * i, leaf[1] + i / 2 + w, i == 2 ? 1 : 0, w == 0 ? 0xFFFFE88A : bright(blend(0xFF6CC04A, GOLD, i / 5f), 0.9f + 0.2f * hash(i, w, leaf[0])));
                }
            }
            int[][] apples = {{7, 1}, {-7, 7}, {3, 9}};
            for (int[] apple : apples) bough.ball(apple[0], apple[1], 1, 2.1f, 2.1f, 2.1f, (x, y, z) -> x == apple[0] - 1 && y == apple[1] + 1 && z > 1 ? 0xFFFFFFFF : 0xFFFFB81E);
            bough.done();
        }

        /** Where its head is at that time. The body follows the same way. */
        private static float[] flight(float t) {
            float[] fly = {46 * sin(t * 2.3 + 0.4), 38 + 9 * sin(t * 3.4), -26 + 24 * cos(t * 2.3 + 0.4)};
            float down = smooth(t, HIT - 0.75f, HIT);
            return new float[] {mix(fly[0], 0, down), mix(fly[1], 0, down * down * down) - 90 * Math.max(0, t - HIT), mix(fly[2], -16, down)};
        }

        @Override
        void act(Stage stage, float t) {
            look(stage, t, mix(0.3f, -0.2f, smooth(t, 0, 9)), 0.1f, 104, 25, 0.035f * kick(t, HIT, 4) + 0.01f * kick(t, SNAP, 6));
            sky(stage, t, BLUE);
            constellation(stage, smooth(t, HIT + 1, HIT + 2.6f) * shown, 0, 50, -56, 1.9f, alpha(BLUE, 0.8f), STARS);
            floor(stage, 0xFFD6D99C);
            if (t < HIT + 1.1f) wyrm(stage, 32, 1.3f, 0.7f, share -> flight(t - (1 - share) * 1.05f));
            rubble(stage, 0, 1, -16, t - HIT, 2.4f, 130, 44, 40, 1.4f, i -> bright(i % 5 == 0 ? BLUE : 0xFFD6D99C, 0.5f + 0.5f * hash(i, 1, 1)), 0.1f, 4);
            burst(stage, 0, 3, -16, t - HIT, 1.2f, 150, 130, 8, 0.9f, 0xFFFFFFFF, BLUE, 5);
            shock(stage, t, HIT, 0.9f, 90, 12, BLUE);
            float grown = quick(t, HIT + 0.35f, SNAP - 0.2f);
            if (grown > 0) {
                stage.glow(stage.lightBehind, 0, 28 * grown, -30, 50, alpha(GOLD, 0.45f * grown * shown));
                stage.place(0, 0, -20, 0.4f + 1.5f * (1 - grown), 0, 0, 1.2f);
                show(stage, tree, 0.15f, i -> {
                    float there = clamp((grown * 46 - y) * 0.25f);
                    half *= there * (1 - smooth(t + 0.02f * y, SNAP, SNAP + 0.9f));
                    if (there < 1) faces = Stage.ALL;
                    glow = colour == GOLD ? 1 : Math.max(glow, 1 - there);
                    colour = alpha(blend(0xFFFFF3B0, colour, there), shown);
                });
                stage.still();
            }
            for (int i = 0; i < 40; i++) {
                float way = (hash(i, 1, 60) + t * 0.16f) % 1;
                float cx = (hash(i, 2, 60) - 0.5f) * 80 + 6 * sin(t * 2 + i);
                stage.cube(cx, 44 * (1 - way), -26 + 34 * hash(i, 3, 60), 0.55f, t * 3 + i, alpha(i % 2 == 0 ? GOLD : 0xFF8FD04A, Math.min(1, 5 * way * (1 - way)) * smooth(t, SNAP - 0.8f, SNAP) * shown), 0.6f, Stage.ALL);
            }
            stage.flash(alpha(0xFFFFF4C8, 0.4f * kick(t, HIT, 7) + 0.3f * kick(t, SNAP, 8)));
            prize(stage, bough, t, SNAP, 28, 1.05f, sway(t), 0xFFE8C83A, i -> {
                float gleam = clamp(1 - Math.abs(bough.y[i] - (t * 26) % 80 + 30) / 5);
                colour = blend(colour, 0xFFFFFFFF, 0.6f * gleam);
                glow = Math.max(glow, gleam);
            });
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.1, SoundEvents.ENDER_DRAGON_FLAP, 1, 0.7), cue(0.8, SoundEvents.ENDER_DRAGON_GROWL, 0.6, 1.3), cue(HIT - 0.7, SoundEvents.TRIDENT_RIPTIDE_3, 0.8, 0.6), cue(HIT, SoundEvents.GENERIC_EXPLODE, 0.9, 0.7), cue(HIT + 0.4, SoundEvents.ROOTED_DIRT_BREAK, 1, 0.6),
                cue(HIT + 0.8, SoundEvents.AZALEA_LEAVES_PLACE, 1, 0.7), cue(HIT + 1.2, SoundEvents.AZALEA_LEAVES_PLACE, 1, 0.9), cue(SNAP, SoundEvents.WOOD_BREAK, 1, 0.8), cue(SNAP + 0.1, SoundEvents.TOTEM_USE, 0.6, 1.3), cue(SNAP + 0.4, SoundEvents.BEACON_ACTIVATE, 0.8, 1.5),
                cue(8.1, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.2));
        }
    }
}
