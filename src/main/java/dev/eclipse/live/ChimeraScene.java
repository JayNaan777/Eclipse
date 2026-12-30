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

/** The drops of the Chimera: a lion with a goat on its back and a serpent for a tail. */
abstract class ChimeraScene extends StarfallScene {
    /** The fire of the lion, the goat and the serpent. */
    static final int[] FIRES = {0xFFFF7A1E, 0xFFBFE4FF, 0xFF6BE04A};
    private static final int EYE = 0xFFFFF27A;
    private static final int FANG = 0xFFF6F2E0;
    private static final Voxels.Paint FUR = (x, y, z) -> bright(0xFFC98A3C, 0.75f + 0.4f * hash(x, y, z));
    private static final Voxels.Paint MANE = (x, y, z) -> bright(blend(0xFF6A3418, 0xFFA8541E, hash(x, 7, z)), 0.75f + 0.45f * hash(x, y, z));
    private static final Voxels.Paint GREY = (x, y, z) -> bright(0xFFD8D4CC, 0.75f + 0.35f * hash(x, y, z));
    private static final Voxels.Paint SCALES = (x, y, z) -> bright((x + z & 3) == 0 ? 0xFF8FC04A : 0xFF3E7A34, 0.75f + 0.4f * hash(x, y, z));

    private final Voxels body = new Voxels();
    private final Voxels leg = new Voxels().box(-2, -13, -2, 2, 0, 2, FUR).box(-3, -14, -2, 3, -12, 4, FUR).done();
    private final Maw lion = lion();
    private final Maw goat = goat();
    private final Maw serpent = maw(SCALES, 0xFFB03A4A, EYE, 0, false);
    private final Voxels link = link(SCALES, 0xFFD8E090, 0xFF2C5A2A);

    /** Where the three mouths were when it was drawn. */
    final float[][] lips = new float[3][];

    private ChimeraScene(String name, double title, double out, double end, int top, int bottom, Leave leave) {
        super(name, title, out, end, top, bottom, leave);
        body.ball(0, 0, 4, 6.5f, 6.5f, 8, FUR).ball(0, -0.5f, -8, 5.6f, 5.8f, 8, FUR).ball(0, 1, 10, 7.6f, 7.6f, 5, MANE).done();
    }

    private static Maw lion() {
        Voxels head = new Voxels();
        // The mane first, and the face in front of it.
        for (int x = -10; x <= 10; x++) for (int y = -10; y <= 10; y++) {
            float far = (float) Math.hypot(x, y) + 1.6f * hash((int) (Math.atan2(y, x) * 7), 3, 3);
            if (far <= 10.5f) head.box(x, y, -4, x, y, far > 7.5f ? -2 : 0, MANE);
        }
        head.box(-5, -4, 0, 5, 5, 5, FUR).box(-3, -4, 6, 3, 0, 8, (x, y, z) -> bright(0xFFE8C890, 0.8f + 0.3f * hash(x, y, z))).box(-1, 0, 9, 1, 1, 9, (x, y, z) -> 0xFF3A1E1A);
        for (int side = -1; side <= 1; side += 2) {
            pair(head, side, 2, 2, 6, 4, 3, 6, (x, y, z) -> EYE).put(side * 2, 2, 6, 0xFF1A1008);
            pair(head, side, 2, 4, 6, 5, 4, 6, MANE).ball(side * 6, 7, 0, 2, 2, 1.4f, FUR);
            head.box(side * 2, -6, 8, side * 2, -5, 8, (x, y, z) -> FANG);
        }
        Voxels jaw = new Voxels().box(-3, -6, -1, 3, -5, 7, (x, y, z) -> y == -5 && Math.abs(x) < 3 ? 0xFFB03A3A : FUR.at(x, y, z)).box(-2, -8, 4, 2, -7, 6, MANE).put(-3, -4, 7, FANG).put(3, -4, 7, FANG);
        return new Maw(head.done(), jaw.done());
    }

