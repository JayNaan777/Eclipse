package dev.eclipse.live;

import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.eclipse.Eclipse;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;

/** The chat as wide and as high as you want. The game stops at 320 by 180. */
final class ChatSize {
    static final String KEY = "chat_size";
    /** Below the chat, fixed by the game, and a little at the top. */
    private static final int ABOVE_AND_BELOW = 50;
    private static final int BESIDE = 12;
    // Reflection, because the game's own setters refuse anything above its limit.
    private static final Field VALUE = field("value");
    private static final Field CODEC = field("codec");

    /** At the start too, because the version before a live update may have changed them. */
    private boolean applied = true;

    private static Field field(String name) {
        try {
            Field field = OptionInstance.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    void tick(Minecraft mc) {
        boolean on = Eclipse.CONFIG.on(KEY, false);
        if (!on && !applied) return;
        double scale = Math.max(0.1, mc.options.chatScale().get());
        double high = (mc.getWindow().getGuiScaledHeight() - ABOVE_AND_BELOW) / scale;
        boolean changed = apply(mc.options.chatWidth(), on ? share(Settings.number(KEY + ".width", 320), 40, 320, mc.getWindow().getGuiScaledWidth() - BESIDE) : -1)
            | apply(mc.options.chatHeightFocused(), on ? share(Settings.number(KEY + ".open", 180), 20, 180, high) : -1)
            | apply(mc.options.chatHeightUnfocused(), on ? share(Settings.number(KEY + ".closed", 90), 20, 180, high) : -1);
        applied = on;
        if (changed) mc.gui.getChat().rescaleChat();
    }

    /** The game counts from 0 for its least pixels to 1 for its most, and rounds down. */
    static double share(double pixels, int least, int most, double room) {
        return (Math.max(least, Math.min(pixels, room)) - least + 0.5) / (most - least);
    }

    /** Below 0 for the one you set in the game, which also stays in its file. Whether anything changed. */
    private static boolean apply(OptionInstance<Double> option, double wanted) {
        double before = option.get();
        double own = option.codec().encodeStart(JsonOps.INSTANCE, before).result().map(saved -> saved.getAsDouble()).orElse(1.0);
        double now = wanted < 0 ? own : wanted;
        try {
            if (wanted < 0) CODEC.set(option, Codec.doubleRange(0, 1));
            else if (now != before) CODEC.set(option, Codec.DOUBLE.xmap(saved -> saved, shown -> own));
            if (now == before) return false;
            VALUE.set(option, now);
            return true;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
