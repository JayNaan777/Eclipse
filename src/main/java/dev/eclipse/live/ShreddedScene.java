package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.clamp;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.mix;
import static dev.eclipse.live.Stage.noise;
import static dev.eclipse.live.Stage.smooth;

import java.util.List;
import net.minecraft.sounds.SoundEvents;

/** The same battle, but the whole axe of the Atoned Horror bursts. He is left with a stick, and its pieces become the shard in front of you. */
final class ShreddedScene extends HorrorFilm {
    private static final float JOIN = 2.6f;
    private static final float WHOLE = 3.1f;
    private static final float TITLE = 3.1f;
    private static final float OUT = 4.4f;
    private static final float END = 5.4f;
    private static final int TEAL = 0xFF2CE0D6;

    private final Voxels shard = Textures.head(Textures.SHREDDED, 2);

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float shake = 0.05f * kick(t, BREAK, 4) + 0.014f * kick(t, WHOLE, 6) + 0.004f * smooth(t, CLASHES[2], BREAK) * (1 - smooth(t, BREAK, BREAK + 0.1f));
        for (float clash : CLASHES) shake += 0.02f * kick(t, clash, 9);
        for (int i = 0; i < 3; i++) shake += 0.014f * kick(t, OUT + i * 0.12f, 9);
        float shown = look(stage, t, shake);
        graves(stage, t, shown);
        clashes(stage, t);
        float whole = smooth(t, WHOLE - 0.1f, WHOLE + 0.2f) * (1 - smooth(t, OUT + 0.2f, OUT + 0.6f));
        float[] behind = seen(stage, 0, 3, 38);
        stage.glow(stage.lightBehind, behind[0], behind[1], behind[2], 28, alpha(0xFF109A98, (0.1f + 0.45f * whole) * shown));
        stage.rays(behind[0], behind[1], behind[2], 32 * whole, t * 0.3f, alpha(TEAL, 0.22f));

