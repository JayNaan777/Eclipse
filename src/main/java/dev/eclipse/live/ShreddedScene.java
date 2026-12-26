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

/** The same battle, but the whole axe of the Atoned Horror bursts. He is left with a stick, and its pieces become the shard. */
final class ShreddedScene extends HorrorFilm {
    private static final float JOIN = 5.6f;
    private static final float WHOLE = 6.5f;
    private static final float TITLE = 6.9f;
    private static final float OUT = 10.1f;
    private static final float END = 12;
    private static final float HIGH = 27;
    private static final int TEAL = 0xFF2CE0D6;

    private final Voxels shard = new Voxels();

    ShreddedScene() {
        hero = hero();
        // A long broken crystal, thin at both ends, with an edge that shines.
        for (int y = -17; y <= 18; y++) {
            float at = (y + 17) / 35f;
            float wide = (at < 0.3f ? at / 0.3f : at > 0.62f ? (1 - at) / 0.38f : 1) * 6.6f + 0.4f;
            float off = 2.6f * sin(y * 0.16) + (hash(Math.floorDiv(y, 4), 1, 1) - 0.5f) * 1.8f;
            for (int x = -9; x <= 9; x++) {
                for (int z = -4; z <= 4; z++) {
                    float side = Math.abs(x - off) / wide + Math.abs(z) / (wide * 0.55f);
                    if (side > 1) continue;
                    boolean edge = side > 0.75f && (Math.abs(x - off) < 0.9f || Math.abs(z) < 0.9f);
                    float vein = Math.abs(noise(x * 0.3f + 8, y * 0.22f + 8, z * 0.3f + 8) - 0.5f);
                    int base = edge ? 0xFFB8FFF8 : vein < 0.03f ? 0xFF6CF4E8 : (x - off) * z > 0 ? 0xFF1FA8A2 : 0xFF0E6668;
                    shard.put(x, y, z, bright(base, 0.86f + 0.28f * hash(x, y, z)));
                }
            }
        }
        shard.done();
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float locked = smooth(t, CLASHES[2], BREAK) * (1 - smooth(t, BREAK, BREAK + 0.1f));
        float shake = 0.045f * kick(t, BREAK, 3.5f) + 0.014f * kick(t, WHOLE, 6) + 0.004f * locked;
        for (float clash : CLASHES) shake += 0.014f * kick(t, clash, 8);
        for (int i = 0; i < 3; i++) shake += 0.014f * kick(t, OUT + i * 0.16f, 9);
        float near = smooth(t, CLASHES[2], BREAK) * (1 - smooth(t, BREAK + 0.6f, JOIN));
        float shown = open(stage, t, mix(0.2f, -0.2f, smooth(t, 0, END)), 0.12f, 98 - 16 * near - 8 * smooth(t, JOIN, WHOLE), 23 + 5 * near, shake);
        shadow(stage, 60, shown);
        graves(stage, t, shown);
        clashes(stage, t);
        float whole = smooth(t, WHOLE - 0.1f, WHOLE + 0.3f) * (1 - smooth(t, OUT + 0.3f, OUT + 0.9f));
        stage.glow(stage.lightBehind, 0, HIGH, -12, 48, alpha(0xFF109A98, (0.12f + 0.4f * whole) * shown));
        stage.rays(0, HIGH, -12, 62 * whole, t * 0.14f, alpha(TEAL, 0.2f));

        pose(slowly(t));
        // He looks at the stick, shakes it, and looks at you.
        float sees = smooth(t, JOIN, JOIN + 0.4f) * (1 - smooth(t, 9.2f, 9.6f));
        horror.nod += 0.2f * sees;
        horror.look = -0.15f * sees;
        // Away from his body, where you can see it.
        horror.across = 0.2f + 0.8f * smooth(t, BREAK + 0.3f, JOIN);
        horror.strong -= 0.1f * smooth(t, BREAK + 0.3f, JOIN);
        horror.strong += 0.18f * sees * sin(t * 13) * kick((t - JOIN) % 1.6f, 0.4f, 2.5f);
        horror.shown = hero.shown = shown;
        draw(stage, horror);
        hand(stage, horror);
        // He takes what is left at its lower end.
        stage.join(-10 * smooth(t, BREAK + 0.3f, JOIN), 0, 0, 0, 0, 0, 1);
        axe(stage, hisAxe, t, t > BREAK ? 1.5f : horror.shade, i -> {
            if (blade(hisAxe, i) && t > BREAK) half = 0;
            // The end of the stick is splintered.
            else if (t > BREAK && hisAxe.x[i] < 5 + 5 * hash(hisAxe.y[i], hisAxe.z[i], 2)) half = 0;
            else if (t < BREAK && blade(hisAxe, i)) crack(i, t);
            colour = alpha(colour, shown);
        });
        draw(stage, hero);
        hand(stage, hero);
        axe(stage, yourAxe, t, hero.shade, i -> colour = alpha(colour, shown));
        stage.still();
        if (t > BREAK) pieces(stage, t);
        shard(stage, t);
        burst(stage, 0, HIGH, 4, t - WHOLE, 1, 130, 110, 10, 0.7f, 0xFFF0FFFF, 0xFF10A8A8, 2);
        stage.flash(alpha(0xFFE0FFFA, 0.85f * kick(t, BREAK, 7) + 0.45f * kick(t, WHOLE, 8)));
        title(stage, label, "SHARD OF THE SHREDDED", t, TITLE, OUT + 0.32f, 0xFFE8FFFC, 0xFF14A8A4, Leave.CUT);
        for (int i = 0; i < 3; i++) claws(stage, t - OUT - i * 0.16f, i % 2 == 1, 0.18f + 0.14f * i);
    }

