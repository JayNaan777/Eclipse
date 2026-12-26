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
import java.util.Map;
import net.minecraft.sounds.SoundEvents;

/** Four pieces of dragon armour sink into an altar, a blizzard comes up, and a core of ice stays. */
final class FrozenCoreScene extends Film {
    private static final float[] GIVEN = {1.9f, 2.3f, 2.7f, 3.1f};
    private static final float STORM = 3.2f;
    private static final float CORE = 4.3f;
    private static final float TITLE = 5.2f;
    private static final float OUT = 8.6f;
    private static final float BREAK = 9.3f;
    private static final float END = 11.2f;
    private static final float TOP = 11;
    private static final float HIGH = 29;
    private static final int ICE = 0xFF9ADCFF;
    private static final int SPIKES = 14;

    private final Voxels altar = new Voxels();
    private final Voxels[] armour = new Voxels[4];
    private final Voxels spike = new Voxels();
    private final Voxels core = new Voxels();
    private final Voxels seed = new Voxels();

    FrozenCoreScene() {
        Voxels.Paint stone = (x, y, z) -> bright(noise(x * 0.3f + 30, y * 0.3f + 30, z * 0.3f + 30) > 0.6f ? 0xFF5E6B80 : 0xFF7C8AA0, 0.76f + 0.36f * hash(x, y, z));
        altar.box(-15, 0, -15, 15, 2, 15, stone).box(-11, 3, -11, 11, 4, 11, stone).box(-6, 5, -6, 6, 8, 6, stone).box(-9, 9, -9, 9, 10, 9, stone);
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) altar.box(a * 13 - 1, 3, b * 13 - 1, a * 13 + 1, 8, b * 13 + 1, stone).box(a * 13, 9, b * 13, a * 13, 10, b * 13, (x, y, z) -> ICE);
        // Signs on all four sides, and a ring on the top.
        for (int i = -4; i <= 4; i++) for (int y = 5; y <= 8; y++) if (hash(i, y, 12) > 0.5f) altar.put(i, y, 6, ICE).put(i, y, -6, ICE).put(6, y, i, ICE).put(-6, y, i, ICE);
        for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) {
            float far = (float) Math.sqrt(x * x + z * z);
            if (Math.abs(far - 6.5f) < 0.6f || far < 1.6f || (x == 0 || z == 0) && far < 6) altar.put(x, 10, z, ICE);
        }
        altar.done();
        var colours = java.util.Map.of('a', 0xFF35C8E8, 'l', 0xFFA8F4FF, 'd', 0xFF1C7FA8, 'p', 0xFF9A5CE0, 'k', 0xFF123A54);
        armour[0] = new Voxels().picture(3, colours, "..aaaaa..", ".alllaaa.", "allaaaaad", "alaapaaad", "aaaaaaaad", "aakkakkad", "ad.....dd").done();
        armour[1] = new Voxels().picture(3, colours, "aaa...aaa", "allaaaaad", "alaaaaaad", ".aapppad.", ".alapaad.", ".alaaaad.", ".aaaaadd.", "..aaadd..").done();
        armour[2] = new Voxels().picture(3, colours, "aaaaaaa", "alapaad", "alaaaad", "ala.aad", "ala.aad", "ala.aad", "ala.aad", "add.ddd").done();
        armour[3] = new Voxels().picture(3, colours, ".aa...aa.", ".la...la.", ".la...la.", "ala...lad", "app...ppd", "ddd...ddd").done();
        for (int y = 0; y <= 20; y++) {
            float wide = 2.7f * (1 - y / 21f) + 0.3f;
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (Math.abs(x) + Math.abs(z) <= wide * 1.3f) spike.put(x, y, z, bright(blend(0xFF5AA8E0, 0xFFE8FAFF, clamp(y / 20f + 0.25f * hash(x, y, z))), 0.9f + 0.16f * hash(z, y, x)));
        }
        spike.done();
        // A cut stone of ice, with a small bright one in it.
        for (int x = -10; x <= 10; x++) for (int y = -12; y <= 12; y++) for (int z = -10; z <= 10; z++) {
            float ax = Math.abs(x);
            float ay = Math.abs(y);
            float az = Math.abs(z);
            if (ax > 8 || az > 8 || ay > 10 || ax + az > 11.5f || ax + ay > 13.5f || az + ay > 13.5f) continue;
            // Where two of its sides meet.
            int sides = 0;
            for (float left : new float[] {8 - ax, 8 - az, 10 - ay, 11.5f - ax - az, 13.5f - ax - ay, 13.5f - az - ay}) if (left < 1) sides++;
            boolean edge = sides > 1;
            float vein = Math.abs(noise(x * 0.22f + 60, y * 0.22f + 60, z * 0.22f + 60) - 0.5f);
            core.put(x, y, z, edge ? 0xFFE8FAFF : vein < 0.03f ? 0xFFFFFFFF : bright(blend(0xFF1E78D0, 0xFF6AC4FF, noise(x * 0.2f, y * 0.2f, z * 0.2f)), 0.92f + 0.14f * hash(x, y, z)));
        }
        core.done();
        seed.ball(0, 0, 0, 4.4f, 5.4f, 4.4f, Voxels.plain(0xFFFFFFFF)).done();
    }

    @Override
    public float length() {
        return END;
    }

    /** How much of the storm there is. */
    private static float storm(float t) {
        return smooth(t, STORM, STORM + 0.5f) * (1 - 0.8f * smooth(t, CORE + 0.2f, TITLE)) * (1 - smooth(t, OUT, BREAK)) + 0.8f * smooth(t, OUT, BREAK - 0.1f) * (1 - smooth(t, BREAK, BREAK + 0.6f));
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float storm = storm(t);
        float shake = 0.006f * storm + 0.024f * kick(t, BREAK, 4) + 0.014f * kick(t, CORE, 6);
        for (float given : GIVEN) shake += 0.005f * kick(t, given, 9);
        float shown = open(stage, t, mix(0.45f, -0.3f, smooth(t, 0, END)), mix(0.3f, 0.12f, smooth(t, STORM, TITLE)), mix(102, 90, smooth(t, STORM, TITLE)), mix(17, 21, smooth(t, STORM, TITLE)), shake);
        shadow(stage, 50, shown);
        ground(stage, 42 * quick(t, 0, 0.7f), 2.5f, 0.05f, far -> {
            int gx = Math.round(x * 4);
            int gz = Math.round(z * 4);
            y = 1.6f * noise(gx * 0.03f, 3, gz * 0.03f) - 1.3f;
            colour = alpha(bright(0xFFDCEBF8, 0.56f + 0.24f * hash(gx, 9, gz)), shown * clamp((42 - far) * 0.12f));
        });
        snow(stage, t, storm, shown);
        float ready = smooth(t, CORE - 0.2f, CORE + 0.4f) * (1 - smooth(t, BREAK, BREAK + 0.3f));
        stage.glow(stage.lightBehind, 0, HIGH, -12, 50, alpha(0xFF4AA8F0, (0.2f + 0.4f * ready) * shown));
        stage.rays(0, HIGH, -14, 64 * smooth(t, CORE + 0.3f, TITLE) * (1 - smooth(t, OUT, BREAK)), t * 0.11f, alpha(0xFFB8ECFF, 0.22f));
        altar(stage, t);
        for (int i = 0; i < 4; i++) piece(stage, t, i);
        spikes(stage, t);
        core(stage, t);
        shock(stage, t, CORE, 0.9f, 90, 12, 0xFFC8F0FF);
        burst(stage, 0, HIGH, 0, t - CORE, 1, 140, 120, 8, 0.7f, 0xFFFFFFFF, 0xFF4AA8F0, 1);
        burst(stage, 0, HIGH, 0, t - BREAK, 1.2f, 170, 150, 18, 0.8f, 0xFFFFFFFF, 0xFF4AA8F0, 2);
        stage.flash(alpha(0xFFE8F8FF, 0.5f * kick(t, CORE, 7) + 0.45f * kick(t, BREAK, 7)));
        frost(stage, smooth(t, STORM + 0.3f, TITLE) * (1 - smooth(t, BREAK, BREAK + 0.9f)));
        title(stage, label, "FROZEN CORE", t, TITLE, BREAK, 0xFFFFFFFF, 0xFF4AB0F0, Leave.FALL);
    }

    private void altar(Stage stage, float t) {
        int given = 0;
        float knock = 0;
        for (float at : GIVEN) {
            if (t >= at) given++;
            knock += kick(t, at, 4);
        }
        float low = 26 * (1 - quick(t, 0.1f, 0.9f)) + 26 * slow(t, BREAK + 0.7f, END - 0.3f);
        float power = clamp(given / 4f + 0.4f * knock);
        stage.place(0, -low, 0, 0, 0, 0, 1);
        show(stage, altar, 0.04f, i -> {
            if (y < low - 1.5f) half = 0;
            if (altar.colour[i] == ICE) {
                glow = 0.25f + 0.75f * power;
                colour = blend(0xFF3A5A74, 0xFFD8F6FF, power * (0.8f + 0.2f * sin(t * 6)));
            } else if (y < 10) {
                // It gets white with frost.
                float cold = smooth(t, STORM, CORE + 0.4f) * smooth(noise(altar.x[i] * 0.2f + 9, altar.y[i] * 0.2f, altar.z[i] * 0.2f + 9), 0.35f, 0.75f);
                colour = blend(colour, 0xFFE4F4FF, cold * 0.8f);
            }
        });
        stage.still();
        stage.glow(stage.light, 0, TOP + 1, 0, 18, alpha(0xFF7AD0FF, 0.4f * power * (1 - smooth(t, BREAK, END - 0.6f))));
    }

    /** One piece of armour goes around the altar, over its middle, and down into it. */
    private void piece(Stage stage, float t, int i) {
        float at = GIVEN[i];
        burst(stage, 0, TOP + 2, 0, t - at, 0.8f, 60, 60, -10, 0.6f, 0xFFFFFFFF, 0xFF4AA8F0, 10 + i);
        shock(stage, t, at, 0.5f, 36, 6, 0xFF9ADCFF);
        if (t > at) return;
        float in = quick(t, 0.5f + i * 0.12f, 1.1f + i * 0.12f);
        if (in <= 0) return;
        float over = smooth(t, at - 0.7f, at - 0.25f);
        float down = slow(t, at - 0.28f, at);
        float angle = i * (float) Math.PI / 2 + t * 1.5f;
        float far = 27 * (1 - over) + 20 * (1 - in);
        float px = cos(angle) * far;
        float pz = sin(angle) * far;
        float py = mix(23 + 2 * sin(t * 2.4 + i * 1.5), 29, over) - 17 * down;
        stage.glow(stage.lightBehind, px, py, pz, 13 * in, alpha(0xFF4AB8F0, 0.5f));
        stage.place(px, py, pz, 0.6f * sin(t * 1.8 + i) * (1 - over) + over * 3 * down, 0, 0, 1.15f * in * (1 - 0.55f * down));
        show(stage, armour[i], 0.25f, cube -> {
            colour = blend(colour, 0xFFF0FCFF, 0.75f * down + 0.15f * over);
            glow = 0.25f + 0.75f * down;
        });
        stage.still();
        // A thin line of cold down to the altar.
        stage.line(stage.light, px, py - 5, pz, 0, TOP, 0, 0.25f, 0.5f, alpha(0xFF9ADCFF, 0.1f * in), alpha(0xFF9ADCFF, 0.5f * in));
    }

    private static void snow(Stage stage, float t, float storm, float shown) {
        for (int i = 0; i < 90; i++) {
            float fall = (hash(i, 1, 51) + t * (0.1f + 0.08f * hash(i, 2, 51))) % 1;
            stage.spark(stage.text, (hash(i, 3, 51) - 0.5f) * 120 + 5 * sin(t + i), 62 * (1 - fall), (hash(i, 4, 51) - 0.5f) * 80, 0.28f + 0.3f * hash(i, 5, 51), i, alpha(0xFFF0F8FF, 0.7f * shown * Math.min(1, fall * 6)));
        }
        if (storm <= 0.01f) return;
        for (int i = 0; i < 420; i++) {
            float speed = 2.4f + 2.6f * hash(i, 1, 52);
            float angle = (float) Math.TAU * hash(i, 2, 52) + t * speed;
            float far = 14 + 34 * hash(i, 3, 52);
            float py = 54 * ((hash(i, 4, 52) + t * 0.3f * hash(i, 5, 52)) % 1);
            float px = cos(angle) * far;
            float pz = sin(angle) * far;
            // Every flake is a short line along its way.
            float back = angle - 0.1f;
            stage.line(pz > 0 ? stage.text : stage.lightBehind, px, py, pz, cos(back) * far, py - 0.6f, sin(back) * far, 0.3f, 0.05f, alpha(0xFFF4FBFF, 0.75f * storm), alpha(0xFFB8E4FF, 0));
        }
    }

    /** Spikes of ice shoot up around the altar, one after the other. */
    private void spikes(Stage stage, float t) {
        for (int i = 0; i < SPIKES; i++) {
            float at = STORM + 0.35f + 0.05f * i;
            float grown = pop(t, at, at + 0.3f);
            float since = t - BREAK - 0.04f * i;
            if (grown <= 0 || since > 1.2f) continue;
            float angle = (float) Math.TAU * i / SPIKES + 0.3f * hash(i, 1, 53);
            float far = 21 + 5 * hash(i, 2, 53);
            float size = (0.6f + 0.55f * hash(i, 3, 53)) * grown;
            // They lean outwards.
            stage.place(cos(angle) * far, -1, sin(angle) * far, (float) Math.PI / 2 - angle, 0.35f + 0.25f * hash(i, 4, 53), 0, size);
            int number = i;
            show(stage, spike, 0.22f, cube -> {
                float run = clamp(1 - Math.abs(spike.y[cube] - ((t * 18 + number * 5) % 60 - 10)) / 2.5f);
                colour = blend(colour, 0xFFFFFFFF, run * 0.7f);
                glow = 0.22f + 0.5f * run;
                if (since <= 0) return;
                faces = Stage.ALL;
                x += since * 26 * (hash(cube, 1, number) - 0.5f);
                z += since * 26 * (hash(cube, 2, number) - 0.5f);
                y = Math.max(0, y + since * 12 * hash(cube, 3, number) - 45 * since * since);
                half *= 1 - smooth(since, 0.5f, 1.1f);
            });
        }
        stage.still();
    }

    private void core(Stage stage, float t) {
        float up = smooth(t, STORM + 0.3f, CORE);
        if (up <= 0) return;
        float since = t - BREAK;
        float py = mix(TOP + 2, HIGH, up) + sin(t * 1.8) * 0.7f * smooth(t, CORE, TITLE);
        float beat = 0.5f + 0.5f * sin(t * 3.4);
        float turn = 0.75f * t;
        // The bright inside first: it can be seen through the ice.
        if (since < 0) {
            stage.glow(stage.lightBehind, 0, py, 0, 26 * up, alpha(0xFFB8ECFF, 0.4f + 0.25f * beat));
            stage.place(0, py, 0, -turn * 1.5f, 0.3f, 0, mix(0.6f, 1.1f, up) * (1 + 0.05f * beat));
            show(stage, seed, 1, i -> colour = blend(0xFFD8F4FF, 0xFFFFFFFF, beat));
        }
        float ice = smooth(t, CORE - 0.35f, CORE + 0.05f);
        if (ice > 0 && since < 1.6f) {
            float cracks = 0.045f * smooth(t, OUT, BREAK);
            stage.place(0, py, 0, turn, 0.12f, 0, 1.08f);
            show(stage, core, 0.3f, i -> {
                boolean edge = colour == 0xFFE8FAFF || colour == 0xFFFFFFFF;
                float line = Math.abs(noise(core.x[i] * 0.17f + 90, core.y[i] * 0.17f + 90, core.z[i] * 0.17f + 90) - 0.5f);
                float run = clamp(1 - Math.abs(core.x[i] + core.y[i] - ((t * 24) % 70 - 30)) / 3);
                boolean crack = line < cracks;
                colour = alpha(blend(colour, 0xFFFFFFFF, crack ? 1 : run * 0.75f), edge || crack ? 1 : 0.62f + 0.3f * run);
                glow = crack ? 1 : 0.3f + 0.5f * run + (edge ? 0.2f : 0);
                if (since <= 0) {
                    // Frost grows over it from the bottom to the top.
                    half *= smooth(ice * 26 - core.y[i] - 13, 0, 2);
                    return;
                }
                int piece = Math.floorDiv(core.x[i] + 40, 5) * 31 + Math.floorDiv(core.y[i] + 40, 5) * 7 + Math.floorDiv(core.z[i] + 40, 5);
                faces = Stage.ALL;
                x += since * (core.x[i] * 4 + 26 * (hash(piece, 1, 54) - 0.5f));
                z += since * (core.z[i] * 4 + 26 * (hash(piece, 2, 54) - 0.5f));
                y = Math.max(-py / 1.08f, y + since * (20 * hash(piece, 3, 54) + core.y[i]) - 36 * since * since);
                half *= 1 - smooth(since, 0.9f, 1.5f);
            });
        }
        stage.still();
        if (since < 0) stage.glow(stage.light, 0, py, 9, 15 * up, alpha(0xFF6AC0FF, 0.1f + 0.16f * beat));
    }

    /** Ferns of ice that grow in from the edges of your screen. */
    private static void frost(Stage stage, float grown) {
        if (grown <= 0) return;
        for (int i = 0; i < 64; i++) {
            float side = hash(i, 1, 55) * 4;
            float along = side % 1;
            int edge = (int) side;
            float x0 = edge == 0 ? along : edge == 1 ? 1 : edge == 2 ? along : 0;
            float y0 = edge == 0 ? 0 : edge == 1 ? along : edge == 2 ? 1 : along;
            // Longer near the corners.
            float corner = Math.abs(along - 0.5f) * 2;
            float reach = (0.03f + 0.13f * corner * corner) * (0.5f + 0.8f * hash(i, 2, 55)) * grown;
            float angle = (float) Math.atan2(0.5f - y0, 0.5f - x0) + (hash(i, 3, 55) - 0.5f) * 1.2f;
            float dx = cos(angle) * reach * 0.62f;
            float dy = sin(angle) * reach;
            int ice = alpha(0xFFE4F6FF, 0.5f * grown);
            stage.slash(stage.text, x0 - dx * 0.2f, y0 - dy * 0.2f, x0 + dx, y0 + dy, 0.004f, ice);
            for (int twig = 1; twig <= 4; twig++) {
                float at = twig / 5f;
                float left = (1 - at) * 0.5f;
                for (int turn = -1; turn <= 1; turn += 2) {
                    float bent = angle + turn * 0.95f;
                    stage.slash(stage.text, x0 + dx * at, y0 + dy * at, x0 + dx * at + cos(bent) * reach * left * 0.62f, y0 + dy * at + sin(bent) * reach * left, 0.0026f, alpha(ice, 0.8f));
                }
            }
        }
    }

    @Override
    public List<Cue> cues() {
        List<Cue> cues = new ArrayList<>(List.of(cue(0.1, SoundEvents.STONE_PLACE, 1, 0.5), cue(0.6, SoundEvents.ARMOR_EQUIP_CHAIN, 1, 0.9), cue(STORM, SoundEvents.POWDER_SNOW_FALL, 1, 0.6), cue(STORM + 0.2, SoundEvents.ELYTRA_FLYING, 0.25, 1.4),
            cue(STORM + 0.4, SoundEvents.GLASS_PLACE, 1, 0.7), cue(STORM + 0.6, SoundEvents.GLASS_PLACE, 1, 0.9), cue(STORM + 0.8, SoundEvents.GLASS_PLACE, 1, 1.1), cue(CORE, SoundEvents.PLAYER_HURT_FREEZE, 0.8, 0.6), cue(CORE, SoundEvents.BEACON_ACTIVATE, 1, 1.5),
            cue(TITLE, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.3), cue(TITLE + 0.3, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.6), cue(OUT, SoundEvents.GLASS_HIT, 1, 0.6), cue(OUT + 0.35, SoundEvents.GLASS_HIT, 1, 0.8),
            cue(BREAK, SoundEvents.GLASS_BREAK, 1, 0.6), cue(BREAK + 0.06, SoundEvents.GLASS_BREAK, 1, 0.9), cue(BREAK + 0.3, SoundEvents.POWDER_SNOW_BREAK, 1, 0.8)));
        for (int i = 0; i < GIVEN.length; i++) {
            cues.add(cue(GIVEN[i], SoundEvents.SNOW_BREAK, 1, 0.8 + i * 0.1));
            cues.add(cue(GIVEN[i], SoundEvents.BEACON_POWER_SELECT, 0.5, 1 + i * 0.2));
        }
        return cues;
    }
}
