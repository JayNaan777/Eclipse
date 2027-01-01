package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.clamp;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.mix;
import static dev.eclipse.live.Stage.noise;
import static dev.eclipse.live.Stage.smooth;

/** What the films of Orion's star bosses share: the night sky, long bodies, fire, and a drop that leaves as a star. */
abstract class StarfallScene extends Film {
    static final int GOLD = 0xFFFFC93C;

    /** A body from its tail at 0 to its head at 1. */
    interface Way {
        float[] at(float share);
    }

    /** A head that looks along Z, and the lower jaw that opens under it. */
    record Maw(Voxels head, Voxels jaw) {}

    private final String name;
    protected final float title;
    protected final float out;
    private final float end;
    private final int top;
    private final int bottom;
    private final Leave leave;
    /** How far the prize leans towards you. */
    protected float tilt;
    /** How much of the scene is there. */
    protected float shown;

    StarfallScene(String name, double title, double out, double end, int top, int bottom, Leave leave) {
        this.name = name;
        this.title = (float) title;
        this.out = (float) out;
        this.end = (float) end;
        this.top = top;
        this.bottom = bottom;
        this.leave = leave;
    }

    @Override
    public float length() {
        return end;
    }

    abstract void act(Stage stage, float t);

    @Override
    public void draw(Stage stage, String label, float t) {
        act(stage, t);
        stage.still();
        title(stage, label, name, t, title, out + 0.1f, top, bottom, leave);
    }

    protected static float kicks(float t, float speed, float... times) {
        float all = 0;
        for (float at : times) all += kick(t, at, speed);
        return all;
    }

    protected void look(Stage stage, float t, float yaw, float pitch, float distance, float lookY, float shake) {
        shown = smooth(t, 0, 0.4f) * (1 - smooth(t, end - 0.6f, end));
        stage.camera(yaw, pitch, distance, lookY, sin(t * 71) * shake, cos(t * 83) * shake);
        stage.dim(shown);
    }

    protected void sky(Stage stage, float t, int argb) {
        for (int i = 0; i < 110; i++) {
            float twinkle = 0.45f + 0.55f * sin(t * (1.5 + 3 * hash(i, 1, 90)) + i);
            stage.spark(stage.lightBehind, (hash(i, 2, 90) - 0.5f) * 230, hash(i, 3, 90) * 96 - 6, -58 - 20 * hash(i, 4, 90), 0.25f + 0.5f * hash(i, 5, 90), 0.8f, alpha(i % 4 == 0 ? argb : 0xFFFFFFFF, shown * clamp(twinkle)));
        }
    }

    /** End stone, or whatever else in this colour. */
    protected void floor(Stage stage, int argb) {
        shadow(stage, 62, shown);
        ground(stage, 58, 4, 0, far -> {
            int gx = Math.round(x);
            int gz = Math.round(z);
            y = 1.4f * noise(gx * 0.07f, 3, gz * 0.07f) - 1.2f;
            colour = alpha(bright(argb, 0.32f + 0.26f * hash(gx, 9, gz)), shown * clamp((58 - far) * 0.09f));
        });
    }

    /** Lines from star to star, one after the other. Each point is an X and a Y. */
    protected static void constellation(Stage stage, float grown, float cx, float cy, float cz, float size, int argb, float... points) {
        int lines = points.length / 2 - 1;
        for (int i = 0; i <= lines; i++) {
            float there = clamp(grown * (lines + 1) - i);
            float px = cx + points[i * 2] * size;
            float py = cy + points[i * 2 + 1] * size;
            if (i < lines) {
                float reach = clamp(grown * (lines + 1) - i - 0.3f);
                stage.line(stage.lightBehind, px, py, cz, mix(px, cx + points[i * 2 + 2] * size, reach), mix(py, cy + points[i * 2 + 3] * size, reach), cz, 0.35f, 0.35f, alpha(argb, 0.8f * there), alpha(argb, 0.8f * reach));
            }
            star(stage, px, py, cz, 2.6f * there, alpha(argb, there));
        }
    }

