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

/** One hit shatters the Wormhole Core, the ground bends into the hole it leaves, and out of that rises the Void Core. */
final class VoidCoreScene extends WormholeFilm {
    private static final float HIT = 1.75f;
    /** The pieces hang in the air until now, and then fall into the hole. */
    private static final float WELL = 2.75f;
    private static final float RISE = 4.9f;
    private static final float TITLE = 6.3f;
    private static final float OUT = 9.7f;
    private static final float SHUT = 10.7f;
    private static final float END = 12;
    private static final float HIGH = 23;
    private static final float WIDE = 48;
    private static final int GRAINS = 1900;

    private final Voxels pickaxe = pickaxe();
    private final Voxels hole = Textures.flat(Textures.game("item/heart_of_the_sea"), 2);
    private final Voxels[] spikes = new Voxels[9];

    VoidCoreScene() {
        for (int i = 0; i < spikes.length; i++) {
            float tall = 9 + 15 * hash(i, 1, 90);
            float lean = 5 * (hash(i, 2, 90) - 0.5f);
            spikes[i] = new Voxels().bar(0, -2, 0, lean, tall, lean * 0.5f, 2.4f, 0.5f, (x, y, z) -> bright(blend(0xFF3B2368, 0xFFB98CFF, clamp(y / tall)), 0.75f + 0.45f * hash(x, y, z)))
                .bar(2, -1, 1, 5, tall * 0.45f, 2, 1.6f, 0.5f, (x, y, z) -> bright(0xFF6A46AE, 0.75f + 0.45f * hash(x, y, z))).done();
        }
    }

    static Voxels pickaxe() {
        return new Voxels().picture(2, Map.of('d', 0xFF35E0D0, 'l', 0xFFB4FFF4, 'k', 0xFF138F88, 's', 0xFF7A5230, 'b', 0xFF553618),
            "...lldd......", ".....lddd....", "........ddd..", ".........dsd.", "........ssdd.", ".......sb.ddl", "......sb...dl", ".....sb....dl", "....sb.....dd", "...sb......kd", "..sb........k", ".sb..........", "sb...........").done();
    }

    @Override
    public float length() {
        return END;
    }

    /** How deep the ground is bent, from 0 to 1. It springs back when the core comes out. */
    private static float bent(float t) {
        return slow(t, WELL - 0.2f, RISE - 0.5f) * (1 - quick(t, RISE, RISE + 0.35f));
    }

    private static float deep(float far, float bent) {
        return 46 * bent / (1 + far * far / 110);
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float bent = bent(t);
        float over = smooth(t, WELL, RISE - 0.6f) * (1 - smooth(t, RISE, RISE + 1));
        float shake = 0.022f * kick(t, HIT, 6) + 0.006f * bent + 0.032f * kick(t, RISE, 4) + 0.022f * kick(t, SHUT, 5);
        float shown = open(stage, t, mix(-0.45f, 0.5f, smooth(t, 0, END)), mix(0.2f, 0.72f, over), 100 - 14 * smooth(t, 0.6f, HIT) + 16 * over + 4 * smooth(t, RISE, TITLE), mix(19, 6, over) + 1.5f * smooth(t, RISE, TITLE), shake);
        float dark = smooth(t, RISE, RISE + 0.6f) * (1 - smooth(t, SHUT, SHUT + 0.5f));
        stage.glow(stage.lightBehind, 0, HIGH, -30, 70, alpha(blend(0xFF5A2CA8, 0xFF1E4FA0, dark), 0.4f * shown));
        floor(stage, t, bent, shown);
        spikes(stage, t, bent, shown);
        motes(stage, stage.lightBehind, t, 80, 0.06f, 0.26f, alpha(PINK, 0.55f * shown));

        wormhole(stage, t);
        pickaxe(stage, t);
        shards(stage, t);
        well(stage, t, bent);
        burst(stage, 0, HIGH, 4, t - HIT, 1.1f, 220, 130, 12, 0.8f, 0xFFFFFFFF, PINK, 3);
        roar(stage, 0, HIGH, 6, t, HIT, HIT + 0.3f, 70, 0xFFE8C8FF);

        fountain(stage, t);
        hole(stage, t);
        shock(stage, t, RISE, 1, 110, 18, CYAN);
        shock(stage, t, RISE + 0.2f, 1.2f, 90, 10, VIOLET);
        burst(stage, 0, HIGH, 0, t - SHUT, 1.2f, 260, 170, 0, 0.8f, 0xFFFFFFFF, CYAN, 5);
        roar(stage, 0, HIGH, 4, t, SHUT, SHUT + 0.35f, 90, 0xFFB8F4FF);
        stage.flash(alpha(0xFFF4E4FF, 0.65f * kick(t, HIT, 8) + 0.7f * kick(t, RISE, 5) + 0.75f * kick(t, SHUT, 6)));
        title(stage, label, "VOID CORE", t, TITLE, OUT, 0xFFEFFBFF, 0xFF7E52F0, Leave.PULL);
    }

