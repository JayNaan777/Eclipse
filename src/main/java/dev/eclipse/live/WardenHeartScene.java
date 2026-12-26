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

/** An axe comes down on the Atoned Horror, and pulls out his heart. It still beats. */
final class WardenHeartScene extends HorrorFilm {
    private static final float STRIKE = 2.1f;
    private static final float PULL = 3.3f;
    private static final float LAND = 4.35f;
    private static final float TITLE = 5;
    private static final float OUT = 8.9f;
    private static final float END = 11;
    private static final int BLOOD = 0xFF8E0A18;
    /** How far under the axe's middle the heart hangs on its edge. */
    private static final float UNDER = -14.5f;

    private final Voxels heart = new Voxels();

    // Where the axe is.
    private float axeX;
    private float axeY;
    private float axeZ;
    private float axePitch;
    private float axeRoll;

    WardenHeartScene() {
        for (int x = -12; x <= 12; x++) {
            for (int y = -12; y <= 13; y++) {
                for (int z = -8; z <= 8; z++) {
                    float a = x / 9.6f;
                    float b = (y + 1) / 9.6f;
                    float c = z / 8.6f;
                    float round = a * a + 2.25f * c * c + b * b - 1;
                    if (round * round * round - (a * a + 0.1125f * c * c) * b * b * b <= 0) heart.put(x, y, z, flesh(x, y, z));
                }
            }
        }
        heart.bar(2.5f, 7, 0, 3.5f, 13, 0, 2.2f, 1.7f, Voxels.plain(0xFFB4303A)).bar(3.5f, 13, 0, 8, 14.5f, 0, 1.7f, 1.4f, Voxels.plain(0xFFB4303A));
        heart.bar(-3.5f, 7, -1, -5, 13, -1, 1.7f, 1.3f, Voxels.plain(0xFF5A3A78)).done();
    }

    private static int flesh(int x, int y, int z) {
        float vein = Math.abs(noise(x * 0.21f + 9, y * 0.21f + 9, z * 0.21f + 9) - 0.5f);
        int red = blend(0xFF6E0E1C, 0xFFD2303C, clamp(0.45f + y * 0.03f + z * 0.05f - x * 0.02f));
        return vein < 0.035f ? 0xFFFFC24A : bright(red, vein < 0.07f ? 0.75f : 0.94f + 0.12f * hash(x, y, z));
    }

    /** Two thumps, once a second. */
    private static float thump(float t) {
        if (t < 0.4f || t > OUT) return 0;
        float since = (t - 0.3f) % 1;
        return kick(since, 0, 9) + 0.75f * kick(since, 0.27f, 9);
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float beat = thump(t);
        float shown = open(stage, t, mix(0.4f, -0.2f, smooth(t, 0, TITLE)) + 0.25f * smooth(t, TITLE, END), 0.14f, 92 - 14 * smooth(t, 0.8f, STRIKE) + 8 * smooth(t, PULL, TITLE), 22, 0.028f * kick(t, STRIKE, 5) + 0.014f * kick(t, PULL, 6) + 0.012f * kick(t, LAND, 7) + 0.002f * beat);
        shadow(stage, 60, shown);
        graves(stage, t, shown);
        float out = smooth(t, PULL, PULL + 0.9f);
        float alive = 1 - smooth(t, OUT, OUT + 0.6f);
        stage.glow(stage.lightBehind, 0, 27, -12, 46 + 8 * beat, alpha(0xFFC01424, (0.16f + 0.3f * out * (0.6f + 0.4f * beat)) * shown * alive));
        stage.rays(0, 26, -12, 60 * smooth(t, TITLE - 0.4f, TITLE) * alive, t * 0.1f, alpha(0xFFFF5048, 0.14f));
        puddle(stage, t);
        victim(stage, t);
        swing(t);
        axeAndHeart(stage, t, beat, out);
        blood(stage, t, out);
        stage.flash(alpha(0xFFFFC8B0, 0.55f * kick(t, STRIKE, 10)));
        title(stage, label, "WARDEN HEART", t, TITLE, OUT, 0xFFFFD98A, 0xFFC4182A, Leave.FALL);
    }