    /** A star with four long points. */
    protected static void star(Stage stage, float px, float py, float pz, float size, int argb) {
        if (size <= 0.01f) return;
        int none = alpha(argb, 0);
        for (int side = -1; side <= 1; side += 2) {
            stage.line(stage.light, px, py, pz, px + side * size * 1.6f, py, pz, 0.24f * size, 0.02f, argb, none);
            stage.line(stage.light, px, py, pz, px, py + side * size * 1.6f, pz, 0.24f * size, 0.02f, argb, none);
        }
        stage.glow(stage.light, px, py, pz, size * 1.2f, alpha(argb, 0.7f));
    }

    /** What you got: it pops up at a moment, floats and shines, and flies off as a star. */
    protected void prize(Stage stage, Voxels item, float t, float in, float py, float size, float turn, int argb, Move move) {
        if (t < in) return;
        float grown = pop(t, in, in + 0.5f) * (1 - slow(t, out, out + 0.4f));
        float cy = py + 1.2f * sin(t * 1.7);
        float beat = 0.85f + 0.15f * sin(t * 5);
        stage.glow(stage.lightBehind, 0, cy, -4, 40 * beat, alpha(argb, 0.5f * clamp(grown)));
        stage.rays(0, cy, -6, 60 * clamp(grown), t * 0.25f, alpha(argb, 0.24f));
        if (t < out + 0.4f) {
            stage.place(0, cy, 14, 0, tilt, 0, 1);
            stage.join(0, 0, 0, turn, 0, 0.06f * sin(t * 1.3), size * grown);
            show(stage, item, 0.38f, move);
            stage.still();
        }
        for (int i = 0; i < 14 && t < out; i++) {
            float way = (hash(i, 1, 91) + t * 0.5f) % 1;
            float angle = (float) Math.TAU * hash(i, 2, 91) + t * 0.4f;
            stage.spark(stage.light, cos(angle) * 20 * size * (0.6f + way), cy + sin(angle) * 20 * size * (0.6f + way), 18, 0.8f * (1 - way), t * 3 + i, alpha(argb, Math.min(1, 4 * way)));
        }
        float gone = t - out - 0.3f;
        if (gone > 0 && gone < 0.6f) {
            float high = cy + 190 * gone * gone * 2;
            stage.line(stage.light, 0, high, 14, 0, Math.max(cy, high - 90 * gone), 14, 1.1f, 0.1f, 0xFFFFFFFF, alpha(argb, 0));
            star(stage, 0, high, 14, 7 * (1 - gone), blend(argb, 0xFFFFFFFF, 0.5f));
        }
        burst(stage, 0, cy, 14, t - in, 0.9f, 90, 95, 8, 0.8f, 0xFFFFFFFF, argb, 92);
        burst(stage, 0, cy, 14, gone, 0.6f, 60, 80, 4, 0.6f, 0xFFFFFFFF, argb, 93);
    }

    /** A picture of the game or one of my own swings to and fro, and you never see it from the side. */
    protected static float sway(float t) {
        return 0.55f * sin(t * 1.5);
    }

    // ---- Creatures ----

    /** Puts something at a place, so that its Z looks along the direction. */
    protected static void aim(Stage stage, float px, float py, float pz, float dx, float dy, float dz, float size) {
        float flat = (float) Math.sqrt(dx * dx + dz * dz);
        stage.place(px, py, pz, (float) Math.atan2(dx, dz), (float) -Math.atan2(dy, flat), 0, size);
    }

