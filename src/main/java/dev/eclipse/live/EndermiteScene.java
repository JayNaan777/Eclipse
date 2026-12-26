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

/** An end node cracks, endermites swarm out of it and become one big one, that jumps through space. */
final class EndermiteScene extends Film {
    private static final float CRACK = 1.9f;
    private static final float MERGE = 4.1f;
    private static final float TITLE = 5;
    /** Where it is from when on. */
    private static final float[][] PLACES = {{MERGE, 0, 0}, {6.6f, -27, -4}, {7.2f, 25, -10}, {7.8f, 0, 6}};
    private static final float OUT = 9.1f;
    private static final float END = 10.8f;
    private static final int MITES = 18;
    private static final int GLOW = 0xFFC060FF;

    private final Voxels node = new Voxels();
    private final Voxels mite = new Voxels();
    private final Voxels[] parts = new Voxels[6];

    EndermiteScene() {
        node.box(-7, 0, -7, 7, 14, 7, (x, y, z) -> {
            float spot = noise(x * 0.33f + 50, y * 0.33f + 50, z * 0.33f + 50);
            return spot > 0.61f ? 0xFFD48CFF : bright(spot > 0.55f ? 0xFF8A6AA8 : 0xFFDDE0A4, 0.84f + 0.2f * hash(x, y, z));
        }).done();
        Voxels.Paint skin = (x, y, z) -> bright(y > 1 ? 0xFF4A3262 : 0xFF2C1D3C, 0.8f + 0.45f * hash(x, y, z));
        mite.box(-1, 0, 1, 1, 1, 2, skin).box(-2, 0, -2, 2, 2, 0, skin).box(-1, 0, -4, 1, 1, -3, skin).put(-1, 1, 3, 0xFFE08CFF).put(1, 1, 3, 0xFFE08CFF).done();
        // Head first, then the plates of the back, each with a spike, and the tail.
        float[][] sizes = {{6, 5.5f, 5}, {8.5f, 8, 4}, {10, 9.5f, 4}, {9, 8.5f, 4}, {6.5f, 6, 4}, {4, 3.6f, 4}};
        for (int i = 0; i < parts.length; i++) {
            float[] size = sizes[i];
            Voxels part = new Voxels();
            part.ball(0, size[1] * 0.45f, 0, size[0], size[1], size[2], (x, y, z) -> {
                float shine = noise(x * 0.4f, y * 0.4f, z * 0.4f + 60);
                int base = y > size[1] * 0.55f ? 0xFF5D3E7C : 0xFF33224A;
                return bright(shine > 0.68f ? 0xFF9A62D8 : base, 0.8f + 0.4f * hash(x, y, z));
            });
            for (int x = -12; x <= 12; x++) for (int z = -6; z <= 6; z++) for (int y = -9; y < 0; y++) part.take(x, y, z);
            if (i > 0 && i < 5) for (int spike = -1; spike <= 1; spike++) part.bar(spike * 3.6f, size[1] * 1.35f - Math.abs(spike), 0, spike * 5, size[1] * 1.35f + 4 - Math.abs(spike), -2, 1, 0.5f, (x, y, z) -> GLOW);
            if (i > 0 && i < 5) for (int side = -1; side <= 1; side += 2) part.bar(side * size[0] * 0.85f, 2, 0, side * (size[0] + 3.5f), 0, 1, 0.9f, 0.5f, Voxels.plain(0xFF241733));
            if (i == 0) {
                for (int side = -1; side <= 1; side += 2) part.ball(side * 3, 4.5f, 4.2f, 1.5f, 1.4f, 1.3f, (x, y, z) -> GLOW).bar(side * 2, 1, 4, side * 1.2f, 0, 8, 1, 0.5f, Voxels.plain(0xFFD8C8E8)).bar(side * 2.5f, 7, 1, side * 6, 13, 5, 0.7f, 0.5f, Voxels.plain(0xFF7A55A0));
            }
            parts[i] = part.done();
        }
    }

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float rattle = smooth(t, 0.9f, CRACK) * (1 - smooth(t, CRACK, CRACK + 0.1f));
        float shown = open(stage, t, mix(0.35f, -0.3f, smooth(t, 0, END)), mix(0.42f, 0.2f, smooth(t, CRACK, TITLE)), mix(84, 80, smooth(t, 0, MERGE)), mix(9, 4, smooth(t, CRACK, MERGE)), 0.003f * rattle + 0.012f * kick(t, CRACK, 6) + 0.012f * kick(t, MERGE + 0.5f, 6));
        shadow(stage, 46, shown);
        ground(stage, 38 * quick(t, 0, 0.7f), 2.5f, 0, far -> {
            int gx = Math.round(x * 4);
            int gz = Math.round(z * 4);
            y = 1.2f * noise(gx * 0.04f, 7, gz * 0.04f) - 0.9f;
            colour = alpha(bright(0xFFC9CC94, 0.55f + 0.35f * hash(gx, 5, gz)), shown * clamp((38 - far) * 0.12f));
        });
        motes(stage, stage.light, t, 80, 0.06f, 0.3f, alpha(GLOW, 0.65f * shown));
        node(stage, t, rattle);
        swarm(stage, t);
        burst(stage, 0, 8, 0, t - MERGE - 0.5f, 1.1f, 160, 110, 12, 0.8f, 0xFFF4DCFF, 0xFF6A20B8, 2);
        shock(stage, t, MERGE + 0.5f, 0.8f, 70, 10, GLOW);
        stage.flash(alpha(0xFFE0A8FF, 0.4f * kick(t, MERGE + 0.5f, 8)));
        if (t > MERGE) big(stage, t);
        title(stage, label, "ENDERMITE", t, TITLE, OUT, 0xFFF6E0FF, 0xFF9038E0, Leave.FLICKER);
    }

    private void node(Stage stage, float t, float rattle) {
        float since = t - CRACK;
        stage.glow(stage.lightBehind, 0, 7, -8, 26, alpha(0xFF9A30E8, 0.5f * smooth(t, 0.2f, CRACK) * (1 - smooth(since, 0.4f, 1.4f))));
        if (since < 0) pull(stage, 0, 7, 0, t, 70, 30, 0.45f, alpha(GLOW, 0.8f * smooth(t, 0.2f, 1)));
        if (since > 1.3f) return;
        stage.place(rattle * sin(t * 63) * 0.5f, 0, rattle * cos(t * 57) * 0.5f, 0.5f, 0, 0, pop(t, 0.05f, 0.5f));
        show(stage, node, 0.05f, i -> {
            if ((colour & 255) == 255) {
                glow = 1;
                colour = blend(0xFF9A40E0, 0xFFFFF0FF, 0.35f + 0.35f * sin(t * 6 + node.y[i] * 0.5f) + 0.3f * rattle);
            }
            if (since <= 0) return;
            int piece = Math.floorDiv(node.x[i], 5) * 9 + Math.floorDiv(node.y[i], 5) * 3 + Math.floorDiv(node.z[i], 5);
            x += node.x[i] * since * 2.6f + since * 12 * (hash(piece, 1, 1) - 0.5f);
            z += node.z[i] * since * 2.6f + since * 12 * (hash(piece, 2, 1) - 0.5f);
            y = Math.max(0, y + since * 24 * hash(piece, 3, 1) - 40 * since * since);
            faces = Stage.ALL;
            half *= 1 - smooth(since, 0.6f, 1.3f);
        });
        stage.still();
        burst(stage, 0, 8, 0, since, 1, 120, 100, 14, 0.7f, 0xFFF4DCFF, 0xFF7A28C8, 1);
    }

    /** Out in all directions, once around, and back into the middle. */
    private void swarm(Stage stage, float t) {
        for (int i = 0; i < MITES; i++) {
            float start = CRACK + 0.35f * hash(i, 1, 2);
            float way = (t - start) / (MERGE + 0.4f - start);
            if (way <= 0 || way >= 1) continue;
            float spin = i % 2 == 0 ? 1 : -1;
            float angle = (float) Math.TAU * hash(i, 2, 2) + spin * way * (2.6f + 2 * hash(i, 3, 2));
            float far = (13 + 17 * hash(i, 4, 2)) * Math.min(1, way * 3.4f) * (1 - slow(way, 0.5f, 1));
            float px = cos(angle) * far;
            float pz = sin(angle) * far * 0.8f;
            float hop = Math.abs(sin(t * 13 + i * 2)) * 1.1f + 12 * sin(Math.PI * slow(way, 0.6f, 1));
            stage.place(px, hop, pz, -angle + (spin > 0 ? 0 : (float) Math.PI) + 0.35f * sin(t * 17 + i), 0, 0, 0.75f + 0.45f * hash(i, 5, 2));
            float hot = smooth(way, 0.7f, 1);
            show(stage, mite, 0.15f + hot, cube -> {
                if ((colour & 255) == 255) glow = 1;
                colour = blend(colour, 0xFFE8B0FF, hot * 0.8f);
            });
            stage.still();
        }
        float gather = smooth(t, MERGE - 0.4f, MERGE + 0.4f) * (1 - smooth(t, MERGE + 0.5f, MERGE + 0.8f));
        stage.glow(stage.light, 0, 9, 4, 24 * gather + 0.01f, alpha(GLOW, 0.8f * gather));
    }

    private void big(Stage stage, float t) {
        int here = 0;
        while (here < PLACES.length - 1 && t >= PLACES[here + 1][0]) here++;
        float px = PLACES[here][1];
        float pz = PLACES[here][2];
        float came = here == 0 ? pop(t, MERGE + 0.4f, MERGE + 0.9f) : quick(t, PLACES[here][0], PLACES[here][0] + 0.16f);
        float leaves = here < PLACES.length - 1 ? smooth(t, PLACES[here + 1][0] - 0.12f, PLACES[here + 1][0]) : slow(t, OUT + 0.1f, OUT + 0.8f);
        for (int i = 1; i < PLACES.length; i++) {
            // What it leaves behind, and what comes with it.
            burst(stage, PLACES[i - 1][1], 9, PLACES[i - 1][2], t - PLACES[i][0], 0.9f, 80, 60, -6, 0.8f, 0xFFF0D0FF, 0xFF6A20B8, i + 10);
            burst(stage, PLACES[i][1], 9, PLACES[i][2], t - PLACES[i][0], 0.7f, 60, 90, 0, 0.7f, 0xFFF0D0FF, 0xFF6A20B8, i + 20);
        }
        stage.glow(stage.lightBehind, px, 9, pz - 12, 40 * came, alpha(0xFF8A2AE0, 0.5f * (1 - leaves)));
        float yaw = 0.55f * sin(t * 0.8 + here * 2) + (here == 1 ? 0.7f : here == 2 ? -0.7f : 0);
        float run = 0.3f + 0.7f * (1 - smooth(t, TITLE, TITLE + 0.8f)) + 0.5f * kick(t, PLACES[here][0], 2);
        float size = came * (1 - leaves) * 1.12f;
        // It is thin like a line while it jumps.
        float thin = here > 0 && here < PLACES.length ? Math.min(1, 0.15f + came) * (here < PLACES.length - 1 ? 1 - 0.85f * leaves : 1) : 1;
        for (int i = 0; i < parts.length; i++) {
            float back = i == 0 ? -7.5f : (i - 1) * 6.2f;
            float bend = sin(t * 8 - i * 0.9) * run * (0.6f + i * 0.35f);
            float cx = -sin(yaw) * back + cos(yaw) * bend;
            float cz = -cos(yaw) * back - sin(yaw) * bend;
            stage.place(px + cx * size, 0.4f + Math.abs(sin(t * 8 - i)) * 0.7f * run, pz + 4 + cz * size, yaw + 0.1f * sin(t * 8 - i * 0.9 - 1) * run, 0, 0, size);
            Voxels part = parts[i];
            float number = i;
            show(stage, part, 0.12f, cube -> {
                x *= thin;
                if (colour == GLOW) {
                    glow = 1;
                    colour = blend(GLOW, 0xFFFFFFFF, 0.3f + 0.3f * sin(t * 7 - number * 0.8f));
                }
                if (leaves > 0 || came < 1) {
                    colour = blend(colour, 0xFFEBC0FF, Math.max(leaves, 1 - came));
                    glow = Math.max(glow, Math.max(leaves, 1 - came));
                }
            });
        }
        stage.still();
        if (here == PLACES.length - 1) {
            pull(stage, px, 9, pz, t, 110, 34 * (1 - 0.5f * leaves), 0.6f, alpha(GLOW, smooth(t, OUT - 0.8f, OUT) * (1 - smooth(t, OUT + 0.8f, OUT + 1))));
            stage.glow(stage.light, px, 9, pz + 6, 20, alpha(0xFFE0A0FF, kick(t, OUT + 0.8f, 6)));
        }
    }

    @Override
    public List<Cue> cues() {
        return List.of(cue(0.1, SoundEvents.PORTAL_TRIGGER, 0.35, 1.5), cue(1.1, SoundEvents.STONE_HIT, 1, 0.8), cue(1.45, SoundEvents.STONE_HIT, 1, 0.9), cue(CRACK, SoundEvents.STONE_BREAK, 1, 0.8), cue(CRACK, SoundEvents.GLASS_BREAK, 0.6, 0.7),
            cue(CRACK + 0.3, SoundEvents.ENDERMITE_AMBIENT, 1, 1.4), cue(CRACK + 0.8, SoundEvents.ENDERMITE_AMBIENT, 1, 1.7), cue(CRACK + 1.3, SoundEvents.ENDERMITE_STEP, 1, 1.2), cue(MERGE, SoundEvents.ENDERMITE_HURT, 1, 1.2),
            cue(MERGE + 0.5, SoundEvents.END_PORTAL_FRAME_FILL, 1, 0.6), cue(MERGE + 0.6, SoundEvents.ENDERMITE_AMBIENT, 1, 0.5), cue(TITLE + 0.4, SoundEvents.ENDERMITE_HURT, 1, 0.5),
            cue(PLACES[1][0], SoundEvents.ENDERMAN_TELEPORT, 0.8, 0.9), cue(PLACES[2][0], SoundEvents.ENDERMAN_TELEPORT, 0.8, 1.05), cue(PLACES[3][0], SoundEvents.ENDERMAN_TELEPORT, 0.8, 1.2),
            cue(OUT, SoundEvents.ENDERMITE_DEATH, 1, 0.6), cue(OUT + 0.7, SoundEvents.ENDERMAN_TELEPORT, 0.8, 0.6));
    }
}
