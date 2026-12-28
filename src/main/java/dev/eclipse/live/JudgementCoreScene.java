package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.mix;
import static dev.eclipse.live.Stage.smooth;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.sounds.SoundEvents;

/** An Enderman is on trial. The jury finds him guilty, and the core, which is the judge, burns him away with a red beam. */
final class JudgementCoreScene extends Film {
    /** When each juror votes. */
    private static final float[] VOTES = {1.1f, 1.35f, 1.6f, 1.8f, 2};
    private static final float GUILTY = 2.35f;
    private static final float CHARGE = 2.9f;
    private static final float STRIKE = 3.7f;
    private static final float GONE = 4.9f;
    private static final float CORE = 5.6f;
    private static final float TITLE = 5.8f;
    private static final float OUT = 8.5f;
    private static final float SHUT = 9.4f;
    private static final float END = 10.7f;
    private static final float HIGH = 25;
    private static final int VIOLET = 0xFFB46CFF;
    private static final int RED = 0xFFFF2414;
    private static final int EYE = 0xFFE079FA;

    /** Where the Enderman stands, which way he looks, and where the beam hits him. */
    private static final float DOCK = -36;
    private static final float FACING = 0.75f;
    private static final float CHEST = 32;
    private static final float SIZE = 0.92f;
    /** Where the judge is. */
    private static final float BENCH = 39;
    private static final float SEAT = 40;

    private final Voxels core = Textures.head(Textures.JUDGEMENT_CORE, 2);
    private final Voxels[] rings = {new Voxels(), new Voxels(), new Voxels()};
    private final Voxels[] jurors = Stream.of("zombie/zombie", "skeleton/skeleton", "creeper/creeper", "zombie/husk", "zombie/drowned").map(mob -> Textures.head(Textures.game("entity/" + mob), 1)).toArray(Voxels[]::new);
    private final Voxels paddle = new Voxels();
    private final Voxels jury = new Voxels();
    private final Voxels desk = new Voxels();
    private final Voxels dock = new Voxels();
    private final Voxels body = new Voxels();
    private final Voxels arm = new Voxels();
    private final Voxels skull = new Voxels();
    private final Voxels jaw = new Voxels();

