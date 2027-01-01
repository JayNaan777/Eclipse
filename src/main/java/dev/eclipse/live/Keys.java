package dev.eclipse.live;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eclipse.Eclipse;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.lwjgl.glfw.GLFW;

/** Keys and extra mouse buttons the player picks in the menu. They are saved by name, such as "k", "left.alt" or "mouse.4". */
final class Keys {
    /** Mouse buttons count down from here, so they never look like a key or like none. */
    private static final int MOUSE = -100;
    /** These are looked at while you play. The others belong to a menu, which only hears the keyboard. */
    static final Set<String> MOUSE_TOO = Set.of("freelook.key", "zoom.key", "route.key", "drop_scenes.skip", Invites.KEY + ".key", Inspect.KEY + ".key");

    private Keys() {}

    static int code(String setting, String fallback) {
        return code(Eclipse.CONFIG.get(setting, fallback));
    }

    /** -1 when there is no such key, which can only come from a change in the file by hand. */
    static int code(String name) {
        try {
            InputConstants.Key key = key(name);
            return key.getType() == InputConstants.Type.MOUSE ? MOUSE - key.getValue() : key.getValue();
        } catch (IllegalArgumentException e) {
            return -1;
        }
    }

    private static InputConstants.Key key(String name) {
        String written = name.toLowerCase(Locale.ROOT).replace(' ', '.');
        return InputConstants.getKey((written.matches("mouse\\.(\\d+|middle)") ? "key." : "key.keyboard.") + written);
    }

    /** The name of a key that was pressed, or an empty text when it has none. */
    static String name(KeyEvent event) {
        String name = InputConstants.getKey(event).getName();
        return name.startsWith("key.keyboard.") && !name.endsWith(".unknown") ? name.substring(13) : "";
    }

    /** An empty text for the two buttons you play with. */
    static String name(MouseButtonEvent event) {
        return event.button() < 2 ? "" : InputConstants.Type.MOUSE.getOrCreate(event.button()).getName().substring(4);
    }

    /** As it is written on your keyboard. */
    static String shown(String name) {
        return code(name) == -1 ? name : key(name).getDisplayName().getString();
    }

    static boolean down(Minecraft mc, String setting, String fallback) {
        int code = code(setting, fallback);
        return isDown(mc, code);
    }

    static boolean isDown(Minecraft mc, int code) {
        if (code <= MOUSE) return GLFW.glfwGetMouseButton(mc.getWindow().handle(), MOUSE - code) == GLFW.GLFW_PRESS;
        return code != -1 && InputConstants.isKeyDown(mc.getWindow(), code);
    }
}
