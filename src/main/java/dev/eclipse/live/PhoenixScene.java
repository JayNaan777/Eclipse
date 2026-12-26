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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.sounds.SoundEvents;

/** Ash falls into a puddle, builds a block, catches fire, becomes a phoenix, and falls apart into ash again. */
final class PhoenixScene extends Film {
    private static final float BUILD = 2.2f;
    private static final float READY = 3.9f;
    private static final float FIRE = 5.1f;
    private static final float TITLE = FIRE + 1.5f;
    private static final float SNAP = 9.4f;
    private static final float END = 13.2f;

    /** The block of ash, in cubes along each side. */
    private static final int SIDE = 15;
    private static final int GRAINS = SIDE * SIDE * SIDE;
    private static final int EMBERS = 260;
    private static final int FLAKES = 110;

    private static final int BODY = 0;
    private static final int RIGHT = 1;
    private static final int LEFT = 2;
    private static final int TAIL = 3;

    private static final float[] FIRE_AT = {0, 0.34f, 0.62f, 0.85f, 1};
    private static final int[] FIRE_COLOURS = {0xFF8C1206, 0xFFDD360A, 0xFFFF8416, 0xFFFFC43A, 0xFFFFF2A8};

    /** A cube of the bird, in the space of its part: a wing starts at the shoulder and points to the right. */
    private record Cube(int x, int y, int z, int part, int colour) {}

    // The bird.
    private final Cube[] bird;
    private final int[] faces;
    /** When each cube turns to ash, and the first of its neighbours, which bares its side. */
    private final float[] snap;
    private final float[] bared;

    // The ash. Each grain has a place in the puddle and one in the block.
    private final float[] puddleX = new float[GRAINS];
    private final float[] puddleY = new float[GRAINS];
    private final float[] puddleZ = new float[GRAINS];
    private final float[] fallAt = new float[GRAINS];
    private final int[] blockX = new int[GRAINS];
    private final int[] blockY = new int[GRAINS];
    private final int[] blockZ = new int[GRAINS];
    private final int[] blockFaces = new int[GRAINS];
    private final float[] vein = new float[GRAINS];
    private final int[] ash = new int[GRAINS];
    /** The grain each cube of the bird is made of. */
    private final int[] madeOf;

    PhoenixScene() {
        List<Cube> cubes = buildBird();
        cubes.sort(Comparator.comparingDouble(PhoenixScene::restX));
        bird = cubes.toArray(Cube[]::new);
        faces = new int[bird.length];
        snap = new float[bird.length];
        bared = new float[bird.length];
        Map<Long, Integer> places = new HashMap<>();
        for (int i = 0; i < bird.length; i++) {
            Cube cube = bird[i];
            places.put(key(cube.part, cube.x, cube.y, cube.z), i);
            float across = 0.5f - restX(cube) / 78;
            snap[i] = SNAP + 1.75f * across + 0.55f * noise(restX(cube) * 0.22f, cube.y * 0.22f, cube.z * 0.22f + cube.part * 9) + 0.12f * hash(i, 1, 1);
        }
        int[][] sides = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        for (int i = 0; i < bird.length; i++) {
            Cube cube = bird[i];
            bared[i] = snap[i];
            for (int side = 0; side < 6; side++) {
                Integer next = places.get(key(cube.part, cube.x + sides[side][0], cube.y + sides[side][1], cube.z + sides[side][2]));
                if (next != null) bared[i] = Math.min(bared[i], snap[next]);
                // The left wing is the right one in a mirror.
                else faces[i] |= 1 << (cube.part == LEFT && side < 2 ? 1 - side : side);
            }
        }
        madeOf = new int[bird.length];
        buildAsh();
    }

    private static long key(int part, int x, int y, int z) {
        return ((part * 256L + x + 128) * 256 + y + 128) * 256 + z + 128;
    }

    private static float restX(Cube cube) {
        return cube.part == RIGHT ? cube.x + 4 : cube.part == LEFT ? -cube.x - 4 : cube.x;
    }

    /** From dark red over orange to a pale yellow. */
    static int fire(float heat) {
        float at = clamp(heat);
        int step = 1;
        while (step < FIRE_AT.length - 1 && at > FIRE_AT[step]) step++;
        return blend(FIRE_COLOURS[step - 1], FIRE_COLOURS[step], (at - FIRE_AT[step - 1]) / (FIRE_AT[step] - FIRE_AT[step - 1]));
    }

