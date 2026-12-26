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

/** Crying obsidian drips a pool that starts to burn, Bal climbs out of it, and new tears turn it to stone. */
final class BalScene extends Film {
    private static final float BURN = 2.3f;
    private static final float RISE = 3.2f;
    private static final float ROAR = 4.8f;
    private static final float TITLE = 5.7f;
    private static final float OUT = 8.6f;
    private static final float BREAK = 10;
    private static final float END = 11.4f;
    private static final int TEAR = 0xFFB45CFF;

    private final Voxels block = new Voxels();
    private final Voxels bal = new Voxels();

    BalScene() {
        block.box(-7, -7, -7, 7, 7, 7, (x, y, z) -> {
            float vein = Math.abs(noise(x * 0.24f + 12, y * 0.24f + 12, z * 0.24f + 12) - 0.5f);
            return vein < 0.05f ? 0xFFC070FF : bright(vein < 0.09f ? 0xFF4A1C80 : 0xFF1B0F2C, 0.85f + 0.35f * hash(x, y, z));
        }).done();
        Voxels.Paint skin = (x, y, z) -> {
            float crack = Math.abs(noise(x * 0.17f + 70, y * 0.17f + 70, z * 0.17f + 70) - 0.5f);
            return crack < 0.045f ? 0xFFFF9A24 : bright(crack < 0.085f ? 0xFF8A2408 : 0xFF33191A, 0.82f + 0.36f * hash(x, y, z));
        };
        Voxels.Paint horn = (x, y, z) -> bright(blend(0xFF4A3A34, 0xFFE8D8B8, clamp((y - 34) / 16f)), 0.88f + 0.24f * hash(x, y, z));
        // Chest, shoulders and the arms with their claws.
        bal.ball(0, 9, 0, 13, 13, 8, skin).ball(0, 0, 0, 10, 9, 7, skin);
        for (int side = -1; side <= 1; side += 2) {
            bal.ball(side * 14, 17, 0, 6.5f, 6, 6, skin).bar(side * 17, 15, 0, side * 24, 5, 4, 4, 3.4f, skin).bar(side * 24, 5, 4, side * 23, 15, 11, 3.4f, 3.8f, skin);
            for (int claw = -1; claw <= 1; claw++) bal.bar(side * 23 + claw * 2.6f, 18, 12, side * 21 + claw * 3.4f, 24, 14, 1.2f, 0.5f, horn);
            for (int spike = 0; spike < 3; spike++) bal.bar(side * (11 + spike * 3.5f), 21, -1, side * (12 + spike * 5), 27 - spike * 1.5f, -4, 1.4f, 0.5f, horn);
        }
        // The head: heavy brow, burning eyes, an open mouth with fire in it, and long horns.
        bal.ball(0, 27, 3, 7.6f, 7.4f, 7, skin).ball(0, 21.5f, 5, 5.6f, 3.6f, 6, skin);
        bal.ball(0, 22.6f, 10, 4.4f, 2.4f, 2.6f, (x, y, z) -> 0xFFFFC23A);
        for (int tooth = -3; tooth <= 3; tooth += 2) bal.box(tooth, 24, 11, tooth, 25, 11, (x, y, z) -> 0xFFF2E6C8).box(tooth, 20, 11, tooth, 21, 11, (x, y, z) -> 0xFFF2E6C8);
        for (int side = -1; side <= 1; side += 2) {
            for (int x = 2; x <= 5; x++) {
                bal.box(side * x, 28, 8, side * x, x > 3 ? 29 : 28, 10, (a, b, c) -> 0xFFFFF08A);
                bal.box(side * x, x > 3 ? 30 : 29, 8, side * x, x > 3 ? 31 : 30, 11, Voxels.plain(0xFF1E0E10));
            }
            bal.bar(side * 6, 32, 2, side * 13, 36, 1, 2.8f, 2.4f, horn).bar(side * 13, 36, 1, side * 16, 43, 3, 2.4f, 1.5f, horn).bar(side * 16, 43, 3, side * 13, 50, 6, 1.5f, 0.5f, horn);
        }
        bal.done();
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float rumble = smooth(t, RISE, RISE + 0.2f) * (1 - smooth(t, RISE + 1.3f, RISE + 1.6f));
        float roaring = smooth(t, ROAR, ROAR + 0.1f) * (1 - smooth(t, ROAR + 1, ROAR + 1.3f));
        float burning = smooth(t, BURN, BURN + 0.7f) * (1 - smooth(t, OUT + 0.3f, OUT + 1.3f));
        float up = smooth(t, RISE, ROAR);
        float shown = open(stage, t, mix(-0.35f, 0.25f, smooth(t, 0, END)), mix(0.26f, 0.05f, up), mix(90, 108, up), mix(17, 25, up), 0.004f * rumble + 0.01f * roaring + 0.012f * kick(t, RISE, 6) + 0.014f * kick(t, BREAK, 6));
        shadow(stage, 46, shown);
        pool(stage, t, burning, shown);
        motes(stage, stage.light, t, 80, 0.14f, 0.3f, alpha(blend(TEAR, 0xFFFF7A20, burning), 0.7f * shown));
        stage.glow(stage.lightBehind, 0, 20, -14, 62, alpha(0xFFE04508, 0.55f * burning * up));
        tears(stage, t);
        block(stage, t);
        bal(stage, t, roaring, burning);
        burst(stage, 0, 2, 0, t - RISE, 1.4f, 190, 130, 22, 0.9f, 0xFFFFE08A, 0xFFD02A06, 3);
        if (roaring > 0) {
            roar(stage, 0, 26, 12, t, ROAR, ROAR + 1, 60, 0xFFFF9A3A);
            for (int i = 0; i < 10; i++) {
                float angle = (float) Math.TAU * i / 10 + 0.3f;
                float tall = roaring * (26 + 16 * hash(i, (int) (t * 16), 3));
                stage.line(stage.light, cos(angle) * 33, 0, sin(angle) * 26, cos(angle) * 34, tall, sin(angle) * 27, 5, 0.5f, alpha(0xFFFF8A20, 0.7f), alpha(0xFFE02A06, 0));
            }
            stage.flash(alpha(0xFFFF8A30, 0.12f * roaring));
        }
        title(stage, label, "BAL", t, TITLE, BREAK, 0xFFFFF0A8, 0xFFE8380C, Leave.FALL);
    }