    /** He lifts his own axe, but yours is faster. Later he goes over backwards. */
    private void victim(Stage stage, float t) {
        float hit = smooth(t, STRIKE, STRIKE + 0.12f);
        float fall = slow(t, PULL + 0.15f, LAND);
        float bounce = 0.09f * kick(t, LAND, 5) * Math.abs(sin((t - LAND) * 9));
        horror.z = -6 - 3 * smooth(t, PULL, LAND);
        horror.x = -3 - 7 * smooth(t, PULL, LAND);
        horror.size = 1.3f;
        horror.yaw = 0.12f * sin(t * 1.2) * (1 - hit);
        horror.lean = 0.05f * sin(t * 2) * (1 - hit) + 0.2f * kick(t, STRIKE, 3) + 0.05f * hit * sin(t * 16) * (1 - out(t)) + 0.24f * smooth(t, PULL - 0.35f, PULL) * (1 - smooth(t, PULL, PULL + 0.2f)) - (1.5708f - bounce) * fall;
        horror.y = 4 * fall;
        horror.strong = along(t, 0, -1.45f, 1, -1.5f, 1.8f, -2.75f, STRIKE, -2.8f, STRIKE + 0.4f, -0.7f, PULL, -0.5f, PULL + 0.4f, -1.5f, LAND, -2.6f);
        horror.weak = along(t, 0, -1.5f, 1.8f, -1.3f, STRIKE + 0.2f, -1.7f, PULL, -1.2f, PULL + 0.4f, -1.6f, LAND, -2.7f);
        horror.nod = along(t, 0, 0.05f, 1.8f, -0.2f, STRIKE, -0.25f, STRIKE + 0.15f, 0.5f, PULL, 0.35f, PULL + 0.3f, -0.4f, LAND, 0);
        horror.stride = 0.3f * sin(t * 4) * (1 - hit) * smooth(t, 0.4f, 1) + 0.25f * fall;
        horror.shade = 1 - 0.3f * smooth(t, LAND, TITLE);
        horror.shown = 1 - smooth(t, OUT + 0.4f, OUT + 1.2f);
        draw(stage, horror);
        hand(stage, horror);
        axe(stage, hisAxe, t, horror.shade, i -> colour = alpha(colour, horror.shown));
        stage.still();
        // The hole it leaves in his chest.
        if (t > STRIKE && fall < 0.9f) {
            stage.place(horror.x, horror.y, horror.z, horror.yaw, horror.lean, 0, horror.size);
            float wide = 1 + 2.6f * out(t);
            for (int gx = -4; gx <= 4; gx++) for (int gy = -4; gy <= 4; gy++) {
                float far = (float) Math.sqrt(gx * gx + gy * gy * 0.7f) + 0.8f * hash(gx, gy, 5);
                if (far < wide + 1) stage.cube(gx, 18.5f + gy, 2.6f, 0.52f, 0, far < wide ? 0xFF1C0206 : BLOOD, 0, Stage.ALL);
            }
            stage.still();
        }
    }

    private static float out(float t) {
        return smooth(t, PULL, PULL + 0.9f);
    }

    /** From above into his chest, two tugs, then out and up to you. */
    private void swing(float t) {
        float down = slow(t, STRIKE - 0.45f, STRIKE);
        float out = quick(t, PULL, PULL + 1);
        float tug = kick(t, 2.65f, 6) * sin((t - 2.65f) * 20) + kick(t, 3, 6) * sin((t - 3) * 20);
        float leave = slow(t, OUT + 0.6f, END - 0.3f);
        axeX = mix(mix(22, 3, down), 3, out) + 40 * leave;
        axeY = mix(mix(84, 33, down), 45.5f + 0.8f * sin(t * 1.6), out) + 0.8f * tug + 30 * leave;
        axeZ = mix(mix(40, 8, down), 12, out) + 1.2f * tug;
        axePitch = mix(mix(-1.3f, 0.85f, down), 0.06f * sin(t * 1.3), out) + 0.08f * tug;
        axeRoll = mix(mix(-0.7f, 0.12f, down), 0.22f + 0.05f * sin(t * 1.1), out);
    }

    private void axeAndHeart(Stage stage, float t, float beat, float out) {
        if (t < STRIKE - 0.5f) return;
        float red = smooth(t, STRIKE, STRIKE + 0.05f);
        stage.place(axeX, axeY, axeZ, -0.5f, axePitch, axeRoll, 1.25f);
        axe(stage, yourAxe, t, 1, i -> {
            // Blood on the edge, with drips up to the middle.
            if (yourAxe.y[i] < -9.5f + 4.5f * hash(yourAxe.x[i], 1, 1)) colour = blend(colour, BLOOD, 0.85f * red);
        });
        if (t > PULL) {
            stage.join(0, UNDER, 0, 0.5f + 0.35f * sin(t * 0.9), 0, -axeRoll, 0.62f * mix(0.45f, 1, out) * (1 + 0.1f * beat));
            show(stage, heart, 0.22f + 0.3f * beat, i -> {
                if ((colour >> 8 & 255) > 120) {
                    colour = blend(0xFF8A2A22, 0xFFFFE08A, clamp(beat));
                    glow = 0.8f;
                }
                // Split where the edge is in it.
                if (heart.y[i] > 3 && Math.abs(heart.z[i]) < 2) colour = 0xFF3A0410;
                if (heart.y[i] < -6 + 5 * hash(heart.x[i], 2, heart.z[i])) colour = blend(colour, BLOOD, 0.6f);
                float gone = t - OUT - 0.2f - 0.75f * (1 - (heart.y[i] + 13) / 28f) - 0.25f * hash(i, 3, 3);
                if (gone <= 0) return;
                faces = Stage.ALL;
                x += cos(i) * 22 * hash(i, 2, 3) * gone;
                y -= 40 * gone * gone;
                z += sin(i) * 22 * hash(i, 2, 3) * gone;
                colour = blend(colour, BLOOD, clamp(gone * 4));
                half *= heart.faces[i] == 0 ? 0 : 1 - smooth(gone, 0.35f, 0.9f);
            });
        }
        stage.still();
    }