    // ---- The bird ----

    private static List<Cube> buildBird() {
        Map<Long, Cube> cubes = new HashMap<>();
        for (int x = -7; x <= 7; x++) {
            for (int y = -11; y <= 19; y++) {
                for (int z = -7; z <= 9; z++) {
                    boolean torso = in(x, y, z, 0, 0, 0, 5.3f, 8, 4.9f) || in(x, y, z, 0, 2.5f, 1.4f, 4.7f, 5, 4.6f);
                    boolean hips = in(x, y, z, 0, -6, -1.2f, 3.6f, 4.6f, 3.4f);
                    boolean neck = y >= 5 && y <= 12 && in(x, 0, z, 0, 0, 0.4f + (y - 5) * 0.16f, 2.7f, 1, 2.9f);
                    boolean head = in(x, y, z, 0, 14, 1.8f, 4.9f, 4.1f, 4.4f);
                    if (torso || hips || neck || head) put(cubes, BODY, x, y, z, y >= 11 ? headColour(x, y, z) : bodyColour(x, y, z));
                }
            }
        }
        // Beak, with a hooked tip that hangs down.
        for (int z = 5; z <= 9; z++) {
            int wide = z < 8 ? 1 : 0;
            for (int x = -wide; x <= wide; x++) {
                put(cubes, BODY, x, 13, z, 0xFFFFE27A);
                put(cubes, BODY, x, 12, z, 0xFFFFB52E);
            }
        }
        put(cubes, BODY, 0, 11, 9, 0xFFE08A14);
        put(cubes, BODY, 0, 10, 9, 0xFFB45F0C);
        // Bright eyes under dark brows that slope to the beak.
        for (int side = -1; side <= 1; side += 2) {
            for (int x = 2; x <= 4; x++) {
                put(cubes, BODY, side * x, 14, x == 4 ? 5 : 6, x == 2 ? 0xFF2A0503 : 0xFFFFF7C8);
                put(cubes, BODY, side * x, x == 4 ? 16 : 15, x == 4 ? 5 : 6, 0xFF6E0C05);
            }
        }
        // Three plumes on the head.
        for (int plume = -1; plume <= 1; plume++) {
            for (float s = 0; s <= 1; s += 0.06f) {
                float reach = plume == 0 ? 9 : 6.5f;
                int px = Math.round(plume * (1.4f + 3.4f * s));
                int py = Math.round(16.5f + reach * s - (plume == 0 ? 0 : 2 * s * s));
                int pz = Math.round(1 - 5.5f * s * s);
                put(cubes, BODY, px, py, pz, fire(0.4f + 0.6f * s));
                if (s > 0.75f) put(cubes, BODY, px, py, pz + 1, fire(0.95f));
            }
        }
        // Feet.
        for (int side = -1; side <= 1; side += 2) {
            for (int y = -11; y <= -9; y++) put(cubes, BODY, side * 2, y, 1, 0xFFC87A14);
            for (int toe = -1; toe <= 1; toe++) put(cubes, BODY, side * 2 + toe, -12, 2, 0xFFE09A22);
        }
        for (int side = 0; side < 2; side++) buildWing(cubes, side == 0 ? RIGHT : LEFT);
        // Seven tail plumes with a golden eye at the end.
        for (int plume = -3; plume <= 3; plume++) {
            float angle = plume * 0.235f;
            float reach = 23 - Math.abs(plume) * 3;
            for (float s = 0; s <= 1; s += 0.02f) {
                float bend = Math.signum(plume) * s * s * 3;
                float wide = s > 0.8f ? 2.1f : 1.15f - 0.35f * s;
                for (float w = -wide; w <= wide; w += 0.45f) {
                    float px = (float) Math.sin(angle) * reach * s + bend + (float) Math.cos(angle) * w;
                    float py = -(float) Math.cos(angle) * reach * s + (float) Math.sin(angle) * w;
                    boolean eye = s > 0.86f && s < 0.95f && Math.abs(w) < 0.9f;
                    put(cubes, TAIL, Math.round(px), Math.round(py), -(Math.abs(plume) % 2), eye ? 0xFFC41E0A : bright(fire(0.12f + 0.84f * s), Math.abs(w) > wide * 0.7f ? 0.82f : 1));
                }
            }
        }
        return new ArrayList<>(cubes.values());
    }

