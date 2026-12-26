package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.clamp;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.noise;
import static dev.eclipse.live.Stage.smooth;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvents;

/** What the films with the Atoned Horror share: him, somebody who fights him, their axes, and their battle. */
abstract class HorrorFilm extends Film {
    protected static final float[] CLASHES = {1.5f, 2.45f, 3.4f};
    /** The third time their axes stay locked, until his gives in. */
    protected static final float BREAK = 4.3f;
    private static final int EYE = 0xFFB9F6F6;
    private static final int VISOR = 0xFFFFB84A;

    /** Somebody with a head, a body, two arms and two legs. The angles are how far each is turned. */
    protected static final class Fighter {
        final Voxels head = new Voxels();
        final Voxels body = new Voxels();
        final Voxels arm = new Voxels();
        final Voxels leg = new Voxels();
        /** The side of the arm with the axe: -1 is his right one. */
        int side = -1;
        float x;
        float y;
        float z;
        float yaw;
        float lean;
        float nod;
        float look;
        /** The arm with the axe hangs down at 0 and points forward at -1.6. */
        float strong;
        float weak;
        /** How far the arm with the axe is turned to the other side. */
        float across = 0.2f;
        float stride;
        float size = 1.2f;
        float shade = 1;
        float shown = 1;
    }

    protected final Fighter horror = horror();
    protected final Voxels hisAxe = axe(0xFF27B8B0, 0xFFA8FFF4, 0xFF5A3A22, 0xFF3E2716);
    protected final Voxels yourAxe = axe(0xFF77707C, 0xFFE4E0E8, 0xFF5E3638, 0xFFB01820);

    /** A zombie with a white hood, a black face, a diamond chestplate, chain leggings and iron boots, as on Hypixel. */
    private static Fighter horror() {
        Fighter one = new Fighter();
        String[] face = {"wwwwwwwwww", "wwwwwwwwww", "wwwwkkwwww", "wwwkkkkwww", "wwkkkkkkww", "wweekkeeww", "wwkkkkkkww", "wwkkkkkkww", "wwwkkkkwww", "wwwwwwwwww"};
        one.head.box(-5, 0, -5, 4, 9, 4, (x, y, z) -> {
            char at = z == 4 ? face[9 - y].charAt(x + 5) : 'w';
            return at == 'e' ? EYE : bright(at == 'k' ? 0xFF1E1D20 : 0xFFE2E7E8, (at == 'w' && noise(x * 0.4f + 9, y * 0.4f + 9, z * 0.4f + 9) > 0.6f ? 0.84f : 0.96f) + 0.06f * hash(x, y, z));
        });
        // The hood is a little open: the face lies deeper than its edge.
        for (int x = -5; x <= 4; x++) for (int y = 0; y <= 9; y++) if (face[9 - y].charAt(x + 5) == 'w' && y < 9) one.head.put(x, y, 5, bright(0xFFD2D8DA, 0.94f + 0.08f * hash(x, y, 5)));
        one.head.done();
        dress(one, 0xFF2CC7BE, 0xFF9BF7EE, 0xFF4F7F33, 0xFF9A9AA2, 0xFF5C3517, 0xFFC4C4C8);
        return one;
    }

    /** In dark armour, with light behind the visor. */
    protected static Fighter hero() {
        Fighter one = new Fighter();
        one.side = 1;
        Voxels.Paint dark = Voxels.plain(0xFF3A3843);
        one.head.box(-5, 0, -5, 4, 9, 4, dark).box(-4, 4, 5, 3, 5, 5, (x, y, z) -> VISOR).box(-5, 6, 5, 4, 7, 5, Voxels.plain(0xFF54505E)).box(-1, 0, 5, 0, 3, 5, Voxels.plain(0xFF54505E));
        one.head.box(-1, 10, -5, 0, 11, 3, Voxels.plain(0xFFC8871E)).done();
        dress(one, 0xFF403E4A, 0xFFE8A030, 0xFF2C2A33, 0xFF34323C, 0xFFB87A1C, 0xFF4A4754);
        return one;
    }

