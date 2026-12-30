package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.clamp;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.mix;
import static dev.eclipse.live.Stage.smooth;

import java.util.List;
import net.minecraft.sounds.SoundEvents;

/** The middle star of Orion's belt lets go, and falls right in front of you. */
final class FallenStarScene extends StarfallScene {
    private static final float FALL = 0.95f;
    private static final float HIT = 1.6f;
    private static final float RISE = 2.3f;
    private static final int PINK = 0xFFFF8AF0;
    private static final int BLUE = 0xFF9AC4FF;
    /** Orion as he stands in the sky, without the middle of his belt. */
    private static final float[] ORION = {-2.6f, 0.6f, -6, 10, 0.5f, 13, 5, 9, 2.6f, -0.6f, 5.5f, -9, -4.6f, -10, -2.6f, 0.6f};
    private static final float[] BELT = {-2.6f, 0.6f, 0, 0, 2.6f, -0.6f};
    private static final float HIGH = 48;
    private static final float FAR = -56;

    // shortcut: how DragSim draws the item is not known, take its own picture when somebody has one
    private final Voxels star = Textures.flat(Textures.game("item/nether_star"), 2);

    FallenStarScene() {
        super("FALLEN STAR", 2.5, 4.9, 6, 0xFFFFFFFF, PINK, Leave.FALL);
    }

    @Override
    void act(Stage stage, float t) {
        look(stage, t, 0.06f * sin(t * 0.8), 0.03f, 104, 29, 0.05f * kick(t, HIT, 5));
        sky(stage, t, BLUE);
        floor(stage, 0xFFE8E6A8);
        float there = shown * (1 - 0.6f * smooth(t, HIT, RISE));
        constellation(stage, smooth(t, 0, 0.8f), 0, HIGH, FAR, 3.1f, alpha(BLUE, there), ORION);
        constellation(stage, smooth(t, 0.3f, 0.8f), 0, HIGH, FAR, 3.1f, alpha(BLUE, there * (1 - smooth(t, FALL, FALL + 0.15f))), BELT);
        // It flickers before it goes.
        if (t < FALL) star(stage, 0, HIGH, FAR, 9 * slow(t, 0.4f, FALL) * (0.75f + 0.25f * sin(t * 45)), alpha(blend(PINK, 0xFFFFFFFF, 0.5f), shown));
        if (t >= FALL && t < HIT) {
            float way = slow(t, FALL - 0.25f, HIT);
            float[] at = path(way);
            float[] before = path(Math.max(0, way - 0.3f));
            stage.line(stage.light, at[0], at[1], at[2], before[0], before[1], before[2], 5 * way + 0.6f, 0.1f, 0xFFFFFFFF, alpha(PINK, 0));
            for (int i = 0; i < 60; i++) {
                float back = way - 0.4f * hash(i, 1, 170);
                if (back < 0) continue;
                float[] left = path(back);
                float wide = 9 * way * (way - back + 0.1f);
                stage.spark(stage.light, left[0] + wide * (hash(i, 2, 170) - 0.5f) * 4, left[1] + wide * (hash(i, 3, 170) - 0.5f) * 4, left[2], 0.4f + 1.1f * hash(i, 4, 170) * way, t * 6 + i, alpha(i % 3 == 0 ? BLUE : PINK, 0.8f));
            }
            stage.glow(stage.light, at[0], at[1], at[2], 8 + 22 * way, alpha(PINK, 0.8f));
            item(stage, at[0], at[1], at[2], t * 9, 0.25f + 0.75f * way);
        }
        if (t >= HIT && t < RISE) {
            float up = smooth(t, HIT + 0.3f, RISE);
            float cy = mix(5, 30, up);
            stage.glow(stage.lightBehind, 0, 2, 4, 44 * kick(t, HIT, 1.2f), alpha(PINK, 0.8f));
            item(stage, 0, cy, 14, mix(9 * HIT, 0, up), 1);
        }
        stage.flash(alpha(0xFFFFE8FF, 0.6f * kick(t, HIT, 6)));
        shock(stage, t, HIT, 0.9f, 115, 14, PINK);
        shock(stage, t, HIT + 0.12f, 0.9f, 90, 9, BLUE);
        rubble(stage, 0, 1, 10, t - HIT, 1.8f, 90, 44, 40, 1.2f, i -> i % 4 == 0 ? PINK : blend(0xFFE8E6A8, 0xFF8A8860, hash(i, 2, 171)), 0.25f, 172);
        burst(stage, 0, 4, 12, t - HIT, 1, 130, 130, 14, 0.9f, 0xFFFFFFFF, PINK, 173);
        prize(stage, star, t, RISE, 30, 1, sway(t), PINK, i -> shine(t));
    }

    private static float[] path(float way) {
        return new float[] {-34 * sin(way * Math.PI), mix(HIGH, 5, way) + 14 * sin(way * Math.PI), mix(FAR, 14, way)};
    }

    private void item(Stage stage, float px, float py, float pz, float turn, float size) {
        stage.place(px, py, pz, 0, 0, turn, size);
        show(stage, star, 0.9f, i -> colour = alpha(colour, shown));
        stage.still();
    }

    /** Light in the colours of the night runs over it. */
    private void shine(float t) {
        glow = 0.75f;
        colour = blend(colour, sin(t * 3 + (x + y) * 0.15) > 0 ? PINK : BLUE, 0.3f * clamp(Math.abs(sin(t * 3 + (x + y) * 0.15))));
    }

    @Override
    public List<Cue> cues() {
        return List.of(cue(0.1, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.8), cue(0.4, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.1), cue(0.7, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.5), cue(FALL, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 0.6), cue(HIT, SoundEvents.GENERIC_EXPLODE, 0.8, 1.1),
            cue(HIT, SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 0.7), cue(RISE - 0.4, SoundEvents.BEACON_ACTIVATE, 0.6, 1.6), cue(RISE, SoundEvents.PLAYER_LEVELUP, 0.6, 1.4), cue(4.95, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.3));
    }
}