    private static boolean in(float x, float y, float z, float cx, float cy, float cz, float rx, float ry, float rz) {
        float dx = (x - cx) / rx;
        float dy = (y - cy) / ry;
        float dz = (z - cz) / rz;
        return dx * dx + dy * dy + dz * dz <= 1;
    }

    private static int bodyColour(int x, int y, int z) {
        float front = clamp((z + 1.5f) / 5.5f);
        float chest = front * clamp(1.15f - Math.abs(y - 1) / 9f - Math.abs(x) / 9f);
        int colour = blend(blend(0xFF9C160A, 0xFFF2620F, front), 0xFFFFCE58, chest * 0.95f);
        // Rows of small feathers, each shifted by one.
        boolean edge = Math.floorMod(y, 3) == 0;
        boolean gap = Math.floorMod(x + Math.floorDiv(y, 3), 2) == 0;
        return bright(colour, (edge ? 0.86f : gap ? 1.04f : 0.97f) + 0.06f * (hash(x, y, z) - 0.5f));
    }

    private static int headColour(int x, int y, int z) {
        float front = clamp(z / 6f);
        int colour = blend(0xFFC4260A, 0xFFFF9826, front * 0.75f + clamp((y - 12) / 9f) * 0.2f);
        return bright(colour, 0.97f + 0.08f * (hash(x, y, z) - 0.5f));
    }

    private static float arm(float along) {
        return 8 * (float) Math.sin(Math.min(1, along / 15) * Math.PI / 2) - (along > 15 ? (along - 15) * (along - 15) * 0.09f : 0);
    }

    private static void buildWing(Map<Long, Cube> cubes, int part) {
        int feathers = 14;
        // Long feathers behind, short ones over their roots, then the arm itself.
        for (int layer = 0; layer < 2; layer++) {
            for (int f = 0; f < feathers; f++) {
                float share = f / (feathers - 1f);
                float root = 0.5f + 21 * share;
                double angle = Math.toRadians(-100 + 84 * Math.pow(share, 1.35));
                float reach = layer == 0 ? 11.5f + 7.5f * (float) Math.sin(Math.PI * 0.86 * Math.pow(share, 0.85)) : 6.5f;
                float wide = layer == 0 ? 1.5f : 1.3f;
                for (float s = 0; s <= 1; s += 0.025f) {
                    float taper = wide * (s > 0.8f ? (float) Math.sqrt(Math.max(0, 1 - (s - 0.8f) * (s - 0.8f) * 22)) : 1);
                    for (float w = -taper; w <= taper; w += 0.45f) {
                        float px = root + (float) Math.cos(angle) * reach * s - (float) Math.sin(angle) * w;
                        float py = arm(root) + (float) Math.sin(angle) * reach * s + (float) Math.cos(angle) * w;
                        if (px < -1) continue;
                        float heat = layer == 0 ? 0.16f + 0.84f * s : 0.04f + 0.5f * s;
                        float shade = w < -taper * 0.55f ? 0.74f : w > taper * 0.7f ? 1.08f : 1;
                        put(cubes, part, Math.round(px), Math.round(py), layer == 0 ? -(f % 2) : 1, bright(fire(heat), shade * (0.97f + 0.06f * hash(f, (int) (s * 12), layer))));
                    }
                }
            }
        }
        for (float along = 0; along <= 23; along += 0.4f) {
            float thick = 1.9f - along * 0.045f;
            for (float a = -thick; a <= thick; a += 0.5f) {
                for (float b = -thick; b <= thick; b += 0.5f) {
                    if (a * a + b * b > thick * thick) continue;
                    put(cubes, part, Math.round(along), Math.round(arm(along) + a), Math.round(b * 0.8f + 0.4f), a > thick * 0.35f ? 0xFFFFB02C : 0xFFB4200A);
                }
            }
        }
    }

    private static void put(Map<Long, Cube> cubes, int part, int x, int y, int z, int colour) {
        cubes.put(key(part, x, y, z), new Cube(x, y, z, part, colour));
    }