    /** End stone with purple veins. The hole pulls it down and around. */
    private void floor(Stage stage, float t, float bent, float shown) {
        float turned = 5 * slow(t, WELL - 0.2f, RISE) + 0.4f * quick(t, RISE, RISE + 1);
        float since = t - RISE;
        ground(stage, WIDE, 2, 0.08f, tile -> {
            int gx = Math.round(x);
            int gz = Math.round(z);
            float far = (float) Math.sqrt(x * x + z * z);
            float vein = Math.abs(noise(gx * 0.09f + 60, 2, gz * 0.09f + 60) - 0.5f);
            colour = bright(blend(0xFF8E8A66, 0xFF4A3A66, clamp(noise(gx * 0.06f + 20, 5, gz * 0.06f + 20) * 2 - 0.5f)), 0.5f + 0.35f * hash(gx, 1, gz));
            if (vein < 0.02f) {
                colour = blend(0xFF6A35C8, PINK, 0.4f + 0.4f * sin(t * 2.5 - far * 0.25));
                glow = 1;
            }
            y -= 1.2f * hash(gx, 2, gz);
            float near = (float) Math.exp(-far / 15);
            float turn = turned * near;
            float in = 1 - 0.4f * bent * near;
            float wx = x * in;
            x = wx * cos(turn) - z * in * sin(turn);
            z = wx * sin(turn) + z * in * cos(turn);
            y -= deep(far * in, bent);
            colour = blend(colour, 0xFF05010C, 0.92f * bent * clamp(1.5f - far / 16));
            if (since > 0 && since < 2) {
                float wave = far - since * 48;
                y += 8 * (float) Math.exp(-wave * wave / 90) * (1 - since / 2);
                if (wave * wave < 60) colour = blend(colour, CYAN, 0.6f * (1 - since / 2));
            }
            // The middle has fallen in for good.
            float open = 4.5f * smooth(t, WELL, WELL + 0.6f) * (1 - smooth(t, SHUT, SHUT + 0.4f));
            if (far < open) half = 0;
            half *= 1 - 0.3f * bent * near;
            colour = alpha(colour, shown * clamp((WIDE - far) / 14));
        });
    }

    private void spikes(Stage stage, float t, float bent, float shown) {
        for (int i = 0; i < spikes.length; i++) {
            float angle = (float) Math.TAU * (i + 0.6f * hash(i, 3, 90)) / spikes.length + 0.35f;
            float far = 28 + 12 * hash(i, 4, 90);
            // None in front of what happens in the middle.
            if (sin(angle) > 0.55f) far += 6;
            float px = cos(angle) * far;
            float pz = sin(angle) * far;
            stage.place(px, -deep(far, bent), pz, 0, -0.5f * bent * sin(angle), 0.5f * bent * cos(angle), 1);
            Voxels spike = spikes[i];
            float beat = 0.12f + 0.12f * sin(t * 2.2 + i) + 0.5f * kick(t, HIT, 3) + 0.6f * kick(t, RISE + far / 48, 3);
            show(stage, spike, 0.25f, cube -> {
                glow = clamp(0.2f + beat);
                colour = alpha(blend(colour, 0xFFF4E0FF, clamp(beat * 0.6f)), shown);
            });
        }
        stage.still();
    }

