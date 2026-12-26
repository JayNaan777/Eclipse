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

/** Sculk spreads, the Warden climbs out and roars, and the core bursts out through its ribs. */
final class WardenCoreScene extends Film {
    private static final float RISE = 1.1f;
    private static final float ROAR = 3.2f;
    /** The core hits the ribs from inside, harder each time. */
    private static final float[] KNOCKS = {4.45f, 4.85f, 5.15f};
    private static final float OPEN = 5.4f;
    private static final float TITLE = 6.8f;
    private static final float OUT = 9.8f;
    private static final float END = 11.5f;
    private static final int CYAN = 0xFF39E6E0;

    private final Voxels warden = new Voxels();
    private final Voxels ribs = new Voxels();
    private final Voxels shell = new Voxels();
    private final Voxels core = new Voxels();

    WardenCoreScene() {
        Voxels.Paint skin = (x, y, z) -> {
            float patch = noise(x * 0.2f + 30, y * 0.2f + 30, z * 0.2f + 30);
            int base = patch > 0.62f ? 0xFF14606A : patch < 0.36f ? 0xFF071F28 : 0xFF0D3A46;
            return bright(base, 0.9f + 0.2f * hash(x, y, z));
        };
        warden.box(-9, 0, -5, 9, 17, 5, skin).box(-17, -6, -4, -11, 16, 4, skin).box(11, -6, -4, 17, 16, 4, skin);
        warden.box(-8, 18, -5, 8, 32, 6, skin);
        // The mouth, and the chest with its souls behind the ribs.
        warden.box(-5, 20, 6, 5, 23, 6, (x, y, z) -> y == 20 && x % 2 == 0 ? 0xFFB9B08C : 0xFF02090C);
        // An open chest: dark inside, with four ribs on each side in front of it.
        for (int x = -7; x <= 7; x++) for (int y = 2; y <= 15; y++) for (int z = 0; z <= 5; z++) {
            if (Math.abs(x) > 7 - (y < 4 || y > 13 ? 1 : 0)) continue;
            if (z == 0) warden.put(x, y, z, hash(x, y, 8) < 0.1f ? CYAN : 0xFF03181E);
            else warden.take(x, y, z);
        }
        for (int rib = 0; rib < 4; rib++) for (int side = -1; side <= 1; side += 2) {
            float high = 14 - rib * 3.3f;
            ribs.bar(side * 8, high, 4, side * 6, high - 0.5f, 7, 0.9f, 0.9f, Voxels.plain(0xFFD8D0AC)).bar(side * 6, high - 0.5f, 7, side * 2, high - 1.4f, 8, 0.9f, 0.55f, Voxels.plain(0xFFD8D0AC));
        }
        ribs.done();
        for (int side = -1; side <= 1; side += 2) {
            warden.bar(side * 8, 29, 0, side * 15, 36, 0, 1.3f, 1.1f, Voxels.plain(0xFF1B7F88)).bar(side * 15, 36, 0, side * 15, 43, 0, 1.1f, 0.6f, Voxels.plain(CYAN));
            warden.bar(side * 12, 33, 0, side * 10, 41, 0, 0.9f, 0.6f, Voxels.plain(CYAN)).bar(side * 13, 34, 0, side * 20, 37, 0, 0.9f, 0.6f, Voxels.plain(CYAN));
        }
        warden.done();
        core.ball(0, 0, 0, 5.6f, 5.6f, 5.6f, (x, y, z) -> blend(0xFF0FA9B8, 0xFFE6FFFF, clamp(noise(x * 0.35f, y * 0.35f, z * 0.35f) * 1.6f - 0.3f))).done();
        shell.ball(0, 0, 0, 8.6f, 8.6f, 8.6f, skin).ball(0, 0, 0, 7.4f, 7.4f, 7.4f, skin);
        for (int x = -9; x <= 9; x++) {
            for (int y = -9; y <= 9; y++) {
                for (int z = -9; z <= 9; z++) {
                    // Only plates are left, with wide gaps between them.
                    boolean gap = Math.abs(x) < 2 || Math.abs(y) < 2 || Math.abs(z) < 2 || x * x + y * y + z * z < 54;
                    if (gap) shell.take(x, y, z);
                    else if (shell.has(x, y, z) && (Math.abs(x) == 2 || Math.abs(y) == 2 || Math.abs(z) == 2)) shell.put(x, y, z, 0xFF1FB7BE);
                }
            }
        }
        shell.done();
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float emerging = smooth(t, RISE, RISE + 0.3f) * (1 - smooth(t, ROAR - 0.3f, ROAR));
        float roaring = smooth(t, ROAR, ROAR + 0.15f) * (1 - smooth(t, ROAR + 1.1f, ROAR + 1.4f));
        float boom = kick(t, OUT + 0.35f, 5) + kick(t, OPEN, 4);
        float knock = 0;
        for (int i = 0; i < KNOCKS.length; i++) knock += (0.5f + 0.25f * i) * kick(t, KNOCKS[i], 7);
        if (t > OPEN) knock = 0;
        float near = smooth(t, OPEN, OPEN + 1);
        float shown = open(stage, t, mix(-0.3f, 0.3f, smooth(t, 0, END)), mix(0.24f, 0.08f, smooth(t, 0.5f, ROAR)), 104 - 6 * roaring - 20 * smooth(t, ROAR + 1.2f, OPEN - 0.3f) - 2 * near + 8 * kick(t, OPEN, 3), 23, 0.003f * emerging + 0.009f * roaring + 0.024f * boom + 0.007f * knock);
        shadow(stage, 44, shown);
        sculk(stage, t, shown);
        motes(stage, stage.light, t, 70, 0.09f, 0.25f, alpha(CYAN, 0.6f * shown));

        float up = -44 * (1 - smooth(t, RISE, ROAR - 0.2f));
        rubble(stage, 0, 0, 4, t - RISE - 0.2f, 2.6f, 60, 22, 26, 0.9f, i -> bright(0xFF0D3A46, 0.7f + 0.6f * hash(i, 1, 1)), 0, 3);
        rubble(stage, 0, 0, 4, t - RISE - 0.9f, 2.6f, 60, 26, 30, 0.9f, i -> bright(0xFF14606A, 0.7f + 0.6f * hash(i, 1, 2)), 0, 9);
        warden(stage, t, up, roaring, knock);
        ribs(stage, t, up, knock);
        roar(stage, 0, 24, 8, t, ROAR, ROAR + 1.1f, 60, 0xFF4FF4F0);
        if (t > ROAR - 0.1f && t < OPEN) {
            stage.glow(stage.light, 0, 9, 9, 13 + 12 * knock, alpha(CYAN, 0.2f + 0.2f * smooth(t, KNOCKS[0], OPEN) + 0.5f * knock));
            stage.rays(0, 9, 9, 40 * smooth(t, KNOCKS[0], OPEN) * (0.4f + knock), t * 0.8f, alpha(0xFFB8FFFF, 0.5f));
        }
        burst(stage, 0, 9, 9, t - OPEN, 1.3f, 220, 190, 10, 0.9f, 0xFFFFFFFF, 0xFF1098A8, 6);
        roar(stage, 0, 9, 10, t, OPEN, OPEN + 0.3f, 80, 0xFF9CFFFF);
        shock(stage, t, OPEN, 0.9f, 90, 14, CYAN);
        core(stage, t);

        shock(stage, t, OUT + 0.35f, 0.9f, 100, 16, CYAN);
        roar(stage, 0, 23, 20, t, OUT + 0.35f, OUT + 0.7f, 90, 0xFFB8FFFF);
        stage.flash(alpha(0xFFC8FFFF, 0.8f * boom * boom));
        title(stage, label, "WARDEN CORE", t, TITLE, OUT + 0.35f, 0xFFE8FFFF, 0xFF12909E, Leave.BLOW);
    }