    /** Where a cube of the bird is. It only depends on the time, so a cube can stop and leave the rest flying. */
    private void pose(int i, float t) {
        Cube cube = bird[i];
        float opened = opened(t);
        float beating = smooth(t, FIRE + 1.1f, FIRE + 1.9f);
        double turn = (t - FIRE) * Math.TAU / 1.25;
        float beat = (float) Math.sin(turn) * beating;
        float lift = mix(13, 31, smooth(t, FIRE, FIRE + 1)) - (float) Math.cos(turn - 0.9) * 1.1f * beating;
        roll = 0;
        x = cube.x;
        y = cube.y;
        z = cube.z;
        if (cube.part == RIGHT || cube.part == LEFT) {
            float along = cube.x / 30f;
            roll = (1 - opened) * 1.3f + 0.12f + (beat * (0.2f + 0.3f * along) + (float) Math.sin(turn - 1.1) * 0.18f * along * beating);
            float cos = (float) Math.cos(roll);
            float sin = (float) Math.sin(roll);
            float px = cube.x * mix(0.4f, 1, opened);
            x = px * cos - cube.y * sin + 4;
            y = px * sin + cube.y * cos + 3;
            z = cube.z - 1 + along * along * 5 * (1.2f - opened) + (float) Math.cos(turn) * along * 1.6f * beating - along * 2;
            if (cube.part == LEFT) {
                x = -x;
                roll = -roll;
            }
        } else if (cube.part == TAIL) {
            float along = -cube.y / 22f;
            x += (float) Math.sin(t * 2.6f - along * 2.6f) * along * 2.4f;
            y = cube.y * mix(0.5f, 1, opened) - 6;
            z += -2 - along * 4 + (float) Math.cos(t * 2.1f - along * 3) * along * 1.5f;
        }
        y += lift;
    }

    /** How far the wings are open, a little too far at first. */
    private static float opened(float t) {
        float at = clamp((t - FIRE - 0.4f) / 0.95f) - 1;
        return 1 + 2.4f * at * at * at + 1.4f * at * at;
    }

    // ---- The ash ----

    private void buildAsh() {
        // A heap, thick in the middle. The first grains land there and the puddle grows outwards.
        Map<Integer, Integer> heights = new HashMap<>();
        for (int i = 0; i < GRAINS; i++) {
            float share = i / (float) GRAINS;
            float angle = (float) Math.TAU * hash(i, 5, 2);
            float edge = 23 * (0.78f + 0.4f * noise((float) Math.cos(angle) * 1.6f + 7, (float) Math.sin(angle) * 1.6f + 7, 3));
            float reach = edge * (0.25f + 0.75f * share) * (float) Math.sqrt(hash(i, 8, 3));
            int px = Math.round((float) Math.cos(angle) * reach);
            int pz = Math.round((float) Math.sin(angle) * reach);
            int height = heights.merge(px * 1000 + pz, 1, Integer::sum);
            puddleX[i] = px;
            puddleY[i] = 0.62f * (float) Math.sqrt(height) - 0.4f;
            puddleZ[i] = pz;
            fallAt[i] = 0.2f + (BUILD - 1.35f) * share + 0.2f * hash(i, 4, 4);
            float tone = hash(i, 2, 9);
            ash[i] = bright(tone < 0.12f ? 0xFF5B5652 : tone > 0.88f ? 0xFFC2BDB6 : 0xFF918B85, 0.88f + 0.24f * hash(i, 6, 1));
        }
        // From left to right, as the bird is, so its cubes don't cross on their way.
        for (int i = 0; i < GRAINS; i++) {
            blockX[i] = i / (SIDE * SIDE) - SIDE / 2;
            blockY[i] = i / SIDE % SIDE;
            blockZ[i] = i % SIDE - SIDE / 2;
            vein[i] = Math.abs(noise(blockX[i] * 0.31f + 20, blockY[i] * 0.31f, blockZ[i] * 0.31f + 20) - 0.5f) * 2;
            blockFaces[i] = (blockX[i] == SIDE / 2 ? 1 : 0) | (blockX[i] == -(SIDE / 2) ? 2 : 0) | (blockY[i] == SIDE - 1 ? 4 : 0) | (blockY[i] == 0 ? 8 : 0)
                | (blockZ[i] == SIDE / 2 ? 16 : 0) | (blockZ[i] == -(SIDE / 2) ? 32 : 0);
        }
        for (int i = 0; i < bird.length; i++) madeOf[i] = Math.min(GRAINS - 1, (int) ((i + hash(i, 7, 7)) / bird.length * GRAINS));
    }

