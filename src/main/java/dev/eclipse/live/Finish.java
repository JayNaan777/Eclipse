package dev.eclipse.live;

import static dev.eclipse.live.Stage.blend;
import static dev.eclipse.live.Stage.bright;
import static dev.eclipse.live.Stage.hash;
import static dev.eclipse.live.Stage.noise;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** How a weapon is painted. */
enum Finish {
    /** White, because each weapon brings its own colours. */
    NORMAL("Normal", 0, 0, 0, (x, y, t) -> 0xFFFFFFFF),
    BLACK("Black", 0x3A3C42, 0x202126, 0xFF4040, (x, y, t) -> 0xFF26282E),
    WHITE("White", 0x9EA4AE, 0x5A5E68, 0x60D0FF, (x, y, t) -> 0xFFEDEFF4),
    GOLD("Gold", 0xB07A1C, 0x4A2C10, 0xFFF6B0, (x, y, t) -> shine(x, y, 0xFFF2B92C, 0xFFFFF0A0)),
    DIAMOND("Diamond", 0x2C8C96, 0x164850, 0xE0FFFF, (x, y, t) -> facets(x, y, 0xFF3FC8CE, 0xFFC8FFFC)),
    EMERALD("Emerald", 0x147A3A, 0x0C3C20, 0xC8FFD8, (x, y, t) -> facets(x, y, 0xFF1EB25A, 0xFF90F8B4)),
    RUBY("Ruby", 0x7A1428, 0x3C0A18, 0xFFD0D8, (x, y, t) -> facets(x, y, 0xFFC01C3C, 0xFFFF8CA0)),
    CAMO("Camo", 0x44483C, 0x2C3024, 0xFF6030, (x, y, t) -> camo(x, y, 0xFF5B6B3A, 0xFF3A4526, 0xFF8A7F52, 0xFF23281C)),
    DESERT("Desert Camo", 0x7A6C50, 0x4A3E2C, 0xFF6030, (x, y, t) -> camo(x, y, 0xFFD2B883, 0xFFB09460, 0xFFE8D8AC, 0xFF8A7048)),
    SNOW_CAMO("Snow Camo", 0x8A929E, 0x4A525E, 0x60D0FF, (x, y, t) -> camo(x, y, 0xFFE8EEF4, 0xFFB8C4D0, 0xFFFFFFFF, 0xFF7C8896)),
    WOOD("Wood", 0x6A6E76, 0x3A2414, 0xFFC050, (x, y, t) -> blend(0xFF8A5A30, 0xFF5C3818, rings(y + 5 * noise(x * 0.08f, y * 0.1f, 3), 0.9f))),
    CARBON("Carbon", 0x50545C, 0x1A1B1F, 0xFF3030, (x, y, t) -> ((x / 2 + y / 2) & 1) == 0 ? 0xFF2A2C32 : 0xFF17181C),
    TIGER("Tiger", 0x3A2A1C, 0x1E140C, 0xFFF0C0, (x, y, t) -> Math.abs(noise(x * 0.28f, y * 0.1f, 7) - 0.5f) < 0.09f ? 0xFF201408 : blend(0xFFF08A1E, 0xFFFFC060, y / 32f)),
    BLOOD("Blood", 0x50545C, 0x2A1416, 0xFF2020, (x, y, t) -> y < 9 + 14 * noise(x * 0.35f, 2, 5) ? blend(0xFF8E0C12, 0xFFC81E22, hash(x, y, 1)) : 0xFFB4B8C0),
    CANDY("Candy", 0xFF9CCB, 0xB05088, 0xFFFFFF, (x, y, t) -> (x + y) / 4 % 2 == 0 ? 0xFFFF6FB0 : 0xFFFFF2F8),
    SAKURA("Sakura", 0x8A6070, 0x4A2C38, 0xFFD0E4, (x, y, t) -> noise(x * 0.45f, y * 0.45f, 11) > 0.66f ? 0xFFFFA8C8 : blend(0xFFFBE4EC, 0xFFF0C4D4, y / 32f)),
    TOXIC("Toxic", 0x3A4A2C, 0x1C2A14, 0xC8FF40, 0.8f, (x, y, t) -> bubbles(x, y, t, 0xFF2E5A14, 0xFF6CCB1E, 0xFFD6FF58)),
    CYBER("Cyber", 0x2C3040, 0x14161E, 0x30F0FF, 1, (x, y, t) -> circuit(x, y, t, 0xFF161A26, 0xFF24E8FF, 0xFFFF30C0)),
    MATRIX("Code", 0x1C2C20, 0x0A140C, 0x50FF70, 1, (x, y, t) -> {
        float fall = ((y - t * (6 + 8 * hash(x, 1, 2)) + 32 * hash(x, 3, 4)) % 32 + 32) % 32 / 32;
        return hash(x, y, (int) (t * 3)) < 0.25f ? 0xFF04140A : blend(0xFF04140A, 0xFF58FF7A, fall * fall);
    }),
    NEON("Neon", 0x24202E, 0x100C18, 0xFF40E0, 1, (x, y, t) -> Math.floorMod(x - y + (int) (t * 8), 16) < 3 ? 0xFFFF3CE0 : Math.floorMod(x + y - (int) (t * 6), 20) < 2 ? 0xFF30F0FF : 0xFF1A1426),
    ICE("Ice", 0x86B8D8, 0x40708C, 0xE8FCFF, 0.5f, (x, y, t) -> Math.abs(noise(x * 0.25f, y * 0.25f, 4) - 0.5f) < 0.035f ? 0xFFFFFFFF : blend(0xFF7CC4EC, 0xFFD4F4FF, noise(x * 0.15f, y * 0.15f + t * 0.2f, 2))),
    OCEAN("Ocean", 0x2A5A7C, 0x12304A, 0x90FFF0, 1, (x, y, t) -> {
        float wave = noise(x * 0.16f + t * 0.5f, y * 0.3f, t * 0.4f);
        return wave > 0.68f ? 0xFFD8FCFF : blend(0xFF0A3C7C, 0xFF28B4D8, wave * 1.3f);
    }),
    AURORA("Aurora", 0x2A3A50, 0x141C2C, 0xA0FFE0, 1, (x, y, t) -> {
        float band = noise(x * 0.14f + t * 0.3f, t * 0.25f, 3) * 20 + 6;
        float near = Math.max(0, 1 - Math.abs(y - band) / 11);
        return blend(0xFF0C1230, blend(0xFF3CFFB0, 0xFFB060FF, noise(x * 0.1f, t * 0.2f, 9)), near);
    }),
    SUNSET("Sunset", 0x6A3450, 0x34182C, 0xFFE0A0, 0.6f, (x, y, t) -> {
        float at = Stage.clamp(y / 32f + 0.1f * (float) Math.sin(x * 0.3f + t));
        return at < 0.5f ? blend(0xFF5A2C8C, 0xFFF0508C, at * 2) : blend(0xFFF0508C, 0xFFFFC04C, at * 2 - 1);
    }),
    RAINBOW("Rainbow", 0x60646E, 0x2A2C34, 0xFFFFFF, 1, (x, y, t) -> hue((x + y) / 48f - t * 0.25f)),
    GOLD_FLOW("Flowing Gold", 0x8A5C14, 0x3A220C, 0xFFF8C0, 1, (x, y, t) -> {
        float flow = rings(x * 0.5f + 8 * noise(x * 0.1f, y * 0.12f, t * 0.3f) - t * 2, 0.8f);
        return blend(0xFF9A6410, 0xFFFFE884, flow * flow);
    }),
    INFERNO("Inferno", 0x3C2A26, 0x1C100E, 0xFFD040, 1, (x, y, t) -> fire(noise(x * 0.25f, y * 0.2f + t * 2, t * 0.5f) * 1.3f - (32 - y) / 32f * 0.45f)),
    LAVA("Magma", 0x342624, 0x1A1010, 0xFFA030, 0.7f, (x, y, t) -> {
        float crack = Math.abs(noise(x * 0.2f, y * 0.2f, 5) - 0.5f);
        return crack < 0.07f ? blend(0xFFFFD040, 0xFFF04810, crack / 0.07f + 0.3f * (float) Math.sin(t * 2 + x * 0.3f)) : blend(0xFF2A1C1A, 0xFF403030, hash(x, y, 2));
    }),
    LIGHTNING("Lightning", 0x34405C, 0x161C2C, 0xFFFFA0, 1, (x, y, t) -> {
        int strike = (int) (t * 5);
        float bolt = 32 * noise(x * 0.4f, strike * 3.7f, 1);
        float near = Math.abs(y - bolt);
        return near < 1 ? 0xFFFFFFFF : blend(0xFF60A0FF, 0xFF141C3C, near / 5);
    }),
    CRIMSON("Crimson", 0x4A1420, 0x22080E, 0xFF5060, 0.8f, (x, y, t) -> blend(0xFF3A0410, 0xFFF02840, (float) Math.pow(noise(x * 0.2f - t * 0.4f, y * 0.2f, t * 0.5f), 1.6))),
    DARK_MATTER("Dark Matter", 0x2A2036, 0x120C1A, 0xB050FF, 1, (x, y, t) -> {
        float near = Math.abs(noise(x * 0.16f + t * 0.2f, y * 0.16f - t * 0.15f, t * 0.3f) - 0.5f);
        return blend(0xFFB860FF, 0xFF0A0612, near * 9);
    }),
    PHASE("Phase", 0x38405C, 0x1A2034, 0xFF90FF, 1, (x, y, t) -> blend(0xFF28D0F0, 0xFFF050D8, 0.5f + 0.5f * (float) Math.sin(x * 0.22f + y * 0.12f + t * 2))),
    GALAXY("Galaxy", 0x2C2C4C, 0x12122A, 0xFFE0FF, 1, (x, y, t) -> {
        if (hash(x, y, 8) < 0.05f) return blend(0xFF404070, 0xFFFFFFFF, 0.5f + 0.5f * (float) Math.sin(t * 3 + 9 * hash(y, x, 1)));
        return blend(blend(0xFF0C0A28, 0xFF7030B8, noise(x * 0.13f + t * 0.1f, y * 0.13f, 6) * 1.2f), 0xFFE060B0, noise(x * 0.11f, y * 0.11f + t * 0.1f, 15) - 0.45f);
    }),
    NIGHT("Night", 0x24283C, 0x10121E, 0xFFF4C0, 0.6f, (x, y, t) -> {
        if (Math.hypot(x - 23, y - 8) < 4 && Math.hypot(x - 21, y - 7) > 3.4) return 0xFFFFF4C8;
        if (hash(x, y, 3) < 0.035f) return blend(0xFF1C2448, 0xFFFFFFFF, 0.5f + 0.5f * (float) Math.sin(t * 2 + 9 * hash(y, x, 1)));
        return blend(0xFF0A0E24, 0xFF283468, y / 32f);
    });