    private void wormhole(Stage stage, float t) {
        if (t >= HIT) return;
        float up = pop(t, 0.2f, 0.9f);
        float py = HIGH + sin(t * 2) * 0.8f;
        stage.glow(stage.lightBehind, 0, py, -6, 30 * up, alpha(PINK, 0.5f));
        stage.rays(0, py, -8, 40 * up, t * 0.3f, alpha(VIOLET, 0.3f));
        stage.place(0, py, 0, t * 0.6f, 0.2f, 0, up);
        show(stage, frame, 0.12f, i -> lit(0));
        stage.place(0, py, 0, -t * 1.9f, 0.3f, 0, 1.15f * up);
        show(stage, crystal, 1, i -> colour = blend(colour, 0xFFFFFFFF, 0.3f + 0.3f * sin(t * 7 + crystal.y[i])));
        stage.still();
        stage.glow(stage.light, 0, py, 6, 13 * up, alpha(PINK, 0.35f));
    }

    private void pickaxe(Stage stage, float t) {
        if (t < 0.7f || t > HIT + 0.7f) return;
        float in = pop(t, 0.7f, 1.1f);
        // Back first, then down hard, and away with the blast.
        float swing = along(t, 0.7f, 0.2f, 1.45f, 0.95f, 1.5f, 0.95f, HIT, -0.55f);
        float gone = Math.max(0, t - HIT);
        stage.place(23 + gone * 70, HIGH + 6 + gone * 38, 7, 0.25f, 0, 0.35f - swing - gone * 9, 1.55f * in * (1 - smooth(gone, 0.4f, 0.7f)));
        // The swing turns it around the end of its handle.
        show(stage, pickaxe, 0.25f, i -> {
            x = -x;
            faces = Stage.ALL;
        });
        stage.still();
        if (t > HIT - 0.16f && t < HIT + 0.12f) stage.slash(stage.light, 0.76f, 0.05f, 0.5f, 0.5f, 0.05f, alpha(0xFFD8FFFA, 0.8f));
    }

    /** They fly apart, hang still for a moment, and are pulled in. */
    private void shards(Stage stage, float t) {
        float since = t - HIT;
        float in = slow(t, WELL - 0.15f, WELL + 1.1f);
        if (since < 0 || in >= 1) return;
        float out = 1 - (float) Math.exp(-5 * since) + 0.05f * since;
        stage.place(0, HIGH, 0, HIT * 0.6f, 0.2f, 0, 1);
        for (int part = 0; part < 2; part++) {
            Voxels model = part == 0 ? frame : crystal;
            int seed = part;
            show(stage, model, 0.2f, i -> {
                int px = Math.floorDiv(model.x[i] + 8, 4);
                int py = Math.floorDiv(model.y[i] + 8, 4);
                int pz = Math.floorDiv(model.z[i] + 8, 4);
                int bit = px * 25 + py * 5 + pz + seed * 200;
                float cx = px * 4 - 6;
                float cy = py * 4 - 6;
                float cz = pz * 4 - 6;
                float reach = out * (1.1f + 1.9f * hash(bit, 1, 91));
                float spin = out * 3 * (hash(bit, 2, 91) - 0.5f) + since * 0.8f * (hash(bit, 3, 91) - 0.5f) + in * 6;
                // Each piece turns around its own middle.
                float lx = x - cx;
                float ly = y - cy;
                float bx = cx * (1 + reach) + lx * cos(spin) - ly * sin(spin);
                float by = cy * (1 + reach) + lx * sin(spin) + ly * cos(spin);
                float bz = cz * (1 + reach) + z - cz;
                float turn = in * 4;
                x = (bx * cos(turn) - bz * sin(turn)) * (1 - in);
                z = (bx * sin(turn) + bz * cos(turn)) * (1 - in);
                y = by * (1 - in) - (HIGH + 22) * in;
                roll = spin;
                faces = Stage.ALL;
                lit(0.9f * kick(t, HIT, 4));
                if (seed == 1) glow = 1;
                half *= 1 - 0.7f * in;
            });
        }
        stage.still();
    }