    private void pool(Stage stage, float t, float burning, float shown) {
        float reach = 5 * smooth(t, 0.7f, 1.4f) + 11 * smooth(t, 1.2f, BURN) + 24 * smooth(t, BURN, RISE + 0.4f) - 40 * smooth(t, BREAK, BREAK + 0.9f);
        if (reach <= 0) return;
        ground(stage, Math.min(40, reach + 2), 2, 0.9f, far -> {
            float wave = noise(x * 0.1f + 30, t * 0.7f, z * 0.1f + 30);
            float edge = clamp((reach - far - 5 * noise(x * 0.14f + 9, 4, z * 0.14f + 9)) * 0.6f);
            y = (wave - 0.6f) * 2.4f;
            int cold = blend(0xFF2A1048, TEAR, clamp(wave * 1.6f - 0.4f));
            int hot = blend(0xFF9E1E04, 0xFFFFC040, clamp(wave * 2.2f - 0.65f));
            colour = alpha(blend(blend(0xFF160C22, cold, 1 - smooth(t, OUT + 0.3f, OUT + 1.3f) * 0.8f), hot, burning), edge * shown);
        });
        stage.wave(stage.lightBehind, 0, 0.1f, reach + 14, alpha(blend(0xFF7A2AD0, 0xFFFF5A10, burning), 0.3f * shown));
    }

    /** From the block into the pool, and at the end from the sky. */
    private static void tears(Stage stage, float t) {
        for (int i = 0; i < 90; i++) {
            boolean rain = i >= 26;
            float at = rain ? OUT - 0.5f + 1.7f * hash(i, 1, 5) : 0.35f + 2 * hash(i, 1, 5);
            float since = t - at;
            float px = (hash(i, 2, 5) - 0.5f) * (rain ? 62 : 12);
            float pz = (hash(i, 3, 5) - 0.5f) * (rain ? 40 : 12);
            float from = rain ? 72 : 24;
            float wy = from - 46 * since * since - (rain ? 10 * since : 0);
            if (since <= 0) continue;
            if (wy > 0) {
                stage.cube(px, wy, pz, rain ? 0.8f : 0.9f, 0, TEAR, 0.9f, Stage.ALL);
                stage.line(stage.light, px, wy, pz, px, wy + 6, pz, 0.8f, 0.2f, alpha(TEAR, 0.6f), alpha(TEAR, 0));
            } else {
                stage.place(px, 0, pz, 0, 0, 0, 1);
                shock(stage, wy, -9, 9, 7, 2, 0xFFD9A0FF);
                stage.still();
            }
        }
    }

    private void block(Stage stage, float t) {
        float since = t - RISE + 0.35f;
        if (since > 0.9f) return;
        float low = since > 0 ? 31 - 60 * since * since : 31;
        float weep = 0.5f + 0.5f * sin(t * 5);
        stage.glow(stage.lightBehind, 0, low, -8, 24, alpha(0xFF7A2AD0, 0.45f * pop(t, 0, 0.6f)));
        stage.place(0, low + sin(t * 2) * 0.6f, 0, t * 0.5f, 0.15f, 0, pop(t, 0, 0.6f));
        show(stage, block, 0.1f, i -> {
            if ((colour & 255) > 200) {
                glow = 1;
                colour = blend(0xFF7A30C8, 0xFFE8B8FF, weep);
            }
            if (low + y < -3) half = 0;
        });
        stage.still();
    }

