package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.clamp;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.mix;
import static dev.eclipse.live.Stage.noise;
import static dev.eclipse.live.Stage.smooth;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvents;

/** Blocks of obsidian fall from the sky and stack up into a golem that wakes, jumps and comes apart again. */
final class ObsidianGolemScene extends Film {
    private static final float AWAKE = 4;
    private static final float SLAM = 5.75f;
    private static final float TITLE = 6.1f;
    private static final float OUT = 9;
    private static final float END = 11.2f;
    private static final float UNIT = 7;
    private static final int EYES = 0xFFD070FF;

    /** Where each block stands, in blocks, with its size: legs, hips, chest, shoulders, arms and head. */
    private static final float[][] BLOCKS = {{-1.05f, 0.5f, 0.2f, 1.1f}, {1.05f, 0.5f, 0.2f, 1.1f}, {-1, 1.5f, 0, 1}, {1, 1.5f, 0, 1}, {-0.5f, 2.4f, 0, 1}, {0.5f, 2.4f, 0, 1},
        {-1.05f, 3.4f, 0, 1.06f}, {0, 3.4f, 0.12f, 1.06f}, {1.05f, 3.4f, 0, 1.06f}, {-1.5f, 4.45f, 0, 1.06f}, {-0.5f, 4.45f, 0.12f, 1.06f}, {0.5f, 4.45f, 0.12f, 1.06f}, {1.5f, 4.45f, 0, 1.06f},
        {-2.6f, 4.75f, 0, 1.2f}, {2.6f, 4.75f, 0, 1.2f}, {-2.8f, 3.65f, 0.1f, 1}, {2.8f, 3.65f, 0.1f, 1}, {-2.85f, 2.6f, 0.2f, 1.25f}, {2.85f, 2.6f, 0.2f, 1.25f}, {0, 5.65f, 0.3f, 1.25f}};
    private static final int HEAD = BLOCKS.length - 1;

    private final Voxels block = new Voxels();
    private final Voxels head = new Voxels();

    ObsidianGolemScene() {
        Voxels.Paint stone = (x, y, z) -> {
            int edges = (Math.abs(x) == 3 ? 1 : 0) + (Math.abs(y) == 3 ? 1 : 0) + (Math.abs(z) == 3 ? 1 : 0);
            float vein = noise(x * 0.42f + 33, y * 0.42f + 33, z * 0.42f + 33);
            return bright(vein > 0.66f ? 0xFF5E3C96 : edges > 1 ? 0xFF3D2C58 : 0xFF1C1429, 0.8f + 0.45f * hash(x, y, z));
        };
        block.box(-3, -3, -3, 3, 3, 3, stone).done();
        head.box(-3, -3, -3, 3, 3, 3, stone);
        for (int side = -1; side <= 1; side += 2) head.box(side * 2, 0, 3, side * 2, 1, 3, (x, y, z) -> EYES).put(side, 0, 3, EYES).box(side * 3, 2, 4, side, 2, 4, stone);
        head.box(-2, -2, 3, 2, -2, 3, (x, y, z) -> x % 2 == 0 ? EYES : 0xFF0A0612).done();
    }

    private static float lands(int i) {
        return 0.75f + i * 0.145f;
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float shake = 0.03f * kick(t, SLAM, 4);
        for (int i = 0; i < BLOCKS.length; i++) shake += 0.0045f * kick(t, lands(i), 14);
        float shown = open(stage, t, mix(0.5f, -0.35f, smooth(t, 0, END)), mix(0.28f, 0.06f, smooth(t, 1, AWAKE)), mix(92, 88, smooth(t, 0, AWAKE)), mix(16, 21, smooth(t, 0, AWAKE)), shake);
        shadow(stage, 44, shown);
        motes(stage, stage.light, t, 70, 0.07f, 0.26f, alpha(0xFF9A50E8, 0.6f * shown));
        float awake = smooth(t, AWAKE, AWAKE + 0.3f) * (1 - smooth(t, OUT, OUT + 0.3f));
        stage.glow(stage.lightBehind, 0, 26, -14, 56, alpha(0xFF6A2AC0, 0.5f * awake));
        stage.rays(0, 28, -14, 72 * smooth(t, SLAM, SLAM + 0.4f) * awake, t * 0.13f, alpha(0xFF9A5AF0, 0.2f));
        stage.wave(stage.lightBehind, 0, 0.1f, 40, alpha(0xFF6A2AC0, 0.3f * awake));

        for (int i = 0; i < BLOCKS.length; i++) {
            block(stage, t, i, awake);
            if (i > 5) continue;
            stage.place(BLOCKS[i][0] * UNIT, 0, 0, 0, 0, 0, 1);
            shock(stage, t, lands(i), 0.5f, 22, 6, 0xFF7A6A90);
            stage.still();
        }
        rubble(stage, 0, 0.5f, 0, t - SLAM, 2.4f, 150, 46, 34, 1.1f, i -> bright(hash(i, 1, 1) < 0.2f ? 0xFF6B3FB0 : 0xFF231933, 0.7f + 0.7f * hash(i, 2, 1)), 0.1f, 5);
        shock(stage, t, SLAM, 0.9f, 100, 15, 0xFFB070FF);
        shock(stage, t, SLAM + 0.12f, 0.9f, 80, 7, 0xFFF0D8FF);
        stage.flash(alpha(0xFFC890FF, 0.35f * kick(t, SLAM, 9)));
        title(stage, label, "OBSIDIAN GOLEM", t, TITLE, OUT + 0.35f, 0xFFEBD4FF, 0xFF6A38C8, Leave.FALL);
    }