    /** The same model again and again along a body. The move can ask for the share of the body in along. */
    protected void body(Stage stage, Voxels link, int parts, float thick0, float thick1, float light, Way way, Move move) {
        float[] next = way.at(0);
        for (int part = 0; part < parts; part++) {
            float[] at = next;
            along = part / (float) parts;
            next = way.at((part + 1f) / parts);
            // What is under the ground stays there.
            if (at[1] < -5) continue;
            aim(stage, at[0], at[1], at[2], next[0] - at[0], next[1] - at[1], next[2] - at[2], mix(thick0, thick1, Math.min(1, along * 1.6f)));
            show(stage, link, light, i -> {
                move.at(i);
                colour = alpha(colour, shown);
            });
        }
        stage.still();
    }

    protected float along;

    /** A ring of skin with a spike on its back and a pale belly. */
    protected static Voxels link(Voxels.Paint skin, int belly, int spike) {
        return new Voxels().ball(0, 0, 0, 2.7f, 2.7f, 1.8f, (x, y, z) -> y < -1 ? bright(belly, 0.85f + 0.3f * hash(x, y, z)) : skin.at(x, y, z)).put(0, 3, 0, spike).put(0, 3, -1, spike).put(0, 4, -1, spike).done();
    }

    /** A box on the right side, or the same one on the left side. */
    protected static Voxels pair(Voxels model, int side, int x0, int y0, int z0, int x1, int y1, int z1, Voxels.Paint paint) {
        return model.box(Math.min(side * x0, side * x1), y0, z0, Math.max(side * x0, side * x1), y1, z1, paint);
    }

    /** The head of a serpent or a wyrm. Eyes are as bright as light. */
    protected static Maw maw(Voxels.Paint skin, int mouth, int eye, int horn, boolean horns) {
        Voxels head = new Voxels().ball(0, 1, -1, 4.6f, 3.6f, 5, skin);
        // A flat snout, so that you see the eyes from the front.
        for (int z = 2; z <= 11; z++) {
            int wide = z < 6 ? 4 : z < 9 ? 3 : z < 11 ? 2 : 1;
            head.box(-wide, 0, z, wide, z < 5 ? 2 : 1, z, skin).box(-Math.max(1, wide - 1), -1, z, Math.max(1, wide - 1), -1, z, (x, y, a) -> mouth);
        }
        for (int side = -1; side <= 1; side += 2) {
            pair(head, side, 2, 2, 5, 4, 3, 5, (x, y, z) -> eye).put(side * 4, 3, 4, eye).put(side * 2, 3, 5, skin.at(side, 3, 5)).put(side * 3, 2, 5, 0xFF141014);
            pair(head, side, 2, 4, 5, 4, 4, 5, skin);
            head.box(side * 2, -2, 9, side * 2, -1, 9, (x, y, z) -> 0xFFF6F2E0).put(side * 3, -2, 6, 0xFFF6F2E0);
            if (horns) head.bar(side * 3, 4, -2, side * 5, 8, -8, 1, 0.6f, (x, y, z) -> horn).bar(side * 4, 1, -4, side * 8, 2, -9, 0.9f, 0.6f, (x, y, z) -> horn);
        }
        Voxels jaw = new Voxels();
        for (int z = -2; z <= 9; z++) {
            int wide = z < 5 ? 3 : 2;
            jaw.box(-wide, -2, z, wide, -1, z, (x, y, a) -> y == -1 && Math.abs(x) < 3 ? mouth : skin.at(x, y, a));
        }
        jaw.put(-2, 0, 8, 0xFFF6F2E0).put(2, 0, 8, 0xFFF6F2E0);
        return new Maw(head.done(), jaw.done());
    }

    /** A head where aim() or place() has led, with its mouth so far open. */
    protected void bite(Stage stage, Maw maw, float open, float light, int eye, Move move) {
        Move lit = i -> {
            if (colour == eye) glow = 1;
            move.at(i);
            colour = alpha(colour, shown);
        };
        stage.join(0, 0, 0, 0, -0.35f * open, 0, 1);
        show(stage, maw.head, light, lit);
        stage.join(0, 0, -1, 0, 0.95f * open, 0, 1);
        show(stage, maw.jaw, light, lit);
        stage.still();
    }

