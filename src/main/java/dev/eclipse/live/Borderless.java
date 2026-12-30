package dev.eclipse.live;

import com.mojang.blaze3d.platform.Window;
import dev.eclipse.Eclipse;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Fills the screen with a window without a frame, so switching to other programs is quick. */
final class Borderless {
    /** What the game does when the system tells it a new size. */
    private static final Method RESIZE;
    private static final Method RESIZE_PIXELS;

    static {
        try {
            RESIZE = Window.class.getDeclaredMethod("onResize", long.class, int.class, int.class);
            RESIZE_PIXELS = Window.class.getDeclaredMethod("onFramebufferResize", long.class, int.class, int.class);
            RESIZE.setAccessible(true);
            RESIZE_PIXELS.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private boolean used;
    /** Place and size of the window before, or null while it is normal. */
    private int[] before;

    void tick(Minecraft mc) {
        var window = mc.getWindow();
        if (used) follow(window);
        // Fullscreen comes first. The window goes back when that ends.
        boolean wanted = Eclipse.CONFIG.on("borderless", false) && !window.isFullscreen();
        if (wanted == (before != null)) return;
        used = true;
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

    /** Some systems do not tell the game about the new size, and then it only draws in a corner. */
    private static void follow(Window window) {
        int[] width = new int[1];
        int[] height = new int[1];
        try {
            GLFW.glfwGetWindowSize(window.handle(), width, height);
            if (width[0] > 0 && height[0] > 0 && (width[0] != window.getScreenWidth() || height[0] != window.getScreenHeight())) RESIZE.invoke(window, window.handle(), width[0], height[0]);
            GLFW.glfwGetFramebufferSize(window.handle(), width, height);
            if (width[0] > 0 && height[0] > 0 && (width[0] != window.getWidth() || height[0] != window.getHeight())) RESIZE_PIXELS.invoke(window, window.handle(), width[0], height[0]);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