    /** With each clash there is more light in the cracks of his axe. */
    private void crack(int i, float t) {
        float line = Math.abs(noise(hisAxe.x[i] * 0.45f + 7, hisAxe.y[i] * 0.45f + 7, 3) - 0.5f);
        float wide = 0.05f * smooth(t, CLASHES[0], CLASHES[0] + 0.05f) + 0.05f * smooth(t, CLASHES[1], CLASHES[1] + 0.05f) + 0.2f * slow(t, CLASHES[2], BREAK);
        if (line > wide) return;
        colour = blend(0xFFFFFFFF, 0xFFFFD890, hash(i, 1, 1));
        glow = 1;
    }

    /** Every cube of the axe's head flies out, almost stands still, and is pulled into the middle. */
    private void pieces(Stage stage, float t) {
        pose(BREAK);
        hand(stage, horror);
        float[] from = stage.world(0, -4, 0);
        burst(stage, 0, -4, 0, t - BREAK, 1.6f, 260, 230, 6, 0.9f, 0xFFFFFFFF, 0xFF18B8B0, 3);
        if (t < WHOLE + 0.1f) {
            float since = t - BREAK;
            float out = 1 - (float) Math.exp(-since * 3.4f) + since * 0.05f;
            float[][] at = new float[hisAxe.size][];
            for (int i = 0; i < hisAxe.size; i++) if (blade(hisAxe, i)) at[i] = stage.world(hisAxe.x[i], hisAxe.y[i], hisAxe.z[i]);
            stage.still();
            show(stage, hisAxe, 0.35f, i -> {
                if (at[i] == null) {
                    half = 0;
                    return;
                }
                // Four cubes or so stay together.
                int bit = Math.floorDiv(hisAxe.x[i] + 20, 2) * 31 + Math.floorDiv(hisAxe.y[i] + 20, 2);
                float join = slow(t, JOIN + 0.4f * hash(bit, 2, 63), WHOLE);
                float angle = (float) Math.TAU * hash(bit, 1, 63);
                float up = 2 * hash(bit, 3, 63) - 0.8f;
                float far = (14 + 34 * hash(bit, 4, 63)) * out;
                float px = (at[i][0] + cos(angle) * far) * (1 - join);
                float pz = (at[i][2] + sin(angle) * far * 0.8f) * (1 - join);
                y = mix(at[i][1] + up * far * 0.7f - since * 0.9f, HIGH, join);
                x = px * cos(join * 4) - pz * sin(join * 4);
                z = px * sin(join * 4) + pz * cos(join * 4);
                roll = out * 5 * (hash(bit, 5, 63) - 0.5f) + since * (hash(bit, 6, 63) - 0.5f);
                half = 0.62f + 0.35f * out * hash(bit, 7, 63) - 0.3f * join;
                float shine = (float) Math.pow(Math.abs(sin(since * (1 + 2 * hash(bit, 8, 63)) + bit)), 20);
                glow = 0.35f + 0.65f * Math.max(shine, join);
                colour = blend(colour, 0xFFFFFFFF, Math.max(shine * 0.8f, Math.max(join * 0.6f, 1 - since * 4)));
                faces = Stage.ALL;
            });
        }
        stage.still();
        roar(stage, from[0], from[1], from[2], t, BREAK, BREAK + 0.3f, 80, 0xFFC0FFF8);
        shock(stage, t, BREAK, 1, 110, 16, 0xFFB0FFF4);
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

    private void shard(Stage stage, float t) {
        if (t < WHOLE - 0.05f) return;
        float size = 1.06f * pop(t, WHOLE - 0.05f, WHOLE + 0.35f);
        stage.place(0, HIGH + sin(t * 1.8) * 0.8f, 0, t < OUT ? t * 0.9f : OUT * 0.9f, 0, 0.16f, size);
        float beat = 0.5f + 0.5f * sin(t * 4);
        show(stage, shard, 0.3f, i -> {
            boolean light = (colour >> 16 & 255) > 80;
            if (light) {
                glow = 0.9f;
                colour = blend(colour, 0xFFF0FFFF, 0.15f + 0.3f * beat);
            }
            float run = clamp(1 - Math.abs(shard.y[i] + shard.x[i] - ((t - WHOLE) * 34 % 90 - 30)) / 3);
            colour = blend(colour, 0xFFFFFFFF, run * 0.7f);
            float since = t - OUT - 0.32f;
            if (since <= 0) return;
            // Cut into strips that slide off each other.
            int strip = Math.floorDiv(shard.y[i] + Math.round(shard.x[i] * 0.8f) + 18, 7);
            x += (strip % 2 == 0 ? 1 : -1) * quick(since, 0, 0.35f) * 7 + since * 5 * (hash(strip, 1, 1) - 0.5f);
            y -= 34 * Math.max(0, since - 0.12f * strip) * Math.max(0, since - 0.12f * strip);
            faces = Stage.ALL;
            half *= 1 - smooth(since, 0.7f, 1.3f);
        });
        stage.still();
        // Some pieces stay around it.
        float near = smooth(t, WHOLE, WHOLE + 0.6f) * (1 - smooth(t, OUT, OUT + 0.4f));
        for (int i = 0; i < 16; i++) {
            float angle = (float) Math.TAU * i / 16 + t * 0.7f;
            float far = 17 + 7 * hash(i, 1, 64);
            stage.place(cos(angle) * far, HIGH + 15 * (hash(i, 2, 64) - 0.5f) + 1.5f * sin(t * 2 + i), sin(angle) * far, t * (1 + hash(i, 3, 64)), t * 0.8f + i, 0, near * (0.7f + 0.8f * hash(i, 4, 64)));
            float shine = Math.abs(cos(t * (1 + hash(i, 3, 64)) + 0.5));
            int colour = blend(0xFF0E6668, 0xFFD0FFFA, shine * shine * shine);
            stage.triangle(stage.solid, -1.4f, -1, 0, 1.2f, -0.6f, 0, 0.1f, 2, 0, colour, colour, 0xFF9CFFF4);
        }
        stage.still();
        stage.glow(stage.light, 0, HIGH, 8, 22, alpha(0xFF30E8E0, 0.22f * near * (0.7f + 0.3f * beat)));
    }

    @Override
    public List<Cue> cues() {
        List<Cue> cues = battle();
        cues.addAll(List.of(cue(BREAK - 0.5, SoundEvents.GLASS_HIT, 1, 0.6), cue(BREAK, SoundEvents.GENERIC_EXPLODE, 0.9, 1.2), cue(BREAK, SoundEvents.SHIELD_BREAK, 1, 0.6), cue(BREAK, SoundEvents.GLASS_BREAK, 1, 0.6), cue(BREAK + 0.06, SoundEvents.GLASS_BREAK, 0.8, 0.9),
            cue(BREAK + 0.5, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.6), cue(BREAK + 0.9, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.8), cue(JOIN, SoundEvents.TRIDENT_RETURN, 1, 0.6), cue(JOIN + 0.4, SoundEvents.ZOMBIE_AMBIENT, 1, 0.9), cue(WHOLE, SoundEvents.ANVIL_LAND, 0.5, 1.5),
            cue(WHOLE, SoundEvents.BEACON_POWER_SELECT, 1, 0.7), cue(TITLE, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.2), cue(OUT, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.8), cue(OUT + 0.16, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.95),
            cue(OUT + 0.32, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.1), cue(OUT + 0.36, SoundEvents.GLASS_BREAK, 1, 0.7)));
        return cues;
    }
}
