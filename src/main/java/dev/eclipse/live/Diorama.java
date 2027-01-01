package dev.eclipse.live;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A 3D picture with the textures and models of the game, for the arcade. The processor draws it into one texture, because
 * nothing in a menu hides what is behind it. Y is up, one is a block, and at a yaw of 0 you look along -Z.
 */
final class Diorama implements VertexConsumer {
    /** The pixels of a texture. Its sizes are powers of two, so that it can repeat. */
    record Skin(int width, int height, int[] argb) {}

    private static final Map<String, Skin> SKINS = new HashMap<>();
    private static final int CORNER = 9;
    private static final int LIGHTS = 8;
    private static final int BAND = 16;
    private static final float NEAR = 0.06f;
    /** Makes every place in a texture more than 0, so that a cast rounds down. */
    private static final int SHIFT = 1 << 13;
    /** More would be slow, and with the big pixels of the game nobody sees it. */
    private static final int MOST = 320_000;
    /** Nothing in these pictures is fast enough for more pictures a second. */
    private static final long EVERY = 15;

    int width;
    int height;
    int[] pixels = {};
    private float[] depths = {};

    // Three corners for each triangle: x, y, 1 / depth, and u, v, red, green, blue and fog, all divided by the depth.
    private float[] corners = new float[4096 * CORNER * 3];
    private Skin[] skins = new Skin[4096];
    private int[] tints = new int[4096];
    private boolean[] glass = new boolean[4096];
    private int triangles;

    private float eyeX;
    private float eyeY;
    private float eyeZ;
    private float yaw;
    private float pitch;
    private float cosYaw;
    private float sinYaw;
    private float cosPitch;
    private float sinPitch;
    private float focal;
    private float fogFrom;
    private float fogTo;
    private int fog;
    private final float[] around = new float[3];
    private final float[] lights = new float[LIGHTS * 7];
    private int lit;

    // What the next faces look like.
    private Skin skin;
    private int tint = -1;
    private float glow;
    private boolean clear;

    private final float[] face = new float[4 * 8];
    private int corner;
    /** Where project() leaves its answer, in shares of the picture. */
    float x;
    float y;

    private DynamicTexture texture;
    private Identifier id;
    private long drawn;
    private CompletableFuture<Void> painting;

    /** A texture of the game, such as "block/end_stone". Of a moving one, the first picture. */
    static Skin skin(String name) {
        return SKINS.computeIfAbsent(name, key -> of(Textures.game(key)));
    }

    static Skin of(BufferedImage picture) {
        int high = picture.getHeight() % picture.getWidth() == 0 ? picture.getWidth() : picture.getHeight();
        int wide = picture.getWidth();
        int[] argb = picture.getRGB(0, 0, wide, high, null, 0, wide);
        // A few, like that of the frog, have other sizes.
        int w = wide == Integer.highestOneBit(wide) ? wide : Integer.highestOneBit(wide) * 4;
        int h = high == Integer.highestOneBit(high) ? high : Integer.highestOneBit(high) * 4;
        if (w == wide && h == high) return new Skin(wide, high, argb);
        return new Skin(w, h, IntStream.range(0, w * h).map(i -> argb[i / w * high / h * wide + i % w * wide / w]).toArray());
    }

    /** One colour. */
    static Skin plain(int argb) {
        return SKINS.computeIfAbsent("#" + argb, key -> new Skin(1, 1, new int[] {argb}));
    }

    /**
     * Whether it is time for a new picture of this size in the menu. Then begin(), what is in it and paintLater() have to
     * follow. The one that is done by now is shown from here on.
     */
    boolean due(String name, int wide, int high, long now) {
        if (painting != null) {
            if (!painting.isDone()) return false;
            var done = painting;
            painting = null;
            done.join();
            show(name);
        }
        double scale = Math.min(Minecraft.getInstance().getWindow().getGuiScale(), Math.sqrt(MOST / (double) (wide * high)));
        int w = (int) (wide * scale);
        int h = (int) (high * scale);
        if (w == width && h == height && now - drawn < EVERY) return false;
        drawn = now;
        size(w, h);
        return true;
    }