    private void sculk(Stage stage, float t, float shown) {
        float reach = 3 + 34 * smooth(t, 0.2f, 2.2f);
        ground(stage, Math.min(36, reach), 2, 0.1f, far -> {
            int gx = Math.round(x);
            int gz = Math.round(z);
            float edge = reach - far - 7 * noise(gx * 0.17f + 40, 1, gz * 0.17f + 40);
            float spot = hash(gx, 7, gz);
            colour = alpha(bright(spot > 0.5f ? 0xFF0A2D38 : 0xFF07222C, 0.8f + 0.5f * hash(gx, 3, gz)), clamp(edge * 0.6f) * shown);
            if (spot > 0.86f) {
                colour = alpha(blend(0xFF0E5560, CYAN, 0.5f + 0.5f * sin(t * 3 - far * 0.3f + spot * 40)), clamp(edge * 0.6f) * shown);
                glow = 0.9f;
            }
        });
    }

    private void warden(Stage stage, float t, float up, float roaring, float knock) {
        if (t < RISE || t > OPEN + 3.4f) return;
        // The blast throws it on its back.
        float fall = slow(t, OPEN + 0.25f, OPEN + 1.25f);
        float bent = 0.13f * knock - 0.35f * quick(t, OPEN, OPEN + 0.25f) * (1 - fall) - 1.5f * fall;
        stage.place(0, 5 * fall, -14 * quick(t, OPEN, OPEN + 1.2f), 0, bent, 0, 1);
        show(stage, warden, 0.08f, i -> {
            int px = warden.x[i];
            int py = warden.y[i];
            boolean light = (colour & 255) > 200;
            if (light) {
                glow = 1;
                colour = blend(0xFF126A74, 0xFF9CFFFF, 0.5f + 0.5f * sin(t * 6 - py * 0.4f) + roaring);
            }
            if (py >= 18) {
                // The head goes down before the roar and up with it.
                float nod = 0.25f * roaring - 0.22f * smooth(t, ROAR - 0.5f, ROAR - 0.1f) * (1 - smooth(t, ROAR, ROAR + 0.1f));
                float high = py - 18;
                float deep = z;
                y = 18 + high * cos(nod) + deep * sin(nod);
                z = deep * cos(nod) - high * sin(nod);
                x += roaring * sin(t * 60) * 0.35f;
            } else if (Math.abs(px) >= 11) {
                // The arms swing up when it is hit from inside.
                float swing = -0.5f * knock - 1.1f * smooth(t, OPEN, OPEN + 0.3f);
                float high = py - 15;
                float deep = z;
                y = 15 + high * cos(swing) - deep * sin(swing);
                z = deep * cos(swing) + high * sin(swing);
            }
            y += up;
            if (y < -0.5f && t < OPEN) half = 0;
            // It ends as souls.
            float gone = t - OPEN - 1.7f - 0.9f * noise(px * 0.15f, py * 0.15f, z * 0.15f + 50) - 0.25f * hash(i, 5, 5);
            if (gone > -0.25f) {
                colour = blend(colour, CYAN, (gone + 0.25f) * 4);
                glow = 1;
                faces = Stage.ALL;
            }
            if (gone > 0) {
                x += sin(gone * 5 + i) * gone * 5;
                y += gone * (10 + 24 * hash(i, 6, 5));
                half *= 1 - gone / 0.8f;
            }
        });
        stage.still();
    }