    private static void dress(Fighter one, int plate, int gleam, int skin, int legs, int leather, int boots) {
        Voxels.Paint chest = (x, y, z) -> {
            boolean trim = y == 0 || y == 11 && Math.abs(x + 0.5f) > 2 || z == 2 && Math.abs(x + 0.5f) == 2.5f && y > 5;
            boolean light = z == 2 && x > -5 && x < -1 && y > 6 && y < 10;
            return bright(trim || light ? blend(plate, gleam, light ? 0.8f : 0.45f) : plate, 0.8f + 0.018f * y + 0.12f * hash(x, y, z));
        };
        one.body.box(-5, 0, -3, 4, 11, 2, chest).box(-4, -1, -2, 3, -1, 1, Voxels.plain(leather)).done();
        one.arm.box(-2, -10, -2, 1, 1, 1, Voxels.plain(skin)).box(-3, -4, -3, 2, 2, 2, (x, y, z) -> bright(y == -4 || y == 2 ? blend(plate, gleam, 0.55f) : plate, 0.86f + 0.18f * hash(x, y, z))).done();
        one.leg.box(-2, -12, -2, 1, -1, 1, (x, y, z) -> bright(z == 1 && y > -7 && y < -3 ? leather : legs, (Math.floorMod(x + y, 2) == 0 ? 0.8f : 1) + 0.08f * hash(x, y, z)));
        one.leg.box(-3, -12, -3, 2, -8, 2, (x, y, z) -> bright(boots, (y == -8 ? 1.12f : 0.86f) + 0.14f * hash(x, y, z))).done();
    }

    /** The head is at 0 with its edge down, the handle goes to the right. */
    private static Voxels axe(int steel, int edge, int wood, int grip) {
        Voxels axe = new Voxels();
        for (int x = -9; x <= 9; x++) {
            for (int y = -11; y <= 4; y++) {
                float wide = y > 1 ? 3.2f - (y - 1) * 0.7f : 2.6f + 0.17f * (float) Math.pow(1 - y, 1.55);
                float low = -11 + x * x * 0.055f;
                if (Math.abs(x) > wide || y < low) continue;
                boolean sharp = y < low + 1.9f;
                int thick = sharp ? 0 : 1;
                for (int z = -thick; z <= thick; z++) axe.put(x, y, z, bright(sharp ? edge : y == -4 ? blend(steel, 0xFF000000, 0.35f) : steel, 0.84f + 0.26f * hash(x, y, z)));
            }
        }
        axe.box(-4, -1, -1, 27, 1, 1, (x, y, z) -> bright(x > 17 ? x % 3 == 0 ? wood : grip : wood, 0.8f + 0.35f * hash(x / 2, y, z)));
        return axe.box(-4, -2, -2, 3, 2, 2, Voxels.plain(blend(steel, 0xFF000000, 0.45f))).box(27, -2, -2, 28, 2, 2, Voxels.plain(blend(steel, 0xFF000000, 0.3f))).done();
    }

    /** Whether this cube of an axe is part of its head. */
    protected static boolean blade(Voxels axe, int i) {
        return axe.y[i] < -1 || axe.y[i] > 1 || axe.x[i] < 4;
    }

    private void part(Stage stage, Fighter one, Voxels model, float jx, float jy, float yaw, float pitch) {
        stage.place(one.x, one.y, one.z, one.yaw, one.lean, 0, one.size);
        stage.join(jx, jy, 0, yaw, pitch, 0, 1);
        show(stage, model, 0.1f, i -> {
            if (colour == EYE || colour == VISOR) glow = 1;
            colour = alpha(bright(colour, one.shade), one.shown);
        });
    }