    void size(int wide, int high) {
        if (wide == width && high == height) return;
        width = wide;
        height = high;
        pixels = new int[wide * high];
        depths = new float[wide * high];
    }

    /** From the colour at the top to the one at the bottom. The light is what falls on everything, 1 for as it is. */
    void begin(int top, int bottom, float red, float green, float blue) {
        for (int row = 0; row < height; row++) Arrays.fill(pixels, row * width, (row + 1) * width, 0xFF000000 | Stage.blend(top, bottom, row / (float) height));
        Arrays.fill(depths, 0);
        triangles = 0;
        lit = 0;
        around[0] = red;
        around[1] = green;
        around[2] = blue;
        fogTo = 0;
        look(null, -1, 0, false);
    }

    /** A pitch above 0 looks down. The view is how high one block is at a distance of one, in shares of the picture. */
    void camera(float x, float y, float z, float yaw, float pitch, float view) {
        eyeX = x;
        eyeY = y;
        eyeZ = z;
        cosYaw = (float) Math.cos(yaw);
        sinYaw = (float) Math.sin(yaw);
        cosPitch = (float) Math.cos(pitch);
        sinPitch = (float) Math.sin(pitch);
        this.yaw = yaw;
        this.pitch = pitch;
        focal = view * height;
    }

    /** Looks at a point from around it. */
    void orbit(float x, float y, float z, float yaw, float pitch, float distance, float view) {
        float flat = (float) Math.cos(pitch) * distance;
        camera(x - (float) Math.sin(yaw) * flat, y + (float) Math.sin(pitch) * distance, z + (float) Math.cos(yaw) * flat, yaw, pitch, view);
    }

    void fog(float from, float to, int argb) {
        fogFrom = from;
        fogTo = to;
        fog = argb;
    }

    void light(float x, float y, float z, float reach, int rgb, float strength) {
        if (lit == LIGHTS) return;
        float[] light = {x, y, z, reach, (rgb >> 16 & 255) / 255f * strength, (rgb >> 8 & 255) / 255f * strength, (rgb & 255) / 255f * strength};
        System.arraycopy(light, 0, lights, lit++ * 7, 7);
    }

    /** For everything drawn next. Glow is from 0 to 1, as bright without any light. Glass lets through what is behind it. */
    Diorama look(Skin skin, int tint, float glow, boolean clear) {
        this.skin = skin;
        this.tint = tint;
        this.glow = glow;
        this.clear = clear;
        return this;
    }

    // What the models of the game call for each corner.

    @Override
    public void addVertex(float x, float y, float z, int colour, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        corner(x, y, z, u, v, nx, ny, nz);
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        throw new UnsupportedOperationException();
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        return this;
    }

    @Override
    public VertexConsumer setColor(int argb) {
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        return this;
    }

    void model(PoseStack at, ModelPart part) {
        part.render(at, this, 0, 0, -1);
    }

    /** One corner of a face. With the fourth one it is drawn. */
    private void corner(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        // Lit from above and a little from the front, so that every side is different.
        float side = 0.62f + 0.3f * Math.max(0, ny) + 0.12f * Math.abs(nz) + 0.05f * nx;
        int at = corner * 8;
        float dx = x - eyeX;
        float dy = y - eyeY;
        float dz = z - eyeZ;
        float ahead = dx * sinYaw - dz * cosYaw;
        face[at] = dx * cosYaw + dz * sinYaw;
        face[at + 1] = dy * cosPitch + ahead * sinPitch;
        face[at + 2] = ahead * cosPitch - dy * sinPitch;
        face[at + 3] = u;
        face[at + 4] = v;
        for (int i = 0; i < 3; i++) face[at + 5 + i] = around[i] * side;
        for (int i = 0; i < lit; i++) {
            float lx = lights[i * 7] - x;
            float ly = lights[i * 7 + 1] - y;
            float lz = lights[i * 7 + 2] - z;
            float far = (float) Math.sqrt(lx * lx + ly * ly + lz * lz) + 0.01f;
            float share = 1 - far / lights[i * 7 + 3];
            if (share <= 0) continue;
            float falls = share * share * (0.45f + 0.55f * Math.max(0, (lx * nx + ly * ny + lz * nz) / far));
            for (int c = 0; c < 3; c++) face[at + 5 + c] += lights[i * 7 + 4 + c] * falls;
        }
        for (int i = 0; i < 3; i++) face[at + 5 + i] += (1 - face[at + 5 + i]) * glow;
        if (++corner < 4) return;
        corner = 0;
        polygon();
    }