    private static Maw goat() {
        Voxels head = new Voxels().box(-3, -2, -3, 3, 5, 3, GREY).box(-2, -3, 4, 2, 1, 9, GREY);
        for (int side = -1; side <= 1; side += 2) {
            pair(head, side, 2, 2, 4, 3, 3, 4, (x, y, z) -> EYE).put(side * 2, 2, 4, 0xFF1A1008);
            pair(head, side, 4, 2, -1, 7, 3, 0, GREY).put(side, 0, 10, 0xFF3A3030);
            head.bar(side * 2, 6, 0, side * 4, 12, -3, 1.3f, 1, (x, y, z) -> bright(0xFF5A4A40, y % 2 == 0 ? 0.8f : 1.1f)).bar(side * 4, 12, -3, side * 6, 12, -9, 1, 0.6f, (x, y, z) -> bright(0xFF5A4A40, z % 2 == 0 ? 0.8f : 1.1f));
        }
        Voxels jaw = new Voxels().box(-2, -5, -1, 2, -4, 7, GREY).box(-1, -9, 4, 1, -6, 5, (x, y, z) -> 0xFFB8B0A4);
        return new Maw(head.done(), jaw.done());
    }

    /** The whole animal, looking along its own Z. The mouths are the lion's, the goat's and the serpent's. */
    void chimera(Stage stage, float t, float px, float py, float pz, float yaw, float size, float walk, float[] mouths, Move move) {
        Move fur = i -> {
            if (colour == EYE) glow = 1;
            move.at(i);
            colour = alpha(colour, shown);
        };
        float cy = py + (15 + 0.5f * Math.abs(sin(walk * 2))) * size;
        stage.place(px, cy, pz, yaw, 0, 0, size);
        show(stage, body, 0.08f, fur);
        for (int i = 0; i < 4; i++) {
            float swing = 0.45f * sin(walk + (i == 0 || i == 3 ? 0 : Math.PI)) * Math.min(1, walk);
            stage.place(px, cy, pz, yaw, 0, 0, size);
            stage.join(i % 2 == 0 ? -4 : 4, -1, i < 2 ? 8 : -11, 0, swing, 0, 1);
            show(stage, leg, 0.08f, fur);
        }
        Maw[] heads = {lion, goat, serpent};
        float[][] at = {{0, 6, 17, 0, 0.05f}, {0, 15 + 0.6f * sin(t * 2.2), 0, 0.12f * sin(t * 1.7), 0}, {0, 0, 0, 0, 0}};
        stage.place(px, cy, pz, yaw, 0, 0, size);
        stage.join(0, 9, -1, 0, 0.35f, 0, 0.9f);
        for (int i = 0; i < 4; i++) {
            float up = i * 2;
            show(stage, link, 0.08f, cube -> {
                float deep = y;
                y = up + z;
                z = deep;
                colour = bright(0xFFD8D4CC, 0.8f + 0.3f * hash(cube, 1, 1));
                faces = Stage.ALL;
                fur.at(cube);
            });
        }
        for (int i = 0; i < 2; i++) {
            stage.place(px, cy, pz, yaw, 0, 0, size);
            stage.join(at[i][0], at[i][1], at[i][2], at[i][3], at[i][4], 0, i == 0 ? 0.95f : 0.85f);
            lips[i] = stage.world(0, -4, 9);
            bite(stage, heads[i], mouths[i], 0.12f, EYE, move);
        }
        stage.place(px, cy, pz, yaw, 0, 0, size);
        float[][] tail = new float[13][];
        for (int i = 0; i < tail.length; i++) {
            float share = i / 12f;
            tail[i] = stage.world(9 * share * sin(t * 1.6) + 11 * share, 2 + 27 * share * (1.5f - 0.6f * share), -15 - 14 * sin(share * Math.PI * 0.8) + 13 * share * share);
        }
        stage.still();
        body(stage, link, 24, 0.75f * size, 0.65f * size, 0.08f, share -> {
            int i = Math.min(11, (int) (share * 12));
            float part = share * 12 - i;
            return new float[] {mix(tail[i][0], tail[i + 1][0], part), mix(tail[i][1], tail[i + 1][1], part), mix(tail[i][2], tail[i + 1][2], part)};
        }, move);
        stage.place(tail[12][0], tail[12][1], tail[12][2], yaw + 0.2f * sin(t * 1.9), 0.15f, 0, 0.85f * size);
        lips[2] = stage.world(0, -1, 10);
        bite(stage, serpent, mouths[2], 0.12f, EYE, move);
    }