    /** Where a grain is until the fire: falling, in the puddle, on its way, or in the block. */
    private void grain(int i, float t) {
        float fallen = clamp((t - fallAt[i]) / 0.55f);
        float up = 1 - fallen * fallen;
        float swirl = hash(i, 9, 9) * 6.3f + fallen * 2.5f;
        x = puddleX[i] + (float) Math.cos(swirl) * 5 * (1 - fallen);
        y = puddleY[i] + up * (22 + 8 * hash(i, 3, 1));
        z = puddleZ[i] + (float) Math.sin(swirl) * 5 * (1 - fallen);
        roll = (1 - fallen) * 3;
        float start = BUILD + (READY - BUILD - 0.8f) * (blockY[i] + hash(i, 1, 6)) / SIDE;
        if (t <= start) return;
        float gone = smooth(t, start, start + 0.8f);
        float arc = (float) Math.sin(Math.PI * gone);
        float px = mix(x, blockX[i], gone);
        float pz = mix(z, blockZ[i], gone);
        // Around the block on the way in.
        float cos = (float) Math.cos(arc * 1.5f);
        float sin = (float) Math.sin(arc * 1.5f);
        x = px * cos - pz * sin;
        z = px * sin + pz * cos;
        y = mix(y, blockY[i] + 0.5f, gone) + arc * (3 + 7 * hash(i, 2, 2));
        roll = arc * 2;
    }

    // ---- The film ----

    @Override
    public float length() {
        return END;
    }

    @Override
    public void draw(Stage stage, String label, float t) {
        float shown = smooth(t, 0, 0.7f) * (1 - smooth(t, END - 0.9f, END));
        float heat = smooth(t, READY + 0.05f, FIRE);
        float burst = t < FIRE ? 0 : (float) Math.exp(-(t - FIRE) * 3.2);
        float shake = heat * heat * 0.0035f * (t < FIRE ? 1 : 0) + burst * 0.018f;
        float low = smooth(t, BUILD, READY);
        float free = smooth(t, FIRE - 0.05f, FIRE + 1.1f);
        stage.camera(
            mix(-0.5f, 0.42f, smooth(t, 0, END)),
            mix(mix(0.62f, 0.3f, low), 0.05f, free),
            mix(mix(64, 50, low) - 7 * heat, 104 - 4 * smooth(t, FIRE + 1, SNAP) + 6 * smooth(t, SNAP, END), free),
            mix(mix(3, 8, low), 22, free),
            (float) Math.sin(t * 71) * shake, (float) Math.cos(t * 83) * shake);
        stage.dim(shown);
        flakes(stage, t, shown);
        stage.wave(stage.back, -0.6f, 0.1f, 44, alpha(0xB0000000, shown));
        if (t < FIRE) ash(stage, t, heat, shown);
        else bird(stage, t);
        embers(stage, t);
        lights(stage, t, heat, burst);
        title(stage, label, "PHOENIX", t, TITLE, SNAP + 0.35f, 0xFFFFF4B4, 0xFFF2560E, Leave.BLOW);
    }

    /** Fine ash in the air, all the way through. */
    private static void flakes(Stage stage, float t, float shown) {
        for (int i = 0; i < FLAKES; i++) {
            float fall = hash(i, 1, 40) + t * (0.05f + 0.07f * hash(i, 2, 40));
            float high = 62 * (1 - fall % 1);
            float wx = (hash(i, 3, 40) - 0.5f) * 130 + (float) Math.sin(t * 0.9f + i) * 3;
            float wz = hash(i, 4, 40) * 60 - 45;
            stage.spark(stage.solid, wx, high, wz, 0.16f + 0.2f * hash(i, 5, 40), t + i, alpha(0xFFB4AEA8, 0.5f * shown * smooth(high, 0, 8)));
        }
    }