    private void bal(Stage stage, float t, float roaring, float burning) {
        if (t < RISE) return;
        float up = -56 * (1 - quick(t, RISE, ROAR - 0.1f));
        float breath = 0.5f + 0.5f * sin(t * 3);
        float apart = t - BREAK;
        show(stage, bal, 0.1f, i -> {
            int py = bal.y[i];
            boolean hot = (colour >> 16 & 255) == 255;
            // The tears cool it from the horns down.
            float stone = clamp((t - OUT - 1.15f * (1 - (py + 9) / 60f) - 0.12f * hash(i, 1, 4)) * 5);
            if (hot) {
                glow = 1 - stone;
                colour = blend(0xFFB03006, colour, 0.45f + 0.55f * breath + roaring);
            }
            if (stone > 0) colour = blend(colour, bright(hot ? 0xFF7A35B8 : 0xFF1A1028, 0.85f + 0.3f * hash(i, 2, 4)), stone);
            boolean arm = Math.abs(x) > 17 && py < 26;
            if (arm) y += 2.5f * sin(t * 2 + Math.signum(x)) + 7 * roaring;
            else y += 0.6f * sin(t * 2);
            if (stone > 0) y = mix(y, py, stone);
            y += up;
            if (y < -1 && apart < 0) half = 0;
            if (apart > 0) {
                if (bal.faces[i] == 0) return;
                int piece = Math.floorDiv(bal.x[i], 5) * 31 + Math.floorDiv(py, 5) * 7 + Math.floorDiv(bal.z[i], 5);
                float late = apart - 0.35f * hash(piece, 1, 6);
                if (late <= 0) return;
                x += late * bal.x[i] * 0.55f + late * 14 * (hash(piece, 2, 6) - 0.5f);
                z += late * 20 * hash(piece, 3, 6);
                y = Math.max(0, y + late * 12 * hash(piece, 4, 6) - 46 * late * late);
                faces = Stage.ALL;
                half *= 1 - smooth(late, 0.5f, 1);
            }
        });
        // Smoke-like embers from the shoulders, and fire in the hands.
        for (int side = -1; side <= 1; side += 2) {
            float hand = 27 + up + 2.5f * sin(t * 2 + side) + 7 * roaring;
            for (int i = 0; i < 26; i++) {
                float age = (t * 1.5f + hash(i, side, 8)) % 1;
                stage.spark(stage.light, side * 22 + (hash(i, 3, 8) - 0.5f) * 7 * (1 - age * 0.6f), hand + age * 13, 13 + (hash(i, 4, 8) - 0.5f) * 6, 1.5f * (1 - age), t * 3 + i, alpha(PhoenixScene.fire(1 - age), 0.75f * burning * smooth(t, ROAR - 0.3f, ROAR)));
            }
            stage.glow(stage.light, side * 22, hand + 3, 14, 11, alpha(0xFFFF7A1A, 0.4f * burning * smooth(t, ROAR - 0.3f, ROAR)));
        }
    }

    @Override
    public List<Cue> cues() {
        return List.of(cue(0.1, SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.7, 0.7), cue(0.9, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 1, 0.8), cue(1.3, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 1, 0.7), cue(1.7, SoundEvents.POINTED_DRIPSTONE_DRIP_LAVA, 1, 0.8),
            cue(2, SoundEvents.POINTED_DRIPSTONE_DRIP_LAVA, 1, 0.6), cue(BURN, SoundEvents.FIRECHARGE_USE, 0.8, 0.6), cue(BURN + 0.4, SoundEvents.LAVA_AMBIENT, 1, 0.8), cue(RISE, SoundEvents.LAVA_POP, 1, 0.5),
            cue(RISE, SoundEvents.GENERIC_EXPLODE, 0.8, 0.7), cue(RISE + 0.6, SoundEvents.BLAZE_AMBIENT, 1, 0.5), cue(ROAR, SoundEvents.RAVAGER_ROAR, 1, 0.6), cue(ROAR, SoundEvents.BLAZE_SHOOT, 1, 0.5), cue(TITLE + 0.2, SoundEvents.FIRE_AMBIENT, 1, 0.7),
            cue(OUT, SoundEvents.LAVA_EXTINGUISH, 1, 0.7), cue(OUT + 0.5, SoundEvents.FIRE_EXTINGUISH, 0.7, 0.6), cue(OUT + 0.9, SoundEvents.LAVA_EXTINGUISH, 1, 0.5), cue(BREAK, SoundEvents.STONE_BREAK, 1, 0.5), cue(BREAK + 0.1, SoundEvents.GLASS_BREAK, 0.7, 0.5));
    }
}