    /** Rings of light that slide down the bent ground, and specks that go with them. */
    private static void well(Stage stage, float t, float bent) {
        if (bent < 0.01f || t > RISE + 0.35f) return;
        for (int i = 0; i < 7; i++) {
            float way = (i / 7f + t * 0.55f) % 1;
            float far = 3 + 42 * (1 - way) * (1 - way);
            stage.wave(stage.light, 1.2f - deep(far, bent), far, 1.3f, alpha(blend(VIOLET, CYAN, way), 0.75f * bent * Math.min(1, way * 4)));
        }
        for (int i = 0; i < 260; i++) {
            float way = (hash(i, 1, 92) + t * (0.4f + 0.5f * hash(i, 2, 92))) % 1;
            float far = 2 + 44 * (1 - way);
            float angle = (float) Math.TAU * hash(i, 3, 92) + way * way * 7;
            float py = 1.5f + 9 * hash(i, 4, 92) * (1 - way) - deep(far, bent);
            stage.spark(stage.light, cos(angle) * far, py, sin(angle) * far, 0.5f * (1.2f - way), t * 4 + i, alpha(blend(PINK, CYAN, way), bent * Math.min(1, way * 5)));
        }
        stage.glow(stage.light, 0, -deep(2, bent) + 4, 0, 15 * bent, alpha(0xFFB8F4FF, 0.5f * bent + 0.4f * smooth(t, RISE - 0.6f, RISE)));
    }

    private static void fountain(Stage stage, float t) {
        float share = quick(t, RISE - 0.03f, RISE + 0.1f) * (1 - smooth(t, RISE + 0.25f, RISE + 0.95f));
        if (share <= 0) return;
        float wide = 9 * share * (1 + 0.08f * sin(t * 47));
        stage.line(stage.light, 0, -30, 0, 0, 110, 0, wide * 1.6f, wide * 2.4f, alpha(VIOLET, 0.6f * share), alpha(VIOLET, 0.3f * share));
        stage.line(stage.light, 0, -30, 0, 0, 110, 0, wide * 0.5f, wide * 0.8f, alpha(0xFFE8FCFF, 0.9f * share), alpha(CYAN, 0.5f * share));
    }

