package dev.eclipse.live;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The movement keys and mouse buttons, lit up while you hold them. */
final class HudKeys {
    static final int WIDTH = 68;
    static final int HEIGHT = 74;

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
}
