package dev.eclipse.live;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;

/** A small 3D stage over the screen: cubes, glows and sparks, seen by a camera that a scene moves. Y is up, Z comes to you. */
final class Stage {
    /** Four corners with a colour each. Kept between frames, so a scene makes no garbage. */
    static final class Mesh {
        float[] at = new float[8 * 1024];
        int[] colours = new int[4 * 1024];
        long[] order = new long[1024];
        int size;

        void quad(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int c0, int c1, int c2, int c3, float depth) {
            if (size == order.length) {
                at = Arrays.copyOf(at, at.length * 2);
                colours = Arrays.copyOf(colours, colours.length * 2);
                order = Arrays.copyOf(order, order.length * 2);
            }
            // The game leaves out what is turned away, so every quad has to go around the same way.
            boolean flip = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0) + (x2 - x0) * (y3 - y0) - (x3 - x0) * (y2 - y0) > 0;
            int i = size * 8;
            at[i] = x0;
            at[i + 1] = y0;
            at[i + 2] = flip ? x3 : x1;
            at[i + 3] = flip ? y3 : y1;
            at[i + 4] = x2;
            at[i + 5] = y2;
            at[i + 6] = flip ? x1 : x3;
            at[i + 7] = flip ? y1 : y3;
            int c = size * 4;
            colours[c] = c0;
            colours[c + 1] = flip ? c3 : c1;
            colours[c + 2] = c2;
            colours[c + 3] = flip ? c1 : c3;
            // The far ones first. Depth is never below 0, so its bits sort like the number.
            order[size] = (long) (Integer.MAX_VALUE - Float.floatToIntBits(Math.max(0, depth))) << 32 | size;
            size++;
        }
    }

    private record Layer(Mesh mesh, boolean lights, ScreenRectangle bounds) implements GuiElementRenderState {
        /** The highlight behind selected text is the one that adds light. */
        @Override
        public RenderPipeline pipeline() {
            return lights ? RenderPipelines.GUI_TEXT_HIGHLIGHT : RenderPipelines.GUI;
        }


        @Override
        public void buildVertices(VertexConsumer out) {
            for (int q = 0; q < mesh.size; q++) {
                int quad = (int) mesh.order[q];
                for (int v = 0; v < 4; v++) {
                    int colour = mesh.colours[quad * 4 + v];
                    // Light is added whole, whatever its opacity, so it has to be dimmed here.
                    if (lights) colour = bright(colour, (colour >>> 24) / 255f) | 0xFF000000;
                    out.addVertex(mesh.at[quad * 8 + v * 2], mesh.at[quad * 8 + v * 2 + 1], 0).setColor(colour);
                }
            }
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }

        @Override
        public ScreenRectangle scissorArea() {
            return null;
        }
    }

    /** Darkness behind everything, light behind the cubes, the cubes, light in front of them, and text. */
    final Mesh back = new Mesh();
    final Mesh lightBehind = new Mesh();
    final Mesh solid = new Mesh();
    final Mesh light = new Mesh();
    final Mesh text = new Mesh();

    float width;
    float height;
    private float centerX;
    private float centerY;
    private float focal;
    private float distance;
    private float lookY;
    private float cosYaw;
    private float sinYaw;
    private float cosPitch;
    private float sinPitch;
    private final float[] turn = new float[9];
    private float moveX;
    private float moveY;
    private float moveZ;
    private float grown = 1;
    /** Where project() leaves its answer. */
    float x;
    float y;
    float depth;

    void begin(float width, float height) {
        this.width = width;
        this.height = height;
        for (Mesh mesh : new Mesh[] {back, lightBehind, solid, light, text}) mesh.size = 0;
        still();
    }

    void camera(float yaw, float pitch, float distance, float lookY, float shakeX, float shakeY) {
        this.distance = distance;
        this.lookY = lookY;
        cosYaw = (float) Math.cos(yaw);
        sinYaw = (float) Math.sin(yaw);
        cosPitch = (float) Math.cos(pitch);
        sinPitch = (float) Math.sin(pitch);
        focal = height * 1.25f;
        centerX = width / 2 + shakeX * height;
        centerY = height * 0.5f + shakeY * height;
    }

    /** What is drawn next is turned around the X, Y and Z axis, made bigger and moved to this place, until still(). */
    void place(float x, float y, float z, float yaw, float pitch, float roll, float size) {
        float cy = (float) Math.cos(yaw);
        float sy = (float) Math.sin(yaw);
        float cp = (float) Math.cos(pitch);
        float sp = (float) Math.sin(pitch);
        float cr = (float) Math.cos(roll);
        float sr = (float) Math.sin(roll);
        moveX = x;
        moveY = y;
        moveZ = z;
        turn[0] = (cy * cr + sy * sp * sr) * size;
        turn[1] = (sy * sp * cr - cy * sr) * size;
        turn[2] = sy * cp * size;
        turn[3] = cp * sr * size;
        turn[4] = cp * cr * size;
        turn[5] = -sp * size;
        turn[6] = (cy * sp * sr - sy * cr) * size;
        turn[7] = (sy * sr + cy * sp * cr) * size;
        turn[8] = cy * cp * size;
        grown = size;
    }

    /** The same from where the last place() or join() has led, like a hand on an arm. */
    void join(float x, float y, float z, float yaw, float pitch, float roll, float size) {
        float[] from = turn.clone();
        float[] at = world(x, y, z);
        float before = grown;
        place(at[0], at[1], at[2], yaw, pitch, roll, size);
        float[] own = turn.clone();
        for (int i = 0; i < 9; i++) turn[i] = from[i / 3 * 3] * own[i % 3] + from[i / 3 * 3 + 1] * own[3 + i % 3] + from[i / 3 * 3 + 2] * own[6 + i % 3];
        grown = before * size;
    }

    /** Where a point is once it is turned and moved. */
    float[] world(float lx, float ly, float lz) {
        return new float[] {moveX + turn[0] * lx + turn[1] * ly + turn[2] * lz, moveY + turn[3] * lx + turn[4] * ly + turn[5] * lz, moveZ + turn[6] * lx + turn[7] * ly + turn[8] * lz};
    }

    void still() {
        place(0, 0, 0, 0, 0, 0, 1);
    }

    /** How big one unit is there, in pixels. 0 behind the camera. */
    float project(float lx, float ly, float lz) {
        float up = moveY + turn[3] * lx + turn[4] * ly + turn[5] * lz - lookY;
        float wx = moveX + turn[0] * lx + turn[1] * ly + turn[2] * lz;
        float wz = moveZ + turn[6] * lx + turn[7] * ly + turn[8] * lz;
        float near = wx * sinYaw + wz * cosYaw;
        depth = distance - (up * sinPitch + near * cosPitch);
        if (depth < 1) return 0;
        float scale = focal / depth;
        x = centerX + (wx * cosYaw - wz * sinYaw) * scale;
        y = centerY - (up * cosPitch - near * sinPitch) * scale;
        return scale * grown;
    }

    static final int ALL = 63;
    private static final int[][] FACES = {{1, 3, 7, 5}, {0, 4, 6, 2}, {2, 6, 7, 3}, {0, 1, 5, 4}, {4, 5, 7, 6}, {0, 2, 3, 1}};
    private final float[] corner = new float[24];
    /** The cube's three edges as the camera sees them, and how much light falls on the side each points to. */
    private final float[] edgeX = new float[3];
    private final float[] edgeY = new float[3];
    private final float[] edgeDepth = new float[3];
    private final float[] lit = new float[3];

    private void edge(int i, float lx, float ly, float lz, float length) {
        float wx = turn[0] * lx + turn[1] * ly + turn[2] * lz;
        float wy = turn[3] * lx + turn[4] * ly + turn[5] * lz;
        float wz = turn[6] * lx + turn[7] * ly + turn[8] * lz;
        float near = wx * sinYaw + wz * cosYaw;
        edgeX[i] = (wx * cosYaw - wz * sinYaw) * length;
        edgeY[i] = (wy * cosPitch - near * sinPitch) * length;
        edgeDepth[i] = -(wy * sinPitch + near * cosPitch) * length;
        lit[i] = (wx * 0.35f + wy * 0.8f + wz * 0.48f) / grown;
    }

    /**
     * A cube turned by roll around its Z axis. The faces are bits: right, left, top, bottom, front, back.
     * Glow is from 0, lit from above, to 1, as bright from all sides.
     */
    void cube(float cx, float cy, float cz, float half, float roll, int argb, float glow, int faces) {
        if (half <= 0.01f || grown <= 0 || argb >>> 24 < 4 || faces == 0) return;
        float scale = project(cx, cy, cz) / grown;
        if (scale == 0) return;
        float midX = (x - centerX) / scale;
        float midY = (centerY - y) / scale;
        float midDepth = depth;
        float cos = roll == 0 ? 1 : (float) Math.cos(roll);
        float sin = roll == 0 ? 0 : (float) Math.sin(roll);
        edge(0, cos, sin, 0, half);
        edge(1, -sin, cos, 0, half);
        edge(2, 0, 0, 1, half);
        for (int i = 0; i < 8; i++) {
            float a = (i & 1) == 0 ? -1 : 1;
            float b = (i & 2) == 0 ? -1 : 1;
            float c = (i & 4) == 0 ? -1 : 1;
            float far = midDepth + a * edgeDepth[0] + b * edgeDepth[1] + c * edgeDepth[2];
            if (far < 1) return;
            corner[i * 3] = centerX + (midX + a * edgeX[0] + b * edgeX[1] + c * edgeX[2]) * focal / far;
            corner[i * 3 + 1] = centerY - (midY + a * edgeY[0] + b * edgeY[1] + c * edgeY[2]) * focal / far;
            corner[i * 3 + 2] = far;
        }
        for (int f = 0; f < 6; f++) {
            if ((faces & 1 << f) == 0) continue;
            int[] c = FACES[f];
            float x0 = corner[c[0] * 3];
            float y0 = corner[c[0] * 3 + 1];
            float x1 = corner[c[1] * 3];
            float y1 = corner[c[1] * 3 + 1];
            float x2 = corner[c[2] * 3];
            float y2 = corner[c[2] * 3 + 1];
            // Turned away from you.
            if ((x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0) >= 0) continue;
            float light = 0.52f + 0.55f * Math.max(0, f % 2 == 0 ? lit[f / 2] : -lit[f / 2]);
            int colour = bright(argb, light + (1 - light) * glow);
            solid.quad(x0, y0, x1, y1, x2, y2, corner[c[3] * 3], corner[c[3] * 3 + 1], colour, colour, colour, colour,
                (corner[c[0] * 3 + 2] + corner[c[1] * 3 + 2] + corner[c[2] * 3 + 2] + corner[c[3] * 3 + 2]) / 4);
        }
    }

    /** A flat triangle, seen from both sides. */
    void triangle(Mesh mesh, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, int c0, int c1, int c2) {
        if (project(x0, y0, z0) == 0) return;
        float ax = x;
        float ay = y;
        float far = depth;
        if (project(x1, y1, z1) == 0) return;
        float bx = x;
        float by = y;
        far += depth;
        if (project(x2, y2, z2) == 0) return;
        mesh.quad(ax, ay, bx, by, x, y, x, y, c0, c1, c2, c2, (far + depth) / 3);
    }

    /** A line of light with soft sides. */
    void line(Mesh mesh, float x0, float y0, float z0, float x1, float y1, float z1, float half0, float half1, int c0, int c1) {
        float size0 = project(x0, y0, z0) * half0;
        if (size0 <= 0) return;
        float ax = x;
        float ay = y;
        float size1 = project(x1, y1, z1) * half1;
        if (size1 <= 0) return;
        float dx = x - ax;
        float dy = y - ay;
        float length = Math.max(0.001f, (float) Math.sqrt(dx * dx + dy * dy));
        float nx = -dy / length;
        float ny = dx / length;
        for (int side = -1; side <= 1; side += 2) {
            mesh.quad(ax, ay, x, y, x + nx * size1 * side, y + ny * size1 * side, ax + nx * size0 * side, ay + ny * size0 * side, c0, c1, alpha(c1, 0), alpha(c0, 0), 0);
        }
    }

    /** A cut of light across the screen, thin at both ends. The places are shares of the screen. */
    void slash(Mesh mesh, float x0, float y0, float x1, float y1, float thick, int argb) {
        float ax = x0 * width;
        float ay = y0 * height;
        float bx = x1 * width;
        float by = y1 * height;
        float length = Math.max(0.001f, (float) Math.hypot(bx - ax, by - ay));
        float nx = -(by - ay) / length * thick * height;
        float ny = (bx - ax) / length * thick * height;
        float mx = (ax + bx) / 2;
        float my = (ay + by) / 2;
        int none = alpha(argb, 0);
        for (int side = -1; side <= 1; side += 2) mesh.quad(mx + nx * side, my + ny * side, bx, by, mx, my, ax, ay, none, none, argb, none, 0);
    }

    /** A flat square that always faces you, turned by an angle. */
    void spark(Mesh mesh, float wx, float wy, float wz, float half, float angle, int argb) {
        float size = project(wx, wy, wz) * half;
        if (size <= 0 || argb >>> 24 < 3) return;
        float cos = (float) Math.cos(angle) * size;
        float sin = (float) Math.sin(angle) * size;
        mesh.quad(x - cos + sin, y - sin - cos, x - cos - sin, y - sin + cos, x + cos - sin, y + sin + cos, x + cos + sin, y + sin - cos, argb, argb, argb, argb, depth);
    }

    private static final float[] SOFT_AT = {0, 0.22f, 0.5f, 1};
    private static final float[] SOFT = {1, 0.55f, 0.16f, 0};

    /** A soft round light. */
    void glow(Mesh mesh, float wx, float wy, float wz, float radius, int argb) {
        float size = project(wx, wy, wz) * radius;
        if (size > 0) disc(mesh, x, y, size, size, argb);
    }

    void disc(Mesh mesh, float cx, float cy, float radiusX, float radiusY, int argb) {
        rings(mesh, cx, cy, radiusX, radiusY, SOFT_AT, SOFT, argb);
    }

    /** Rings around a point, each with its own share of the opacity. */
    void rings(Mesh mesh, float cx, float cy, float radiusX, float radiusY, float[] radii, float[] shares, int argb) {
        int parts = 28;
        for (int i = 0; i < parts; i++) {
            double a = Math.TAU * i / parts;
            double b = Math.TAU * (i + 1) / parts;
            float ax = (float) Math.cos(a) * radiusX;
            float ay = (float) Math.sin(a) * radiusY;
            float bx = (float) Math.cos(b) * radiusX;
            float by = (float) Math.sin(b) * radiusY;
            for (int ring = 1; ring < radii.length; ring++) {
                float in = radii[ring - 1];
                float out = radii[ring];
                int inner = alpha(argb, shares[ring - 1]);
                int outer = alpha(argb, shares[ring]);
                mesh.quad(cx + ax * in, cy + ay * in, cx + ax * out, cy + ay * out, cx + bx * out, cy + by * out, cx + bx * in, cy + by * in, inner, outer, outer, inner, 0);
            }
        }
    }

    /** A flat ring on the ground, brightest in the middle of its band. */
    void wave(Mesh mesh, float ground, float radius, float band, int argb) {
        int parts = 56;
        int none = alpha(argb, 0);
        for (int i = 0; i < parts; i++) {
            float a = (float) (Math.TAU * i / parts);
            float b = (float) (Math.TAU * (i + 1) / parts);
            for (int half = 0; half < 2; half++) {
                float in = Math.max(0, radius + (half - 1) * band);
                float out = Math.max(0, radius + half * band);
                if (project((float) Math.cos(a) * in, ground, (float) Math.sin(a) * in) == 0) continue;
                float x0 = x;
                float y0 = y;
                if (project((float) Math.cos(a) * out, ground, (float) Math.sin(a) * out) == 0) continue;
                float x1 = x;
                float y1 = y;
                if (project((float) Math.cos(b) * out, ground, (float) Math.sin(b) * out) == 0) continue;
                float x2 = x;
                float y2 = y;
                if (project((float) Math.cos(b) * in, ground, (float) Math.sin(b) * in) == 0) continue;
                int inner = half == 0 ? none : argb;
                int outer = half == 0 ? argb : none;
                mesh.quad(x0, y0, x1, y1, x2, y2, x, y, inner, outer, outer, inner, 0);
            }
        }
    }

    /** Beams of light that turn slowly around a point, bright in the middle and soft at the sides. */
    void rays(float wx, float wy, float wz, float length, float turn, int argb) {
        float size = project(wx, wy, wz) * length;
        if (size <= 0) return;
        float cx = x;
        float cy = y;
        int beams = 16;
        int none = alpha(argb, 0);
        for (int i = 0; i < beams; i++) {
            float angle = (float) (Math.TAU * (i + 0.6 * hash(i, 3, 7)) / beams) + turn * (i % 2 == 0 ? 1 : -0.6f);
            float wide = 0.05f + 0.09f * hash(i, 11, 5);
            float reach = size * (0.6f + 0.4f * hash(i, 23, 1)) * (0.92f + 0.08f * (float) Math.sin(turn * 9 + i));
            for (int side = -1; side <= 1; side += 2) {
                float dx = (float) Math.cos(angle) * reach;
                float dy = (float) Math.sin(angle) * reach;
                float edge = side * wide * 1.6f;
                lightBehind.quad(cx + dx * 0.6f - dy * edge, cy + dy * 0.6f + dx * edge, cx + dx, cy + dy, cx + dx * 0.6f, cy + dy * 0.6f, cx, cy, none, none, alpha(argb, 0.45f), argb, 0);
            }
        }
    }

    /** Darkens the game, most at the edges. */
    void dim(float strength) {
        rings(back, width / 2, height / 2, width * 0.75f, height * 0.75f * Math.max(1, width / height * 0.75f), new float[] {0, 0.35f, 0.7f, 1, 3}, new float[] {0.62f, 0.7f, 0.86f, 0.95f, 0.97f}, alpha(0xFF08060A, strength));
    }

    void flash(int argb) {
        light.quad(0, 0, 0, height, width, height, width, 0, argb, argb, argb, argb, 0);
    }

    void draw(GuiGraphicsExtractor g) {
        // Only the cubes hide each other. Everything else stays in the order it was drawn.
        Arrays.sort(solid.order, 0, solid.size);
        var state = (GuiRenderState) ServerText.read(GuiGraphicsExtractor.class, "guiRenderState", g);
        var all = new ScreenRectangle(0, 0, (int) width, (int) height);
        for (Mesh mesh : new Mesh[] {back, lightBehind, solid, light, text}) {
            if (mesh.size > 0) state.addGuiElement(new Layer(mesh, mesh == lightBehind || mesh == light, all));
        }
    }

    // Small helpers for scenes.

    static float clamp(float value) {
        return Math.clamp(value, 0, 1);
    }

    /** From 0 at the start to 1 at the end, soft at both. */
    static float smooth(float t, float from, float to) {
        float at = clamp((t - from) / (to - from));
        return at * at * (3 - 2 * at);
    }

    static float mix(float a, float b, float share) {
        return a + (b - a) * share;
    }

    static int blend(int a, int b, float share) {
        float s = clamp(share);
        return Math.round(mix(a >>> 24, b >>> 24, s)) << 24 | Math.round(mix(a >> 16 & 255, b >> 16 & 255, s)) << 16
            | Math.round(mix(a >> 8 & 255, b >> 8 & 255, s)) << 8 | Math.round(mix(a & 255, b & 255, s));
    }

    static int alpha(int argb, float share) {
        return Math.round((argb >>> 24) * clamp(share)) << 24 | argb & 0xFFFFFF;
    }

    static int bright(int argb, float times) {
        return argb & 0xFF000000 | Math.clamp(Math.round((argb >> 16 & 255) * times), 0, 255) << 16
            | Math.clamp(Math.round((argb >> 8 & 255) * times), 0, 255) << 8 | Math.clamp(Math.round((argb & 255) * times), 0, 255);
    }

    /** Always the same number from 0 to 1 for the same three. */
    static float hash(int a, int b, int c) {
        int h = a * 374761393 + b * 668265263 + c * 1440662683;
        h = (h ^ h >>> 13) * 1274126177;
        h = (h ^ h >>> 16) * 1103515245;
        return ((h ^ h >>> 15) & 0xFFFFFF) / (float) 0x1000000;
    }

    /** Like hash, but close places have close numbers. */
    static float noise(float x, float y, float z) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        int iz = (int) Math.floor(z);
        float fx = smooth(x - ix, 0, 1);
        float fy = smooth(y - iy, 0, 1);
        float fz = smooth(z - iz, 0, 1);
        float sum = 0;
        for (int i = 0; i < 8; i++) {
            int dx = i & 1;
            int dy = i >> 1 & 1;
            int dz = i >> 2;
            sum += hash(ix + dx, iy + dy, iz + dz) * (dx == 0 ? 1 - fx : fx) * (dy == 0 ? 1 - fy : fy) * (dz == 0 ? 1 - fz : fz);
        }
        return sum;
    }
}