    private final float[] cut = new float[6 * 8];

    /** Cuts off what is behind you and keeps the rest as triangles. */
    private void polygon() {
        int count = 0;
        for (int i = 0; i < 4; i++) {
            int a = i * 8;
            int b = (i + 1) % 4 * 8;
            boolean in = face[a + 2] >= NEAR;
            if (in) System.arraycopy(face, a, cut, count++ * 8, 8);
            if (in == face[b + 2] >= NEAR) continue;
            float share = (NEAR - face[a + 2]) / (face[b + 2] - face[a + 2]);
            for (int j = 0; j < 8; j++) cut[count * 8 + j] = face[a + j] + (face[b + j] - face[a + j]) * share;
            count++;
        }
        for (int i = 1; i + 1 < count; i++) triangle(0, i, i + 1);
    }

    private void triangle(int a, int b, int c) {
        if (triangles == tints.length) {
            corners = Arrays.copyOf(corners, corners.length * 2);
            skins = Arrays.copyOf(skins, triangles * 2);
            tints = Arrays.copyOf(tints, triangles * 2);
            glass = Arrays.copyOf(glass, triangles * 2);
        }
        int to = triangles * CORNER * 3;
        for (int i = 0; i < 3; i++) {
            int from = (i == 0 ? a : i == 1 ? b : c) * 8;
            float over = 1 / cut[from + 2];
            corners[to++] = width / 2f + cut[from] * over * focal;
            corners[to++] = height / 2f - cut[from + 1] * over * focal;
            corners[to++] = over;
            for (int j = 3; j < 8; j++) corners[to++] = cut[from + j] * over;
            corners[to++] = (fogTo <= 0 ? 0 : Stage.clamp((cut[from + 2] - fogFrom) / (fogTo - fogFrom))) * over;
        }
        skins[triangles] = skin;
        tints[triangles] = tint;
        glass[triangles++] = clear;
    }

    private final Vector3f spot = new Vector3f();
    private final Vector3f points = new Vector3f();

    /** A face with four corners, one after the other around it, each with x, y, z, u and v. */
    void quad(PoseStack.Pose at, float nx, float ny, float nz, float... corners) {
        at.transformNormal(nx, ny, nz, points);
        float x = points.x;
        float y = points.y;
        float z = points.z;
        for (int i = 0; i < 20; i += 5) {
            at.pose().transformPosition(corners[i], corners[i + 1], corners[i + 2], spot);
            corner(spot.x, spot.y, spot.z, corners[i + 3], corners[i + 4], x, y, z);
        }
    }

    /** The same without a place, straight in the world. */
    void quad(float nx, float ny, float nz, float... corners) {
        for (int i = 0; i < 20; i += 5) corner(corners[i], corners[i + 1], corners[i + 2], corners[i + 3], corners[i + 4], nx, ny, nz);
    }