    JudgementCoreScene() {
        Voxels.Paint wood = (x, y, z) -> bright(Math.floorMod(y, 5) == 0 ? 0xFF3E2714 : 0xFF6B4524, 0.86f + 0.2f * hash(x / 4, y, z));
        Voxels.Paint dark = (x, y, z) -> bright(0xFF46301B, 0.86f + 0.2f * hash(x, y, z));
        Voxels.Paint gold = (x, y, z) -> bright(0xFFE3A92E, 0.8f + 0.34f * hash(x, y, z));
        jury.box(-36, 0, -1, 36, 13, 1, wood).box(-37, 14, -2, 37, 15, 2, dark).box(-36, 12, 2, 36, 12, 2, gold).done();
        desk.box(-11, 0, -7, 11, 22, 7, wood).box(-13, 23, -9, 13, 25, 9, dark).box(-12, 0, -8, 12, 2, 8, dark).box(-11, 21, 8, 11, 21, 8, gold).box(-11, 4, 8, 11, 4, 8, gold).done();
        // A rail on three sides, so that you can see him.
        for (int post = -12; post <= 12; post += 6) dock.box(post, 0, 11, post + 1, 13, 12, wood).box(-13, 0, post - 1, -12, 13, post, wood).box(13, 0, post - 1, 14, 13, post, wood);
        dock.box(-14, 14, 10, 15, 15, 13, dark).box(-14, 14, -13, -11, 15, 10, dark).box(12, 14, -13, 15, 15, 10, dark).done();
        paddle.box(0, -14, 0, 0, -5, 0, dark).picture(1, Map.of('w', 0xFFF2EBDD, 'r', 0xFFD01818), ".wwwwwww.", "wrrwwwrrw", "wrrrwrrrw", "wwrrrrrww", "wwwrrrwww", "wwrrrrrww", "wrrrwrrrw", "wrrwwwrrw", ".wwwwwww.").done();

        // As big as the real one. The arms hang from their upper end, the jaw stays where it is when he screams.
        Voxels.Paint black = (x, y, z) -> bright(0xFF1B1721, 0.72f + 0.6f * hash(x, y, z));
        body.box(-3, 0, -1, -2, 29, 0, black).box(1, 0, -1, 2, 29, 0, black).box(-4, 30, -2, 3, 41, 1, black).done();
        arm.box(-1, -28, -1, 0, 1, 0, black).box(-2, -27, -2, 1, -25, 1, (x, y, z) -> bright(0xFF9A9CA6, 0.8f + 0.3f * hash(x, y, z))).done();
        skull.box(-4, 0, -4, 3, 7, 3, (x, y, z) -> z == 3 && y == 3 && x != -1 && x != 0 ? x == -3 || x == 2 ? 0xFFCC00FA : EYE : black.at(x, y, z)).done();
        jaw.box(-4, 0, -4, 3, 0, 3, black).done();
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
        float shake = 0.012f * kick(t, GUILTY, 7) + 0.022f * kick(t, STRIKE, 4) + 0.004f * beam(t) + 0.012f * kick(t, SHUT, 6);
        float end = end(t);
        float shown = open(stage, t, mix(-0.14f, 0.16f, smooth(t, 0, END)), 0.1f, mix(108, 94, end), mix(26, 21, end), shake);
        float held = smooth(t, CORE - 0.2f, TITLE) * (1 - smooth(t, OUT, SHUT));
        motes(stage, stage.light, t, 50, 0.05f, 0.24f, alpha(blend(0xFFFFD880, VIOLET, held), 0.4f * shown));
        stage.glow(stage.lightBehind, 0, HIGH, -40, 60, alpha(blend(0xFF6A4A20, 0xFF7A34E0, held), (0.3f + 0.15f * held) * shown));
        stage.rays(0, HIGH, -14, 66 * held, t * 0.12f, alpha(0xFFD0A8FF, 0.2f));
        // The court steps back once it is over.
        court(stage, t, shown, 1 - 0.55f * end);
        enderman(stage, t, shown);
        core(stage, t);
        beam(stage, t);
        verdict(stage, t);
        burst(stage, 0, HIGH, 0, t - SHUT, 1, 130, 110, 6, 0.7f, 0xFFFFFFFF, 0xFF8A3CF0, 2);
        stage.flash(alpha(0xFFFF3020, 0.3f * kick(t, STRIKE, 6)));
        stage.flash(alpha(0xFFFFFAE8, 0.5f * kick(t, SHUT, 7)));
        title(stage, label, "JUDGEMENT CORE", t, TITLE, OUT + 0.3f, 0xFFFFF4D0, 0xFFA45CF0, Leave.CUT);
    }

    private void court(Stage stage, float t, float shown, float shade) {
        ground(stage, 74 * quick(t, 0, 0.7f), 4, 0, far -> {
            boolean odd = Math.floorMod(Math.round(x / 4) + Math.round(z / 4), 2) == 0;
            // Where he stood, the floor is still hot.
            float hot = smooth(t, STRIKE, GONE) * (1 - smooth(t, GONE + 0.5f, TITLE + 1.5f)) * Stage.clamp(1.3f - (float) Math.hypot(x - DOCK, z) / 12);
            colour = alpha(blend(bright(odd ? 0xFF55505E : 0xFF3B3744, shade * (0.8f + 0.25f * hash((int) x, 1, (int) z))), RED, hot), shown * Stage.clamp((74 - far) * 0.06f));
            glow = hot;
        });
        float up = pop(t, 0.1f, 0.6f);
        // Everybody turns red for a moment.
        float lit = 0.35f * beam(t);
        for (int i = 0; i < jurors.length; i++) {
            float px = 4 + (i - 2) * 12.5f;
            float voted = pop(t, VOTES[i], VOTES[i] + 0.22f) * (1 - smooth(t, STRIKE + 0.3f, STRIKE + 0.6f));
            stage.place(px, 21 * up + 0.6f * sin(t * 3 + i * 2) + 1.5f * voted, -38, -0.6f * smooth(t, STRIKE - 0.3f, STRIKE) * (1 - end(t)) + 0.15f * sin(t * 1.7 + i), 0, 0, 1.1f * up);
            show(stage, jurors[i], 0.12f, cube -> colour = alpha(blend(bright(colour, shade), RED, lit), shown));
            if (voted <= 0) continue;
            stage.place(px + 7, 18 + 14 * voted, -34, 0, 0, 0.1f * sin(t * 5 + i), 1);
            show(stage, paddle, 0.4f, cube -> colour = alpha(colour, shown));
        }
        block(stage, jury, 0, -33, up, shown, shade, lit);
        block(stage, desk, BENCH, -4, up, shown, shade, lit);
        block(stage, dock, DOCK, 0, up, shown, shade, lit * 1.5f);
        stage.still();
    }

