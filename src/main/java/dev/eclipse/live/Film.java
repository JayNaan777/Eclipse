package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.clamp;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.mix;
import static dev.eclipse.live.Stage.smooth;

import java.util.function.IntUnaryOperator;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

/** What the drop scenes share: a title, sparks, rubble, lightning, and showing a model cube by cube. */
abstract class Film implements DropScene {
    /** How the title goes: blown away by the wind, falling down, pulled into the middle, cut in two, or flickering out. */
    enum Leave { BLOW, FALL, PULL, CUT, FLICKER }

    /** Changes the cube that is about to be drawn. */
    interface Move {
        void at(int cube);
    }

    // The cube that is about to be drawn.
    protected float x;
    protected float y;
    protected float z;
    protected float roll;
    protected float half;
    protected float glow;
    protected int colour;
    protected int faces;

    protected static Cue cue(double at, SoundEvent sound, double volume, double pitch) {
        return new Cue((float) at, sound, (float) volume, (float) pitch);
    }

    protected static Cue cue(double at, Holder<SoundEvent> sound, double volume, double pitch) {
        return cue(at, sound.value(), volume, pitch);
    }

    // ---- Time ----

    /** From 0 to 1, fast at first. */
    protected static float quick(float t, float from, float to) {
        float left = 1 - clamp((t - from) / (to - from));
        return 1 - left * left * left;
    }

    /** From 0 to 1, slow at first. */
    protected static float slow(float t, float from, float to) {
        float at = clamp((t - from) / (to - from));
        return at * at * at;
    }

    /** From 0 to 1, a little too far, and back to 1. */
    protected static float pop(float t, float from, float to) {
        float at = clamp((t - from) / (to - from)) - 1;
        return at <= -1 ? 0 : 1 + 2.7f * at * at * at + 1.7f * at * at;
    }

    /** 1 at that moment, then less and less. */
    protected static float kick(float t, float at, float speed) {
        return t < at ? 0 : (float) Math.exp((at - t) * speed);
    }

    /** A value that goes from key to key. Each key is a time and a value. */
    protected static float along(float t, float... keys) {
        for (int i = 0; i < keys.length; i += 2) {
            if (t < keys[i]) return i == 0 ? keys[1] : mix(keys[i - 1], keys[i + 1], smooth(t, keys[i - 2], keys[i]));
        }
        return keys[keys.length - 1];
    }

    protected static float sin(double angle) {
        return (float) Math.sin(angle);
    }

    protected static float cos(double angle) {
        return (float) Math.cos(angle);
    }

    // ---- Things on the stage ----

    /** The camera with a shake, and the darkness around the scene. Gives back how much of the scene is there yet. */
    protected float open(Stage stage, float t, float yaw, float pitch, float distance, float lookY, float shake) {
        float shown = smooth(t, 0, 0.6f) * (1 - smooth(t, length() - 0.7f, length()));
        stage.camera(yaw, pitch, distance, lookY, sin(t * 71) * shake, cos(t * 83) * shake);
        stage.dim(shown);
        return shown;
    }

    /** Every cube of a model that can be seen. */
    protected void show(Stage stage, Voxels model, float light, Move move) {
        for (int i = 0; i < model.size; i++) {
            x = model.x[i];
            y = model.y[i];
            z = model.z[i];
            roll = 0;
            half = 0.505f;
            glow = light;
            colour = model.colour[i];
            faces = model.faces[i];
            move.at(i);
            stage.cube(x, y, z, half, roll, colour, glow, faces);
        }
    }

    protected void show(Stage stage, Voxels model, float light) {
        show(stage, model, light, i -> {});
    }

    /** Small specks in the air, all the time. They fall when the speed is below 0. */
    protected static void motes(Stage stage, Stage.Mesh mesh, float t, int count, float speed, float size, int argb) {
        for (int i = 0; i < count; i++) {
            float way = hash(i, 1, 40) + t * speed * (0.5f + hash(i, 2, 40));
            float share = way - (float) Math.floor(way);
            float wx = (hash(i, 3, 40) - 0.5f) * 130 + sin(t * 0.9 + i) * 3;
            stage.spark(mesh, wx, share * 66 - 2, hash(i, 4, 40) * 60 - 45, size * (0.5f + hash(i, 5, 40)), t + i, alpha(argb, Math.min(1, 5 * share * (1 - share))));
        }
    }