        pose(t);
        // He looks at the stick and shakes it.
        float sees = smooth(t, BREAK + 0.4f, JOIN + 0.2f);
        horror.nod += 0.2f * sees;
        horror.look = -0.15f * sees;
        // Away from his body, where you can see it.
        horror.across = mix(horror.across, 1, sees);
        horror.strong += 0.2f * sees * sin(t * 13) * kick((t - JOIN) % 1.2f, 0.3f, 2.5f);
        horror.shown = shown;
        draw(stage, horror);
        hand(stage, horror);
        // He takes what is left at its lower end.
        stage.join(-10 * sees, 0, 0, 0, 0, 0, 1);
        axe(stage, hisAxe, t, t > BREAK ? 1.5f : horror.shade, i -> {
            if (blade(hisAxe, i) && t > BREAK) half = 0;
            // The end of the stick is splintered.
            else if (t > BREAK && hisAxe.x[i] < 5 + 5 * hash(hisAxe.y[i], hisAxe.z[i], 2)) half = 0;
            else if (t < BREAK && blade(hisAxe, i)) crack(i, t);
            colour = alpha(colour, shown);
        });
        stage.still();
        yours(stage, t, shown);
        float[] at = seen(stage, 0, 3.4f, 27);
        if (t > BREAK) pieces(stage, t, at);
        shard(stage, t, at);
        burst(stage, at[0], at[1], at[2], t - WHOLE, 0.8f, 130, 60, 10, 0.4f, 0xFFF0FFFF, 0xFF10A8A8, 2);
        stage.flash(alpha(0xFFE0FFFA, 0.85f * kick(t, BREAK, 8) + 0.4f * kick(t, WHOLE, 9)));
        title(stage, label, "SHARD OF THE SHREDDED", t, TITLE, OUT + 0.24f, 0xFFE8FFFC, 0xFF14A8A4, Leave.CUT);
        for (int i = 0; i < 3; i++) claws(stage, t - OUT - i * 0.12f, i % 2 == 1, 0.18f + 0.14f * i);
    }

    /** With each clash there is more light in the cracks of his axe. */
    private void crack(int i, float t) {
        float line = Math.abs(noise(hisAxe.x[i] * 0.45f + 7, hisAxe.y[i] * 0.45f + 7, 3) - 0.5f);
        float wide = 0.05f * smooth(t, CLASHES[0], CLASHES[0] + 0.05f) + 0.05f * smooth(t, CLASHES[1], CLASHES[1] + 0.05f) + 0.2f * slow(t, CLASHES[2], BREAK);
        if (line > wide) return;
        colour = blend(0xFFFFFFFF, 0xFFFFD890, hash(i, 1, 1));
        glow = 1;
    }

    /** Every cube of the axe's head flies out, some of them past you, and is pulled in front of you. */
    private void pieces(Stage stage, float t, float[] to) {
        pose(BREAK);
        hand(stage, horror);
        float[] from = stage.world(0, -4, 0);
        float[][] at = new float[hisAxe.size][];
        for (int i = 0; i < hisAxe.size; i++) if (blade(hisAxe, i)) at[i] = stage.world(hisAxe.x[i], hisAxe.y[i], hisAxe.z[i]);
        stage.still();
        burst(stage, from[0], from[1], from[2], t - BREAK, 1.2f, 260, 230, 6, 0.8f, 0xFFFFFFFF, 0xFF18B8B0, 3);
        roar(stage, from[0], from[1], from[2], t, BREAK, BREAK + 0.3f, 60, 0xFFC0FFF8);
        if (t > WHOLE + 0.1f) return;
        float since = t - BREAK;
        float out = 1 - (float) Math.exp(-since * 6);
        show(stage, hisAxe, 0.35f, i -> {
            if (at[i] == null) {
                half = 0;
                return;
            }
            // Four cubes or so stay together.
            int bit = Math.floorDiv(hisAxe.x[i] + 20, 2) * 31 + Math.floorDiv(hisAxe.y[i] + 20, 2);
            float join = slow(t, JOIN - 0.1f + 0.25f * hash(bit, 2, 63), WHOLE);
            float angle = (float) Math.TAU * hash(bit, 1, 63);
            float up = 2 * hash(bit, 3, 63) - 1;
            float far = (10 + 26 * hash(bit, 4, 63)) * out;
            // On a spiral into the middle.
            float dx = (at[i][0] + cos(angle) * far - to[0]) * (1 - join);
            float dy = (at[i][1] + up * far * 0.7f - to[1]) * (1 - join);
            x = to[0] + dx * cos(join * 4) - dy * sin(join * 4);
            y = to[1] + dx * sin(join * 4) + dy * cos(join * 4);
            z = mix(at[i][2] + sin(angle) * far * 0.8f, to[2], join);
            roll = out * 5 * (hash(bit, 5, 63) - 0.5f) + since * 2 * (hash(bit, 6, 63) - 0.5f);
            half = 0.55f + 0.3f * out * hash(bit, 7, 63) - 0.35f * join;
            float shine = (float) Math.pow(Math.abs(sin(since * (2 + 3 * hash(bit, 8, 63)) + bit)), 20);
            glow = 0.35f + 0.65f * Math.max(shine, join);
            colour = blend(colour, 0xFFFFFFFF, Math.max(shine * 0.8f, Math.max(join * 0.6f, 1 - since * 6)));
            faces = Stage.ALL;
        });
    }

    /** Four cuts beside each other, from one upper corner down. */
    private static void claws(Stage stage, float since, boolean left, float from) {
        if (since < 0 || since > 0.5f) return;
        float drawn = quick(since, 0, 0.09f);
        float fade = 1 - smooth(since, 0.1f, 0.5f);
        for (int claw = 0; claw < 4; claw++) {
            float x0 = from + claw * 0.075f;
            float y0 = 0.04f + 0.03f * claw;
            float x1 = x0 + 0.26f;
            float y1 = 0.8f + 0.03f * claw;
            if (!left) {
                x0 = 1 - x0;
                x1 = 1 - x1;
            }
            float tx = mix(x0, x1, drawn);
            float ty = mix(y0, y1, drawn);
            stage.slash(stage.text, x0, y0, tx, ty, 0.011f * fade, alpha(0xFF00141A, fade));
            stage.slash(stage.light, x0, y0, tx, ty, 0.03f * fade, alpha(TEAL, 0.8f * fade));
            stage.slash(stage.light, x0, y0, tx, ty, 0.008f * fade, alpha(0xFFF0FFFF, fade));
        }
    }

    private void shard(Stage stage, float t, float[] at) {
        if (t < WHOLE - 0.05f) return;
        float turn = 1.5f * Math.min(t, OUT);
        stage.place(at[0], at[1] + 0.3f * sin(t * 2.4), at[2], turn, 0.25f, 0.1f, 0.42f * pop(t, WHOLE - 0.05f, WHOLE + 0.3f));
        float beat = 0.5f + 0.5f * sin(t * 6);
        show(stage, shard, 0.35f, i -> {
            float run = clamp(1 - Math.abs(shard.y[i] + shard.x[i] - ((t - WHOLE) * 50 % 70 - 25)) / 3);
            colour = blend(colour, 0xFFFFFFFF, run * 0.6f + 0.1f * beat);
            glow = 0.35f + 0.2f * beat;
            float since = t - OUT - 0.24f;
            if (since <= 0) return;
            // Cut into strips that slide off each other.
            int strip = Math.floorDiv(shard.y[i] + Math.round(shard.x[i] * 0.8f) + 18, 6);
            x += (strip % 2 == 0 ? 1 : -1) * quick(since, 0, 0.3f) * 6 + since * 5 * (hash(strip, 1, 1) - 0.5f);
            float late = Math.max(0, since - 0.06f * strip);
            y -= 70 * late * late;
            faces = Stage.ALL;
            half *= 1 - smooth(since, 0.4f, 0.75f);
        });
        stage.still();
        float near = smooth(t, WHOLE, WHOLE + 0.3f) * (1 - smooth(t, OUT, OUT + 0.3f));
        stage.glow(stage.light, at[0], at[1], at[2] + 6, 10, alpha(0xFF30E8E0, 0.16f * near * (0.7f + 0.3f * beat)));
    }

    @Override
    public List<Cue> cues() {
        List<Cue> cues = battle();
        cues.addAll(List.of(cue(BREAK - 0.3, SoundEvents.GLASS_HIT, 1, 0.6), cue(BREAK, SoundEvents.GENERIC_EXPLODE, 0.9, 1.2), cue(BREAK, SoundEvents.SHIELD_BREAK, 1, 0.6), cue(BREAK, SoundEvents.GLASS_BREAK, 1, 0.6), cue(BREAK + 0.06, SoundEvents.GLASS_BREAK, 0.8, 0.9),
            cue(BREAK + 0.3, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.7), cue(JOIN, SoundEvents.TRIDENT_RETURN, 1, 0.6), cue(JOIN + 0.3, SoundEvents.ZOMBIE_AMBIENT, 1, 0.9), cue(WHOLE, SoundEvents.ANVIL_LAND, 0.5, 1.5),
            cue(WHOLE, SoundEvents.BEACON_POWER_SELECT, 1, 0.7), cue(TITLE + 0.1, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.2), cue(OUT, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.8), cue(OUT + 0.12, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.95),
            cue(OUT + 0.24, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.1), cue(OUT + 0.28, SoundEvents.GLASS_BREAK, 1, 0.7)));
        return cues;
    }
}
