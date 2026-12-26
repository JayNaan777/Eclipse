package dev.eclipse.live;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eclipse.Eclipse;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;

/** Keys the player picks in the menu. They are saved by name, such as "k" or "left.alt". */
final class Keys {
    private Keys() {}

    static int code(String setting, String fallback) {
        return code(Eclipse.CONFIG.get(setting, fallback));
    }

    /** -1 when there is no such key, which can only come from a change in the file by hand. */
    static int code(String name) {
        try {
            return key(name).getValue();
        } catch (IllegalArgumentException e) {
            return -1;
        }
    }

    private static InputConstants.Key key(String name) {
        return InputConstants.getKey("key.keyboard." + name.toLowerCase(Locale.ROOT).replace(' ', '.'));
    }

    /** The name of a key that was pressed, or an empty text when it has none. */
    static String name(KeyEvent event) {
        String name = InputConstants.getKey(event).getName();
        return name.startsWith("key.keyboard.") && !name.endsWith(".unknown") ? name.substring(13) : "";
    }

    /** As it is written on your keyboard. */
    static String shown(String name) {
        return code(name) == -1 ? name : key(name).getDisplayName().getString();
    }

    static boolean down(Minecraft mc, String setting, String fallback) {
        int code = code(setting, fallback);
        return code != -1 && InputConstants.isKeyDown(mc.getWindow(), code);
    }
}
