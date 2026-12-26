package dev.eclipse.live;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;

/** Keys the player picks in the menu. */
final class Keys {
    static final List<String> NAMES = List.of("Left Alt", "Right Alt", "Caps Lock", "Grave Accent", "C", "G", "H", "K", "L", "N", "O", "P", "R", "U", "V", "X", "Y", "Z");

    private Keys() {}

    static int code(String setting, String fallback) {
        return code(Eclipse.CONFIG.get(setting, fallback));
    }

    /** -1 when there is no such key, which can only come from a change in the file by hand. */
    static int code(String name) {
        try {
            return InputConstants.getKey("key.keyboard." + name.toLowerCase(Locale.ROOT).replace(' ', '.')).getValue();
        } catch (IllegalArgumentException e) {
            return -1;
        }
    }

    static boolean down(Minecraft mc, String setting, String fallback) {
        int code = code(setting, fallback);
        return code != -1 && InputConstants.isKeyDown(mc.getWindow(), code);
    }
}