    private void ash(Stage stage, float t, float heat, float shown) {
        boolean done = t >= READY;
        float swell = 1 + 0.07f * heat * heat * heat;
        // It lands with a little weight.
        float squash = done ? 1 - 0.07f * (float) (Math.sin((t - READY) * 22) * Math.exp(-(t - READY) * 9)) : 1;
        for (int i = 0; i < GRAINS; i++) {
            if (t < fallAt[i] || done && blockFaces[i] == 0) continue;
            grain(i, t);
            int colour = ash[i];
            float glow = 0;
            if (heat > 0) {
                float hot = clamp((heat * 0.22f + 0.5f * smooth(t, FIRE - 0.3f, FIRE) - vein[i]) / 0.1f);
                float flicker = 0.85f + 0.15f * (float) Math.sin(t * 17 + vein[i] * 40);
                colour = blend(colour, fire((0.2f + 0.45f * hot + 0.35f * heat) * flicker), hot);
                glow = hot;
            }
            stage.cube(x * swell / squash, y * swell * squash, z * swell / squash, 0.52f * swell, roll, alpha(colour, shown * clamp((t - fallAt[i]) * 5)), glow, done ? blockFaces[i] : Stage.ALL);
        }
    }

    private void bird(Stage stage, float t) {
        for (int i = 0; i < bird.length; i++) {
            float turned = t - snap[i];
            if (turned > 0) {
                dust(stage, i, t, turned);
                continue;
            }
            float came = clamp((t - FIRE - 0.14f * hash(i, 5, 5)) / 0.85f);
            came = 1 - (1 - came) * (1 - came) * (1 - came);
            pose(i, t);
            int colour = bird[i].colour;
            if (came < 1) {
                int from = madeOf[i];
                float out = (float) Math.sin(Math.PI * came);
                float turn = (float) Math.TAU * hash(i, 6, 6);
                x = mix(blockX[from], x, came) + (float) Math.cos(turn) * out * 7;
                y = mix(blockY[from] + 0.5f, y, came) + (hash(i, 7, 6) - 0.3f) * out * 12;
                z = mix(blockZ[from], z, came) + (float) Math.sin(turn) * out * 9;
                roll += out * 3;
                colour = blend(fire(0.45f + 0.55f * hash(i, 8, 6)), colour, smooth(came, 0.55f, 1));
            }
            // Light runs through the feathers, and the edge that falls apart next is glowing.
            float wave = (float) Math.sin(Math.abs(restX(bird[i])) * 0.2f + bird[i].y * 0.13f - t * 6.5f);
            colour = bright(colour, 1 + 0.2f * wave * wave * wave + 0.05f * (float) Math.sin(t * 11 + i));
            float edge = clamp(1 + turned / 0.2f);
            if (edge > 0) colour = blend(colour, 0xFFFFE9A0, edge * 0.9f);
            boolean whole = came >= 1 && t < bared[i];
            if (whole && faces[i] == 0) continue;
            stage.cube(x, y, z, 0.52f, roll, colour, 0.62f + 0.3f * edge, whole ? faces[i] : Stage.ALL);
        }
        // Ash the bird did not need burns up.
        float since = t - FIRE;
        if (since > 1.1f) return;
        for (int i = 0; i < GRAINS; i += 5) {
            float speed = 20 + 60 * hash(i, 1, 70);
            float reach = speed * (1 - (float) Math.exp(-since * 2.4)) / 2.4f;
            float turn = (float) Math.TAU * hash(i, 2, 70);
            float up = hash(i, 3, 70) * 1.5f - 0.25f;
            stage.spark(stage.light, blockX[i] + (float) Math.cos(turn) * reach, Math.max(0, blockY[i] + up * reach - since * since * 9), blockZ[i] + (float) Math.sin(turn) * reach,
                0.55f * (1 - since / 1.1f), since * 9 + i, fire(1 - since * 0.8f));
        }
    }