    /** A block, with a texture that is as big as in the game. */
    void box(PoseStack.Pose at, float x0, float y0, float z0, float x1, float y1, float z1, Skin side, Skin top) {
        Skin before = skin;
        skin = side;
        float w = x1 - x0;
        float h = y1 - y0;
        float d = z1 - z0;
        quad(at, 0, 0, 1, x0, y1, z1, 0, 0, x0, y0, z1, 0, h, x1, y0, z1, w, h, x1, y1, z1, w, 0);
        quad(at, 0, 0, -1, x1, y1, z0, 0, 0, x1, y0, z0, 0, h, x0, y0, z0, w, h, x0, y1, z0, w, 0);
        quad(at, 1, 0, 0, x1, y1, z1, 0, 0, x1, y0, z1, 0, h, x1, y0, z0, d, h, x1, y1, z0, d, 0);
        quad(at, -1, 0, 0, x0, y1, z0, 0, 0, x0, y0, z0, 0, h, x0, y0, z1, d, h, x0, y1, z1, d, 0);
        skin = top;
        quad(at, 0, 1, 0, x0, y1, z0, 0, 0, x0, y1, z1, 0, d, x1, y1, z1, w, d, x1, y1, z0, w, 0);
        quad(at, 0, -1, 0, x0, y0, z1, 0, 0, x0, y0, z0, 0, d, x1, y0, z0, w, d, x1, y0, z1, w, 0);
        skin = before;
    }

    /** An item as you hold it, one block big and as thick as a pixel. */
    void item(PoseStack.Pose at, Skin item) {
        skin = item;
        float thick = 1 / 32f;
        quad(at, 0, 0, 1, 0, 1, thick, 0, 0, 0, 0, thick, 0, 1, 1, 0, thick, 1, 1, 1, 1, thick, 1, 0);
        quad(at, 0, 0, -1, 1, 1, -thick, 1, 0, 1, 0, -thick, 1, 1, 0, 0, -thick, 0, 1, 0, 1, -thick, 0, 0);
        // Its edge, wherever a pixel has none beside it.
        int size = item.width;
        for (int column = 0; column < size; column++) for (int row = 0; row < size; row++) {
            if (item.argb[row * size + column] >>> 24 < 128) continue;
            float x0 = column / (float) size;
            float x1 = (column + 1) / (float) size;
            float y1 = 1 - row / (float) size;
            float y0 = 1 - (row + 1) / (float) size;
            float u = (column + 0.5f) / size;
            float v = (row + 0.5f) / size;
            if (empty(item, column - 1, row)) quad(at, -1, 0, 0, x0, y1, -thick, u, v, x0, y0, -thick, u, v, x0, y0, thick, u, v, x0, y1, thick, u, v);
            if (empty(item, column + 1, row)) quad(at, 1, 0, 0, x1, y1, thick, u, v, x1, y0, thick, u, v, x1, y0, -thick, u, v, x1, y1, -thick, u, v);
            if (empty(item, column, row - 1)) quad(at, 0, 1, 0, x0, y1, -thick, u, v, x0, y1, thick, u, v, x1, y1, thick, u, v, x1, y1, -thick, u, v);
            if (empty(item, column, row + 1)) quad(at, 0, -1, 0, x0, y0, thick, u, v, x0, y0, -thick, u, v, x1, y0, -thick, u, v, x1, y0, thick, u, v);
        }
    }

    /** What you hold yourself, in the corner of the picture. Swing goes from 0 to 1 and back. */
    void hand(String item, float swing, float bob, boolean left) {
        float side = left ? -1 : 1;
        PoseStack pose = new PoseStack();
        pose.translate(eyeX, eyeY, eyeZ);
        pose.mulPose(new Quaternionf().rotateY(-yaw).rotateX(-pitch));
        pose.translate(side * (0.3f - 0.2f * swing), -0.42f + 0.1f * swing + 0.03f * bob, -1.1f - 0.25f * swing);
        pose.mulPose(new Quaternionf().rotateY(side * 0.5f).rotateX(-1.1f * swing).rotateY(side * 1.25f).rotateZ(-0.2f * side));
        pose.scale(0.62f * side, 0.62f, 0.62f);
        pose.translate(-0.5f, -0.4f, 0);
        look(null, -1, 0.35f, false).item(pose.last(), skin(item));
    }

