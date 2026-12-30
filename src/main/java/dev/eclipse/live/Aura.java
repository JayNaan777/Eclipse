package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The runes that are around you all the time, in third person. Lines and lights instead of particles, so they follow you smoothly. */
final class Aura {
    private static final int LIGHTS = 24;
    private static final double TURN_SECONDS = 3;
    /** From the shoulder along the upper edge of a wing, out and up in blocks. */
    private static final double[][] BONE = {{0.1, 1.25}, {0.4, 1.6}, {0.75, 1.85}, {1.15, 1.8}, {1.45, 1.55}};
    private static final int FEATHERS = 9;

    private Aura() {}

    static void draw(Minecraft mc, Set<Runes.Rune> runes) {
        if (runes.isEmpty() || mc.player == null || mc.player.isInvisible() || mc.options.getCameraType().isFirstPerson()) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Vec3 feet = mc.player.getPosition(partial);
        double seconds = System.nanoTime() / 1e9 % 3600;
        double turn = seconds / TURN_SECONDS % 1;
        double height = mc.player.getBbHeight();
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            for (Runes.Rune rune : runes) {
                switch (rune) {
                    case HALO -> lights(feet, rune, turn, height, Shade.AMBER);
                    case ORBIT -> lights(feet, rune, turn, height, Shade.BLUE);
                    case HELIX -> lights(feet, rune, turn, height, Shade.PINK);
                    case VORTEX -> lights(feet, rune, turn, height, Shade.GREEN);
                    case STAR -> star(feet.add(0, (height + 0.35) * size(), 0), 5, 2, 0.42 * size(), turn / 2, 0xFFFFE88A, 3);
                    case ATOM -> atom(feet, height, seconds);
                    case ANGEL, DEMON -> wings(feet, Mth.rotLerp(partial, mc.player.yBodyRotO, mc.player.yBodyRot), seconds, rune == Runes.Rune.ANGEL);
                    case SATURN -> {
                        for (int ring = 0; ring < 3; ring++) circle(feet.add(0, height * 0.5 * size(), 0), (0.75 + ring * 0.1) * size(), turn, 0.22, ring == 1 ? 0xFFFFE0A8 : 0xFFD79A52, 3);
                    }
                    case CIRCLE -> {
                        Vec3 ground = feet.add(0, 0.05, 0);
                        for (double far : new double[] {1, 1.12}) circle(ground, far * size(), 0, 0, 0xFFB06CFF, 3);
                        star(ground, 6, 2, size(), turn / 4, 0xFFD9B2FF, 3);
                    }
                    case RIPPLES -> {
                        for (int wave = 0; wave < 3; wave++) {
                            double part = (seconds / 2 + wave / 3.0) % 1;
                            circle(feet.add(0, 0.05, 0), (0.2 + 1.3 * part) * size(), 0, 0, (int) (255 * (1 - part)) << 24 | 0x7FE8FF, 3);
                        }
                    }
                    default -> { }
                }
            }
        }
    }

    private static void lights(Vec3 feet, Runes.Rune rune, double turn, double height, Shade shade) {
        for (int i = 0; i < LIGHTS; i++) Gizmos.point(feet.add(light(rune, (double) i / LIGHTS, turn, height).scale(size())), 0xFF000000 | (i % 2 == 0 ? shade.from : shade.to), 5);
    }

    /** A ring, higher on one side when it leans. */
    private static void circle(Vec3 middle, double radius, double turn, double lean, int colour, float wide) {
        int parts = 36;
        Vec3 from = null;
        for (int i = 0; i <= parts; i++) {
            Vec3 to = middle.add(ring((double) i / parts, radius)).add(0, radius * lean * Math.sin(2 * Math.PI * ((double) i / parts + turn)), 0);
            if (from != null) Gizmos.line(from, to, colour, wide);
            from = to;
        }
    }

    /** Lines from each point to the one that many further on. */
    private static void star(Vec3 middle, int points, int on, double radius, double turn, int colour, float wide) {
        for (int i = 0; i < points; i++) Gizmos.line(middle.add(ring((double) i / points + turn, radius)), middle.add(ring((double) (i + on) / points + turn, radius)), colour, wide);
    }

    /** Three rings around your chest, each with a light on its way. */
    private static void atom(Vec3 feet, double height, double seconds) {
        Vec3 middle = feet.add(0, height * 0.6 * size(), 0);
        for (int each = 0; each < 3; each++) {
            double turn = each / 3.0;
            circle(middle, 0.85 * size(), turn, 0.8, 0x5564F0C8, 2);
            for (int tail = 0; tail < 5; tail++) {
                double part = seconds / 1.6 + each / 3.0 - tail * 0.018;
                Gizmos.point(middle.add(ring(part, 0.85 * size())).add(0, 0.85 * size() * 0.8 * Math.sin(2 * Math.PI * (part + turn)), 0), (255 - tail * 45) << 24 | 0xB8FFE8, 9 - tail);
            }
        }
    }

    private static void wings(Vec3 feet, float body, double seconds, boolean angel) {
        Vec3 ahead = Vec3.directionFromRotation(0, body);
        Vec3 right = Runes.side(ahead);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 from = null;
            for (int i = 0; i <= FEATHERS; i++) {
                double part = (double) i / FEATHERS;
                Vec3 top = place(feet, ahead, right, side, bone(part), seconds);
                if (from != null) Gizmos.line(from, top, angel ? 0xFFFFFFFF : 0xFFB01818, 5);
                from = top;
                // Long ones in the middle. Those of a demon are thin bones with skin between them.
                double[] at = bone(part);
                double hang = (angel ? 0.35 + 0.65 * Math.sin(Math.PI * Math.min(1, part * 1.1)) : i % 3 == 0 ? 1 - part * 0.35 : 0.72 - part * 0.3);
                Vec3 tip = place(feet, ahead, right, side, new double[] {at[0] + 0.18 * part, at[1] - hang}, seconds);
                Gizmos.line(top, tip, angel ? i % 2 == 0 ? 0xE6FFF6DC : 0xE6DDEBFF : i % 3 == 0 ? 0xFF7A1010 : 0xA8400808, angel ? 6 : i % 3 == 0 ? 4 : 9);
            }
        }
    }

    /** A place on a wing, which goes back and forth from your back. */
    private static Vec3 place(Vec3 feet, Vec3 ahead, Vec3 right, int side, double[] at, double seconds) {
        double flap = 0.45 + 0.22 * Math.sin(2 * Math.PI * seconds / 1.8);
        return feet.add(right.scale(side * at[0] * Math.cos(flap) * size())).add(ahead.scale((-0.2 - at[0] * Math.sin(flap)) * size())).add(0, at[1] * size(), 0);
    }

    /** On the upper edge of a wing, from 0 at the shoulder to 1 at its end. */
    static double[] bone(double part) {
        double at = Math.clamp(part, 0, 1) * (BONE.length - 1);
        int before = Math.min((int) at, BONE.length - 2);
        double on = at - before;
        return new double[] {Mth.lerp(on, BONE[before][0], BONE[before + 1][0]), Mth.lerp(on, BONE[before][1], BONE[before + 1][1])};
    }

    /** The Player size module only changes how you look, so the game does not know it. */
    static double size() {
        return Eclipse.CONFIG.on("player_size", false) ? Settings.number("player_size.size", 75) / 100 : 1;
    }

    /** Where a light is, from the feet. Both the light and the turn go from 0 to 1. */
    static Vec3 light(Runes.Rune rune, double light, double turn, double height) {
        return switch (rune) {
            case ORBIT -> ring(light + turn, 0.9).add(0, height * (0.5 + 0.25 * Math.sin(2 * Math.PI * light)), 0);
            // Two strands, one on each side.
            case HELIX -> ring(light * 2 % 1 + turn + (light < 0.5 ? 0 : 0.5), 0.7).add(0, height * (light * 2 % 1), 0);
            // Wider the higher it gets, up to the hips.
            case VORTEX -> ring(light * 3 + turn, 0.25 + 0.45 * light).add(0, height * 0.5 * light, 0);
            default -> ring(light + turn, 0.35).add(0, height + 0.3, 0);
        };
    }

    static Vec3 ring(double part, double radius) {
        return new Vec3(radius * Math.cos(2 * Math.PI * part), 0, radius * Math.sin(2 * Math.PI * part));
    }
}
