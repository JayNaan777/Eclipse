package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

/** Lights around yourself in third person. Only you see them. */
final class Aura {
    private static final int LIGHTS = 24;
    private static final double TURN_SECONDS = 3;

    private Aura() {}

    static void draw(Minecraft mc) {
        if (mc.player == null || mc.player.isInvisible() || mc.options.getCameraType().isFirstPerson() || !Eclipse.CONFIG.on("aura", false)) return;
        String shape = Eclipse.CONFIG.get("aura.shape", "Halo");
        Shade shade = Shade.named(Eclipse.CONFIG.get("aura.colour", ""));
        Vec3 feet = mc.player.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        double size = size();
        double turn = System.nanoTime() / 1e9 / TURN_SECONDS % 1;
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            for (int i = 0; i < LIGHTS; i++) {
                int colour = 0xFF000000 | (i % 2 == 0 ? shade.from : shade.to);
                Gizmos.point(feet.add(light(shape, (double) i / LIGHTS, turn, mc.player.getBbHeight()).scale(size)), colour, 5);
            }
        }
    }

    /** The Player size module only changes how you look, so the game does not know it. */
    static double size() {
        return Eclipse.CONFIG.on("player_size", false) ? Settings.number("player_size.size", 75) / 100 : 1;
    }

    /** Where a light is, from the feet. Both the light and the turn go from 0 to 1. */
    static Vec3 light(String shape, double light, double turn, double height) {
        return switch (shape) {
            case "Orbit" -> ring(light + turn, 0.9).add(0, height * (0.5 + 0.25 * Math.sin(2 * Math.PI * light)), 0);
            // Two strands, one on each side.
            case "Helix" -> ring(light * 2 % 1 + turn + (light < 0.5 ? 0 : 0.5), 0.7).add(0, height * (light * 2 % 1), 0);
            default -> ring(light + turn, 0.35).add(0, height + 0.3, 0);
        };
    }

    static Vec3 ring(double part, double radius) {
        return new Vec3(radius * Math.cos(2 * Math.PI * part), 0, radius * Math.sin(2 * Math.PI * part));
    }
}
