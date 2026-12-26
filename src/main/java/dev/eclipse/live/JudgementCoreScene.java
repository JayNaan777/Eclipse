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
import java.util.Map;
import net.minecraft.sounds.SoundEvents;

/** Golden scales weigh back and forth until a beam from above breaks them, and the core is left. */
final class JudgementCoreScene extends Film {
    private static final float WEIGH = 0.9f;
    private static final float STRIKE = 3.1f;
    private static final float CORE = 3.6f;
    private static final float TITLE = 4.9f;
    private static final float OUT = 8.4f;
    private static final float SHUT = 9.3f;
    private static final float END = 10.6f;
    private static final float HIGH = 25;
    private static final int LIGHT = 0xFFFFF0C0;
    private static final int VIOLET = 0xFFB46CFF;

    private final Voxels post = new Voxels();
    private final Voxels beam = new Voxels();
    private final Voxels pan = new Voxels();
    private final Voxels heart = new Voxels();
    private final Voxels feather = new Voxels();
    private final Voxels core = new Voxels();
    private final Voxels[] rings = {new Voxels(), new Voxels(), new Voxels()};

    JudgementCoreScene() {
        Voxels.Paint gold = (x, y, z) -> bright(hash(x, y, z) < 0.12f ? 0xFFFFF0A8 : 0xFFE3A92E, 0.78f + 0.36f * hash(x, z, y));
        Voxels.Paint dark = (x, y, z) -> bright(0xFFA8701C, 0.8f + 0.4f * hash(x, y, z));
        post.box(-9, 0, -5, 9, 1, 5, dark).box(-6, 2, -4, 6, 3, 4, gold).box(-1, 4, -1, 1, 37, 1, gold).box(-2, 14, -2, 2, 15, 2, dark).box(-2, 28, -2, 2, 29, 2, dark).ball(0, 39, 0, 2.6f, 2.6f, 2.6f, gold).done();
        beam.bar(-21, 0, 0, 0, 1.5f, 0, 0.7f, 1.4f, gold).bar(21, 0, 0, 0, 1.5f, 0, 0.7f, 1.4f, gold).box(-22, -1, -1, -21, 1, 1, dark).box(21, -1, -1, 22, 1, 1, dark).done();
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            float far = (float) Math.sqrt(x * x + z * z);
            if (far <= 7.3f) pan.put(x, far > 6 ? -15 : far > 4 ? -16 : -17, z, gold.at(x, 0, z));
        }
        for (int i = 0; i < 3; i++) pan.bar(0, -1, 0, 6.4f * cos(i * Math.TAU / 3 + 0.5), -15, 6.4f * sin(i * Math.TAU / 3 + 0.5), 0.5f, 0.5f, dark);
        pan.done();
        heart.picture(3, java.util.Map.of('r', 0xFF8A1830, 'd', 0xFF4E0C1E, 'l', 0xFFD04860), ".rr.rr.", "rllrrrd", "rlrrrrd", "rrrrrdd", ".rrrdd.", "..rdd..", "...d...").done();
        feather.bar(-3, -4, 0, 3, 5, 0, 0.5f, 0.5f, Voxels.plain(0xFFD9C8F0));
        for (int i = 0; i < 9; i++) feather.bar(-2 + i * 0.6f, -2 + i * 0.85f, 0, -5 + i * 0.75f, 1 + i * 0.7f, 0, 0.6f, 0.5f, Voxels.plain(0xFFFFFFFF)).bar(-2 + i * 0.6f, -2 + i * 0.85f, 0, 1 + i * 0.55f, -2.5f + i * 0.9f, 0, 0.6f, 0.5f, Voxels.plain(0xFFE4DCF4));
        feather.done();
        core.ball(0, 0, 0, 8.4f, 8.4f, 8.4f, (x, y, z) -> {
            float vein = Math.abs(noise(x * 0.24f + 40, y * 0.24f + 40, z * 0.24f + 40) - 0.5f);
            return vein < 0.045f ? 0xFFFFFFFF : bright(blend(0xFF3A1470, 0xFF7A3AD0, noise(x * 0.4f + 9, y * 0.4f + 9, z * 0.4f + 9)), 0.8f + 0.35f * hash(x, y, z));
        }).done();
        for (int ring = 0; ring < 3; ring++) {
            float wide = 13.5f + ring * 4;
            int count = (int) (wide * 7);
            for (int i = 0; i < count; i++) {
                float angle = (float) Math.TAU * i / count;
                boolean sign = (int) (angle * 12 / Math.TAU * 2) % 4 == 0;
                for (int deep = -1; deep <= 1; deep++) {
                    int px = Math.round(cos(angle) * wide);
                    int py = Math.round(sin(angle) * wide);
                    if (!rings[ring].has(px, py, deep)) rings[ring].put(px, py, deep, deep == 0 && sign ? 0xFFFFFFFF : bright(ring == 1 ? 0xFFE8E2F4 : 0xFFE3A92E, 0.8f + 0.3f * hash(px, py, deep)));
                }
            }
            rings[ring].done();
        }
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float shown = open(stage, t, mix(-0.4f, 0.35f, smooth(t, 0, END)), 0.12f, mix(98, 92, smooth(t, STRIKE, TITLE)), mix(20, 21, smooth(t, STRIKE, TITLE)), 0.026f * kick(t, STRIKE, 4) + 0.012f * kick(t, SHUT, 6));
        shadow(stage, 46, shown);
        float held = smooth(t, STRIKE, CORE + 0.4f) * (1 - smooth(t, OUT, SHUT));
        motes(stage, stage.light, t, 70, 0.05f, 0.24f, alpha(blend(0xFFFFD880, VIOLET, held), 0.5f * shown));
        stage.glow(stage.lightBehind, 0, HIGH, -12, 48, alpha(blend(0xFFB07820, 0xFF7A34E0, held), (0.3f + 0.2f * held) * shown));
        stage.rays(0, HIGH, -14, 66 * smooth(t, CORE + 0.6f, TITLE) * (1 - smooth(t, OUT, OUT + 0.5f)), t * 0.12f, alpha(0xFFD0A8FF, 0.2f));
        scales(stage, t);
        beamOfLight(stage, t);
        core(stage, t);
        shock(stage, t, STRIKE, 0.9f, 90, 16, LIGHT);
        burst(stage, 0, 4, 0, t - STRIKE, 1, 130, 130, 20, 0.8f, 0xFFFFFFFF, 0xFFE09A20, 1);
        burst(stage, 0, HIGH, 0, t - SHUT, 1, 130, 110, 6, 0.7f, 0xFFFFFFFF, 0xFF8A3CF0, 2);
        stage.flash(alpha(0xFFFFFAE8, 0.75f * kick(t, STRIKE, 6) + 0.5f * kick(t, SHUT, 7)));
        title(stage, label, "JUDGEMENT CORE", t, TITLE, OUT + 0.3f, 0xFFFFF4D0, 0xFFA45CF0, Leave.CUT);
    }

    private static float tilt(float t) {
        return 0.36f * sin((t - WEIGH) * 4.4) * smooth(t, WEIGH, WEIGH + 0.3f) * (1 - smooth(t, 2.1f, STRIKE - 0.2f));
    }

    private void scales(Stage stage, float t) {
        float since = t - STRIKE;
        if (since > 1.5f) return;
        float tilt = tilt(t);
        float up = pop(t, 0.1f, 0.7f);
        part(stage, post, 0, 0, 0, up, since, 0, 1);
        part(stage, beam, 0, 37 * up, tilt, up, since, 0, 2);
        for (int side = -1; side <= 1; side += 2) {
            float px = side * 21 * cos(tilt) * up;
            float py = 37 * up + side * 21 * sin(tilt) * up;
            float swing = -0.35f * (tilt(t) - tilt(t - 0.12f));
            part(stage, pan, px, py, swing, up, since, 0, 3 + side);
            // A dark heart against a feather.
            float laid = pop(t, 0.7f, 1);
            part(stage, side < 0 ? heart : feather, px, py - 11 * up, swing, laid * (side < 0 ? 0.95f : 0.85f), since, 0.25f, 8 + side);
        }
        stage.still();
    }

    /** One piece, in one place, until the beam breaks everything. */
    private void part(Stage stage, Voxels model, float px, float py, float roll, float size, float since, float light, int seed) {
        stage.place(px, py, 0, 0, 0, roll, size);
        show(stage, model, light, i -> {
            if (since <= 0) return;
            if (model.faces[i] == 0) half = 0;
            faces = Stage.ALL;
            float wx = x + px;
            x += since * (wx * 1.1f + 46 * (hash(i, 1, seed) - 0.5f));
            z += since * 60 * (hash(i, 2, seed) - 0.5f);
            y = Math.max(-py, y + since * 46 * hash(i, 3, seed) - 48 * since * since);
            glow = Math.max(light, 1 - since * 2.5f);
            colour = blend(0xFFFFF8D8, colour, clamp(since * 3));
            half *= 1 - smooth(since, 0.8f, 1.5f);
        });
    }

    /** Thin at first, then as wide as the scales. */
    private static void beamOfLight(Stage stage, float t) {
        float aim = smooth(t, STRIKE - 0.7f, STRIKE - 0.1f) * (1 - smooth(t, STRIKE, STRIKE + 0.05f));
        float hit = quick(t, STRIKE - 0.02f, STRIKE + 0.12f) * (1 - smooth(t, STRIKE + 0.35f, STRIKE + 0.95f));
        float shut = quick(t, SHUT - 0.05f, SHUT + 0.1f) * (1 - smooth(t, SHUT + 0.15f, SHUT + 0.7f));
        float wide = 0.4f * aim + 13 * hit * (1 + 0.06f * sin(t * 50)) + 2.4f * shut;
        if (wide <= 0.01f) return;
        float share = Math.max(aim * 0.7f, Math.max(hit, shut));
        int outer = alpha(shut > 0 ? VIOLET : 0xFFFFC860, 0.35f * share);
        int inner = alpha(0xFFFFFFFF, 0.85f * share);
        float low = shut > 0 ? -40 : 0;
        stage.line(stage.light, 0, low, 0, 0, 110, 0, wide * 1.7f, wide * 2.2f, outer, outer);
        stage.line(stage.light, 0, low, 0, 0, 110, 0, wide * 0.55f, wide * 0.7f, inner, inner);
        if (shut <= 0) stage.wave(stage.light, 0.1f, wide * 1.3f, 5 + wide * 0.5f, alpha(LIGHT, 0.7f * share));
    }

    private void core(Stage stage, float t) {
        if (t < STRIKE + 0.3f || t > SHUT) return;
        float close = slow(t, OUT + 0.3f, SHUT);
        float size = pop(t, STRIKE + 0.3f, CORE + 0.2f) * (1 - 0.92f * close);
        float beat = kick((t * 1.1f) % 1, 0, 5);
        float py = HIGH + sin(t * 1.7) * 0.7f * (1 - close);
        stage.glow(stage.lightBehind, 0, py, -2, 24 * size, alpha(0xFFD8A8FF, 0.4f + 0.3f * beat));
        stage.place(0, py, 0, t * 0.7f, 0.3f, 0, 1.08f * size * (1 + 0.04f * beat));
        show(stage, core, 0.3f, i -> {
            if (colour == 0xFFFFFFFF) {
                glow = 1;
                colour = blend(0xFFC890FF, 0xFFFFFFFF, 0.4f + 0.6f * beat);
            }
        });
        for (int ring = 0; ring < 3; ring++) {
            float in = pop(t, CORE + ring * 0.2f, CORE + 0.5f + ring * 0.2f);
            float flat = smooth(t, OUT - 0.2f, OUT + 0.45f);
            // Each turns around another axis; in the end all lie in one plane.
            float yaw = ring == 1 ? 0.5f + 0.4f * sin(t) : t * (1.1f + ring * 0.25f);
            float pitch = ring == 0 ? 0.35f : ring == 1 ? t * 1.5f : 1.1f;
            stage.place(0, py, 0, mix(yaw % (float) Math.TAU, 0, flat), mix(pitch % (float) Math.TAU, (float) Math.PI / 2, flat), t * (ring - 1) * 0.5f, 1.02f * in * (1 - 0.97f * close));
            show(stage, rings[ring], 0.2f, i -> {
                if (colour != 0xFFFFFFFF) return;
                glow = 1;
                colour = blend(0xFFB46CFF, 0xFFFFFFFF, 0.5f + 0.5f * sin(t * 5 + i * 0.05f));
            });
        }
        stage.still();
        stage.glow(stage.light, 0, py, 8, 16 * size, alpha(0xFFC890FF, 0.2f + 0.3f * beat + 0.5f * close));
    }

    @Override
    public List<Cue> cues() {
        return List.of(cue(0.2, SoundEvents.CHAIN_PLACE, 1, 0.8), cue(0.8, SoundEvents.CHAIN_STEP, 1, 0.9), cue(WEIGH + 0.4, SoundEvents.CHAIN_HIT, 1, 0.8), cue(WEIGH + 1.1, SoundEvents.CHAIN_HIT, 1, 1), cue(STRIKE - 0.7, SoundEvents.BEACON_POWER_SELECT, 1, 0.8),
            cue(STRIKE, SoundEvents.LIGHTNING_BOLT_THUNDER, 1, 1.2), cue(STRIKE, SoundEvents.LIGHTNING_BOLT_IMPACT, 1, 0.8), cue(STRIKE + 0.1, SoundEvents.CHAIN_BREAK, 1, 0.6), cue(STRIKE + 0.7, SoundEvents.CHAIN_FALL, 1, 0.8),
            cue(CORE + 0.1, SoundEvents.BEACON_ACTIVATE, 1, 1.1), cue(CORE + 0.4, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.7), cue(CORE + 0.6, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.9), cue(CORE + 0.8, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.2),
            cue(TITLE, SoundEvents.BELL_RESONATE, 1, 0.9), cue(TITLE, SoundEvents.BELL_BLOCK, 1, 0.7), cue(OUT, SoundEvents.BEACON_DEACTIVATE, 1, 1.3), cue(SHUT, SoundEvents.TRIDENT_THUNDER, 0.7, 1.4));
    }
}