    private static float end(float t) {
        return smooth(t, GONE, CORE);
    }

    private void block(Stage stage, Voxels model, float px, float pz, float up, float shown, float shade, float lit) {
        stage.place(px, 0, pz, px * -0.006f, 0, 0, up);
        show(stage, model, 0.1f, i -> colour = alpha(blend(bright(colour, shade), RED, lit), shown));
    }

    // ---- The Enderman ----

    private void enderman(Stage stage, float t, float shown) {
        if (t > GONE + 0.9f) return;
        float fear = smooth(t, GUILTY, GUILTY + 0.3f);
        // He says no to every vote, and then he pulls at his chains.
        float no = (0.5f * smooth(t, VOTES[0], VOTES[0] + 0.3f) * (1 - fear)) * sin(t * 9);
        float pull = fear * (1 - smooth(t, STRIKE, STRIKE + 0.1f));
        float jump = 0;
        for (float at = GUILTY + 0.45f; at < STRIKE - 0.1f; at += 0.28f) {
            // He tries to teleport, and the chains hold him.
            jump = Math.max(jump, kick(t, at, 14));
            burst(stage, DOCK, CHEST, 0, t - at, 0.6f, 26, 70, 0, 0.6f, 0xFFF0C8FF, 0xFF8A20E0, (int) (at * 50));
        }
        float px = DOCK + pull * (0.5f * sin(t * 47) + 5 * jump * (hash((int) (t * 20), 1, 4) - 0.5f));
        float lean = -0.12f * fear;
        float there = shown * (1 - 0.6f * jump);
        float up = 0.8f * sin(t * 2.2) * (1 - fear);
        limb(stage, body, px, 0, 0, 0, lean, t, there);
        for (int side = -1; side <= 1; side += 2) {
            // Bent towards each other in front of him.
            float lift = -0.75f - 0.35f * pull * (1 + 0.5f * sin(t * 21 + side));
            stage.place(px, 0, 0, FACING, lean, 0, SIZE);
            float[] at = stage.world(side * 6 - (side > 0 ? 1 : 0), 40, 0);
            limb(stage, arm, at[0], at[1], at[2], side * -0.18f, lift, t, there);
        }
        stage.place(px, 0, 0, FACING, lean, 0, SIZE);
        float scream = smooth(t, STRIKE - 0.5f, STRIKE - 0.3f);
        float[] neck = stage.world(0, 42, 0);
        limb(stage, jaw, neck[0], neck[1], neck[2], no, lean, t, there);
        limb(stage, skull, neck[0], neck[1] + 1 + up * 0.3f + 3 * scream, neck[2], no, lean + 0.12f * (1 - fear), t, there);
        chains(stage, t, shown, px);
        stage.still();
    }

    /** One part of him. From the chest on he burns up, and what is left flies away with the beam. */
    private void limb(Stage stage, Voxels model, float px, float py, float pz, float yaw, float pitch, float t, float there) {
        stage.place(px, py, pz, FACING + yaw, pitch, 0, SIZE);
        // The way of the beam, seen from him.
        float wx = -cos(FACING + yaw);
        float wz = -sin(FACING + yaw);
        show(stage, model, 0.1f, i -> {
            if (colour == EYE || colour == 0xFFCC00FA) glow = 1;
            float far = Math.abs(py + y * SIZE * cos(pitch) - CHEST);
            float since = t - STRIKE - 0.12f - 0.024f * far - 0.14f * hash(i, 1, 7);
            float hot = smooth(since, -0.3f, 0);
            colour = alpha(blend(colour, blend(RED, 0xFFFFE0A0, hot), hot), there);
            glow = Math.max(glow, hot);
            if (t > STRIKE) faces = Stage.ALL;
            if (since <= 0) return;
            if (since > 0.75f) {
                half = 0;
                return;
            }
            float speed = 20 + 60 * hash(i, 2, 7);
            x += since * speed * wx;
            z += since * speed * wz + since * 24 * (hash(i, 3, 7) - 0.5f);
            y += since * (34 * hash(i, 4, 7) - 8);
            roll = since * 9 * (hash(i, 5, 7) - 0.5f);
            colour = blend(0xFFFFD890, blend(RED, 0xFF120A10, smooth(since, 0.15f, 0.5f)), smooth(since, 0, 0.15f));
            glow = 1 - smooth(since, 0.2f, 0.6f);
            half *= 1 - smooth(since, 0.35f, 0.75f);
        });
    }