    /** The same for somebody who fights. At a time of 1 the blow is there. */
    void hand(String item, Fighter.Move move, float t, float guard, float bob, boolean left) {
        float side = left ? -1 : 1;
        float back = Stage.smooth(t, 1.3f, 2.1f);
        float go = Stage.smooth(t, 0.55f, 1) * (1 - back);
        float wind = Stage.smooth(t, 0, 0.5f) * (1 - Stage.smooth(t, 0.55f, 1));
        float x = 0.3f - 0.32f * guard;
        float y = -0.42f + 0.03f * bob + 0.16f * guard;
        float z = -1.1f;
        float down = 0;
        float roll = 1.25f * guard;
        switch (move) {
            case SLASH, BLINK -> {
                x += 0.25f * wind - 0.8f * go;
                y += 0.28f * wind + 0.05f * go;
                down = -0.7f * go;
                roll += -0.5f * wind + 1.5f * go;
            }
            case STAB -> {
                x -= 0.25f * go;
                y += 0.14f * go;
                z += 0.25f * wind - 0.6f * go;
                down = -1 * go;
            }
            case SHOT, CAST, BREATH -> {
                x -= 0.25f * (wind + go);
                y += 0.24f * (wind + go);
                roll += 0.35f * (float) Math.sin(t * 9) * go;
            }
            case DRINK -> {
                x -= 0.27f * (wind + go);
                y += (0.22f + 0.05f * (float) Math.sin(t * 14)) * (wind + go);
                down = 0.45f * go;
            }
            default -> {
                x -= 0.2f * go;
                y += 0.42f * wind;
                z -= 0.3f * go;
                down = 0.5f * wind - 1.6f * go;
            }
        }
        PoseStack pose = new PoseStack();
        pose.translate(eyeX, eyeY, eyeZ);
        pose.mulPose(new Quaternionf().rotateY(-yaw).rotateX(-pitch));
        pose.translate(side * x, y, z);
        pose.mulPose(new Quaternionf().rotateY(side * 0.5f).rotateX(down).rotateY(side * 1.25f).rotateZ((-0.2f + roll) * side));
        pose.scale(0.62f * side, 0.62f, 0.62f);
        pose.translate(-0.5f, -0.4f, 0);
        look(null, -1, 0.35f, false).item(pose.last(), skin(item));
    }

    /** Your own arm on the ground before you. It reaches ahead at 1 and has pulled you there at 0. */
    void arm(Skin skin, ModelPart arm, float side, float reach) {
        PoseStack pose = new PoseStack();
        pose.translate(eyeX, eyeY, eyeZ);
        pose.mulPose(new Quaternionf().rotateY(-yaw).rotateX(-pitch));
        pose.translate(side * (0.42f - 0.12f * reach), -0.42f + 0.1f * (float) Math.sin(Math.PI * reach), -0.3f - 0.55f * reach);
        pose.mulPose(new Quaternionf().rotateY(side * 0.35f).rotateX(1.35f));
        pose.scale(-0.75f, -0.75f, 0.75f);
        arm.setPos(0, 0, 0);
        arm.setRotation(0, 0, 0);
        arm.visible = true;
        look(skin, -1, 0.2f, false).model(pose, arm);
    }

    private static boolean empty(Skin item, int column, int row) {
        return column < 0 || row < 0 || column >= item.width || row >= item.height || item.argb[row * item.width + column] >>> 24 < 128;
    }

    private static final Skin ROUND = round();

    /** White in the middle, and nothing at the edge. */
    private static Skin round() {
        int[] argb = new int[128 * 128];
        for (int i = 0; i < argb.length; i++) {
            float share = Stage.clamp(1 - (float) Math.hypot(i % 128 - 63.5, i / 128 - 63.5) / 63.5f);
            argb[i] = Math.round(255 * share * share) << 24 | 0xFFFFFF;
        }
        return new Skin(128, 128, argb);
    }

