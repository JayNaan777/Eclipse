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

/** The dice stops on a six, tips over once more and shows a seven. Whose dice it is looks at you, and it burns to a dye. */
final class ArchfiendDyeScene extends StarfallScene {
    private static final float[] BOUNCES = {0.45f, 0.95f, 1.3f, 1.5f};
    private static final float SIX = 1.75f;
    private static final float TIP = 2.5f;
    private static final float SEVEN = 2.95f;
    private static final float BURST = 4.5f;
    private static final float SIZE = 1.3f;
    /** From the middle of the dice to the ground. */
    private static final float REST = 9 * SIZE;
    /** How high it hangs while it burns. The archfiend looks over it. */
    private static final float HOVER = 19;
    private static final int RED = 0xFFB80036;
    private static final int PIP = 0xFFFFE9A0;
    private static final int EYE = 0xFFFFD23A;

    private final Voxels dice = Textures.head(Textures.ARCHFIEND_DICE, 2);
    private final Voxels dye = Textures.head(Textures.ARCHFIEND_DYE, 2);
    private final Voxels fiend = new Voxels();

    ArchfiendDyeScene() {
        super("ARCHFIEND DYE", 5, 8.4, 9.6, 0xFFFFD9E2, RED, Leave.FALL);
        // No dice has seven, so this side is made here. Its three is on it.
        for (int a = -9; a <= 8; a++) for (int b = -9; b <= 8; b++) dice.put(a, b, 8, isPip(a, b) ? PIP : bright(0xFF7E0020, 0.8f + 0.3f * hash(a, b, 3)));
        dice.done();
        Voxels.Paint skin = (x, y, z) -> bright(blend(0xFF3A0410, 0xFF7A0A22, noise(x * 0.2f + 9, y * 0.2f + 9, z * 0.2f + 9)), 0.75f + 0.4f * hash(x, y, z));
        fiend.ball(0, 0, 0, 11, 13, 8, skin).ball(0, -10, 2, 6, 7, 6, skin);
        for (int side = -1; side <= 1; side += 2) {
            fiend.bar(side * 7, 9, 0, side * 16, 17, 0, 3, 2.2f, (x, y, z) -> bright(0xFF2A1A20, 0.8f + 0.5f * hash(x, y, z))).bar(side * 16, 17, 0, side * 13, 28, 3, 2.2f, 0.7f, (x, y, z) -> bright(0xFF4A3038, 0.8f + 0.5f * hash(x, y, z)));
            for (int i = 0; i < 5; i++) pair(fiend, side, 2 + i, 1 + i / 2, 6, 2 + i, 3 + i / 2, 9, (x, y, z) -> EYE);
        }
        // A grin, wider the further out.
        for (int x = -6; x <= 6; x++) fiend.box(x, -7 + x * x / 12, 5, x, -5 + x * x / 12, 9, (a, b, c) -> (a & 1) == 0 ? EYE : 0xFF16040A);
        fiend.done();
    }

    private static boolean isPip(int a, int b) {
        int column = a < -8 || a > 7 ? -1 : pip(a);
        int row = b < -8 || b > 7 ? -1 : pip(b);
        return column >= 0 && row >= 0 && (column != 1 || row == 1);
    }

    /** Which of the three pips next to each other it belongs to, or -1 for the gaps. */
    private static int pip(int at) {
        return (at + 8) % 6 < 4 ? (at + 8) / 6 : -1;
    }

    @Override
    void act(Stage stage, float t) {
        float seven = smooth(t, SEVEN, SEVEN + 0.3f);
        float near = smooth(t, SIX - 0.2f, TIP) * (1 - smooth(t, SEVEN, SEVEN + 0.7f));
        look(stage, t, 0.08f * sin(t * 0.6), mix(0.16f, 0.05f, seven), mix(mix(98, 112, seven), 62, near), mix(mix(27, 33, seven), 13, near), 0.012f * kicks(t, 9, BOUNCES) + 0.035f * kick(t, SEVEN, 5) + 0.02f * smooth(t, BURST - 0.8f, BURST) * (1 - smooth(t, BURST, BURST + 0.1f)) + 0.04f * kick(t, BURST, 5));
        stage.glow(stage.lightBehind, 0, 26, -44, 70, alpha(RED, (0.22f + 0.3f * seven) * shown));
        floor(stage, 0xFFA04A58);
        motes(stage, stage.lightBehind, t, 40, 0.35f, 0.7f, alpha(0xFFFF6A3A, shown));

        // Whose dice it is.
        float up = quick(t, SEVEN + 0.1f, SEVEN + 1) * (1 - slow(t, BURST, BURST + 0.6f));
        if (up > 0) {
            fire(stage, 0, -2, -34, t, (int) (150 * up), 32, 62 * up, 0xFFFFC23A, 0xFFC0102A, 160);
            stage.place(0, mix(-34, 50, up), -28, 0.12f * sin(t * 1.4), -0.05f + 0.06f * sin(t * 5), 0, 1.35f);
            show(stage, fiend, 0.14f, i -> {
                if (colour == EYE) glow = 1;
                colour = alpha(colour, shown);
            });
            stage.still();
        }

        if (t < BURST) dice(stage, t);
        for (int i = 0; i < BOUNCES.length; i++) rubble(stage, path(BOUNCES[i]), 1, 6, t - BOUNCES[i], 0.8f, 14, 26, 16, 0.6f, k -> bright(0xFFA04A58, 0.5f + 0.4f * hash(k, 1, 161)), 0.1f, 162 + i);
        stage.flash(alpha(0xFFFFC0A0, 0.4f * kick(t, SEVEN, 6) + 0.55f * kick(t, BURST, 6)));
        shock(stage, t, SEVEN, 0.9f, 100, 12, 0xFFFF5A3A);
        shock(stage, t, BURST, 1, 120, 14, 0xFFFF2A5A);
        splash(stage, 22, t - BURST, 165, 0xFFB80036, 0xFFE0184A, 0xFF7A0024, 0xFFFF5A7A);
        prize(stage, dye, t, BURST, 30, 1.15f, t * 1.1f, 0xFFFF2A5A, i -> glow = 0.45f);
    }