    /** A cube that came loose: it cools to ash, and the wind takes it or it falls to the ground. */
    private void dust(Stage stage, int i, float t, float loose) {
        boolean heavy = hash(i, 1, 90) < 0.3f;
        float life = heavy ? END - snap[i] : 1.5f + 0.9f * hash(i, 2, 90);
        if (loose >= life) return;
        pose(i, snap[i]);
        float wind = 0.6f + 0.8f * hash(i, 3, 90);
        float curl = (float) Math.sin(loose * 3.1f + y * 0.21f + hash(i, 4, 90) * 2) * loose * 2.6f;
        if (heavy) {
            float drop = loose * loose * 17 * wind;
            float ground = 0.4f + 0.5f * hash(i, 6, 90);
            float landed = clamp((y - ground) / Math.max(0.01f, drop));
            x += (loose * 5 * wind + (hash(i, 5, 90) - 0.5f) * 8 * loose) * landed + curl * 0.3f;
            z += (hash(i, 9, 90) - 0.5f) * 26 * (1 - (float) Math.exp(-loose * 2));
            y = Math.max(ground, y - drop);
        } else {
            x += (loose * 5 + loose * loose * 13) * wind;
            y += curl + loose * 3.5f * (hash(i, 7, 90) - 0.25f) * 2;
            z += (float) Math.cos(loose * 2.7f + x * 0.12f) * loose * 3;
        }
        int gray = ash[i % GRAINS];
        int colour = loose < 0.16f ? blend(0xFFFFE9A0, 0xFFE8500E, loose / 0.16f) : blend(0xFFE8500E, gray, (loose - 0.16f) / 0.35f);
        float left = heavy ? 1 - smooth(t, END - 1, END - 0.2f) : 1 - smooth(loose, life * 0.55f, life);
        stage.cube(x, y, z, 0.52f * mix(0.45f, 1, left) * (1 - 0.25f * clamp(loose * 2)), roll + loose * 4 * (hash(i, 8, 90) - 0.5f), alpha(colour, left), 0.6f * (1 - clamp(loose * 2)), Stage.ALL);
    }

    /** Sparks that rise from the hot block and later from the feathers. */
    private void embers(Stage stage, float t) {
        for (int i = 0; i < EMBERS; i++) {
            float life = 0.9f + 1.1f * hash(i, 1, 60);
            float round = t / life + hash(i, 2, 60);
            float age = (round - (float) Math.floor(round)) * life;
            float born = t - age;
            int pick = (int) Math.floor(round);
            if (born < READY + 0.2f || born > SNAP + 1.6f || born > FIRE - 0.1f && born < FIRE + 0.3f) continue;
            if (born < FIRE) {
                if (hash(i, pick, 3) > smooth(born, READY, FIRE)) continue;
                int from = (int) (hash(i, pick, 1) * GRAINS);
                x = blockX[from];
                y = blockY[from];
                z = blockZ[from];
            } else {
                int from = (int) (hash(i, pick, 2) * bird.length);
                if (born > snap[from]) continue;
                pose(from, born);
            }
            float share = age / life;
            float size = (0.2f + 0.34f * hash(i, 4, 60)) * (1 - share);
            float wx = x + (float) Math.sin(age * 4 + i) * 1.6f * age;
            float wy = y + age * (5 + 8 * hash(i, 5, 60));
            float wz = z + 1.5f + (float) Math.cos(age * 3 + i) * 1.6f * age;
            stage.spark(stage.light, wx, wy, wz, size, age * 5 + i, alpha(fire(1 - share * 0.85f), 0.95f));
            stage.spark(stage.light, wx, wy, wz, size * 2.6f, age * 5 + i, alpha(fire(0.6f - share * 0.4f), 0.22f * (1 - share)));
        }
    }

