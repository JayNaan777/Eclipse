package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.util.Mth;

/** How a hand moves with what it holds: in rows of a time from 0 to 1, blocks to the right, up and back, degrees up, to the left and over, and blocks that it flies above the hand. */
final class Motion {
    private static final int ROW = 8;

    // Looked at. Every one ends as it began, or after whole turns.
    private static final Motion BOTH_SIDES = new Motion(3600, 0.14, -0.28, 0.14, 0, 18, 62, 22, 0, 0.42, -0.26, 0.16, 0, 24, 70, 28, 0, 0.56, -0.3, 0.16, 0, 16, -62, -24, 0, 0.86, -0.28, 0.13, 0, 22, -70, -30, 0);
    private static final Motion CHECK = new Motion(3000, 0.16, -0.22, 0.1, 0.05, 48, 20, 38, 0, 0.34, -0.22, 0.12, 0.05, 52, 24, 44, 0, 0.42, -0.2, 0.06, 0.05, 46, 20, 36, 0, 0.5, -0.22, 0.12, 0.05, 52, 24, 44, 0, 0.66, -0.18, 0.1, 0.02, 30, -30, -40, 0, 0.84, -0.18, 0.12, 0.02, 34, -34, -46, 0);
    private static final Motion FINGER_SPIN = new Motion(2400, 0.16, -0.24, 0.16, 0, 20, 30, 10, 0, 0.62, -0.24, 0.16, 0, 1100, 30, 10, 0, 0.72, -0.24, 0.1, 0, 1070, 20, 0, 0, 0.84, -0.22, 0.14, -0.05, 1085, 10, 0, 0, 1, 0, 0, 0, 1080, 0, 0, 0);
    private static final Motion GUN_TOSS = new Motion(2200, 0.18, -0.24, -0.02, 0, 10, 40, 0, 0, 0.42, -0.24, 0.08, 0, 210, 40, 0, 0.42, 0.66, -0.24, 0.04, 0, 375, 40, 0, 0, 0.74, -0.24, -0.04, 0, 385, 35, 0, 0, 0.86, -0.2, 0.06, 0, 380, 20, 10, 0, 1, 0, 0, 0, 360, 0, 0, 0);
    private static final Motion HEFT = new Motion(3400, 0.18, -0.12, 0.06, 0.1, 56, 14, 14, 0, 0.3, -0.12, 0.0, 0.1, 50, 14, 10, 0, 0.4, -0.12, 0.07, 0.1, 58, 14, 14, 0, 0.58, -0.3, 0.12, 0, 12, 64, 16, 0, 0.84, -0.3, 0.14, 0, 16, 72, 20, 0);
    private static final Motion FLAT = new Motion(3600, 0.14, -0.2, 0.16, 0, 12, 20, 74, 0, 0.34, -0.2, 0.18, 0, 8, 14, 80, 0, 0.52, -0.2, 0.18, 0, 192, 14, 80, 0, 0.74, -0.2, 0.16, 0, 186, 8, 84, 0, 0.9, -0.1, 0.1, 0, 350, 6, 30, 0, 1, 0, 0, 0, 360, 0, 0, 0);
    private static final Motion BLADE_SIDES = new Motion(3200, 0.15, -0.26, 0.14, 0.05, 6, 84, 14, 0, 0.4, -0.26, 0.16, 0.05, 10, 92, 20, 0, 0.56, -0.24, 0.16, 0.05, 6, -86, -14, 0, 0.82, -0.26, 0.14, 0.05, 12, -94, -22, 0);
    private static final Motion TWIRL = new Motion(2200, 0.14, -0.26, 0.16, 0, 0, 80, 0, 0, 0.66, -0.26, 0.18, 0, -1080, 80, 0, 0, 0.8, -0.2, 0.12, 0, -1090, 40, 10, 0, 1, 0, 0, 0, -1080, 0, 0, 0);
    private static final Motion BLADE_TOSS = new Motion(2400, 0.16, -0.24, -0.04, 0, -14, 40, 0, 0, 0.42, -0.24, 0.1, 0, -380, 50, 0, 0.5, 0.68, -0.24, 0.02, 0, -715, 40, 0, 0, 0.76, -0.24, -0.06, 0, -735, 30, 0, 0, 0.88, -0.16, 0.06, 0, -715, 20, 14, 0, 1, 0, 0, 0, -720, 0, 0, 0);
    private static final Motion FLOURISH = new Motion(2400, 0.12, -0.1, 0.1, 0, 20, -20, -30, 0, 0.38, -0.3, 0.06, -0.1, -350, 30, 40, 0, 0.5, -0.34, 0.1, 0, -370, 50, 50, 0, 0.76, -0.1, 0.06, -0.1, -710, -20, -30, 0, 0.88, -0.12, 0.14, 0, -700, 0, 0, 0, 1, 0, 0, 0, -720, 0, 0, 0);
    private static final Motion SHOULDER = new Motion(3000, 0.2, -0.16, 0.06, -0.1, 30, 30, -38, 0, 0.3, -0.16, -0.02, -0.1, 34, 30, -44, 0, 0.4, -0.16, 0.05, -0.1, 28, 30, -36, 0, 0.64, -0.24, 0.12, 0, 4, 66, 20, 0, 0.84, -0.24, 0.14, 0, 8, 74, 26, 0);
    private static final Motion WHEEL = new Motion(2600, 0.14, -0.36, 0.26, -0.35, 0, 0, 30, 0, 0.72, -0.36, 0.26, -0.35, 0, 0, 1100, 0, 0.84, -0.2, 0.12, -0.1, 10, 0, 1070, 0, 1, 0, 0, 0, 0, 0, 1080, 0);
    private static final Motion ROTOR = new Motion(2600, 0.16, -0.34, 0.3, -0.35, -14, 0, 86, 0, 0.72, -0.34, 0.34, -0.35, -14, 1080, 86, 0, 0.86, -0.16, 0.14, -0.1, 0, 1080, 30, 0, 1, 0, 0, 0, 0, 1080, 0, 0);

