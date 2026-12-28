package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Fills the screen with a window without a frame, so switching to other programs is quick. */
final class Borderless {
    /** Place and size of the window before, or null while it is normal. */
    private int[] before;

    void tick(Minecraft mc) {
        var window = mc.getWindow();
        // Fullscreen comes first. The window goes back when that ends.
        boolean wanted = Eclipse.CONFIG.on("borderless", false) && !window.isFullscreen();
        if (wanted == (before != null)) return;
        long handle = window.handle();
        if (!wanted) {
            GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
            if (!window.isFullscreen()) GLFW.glfwSetWindowMonitor(handle, 0, before[0], before[1], before[2], before[3], GLFW.GLFW_DONT_CARE);
            before = null;
            return;
        }
        var monitor = window.findBestMonitor();
        if (monitor == null) return;
        int[] x = new int[1];
        int[] y = new int[1];
        int[] width = new int[1];
        int[] height = new int[1];
        GLFW.glfwGetWindowPos(handle, x, y);
        GLFW.glfwGetWindowSize(handle, width, height);
        before = new int[] {x[0], y[0], width[0], height[0]};
        GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
        var mode = monitor.getCurrentMode();
        GLFW.glfwSetWindowMonitor(handle, 0, monitor.getX(), monitor.getY(), mode.getWidth(), mode.getHeight(), GLFW.GLFW_DONT_CARE);
    }
}
