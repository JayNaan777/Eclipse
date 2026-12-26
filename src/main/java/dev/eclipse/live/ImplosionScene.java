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

/** The Disturbed has swallowed a scroll. It pulls the slime king together from inside until he bursts. */
final class ImplosionScene extends Film {
    private static final float LAND = 0.95f;
    private static final float HOP = 1.75f;
    private static final float DOWN = 2.35f;
    private static final float PULL = 2.7f;
    private static final float BOOM = 4.4f;
    private static final float TITLE = 5.3f;
    private static final float OUT = 8.9f;
    private static final float GONE = 9.95f;
    private static final float END = 11;
    private static final float HIGH = 25;
    private static final int INK = 0xFF3A1450;
    private static final int SHINE = 0xFFFF9CF0;
    private static final int SLIME = 0xFF6FCB4A;
    private static final int WIDE = 15;
    private static final int TALL = 27;
    private static final int CHUNKS = 120;

    private final Voxels king = new Voxels();
    private final Voxels crown = new Voxels();
    private final Voxels goo = new Voxels();
    private final Voxels scroll = scroll(0xFFE9D9B0, INK, 0xFF5A3A78,
        "#.....#.....#",
        ".#....#....#.",
        "..#...#...#..",
        "...#.....#...",
        ".....###.....",
        "....#...#....",
        "###.#.#.#.###",
        "....#...#....",
        ".....###.....",
        "...#.....#...",
        "..#...#...#..",
        ".#....#....#.",
        "#.....#.....#");