    /** Three fires chase each other and become one with three colours. */
    static final class Flame extends ChimeraScene {
        private static final float MEET = 1.15f;

        Flame() {
            super("CHIMERIC FLAME", 0.45, 2.7, 3.6, 0xFFFFF4D0, 0xFFFF6A1E, Leave.BLOW);
        }

        @Override
        void act(Stage stage, float t) {
            look(stage, t, 0, 0.06f, 96, 25, 0.008f * kick(t, MEET, 6));
            float left = 1 - slow(t, 0.1f, MEET);
            float gone = slow(t, out, out + 0.45f);
            float big = pop(t, 0, 0.4f) * (1 - gone);
            for (int i = 0; i < 3; i++) {
                float angle = i * 2.094f + t * 7;
                if (t < MEET) fire(stage, cos(angle) * 34 * left, 24 + 8 * left * sin(angle), 10 + sin(angle) * 14 * left, t, 60, 5 * big, 17 * big, 0xFFFFFFF0, FIRES[i], 120 + i);
            }
            if (t >= MEET) {
                float rise = (1 + 0.35f * kick(t, MEET, 5)) * (1 - gone);
                // Each colour is a ribbon that winds up around the others.
                for (int i = 0; i < 330; i++) {
                    float way = (hash(i, 1, 121) + t * (0.7f + 0.3f * hash(i, 2, 121))) % 1;
                    float body = 13 * (float) Math.pow(sin(Math.PI * Math.min(1, way * 0.92f + 0.12f)), 0.8) * (1 - 0.35f * way);
                    float angle = i % 3 * 2.094f + way * 5 + t * 3 + 1.1f * (hash(i, 3, 121) - 0.5f);
                    float far = body * (0.35f + 0.65f * hash(i, 4, 121)) * rise;
                    stage.cube(cos(angle) * far + 2.5f * way * sin(t * 7), 12 + 44 * way * rise, 12 + sin(angle) * far, 1.6f * (1.15f - way) * rise, t * 3 + i, alpha(blend(0xFFFFFFF0, FIRES[i % 3], clamp(way * 1.5f + 0.25f * hash(i, 5, 121) + 0.15f)), shown), 1, Stage.ALL);
                }
                stage.glow(stage.lightBehind, 0, 30, 0, 44 * rise + 0.01f, alpha(0xFFFF8A3A, 0.5f * shown));
                stage.glow(stage.light, 0, 18, 14, 10 * rise + 0.01f, alpha(0xFFFFFFE0, 0.6f));
            }
            for (int i = 0; i < 3; i++) burst(stage, 0, 28, 12, t - MEET, 1, 50, 120, 6, 0.9f, 0xFFFFFFFF, FIRES[i], 122 + i);
            float since = t - out - 0.3f;
            if (since > 0) star(stage, 0, 30 + 260 * since * since, 14, 7 * clamp(1 - since * 1.8f), 0xFFFFE0B0);
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.05, SoundEvents.FIRECHARGE_USE, 0.6, 0.8), cue(0.4, SoundEvents.FIRECHARGE_USE, 0.6, 1), cue(0.75, SoundEvents.FIRECHARGE_USE, 0.6, 1.2), cue(MEET, SoundEvents.BLAZE_SHOOT, 0.8, 0.7), cue(MEET, SoundEvents.TOTEM_USE, 0.25, 1.6), cue(2.75, SoundEvents.FIRE_EXTINGUISH, 0.7, 1.2));
        }
    }

    /** Three heads breathe on one book, until the animal itself is in it. */
    static final class Book extends ChimeraScene {
        private static final float[] BREATHS = {1.3f, 1.65f, 2};
        private static final float DRAWN = 3;
        private static final float DONE = 3.9f;
        private final Voxels book = Textures.flat(Textures.game("item/enchanted_book"), 2);

        Book() {
            super("CHIMERA I", 4.2, 8, 9.2, 0xFFFFF0F8, 0xFFFF5A9A, Leave.PULL);
        }

        @Override
        void act(Stage stage, float t) {
            look(stage, t, mix(0.35f, -0.1f, smooth(t, 0, DONE)), 0.08f, mix(110, 98, smooth(t, 0, DONE)), 25, 0.008f * smooth(t, BREATHS[0], BREATHS[0] + 0.2f) * (1 - smooth(t, DRAWN, DONE)) + 0.025f * kick(t, DONE, 5));
            sky(stage, t, FIRES[0]);
            floor(stage, 0xFFD6B08A);
            motes(stage, stage.light, t, 50, 0.1f, 0.4f, alpha(FIRES[0], 0.6f * shown));
            stage.glow(stage.lightBehind, 0, 26, -46, 56, alpha(0xFFB83A1A, 0.45f * shown));
            float[] mouths = new float[3];
            for (int i = 0; i < 3; i++) mouths[i] = smooth(t, BREATHS[i] - 0.2f, BREATHS[i]) * (1 - smooth(t, DRAWN + 0.2f, DRAWN + 0.4f));
            float come = quick(t, 0, 1.1f);
            float drawn = smooth(t, DRAWN, DONE);
            float cx = -30 * (1 - smooth(t, DRAWN, DONE));
            float cy = mix(80, 30, quick(t, 0.7f, 1.25f)) + sin(t * 2.4);
            if (t < DONE) chimera(stage, t, 22, 0, mix(-84, -20, come), -0.75f, 1.55f, 9 * come, mouths, i -> {
                float start = 0.7f * hash(i, 1, 130);
                if (drawn <= start || faces == 0) return;
                // Cube by cube into the book.
                float way = Math.min(1, (drawn - start) / 0.3f);
                glow = way;
                colour = blend(colour, FIRES[i % 3], way);
                half *= 1 - way;
                x += 10 * way * sin(i);
                y += 12 * way;
                z += 26 * way * way;
                faces = Stage.ALL;
            });
            for (int i = 0; i < 3 && t < DONE; i++) breath(stage, lips[i][0], lips[i][1], lips[i][2], cx, cy, 12, t, BREATHS[i], DRAWN + 0.2f, 13, 0xFFFFFFF0, FIRES[i], 131 + i);
            if (t > 0.7f && t < DONE) {
                float heat = smooth(t, BREATHS[0] + 0.3f, DONE);
                stage.glow(stage.light, cx, cy, 12, 12 + 16 * heat, alpha(FIRES[(int) (t * 9) % 3], 0.6f * heat));
                stage.place(cx, cy + sin(t * 60) * heat * 0.6f, 14, 0.5f + sway(t) + 0.25f * heat * sin(t * 30), 0, 0, 0.6f + 0.25f * heat);
                show(stage, book, 0.4f, i -> {
                    colour = blend(colour, FIRES[Math.floorMod(book.y[i] + (int) (t * 20), 24) / 8], 0.65f * heat);
                    glow = 0.3f + 0.7f * heat;
                });
                stage.still();
            }
            if (drawn > 0 && t < DONE) pull(stage, 0, 30, 10, t, 120, 44, 0.9f, alpha(FIRES[0], drawn));
            for (int i = 0; i < 3; i++) burst(stage, 0, 30, 14, t - DONE, 1.1f, 70, 130 - 20 * i, 8, 0.9f, 0xFFFFFFFF, FIRES[i], 134 + i);
            stage.flash(alpha(0xFFFFE8D0, 0.45f * kick(t, DONE, 6)));
            shock(stage, t, DONE, 0.9f, 90, 12, FIRES[0]);
            prize(stage, book, t, DONE - 0.02f, 30, 0.95f, sway(t), 0xFFFF7A5A, i -> {
                shimmer(book.x[i] + book.y[i], t);
                int light = FIRES[Math.floorMod(book.x[i] + book.y[i] + (int) (t * 14), 48) / 16];
                if (Math.abs(noise(book.x[i] * 0.2f + 5, book.y[i] * 0.2f + 5 - t, 3) - 0.5f) < 0.05f) {
                    colour = blend(colour, light, 0.75f);
                    glow = 1;
                }
            });
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.1, SoundEvents.RAVAGER_STEP, 1, 0.7), cue(0.45, SoundEvents.RAVAGER_STEP, 1, 0.7), cue(0.8, SoundEvents.RAVAGER_STEP, 1, 0.7), cue(BREATHS[0] - 0.1, SoundEvents.POLAR_BEAR_WARNING, 1, 0.7), cue(BREATHS[0], SoundEvents.BLAZE_SHOOT, 0.8, 0.6),
                cue(BREATHS[1], SoundEvents.GOAT_SCREAMING_AMBIENT, 0.8, 0.8), cue(BREATHS[1], SoundEvents.BLAZE_SHOOT, 0.6, 0.9), cue(BREATHS[2], SoundEvents.SPIDER_AMBIENT, 1, 0.5), cue(BREATHS[2], SoundEvents.BLAZE_SHOOT, 0.6, 1.2), cue(DRAWN, SoundEvents.PORTAL_TRIGGER, 0.4, 1.4),
                cue(DONE, SoundEvents.BOOK_PUT, 1, 0.7), cue(DONE, SoundEvents.TOTEM_USE, 0.6, 1.1), cue(DONE + 0.4, SoundEvents.ENCHANTMENT_TABLE_USE, 1, 0.9), cue(8.1, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.2));
        }
    }

    /** Pegasus flies over the Chimera and loses a feather. */
    static final class Feather extends ChimeraScene {
        private static final float LOSE = 2;
        private static final float LAND = 4.3f;
        private static final Voxels.Paint WHITE = (x, y, z) -> bright(0xFFF8F8FF, 0.86f + 0.16f * hash(x, y, z));
        private final Voxels horse = new Voxels();
        private final Voxels wing = new Voxels();
        private final Voxels hoof = new Voxels().bar(0, 0, 0, 0, -9, 0, 1.3f, 0.9f, WHITE).box(-1, -11, -1, 1, -10, 1, (x, y, z) -> GOLD).done();
        private final Voxels feather = Textures.flat(Textures.game("item/feather"), 2);

        Feather() {
            super("PEGASUS FEATHER", 4.6, 8.3, 9.5, 0xFFFFFFFF, 0xFF8FC4FF, Leave.BLOW);
            horse.ball(0, 0, 0, 4, 4.6f, 9, WHITE).bar(0, 2, 7, 0, 10, 12, 3, 2.2f, WHITE).box(-2, 9, 11, 2, 13, 15, WHITE).box(-1, 8, 16, 1, 11, 19, WHITE);
            for (int side = -1; side <= 1; side += 2) horse.put(side * 2, 14, 11, 0xFFF8F8FF).put(side * 3, 11, 14, 0xFF2A4A8A);
            for (int i = 0; i < 12; i++) horse.box(0, 5 + i, 4 + i / 2, 0, 7 + i, 5 + i / 2, (x, y, z) -> bright(GOLD, 0.9f + 0.2f * hash(x, y, z)));
            horse.bar(0, 2, -9, 0, 1, -15, 1.4f, 1.2f, (x, y, z) -> GOLD).bar(0, 1, -15, 0, -6, -18, 1.2f, 0.6f, (x, y, z) -> GOLD).done();
            for (int x = 0; x <= 24; x++) {
                int back = -4 - Math.round(9 * sin((x + 3) * 0.11));
                for (int z = back; z <= 1; z++) if (z >= -3 || x % 3 != 2) wing.put(x, 0, z, z >= -1 ? 0xFFFFFFFF : bright(blend(0xFFF4F8FF, 0xFFB8D4FF, -z / 13f), 0.92f + 0.1f * hash(x, 1, z)));
            }
            wing.done();
        }

        private void pegasus(Stage stage, float t) {
            float way = (t - 1) / 1.9f;
            if (way <= 0 || way >= 1) return;
            float px = mix(-96, 96, way);
            float py = 50 + 14 * (2 * way - 1) * (2 * way - 1);
            float yaw = 1.4f;
            float pitch = -0.35f * (2 * way - 1);
            float flap = sin(t * 11);
            stage.glow(stage.lightBehind, px, py, -8, 34, alpha(0xFFBFDCFF, 0.7f));
            stage.place(px, py, -4, yaw, pitch, 0, 1.05f);
            show(stage, horse, 0.45f);
            for (int side = -1; side <= 1; side += 2) {
                float turn = side;
                stage.place(px, py, -4, yaw, pitch, 0, 1.05f);
                show(stage, wing, 0.6f, i -> {
                    float out = wing.x[i];
                    float bend = 0.55f + 0.7f * flap - 0.018f * out * flap;
                    x = turn * (2 + out * cos(bend));
                    y = 3 + out * sin(bend);
                    z = 4 + wing.z[i];
                    faces = Stage.ALL;
                });
            }
            for (int i = 0; i < 4; i++) {
                stage.place(px, py, -4, yaw, pitch, 0, 1.05f);
                stage.join(i % 2 == 0 ? -2 : 2, -3, i < 2 ? 6 : -6, 0, 0.8f * sin(t * 12 + i * 1.7), 0, 1);
                show(stage, hoof, 0.4f);
            }
            stage.still();
            for (int i = 0; i < 80; i++) {
                float back = hash(i, 1, 140);
                stage.spark(stage.light, px - 60 * back, py + 14 * (back - 0.3f) * (hash(i, 2, 140) - 0.5f), -6, 1.2f * (1 - back), t * 4 + i, alpha(i % 3 == 0 ? GOLD : 0xFFD8ECFF, 1 - back));
            }
        }

        @Override
        void act(Stage stage, float t) {
            float fall = smooth(t, LOSE, LAND);
            look(stage, t, mix(0.25f, -0.1f, smooth(t, 0, LAND)), 0.05f, mix(120, 100, fall), mix(31, 26, fall), 0.006f * smooth(t, 0.6f, 0.8f) * (1 - smooth(t, 1.3f, 1.5f)));
            sky(stage, t, 0xFFBFDCFF);
            floor(stage, 0xFFD6B08A);
            stage.glow(stage.lightBehind, 0, 70, -50, 70, alpha(0xFF7FB4FF, 0.45f * smooth(t, 0.8f, 2) * shown));
            float roar = smooth(t, 0.5f, 0.7f) * (1 - smooth(t, 1.4f, 1.6f));
            // It sees who comes, and backs away.
            float fear = smooth(t, 1.7f, 2.6f);
            if (t < 5) chimera(stage, t, 0, -4 * smooth(t, 1.5f, 1.9f), mix(-26, -90, slow(t, 1.9f, 4.4f)), 0.25f * sin(t * 0.6), 1.25f, fear * (t - 1.7f) * 7, new float[] {roar, 0.8f * roar, 0.9f * roar}, i -> {
                half *= 1 - smooth(t, 3.6f, 4.4f);
            });
            roar(stage, 0, 26, -2, t, 0.6f, 1.3f, 40, FIRES[0]);
            pegasus(stage, t);
            if (t > LOSE && t < LAND) {
                // It swings from side to side on its way down.
                float swing = (float) Math.cos((t - LOSE) * 3.4) * (1 - fall);
                float cy = mix(48, 30, fall) + 7 * Math.abs(sin((t - LOSE) * 3.4)) * (1 - fall);
                stage.glow(stage.light, 30 * swing * 0.8f, cy, 8, 16, alpha(0xFFD8ECFF, 0.35f));
                stage.place(30 * swing * 0.8f, cy, mix(-4, 14, fall), 0.4f * swing, 0, -0.9f * swing, mix(0.4f, 0.85f, fall));
                show(stage, feather, 0.7f);
                stage.still();
                for (int i = 0; i < 24; i++) {
                    float since = (hash(i, 1, 141) + t * 0.8f) % 1;
                    stage.spark(stage.light, 24 * swing + 14 * (hash(i, 2, 141) - 0.5f), cy + 16 * since, 6, 0.8f * (1 - since), t + i, alpha(0xFFE8F4FF, 1 - since));
                }
            }
            shock(stage, t, LAND, 1, 80, 10, 0xFFBFDCFF);
            stage.flash(alpha(0xFFE8F4FF, 0.3f * kick(t, LAND, 7)));
            prize(stage, feather, t, LAND - 0.3f, 30, 0.95f, sway(t), 0xFFA8D0FF, i -> {
                float gleam = clamp(1 - Math.abs(feather.x[i] + feather.y[i] - (t * 36) % 90 + 40) / 6);
                colour = blend(colour, 0xFFFFFFFF, 0.3f + 0.6f * gleam);
                glow = 0.55f + 0.45f * gleam;
            });
            for (int i = 0; i < 22 && t > LAND; i++) {
                float way = (hash(i, 1, 142) + t * 0.12f) % 1;
                stage.place((hash(i, 2, 142) - 0.5f) * 110 + 6 * sin(t * 1.4 + i), 70 - 74 * way, -30 + 30 * hash(i, 3, 142), t + i, 0.6f * sin(t * 2 + i), i, 0.09f * smooth(t, LAND, LAND + 0.5f) * (1 - smooth(t, out, out + 0.5f)));
                if (i % 2 == 0) show(stage, feather, 0.8f, cube -> {
                    // They are small, so every fourth cube is enough.
                    if (feather.x[cube] % 2 != 0 || feather.y[cube] % 2 != 0) half = 0;
                    else half = 1.1f;
                    faces = 48;
                    colour = blend(colour, 0xFFFFFFFF, 0.4f);
                });
            }
            stage.still();
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.5, SoundEvents.POLAR_BEAR_WARNING, 1, 0.6), cue(0.55, SoundEvents.GOAT_SCREAMING_AMBIENT, 0.7, 0.8), cue(1, SoundEvents.HORSE_ANGRY, 1, 1.1), cue(1.1, SoundEvents.PHANTOM_FLAP, 1, 0.8), cue(1.6, SoundEvents.PHANTOM_FLAP, 1, 0.8), cue(1.75, SoundEvents.POLAR_BEAR_HURT, 0.8, 0.8),
                cue(LOSE + 0.1, SoundEvents.PHANTOM_FLAP, 1, 0.9), cue(LOSE + 0.3, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.4), cue(LOSE + 1.2, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.2), cue(LAND, SoundEvents.TOTEM_USE, 0.4, 1.6), cue(LAND + 0.2, SoundEvents.PLAYER_LEVELUP, 0.8, 1.2), cue(8.4, SoundEvents.PHANTOM_SWOOP, 0.6, 1.4));
        }
    }

    /** Each head spits its own colour, and the three wind around each other. */
    static final class Dye extends ChimeraScene {
        private static final float SPIT = 1;
        private static final float BURST = 3.2f;
        private static final float[][] HEADS = {{-46, 28}, {0, 57}, {46, 28}};
        private static final int[] COLOURS = {0xFFFF7A1E, 0xFFFFD84A, 0xFFBFE4FF, 0xFF6BE04A, 0xFFFF4A3A};
        private final Maw[] maws = {lion(), goat(), maw(SCALES, 0xFFB03A4A, EYE, 0, false)};
        private final Voxels dye = dye();

        Dye() {
            super("CHIMERA DYE", 3.6, 7.6, 8.8, 0xFFFFF6D8, 0xFFFF7A2E, Leave.FALL);
        }

        @Override
        void act(Stage stage, float t) {
            float full = smooth(t, SPIT + 0.3f, BURST);
            look(stage, t, 0, 0, 104, 28, 0.012f * full * (1 - smooth(t, BURST, BURST + 0.1f)) + 0.03f * kick(t, BURST, 5));
            sky(stage, t, FIRES[0]);
            for (int i = 0; i < 3; i++) {
                stage.glow(stage.lightBehind, HEADS[i][0], HEADS[i][1], -24, 38, alpha(FIRES[i], 0.35f * shown));
                float there = pop(t, 0.1f + 0.2f * i, 0.6f + 0.2f * i) * (1 - slow(t, BURST + 0.2f, BURST + 0.7f));
                float open = smooth(t, SPIT - 0.3f, SPIT) * (1 - smooth(t, BURST - 0.1f, BURST + 0.1f));
                float px = HEADS[i][0];
                float py = HEADS[i][1];
                if (there > 0.01f) {
                    stage.place(px, py + sin(t * 2 + i), -6, i == 0 ? 0.75f : i == 2 ? -0.75f : 0, i == 1 ? 0.5f : 0, 0.05f * sin(t * 24) * open, 1.35f * there);
                    bite(stage, maws[i], open, 0.2f, EYE, cube -> {});
                }
                for (int k = 0; k < 70; k++) {
                    float way = (hash(k, i, 150) + t * 1.3f) % 1;
                    float left = t - way / 1.3f;
                    if (left < SPIT || left > BURST - 0.35f) continue;
                    // The nearer to the middle, the tighter they wind.
                    float angle = way * 9 + i * 2.094f + t * 4;
                    float wind = 7 * sin(way * Math.PI);
                    stage.cube(mix(px * 0.8f, 0, way) + cos(angle) * wind, mix(i == 1 ? py - 9 : py, 30, way) + sin(angle) * wind, mix(2, 12, way) + 4 * sin(angle), (0.7f + 0.8f * hash(k, i, 151)) * (1 - 0.3f * way), t * 4 + k, FIRES[i], 0.75f, Stage.ALL);
                }
            }
            if (t < BURST) {
                // A ball of paint that gets too full.
                float size = 13 * full * (1 + 0.05f * sin(t * 34) * full);
                for (int i = 0; i < 260 && size > 0.5f; i++) {
                    float up = 1 - 2 * (i + 0.5f) / 260;
                    float flat = (float) Math.sqrt(1 - up * up);
                    float angle = i * 2.39996f + t * 2.6f;
                    float bump = 1 + 0.16f * (noise(cos(angle) * 2 + 9, up * 2 + 9 + t * 2, sin(angle) * 2 + 9) - 0.5f) * 2;
                    int paint = FIRES[Math.floorMod((int) ((angle - t * 2.6f + up * 5) * 0.48f + t * 2), 3)];
                    stage.cube(cos(angle) * flat * size * bump, 30 + up * size * bump, 12 + sin(angle) * flat * size * bump, size * 0.115f, angle, paint, 0.55f, Stage.ALL);
                }
            }
            splash(stage, 30, t - BURST, 152, FIRES);
            stage.flash(alpha(0xFFFFF0D8, 0.45f * kick(t, BURST, 6)));
            for (int i = 0; i < 3; i++) shock(stage, t, BURST + 0.12f * i, 1, 100, 9, FIRES[i]);
            prize(stage, dye, t, BURST, 30, 1, sway(t), 0xFFFF9A4A, i -> flow(t, COLOURS));
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.15, SoundEvents.POLAR_BEAR_WARNING, 0.8, 0.7), cue(0.35, SoundEvents.GOAT_SCREAMING_AMBIENT, 0.7, 0.9), cue(0.55, SoundEvents.SPIDER_AMBIENT, 1, 0.5), cue(SPIT, SoundEvents.LLAMA_SPIT, 1, 0.6), cue(SPIT + 0.3, SoundEvents.LLAMA_SPIT, 1, 0.8), cue(SPIT + 0.6, SoundEvents.LLAMA_SPIT, 1, 1),
                cue(2, SoundEvents.BREWING_STAND_BREW, 1, 0.8), cue(BURST, SoundEvents.SLIME_BLOCK_BREAK, 1, 0.6), cue(BURST, SoundEvents.GENERIC_SPLASH, 0.8, 0.8), cue(BURST + 0.1, SoundEvents.TOTEM_USE, 0.6, 1.3), cue(BURST + 0.5, SoundEvents.DYE_USE, 1, 0.9), cue(7.7, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.2));
        }
    }
}
