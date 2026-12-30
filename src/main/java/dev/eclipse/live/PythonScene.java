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

/** The drops of Python of Delphi: the serpent that guards the oracle, until Apollo comes. */
abstract class PythonScene extends StarfallScene {
    private static final int FUME = 0xFFB98CFF;
    private static final int EYE = 0xFFFFF27A;
    private static final int MARBLE = 0xFFE8E2D4;
    /** Diamonds along its back. */
    private static final Voxels.Paint SKIN = (x, y, z) -> bright((Math.abs(x) + Math.abs(z)) % 4 == 0 ? 0xFFE0B83A : 0xFF3F7A3A, 0.75f + 0.4f * hash(x, y, z));

    private final Voxels link = link(SKIN, 0xFFE8D890, 0xFF2C5A2A);
    private final Maw maw = maw(SKIN, 0xFFB03A4A, EYE, 0, false);

    private PythonScene(String name, double title, double out, double end, int top, int bottom, Leave leave) {
        super(name, title, out, end, top, bottom, leave);
    }

    /** The share of it that is gold starts at the head. */
    void python(Stage stage, int parts, float size, float open, float gold, Way way) {
        body(stage, link, parts, 0.35f * size, size, 0.12f, way, i -> gild(gold, along));
        float[] head = way.at(1);
        float[] neck = way.at(0.98f);
        aim(stage, head[0], head[1], head[2], head[0] - neck[0], head[1] - neck[1], head[2] - neck[2], size * 1.35f);
        bite(stage, maw, open, 0.15f, EYE, i -> gild(gold, 1));
    }

    private void gild(float gold, float share) {
        float there = clamp((share - 1 + gold * 1.2f) * 6);
        if (there <= 0) return;
        colour = blend(colour, blend(0xFFB8801A, 0xFFFFE27A, (colour >> 8 & 255) / 255f), there);
        glow = Math.max(glow, there * (0.35f + 0.6f * clamp(1 - Math.abs(share - 1 + gold * 1.2f - 0.16f) * 8)));
    }

