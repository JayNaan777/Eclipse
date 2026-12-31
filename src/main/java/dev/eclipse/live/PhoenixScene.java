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

/** Ash falls into a puddle, builds a block and catches fire. The pet was inside: its head, which grows wings of flames, and then falls apart into ash again. */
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

    private static final int HEAD = 0;
    private static final int RIGHT = 1;
    private static final int LEFT = 2;
    /** Where the wings start, on the sides of the head. */
    private static final int ROOT = 7;
    private static final int FLAMES = 6;

    private static final float[] FIRE_AT = {0, 0.34f, 0.62f, 0.85f, 1};
    private static final int[] FIRE_COLOURS = {0xFF8C1206, 0xFFDD360A, 0xFFFF8416, 0xFFFFC43A, 0xFFFFF2A8};

    /** A cube of the pet, in the space of its part: a wing starts at the side of the head and points to the right. */
    private record Cube(int x, int y, int z, int part, int colour) {}

    // The pet.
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
    /** The grain each cube of the pet is made of. */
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
            float across = 0.5f - restX(cube) / 74;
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
        return cube.part == RIGHT ? cube.x + ROOT : cube.part == LEFT ? -cube.x - ROOT : cube.x;
    }

    /** From dark red over orange to a pale yellow. */
    static int fire(float heat) {
        float at = clamp(heat);
        int step = 1;
        while (step < FIRE_AT.length - 1 && at > FIRE_AT[step]) step++;
        return blend(FIRE_COLOURS[step - 1], FIRE_COLOURS[step], (at - FIRE_AT[step - 1]) / (FIRE_AT[step] - FIRE_AT[step - 1]));
    }

    // ---- The pet ----

    private static List<Cube> buildBird() {
        Map<Long, Cube> cubes = new HashMap<>();
        // As big as the block of ash it comes out of.
        Voxels head = Textures.head(Textures.PHOENIX, 2);
        for (int i = 0; i < head.size; i++) put(cubes, HEAD, head.x[i], head.y[i], head.z[i], head.colour[i]);
        for (int part = RIGHT; part <= LEFT; part++) for (int flame = 0; flame < FLAMES; flame++) buildFlame(cubes, part, flame);
        return new ArrayList<>(cubes.values());
    }

    /** One tongue of a wing. The upper ones are longer, and all of them bend upwards. */
    private static void buildFlame(Map<Long, Cube> cubes, int part, int flame) {
        float share = flame / (FLAMES - 1f);
        double angle = Math.toRadians(-42 + 62 * share);
        float reach = 14 + 14 * share;
        for (float s = 0; s <= 1; s += 0.015f) {
            float px = (float) Math.cos(angle) * reach * s;
            float py = -4 + 7 * share + (float) Math.sin(angle) * reach * s + 7 * s * s;
            float wide = 2.3f * (float) Math.pow(1 - s, 0.7) + 0.2f;
            for (float w = -wide; w <= wide; w += 0.45f) {
                float core = 1 - Math.abs(w) / wide;
                put(cubes, part, Math.round(px - (float) Math.sin(angle) * w), Math.round(py + (float) Math.cos(angle) * w), -1 - flame % 2, fire(0.95f - 0.7f * s + 0.3f * core));
            }
        }
    }

    private static void put(Map<Long, Cube> cubes, int part, int x, int y, int z, int colour) {
        cubes.put(key(part, x, y, z), new Cube(x, y, z, part, colour));
    }

    /** Where a cube of the pet is. It only depends on the time, so a cube can stop and leave the rest flying. */
    private void pose(int i, float t) {
        Cube cube = bird[i];
        float opened = opened(t);
        float beating = smooth(t, FIRE + 1.1f, FIRE + 1.9f);
        double turn = (t - FIRE) * Math.TAU / 1.25;
        // It starts where the block of ash was.
        float lift = mix(SIDE / 2f, 22, smooth(t, FIRE + 0.3f, FIRE + 1.3f)) - (float) Math.cos(turn - 0.9) * 1.1f * beating;
        roll = 0;
        x = cube.x;
        y = cube.y;
        z = cube.z;
        if (cube.part == HEAD) {
            float yaw = look(t);
            x = cube.x * (float) Math.cos(yaw) + cube.z * (float) Math.sin(yaw);
            z = cube.z * (float) Math.cos(yaw) - cube.x * (float) Math.sin(yaw);
        } else {
            float along = cube.x / 30f;
            roll = (1 - opened) * -0.9f + (float) Math.sin(turn) * beating * (0.14f + 0.16f * along);
            float cos = (float) Math.cos(roll);
            float sin = (float) Math.sin(roll);
            // Flames are never still.
            float px = cube.x * Math.max(0.05f, opened) * (1 + 0.06f * (float) Math.sin(t * 13 + cube.y * 0.5f));
            float py = cube.y * mix(0.3f, 1, opened) + (float) Math.sin(t * 9 - cube.x * 0.35f) * along * 2.2f;
            x = px * cos - py * sin + ROOT;
            y = px * sin + py * cos;
            z = cube.z + (float) Math.cos(turn) * along * 1.6f * beating - along * 3;
            if (cube.part == LEFT) {
                x = -x;
                roll = -roll;
            }
        }
        y += lift;
    }

    /** Which way it looks. Its eyes are on the sides, so it shows you one and then the other. */
    private static float look(float t) {
        return 0.75f * smooth(t, FIRE + 0.5f, FIRE + 1.2f) - 1.6f * smooth(t, FIRE + 2.6f, FIRE + 3.3f);
    }

    /** How far the wings are out, a little too far at first. */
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
        // From left to right, as the pet is, so its cubes don't cross on their way.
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
    public float picture() {
        return END - 3.6f;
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
            mix(mix(64, 50, low) - 7 * heat, 72 - 4 * smooth(t, FIRE + 1, SNAP) + 6 * smooth(t, SNAP, END), free),
            mix(mix(3, 8, low), 17, free),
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
                stage.still();
                dust(stage, i, t, turned);
                continue;
            }
            float came = clamp((t - FIRE - 0.14f * hash(i, 5, 5)) / 0.85f);
            came = 1 - (1 - came) * (1 - came) * (1 - came);
            pose(i, t);
            // The head was there before, only the flames come out of the ash.
            boolean head = bird[i].part == HEAD;
            if (head) came = 1;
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
            // Light runs through the flames, and the edge that falls apart next is glowing.
            float wave = (float) Math.sin(Math.abs(restX(bird[i])) * 0.2f + bird[i].y * 0.13f - t * 6.5f);
            if (!head) colour = bright(colour, 1 + 0.2f * wave * wave * wave + 0.05f * (float) Math.sin(t * 11 + i));
            float edge = clamp(1 + turned / 0.2f);
            if (edge > 0) colour = blend(colour, 0xFFFFE9A0, edge * 0.9f);
            boolean whole = came >= 1 && t < bared[i];
            if (whole && faces[i] == 0) continue;
            if (head) stage.place(x, y, z, look(t), 0, 0, 1);
            else stage.still();
            stage.cube(head ? 0 : x, head ? 0 : y, head ? 0 : z, 0.52f, roll, colour, (head ? 0.3f : 0.75f) + 0.25f * edge, whole ? faces[i] : Stage.ALL);
        }
        stage.still();
        // The shell of ash bursts and burns up.
        float since = t - FIRE;
        if (since > 1.1f) return;
        for (int i = 0; i < GRAINS; i += 3) {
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

    /** Sparks that rise from the hot block and later from the pet. */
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
                // None from the head, so that you can see its face.
                if (born > snap[from] || bird[from].part == HEAD) continue;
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
        stage.rays(0, 22, -8, 66 * alive, t * 0.13f, alpha(0xFFFFA63A, 0.24f * alive));
        stage.glow(stage.lightBehind, 0, 22, -8, 54 * breath, alpha(0xFFE8450A, 0.46f * alive));
        stage.glow(stage.lightBehind, 0, 22, -6, 30 * breath, alpha(0xFFFFB648, 0.42f * alive));
        for (int side = -1; side <= 1; side += 2) {
            for (int spot = 1; spot <= 3; spot++) stage.glow(stage.light, side * (5 + 9 * spot), 26, 3, 13, alpha(0xFFFF7A1A, 0.11f * alive));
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
