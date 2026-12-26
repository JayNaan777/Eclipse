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

/** Two axes clash until a piece breaks out of the Atoned Horror's one. It is the scythe blade. */
final class ScytheBladeScene extends HorrorFilm {
    private static final float REST = 5.7f;
    private static final float TITLE = 6;
    private static final float OUT = 9.3f;
    private static final float END = 11.2f;
    private static final int PALE = 0xFFCFE4FF;

    private final Voxels blade = new Voxels();

    ScytheBladeScene() {
        hero = hero();
        for (int x = -15; x <= 15; x++) {
            for (int y = -15; y <= 15; y++) {
                float far = (float) Math.sqrt(x * x + y * y);
                float dent = (float) Math.sqrt((x - 7) * (x - 7) + (y - 4) * (y - 4)) - 13;
                // Rough on the inner side, where it was a part of the axe.
                if (far > 15.3f || dent < 1.6f * hash(x / 2, y / 2, 4)) continue;
                boolean edge = far > 13.6f;
                boolean groove = Math.abs(dent - 3.4f) < 0.6f && far < 12;
                int base = edge ? 0xFFF4F9FF : groove ? 0xFF2F8F86 : dent < 2.2f ? 0xFF4A5264 : 0xFF98A6BC;
                int thick = edge ? 0 : 1;
                for (int z = -thick; z <= thick; z++) blade.put(x, y, z, bright(base, 0.88f + 0.2f * hash(x, y, z)));
            }
        }
        blade.done();
    }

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
        float shake = 0.03f * kick(t, BREAK, 4) + 0.012f * kick(t, OUT, 7) + 0.0025f * smooth(t, CLASHES[2], BREAK) * (1 - smooth(t, BREAK, BREAK + 0.1f));
        for (float clash : CLASHES) shake += 0.014f * kick(t, clash, 8);
        float near = smooth(t, CLASHES[2], BREAK) * (1 - smooth(t, REST - 0.4f, REST));
        float shown = open(stage, t, mix(-0.18f, 0.22f, smooth(t, 0, END)), 0.12f, 98 - 18 * near - 8 * smooth(t, BREAK, REST), 23 + 5 * near, shake);
        shadow(stage, 60, shown);
        graves(stage, t, shown);
        clashes(stage, t);
        float rest = smooth(t, REST - 0.3f, REST + 0.2f) * (1 - smooth(t, OUT + 0.3f, OUT + 0.8f));
        stage.glow(stage.lightBehind, 0, 27, -10, 48, alpha(0xFF6FA0E8, (0.12f + 0.35f * rest) * shown));
        stage.rays(0, 27, -10, 62 * rest, t * 0.12f, alpha(PALE, 0.2f));

        pose(slowly(t));
        // Afterwards he looks at the hole in his axe.
        float sees = smooth(t, REST + 0.4f, REST + 1);
        horror.nod += 0.3f * sees;
        horror.shown = hero.shown = shown;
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
        draw(stage, hero);
        hand(stage, hero);
        axe(stage, yourAxe, t, hero.shade, i -> colour = alpha(colour, shown));
        stage.still();
        if (t > BREAK) piece(stage, t);
        stage.flash(alpha(0xFFFFF4E0, 0.7f * kick(t, BREAK, 8)));
        if (t > OUT && t < OUT + 0.45f) {
            float fade = 1 - (t - OUT) / 0.45f;
            stage.slash(stage.light, 0.02f, 0.97f, 0.98f, 0.83f, 0.045f * fade, alpha(PALE, 0.8f * fade));
            stage.slash(stage.light, 0.02f, 0.97f, 0.98f, 0.83f, 0.012f * fade, alpha(0xFFFFFFFF, fade));
        }
        title(stage, label, "SCYTHE BLADE", t, TITLE, OUT + 0.08f, 0xFFFFFFFF, 0xFF5F86C8, Leave.CUT);
    }

    /** The piece spins out of his axe towards you, and turns from diamond to steel. */
    private void piece(Stage stage, float t) {
        pose(BREAK);
        hand(stage, horror);
        float[] from = stage.world(0, -7, 0);
        stage.still();
        burst(stage, from[0], from[1], from[2], t - BREAK, 1.5f, 200, 120, 12, 0.7f, 0xFFFFFFFF, 0xFF2CC7BE, 3);
        rubble(stage, from[0], from[1], from[2], t - BREAK, 3, 46, 30, 14, 0.6f, i -> bright(0xFF35C8C0, 0.7f + 0.6f * hash(i, 1, 1)), 0.3f, 5);
        shock(stage, t, BREAK, 0.9f, 80, 10, 0xFFFFE4B0);
        float way = 0.35f * clamp((t - BREAK) / (REST - BREAK)) + 0.65f * smooth(t, BREAK + 0.5f, REST);
        float left = 1 - way;
        float leave = slow(t, OUT + 0.1f, OUT + 0.9f);
        float steel = smooth(t, BREAK + 0.7f, REST);
        float turn = left * left * 11 - 9 * smooth(t, OUT - 0.45f, OUT + 0.5f);
        stage.place(mix(from[0], 0, way) + 70 * leave, mix(from[1], 28, way) + 9 * sin(way * Math.PI) + 0.8f * sin(t * 1.7) * way - 16 * leave, mix(from[2], 8, way) + 20 * leave, left * 5 + 0.4f * sin(t * 1.1) * way, left * 3, turn + 0.25f * sin(t * 0.9) * way, mix(0.42f, 1.08f, way));
        float gleam = (t * 30) % 70 - 25;
        show(stage, blade, 0.35f, i -> {
            boolean groove = (colour >> 16 & 255) < 90 && (colour >> 8 & 255) > 110;
            float run = clamp(1 - Math.abs(blade.x[i] + blade.y[i] - gleam) / 4);
            colour = blend(blend(bright(0xFF35C8C0, 0.8f + 0.4f * hash(i, 1, 2)), colour, clamp(steel * 1.6f - 0.6f * hash(i, 2, 2))), 0xFFFFFFFF, run * 0.8f);
            glow = 0.35f + 0.5f * run;
            if (groove) {
                glow = 1;
                colour = blend(colour, 0xFF8CFFF0, 0.4f + 0.4f * sin(t * 4 + blade.y[i] * 0.4f));
            }
        });
        stage.still();
    }

    @Override
    public List<Cue> cues() {
        List<Cue> cues = battle();
        cues.addAll(List.of(cue(BREAK, SoundEvents.ANVIL_LAND, 0.8, 0.7), cue(BREAK, SoundEvents.SHIELD_BREAK, 1, 0.7), cue(BREAK + 0.05, SoundEvents.GLASS_BREAK, 0.8, 1.2), cue(BREAK + 0.2, SoundEvents.TRIDENT_RETURN, 1, 0.5), cue(REST, SoundEvents.TRIDENT_RETURN, 0.8, 1.1),
            cue(TITLE, SoundEvents.BELL_RESONATE, 1, 1.2), cue(REST + 0.8, SoundEvents.ZOMBIE_AMBIENT, 0.7, 0.5), cue(OUT - 0.1, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.6), cue(OUT + 0.05, SoundEvents.PLAYER_ATTACK_CRIT, 1, 0.8)));
        return cues;
    }
}