    /** Sparks of light that fly out from a place and fall. */
    protected static void burst(Stage stage, float cx, float cy, float cz, float since, float life, int count, float speed, float fall, float size, int from, int to, int seed) {
        if (since <= 0 || since >= life) return;
        for (int i = 0; i < count; i++) {
            float end = life * (0.5f + 0.5f * hash(i, seed, 1));
            float share = since / end;
            if (share >= 1) continue;
            float angle = (float) Math.TAU * hash(i, seed, 2);
            float up = 2 * hash(i, seed, 3) - 1;
            float flat = (float) Math.sqrt(1 - up * up);
            float reach = speed * (0.25f + 0.75f * hash(i, seed, 4)) * (1 - (float) Math.exp(-3 * since)) / 3;
            stage.spark(stage.light, cx + cos(angle) * flat * reach, cy + up * reach - fall * since * since, cz + sin(angle) * flat * reach,
                size * (0.5f + 0.7f * hash(i, seed, 5)) * (1 - share), since * 8 + i, alpha(blend(from, to, share), 1 - share * share));
        }
    }

    /** Pieces that are thrown up, fall and stay on the ground until they shrink away. */
    protected static void rubble(Stage stage, float cx, float cy, float cz, float since, float life, int count, float speed, float up, float size, IntUnaryOperator paint, float glow, int seed) {
        if (since <= 0 || since >= life) return;
        for (int i = 0; i < count; i++) {
            float angle = (float) Math.TAU * hash(i, seed, 12);
            float out = speed * (0.2f + 0.8f * hash(i, seed, 14));
            float high = up * (0.3f + 0.7f * hash(i, seed, 13));
            float big = size * (0.5f + 0.8f * hash(i, seed, 15));
            // When it is back on the ground.
            float land = (high + (float) Math.sqrt(high * high + 120 * Math.max(0, cy - big))) / 60;
            float flying = Math.min(since, land);
            float wy = Math.max(big, cy + high * flying - 30 * flying * flying);
            float left = 1 - smooth(since, life * (0.55f + 0.2f * hash(i, seed, 16)), life);
            stage.cube(cx + cos(angle) * out * flying, wy, cz + sin(angle) * out * flying, big * left, flying * (hash(i, seed, 17) - 0.5f) * 14, paint.applyAsInt(i), glow, Stage.ALL);
        }
    }

    /** A jagged line of light, a new one several times a second. */
    protected static void bolt(Stage stage, float t, float x0, float y0, float z0, float x1, float y1, float z1, float wild, float thick, int argb, int seed) {
        int parts = 9;
        int frame = (int) (t * 18);
        float ax = x0;
        float ay = y0;
        float az = z0;
        for (int i = 1; i <= parts; i++) {
            float share = i / (float) parts;
            float off = i == parts ? 0 : wild;
            float bx = mix(x0, x1, share) + (hash(i, frame, seed) - 0.5f) * 2 * off;
            float by = mix(y0, y1, share) + (hash(i, frame, seed + 1) - 0.5f) * off;
            float bz = mix(z0, z1, share) + (hash(i, frame, seed + 2) - 0.5f) * 2 * off;
            stage.line(stage.light, ax, ay, az, bx, by, bz, thick * 4, thick * 4, alpha(argb, 0.4f), alpha(argb, 0.4f));
            stage.line(stage.light, ax, ay, az, bx, by, bz, thick, thick, blend(argb, 0xFFFFFFFF, 0.7f), blend(argb, 0xFFFFFFFF, 0.7f));
            ax = bx;
            ay = by;
            az = bz;
        }
    }

    /** A ring that runs out over the ground from a moment on. */
    protected static void shock(Stage stage, float t, float at, float life, float reach, float band, int argb) {
        float share = (t - at) / life;
        if (share <= 0 || share >= 1) return;
        stage.wave(stage.lightBehind, 0.2f, 2 + reach * (1 - (1 - share) * (1 - share)), band * (1 - 0.5f * share), alpha(argb, (1 - share) * (1 - share)));
    }

    /** Specks that are pulled into a place on a spiral. */
    protected static void pull(Stage stage, float cx, float cy, float cz, float t, int count, float reach, float size, int argb) {
        for (int i = 0; i < count; i++) {
            float way = (hash(i, 1, 80) + t * (0.35f + 0.4f * hash(i, 2, 80))) % 1;
            float left = 1 - way * way;
            float angle = (float) Math.TAU * hash(i, 3, 80) + way * 3;
            float up = 2 * hash(i, 4, 80) - 1;
            float flat = (float) Math.sqrt(1 - up * up) * reach * left;
            stage.spark(stage.light, cx + cos(angle) * flat, cy + up * reach * left, cz + sin(angle) * flat, size * (0.4f + 0.6f * left), t * 3 + i, alpha(argb, Math.min(1, way * 4)));
        }
    }