    /** The core, with a disc of glowing dust. Its light bends over the top, as around a black hole. */
    private void hole(Stage stage, float t) {
        if (t < RISE || t > SHUT) return;
        float came = pop(t, RISE, RISE + 0.7f);
        float in = slow(t, OUT, SHUT);
        float py = mix(-26, HIGH, came) + sin(t * 1.6) * 0.8f * (1 - in);
        float size = (0.4f + 0.6f * came) * (1 - 0.95f * in) * (1 + 0.02f * sin(t * 9));
        float disc = smooth(t, RISE + 0.35f, RISE + 1.4f);
        stage.glow(stage.lightBehind, 0, py, -6, 46 * size, alpha(0xFF4A5CFF, 0.35f));
        stage.glow(stage.lightBehind, 0, py, -2, 22 * size, alpha(0xFF7CB8FF, 0.25f + 0.7f * in));

        stage.place(0, py, 0, 0, 0, 0, size);
        stage.join(0, 0, 0, 0.35f * sin(t * 1.3), 0, 0, 0.72f);
        show(stage, hole, 0.4f, i -> shimmer(hole.x[i] + hole.y[i], t));
        // Rings that face you, right behind it.
        stage.place(0, py, -1, 0.05f * sin(t), (float) Math.PI / 2 - 0.15f, 0, size);
        stage.wave(stage.lightBehind, 0, 10.2f, 2.2f, alpha(0xFFFFFFFF, 0.95f * came));
        stage.wave(stage.lightBehind, 0, 12.4f, 3, alpha(CYAN, 0.5f * disc));
        stage.wave(stage.lightBehind, 0, 16, 5, alpha(VIOLET, 0.3f * disc));

        // It turns faster and closes in at the end.
        float turned = t * 1.6f + 9 * in * in;
        float tilt = 0.12f + 0.05f * sin(t * 0.7);
        float lean = -0.3f + 0.04f * sin(t * 0.9);
        stage.place(0, py, 0, 0, tilt, lean, size * (0.3f + 0.7f * disc) * (1 - 0.4f * in));
        for (int i = 0; i < GRAINS; i++) {
            float share = hash(i, 1, 93);
            float far = 11.5f + 19 * share * share + 0.8f * hash(i, 5, 93);
            float angle = (float) Math.TAU * hash(i, 2, 93) + turned * 38 / (float) Math.pow(far, 1.15);
            float px = cos(angle) * far;
            float pz = sin(angle) * far;
            // What moves towards you is brighter.
            float strong = (0.55f + 0.45f * cos(angle)) * (1 - 0.65f * share) * disc;
            int tone = share < 0.35f ? blend(0xFFD8F8FF, CYAN, share / 0.35f) : blend(CYAN, blend(VIOLET, PINK, hash(i, 6, 93)), (share - 0.35f) / 0.5f);
            stage.spark(pz < 0 ? stage.lightBehind : stage.light, px, (hash(i, 3, 93) - 0.5f) * (0.5f + 1.6f * share), pz, 0.26f + 0.34f * hash(i, 4, 93), angle, alpha(tone, clamp(0.1f + 0.75f * strong)));
        }
        stage.wave(stage.lightBehind, 0, 18, 7, alpha(VIOLET, 0.3f * disc));
        // Pieces of the ground it took along.
        for (int i = 0; i < 46; i++) {
            float far = 25 + 11 * hash(i, 1, 94);
            float angle = (float) Math.TAU * hash(i, 2, 94) + turned * (0.45f + 0.25f * hash(i, 3, 94));
            stage.cube(cos(angle) * far, 3 * (hash(i, 4, 94) - 0.5f), sin(angle) * far, (0.4f + 0.9f * hash(i, 5, 94)) * disc, t * 2 + i, bright(i % 4 == 0 ? VIOLET : 0xFF8E8A66, 0.8f + 0.4f * hash(i, 6, 94)), i % 4 == 0 ? 0.9f : 0.15f, Stage.ALL);
        }
        stage.still();
        stage.rays(0, py, -12, 64 * disc * (1 - in), t * 0.1f, alpha(0xFF86C8FF, 0.22f));
        // A bright flare along the disc.
        float flare = (0.5f + 0.15f * sin(t * 5)) * disc * (1 - in);
        for (int side = -1; side <= 1; side += 2) stage.line(stage.light, 0, py, 10, side * 46 * cos(lean), py + side * 46 * sin(lean), 4, 0.9f, 0.1f, alpha(0xFFBFF4FF, 0.55f * flare), alpha(CYAN, 0));
    }

    @Override
    public List<Cue> cues() {
        return List.of(cue(0.2, SoundEvents.BEACON_AMBIENT, 1, 1.4), cue(0.7, SoundEvents.ARMOR_EQUIP_DIAMOND, 1, 1), cue(HIT - 0.2, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.8), cue(HIT, SoundEvents.GLASS_BREAK, 1, 0.7), cue(HIT, SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 0.6), cue(HIT + 0.02, SoundEvents.TRIDENT_THUNDER, 0.6, 1.5),
            cue(HIT + 0.4, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 0.6), cue(WELL - 0.1, SoundEvents.RESPAWN_ANCHOR_DEPLETE, 1, 0.5), cue(WELL + 0.2, SoundEvents.PORTAL_TRIGGER, 0.6, 1.2), cue(WELL + 0.7, SoundEvents.WARDEN_SONIC_CHARGE, 0.8, 0.6),
            cue(RISE, SoundEvents.END_PORTAL_SPAWN, 0.6, 1.1), cue(RISE, SoundEvents.GENERIC_EXPLODE, 0.8, 0.6), cue(RISE + 0.5, SoundEvents.BEACON_ACTIVATE, 1, 0.6), cue(TITLE, SoundEvents.RESPAWN_ANCHOR_CHARGE, 1, 0.6), cue(TITLE + 0.5, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.6),
            cue(TITLE + 1.4, SoundEvents.PORTAL_AMBIENT, 0.6, 0.6), cue(OUT, SoundEvents.BEACON_DEACTIVATE, 1, 0.6), cue(SHUT - 0.55, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1, 0.7), cue(SHUT, SoundEvents.WARDEN_SONIC_BOOM, 0.9, 0.8), cue(SHUT + 0.1, SoundEvents.AMETHYST_CLUSTER_BREAK, 1, 1.3));
    }
}