    /** A cube flies away from the middle and falls, once so much time has passed. */
    protected void apart(int i, float since, float speed, int seed) {
        // The inside stays invisible, that is most of it.
        if (since <= 0 || faces == 0) return;
        faces = Stage.ALL;
        roll = since * 8 * (hash(i, seed, 1) - 0.5f);
        x += since * speed * (hash(i, seed, 2) - 0.5f + 0.05f * x);
        z += since * speed * (hash(i, seed, 3) - 0.3f);
        y += since * speed * 0.9f * hash(i, seed, 4) - 46 * since * since;
        half *= 1 - smooth(since, 0.5f, 1.3f);
    }

    // ---- Fire ----

    /** Fire out of cubes, wide below and thin above. */
    protected static void fire(Stage stage, float cx, float cy, float cz, float t, int count, float wide, float high, int hot, int cold, int seed) {
        for (int i = 0; i < count; i++) {
            float way = (hash(i, seed, 1) + t * (0.8f + 0.7f * hash(i, seed, 2))) % 1;
            float angle = (float) Math.TAU * hash(i, seed, 3) + way * 2;
            float reach = wide * (float) Math.sqrt(hash(i, seed, 4)) * (way < 0.25f ? 0.6f + 1.6f * way : 1.33f * (1 - way));
            stage.cube(cx + cos(angle) * reach + 0.12f * high * way * sin(t * 6 + way * 5), cy + way * high, cz + sin(angle) * reach, 0.12f * wide * (1.25f - way), t * 3 + i, blend(hot, cold, clamp(way * 1.3f)), 1, Stage.ALL);
        }
        stage.glow(stage.lightBehind, cx, cy + high * 0.35f, cz, high * 0.8f, alpha(cold, 0.4f));
    }

    /** What comes out of a mouth and flies to a place, from one moment to another. */
    protected static void breath(Stage stage, float x0, float y0, float z0, float x1, float y1, float z1, float t, float from, float to, float wild, int hot, int cold, int seed) {
        if (t < from || t > to + 0.6f) return;
        for (int i = 0; i < 90; i++) {
            float way = (hash(i, seed, 1) + t * 1.7f) % 1;
            float left = t - way * 0.6f;
            // Only what has left the mouth in time.
            if (left < from || left > to) continue;
            float off = wild * way * (1 - 0.6f * way);
            stage.cube(mix(x0, x1, way) + off * (hash(i, seed, 2) - 0.5f), mix(y0, y1, way) + off * (hash(i, seed, 3) - 0.5f) + 5 * sin(way * Math.PI), mix(z0, z1, way) + off * (hash(i, seed, 4) - 0.5f),
                (0.5f + 0.7f * way) * (0.6f + 0.6f * hash(i, seed, 5)), t * 5 + i, blend(hot, cold, way), 1, Stage.ALL);
        }
    }

    /** A dye of the game in other colours that flow over it. */
    protected static Voxels dye() {
        return Textures.flat(Textures.game("item/white_dye"), 2);
    }

    protected void flow(float t, int... colours) {
        float at = (noise(x * 0.09f + 9, y * 0.09f + 9 - t * 0.5f, t * 0.25f) * 2.2f + t * 0.12f) % 1 * colours.length;
        int first = (int) at % colours.length;
        float shade = (colour & 255) / 255f;
        colour = bright(blend(colours[first], colours[(first + 1) % colours.length], smooth(at - (int) at, 0, 1)), 0.45f + 0.75f * shade);
        glow = 0.55f;
    }

    /** Drops of paint in all directions. They stay on the ground for a while. */
    protected static void splash(Stage stage, float cy, float since, int seed, int... colours) {
        rubble(stage, 0, cy, 6, since, 2.6f, 130, 52, 34, 0.9f, i -> colours[i % colours.length], 0.6f, seed);
        burst(stage, 0, cy, 8, since, 1, 120, 120, 12, 0.9f, 0xFFFFFFFF, colours[0], seed + 1);
    }
}