    /** A paper between two rods. What is written on it has exactly the ink's colour, and the picture is 13 wide and 13 high. */
    protected static Voxels scroll(int paper, int ink, int rod, String... picture) {
        Voxels scroll = new Voxels();
        scroll.box(-9, -11, 0, 9, 11, 0, (x, y, z) -> {
            int row = 6 - y;
            int column = x + 6;
            boolean drawn = row >= 0 && row < picture.length && column >= 0 && column < picture[row].length() && picture[row].charAt(column) == '#';
            // A line of small signs above and below the picture.
            boolean signs = Math.abs(y) == 9 && Math.abs(x) < 8 && hash(x, y, 1) < 0.6f;
            return drawn || signs ? ink : bright(paper, (Math.abs(x) == 9 ? 0.78f : 0.94f) + 0.1f * hash(x, y, 2));
        });
        for (int side = -1; side <= 1; side += 2) {
            scroll.bar(-11, side * 13, 0, 11, side * 13, 0, 1.5f, 1.5f, Voxels.plain(rod));
            for (int end = -1; end <= 1; end += 2) scroll.ball(end * 13, side * 13, 0, 1.9f, 2.2f, 2.2f, Voxels.plain(0xFFE8B84A));
        }
        return scroll.done();
    }

    /** A scroll that is open so far, from 0 to 1, with its writing lit so far. */
    protected void unroll(Stage stage, Voxels scroll, float t, float open, float light, int ink, int shine) {
        show(stage, scroll, 0.25f, i -> {
            int py = scroll.y[i];
            if (Math.abs(py) > 11) {
                y -= Math.signum(py) * 11 * (1 - open);
                return;
            }
            if (Math.abs(py) > 11 * open) half = 0;
            z += 0.5f * sin(py * 0.35 + t * 2.4);
            if (colour != ink) return;
            glow = light;
            colour = blend(ink, shine, light * (0.7f + 0.3f * sin(t * 6 - py * 0.5)));
        });
    }

    /** A circle of signs that turns, and faces you. */
    protected static void circle(Stage stage, float cx, float cy, float cz, float radius, float turn, int argb) {
        stage.place(cx, cy, cz, 0, (float) Math.PI / 2, 0, 1);
        stage.wave(stage.lightBehind, 0, radius, 0.9f, argb);
        stage.wave(stage.lightBehind, 0, radius * 0.8f, 0.6f, alpha(argb, 0.7f));
        stage.still();
        for (int i = 0; i < 24; i++) {
            float angle = (float) Math.TAU * i / 24 + turn;
            float in = radius * (0.83f + 0.04f * hash(i, 1, 81));
            float out = radius * (0.92f + 0.05f * hash(i, 2, 81));
            float skew = (hash(i, 3, 81) - 0.5f) * 0.16f;
            stage.line(stage.lightBehind, cx + cos(angle) * in, cy + sin(angle) * in, cz, cx + cos(angle + skew) * out, cy + sin(angle + skew) * out, cz, 0.6f, 0.6f, argb, argb);
        }
        for (int i = 0; i < 6; i++) {
            float a = (float) Math.TAU * i / 6 - turn * 0.6f;
            float b = a + (float) Math.TAU / 3;
            stage.line(stage.lightBehind, cx + cos(a) * radius * 0.8f, cy + sin(a) * radius * 0.8f, cz, cx + cos(b) * radius * 0.8f, cy + sin(b) * radius * 0.8f, cz, 0.45f, 0.45f, alpha(argb, 0.7f), alpha(argb, 0.7f));
        }
    }

    /** A soft dark patch under the scene. */
    protected static void shadow(Stage stage, float radius, float shown) {
        stage.wave(stage.back, -0.6f, 0.1f, radius, alpha(0xB0000000, shown));
    }

    /** Ground out of square tiles around the middle. The move gets the tile's distance as a whole number, and x and z tell which one it is. */
    protected void ground(Stage stage, float radius, float step, float light, Move move) {
        int most = (int) (radius / step);
        for (int gx = -most; gx <= most; gx++) {
            for (int gz = -most; gz <= most; gz++) {
                float far = (float) Math.sqrt(gx * gx + gz * gz) * step;
                if (far > radius) continue;
                x = gx * step;
                z = gz * step;
                y = 0;
                half = step / 2;
                glow = light;
                colour = 0;
                move.at((int) far);
                stage.cube(x, y - step / 2, z, half, 0, colour, glow, 23);
            }
        }
    }