    private void lights(Stage stage, float t, float heat, float burst) {
        if (t < FIRE) {
            float pulse = heat * (0.88f + 0.12f * (float) Math.sin(t * 13));
            stage.glow(stage.lightBehind, 0, 8, 0, 34 * pulse, alpha(0xFFFF5A10, 0.6f * pulse));
            stage.glow(stage.light, 0, 8, 7, 20 * pulse, alpha(0xFFFF7A20, 0.38f * pulse));
            stage.wave(stage.lightBehind, 0, 9, 15 * heat + 0.01f, alpha(0xFFFF5A10, 0.4f * pulse));
            float dust = t - READY;
            if (dust > 0 && dust < 0.6f) stage.wave(stage.lightBehind, 0.2f, 9 + dust * 32, 5, alpha(0xFF9A948E, 0.35f * (1 - dust / 0.6f)));
            stage.flash(alpha(0xFFFFE2A8, 0.75f * smooth(t, FIRE - 0.09f, FIRE)));
            return;
        }
        float since = t - FIRE;
        float alive = smooth(t, FIRE, FIRE + 0.5f) * (1 - smooth(t, SNAP + 0.5f, SNAP + 2.1f));
        float breath = 0.94f + 0.06f * (float) Math.sin(t * 5);
        stage.rays(0, 33, -8, 78 * alive, t * 0.13f, alpha(0xFFFFA63A, 0.24f * alive));
        stage.glow(stage.lightBehind, 0, 32, -8, 66 * breath, alpha(0xFFE8450A, 0.46f * alive));
        stage.glow(stage.lightBehind, 0, 34, -6, 34 * breath, alpha(0xFFFFB648, 0.42f * alive));
        stage.glow(stage.light, 0, 33, 6, 17, alpha(0xFFFF9A30, 0.2f * alive));
        for (int side = -1; side <= 1; side += 2) {
            for (int spot = 1; spot <= 3; spot++) stage.glow(stage.light, side * (5 + 9 * spot), 35, 3, 13, alpha(0xFFFF7A1A, 0.11f * alive));
        }
        stage.wave(stage.lightBehind, 0, 0.1f, 40, alpha(0xFFFF6A18, 0.3f * alive));
        for (int ring = 0; ring < 2; ring++) {
            float out = since - ring * 0.13f;
            if (out > 0 && out < 1) stage.wave(stage.lightBehind, 1, 8 + 95 * (1 - (1 - out) * (1 - out)), 9 - 5 * ring, alpha(ring == 0 ? 0xFFFFB24A : 0xFFFFF0C0, 0.85f * (1 - out) * (1 - out)));
        }
        stage.glow(stage.light, 0, 14, 8, 60 * burst + 0.01f, alpha(0xFFFF9A3C, 0.55f * burst));
        stage.flash(alpha(0xFFFFF0CC, 0.85f * (float) Math.exp(-since * 11)));
    }

    @Override
    public List<Cue> cues() {
        return List.of(
            new Cue(0.2f, SoundEvents.SAND_FALL, 0.9f, 0.6f), new Cue(0.8f, SoundEvents.SAND_FALL, 0.9f, 0.7f), new Cue(1.4f, SoundEvents.SAND_FALL, 0.9f, 0.6f),
            new Cue(BUILD, SoundEvents.SAND_PLACE, 1, 0.6f), new Cue(BUILD + 0.35f, SoundEvents.SAND_PLACE, 1, 0.75f), new Cue(BUILD + 0.7f, SoundEvents.SAND_PLACE, 1, 0.9f),
            new Cue(BUILD + 1.05f, SoundEvents.SAND_PLACE, 1, 1.05f), new Cue(READY - 0.05f, SoundEvents.STONE_PLACE, 1, 0.5f),
            new Cue(READY + 0.2f, SoundEvents.FIRE_AMBIENT, 1, 0.8f), new Cue(READY + 0.7f, SoundEvents.FIRE_AMBIENT, 1, 1.2f),
            new Cue(FIRE - 0.08f, SoundEvents.FLINTANDSTEEL_USE, 1, 0.8f), new Cue(FIRE, SoundEvents.FIRECHARGE_USE, 1, 0.6f), new Cue(FIRE, SoundEvents.BLAZE_SHOOT, 1, 0.5f),
            new Cue(FIRE + 0.45f, SoundEvents.PHANTOM_FLAP, 1, 0.6f), new Cue(FIRE + 0.75f, SoundEvents.TOTEM_USE, 0.6f, 1.2f), new Cue(FIRE + 1.9f, SoundEvents.PHANTOM_FLAP, 1, 0.7f),
            new Cue(FIRE + 3.15f, SoundEvents.PHANTOM_FLAP, 1, 0.7f), new Cue(SNAP, SoundEvents.FIRE_EXTINGUISH, 0.5f, 0.6f), new Cue(SNAP + 0.5f, SoundEvents.SAND_BREAK, 0.8f, 0.6f),
            new Cue(SNAP + 1.1f, SoundEvents.SAND_FALL, 0.9f, 0.5f), new Cue(SNAP + 1.8f, SoundEvents.SAND_FALL, 0.7f, 0.5f));
    }
}
