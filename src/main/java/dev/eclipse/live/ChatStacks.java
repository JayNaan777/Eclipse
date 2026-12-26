package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;

/** Merges a message that repeats soon after into one line with a counter. */
final class ChatStacks {
    private record Stack(GuiMessage shown, int count) {}

    // Reflection, because mixin accessors could not be updated live.
    private static final Method REFRESH;
    private static final Field SCROLL;

    static {
        try {
            REFRESH = ChatComponent.class.getDeclaredMethod("refreshTrimmedMessages");
            SCROLL = ChatComponent.class.getDeclaredField("chatScrollbarPos");
            REFRESH.setAccessible(true);
            SCROLL.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private final Map<String, Stack> stacks = new HashMap<>();

    void stack(ChatComponent chat, List<GuiMessage> fresh) {
        if (!merge(ChatTabs.history(chat), fresh, Eclipse.CONFIG.number("chat_stacking.seconds", 60) * 20)) return;
        try {
            // Rebuilding the lines would otherwise throw someone reading older messages to the top.
            int scroll = SCROLL.getInt(chat);
            REFRESH.invoke(chat);
            SCROLL.setInt(chat, scroll);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Edits the history (newest first) and tells whether anything was merged. Fresh messages come oldest first, the window is in ticks. */
    boolean merge(List<GuiMessage> history, List<GuiMessage> fresh, float window) {
        boolean merged = false;
        for (GuiMessage message : fresh) {
            stacks.values().removeIf(stack -> message.addedTime() - stack.shown.addedTime() > window);
            String text = message.content().getString();
            // Blank lines and dividers repeat on purpose.
            if (!text.codePoints().anyMatch(Character::isLetterOrDigit)) continue;
            Stack before = stacks.get(text);
            int count = 1;
            GuiMessage shown = message;
            int old = before == null ? -1 : indexOf(history, before.shown);
            int at = indexOf(history, message);
            if (old >= 0 && at >= 0) {
                count = before.count + 1;
                Component counted = Component.empty().append(message.content()).append(Component.literal(" x" + count).withColor(0xFFC46B));
                shown = new GuiMessage(message.addedTime(), counted, message.signature(), message.source(), message.tag());
                history.set(at, shown);
                history.remove(old);
                merged = true;
            }
            stacks.put(text, new Stack(shown, count));
        }
        return merged;
    }

    private static int indexOf(List<GuiMessage> history, GuiMessage message) {
        for (int i = 0; i < history.size(); i++) if (history.get(i) == message) return i;
        return -1;
    }
}