    private static void drop(Stage stage, float px, float py, float pz, float size, float share) {
        stage.cube(px, py, pz, size, 0, bright(0xFFB01020, 0.75f + 0.4f * share), 0.25f, Stage.ALL);
    }

    private void blood(Stage stage, float t, float out) {
        // It sprays when he is hit, and when the heart comes out.
        for (int i = 0; i < 150; i++) {
            boolean first = i < 70;
            float since = t - (first ? STRIKE : PULL + 0.25f * hash(i, 9, 60));
            if (since <= 0 || since > 1.6f) continue;
            float angle = (float) Math.TAU * hash(i, 1, 60);
            float speed = 8 + 30 * hash(i, 2, 60);
            float py = 25 + since * 30 * hash(i, 3, 60) - 44 * since * since;
            drop(stage, cos(angle) * speed * since, Math.max(0.3f, py), 2 + Math.abs(sin(angle)) * speed * since, (0.35f + 0.6f * hash(i, 4, 60)) * (1 - smooth(since, 1.1f, 1.6f)), hash(i, 5, 60));
        }
        if (out <= 0 || t > OUT + 0.8f) return;
        // Then it drips, most of all after each beat.
        float low = axeY + UNDER * 1.25f - 9;
        for (int i = 0; i < 26; i++) {
            float every = 1 + (i % 3) * 0.02f;
            float since = (t - 0.35f - 0.5f * hash(i, 6, 60) * hash(i, 7, 60)) % every;
            if (t - since < PULL + 0.5f || t - since > OUT) continue;
            float px = axeX + 8 * (hash(i, 8, 60) - 0.5f);
            float pz = axeZ + 6 * (hash(i, 10, 60) - 0.5f);
            float py = low + 5 * Math.abs(px - axeX) / 4 - 46 * since * since;
            float size = 0.4f + 0.45f * hash(i, 11, 60);
            if (py > 0.3f) {
                drop(stage, px, py, pz, size, 0.6f);
                drop(stage, px, py + size * 1.7f, pz, size * 0.55f, 0.6f);
            } else {
                float splash = since - (float) Math.sqrt(Math.max(0, low + 5 * Math.abs(px - axeX) / 4) / 46);
                if (splash < 0.3f) for (int bit = 0; bit < 3; bit++) drop(stage, px + 9 * splash * cos(bit * 2.1 + i), 0.4f + 5 * splash - 18 * splash * splash, pz + 9 * splash * sin(bit * 2.1 + i), 0.3f, 1);
            }
        }
    }

    private static void puddle(Stage stage, float t) {
        float wide = 11 * smooth(t, PULL + 0.8f, OUT) + 5 * smooth(t, OUT, OUT + 1);
        float left = 1 - smooth(t, OUT + 1, END - 0.4f);
        if (wide <= 0) return;
        for (int gx = -18; gx <= 18; gx++) for (int gz = -12; gz <= 12; gz++) {
            float far = (float) Math.sqrt(gx * gx + gz * gz * 1.8f) + 4 * noise(gx * 0.3f + 40, 1, gz * 0.3f + 40);
            if (far < wide) stage.cube(gx + 1, -0.35f, gz + 12, 0.51f, 0, alpha(blend(0xFF5E0610, 0xFFA01020, clamp((wide - far) * 0.2f)), left), 0.2f + 0.3f * clamp(sin(far - t * 6)), 4);
        }
    }

    @Override
    public List<Cue> cues() {
        List<Cue> cues = new ArrayList<>(List.of(cue(0.3, SoundEvents.ZOMBIE_AMBIENT, 1, 0.6), cue(1.3, SoundEvents.ZOMBIE_AMBIENT, 1, 0.75), cue(STRIKE - 0.25, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.6), cue(STRIKE, SoundEvents.PLAYER_ATTACK_CRIT, 1, 0.6),
            cue(STRIKE, SoundEvents.ZOMBIE_HURT, 1, 0.6), cue(STRIKE, SoundEvents.ANVIL_LAND, 0.3, 0.7), cue(2.65, SoundEvents.SLIME_SQUISH, 1, 0.6), cue(3, SoundEvents.SLIME_SQUISH, 1, 0.7), cue(PULL, SoundEvents.HONEY_BLOCK_BREAK, 1, 0.6),
            cue(PULL + 0.2, SoundEvents.ZOMBIE_DEATH, 1, 0.6), cue(LAND, SoundEvents.GENERIC_BIG_FALL, 1, 0.6), cue(TITLE, SoundEvents.TOTEM_USE, 0.4, 0.8), cue(OUT + 0.4, SoundEvents.SLIME_SQUISH, 1, 0.5)));
        for (float at = 1.3f; at < OUT; at++) cues.add(cue(at, SoundEvents.WARDEN_HEARTBEAT, at < PULL ? 0.5 : 1, 0.8));
        return cues;
    }
}