    /** The colour at a place from 0 to 31 after so many seconds. */
    private interface Pattern {
        int at(int x, int y, float time);
    }

    /** One quarter of the texture for each part of a shape. */
    static final int QUARTER = 32;
    static final int SIDE = 2 * QUARTER;
    /** Milliseconds a picture stays before the next one of a moving paint. */
    private static final int STAYS = 66;

    final String label;
    /** Zero when the weapon brings it. */
    final int glow;
    private final int metal;
    private final int grip;
    private final float speed;
    private final Pattern pattern;
    private DynamicTexture texture;
    private long painted;

    Finish(String label, int metal, int grip, int glow, Pattern pattern) {
        this(label, metal, grip, glow, 0, pattern);
    }

    Finish(String label, int metal, int grip, int glow, float speed, Pattern pattern) {
        this.label = label;
        this.metal = 0xFF000000 | metal;
        this.grip = 0xFF000000 | grip;
        this.glow = glow == 0 ? 0 : 0xFF000000 | glow;
        this.speed = speed;
        this.pattern = pattern;
    }

    static Finish named(String label) {
        for (Finish finish : values()) if (finish.label.equalsIgnoreCase(label)) return finish;
        return null;
    }

    boolean moves() {
        return speed != 0;
    }

    int colour(Shape.Part part, int x, int y, float time) {
        float grain = 0.9f + 0.14f * hash(x, y, part.ordinal());
        return switch (part) {
            case BODY -> bright(pattern.at(x, y, time), moves() ? 1 : grain);
            case METAL -> bright(this == NORMAL ? 0xFF8E95A0 : metal, grain);
            case GRIP -> bright(this == NORMAL ? 0xFF5C4A3E : blend(grip, pattern.at(x, y, time), 0.45f), grain * (y % 3 == 0 ? 0.75f : 1));
            case GLOW -> bright(this == NORMAL ? 0xFFFFFFFF : glow, 0.95f + 0.05f * grain);
        };
    }