    /** Rings that come towards you, as from a roar. */
    protected static void roar(Stage stage, float cx, float cy, float cz, float t, float from, float to, float reach, int argb) {
        for (float at = from; at < to; at += 0.16f) {
            float share = (t - at) / 0.75f;
            if (share <= 0 || share >= 1) continue;
            stage.place(cx, cy, cz + share * 12, 0, (float) Math.PI / 2, 0, 1);
            stage.wave(stage.light, 0, 3 + reach * share, 2.5f + 3 * share, alpha(argb, 0.5f * (1 - share)));
            stage.still();
        }
    }

    // ---- The title ----

    protected static void title(Stage stage, String label, String name, float t, float in, float out, int top, int bottom, Leave leave) {
        if (t < in) return;
        float big = Math.min(stage.width * 0.8f / PixelText.columns(name), stage.height * 0.0185f);
        float small = stage.height * 0.0078f;
        float line = stage.height * 0.965f - big * PixelText.HIGH;
        // The dark copy first, so the letters stand out.
        for (int pass = 0; pass < 2; pass++) {
            boolean shadow = pass == 0;
            float off = shadow ? 1 : 0;
            PixelText.draw(stage, stage.text, name, stage.width / 2 + off * big * 0.28f, line + off * big * 0.28f, big, (column, row, across) ->
                letter(stage, t, in, out, leave, column, row, across, big, shadow, blend(top, bottom, row / (PixelText.HIGH - 1f))));
            PixelText.draw(stage, stage.text, label, stage.width / 2 + off * small * 0.28f, line - small * 10 + off * small * 0.28f, small, (column, row, across) ->
                letter(stage, t, in, out, leave, column, row, across, small, shadow, blend(top, bottom, 0.3f)));
        }
    }

    /** Each pixel lights up on its own, and goes on its own. */
    private static int letter(Stage stage, float t, float in, float out, Leave leave, int column, int row, float across, float size, boolean shadow, int argb) {
        float here = t - in - across * 0.55f - 0.3f * hash(column, row, 12);
        if (here < 0) return 0;
        float order = switch (leave) {
            case BLOW -> (1 - across) * 1.3f + 0.4f * hash(column, row, 13);
            case CUT -> 0;
            default -> 0.5f * hash(column, row, 13);
        };
        float gone = t - out - order;
        // A gleam that passes over every few seconds.
        float gleam = clamp(1 - Math.abs(across - ((t - in - 1) * 0.7f) % 2.2f + row * 0.02f) * 9);
        int shown = shadow ? alpha(blend(argb, 0xFF000000, 0.88f), 0.85f * clamp(here * 6)) : blend(0xFFFFFFFF, blend(argb, 0xFFFFFFFF, gleam * 0.8f), clamp(here * 4));
        if (gone <= 0) return shown;
        float share = gone / 1.1f;
        if (share >= 1 || shadow && leave != Leave.CUT) return 0;
        switch (leave) {
            case BLOW -> {
                stage.x += (gone * 9 + gone * gone * 26) * (0.6f + 0.8f * hash(column, row, 14)) * size;
                stage.y += (sin(gone * 5 + column) * 2 - gone * 5 * hash(column, row, 15)) * gone * size;
                return alpha(blend(blend(argb, 0xFFFFFFFF, 0.3f), 0xFF9A948E, gone * 3), 1 - share);
            }
            case FALL -> {
                stage.x += (hash(column, row, 14) - 0.5f) * gone * 10 * size;
                stage.y += (gone * gone * 55 - gone * 8) * size;
                return alpha(shown, 1 - share);
            }
            case PULL -> {
                float way = share * share * share;
                float angle = way * 2.5f;
                float dx = (stage.x - stage.width / 2) * (1 - way);
                float dy = (stage.y - stage.height * 0.42f) * (1 - way);
                stage.x = stage.width / 2 + dx * cos(angle) - dy * sin(angle);
                stage.y = stage.height * 0.42f + dx * sin(angle) + dy * cos(angle);
                return alpha(shown, 1.2f - share);
            }
            case CUT -> {
                float side = row + (across - 0.5f) * 3 < PixelText.HIGH / 2f ? -1 : 1;
                stage.x += side * quick(gone, 0, 0.5f) * 5 * size;
                stage.y += side * gone * 0.6f * size + (side > 0 ? gone * gone * 14 * size : 0);
                return alpha(shown, 1 - share * share);
            }
            default -> {
                boolean off = hash(column / 3, (int) (t * 24), row) < 0.25f + share;
                stage.x += (hash(row, (int) (t * 24), 5) - 0.5f) * 8 * share * size;
                return off ? 0 : shown;
            }
        }
    }
}
