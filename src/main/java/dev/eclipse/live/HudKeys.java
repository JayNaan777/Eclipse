package dev.eclipse.live;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The movement keys and mouse buttons, lit up while you hold them. */
final class HudKeys {
    static final int WIDTH = 68;
    static final int HEIGHT = 74;

    private HudKeys() {}

    static void draw(GuiGraphicsExtractor g, Minecraft mc, Tint colour, Tint letters) {
        var options = mc.options;
        key(g, mc, options.keyUp, "", 26, 4, 18, colour, letters);
        key(g, mc, options.keyLeft, "", 6, 24, 18, colour, letters);
        key(g, mc, options.keyDown, "", 26, 24, 18, colour, letters);
        key(g, mc, options.keyRight, "", 46, 24, 18, colour, letters);
        key(g, mc, options.keyAttack, "Left", 6, 44, 28, colour, letters);
        key(g, mc, options.keyUse, "Right", 36, 44, 28, colour, letters);
        boolean jumps = options.keyJump.isDown();
        if (jumps) colour.fill(g, 6, 64, 64, 70, 255);
        else g.fill(6, 64, 64, 70, 0x30FFFFFF);
    }

    private static void key(GuiGraphicsExtractor g, Minecraft mc, KeyMapping key, String name, int x, int y, int width, Tint colour, Tint letters) {
        if (key.isDown()) colour.fill(g, x, y, x + width, y + 18, 255);
        else g.fill(x, y, x + width, y + 18, 0x30FFFFFF);
        String text = mc.font.plainSubstrByWidth(name.isEmpty() ? key.getTranslatedKeyMessage().getString() : name, width);
        letters.text(g, mc.font, text, x + (width - mc.font.width(text) + 1) / 2, y + 5);
    }
}
