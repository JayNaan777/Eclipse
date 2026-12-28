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

/** You fight the Atoned Horror until a piece breaks out of his diamond axe and flies to you. It is the scythe blade. */
final class ScytheBladeScene extends HorrorFilm {
    private static final float REST = 2.85f;
    private static final float TITLE = 2.7f;
    private static final float OUT = 4;
    private static final float END = 4.7f;
    private static final int PALE = 0xFFB8FFF6;

    private final Voxels blade = Textures.flat(Textures.game("item/diamond"), 2);

    @Override
    public float length() {
        return END;
    }

    /** Whether this cube of his axe is in the piece that breaks out. */
    private boolean chip(int i) {
        return hisAxe.y[i] < -4 + 1.5f * hash(hisAxe.x[i], 3, 3) - 0.04f * hisAxe.x[i] * hisAxe.x[i];
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float shake = 0.035f * kick(t, BREAK, 5) + 0.012f * kick(t, OUT, 7) + 0.003f * smooth(t, CLASHES[2], BREAK) * (1 - smooth(t, BREAK, BREAK + 0.1f));
        for (float clash : CLASHES) shake += 0.02f * kick(t, clash, 9);
        float shown = look(stage, t, shake);
        graves(stage, t, shown);
        clashes(stage, t);
        float rest = smooth(t, REST - 0.3f, REST) * (1 - smooth(t, OUT, OUT + 0.3f));
        float[] behind = seen(stage, 0, 3, 36);
        stage.glow(stage.lightBehind, behind[0], behind[1], behind[2], 26, alpha(0xFF2FA8B8, (0.1f + 0.4f * rest) * shown));
        stage.rays(behind[0], behind[1], behind[2], 30 * rest, t * 0.3f, alpha(PALE, 0.22f));

        pose(t);
        // Afterwards he looks at the hole in his axe.
        horror.nod += 0.35f * smooth(t, REST - 0.2f, REST + 0.2f);
        horror.shown = shown;
        draw(stage, horror);
        hand(stage, horror);
        axe(stage, hisAxe, t, horror.shade, i -> {
            if (t > BREAK && chip(i)) half = 0;
            // Cracks run through it while the axes are locked.
            float crack = Math.abs(noise(hisAxe.x[i] * 0.4f + 7, hisAxe.y[i] * 0.4f + 7, 3) - 0.5f);
            if (t < BREAK && blade(hisAxe, i) && crack < 0.09f * smooth(t, CLASHES[1], BREAK)) {
                colour = 0xFFFFFFFF;
                glow = 1;
            }
            colour = alpha(colour, shown);
        });
        stage.still();
        yours(stage, t, shown);
        if (t > BREAK) piece(stage, t);
        stage.flash(alpha(0xFFFFF4E0, 0.7f * kick(t, BREAK, 9)));
        if (t > OUT && t < OUT + 0.35f) {
            float fade = 1 - (t - OUT) / 0.35f;
            stage.slash(stage.light, 0.02f, 0.97f, 0.98f, 0.83f, 0.045f * fade, alpha(PALE, 0.8f * fade));
            stage.slash(stage.light, 0.02f, 0.97f, 0.98f, 0.83f, 0.012f * fade, alpha(0xFFFFFFFF, fade));
        }
        title(stage, label, "SCYTHE BLADE", t, TITLE, OUT + 0.05f, 0xFFFFFFFF, 0xFF35B8C0, Leave.CUT);
    }

    /** The piece spins out of his axe and stops right in front of you. */
    private void piece(Stage stage, float t) {
        float[] from = meet(stage, BREAK);
        float[] to = seen(stage, 0, 3.4f, 27);
        burst(stage, from[0], from[1], from[2], t - BREAK, 1, 200, 150, 14, 0.6f, 0xFFFFFFFF, 0xFF2CC7BE, 3);
        rubble(stage, from[0], from[1], from[2], t - BREAK, 1.6f, 46, 34, 16, 0.55f, i -> bright(0xFF35C8C0, 0.7f + 0.6f * hash(i, 1, 1)), 0.3f, 5);
        float way = 0.3f * clamp((t - BREAK) / (REST - BREAK)) + 0.7f * smooth(t, BREAK + 0.2f, REST);
        float left = 1 - way;
        float leave = slow(t, OUT, OUT + 0.45f);
        stage.place(mix(from[0], to[0], way) + 30 * leave, mix(from[1], to[1], way) + 5 * sin(way * Math.PI) + 0.4f * sin(t * 2.4) * way - 7 * leave, mix(from[2], to[2], way), left * 7 + 0.45f * sin(t * 1.9) * way, left * 4, left * left * 9 - 8 * leave, mix(0.16f, 0.35f, way));
        float gleam = (t * 60) % 90 - 40;
        show(stage, blade, 0.35f, i -> {
            shimmer(blade.x[i] + blade.y[i], t);
            float run = clamp(1 - Math.abs(blade.x[i] + blade.y[i] - gleam) / 4);
            colour = blend(colour, 0xFFFFFFFF, run * 0.7f);
            glow = Math.max(glow, 0.35f + 0.5f * run);
        });
        stage.still();
    }

    @Override
    public List<Cue> cues() {
        List<Cue> cues = battle();
        cues.addAll(List.of(cue(BREAK, SoundEvents.ANVIL_LAND, 0.8, 0.7), cue(BREAK, SoundEvents.SHIELD_BREAK, 1, 0.7), cue(BREAK + 0.05, SoundEvents.GLASS_BREAK, 0.8, 1.2), cue(BREAK + 0.15, SoundEvents.TRIDENT_RETURN, 1, 0.6), cue(REST, SoundEvents.TRIDENT_RETURN, 0.8, 1.1),
            cue(TITLE, SoundEvents.BELL_RESONATE, 1, 1.2), cue(REST + 0.4, SoundEvents.ZOMBIE_AMBIENT, 0.7, 0.5), cue(OUT - 0.05, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.6), cue(OUT + 0.05, SoundEvents.PLAYER_ATTACK_CRIT, 1, 0.8)));
        return cues;
    }
}