    ImplosionScene() {
        for (int x = -WIDE; x <= WIDE; x++) for (int y = 0; y <= TALL; y++) for (int z = -WIDE; z <= WIDE; z++) {
            int walls = (Math.abs(x) == WIDE ? 1 : 0) + (Math.abs(z) == WIDE ? 1 : 0) + (y == 0 || y == TALL ? 1 : 0);
            if (walls == 0) continue;
            float spot = noise(x * 0.16f + 20, y * 0.16f + 20, z * 0.16f + 20);
            int skin = bright(blend(0xFF4FA834, 0xFF9BE86A, spot), 0.92f + 0.14f * hash(x, y, z));
            king.put(x, y, z, alpha(skin, walls > 1 ? 0.8f : 0.3f + 0.3f * spot));
            if (z < WIDE || walls > 1) continue;
            // Angry eyes and a mouth.
            int side = Math.abs(x);
            boolean eye = side >= 6 && side <= 11 && y >= 18 && y <= 22 && y <= 16 + side * 0.6f;
            boolean mouth = y == 5 && side <= 7 || y == 6 && side >= 6 && side <= 8;
            if (eye || mouth) king.put(x, y, z, eye && side == 8 && y == 20 ? 0xFFFF4A5A : 0xFF14300F);
        }
        king.done();
        for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) < 8) continue;
            int along = Math.abs(x) >= 8 ? z : x;
            int high = 3 + (Math.floorMod(along + 9, 6) == 3 ? 4 : Math.floorMod(along + 9, 6) == 0 ? 0 : 2);
            for (int y = 0; y <= high; y++) crown.put(x, y, z, y == 1 && Math.floorMod(along + 9, 6) == 3 ? 0xFFE0304A : bright(0xFFF2B830, 0.85f + 0.3f * hash(x, y, z)));
        }
        crown.done();
        // What is left on the scroll: blobs on the paper and on the rods, some hang down.
        for (int blob = 0; blob < 15; blob++) {
            float px = 20 * (hash(blob, 1, 91) - 0.5f);
            float py = blob < 6 ? 13.5f : blob < 9 ? -12 : 20 * (hash(blob, 2, 91) - 0.5f);
            float big = 1.4f + 1.9f * hash(blob, 3, 91);
            Voxels.Paint wet = (x, y, z) -> alpha(bright(blend(0xFF4FA834, 0xFFA8F078, hash(x, y, z)), y > py ? 1.1f : 0.9f), 0.85f);
            goo.ball(px, py, 1.4f, big * 1.2f, big, 1.7f, wet).bar(px, py, 1.6f, px, py - 3 - 6 * hash(blob, 4, 91), 1.6f, 0.9f, 0.55f, wet);
        }
        goo.done();
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float pulling = smooth(t, PULL, BOOM - 0.3f) * (1 - smooth(t, BOOM - 0.02f, BOOM));
        float shown = open(stage, t, mix(0.4f, -0.3f, smooth(t, 0, END)), mix(0.2f, 0.12f, smooth(t, BOOM, TITLE)), 104 - 14 * smooth(t, PULL, BOOM) + 10 * kick(t, BOOM, 3) - 4 * smooth(t, BOOM, TITLE), 22,
            0.018f * kick(t, LAND, 6) + 0.012f * kick(t, DOWN, 6) + 0.005f * pulling + 0.04f * kick(t, BOOM, 4) + 0.01f * kick(t, GONE, 6));
        shadow(stage, 50, shown);
        ground(stage, 50 * quick(t, 0, 0.7f), 2.5f, 0, far -> {
            int gx = Math.round(x * 4);
            int gz = Math.round(z * 4);
            y = 1.2f * noise(gx * 0.03f, 3, gz * 0.03f) - 1;
            int stone = bright(hash(gx, 2, gz) < 0.35f ? 0xFF5E5870 : 0xFF463E58, 0.65f + 0.4f * hash(gx, 3, gz));
            // Slime that stays on the ground, first in a small puddle, later everywhere.
            float wet = noise(gx * 0.045f + 60, 5, gz * 0.045f + 60) + hash(gx, 6, gz) * 0.08f;
            float spread = smooth(t, LAND, LAND + 0.2f) * clamp((17 - far) * 0.2f) * 0.6f + smooth(t, BOOM + far * 0.006f, BOOM + 0.2f + far * 0.008f) * clamp((wet - 0.5f) * 9);
            colour = alpha(blend(stone, bright(SLIME, 0.7f + 0.3f * hash(gx, 4, gz)), Math.min(0.85f, spread) * (1 - smooth(t, OUT + 0.3f, GONE))), shown * clamp((50 - far) * 0.1f));
        });
        motes(stage, stage.light, t, 50, 0.05f, 0.22f, alpha(0xFFB0FF90, 0.5f * shown));
        for (float at : new float[] {LAND, DOWN}) {
            shock(stage, t, at, 0.7f, 60, 10, 0xFFA8F078);
            rubble(stage, 0, 1, 0, t - at, 1.5f, 40, 44, 22, 1, i -> alpha(bright(SLIME, 0.8f + 0.5f * hash(i, 1, 1)), 0.8f), 0.15f, (int) (at * 10));
        }
        float grip = smooth(t, PULL, BOOM);
        stage.glow(stage.lightBehind, 0, HIGH - 4, -16, 50, alpha(blend(0xFF3E8A30, 0xFF9A3AE0, Math.max(grip, smooth(t, BOOM, TITLE))), 0.4f * shown));
        if (t < BOOM) king(stage, t, pulling);
        else after(stage, t);
        stage.flash(alpha(0xFFF0FFE0, 0.9f * kick(t, BOOM, 6)));
        shock(stage, t, BOOM, 1.1f, 130, 22, 0xFFC0FF90);
        shock(stage, t, BOOM + 0.12f, 1.1f, 100, 10, 0xFFE8A0FF);
        roar(stage, 0, HIGH, 0, t, BOOM, BOOM + 0.45f, 100, 0xFFE0FFC0);
        burst(stage, 0, HIGH, 0, t - BOOM, 1.4f, 200, 200, 10, 1, 0xFFFFFFFF, 0xFF58C030, 1);
        burst(stage, 0, HIGH, 0, t - GONE, 0.8f, 70, 60, 4, 0.6f, 0xFFFFFFFF, 0xFFB050E0, 2);
        stage.glow(stage.light, 0, HIGH, 2, 50 * kick(t, GONE, 7) + 0.01f, alpha(0xFFE0B0FF, kick(t, GONE, 7)));
        title(stage, label, "IMPLOSION SCROLL", t, TITLE, OUT + 0.1f, 0xFFFFF0FF, 0xFFB040D8, Leave.PULL);
    }

    /** He falls down, hops once, and is then pulled together around the scroll. */
    private void king(Stage stage, float t, float pulling) {
        float high = t < LAND ? 70 * (1 - slow(t, 0.15f, LAND)) : t > HOP && t < DOWN ? 13 * sin((t - HOP) / (DOWN - HOP) * Math.PI) : 0;
        float squash = 0;
        for (float at : new float[] {LAND, DOWN}) if (t > at) squash += 0.34f * kick(t, at, 4) * cos((t - at) * 15);
        squash += 0.2f * smooth(t, HOP - 0.3f, HOP) * (1 - smooth(t, HOP, HOP + 0.08f)) - (high > 1 ? 0.12f : 0);
        float tight = 1 - 0.62f * slow(t, PULL + 0.3f, BOOM);
        float flat = (1 + 0.45f * squash) * tight;
        float tall = (1 - 0.7f * squash) * tight;
        float size = 1.25f;
        // While he is pulled in, he leaves the ground.
        float up = high + (HIGH - TALL * size / 2) * smooth(t, PULL + 0.4f, BOOM) + TALL * size / 2 * (1 - tight);
        float heart = up + TALL * size * tall * 0.46f;
        float grip = smooth(t, PULL, BOOM);
        // The scroll inside, which pulls more and more.
        stage.glow(stage.lightBehind, 0, heart, 0, 26 + 14 * grip, alpha(0xFFB060FF, 0.35f + 0.5f * grip));
        stage.place(0, heart + sin(t * 2) * (1 - grip), 0, 0.35f * sin(t * 1.4) + grip * grip * 9, 0.1f * sin(t * 1.7), 0.14f * sin(t * 1.2), 0.62f * (1 - 0.3f * grip));
        unroll(stage, scroll, t, 1, 0.4f + 0.6f * grip, INK, SHINE);
        stage.place(0, up, 0, 0.16f * sin(t * 1.1) - 0.1f, 0, 0, size);
        float grey = smooth(t, 0.1f, 0.4f);
        show(stage, king, 0.16f, i -> {
            int kx = king.x[i];
            int ky = king.y[i];
            int kz = king.z[i];
            // Only what points outwards.
            faces = (kx == WIDE ? 1 : 0) | (kx == -WIDE ? 2 : 0) | (ky == TALL ? 4 : 0) | (ky == 0 ? 8 : 0) | (kz == WIDE ? 16 : 0) | (kz == -WIDE ? 32 : 0);
            float jelly = 1 + 0.02f * sin(t * 7 + ky * 0.35);
            // The sides are sucked in most in their middle.
            float middle = 1 - Math.abs(ky - TALL / 2f) / (TALL / 2f);
            float dent = 1 - 0.42f * grip * grip * middle * (0.6f + 0.8f * noise(kx * 0.12f + t * 2, ky * 0.12f, kz * 0.12f));
            x = kx * flat * jelly * dent + pulling * 0.5f * sin(t * 60 + ky);
            z = kz * flat * jelly * dent;
            y = ky * tall;
            half = 0.52f * Math.max(flat * jelly, tall);
            boolean face = colour >>> 24 == 255;
            if (face) glow = colour == 0xFFFF4A5A ? 1 : 0.1f;
            else colour = blend(colour, alpha(0xFF48D020, (colour >>> 24) / 255f + 0.45f), 0.75f * grip);
            colour = alpha(colour, grey);
        });
        stage.place(0, up + (TALL + 1) * size * tall, 0, 0.16f * sin(t * 1.1) - 0.1f, 0, 0.05f * sin(t * 5) * (1 + 3 * pulling), size * (1 - 0.35f * (1 - tight)));
        show(stage, crown, 0.25f, i -> glow = colour == 0xFFE0304A ? 0.8f : 0.2f + 0.5f * clamp(sin(crown.x[i] * 0.5 + t * 4) * 3 - 2));
        stage.still();
        if (grip > 0) pull(stage, 0, heart, 0, t, 130, 62, 0.7f, alpha(blend(0xFFA8F078, 0xFFE0A0FF, 0.5f), grip));
    }

    /** Where a chunk of slime is: thrown out, down on the ground, and pulled in again in the end. */
    private void chunk(int i, float t) {
        float since = t - BOOM;
        float angle = (float) Math.TAU * hash(i, 1, 92);
        float speed = 10 + 46 * hash(i, 2, 92);
        float rise = 34 * hash(i, 3, 92) - 6;
        float big = 1 + 2.1f * hash(i, 4, 92) * hash(i, 5, 92);
        float land = (rise + (float) Math.sqrt(rise * rise + 160 * (HIGH - big))) / 80;
        float fly = Math.min(since, land);
        x = cos(angle) * (6 + speed * fly);
        z = sin(angle) * (6 + speed * fly) * 0.8f;
        y = Math.max(big, HIGH + rise * fly - 40 * fly * fly);
        // It wobbles after it has landed.
        half = big * (1 + (since > land ? 0.3f * kick(since, land, 5) * cos((since - land) * 24) : 0));
        roll = fly * 7 * (hash(i, 6, 92) - 0.5f) * (since > land ? 0 : 1);
        float back = slow(t, OUT + 0.45f * hash(i, 7, 92), GONE - 0.05f);
        float px = x * (1 - back);
        float pz = z * (1 - back);
        x = px * cos(back * 5) - pz * sin(back * 5);
        z = px * sin(back * 5) + pz * cos(back * 5);
        y = mix(y, HIGH, back);
        half *= 1 - 0.9f * back;
    }

    private void after(Stage stage, float t) {
        if (t < GONE) for (int i = 0; i < CHUNKS; i++) {
            chunk(i, t);
            int green = bright(blend(0xFF4FA834, 0xFF9BE86A, hash(i, 8, 92)), 0.9f);
            stage.cube(x, y, z, half * 0.55f, roll, bright(green, 0.75f), 0.1f, Stage.ALL);
            stage.cube(x, y, z, half, roll, alpha(green, 0.55f), 0.2f, Stage.ALL);
        }
        // The crown comes down last and stays beside the scroll.
        float since = t - BOOM;
        float land = 1.72f;
        float fly = Math.min(since, land);
        float back = slow(t, OUT + 0.2f, GONE - 0.05f);
        if (back < 1) {
            stage.place((8 + 13 * fly) * (1 - back), mix(Math.max(0, 40 + 45 * fly - 40 * fly * fly), HIGH, back), 10 * fly * (1 - back), fly * 3, since < land ? fly * 7.3f : 0, since < land ? 0 : 0.2f + 0.3f * kick(since, land, 4) * cos((since - land) * 18), 0.9f * (1 - 0.95f * back));
            show(stage, crown, 0.25f, i -> glow = 0.2f + 0.5f * clamp(sin(crown.x[i] * 0.5 + t * 4) * 3 - 2));
            stage.still();
        }
        float gone = slow(t, OUT, GONE - 0.1f);
        if (gone >= 1) return;
        float near = 1 - gone;
        float there = smooth(t, BOOM + 0.3f, TITLE) * near;
        circle(stage, 0, HIGH, -9, 27 * there + 0.01f, t * 0.4f + gone * 5, alpha(0xFFD070FF, 0.55f * there));
        // It gets smaller and turns faster while it goes.
        float jolt = kick(t, BOOM, 3);
        stage.place(0, HIGH + sin(t * 1.9) * 0.7f * near, 0, 0.3f * sin(t * 0.9) + gone * 7 + jolt * 2, gone * 2, 0.05f * sin(t * 1.3) + gone * 9, mix(0.45f, 1.1f, pop(t, BOOM, BOOM + 0.5f)) * (1 - 0.96f * gone));
        unroll(stage, scroll, t, 1, 1, INK, SHINE);
        float slide = t - BOOM;
        show(stage, goo, 0.25f, i -> {
            // The slime runs down slowly, and slower on the way.
            float run = 1.5f * (float) Math.log(1 + slide) * (0.4f + hash(goo.x[i], 1, 93));
            y -= Math.abs(goo.y[i]) > 10 && goo.y[i] > 0 && goo.y[i] < 13 ? run * 1.6f : run * 0.7f;
            z += 0.5f * sin(goo.y[i] * 0.35 + t * 2.4);
            glow = 0.2f + 0.3f * hash(i, 2, 93);
        });
        stage.still();
        // Now and then a drop falls off.
        for (int i = 0; i < 9 && gone <= 0; i++) {
            float fall = (t * 0.8f + hash(i, 1, 94)) % 1.25f;
            if (t - fall / 0.8f < BOOM + 0.6f) continue;
            float py = HIGH - 14 - 46 * fall * fall;
            if (py > 0.4f) stage.cube(24 * (hash(i, 2, 94) - 0.5f), py, 1.5f, 0.55f, 0, alpha(SLIME, 0.85f), 0.2f, Stage.ALL);
        }
    }

    @Override
    public List<Cue> cues() {
        return List.of(cue(LAND, SoundEvents.SLIME_BLOCK_FALL, 1, 0.5), cue(LAND, SoundEvents.SLIME_SQUISH, 1, 0.5), cue(LAND + 0.05, SoundEvents.GENERIC_BIG_FALL, 0.7, 0.6), cue(HOP, SoundEvents.SLIME_JUMP, 1, 0.5), cue(DOWN, SoundEvents.SLIME_SQUISH, 1, 0.55),
            cue(PULL, SoundEvents.PORTAL_TRIGGER, 0.6, 1.4), cue(PULL + 0.3, SoundEvents.SLIME_HURT, 1, 0.5), cue(PULL + 0.8, SoundEvents.SLIME_HURT, 1, 0.65), cue(PULL + 1.2, SoundEvents.SLIME_HURT, 1, 0.8),
            cue(BOOM, SoundEvents.GENERIC_EXPLODE, 1, 0.6), cue(BOOM, SoundEvents.SLIME_BLOCK_BREAK, 1, 0.5), cue(BOOM + 0.05, SoundEvents.SLIME_DEATH, 1, 0.5), cue(BOOM + 0.7, SoundEvents.SLIME_SQUISH, 0.8, 1), cue(BOOM + 0.85, SoundEvents.SLIME_SQUISH, 0.7, 1.2),
            cue(BOOM + 1.72, SoundEvents.CHAIN_FALL, 0.8, 1.4), cue(TITLE, SoundEvents.EVOKER_CAST_SPELL, 1, 0.9), cue(OUT, SoundEvents.PORTAL_TRIGGER, 0.5, 1.8), cue(GONE, SoundEvents.ENDERMAN_TELEPORT, 1, 1.5));
    }
}
