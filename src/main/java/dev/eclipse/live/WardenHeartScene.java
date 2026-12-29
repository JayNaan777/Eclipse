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

/** Through your own eyes: you bring your axe down on the Atoned Horror and pull out his heart. It still beats. */
final class WardenHeartScene extends HorrorFilm {
    private static final float STRIKE = 2.1f;
    private static final float PULL = 3.3f;
    private static final float LAND = 4.35f;
    private static final float TITLE = 5;
    private static final float OUT = 8.9f;
    private static final float END = 11;
    private static final int BLOOD = 0xFF8E0A18;
    /** How far under the axe's middle the heart hangs on its edge. */
    private static final float UNDER = -13.5f;

    private final Voxels heart = Textures.head(Textures.WARDEN_HEART, 2);

    /** Your axe's head as you see it: to the right, up and away. In between it is in his chest. */
    private static final float[] RIGHT = {0, 12, 0.6f, 11, 1.2f, 11, STRIKE - 0.35f, 13};
    private static final float[] UP = {0, -12, 0.6f, 3, 1.2f, 3, STRIKE - 0.35f, 8};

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
        float shown = look(stage, t, 0.028f * kick(t, STRIKE, 5) + 0.014f * kick(t, PULL, 6) + 0.012f * kick(t, LAND, 7) + 0.002f * beat);
        graves(stage, t, shown);
        float out = out(t);
        float alive = 1 - smooth(t, OUT, OUT + 0.6f);
        float[] behind = seen(stage, 0, 2, 40);
        stage.glow(stage.lightBehind, behind[0], behind[1], behind[2], 30 + 5 * beat, alpha(0xFFC01424, (0.16f + 0.3f * out * (0.6f + 0.4f * beat)) * shown * alive));
        stage.rays(behind[0], behind[1], behind[2], 40 * smooth(t, TITLE - 0.4f, TITLE) * alive, t * 0.1f, alpha(0xFFFF5048, 0.14f));
        victim(stage, t, shown);
        puddle(stage, t);
        axeAndHeart(stage, t, beat, shown);
        stage.flash(alpha(0xFFFFC8B0, 0.55f * kick(t, STRIKE, 10)));
        title(stage, label, "WARDEN HEART", t, TITLE, OUT, 0xFFFFD98A, 0xFFC4182A, Leave.FALL);
    }

    /** He comes at you and lifts his own axe, but yours is faster. Later he goes over backwards. */
    @Override
    protected void pose(float t) {
        float hit = smooth(t, STRIKE, STRIKE + 0.12f);
        float fall = slow(t, PULL + 0.15f, LAND);
        float bounce = 0.09f * kick(t, LAND, 5) * Math.abs(sin((t - LAND) * 9));
        horror.z = along(t, 0, -44, 1.5f, 3, STRIKE, 5, PULL, 5, LAND, -26);
        horror.x = -1 - 5 * smooth(t, PULL, LAND);
        horror.yaw = 0.12f * sin(t * 1.2) * (1 - hit);
        horror.lean = 0.05f * sin(t * 2) * (1 - hit) - 0.2f * kick(t, STRIKE, 3) - 0.1f * hit + 0.05f * hit * sin(t * 16) * (1 - out(t)) + 0.2f * smooth(t, PULL - 0.35f, PULL) * (1 - smooth(t, PULL, PULL + 0.2f)) - (1.5708f - bounce) * fall;
        horror.y = 4 * fall;
        horror.strong = along(t, 0, -1.45f, 1, -1.5f, 1.8f, -2.75f, STRIKE, -2.8f, STRIKE + 0.4f, -0.7f, PULL, -0.5f, PULL + 0.4f, -1.5f, LAND, -2.6f);
        // Out of the way of your axe.
        horror.across = 0.2f - 1.1f * hit;
        horror.weak = along(t, 0, -1.5f, 1.5f, -1.2f, STRIKE, -0.4f, PULL, -0.3f, PULL + 0.4f, -1.6f, LAND, -2.7f);
        horror.nod = along(t, 0, 0.05f, 1.8f, -0.2f, STRIKE, -0.25f, STRIKE + 0.15f, -0.35f, PULL, 0.05f, PULL + 0.3f, -0.4f, LAND, 0);
        horror.stride = 0.5f * sin(horror.z * 0.3f) * (1 - hit) + 0.25f * fall;
        horror.shade = 1 - 0.3f * smooth(t, LAND, TITLE);
    }

    private void victim(Stage stage, float t, float shown) {
        pose(t);
        horror.shown = shown * (1 - smooth(t, OUT + 0.4f, OUT + 1.2f));
        draw(stage, horror);
        hand(stage, horror);
        axe(stage, hisAxe, t, horror.shade, i -> colour = alpha(colour, horror.shown));
        stage.still();
        // The hole it leaves in his chest.
        if (t > STRIKE && t < LAND) {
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

    /** Up, into his chest, two tugs, then out and in front of your eyes with the heart on its edge. */
    private void axeAndHeart(Stage stage, float t, float beat, float shown) {
        float[] chest = chest(stage, t);
        float down = slow(t, STRIKE - 0.35f, STRIKE);
        float pulled = quick(t, PULL, PULL + 1);
        float tug = kick(t, 2.65f, 6) * sin((t - 2.65f) * 20) + kick(t, 3, 6) * sin((t - 3) * 20);
        float leave = slow(t, OUT + 0.6f, END - 0.3f);
        float[] head = seen(stage, along(t, RIGHT), along(t, UP), 25);
        float[] hand = seen(stage, 17, -21, 15);
        float[] last = seen(stage, -2, 8.5f + 0.4f * sin(t * 1.6) - 30 * leave, 29);
        float[] lastHand = seen(stage, 16, 1.5f + 0.5f * sin(t * 1.1) - 36 * leave, 21);
        for (int axis = 0; axis < 3; axis++) {
            head[axis] = mix(mix(head[axis], chest[axis] + (axis == 0 ? -2.5f : axis == 1 ? 4 : 3 + 0.8f * tug), down), last[axis], pulled);
            hand[axis] = mix(hand[axis] + (axis == 2 ? 1.5f * tug : 0), lastHand[axis], pulled);
        }
        blood(stage, t, chest);
        float red = smooth(t, STRIKE, STRIKE + 0.05f);
        wield(stage, t, shown, head, hand, mix(mix(0.2f, 0.55f, down), 0.06f * sin(t * 1.3), pulled) + 0.08f * tug, i -> {
            // Blood on the edge, with drips up to the middle.
            if (yourAxe.y[i] < -9.5f + 4.5f * hash(yourAxe.x[i], 1, 1)) colour = blend(colour, BLOOD, 0.85f * red);
        });
        if (t > PULL) {
            stage.join(0, UNDER, 0, 0.5f + 0.35f * sin(t * 0.9), 0, 0, mix(0.45f, 0.8f, out(t)) * (1 + 0.1f * beat));
            show(stage, heart, 0.22f + 0.3f * beat, i -> {
                colour = blend(colour, 0xFFFF8A70, 0.25f * clamp(beat));
                // Split where the edge is in it.
                if (heart.y[i] > 5 && Math.abs(heart.z[i]) < 2) colour = 0xFF3A0410;
                if (heart.y[i] < -9 + 5 * hash(heart.x[i], 2, heart.z[i])) colour = blend(colour, BLOOD, 0.6f);
                float gone = t - OUT - 0.2f - 0.75f * (1 - (heart.y[i] + 9) / 18f) - 0.25f * hash(i, 3, 3);
                if (gone <= 0) return;
                faces = Stage.ALL;
                x += cos(i) * 22 * hash(i, 2, 3) * gone;
                y -= 40 * gone * gone;
                z += sin(i) * 22 * hash(i, 2, 3) * gone;
                colour = blend(colour, BLOOD, clamp(gone * 4));
                half *= heart.faces[i] == 0 ? 0 : 1 - smooth(gone, 0.35f, 0.9f);
            });
            float[] low = stage.world(0, -7, 0);
            stage.still();
            drips(stage, t, low);
        }
        stage.still();
    }

    private float[] chest(Stage stage, float t) {
        pose(t);
        stage.place(horror.x, horror.y, horror.z, horror.yaw, horror.lean, 0, horror.size);
        float[] at = stage.world(0, 19, 3);
        stage.still();
        return at;
    }

    private static void drop(Stage stage, float px, float py, float pz, float size, float share) {
        stage.cube(px, py, pz, size, 0, bright(0xFFB01020, 0.75f + 0.4f * share), 0.25f, Stage.ALL);
    }

    /** It sprays when he is hit, and when the heart comes out. */
    private static void blood(Stage stage, float t, float[] chest) {
        for (int i = 0; i < 150; i++) {
            boolean first = i < 70;
            float since = t - (first ? STRIKE : PULL + 0.25f * hash(i, 9, 60));
            if (since <= 0 || since > 1.6f) continue;
            float angle = (float) Math.TAU * hash(i, 1, 60);
            float speed = 8 + 22 * hash(i, 2, 60);
            float py = chest[1] + since * 30 * hash(i, 3, 60) - 44 * since * since;
            drop(stage, chest[0] + cos(angle) * speed * since, Math.max(0.3f, py), chest[2] + 2 + Math.abs(sin(angle)) * speed * 0.6f * since, (0.25f + 0.4f * hash(i, 4, 60)) * (1 - smooth(since, 1.1f, 1.6f)), hash(i, 5, 60));
        }
    }

    /** It drips from the heart, most of all after each beat. */
    private static void drips(Stage stage, float t, float[] low) {
        if (t > OUT + 0.8f) return;
        for (int i = 0; i < 26; i++) {
            float every = 1 + (i % 3) * 0.02f;
            float since = (t - 0.35f - 0.5f * hash(i, 6, 60) * hash(i, 7, 60)) % every;
            if (t - since < PULL + 0.5f || t - since > OUT) continue;
            float px = low[0] + 5 * (hash(i, 8, 60) - 0.5f);
            float py = low[1] + 0.8f * Math.abs(px - low[0]) - 46 * since * since;
            float size = 0.22f + 0.24f * hash(i, 11, 60);
            drop(stage, px, py, low[2] + 4 * (hash(i, 10, 60) - 0.5f), size, 0.6f);
            drop(stage, px, py + size * 1.7f, low[2] + 4 * (hash(i, 10, 60) - 0.5f), size * 0.55f, 0.6f);
        }
    }

    /** Under him. */
    private static void puddle(Stage stage, float t) {
        float wide = 11 * smooth(t, PULL + 0.8f, OUT) + 5 * smooth(t, OUT, OUT + 1);
        float left = 1 - smooth(t, OUT + 1, END - 0.4f);
        if (wide <= 0) return;
        for (int gx = -18; gx <= 18; gx++) for (int gz = -12; gz <= 12; gz++) {
            float far = (float) Math.sqrt(gx * gx + gz * gz * 1.8f) + 4 * noise(gx * 0.3f + 40, 1, gz * 0.3f + 40);
            if (far < wide) stage.cube(gx - 4, 0.6f, gz - 34, 0.51f, 0, alpha(blend(0xFF5E0610, 0xFFA01020, clamp((wide - far) * 0.2f)), left), 0.2f + 0.3f * clamp(sin(far - t * 6)), 4);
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