    // Attacks. What strikes is there after a third of the time.
    private static final Motion SLASH_LEFT = new Motion(0, 0.12, 0.08, 0.16, 0.06, 6, -30, -34, 0, 0.4, -0.5, 0.14, -0.25, -72, 46, 50, 0, 0.55, -0.56, 0.05, -0.2, -84, 54, 58, 0);
    private static final Motion SLASH_RIGHT = new Motion(0, 0.14, -0.48, 0.12, 0, -14, 44, 62, 0, 0.42, 0.02, 0.16, -0.3, -76, -30, -40, 0, 0.56, 0.1, 0.07, -0.2, -86, -44, -52, 0);
    private static final Motion CHOP = new Motion(0, 0.16, -0.14, 0.26, 0.12, 44, 4, 0, 0, 0.4, -0.28, 0.12, -0.34, -88, 8, 6, 0, 0.56, -0.28, 0.02, -0.28, -100, 8, 6, 0);
    private static final Motion THRUST = new Motion(0, 0.14, -0.08, 0.04, 0.2, -62, 6, 0, 0, 0.38, -0.3, 0.12, -0.6, -84, 8, 0, 0, 0.54, -0.28, 0.1, -0.5, -82, 8, 0, 0);
    private static final Motion SPIN = new Motion(0, 0.12, -0.12, 0.14, 0, 10, 0, -10, 0, 0.62, -0.34, 0.08, -0.35, -400, 20, 20, 0, 1, 0, 0, 0, -360, 0, 0, 0);
    private static final Motion SAW = new Motion(0, 0.2, -0.24, 0.1, -0.24, -64, 10, 4, 0, 0.35, -0.26, 0.08, -0.3, -68, 11, 6, 0, 0.5, -0.24, 0.11, -0.26, -63, 9, 3, 0, 0.65, -0.26, 0.08, -0.3, -68, 11, 6, 0);
    private static final Motion CAST = new Motion(0, 0.14, -0.06, 0.12, 0.1, 16, 0, -8, 0, 0.38, -0.2, 0.08, -0.3, -44, 6, 6, 0, 0.55, -0.2, 0.06, -0.26, -40, 6, 6, 0);

    /** How high what you hold flies above your hand in this frame. */
    static float tossed;

    /** How long it takes. An attack takes as long as your swing. */
    final int millis;
    private final float[] rows;

    private Motion(int millis, double... rows) {
        this.millis = millis;
        boolean ends = rows[rows.length - ROW] == 1;
        this.rows = new float[ROW + rows.length + (ends ? 0 : ROW)];
        for (int i = 0; i < rows.length; i++) this.rows[ROW + i] = (float) rows[i];
        this.rows[this.rows.length - ROW] = 1;
    }