    /** Its picture as it is now. Only what is on the screen is asked for, so only that is painted. */
    Identifier texture() {
        Identifier id = Identifier.fromNamespaceAndPath("eclipse", "weapon/" + name().toLowerCase(java.util.Locale.ROOT));
        long now = System.nanoTime() / 1_000_000;
        boolean isNew = texture == null;
        if (!isNew && (!moves() || now - painted < STAYS)) return id;
        painted = now;
        if (isNew) {
            texture = new DynamicTexture(id::toString, new NativeImage(SIDE, SIDE, false));
            Minecraft.getInstance().getTextureManager().register(id, texture);
        }
        float time = now % 3_600_000 / 1000f * speed;
        NativeImage image = texture.getPixels();
        for (Shape.Part part : Shape.Part.values()) {
            if (!isNew && part != Shape.Part.BODY && part != Shape.Part.GRIP) continue;
            int left = part.ordinal() % 2 * QUARTER;
            int top = part.ordinal() / 2 * QUARTER;
            for (int y = 0; y < QUARTER; y++) for (int x = 0; x < QUARTER; x++) image.setPixel(left + x, top + y, colour(part, x, y, time));
        }
        texture.upload();
        return id;
    }

    // What several are made of.

    private static float rings(float at, float often) {
        return 0.5f + 0.5f * (float) Math.sin(at * often);
    }