    /** They bend outwards with every knock, crack, and fly at you. */
    private void ribs(Stage stage, float t, float up, float knock) {
        float since = t - OPEN;
        if (t < RISE || since > 1.7f) return;
        stage.place(0, 0, 0, 0, 0.13f * knock, 0, 1);
        float strain = smooth(t, KNOCKS[0], OPEN);
        show(stage, ribs, 0.12f + 0.3f * knock, i -> {
            int px = ribs.x[i];
            int bone = Math.floorDiv(ribs.y[i], 3) * 2 + (px > 0 ? 1 : 0);
            float middle = 1 - Math.abs(px) / 9f;
            z += middle * (1.2f * strain + 4 * knock);
            x += Math.signum(px) * middle * 1.6f * knock;
            y += up;
            if (y < -0.5f) half = 0;
            if (hash(px, ribs.y[i], 9) < 0.35f * strain) {
                colour = 0xFFB8FFFF;
                glow = 1;
            }
            if (since <= 0) return;
            // Each breaks into three pieces.
            int bit = bone * 3 + Math.abs(px) / 3;
            x += since * (px * 5 + 30 * (hash(bit, 1, 66) - 0.5f));
            z += since * (30 + 50 * hash(bit, 2, 66));
            y = Math.max(0.5f, y + since * (6 + 34 * hash(bit, 3, 66)) - 40 * since * since);
            roll = since * 9 * (hash(bit, 4, 66) - 0.5f);
            faces = Stage.ALL;
            half *= 1.15f * (1 - smooth(since, 1, 1.7f));
        });
        stage.still();
    }