    protected void draw(Stage stage, Fighter one) {
        part(stage, one, one.leg, -2, 12, 0, one.stride);
        part(stage, one, one.leg, 3, 12, 0, -one.stride);
        part(stage, one, one.body, 0.5f, 12.5f, 0, 0);
        part(stage, one, one.head, 0.5f, 24, one.look, one.nod);
        part(stage, one, one.arm, 0.5f - one.side * 7, 22, one.side * 0.55f, one.weak);
        part(stage, one, one.arm, 0.5f + one.side * 7, 22, -one.side * one.across, one.strong);
        stage.still();
    }

    /** From here on everything is where the axe in his hand is. */
    protected static void hand(Stage stage, Fighter one) {
        stage.place(one.x, one.y, one.z, one.yaw, one.lean, 0, one.size);
        stage.join(0.5f + one.side * 7, 22, 0, -one.side * one.across, one.strong, 0, 1);
        stage.join(-0.5f, -8.5f, 14, (float) Math.PI / 2, 0, 0, 0.85f);
    }

    /** An axe with a violet shimmer that runs over it, as on everything enchanted. */
    protected void axe(Stage stage, Voxels axe, float t, float shade, Move move) {
        show(stage, axe, 0.2f, i -> {
            float shimmer = clamp(sin((axe.x[i] + axe.y[i]) * 0.32 - t * 3.2) * 2.4f - 1.3f);
            colour = bright(blend(colour, 0xFFB878FF, 0.32f * shimmer), shade);
            glow = 0.2f + 0.3f * shimmer;
            move.at(i);
        });
    }

    // ---- The battle ----

    protected Fighter hero;

    /** The film's time as the two see it: the moment the axe breaks goes by very slowly. */
    protected static float slowly(float t) {
        return t < BREAK ? t : BREAK + 0.16f * (Math.min(t, BREAK + 1.2f) - BREAK) + Math.max(0, t - BREAK - 1.2f);
    }

    /** Puts both where they are at that moment of the fight. */
    protected void pose(float t) {
        float lock = smooth(t, CLASHES[2], CLASHES[2] + 0.1f) * (1 - smooth(t, BREAK, BREAK + 0.05f));
        float push = lock * (1.6f * sin(t * 9) + 0.25f * sin(t * 60));
        float back = smooth(t, BREAK + 0.1f, BREAK + 1.3f);
        for (Fighter one : new Fighter[] {horror, hero}) {
            int to = one == horror ? 1 : -1;
            float late = one == horror ? t : t - 0.03f;
            float far = along(late, 0, 34, 0.9f, 30, 1.5f, 24, 1.85f, 29, 2.1f, 28, 2.45f, 24, 2.8f, 30, 3.05f, 29, 3.4f, 25, BREAK, 24.5f, BREAK + 0.3f, 29, BREAK + 1.3f, 39);
            one.x = -to * far + push;
            one.z = -15 * back;
            one.y = 1.4f * Math.abs(sin(far * 0.45f)) * (1 - lock) * clamp(3 - back * 3);
            one.yaw = to * (1.18f - 0.45f * back);
            one.strong = along(late, 0, -1, 0.7f, -1.2f, 1.15f, -3, 1.5f, -1.45f, 1.75f, -1.9f, 2.1f, 0.55f, 2.45f, -1.5f, 2.75f, -2.2f, 3.05f, -3.05f, 3.4f, -1.42f, BREAK, -1.38f, BREAK + 0.25f, -2.3f, BREAK + 1.2f, one == horror ? -0.85f : -0.75f);
            one.weak = one.strong + 0.12f - 0.4f * back;
            one.lean = along(late, 1.15f, -0.12f, 1.5f, 0.2f, 1.8f, -0.12f, 2.1f, 0.05f, 2.45f, 0.16f, 3.05f, -0.16f, 3.4f, 0.24f, BREAK, 0.27f, BREAK + 0.25f, -0.25f, BREAK + 1.2f, 0);
            one.nod = -0.6f * one.lean;
            one.stride = 0.45f * sin(far * 0.45f) * (1 - lock) + 0.55f * lock;
            one.shade = 1 - 0.45f * back;
            one.look = 0;
        }
    }