    /** From his hands to the rail, until nobody is left to hold. */
    private void chains(Stage stage, float t, float shown, float px) {
        float falls = Math.max(0, t - STRIKE - 0.55f);
        if (falls > 0.6f) return;
        for (int side = -1; side <= 1; side += 2) {
            stage.place(px, 0, 0, FACING, 0, 0, SIZE);
            float[] hand = stage.world(side * 3, 21, 17);
            stage.still();
            for (int link = 0; link <= 9; link++) {
                float share = link / 9f;
                float sag = 3 * sin(share * Math.PI) * (1 - 0.8f * smooth(t, GUILTY, GUILTY + 0.3f));
                float wy = mix(hand[1], 15, share) - sag - 60 * falls * falls;
                stage.cube(mix(hand[0], DOCK + side * 12, share), Math.max(0.5f, wy), mix(hand[2], 12, share), link % 2 == 0 ? 0.85f : 0.55f, share * 2, alpha(bright(0xFF9A9CA6, 0.8f + 0.3f * (link % 2)), shown * (1 - smooth(falls, 0.4f, 0.6f))), 0.1f, Stage.ALL);
            }
        }
    }

    // ---- The verdict ----

    /** Slams onto the screen. */
    private static void verdict(Stage stage, float t) {
        if (t < GUILTY - 0.12f || t > STRIKE + 0.2f) return;
        float slam = 1 + 2.2f * (1 - quick(t, GUILTY - 0.12f, GUILTY + 0.06f));
        float there = smooth(t, GUILTY - 0.12f, GUILTY) * (1 - smooth(t, STRIKE - 0.15f, STRIKE + 0.2f));
        float size = stage.height * 0.02f * slam;
        for (int pass = 0; pass < 2; pass++) {
            float off = pass == 0 ? size * 0.3f : 0;
            boolean shadow = pass == 0;
            PixelText.draw(stage, stage.text, "GUILTY", stage.width / 2 + off, stage.height * 0.13f - size * PixelText.HIGH / 2 + off, size, (column, row, across) ->
                alpha(shadow ? 0xFF240404 : blend(0xFFFF6A50, 0xFFC80C0C, row / (PixelText.HIGH - 1f)), there));
        }
    }

    // ---- The core ----

    /** How strong the beam is. */
    private static float beam(float t) {
        return quick(t, STRIKE, STRIKE + 0.08f) * (1 - smooth(t, GONE - 0.25f, GONE));
    }

    /** Where the core is: over its desk, and in the middle once the trial is over. */
    private static float[] seat(float t) {
        float over = smooth(t, GONE + 0.1f, CORE);
        // It is pushed back a little.
        float back = 3 * kick(t, STRIKE, 5);
        return new float[] {mix(BENCH + back, 0, over), mix(SEAT, HIGH, over) + 7 * sin(over * Math.PI) + 0.7f * sin(t * 1.7), 0};
    }

    private static void beam(Stage stage, float t) {
        float[] from = seat(t);
        float charge = slow(t, CHARGE, STRIKE) * (1 - smooth(t, STRIKE, STRIKE + 0.1f));
        if (t > CHARGE && t < STRIKE) pull(stage, from[0] - 6, from[1] - 1, 7, t, 70, 26 * (1 - 0.4f * charge), 0.6f, alpha(RED, smooth(t, CHARGE, CHARGE + 0.3f)));
        stage.glow(stage.light, from[0] - 6, from[1] - 1, 8, 6 + 18 * charge, alpha(RED, 0.8f * charge));
        float on = beam(t);
        if (on <= 0.01f) return;
        float wide = on * (1 + 0.12f * sin(t * 70) + 0.08f * sin(t * 43));
        float ex = from[0] - 7;
        float ey = from[1] - 1;
        // Wide and dark outside, thin and white inside.
        stage.line(stage.light, ex, ey, 6, DOCK, CHEST, 0, 7 * wide, 10 * wide, alpha(0xFFB00808, 0.45f * on), alpha(0xFFB00808, 0.45f * on));
        stage.line(stage.light, ex, ey, 6, DOCK, CHEST, 0, 3.8f * wide, 5.4f * wide, alpha(RED, 0.8f * on), alpha(RED, 0.8f * on));
        stage.line(stage.light, ex, ey, 6, DOCK, CHEST, 0, 1.4f * wide, 2.1f * wide, alpha(0xFFFFFFFF, on), alpha(0xFFFFFFFF, on));
        stage.glow(stage.light, ex, ey, 7, 15 * wide, alpha(0xFFFF6040, 0.8f * on));
        stage.glow(stage.light, DOCK, CHEST, 3, 24 * wide, alpha(RED, 0.75f * on));
        stage.wave(stage.lightBehind, 0.1f, 6, 30 * wide, alpha(RED, 0.12f * on));
        for (float at = STRIKE; at < GONE - 0.2f; at += 0.08f) burst(stage, DOCK, CHEST, 0, t - at, 0.5f, 14, 110, 30, 0.7f, 0xFFFFFFFF, RED, (int) (at * 100));
    }