    private void core(Stage stage, float t) {
        if (t < ROAR - 0.2f || t > OUT + 0.4f) return;
        float came = pop(t, OPEN - 0.04f, OPEN + 0.75f);
        // It throws itself against the ribs.
        float hit = 0;
        for (float at : KNOCKS) hit += smooth(t, at - 0.1f, at) * (1 - smooth(t, at, at + 0.25f));
        float seen = smooth(t, OPEN, OPEN + 1);
        float drawn = slow(t, OUT, OUT + 0.35f);
        float cy = mix(9, 24, came) + sin(t * 2) * 0.8f;
        float cz = mix(3 + 2.5f * hit, 14, came) + 14 * kick(t, OPEN + 0.25f, 5) * came;
        float big = (0.5f + 0.6f * came) * (1 - 0.8f * drawn);
        stage.glow(stage.lightBehind, 0, cy, cz - 10, 42 * seen, alpha(0xFF1AA8B8, 0.55f));
        stage.rays(0, cy, cz - 10, 60 * seen, t * 0.2f, alpha(CYAN, 0.25f * seen));
        stage.place(0, cy, cz, t * 0.9f, t * 0.4f, 0, big * (1 + 0.05f * sin(t * 7)));
        show(stage, core, 0.95f, i -> colour = blend(colour, 0xFFFFFFFF, 0.3f + 0.3f * sin(t * 7 + core.y[i] * 0.6f)));
        if (t < OPEN) {
            stage.still();
            return;
        }
        stage.place(0, cy, cz, -t * 0.7f, 0.4f, t * 0.35f, big);
        float apart = 1 + (0.35f * came + 0.08f * sin(t * 3.5)) * (1 - drawn);
        show(stage, shell, 0.15f, i -> {
            x += Math.signum(shell.x[i]) * (apart - 1) * 7;
            y += Math.signum(shell.y[i]) * (apart - 1) * 7;
            z += Math.signum(shell.z[i]) * (apart - 1) * 7;
            if ((colour & 255) > 150) glow = 1;
        });
        for (int ring = 0; ring < 2; ring++) {
            stage.place(0, cy, cz, t * (ring == 0 ? 0.8f : -0.5f), 0.5f - ring, ring * 0.7f, big);
            stage.wave(stage.light, 0, 17 + ring * 4, 1, alpha(CYAN, 0.7f * seen));
        }
        stage.still();
        stage.glow(stage.light, 0, cy, cz + 8, 18 * big, alpha(0xFF50F0F0, 0.35f + 0.5f * drawn));
    }

    @Override
    public List<Cue> cues() {
        List<Cue> cues = new ArrayList<>(List.of(cue(0.2, SoundEvents.SCULK_BLOCK_SPREAD, 1, 0.7), cue(0.7, SoundEvents.SCULK_BLOCK_SPREAD, 1, 0.9), cue(RISE, SoundEvents.WARDEN_EMERGE, 1, 1.2), cue(ROAR, SoundEvents.WARDEN_ROAR, 1, 1.1),
            cue(OPEN, SoundEvents.BONE_BLOCK_BREAK, 1, 0.5), cue(OPEN, SoundEvents.GENERIC_EXPLODE, 0.8, 1.1), cue(OPEN + 0.1, SoundEvents.WARDEN_DEATH, 0.8, 1.1), cue(OPEN + 1.25, SoundEvents.GENERIC_BIG_FALL, 1, 0.5), cue(OPEN + 2, SoundEvents.SOUL_ESCAPE, 1, 0.8), cue(TITLE - 0.1, SoundEvents.BEACON_ACTIVATE, 1, 1.4),
            cue(TITLE + 1.2, SoundEvents.WARDEN_HEARTBEAT, 1, 1.2), cue(OUT - 0.6, SoundEvents.WARDEN_SONIC_CHARGE, 1, 1.3), cue(OUT + 0.33, SoundEvents.WARDEN_SONIC_BOOM, 1, 1)));
        for (float at : KNOCKS) {
            cues.add(cue(at, SoundEvents.BONE_BLOCK_HIT, 1, 0.6));
            cues.add(cue(at, SoundEvents.WARDEN_HEARTBEAT, 1, 1));
        }
        return cues;
    }
}