    /** Sparks and light where the axes meet, in the middle between both edges. */
    protected void clashes(Stage stage, float t) {
        for (int i = 0; i < CLASHES.length; i++) {
            float at = CLASHES[i];
            float since = t - at;
            if (since < 0 || since > 1) continue;
            float[] here = meet(stage, at);
            burst(stage, here[0], here[1], here[2], since, 0.9f, 110, 130, 34, 0.6f, 0xFFFFFFFF, 0xFFFF9A2A, 40 + i);
            stage.glow(stage.light, here[0], here[1], here[2] + 4, 34, alpha(0xFFFFE8C0, kick(t, at, 8)));
            roar(stage, here[0], here[1], here[2], t, at, at + 0.1f, 34, 0xFFFFE4B0);
        }
        if (t < CLASHES[2] || t > BREAK) return;
        float[] here = meet(stage, t);
        for (float at = CLASHES[2] + 0.12f; at < BREAK; at += 0.09f) burst(stage, here[0], here[1], here[2], t - at, 0.45f, 16, 90, 40, 0.5f, 0xFFFFFFFF, 0xFFFF9A2A, (int) (at * 100));
        stage.glow(stage.light, here[0], here[1], here[2] + 4, 15 + 3 * sin(t * 50), alpha(0xFFFFD890, 0.5f + 0.4f * smooth(t, CLASHES[2], BREAK)));
    }

    private float[] meet(Stage stage, float t) {
        pose(t);
        hand(stage, horror);
        float[] a = stage.world(0, -10, 0);
        hand(stage, hero);
        float[] b = stage.world(0, -10, 0);
        stage.still();
        return new float[] {(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2};
    }

    /** Dead ground with some graves behind the two. */
    protected void graves(Stage stage, float t, float shown) {
        ground(stage, 58 * quick(t, 0, 0.7f), 3, 0, far -> {
            int gx = Math.round(x);
            int gz = Math.round(z);
            y = 1.4f * noise(gx * 0.08f + 20, 3, gz * 0.08f + 20) - 1.1f;
            colour = alpha(bright(hash(gx, 2, gz) < 0.3f ? 0xFF4B5340 : 0xFF3A3630, 0.6f + 0.45f * hash(gx, 3, gz)), shown * clamp((58 - far) * 0.09f));
        });
        for (int i = 0; i < 7; i++) {
            float px = (i - 3) * 17 + 6 * hash(i, 1, 44);
            float up = pop(t, 0.1f + 0.05f * i, 0.6f + 0.05f * i);
            stage.place(px, 0, -34 - 12 * hash(i, 2, 44), 0.5f * (hash(i, 3, 44) - 0.5f), 0, 0.2f * (hash(i, 4, 44) - 0.5f), up);
            for (int gx = -2; gx <= 2; gx++) for (int gy = 0; gy <= 5; gy++) {
                if (gy == 5 && Math.abs(gx) == 2) continue;
                stage.cube(gx * 2, gy * 2, 0, 1.01f, 0, alpha(bright(0xFF6A6E74, 0.55f + 0.3f * hash(gx + i * 9, gy, 2)), shown), 0, 23);
            }
        }
        stage.still();
        motes(stage, stage.light, t, 60, 0.04f, 0.24f, alpha(0xFF9FE07A, 0.35f * shown));
    }

    protected static List<Cue> battle() {
        List<Cue> cues = new ArrayList<>(List.of(cue(0.4, SoundEvents.ZOMBIE_AMBIENT, 1, 0.6), cue(CLASHES[2] + 0.3, SoundEvents.GRINDSTONE_USE, 0.7, 1.4), cue(CLASHES[2] + 0.5, SoundEvents.ZOMBIE_AMBIENT, 0.8, 0.8)));
        for (float at : CLASHES) {
            cues.add(cue(at - 0.2, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.7));
            cues.add(cue(at, SoundEvents.ANVIL_LAND, 0.5, 1.5));
            cues.add(cue(at, SoundEvents.SHIELD_BLOCK, 1, 1.2));
        }
        return cues;
    }
}