    private void core(Stage stage, float t) {
        if (t > SHUT) return;
        float close = slow(t, OUT + 0.3f, SHUT);
        float size = pop(t, 0.3f, 0.8f) * (1 - 0.92f * close);
        float angry = smooth(t, CHARGE - 0.4f, STRIKE) * (1 - smooth(t, GONE, CORE));
        float beat = Math.max(angry, kick((t * 1.1f) % 1, 0, 5));
        float over = end(t);
        float[] at = seat(t);
        float py = at[1];
        stage.glow(stage.lightBehind, at[0], py, -2, 24 * size, alpha(blend(0xFFD8A8FF, RED, angry), 0.3f + 0.3f * beat));
        // First it looks at each juror, then at him.
        float looks = mix(-0.5f + 0.25f * sin(t * 1.9), -0.95f, smooth(t, GUILTY, GUILTY + 0.4f));
        stage.place(at[0], py, at[2], mix(looks, 0.7f * sin((t - CORE) * 1.1), over), mix(0.08f, 0.2f * sin(t * 0.8), over), 0, 0.88f * size * (1 + 0.04f * beat));
        show(stage, core, 0.3f, i -> {
            boolean red = (colour >> 16 & 255) > 2 * (colour >> 8 & 255);
            if (red) {
                glow = 1;
                colour = blend(colour, blend(0xFFFF6050, 0xFFFFD0C0, angry), Math.max(angry, 0.5f * beat));
            } else colour = blend(colour, RED, 0.25f * angry);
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
        stage.glow(stage.light, at[0], py, 8, 16 * size, alpha(0xFFC890FF, (0.2f + 0.3f * beat) * over + 0.5f * close));
    }

    @Override
    public List<Cue> cues() {
        List<Cue> cues = new ArrayList<>(List.of(cue(0.4, SoundEvents.CHAIN_PLACE, 1, 0.8), cue(0.7, SoundEvents.ENDERMAN_AMBIENT, 0.8, 0.9),
            cue(GUILTY, SoundEvents.ANVIL_LAND, 0.8, 0.6), cue(GUILTY, SoundEvents.BELL_BLOCK, 1, 0.6), cue(GUILTY + 0.45, SoundEvents.ENDERMAN_TELEPORT, 0.7, 1.3), cue(GUILTY + 0.5, SoundEvents.CHAIN_HIT, 1, 0.8),
            cue(GUILTY + 0.73, SoundEvents.ENDERMAN_TELEPORT, 0.7, 1.5), cue(GUILTY + 0.78, SoundEvents.CHAIN_HIT, 1, 1), cue(CHARGE, SoundEvents.BEACON_POWER_SELECT, 1, 0.6), cue(STRIKE - 0.5, SoundEvents.ENDERMAN_SCREAM, 1, 0.9),
            cue(STRIKE, SoundEvents.LIGHTNING_BOLT_IMPACT, 1, 0.8), cue(STRIKE, SoundEvents.FIRECHARGE_USE, 1, 0.5), cue(STRIKE + 0.4, SoundEvents.ENDERMAN_DEATH, 1, 0.8), cue(STRIKE + 0.6, SoundEvents.CHAIN_FALL, 1, 0.8),
            cue(GONE, SoundEvents.FIRE_EXTINGUISH, 0.7, 0.7), cue(CORE, SoundEvents.BEACON_ACTIVATE, 1, 1.1), cue(CORE + 0.2, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.7), cue(CORE + 0.4, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.9),
            cue(CORE + 0.6, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.2), cue(TITLE, SoundEvents.BELL_RESONATE, 1, 0.9), cue(OUT, SoundEvents.BEACON_DEACTIVATE, 1, 1.3), cue(SHUT, SoundEvents.TRIDENT_THUNDER, 0.7, 1.4)));
        for (int i = 0; i < VOTES.length; i++) cues.add(cue(VOTES[i], SoundEvents.NOTE_BLOCK_BASS, 1, 0.6 + 0.08 * i));
        return cues;
    }
}
