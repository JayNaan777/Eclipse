package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.HitResult;

/** Your own crosshair in place of Minecraft's. */
final class Crosshair {
    private Crosshair() {}

    static boolean on() {
        return Eclipse.CONFIG.on("crosshair", false);
    }

    static void draw(GuiGraphicsExtractor g, Minecraft mc) {
        if (!on() || !mc.options.getCameraType().isFirstPerson() && !View.camera("crosshair", "Off") || mc.gameMode == null || mc.gameMode.getPlayerMode() == GameType.SPECTATOR) return;
        boolean mob = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY && Eclipse.CONFIG.get("crosshair.mobs", "Red").equals("Red");
        int colour = mob ? 0xFFFF5555 : 0xFF000000 | (Eclipse.CONFIG.get("crosshair.colour", "White").equals("White") ? 0xFFFFFF : Shade.named(Eclipse.CONFIG.get("crosshair.colour", "White")).from);
        boolean edge = Eclipse.CONFIG.get("crosshair.edge", "On").equals("On");
        int[][] parts = parts(size("length", 8), size("gap", 4), size("thick", 2), size("dot", 2));
        g.pose().pushMatrix();
        // In pixels of the screen, so it can be finer than the rest of the HUD.
        g.pose().scale(1f / mc.getWindow().getGuiScale());
        g.pose().translate(mc.getWindow().getWidth() / 2, mc.getWindow().getHeight() / 2);
        if (edge) for (int[] part : parts) g.fill(part[0] - 1, part[1] - 1, part[2] + 1, part[3] + 1, 0xFF000000);
        for (int[] part : parts) g.fill(part[0], part[1], part[2], part[3], colour);
        g.pose().popMatrix();
    }

    private static int size(String part, int fallback) {
        return Math.round(Settings.number("crosshair." + part, fallback));
    }

    /** Left, top, right and bottom of each arm and the dot, around the middle. */
    static int[][] parts(int length, int gap, int thick, int dot) {
        int from = -thick / 2;
        int to = from + thick;
        int middle = -dot / 2;
        int[][] all = {{from - gap - length, from, from - gap, to}, {to + gap, from, to + gap + length, to}, {from, from - gap - length, to, from - gap}, {from, to + gap, to, to + gap + length}, {middle, middle, middle + dot, middle + dot}};
        return java.util.Arrays.stream(all).filter(part -> part[2] > part[0] && part[3] > part[1]).toArray(int[][]::new);
    }
}
