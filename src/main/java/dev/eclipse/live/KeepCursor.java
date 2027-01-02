package dev.eclipse.live;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** When a menu follows another one, the mouse stays where it was. The game puts it in the middle, because the first one closes for a moment. */
final class KeepCursor {
    static final String KEY = "keep_cursor";
    private static final long SOON = 1000;

    private Screen last;
    private double x;
    private double y;
    private long seen;

    /** In every frame. */
    void look(Minecraft mc) {
        if (!(mc.screen instanceof AbstractContainerScreen<?>)) return;
        MouseHandler mouse = mc.mouseHandler;
        long now = System.nanoTime() / 1_000_000;
        boolean centered = mouse.xpos() == mc.getWindow().getScreenWidth() / 2 && mouse.ypos() == mc.getWindow().getScreenHeight() / 2;
        if (mc.screen != last && last != null && now - seen < SOON && centered && Eclipse.CONFIG.on(KEY, true)) {
            move(mc, x, y);
        }
        last = mc.screen;
        x = mouse.xpos();
        y = mouse.ypos();
        seen = now;
    }

    static void move(Minecraft mc, double x, double y) {
        ServerText.write(MouseHandler.class, "xpos", mc.mouseHandler, x);
        ServerText.write(MouseHandler.class, "ypos", mc.mouseHandler, y);
        InputConstants.grabOrReleaseMouse(mc.getWindow(), InputConstants.CURSOR_NORMAL, x, y);
    }
}