    private void block(Stage stage, float t, int i, float awake) {
        float at = lands(i);
        float falling = clamp((at - t) / 0.45f);
        if (falling >= 1) return;
        float[] place = BLOCKS[i];
        float bx = place[0] * UNIT;
        float by = place[1] * UNIT + 85 * falling * falling;
        float bz = place[2] * UNIT;
        float pitch = 0;
        // It pushes the ones below down a little.
        for (int above = i + 1; above < BLOCKS.length; above++) by -= place[1] * 0.25f * kick(t, lands(above), 13) * (t > lands(above) ? 1 : 0);
        by += 0.35f * place[1] * 0.4f * sin(t * 2.2) * awake;
        boolean arm = i >= 13 && i < HEAD;
        if (arm) {
            // Fists on the chest, twice, then up for the jump and down with it.
            float beat = Math.max(0, sin((t - AWAKE - 0.45f) * Math.PI / 0.4)) * smooth(t, AWAKE + 0.4f, AWAKE + 0.45f) * (1 - smooth(t, AWAKE + 1.2f, AWAKE + 1.25f));
            boolean left = place[0] < 0;
            float swing = beat * ((int) ((t - AWAKE - 0.45f) / 0.4f) % 2 == 0 == left ? 1.15f : 0.5f) + 2.7f * smooth(t, SLAM - 0.55f, SLAM - 0.2f) * (1 - slow(t, SLAM - 0.13f, SLAM));
            float down = place[1] - 4.75f;
            by += (cos(swing) - 1) * down * UNIT;
            bz -= sin(swing) * down * UNIT;
            bx -= Math.signum(bx) * beat * -down * 3;
            pitch = -swing;
        }
        float jump = clamp((t - SLAM + 0.5f) / 0.5f);
        if (jump < 1) by += 60 * jump * (1 - jump);
        by -= place[1] * 1.6f * (smooth(t, SLAM - 0.75f, SLAM - 0.55f) * (1 - smooth(t, SLAM - 0.5f, SLAM - 0.4f)) + kick(t, SLAM, 6) * (t > SLAM ? 1 : 0));
        float roll = 0;
        float gone = t - OUT - 0.3f - 0.05f * (BLOCKS.length - i) - 0.1f * hash(i, 1, 1);
        float size = place[3] * 1.01f;
        if (gone > 0) {
            float floor = 3.5f * size;
            float land = (float) Math.sqrt(Math.max(0, by - floor) / 55);
            float flying = Math.min(gone, land);
            by = Math.max(floor, by - 55 * gone * gone) + (gone > land ? 3 * Math.max(0, sin(Math.min(1, (gone - land) * 4) * Math.PI)) : 0);
            bx += flying * (bx * 0.9f + 16 * (hash(i, 2, 1) - 0.5f));
            bz += flying * 26 * (hash(i, 3, 1) - 0.3f);
            roll = flying * 5 * (hash(i, 4, 1) - 0.5f);
            by -= 12 * slow(t, END - 1.1f, END - 0.2f);
        }
        stage.place(bx, by, bz, i == HEAD ? 0.18f * sin(t * 1.1) * awake : 0, pitch, roll, size);
        float flash = kick(t, AWAKE, 4) + 0.6f * kick(t, SLAM, 4);
        show(stage, i == HEAD ? head : block, 0.12f, cube -> {
            int raw = colour;
            if (raw == EYES) {
                glow = 1;
                colour = blend(0xFF120A1C, blend(EYES, 0xFFFFFFFF, clamp(flash) * 0.8f + 0.15f * sin(t * 6)), awake);
            } else if ((raw & 255) > 100) {
                glow = awake;
                colour = blend(raw, 0xFFC080FF, awake * (0.35f + 0.25f * sin(t * 4 - place[1] + cube) + 0.4f * clamp(flash)));
            }
        });
        stage.still();
        if (i == HEAD && awake > 0) stage.glow(stage.light, bx, by, bz + 6, 12, alpha(EYES, (0.25f + 0.5f * clamp(flash)) * awake));
    }

    @Override
    public List<Cue> cues() {
        List<Cue> cues = new ArrayList<>(List.of(cue(AWAKE, SoundEvents.BEACON_ACTIVATE, 1, 0.6), cue(AWAKE + 0.5, SoundEvents.IRON_GOLEM_HURT, 1, 0.6), cue(AWAKE + 0.9, SoundEvents.IRON_GOLEM_HURT, 1, 0.55),
            cue(SLAM - 0.5, SoundEvents.IRON_GOLEM_ATTACK, 1, 0.6), cue(SLAM, SoundEvents.GENERIC_EXPLODE, 1, 0.6), cue(SLAM, SoundEvents.ANVIL_LAND, 0.8, 0.5), cue(OUT, SoundEvents.BEACON_DEACTIVATE, 1, 0.7),
            cue(OUT + 0.6, SoundEvents.STONE_BREAK, 1, 0.5), cue(OUT + 0.9, SoundEvents.STONE_BREAK, 1, 0.6), cue(OUT + 1.2, SoundEvents.STONE_PLACE, 1, 0.5)));
        for (int i = 0; i < BLOCKS.length; i++) cues.add(cue(lands(i), SoundEvents.STONE_PLACE, 1, 0.5 + 0.02 * i));
        return cues;
    }
}