    /** Right, up, back, and the turns, and how high it flies. */
    float[] at(float time) {
        float[] now = new float[ROW - 1];
        int row = ROW;
        while (row < rows.length - ROW && rows[row] < time) row += ROW;
        float share = (float) Mth.smoothstep(Math.clamp((time - rows[row - ROW]) / (rows[row] - rows[row - ROW]), 0, 1));
        for (int i = 0; i < now.length; i++) now[i] = Mth.lerp(share, rows[row - ROW + 1 + i], rows[row + 1 + i]);
        return now;
    }

    /** From where the game holds an item. The left hand does it as in a mirror. */
    void move(PoseStack pose, boolean left, float time) {
        float[] now = at(time);
        int side = left ? -1 : 1;
        tossed = now[6];
        pose.translate(side * now[0], now[1] + now[6], now[2]);
        // Around the fist.
        pose.translate(side * 0.07f, 0.06f, 0.07f);
        pose.mulPose(Axis.YP.rotationDegrees(side * now[4]));
        pose.mulPose(Axis.XP.rotationDegrees(now[3]));
        pose.mulPose(Axis.ZP.rotationDegrees(side * now[5]));
        pose.translate(side * -0.07f, -0.06f, -0.07f);
    }

    static boolean isPole(Weapon weapon) {
        return weapon.shape().least.y <= -10;
    }

    /** What its blows look like, one after the other. None for guns, which only kick. */
    static List<Motion> attacks(Weapon weapon) {
        if (weapon.isGun()) return List.of();
        return switch (weapon.shot) {
            case MAGIC -> List.of(CAST);
            case SAW -> List.of(SAW);
            case HUM -> List.of(SLASH_LEFT, SLASH_RIGHT, SPIN);
            case BONK, TWANG, SPLASH -> List.of(CHOP, SLASH_LEFT);
            case HEAVY_SWING -> isPole(weapon) ? List.of(SLASH_LEFT, SLASH_RIGHT, CHOP) : List.of(CHOP, SLASH_LEFT, SLASH_RIGHT);
            default -> isPole(weapon) ? List.of(THRUST, SLASH_RIGHT) : isSmall(weapon) ? List.of(SLASH_LEFT, THRUST, SLASH_RIGHT) : List.of(SLASH_LEFT, SLASH_RIGHT, CHOP);
        };
    }

    /** How much longer than a usual swing it takes. */
    static float slower(Weapon weapon) {
        return weapon.shot == Weapon.Shot.HEAVY_SWING || weapon.shot == Weapon.Shot.BONK ? 1.4f : 1.15f;
    }

    private static boolean isSmall(Weapon weapon) {
        return weapon.shape().most.y <= 14.5;
    }

    /** Held with one hand. */
    static boolean isHandgun(Weapon weapon) {
        return weapon.isGun() && weapon.shape().most.x < 15 && weapon.shape().least.x > -6 && weapon.shape().most.y < 12;
    }

    /** The ways to look at it. Without a weapon it is anything that you hold. */
    static List<Motion> inspects(Weapon weapon) {
        if (weapon == null) return List.of(BLADE_SIDES, FLAT, BLADE_TOSS);
        if (isHandgun(weapon)) return List.of(BOTH_SIDES, FINGER_SPIN, GUN_TOSS, CHECK);
        if (weapon.isGun()) return weapon.shot == Weapon.Shot.CANNON || weapon.shape().most.x > 22 ? List.of(BOTH_SIDES, HEFT) : List.of(BOTH_SIDES, CHECK, HEFT);
        if (isPole(weapon)) return List.of(WHEEL, ROTOR, SHOULDER);
        if (isSmall(weapon)) return List.of(BLADE_SIDES, TWIRL, BLADE_TOSS);
        return switch (weapon.shot) {
            case HEAVY_SWING, SAW -> List.of(SHOULDER, FLAT);
            case HUM -> List.of(WHEEL, FLOURISH, FLAT);
            case BONK, TWANG, SPLASH -> List.of(BLADE_TOSS, SHOULDER, WHEEL);
            default -> List.of(FLAT, FLOURISH, BLADE_SIDES, BLADE_TOSS);
        };
    }
}