    private static int shine(int x, int y, int from, int to) {
        return blend(from, to, (float) Math.pow(rings(x - y * 1.5f, 0.28f), 3));
    }

    private static int facets(int x, int y, int from, int to) {
        int cell = Math.floorDiv(x + y, 6) * 31 + Math.floorDiv(x - y, 6);
        return blend(from, to, (float) Math.pow(hash(cell, 5, 5), 1.7));
    }

    private static int camo(int x, int y, int one, int two, int three, int four) {
        if (noise(x * 0.16f, y * 0.22f, 31) > 0.62f) return two;
        if (noise(x * 0.18f, y * 0.24f, 57) > 0.64f) return three;
        return noise(x * 0.2f, y * 0.26f, 83) > 0.68f ? four : one;
    }

    private static int bubbles(int x, int y, float t, int dark, int green, int light) {
        float at = noise(x * 0.3f, y * 0.3f + t, t * 0.3f);
        return at > 0.7f ? light : blend(dark, green, at * 1.4f);
    }

    private static int circuit(int x, int y, float t, int ground, int one, int two) {
        boolean line = y % 6 == 0 && hash(x / 5, y, 1) < 0.7f || x % 7 == 0 && hash(x, y / 5, 2) < 0.5f;
        if (!line) return ground;
        float pulse = rings(x + y - t * 9, 0.35f);
        return blend(ground, hash(x / 7, y / 6, 3) < 0.35f ? two : one, 0.35f + 0.65f * pulse);
    }

    private static int fire(float heat) {
        if (heat < 0.3f) return blend(0xFF200808, 0xFF8C1408, heat / 0.3f);
        return heat < 0.6f ? blend(0xFF8C1408, 0xFFFF7A10, (heat - 0.3f) / 0.3f) : blend(0xFFFF7A10, 0xFFFFF0A0, (heat - 0.6f) / 0.3f);
    }

    private static int hue(float at) {
        return 0xFF000000 | java.awt.Color.HSBtoRGB(at, 0.75f, 1);
    }
}