    /** Where it is from left to right. */
    private static float path(float t) {
        return mix(-74, 0, quick(t, 0, SIX));
    }

    private void dice(Stage stage, float t) {
        float high = 0;
        float from = -0.35f;
        float top = 46;
        for (float to : BOUNCES) {
            if (t >= from && t < to) {
                float share = (t - from) / (to - from);
                high = 4 * top * share * (1 - share);
            }
            from = to;
            top *= 0.3f;
        }
        // Three times around, and then once more over its edge.
        float left = 1 - quick(t, 0, SIX);
        float tip = slow(t, TIP, SEVEN - 0.04f);
        float edge = 0.12f * smooth(t, SIX + 0.2f, TIP) * sin((t - SIX) * 14);
        float turn = (float) Math.PI / 2 * (1 - tip) + edge * (1 - tip);
        float burn = smooth(t, SEVEN + 0.5f, BURST);
        float lift = smooth(t, SEVEN + 0.2f, BURST - 0.2f);
        // On its edge the middle is higher than on a side.
        float over = REST * (Math.abs(sin(turn)) + Math.abs(cos(turn)) - 1);
        stage.place(path(t), REST + high + over + (HOVER - REST) * lift, mix(6, 14, lift), left * 7, -turn - left * 17, left * 9 + 0.05f * burn * sin(t * 60), SIZE * (1 + 0.12f * burn));
        show(stage, dice, 0.22f, i -> {
            if (colour == PIP) {
                // As dull as the others until you see this side.
                float lit = smooth(t, SEVEN - 0.1f, SEVEN + 0.2f);
                glow = mix(0.22f, 1, lit);
                colour = blend(blend(0xFFA8A8A8, colour, lit), 0xFFFFFFFF, 0.6f * kick(t, SEVEN, 2));
            } else if (burn > 0 && noise(x * 0.22f + 30, y * 0.22f + 30, z * 0.22f + 30) < burn * 0.75f) {
                colour = blend(0xFFFF9A2A, 0xFFE0123A, hash(i, (int) (t * 9), 166));
                glow = 1;
            }
            colour = alpha(colour, shown);
        });
        stage.still();
        if (burn > 0) {
            float cy = REST + (HOVER - REST) * lift;
            stage.glow(stage.light, 0, cy, 20, 10 + 22 * burn, alpha(0xFFFF4A2A, 0.45f * burn));
            fire(stage, 0, cy + 4, 12, t, (int) (70 * burn), 13, 26, 0xFFFFD25A, 0xFFD0102E, 167);
        }
    }

    @Override
    public List<Cue> cues() {
        return List.of(cue(BOUNCES[0], SoundEvents.WOOD_HIT, 1, 0.8), cue(BOUNCES[1], SoundEvents.WOOD_HIT, 0.9, 1), cue(BOUNCES[2], SoundEvents.WOOD_HIT, 0.7, 1.2), cue(BOUNCES[3], SoundEvents.WOOD_HIT, 0.5, 1.4), cue(SIX, SoundEvents.NOTE_BLOCK_BELL, 0.7, 1),
            cue(TIP, SoundEvents.NOTE_BLOCK_BASS, 0.8, 0.6), cue(SEVEN, SoundEvents.WOOD_HIT, 1, 0.6), cue(SEVEN, SoundEvents.BELL_BLOCK, 0.9, 0.6), cue(SEVEN + 0.1, SoundEvents.WITHER_SPAWN, 0.35, 1.3), cue(SEVEN + 0.4, SoundEvents.FIRECHARGE_USE, 0.9, 0.7),
            cue(BURST - 0.6, SoundEvents.BLAZE_AMBIENT, 0.9, 0.6), cue(BURST, SoundEvents.GENERIC_EXPLODE, 0.7, 1.2), cue(BURST, SoundEvents.GENERIC_SPLASH, 0.8, 0.8), cue(BURST + 0.1, SoundEvents.TOTEM_USE, 0.6, 1.2), cue(BURST + 0.5, SoundEvents.DYE_USE, 1, 0.8), cue(8.45, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.1));
    }
}