    /** A soft light or a small square, which always faces you. */
    void dot(float x, float y, float z, float half, int argb, boolean soft) {
        look(soft ? ROUND : plain(-1), argb, 1, soft || argb >>> 24 < 255);
        float rx = cosYaw * half;
        float rz = sinYaw * half;
        float ux = sinYaw * sinPitch * half;
        float uy = cosPitch * half;
        float uz = -cosYaw * sinPitch * half;
        quad(0, 1, 0, x - rx + ux, y + uy, z - rz + uz, 0, 0, x - rx - ux, y - uy, z - rz - uz, 0, 0.999f, x + rx - ux, y - uy, z + rz - uz, 0.999f, 0.999f, x + rx + ux, y + uy, z + rz + uz, 0.999f, 0);
    }

    /** A soft dark round on the ground, under whoever stands there. */
    void shade(float x, float y, float z, float half, float strength) {
        round(x, y, z, half, Math.round(255 * strength) << 24);
    }

    /** A soft round of light on the ground. */
    void round(float x, float y, float z, float half, int argb) {
        look(ROUND, argb, 1, true);
        quad(0, 1, 0, x - half, y, z - half, 0, 0, x - half, y, z + half, 0, 0.999f, x + half, y, z + half, 0.999f, 0.999f, x + half, y, z - half, 0.999f, 0);
    }

    /** Where a point is in the picture, in shares of it. False behind you. */
    boolean project(float px, float py, float pz) {
        float dx = px - eyeX;
        float dy = py - eyeY;
        float dz = pz - eyeZ;
        float ahead = dx * sinYaw - dz * cosYaw;
        float depth = ahead * cosPitch - dy * sinPitch;
        if (depth < NEAR) return false;
        x = 0.5f + (dx * cosYaw + dz * sinYaw) / depth * focal / width;
        y = 0.5f - (dy * cosPitch + ahead * sinPitch) / depth * focal / height;
        return true;
    }

    /** Beside the game, which would stutter otherwise. */
    void paintLater() {
        painting = CompletableFuture.runAsync(this::paint);
    }

    /** Every core paints its own stripes of the picture. */
    void paint() {
        IntStream.range(0, (height + BAND - 1) / BAND).parallel().forEach(band -> {
            int from = band * BAND;
            int to = Math.min(height, from + BAND);
            for (int i = 0; i < triangles; i++) if (!glass[i]) paint(i, from, to);
            // What is clear needs all that is behind it.
            for (int i = 0; i < triangles; i++) if (glass[i]) paint(i, from, to);
        });
    }