    /** Three legs, a bowl and a rim out of gold. */
    static Voxels tripod() {
        Voxels.Paint gold = (x, y, z) -> bright(0xFFE0A830, 0.7f + 0.5f * hash(x, y, z));
        Voxels tripod = new Voxels();
        for (int i = 0; i < 3; i++) tripod.bar(9 * cos(i * 2.094 + 0.5), 0, 9 * sin(i * 2.094 + 0.5), 5 * cos(i * 2.094 + 0.5), 15, 5 * sin(i * 2.094 + 0.5), 1, 0.9f, gold);
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) for (int y = 13; y <= 19; y++) {
            float far = (float) Math.sqrt(x * x + z * z);
            float wall = 4 + (y - 13) * 0.75f;
            if (far <= wall && (far > wall - 1.6f || y < 15)) tripod.put(x, y, z, y == 19 ? 0xFFFFE27A : gold.at(x, y, z));
        }
        return tripod.done();
    }

    static Voxels column() {
        Voxels column = new Voxels().box(-5, 0, -5, 5, 2, 5, Voxels.plain(MARBLE)).box(-5, 44, -5, 5, 47, 5, Voxels.plain(MARBLE));
        for (int y = 3; y < 44; y++) for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            if (x * x + z * z <= 17) column.put(x, y, z, bright(MARBLE, (x + z & 1) == 0 ? 0.72f : 0.95f));
        }
        return column.done();
    }

    void temple(Stage stage, Voxels column, float t) {
        for (int side = -1; side <= 1; side += 2) for (int row = 0; row < 2; row++) {
            float up = quick(t, 0.1f * row, 0.7f + 0.1f * row);
            stage.place(side * (40 - 8 * row), -48 * (1 - up), -18 - 24 * row, 0, 0, 0, 1);
            show(stage, column, 0.05f, i -> colour = alpha(colour, shown));
        }
        stage.still();
    }

    /** Smoke that rises, wide above, and brightens. */
    static void fumes(Stage stage, float t, float cx, float cy, float cz, float high, int argb) {
        for (int i = 0; i < 120; i++) {
            float way = (hash(i, 1, 110) + t * (0.25f + 0.2f * hash(i, 2, 110))) % 1;
            float angle = (float) Math.TAU * hash(i, 3, 110) + way * 4;
            float far = 3 + 14 * way * hash(i, 4, 110);
            stage.spark(stage.lightBehind, cx + cos(angle) * far + 4 * sin(t + way * 5) * way, cy + high * way, cz + sin(angle) * far, 1 + 2.6f * way, t + i, alpha(argb, 0.42f * Math.min(1, 5 * way) * (1 - way)));
        }
    }

    /** Leaf after leaf becomes a wreath. */
    static final class Laurel extends PythonScene {
        private static final int LEAVES = 15;
        private final Voxels leaf = new Voxels().picture(1, Map.of('l', 0xFF5FA83A, 'd', 0xFF3A7A2A, 'g', 0xFFD8C04A),
            "...g...", "..lgd..", "..lgd..", ".llgdd.", ".llgdd.", ".llgdd.", "..lgd..", "..lgd..", "...g...").done();

        Laurel() {
            super("PYTHIAN LAUREL", 0.4, 2.7, 3.6, 0xFFF6FFE0, 0xFF6CB83A, Leave.BLOW);
        }

        @Override
        void act(Stage stage, float t) {
            look(stage, t, 0.3f * sin(t * 1.3), 0.04f, 92, 24, 0);
            float leave = slow(t, out, out + 0.5f);
            stage.glow(stage.lightBehind, 0, 32, -6, 44, alpha(0xFFC8E060, 0.35f * smooth(t, 0.8f, 1.4f) * shown));
            stage.rays(0, 32, -8, 58 * smooth(t, 1, 1.5f) * (1 - leave), t * 0.3f, alpha(0xFFFFE890, 0.28f));
            for (int i = 0; i < LEAVES * 2 * 2; i++) {
                int side = i % 2 == 0 ? -1 : 1;
                int step = i / 4;
                boolean inner = i / 2 % 2 == 0;
                float at = 0.1f + step * 0.075f;
                float in = quick(t, at, at + 0.4f);
                if (in <= 0) continue;
                // From below up both sides, open at the top.
                float angle = side * (0.14f + 2.62f * step / (LEAVES - 1f));
                float far = 19 + (inner ? -2.6f : 2.6f);
                float px = far * sin(angle);
                float py = 32 - far * cos(angle);
                float gust = leave * (40 + 60 * hash(i, 1, 111));
                stage.place(mix(side * 60, px, in) + gust, mix(70 * hash(i, 2, 111), py, in) + 0.5f * gust * sin(i + t * 6), mix(40, 4, in) + (inner ? 1 : 0), 0.5f * side * (inner ? 1 : -1) + 5 * (1 - in) + leave * 5, 0, angle - side * (1.57f + (inner ? -0.5f : 0.5f)), 1.05f * (1 - 0.7f * leave));
                float gleam = clamp(1 - Math.abs(step - (t - 1.5f) * 22) / 2.5f);
                show(stage, leaf, 0.3f, cube -> {
                    colour = alpha(blend(colour, 0xFFFFF8C0, 0.8f * gleam), shown);
                    glow = Math.max(glow, gleam);
                });
            }
            stage.still();
            // Berries where the two sides meet.
            for (int i = 0; i < 3; i++) stage.cube((i - 1) * 3.4f, 13 + (i == 1 ? -1.6f : 0), 7, 1.7f * pop(t, 0.35f, 0.7f) * (1 - leave), 0.4f, alpha(GOLD, shown), 0.6f, Stage.ALL);
            burst(stage, 0, 32, 6, t - 1.35f, 0.8f, 70, 80, 10, 0.7f, 0xFFFFFFFF, 0xFFB8E060, 112);
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.1, SoundEvents.AZALEA_LEAVES_PLACE, 1, 0.9), cue(0.45, SoundEvents.AZALEA_LEAVES_PLACE, 1, 1.1), cue(0.8, SoundEvents.AZALEA_LEAVES_PLACE, 1, 1.3), cue(1.35, SoundEvents.PLAYER_LEVELUP, 0.6, 1.5), cue(2.7, SoundEvents.AZALEA_LEAVES_BREAK, 1, 0.8));
        }
    }

    /** The fumes of the oracle turn into letters, and the letters into a book. */
    static final class Wise extends PythonScene {
        private static final float WRITE = 1;
        private static final float DONE = 3.3f;
        private static final String RUNES = "ORACLEDELPHIPYTHIA";
        private final Voxels tripod = tripod();
        private final Voxels column = column();
        private final Voxels book = Textures.flat(Textures.game("item/enchanted_book"), 2);

        Wise() {
            super("ULTIMATE WISE I", 3.7, 7.6, 8.8, 0xFFF8F0FF, 0xFF9A5CF0, Leave.PULL);
        }

        /** One letter out of light, with its middle at a place. */
        private static void rune(Stage stage, char letter, float px, float py, float pz, float size, int argb) {
            float scale = stage.project(px, py, pz);
            if (scale <= 0) return;
            float cx = stage.x;
            float cy = stage.y;
            PixelText.draw(stage, stage.light, String.valueOf(letter), cx, cy - 3.5f * size * scale, size * scale, (column, row, across) -> argb);
        }

        @Override
        void act(Stage stage, float t) {
            float listen = smooth(t, 0.6f, 1.6f);
            look(stage, t, mix(0.3f, -0.15f, smooth(t, 0, 8)), 0.08f, mix(116, 100, smooth(t, 0, DONE)), 25, 0.015f * kick(t, DONE, 6));
            sky(stage, t, FUME);
            floor(stage, 0xFFC8C0AE);
            temple(stage, column, t);
            stage.glow(stage.lightBehind, 0, 34, -30, 54, alpha(0xFF7A3CE0, 0.4f * shown * listen));
            python(stage, 80, 1.3f, 0.15f + 0.15f * sin(t * 3), 0, share -> {
                float angle = share * 12.5f + 0.25f * t - 1.4f;
                float far = 26 - 10 * share + sin(t * 1.4 + share * 8);
                float neck = smooth(share, 0.78f, 1);
                return new float[] {mix(far * sin(angle), -25 - 3 * sin(t * 1.2), neck), mix(3 + 9 * share, 38 + 2 * sin(t * 1.8) - 5 * smooth(share, 0.92f, 1), neck), mix(-18 + far * cos(angle), -22 + 26 * Math.max(0, share - 0.88f) / 0.12f, neck)};
            });
            stage.place(0, 0, -18, 0.3f, 0, 0, 1);
            show(stage, tripod, 0.12f, i -> colour = alpha(colour, shown));
            stage.still();
            fumes(stage, t, 0, 18, -18, 44, alpha(FUME, shown * (1 - 0.5f * smooth(t, DONE, DONE + 1))));
            stage.glow(stage.light, 0, 19, -17, 9, alpha(0xFFE0B0FF, 0.7f * shown));
            for (int i = 0; i < 54; i++) {
                float at = WRITE + 1.5f * i / 54f;
                float way = clamp((t - at) / 0.9f);
                if (way <= 0 || way >= 1) continue;
                float angle = i * 2.4f + way * 5;
                float far = 26 * sin(way * Math.PI) * (1 - 0.4f * way);
                rune(stage, RUNES.charAt(i % RUNES.length()), cos(angle) * far, mix(20, 32, way) + sin(angle) * far * 0.55f, mix(-16, 12, way), 0.55f, alpha(blend(0xFFFFFFFF, FUME, way), Math.min(1, 6 * way * (1 - way))));
            }
            // The book fills up with what is written.
            float written = smooth(t, WRITE + 0.5f, DONE);
            if (t < DONE && written > 0) {
                stage.place(0, 32, 12, 7 * (1 - written), 0, 0, 0.45f + 0.25f * written);
                show(stage, book, 0.5f, i -> {
                    if (hash(book.x[i], book.y[i], 3) > written) half = 0;
                    glow = 1;
                    colour = blend(colour, 0xFFE8D0FF, 0.7f * (1 - written) + 0.2f);
                    faces = Stage.ALL;
                });
                stage.still();
            }
            stage.flash(alpha(0xFFE8D0FF, 0.4f * kick(t, DONE, 7)));
            shock(stage, t, DONE, 0.9f, 80, 10, FUME);
            prize(stage, book, t, DONE - 0.02f, 30, 0.9f, sway(t), FUME, i -> shimmer(book.x[i] + book.y[i], t));
            for (int i = 0; i < 12 && t > DONE && t < out + 0.2f; i++) {
                float angle = (float) Math.TAU * i / 12 + t * 0.9f;
                float there = smooth(t, DONE + 0.2f, DONE + 0.8f) * (1 - smooth(t, out, out + 0.2f));
                rune(stage, RUNES.charAt(i), cos(angle) * 28, 31 + sin(angle) * 9, 14 + sin(angle) * -12, 0.55f, alpha(0xFFD8B8FF, there * (0.6f + 0.35f * sin(t * 4 + i))));
            }
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.05, SoundEvents.STONE_PLACE, 1, 0.5), cue(0.3, SoundEvents.FIRE_EXTINGUISH, 0.5, 0.5), cue(0.6, SoundEvents.SPIDER_AMBIENT, 0.7, 0.5), cue(WRITE, SoundEvents.ENCHANTMENT_TABLE_USE, 1, 0.7), cue(WRITE + 0.7, SoundEvents.ENCHANTMENT_TABLE_USE, 1, 0.9),
                cue(WRITE + 1.4, SoundEvents.ENCHANTMENT_TABLE_USE, 1, 1.1), cue(2, SoundEvents.BOOK_PAGE_TURN, 1, 0.8), cue(2.6, SoundEvents.BOOK_PAGE_TURN, 1, 1), cue(DONE, SoundEvents.BOOK_PUT, 1, 0.8), cue(DONE, SoundEvents.TOTEM_USE, 0.5, 1.2), cue(7.7, SoundEvents.BOOK_PAGE_TURN, 1, 1.4));
        }
    }

    /** Apollo's arrow hits the serpent, and it turns into gold from its head to its tail. */
    static final class Tribute extends PythonScene {
        private static final float STRIKE = 1.7f;
        private static final float HIT = 2.3f;
        private static final float BREAK = 3.7f;
        private final Voxels column = column();
        private final Voxels gold = Textures.flat(Textures.game("item/raw_gold"), 2);
        private final Voxels arrow = new Voxels().bar(0, 0, -16, 0, 0, 12, 0.6f, 0.6f, (x, y, z) -> 0xFFFFE27A).bar(0, 0, 12, 0, 0, 17, 2.2f, 0.5f, (x, y, z) -> 0xFFFFFFFF).box(-2, 0, -17, 2, 0, -12, (x, y, z) -> 0xFFFFF6D0).box(0, -2, -17, 0, 2, -12, (x, y, z) -> 0xFFFFF6D0).done();

        Tribute() {
            super("DELPHIC TRIBUTE", 4.2, 8, 9.2, 0xFFFFF8D8, 0xFFE8A41E, Leave.FALL);
        }

        @Override
        void act(Stage stage, float t) {
            look(stage, t, mix(-0.3f, 0.2f, smooth(t, 0, 9)), 0.08f, 110, 26, 0.02f * kick(t, HIT, 6) + 0.03f * kick(t, BREAK, 5));
            sky(stage, t, GOLD);
            floor(stage, 0xFFC8C0AE);
            temple(stage, column, t);
            stage.glow(stage.lightBehind, 50, 78, -50, 60, alpha(0xFFFFC040, 0.75f * smooth(t, 1.2f, HIT) * shown));
            stage.rays(50, 78, -50, 90 * smooth(t, 1.2f, HIT), t * 0.1f, alpha(0xFFFFE090, 0.35f));
            float turned = smooth(t, HIT, HIT + 1.1f);
            // It comes up between the columns, stands over you, and is thrown back.
            float still = Math.min(t, HIT + 0.1f);
            float come = quick(still, 0.1f, 1.3f);
            float lunge = smooth(still, STRIKE, HIT);
            float back = kick(t, HIT, 4);
            if (t < BREAK) python(stage, 64, 1.55f, mix(0.2f, 1, lunge), turned, share -> {
                float along = mix(-1.2f, 0, come) + share;
                float up = smooth(along, 0.62f, 0.95f);
                float wave = sin(along * 14 - still * 2.6) * 20 * (1 - up);
                return new float[] {wave + 3 * sin(still * 2) * up, 3 + (34 + 4 * lunge + 6 * back) * up - 6 * smooth(along, 0.93f, 1) * (1 - back), mix(-120, 0, clamp(along)) + 16 * lunge * up - 14 * back * up + 14 * Math.max(0, along - 0.9f) / 0.1f};
            });
            if (t > HIT - 0.45f && t < BREAK) {
                float way = Math.min(1, (t - HIT + 0.45f) / 0.45f);
                aim(stage, mix(64, 9, way), mix(92, 41, way), mix(-20, 14, way), -55, -51, 34, 1.1f);
                show(stage, arrow, 1);
                stage.still();
                if (way < 1) stage.line(stage.light, mix(64, 9, way), mix(92, 41, way), mix(-20, 14, way), 66, 95, -21, 1.5f, 0.1f, 0xFFFFF0B0, alpha(GOLD, 0));
            }
            burst(stage, 3, 38, 14, t - HIT, 0.9f, 110, 110, 10, 0.8f, 0xFFFFFFFF, GOLD, 113);
            stage.flash(alpha(0xFFFFF0B8, 0.4f * kick(t, HIT, 8) + 0.45f * kick(t, BREAK, 6)));
            rubble(stage, 0, 30, 4, t - BREAK, 3.4f, 210, 40, 36, 1.5f, i -> bright(i % 4 == 0 ? 0xFFFFE88A : GOLD, 0.6f + 0.5f * hash(i, 3, 3)), 0.3f, 114);
            shock(stage, t, BREAK, 1, 100, 14, GOLD);
            // Coins, thin and spinning.
            for (int i = 0; i < 46; i++) {
                float way = (hash(i, 1, 115) + (t - BREAK) * (0.35f + 0.25f * hash(i, 2, 115))) % 1;
                float there = smooth(t, BREAK, BREAK + 0.4f) * (1 - smooth(t, out, out + 0.5f));
                if (there <= 0) continue;
                stage.place((hash(i, 3, 115) - 0.5f) * 110, 72 - 74 * way, -34 + 34 * hash(i, 4, 115), t * 5 + i, 0, 0, there);
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (a == 0 || b == 0) stage.cube(a * 1.2f, b * 1.2f, 0, 0.6f, 0, a == 0 && b == 0 ? 0xFFFFF0A0 : GOLD, 0.45f, Stage.ALL);
            }
            stage.still();
            prize(stage, gold, t, BREAK, 29, 0.95f, sway(t), GOLD, i -> {
                float gleam = clamp(1 - Math.abs(gold.x[i] + gold.y[i] - (t * 40) % 110 + 40) / 5);
                colour = blend(colour, 0xFFFFFFFF, 0.8f * gleam);
                glow = Math.max(glow, gleam);
            });
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.1, SoundEvents.STONE_PLACE, 1, 0.5), cue(0.5, SoundEvents.SPIDER_AMBIENT, 1, 0.4), cue(STRIKE, SoundEvents.SPIDER_AMBIENT, 1, 0.6), cue(HIT - 0.45, SoundEvents.CROSSBOW_SHOOT, 1, 0.7), cue(HIT, SoundEvents.TRIDENT_HIT, 1, 0.8), cue(HIT, SoundEvents.TRIDENT_THUNDER, 0.4, 1.6),
                cue(HIT + 0.3, SoundEvents.BEACON_POWER_SELECT, 0.8, 1.1), cue(HIT + 0.9, SoundEvents.ANVIL_LAND, 0.3, 1.6), cue(BREAK, SoundEvents.GLASS_BREAK, 1, 0.6), cue(BREAK, SoundEvents.TOTEM_USE, 0.6, 1.1), cue(BREAK + 0.3, SoundEvents.CHAIN_PLACE, 1, 1.4),
                cue(BREAK + 0.6, SoundEvents.CHAIN_PLACE, 1, 1.6), cue(8.1, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.1));
        }
    }

    /** The eye of the oracle opens in the smoke, looks around, and finds you. */
    static final class Oracle extends PythonScene {
        private static final float OPEN = 0.7f;
        private static final float FOUND = 2.6f;
        private static final float MELT = 3.3f;
        private static final int[] COLOURS = {0xFFFFD84A, 0xFFFF9A2E, 0xFFFFF4B0, 0xFFC88AFF, 0xFFFFC030};
        private final Voxels dye = dye();

        Oracle() {
            super("ORACLE DYE", 4, 8, 9.2, 0xFFFFFBE0, 0xFFF0A020, Leave.PULL);
        }

        @Override
        void act(Stage stage, float t) {
            float found = smooth(t, FOUND, FOUND + 0.3f);
            look(stage, t, 0, 0, mix(104, 92, found), 26, 0.01f * found * (1 - smooth(t, MELT, MELT + 0.3f)) + 0.02f * kick(t, MELT, 6));
            sky(stage, t, FUME);
            for (int side = -1; side <= 1; side++) fumes(stage, t + side * 3, side * 34, -8, -30, 66, alpha(FUME, shown));
            stage.glow(stage.lightBehind, 0, 32, -24, 62, alpha(0xFF7A3CE0, 0.45f * shown));
            float blink = 1 - 0.95f * (smooth(t, 1.62f, 1.7f) - smooth(t, 1.74f, 1.84f));
            float lid = quick(t, OPEN, OPEN + 0.7f) * blink * (1 - slow(t, MELT + 0.35f, MELT + 0.8f));
            float gazeX = along(t, 1.2f, 0, 1.5f, -9, 2, -9, 2.25f, 9, FOUND - 0.1f, 9, FOUND, 0);
            float iris = 10.5f;
            float pupil = 3.2f + 3.6f * found + 0.4f * sin(t * 9);
            float melt = t - MELT;
            for (int gx = -23; gx <= 23; gx++) for (int gy = -11; gy <= 11; gy++) {
                float px = gx * 1.6f;
                float py = gy * 1.6f;
                float edge = 17 * (1 - (px / 37) * (px / 37));
                float high = Math.abs(py) - edge * lid;
                if (high > 1.7f || edge < 0) continue;
                float far = (float) Math.hypot(px - gazeX, py);
                boolean rim = high > 0;
                int argb = rim ? GOLD : far < pupil ? 0xFF140A1E : far < iris ? blend(0xFFFFF2A0, 0xFFE07A14, clamp((far - pupil) / (iris - pupil)) * (0.75f + 0.25f * sin(Math.atan2(py, px - gazeX) * 14))) : far < iris + 1.4f ? 0xFF6A3A9A : blend(0xFFF6EEFF, 0xFFB89ADC, clamp(Math.abs(px) / 38));
                float cx = px;
                float cy = 32 + py;
                float cz = -2 + 7 * (1 - (px / 37) * (px / 37)) + (far < iris ? 1.5f : 0);
                float size = 0.82f;
                float since = melt - 0.35f * far / 40;
                if (since > 0) {
                    // Everything is drawn into the middle, on a spiral.
                    float in = Math.min(1, since / 0.55f);
                    float angle = in * in * 4;
                    float left = 1 - in * in;
                    cx = (px * cos(angle) - py * sin(angle)) * left;
                    cy = 32 + (px * sin(angle) + py * cos(angle)) * left;
                    cz += 10 * in;
                    size *= 1 - slow(in, 0.4f, 1);
                    argb = blend(argb, GOLD, in);
                }
                stage.cube(cx, cy, cz, size, 0, alpha(argb, shown), rim || far < iris && far >= pupil ? 0.9f : 0.3f, Stage.ALL);
            }
            // Its look falls on you.
            float gaze = found * (1 - smooth(t, MELT, MELT + 0.25f));
            stage.rays(0, 32, 8, 80 * gaze, t * 0.5f, alpha(GOLD, 0.6f));
            stage.glow(stage.light, 0, 32, 10, 12 + 26 * gaze, alpha(0xFFFFE890, 0.55f * gaze));
            circle(stage, 0, 32, -14, 46 * quick(t, 0.3f, 1.2f) * (1 - slow(t, out, out + 0.5f)) + 0.1f, t * 0.4f, alpha(GOLD, 0.35f * shown));
            stage.flash(alpha(0xFFFFF0B8, 0.3f * kick(t, FOUND, 7) + 0.4f * kick(t, MELT + 0.7f, 7)));
            prize(stage, dye, t, MELT + 0.6f, 30, 1, sway(t), GOLD, i -> flow(t, COLOURS));
        }

        @Override
        public List<Cue> cues() {
            return List.of(cue(0.05, SoundEvents.FIRE_EXTINGUISH, 0.6, 0.5), cue(0.3, SoundEvents.BEACON_AMBIENT, 1, 0.7), cue(OPEN, SoundEvents.ENDER_CHEST_OPEN, 1, 0.6), cue(1.3, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 0.6, 0.9), cue(2.05, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 0.6, 1.1),
                cue(FOUND, SoundEvents.ELDER_GUARDIAN_CURSE, 0.5, 1.4), cue(MELT, SoundEvents.ENDER_CHEST_CLOSE, 1, 0.6), cue(MELT + 0.6, SoundEvents.TOTEM_USE, 0.6, 1.3), cue(MELT + 0.9, SoundEvents.DYE_USE, 1, 0.8), cue(8.1, SoundEvents.PORTAL_TRAVEL, 0.2, 1.8));
        }
    }
}
