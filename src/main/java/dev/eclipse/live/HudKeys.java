package dev.eclipse.live;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The movement keys and mouse buttons, lit up while you hold them, and a compass. */
final class HudKeys {
    static final int WIDTH = 68;
    static final int HEIGHT = 74;
    static final int COMPASS = 150;
    private static final String[] WINDS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
    /** How far to each side the compass shows, in degrees. */
    private static final float SIDE = 90;

    private HudKeys() {}

    static void draw(GuiGraphicsExtractor g, Minecraft mc, int colour) {
        var options = mc.options;
        key(g, mc, options.keyUp, "", 26, 4, 18, colour);
        key(g, mc, options.keyLeft, "", 6, 24, 18, colour);
        key(g, mc, options.keyDown, "", 26, 24, 18, colour);
        key(g, mc, options.keyRight, "", 46, 24, 18, colour);
        key(g, mc, options.keyAttack, "Left", 6, 44, 28, colour);
        key(g, mc, options.keyUse, "Right", 36, 44, 28, colour);
        boolean jumps = options.keyJump.isDown();
        g.fill(6, 64, 64, 70, jumps ? colour : 0x30FFFFFF);
    }

    private static void key(GuiGraphicsExtractor g, Minecraft mc, KeyMapping key, String name, int x, int y, int width, int colour) {
        g.fill(x, y, x + width, y + 18, key.isDown() ? colour : 0x30FFFFFF);
        String text = mc.font.plainSubstrByWidth(name.isEmpty() ? key.getTranslatedKeyMessage().getString() : name, width);
        g.text(mc.font, text, x + (width - mc.font.width(text) + 1) / 2, y + 5, 0xFFFFFFFF);
    }

    static void drawCompass(GuiGraphicsExtractor g, Minecraft mc, int colour) {
        if (mc.player == null) return;
        float yaw = mc.player.getViewYRot(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        for (int i = 0; i < WINDS.length; i++) {
            float away = away(i * 45, yaw);
            if (Math.abs(away) > SIDE - 8) continue;
            int x = Math.round(COMPASS / 2f + away / SIDE * COMPASS / 2);
            g.text(mc.font, WINDS[i], x - mc.font.width(WINDS[i]) / 2, 4, i % 2 == 0 ? 0xFFFFFFFF : 0xFF9A9AAE);
        }
        g.fill(COMPASS / 2 - 1, 0, COMPASS / 2 + 1, 3, colour);
    }

    /** From where you look to a direction, negative to the left. */
    static float away(float direction, float yaw) {
        float away = (direction - yaw) % 360;
        return away > 180 ? away - 360 : away <= -180 ? away + 360 : away;
    }
}