    private void paint(int triangle, int from, int to) {
        int a = triangle * CORNER * 3;
        int b = a + CORNER;
        int c = b + CORNER;
        float[] at = corners;
        float ax = at[a];
        float ay = at[a + 1];
        float bx = at[b];
        float by = at[b + 1];
        float cx = at[c];
        float cy = at[c + 1];
        int top = Math.max(from, (int) Math.ceil(Math.min(ay, Math.min(by, cy)) - 0.5f));
        int bottom = Math.min(to - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy)) - 0.5f) - 1);
        if (top > bottom) return;
        float area = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay);
        if (Math.abs(area) < 1e-6f) return;
        float[] stepX = new float[7];
        float[] stepY = new float[7];
        for (int i = 0; i < 7; i++) {
            float ab = at[b + 2 + i] - at[a + 2 + i];
            float ac = at[c + 2 + i] - at[a + 2 + i];
            stepX[i] = (ab * (cy - ay) - ac * (by - ay)) / area;
            stepY[i] = (ac * (bx - ax) - ab * (cx - ax)) / area;
        }
        Skin skin = skins[triangle];
        int[] texels = skin.argb;
        int wide = skin.width;
        int high = skin.height;
        int maskX = wide - 1;
        int maskY = skin.height - 1;
        int tint = tints[triangle];
        float tintRed = (tint >> 16 & 255) / 255f;
        float tintGreen = (tint >> 8 & 255) / 255f;
        float tintBlue = (tint & 255) / 255f;
        boolean see = glass[triangle];
        float fogRed = fog >> 16 & 255;
        float fogGreen = fog >> 8 & 255;
        float fogBlue = fog & 255;
        for (int row = top; row <= bottom; row++) {
            float py = row + 0.5f;
            float left = Float.MAX_VALUE;
            float right = -Float.MAX_VALUE;
            for (int edge = 0; edge < 3; edge++) {
                float x0 = edge == 0 ? ax : edge == 1 ? bx : cx;
                float y0 = edge == 0 ? ay : edge == 1 ? by : cy;
                float x1 = edge == 0 ? bx : edge == 1 ? cx : ax;
                float y1 = edge == 0 ? by : edge == 1 ? cy : ay;
                if (y0 <= py == y1 <= py) continue;
                float cross = x0 + (py - y0) / (y1 - y0) * (x1 - x0);
                left = Math.min(left, cross);
                right = Math.max(right, cross);
            }
            int first = Math.max(0, (int) Math.ceil(left - 0.5f));
            int last = Math.min(width - 1, (int) Math.ceil(right - 0.5f) - 1);
            if (first > last) continue;
            float px = first + 0.5f - ax;
            float down = py - ay;
            float over = at[a + 2] + stepX[0] * px + stepY[0] * down;
            float u = at[a + 3] + stepX[1] * px + stepY[1] * down;
            float v = at[a + 4] + stepX[2] * px + stepY[2] * down;
            float red = at[a + 5] + stepX[3] * px + stepY[3] * down;
            float green = at[a + 6] + stepX[4] * px + stepY[4] * down;
            float blue = at[a + 7] + stepX[5] * px + stepY[5] * down;
            float mist = at[a + 8] + stepX[6] * px + stepY[6] * down;
            for (int i = row * width + first, end = row * width + last; i <= end; i++, over += stepX[0], u += stepX[1], v += stepX[2], red += stepX[3], green += stepX[4], blue += stepX[5], mist += stepX[6]) {
                if (over <= depths[i]) continue;
                float far = 1 / over;
                int texel = texels[((int) (v * far * high + SHIFT) & maskY) * wide + ((int) (u * far * wide + SHIFT) & maskX)];
                int alpha = texel >>> 24;
                if (see) {
                    alpha = alpha * (tint >>> 24) / 255;
                    if (alpha < 2) continue;
                } else {
                    if (alpha < 100) continue;
                    depths[i] = over;
                }
                float hazy = mist * far;
                float clean = 1 - hazy;
                float r = Math.min(255, (texel >> 16 & 255) * red * far * tintRed) * clean + fogRed * hazy;
                float g = Math.min(255, (texel >> 8 & 255) * green * far * tintGreen) * clean + fogGreen * hazy;
                float blueish = Math.min(255, (texel & 255) * blue * far * tintBlue) * clean + fogBlue * hazy;
                if (see) {
                    int behind = pixels[i];
                    float share = alpha / 255f;
                    r = (behind >> 16 & 255) + (r - (behind >> 16 & 255)) * share;
                    g = (behind >> 8 & 255) + (g - (behind >> 8 & 255)) * share;
                    blueish = (behind & 255) + (blueish - (behind & 255)) * share;
                }
                pixels[i] = 0xFF000000 | (int) r << 16 | (int) g << 8 | (int) blueish;
            }
        }
    }

    private void show(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (texture == null || texture.getPixels().getWidth() != width || texture.getPixels().getHeight() != height) {
            id = Identifier.fromNamespaceAndPath("eclipse", "arcade/" + name);
            texture = new DynamicTexture(id::toString, new NativeImage(width, height, false));
            // This also closes the one before.
            mc.getTextureManager().register(id, texture);
        }
        NativeImage image = texture.getPixels();
        for (int i = 0; i < pixels.length; i++) image.setPixel(i % width, i / width, pixels[i]);
        texture.upload();
    }

    void draw(Pad pad, int x, int y, int wide, int high) {
        if (texture != null) pad.picture(id, x, y, wide, high);
    }
}
