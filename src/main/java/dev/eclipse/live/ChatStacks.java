package dev.eclipse.live;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;

/** Merges a message that repeats soon after into one line with a counter. */
final class ChatStacks {
    private record Stack(GuiMessage shown, int count) {}

    // Reflection, because mixin accessors could not be updated live.
    private static final Method DISPLAY;
    private static final Field LINES;
    private static final Field SCROLL;

    static {
        try {
            DISPLAY = ChatComponent.class.getDeclaredMethod("addMessageToDisplayQueue", GuiMessage.class);
            LINES = ChatComponent.class.getDeclaredField("trimmedMessages");
            SCROLL = ChatComponent.class.getDeclaredField("chatScrollbarPos");
            DISPLAY.setAccessible(true);
            LINES.setAccessible(true);
            SCROLL.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private final Map<String, Stack> stacks = new HashMap<>();
    /** What the last merge took out, and what it put in. */
    private final Set<GuiMessage> gone = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<GuiMessage> made = Collections.newSetFromMap(new IdentityHashMap<>());

    @SuppressWarnings("unchecked")
    void stack(ChatComponent chat, List<GuiMessage> fresh) {
        List<GuiMessage> history = ChatTabs.history(chat);
        if (!merge(history, fresh, Settings.number("chat_stacking.seconds", 60) * 20)) return;
        try {
            // Only the newest lines are made again. All of them would take long, and some mods keep thousands.
            made.addAll(fresh);
            List<GuiMessage> newest = history.stream().takeWhile(made::contains).toList();
            gone.addAll(fresh);
            ((List<GuiMessage.Line>) LINES.get(chat)).removeIf(line -> gone.contains(line.parent()));
            // Making the lines would otherwise throw someone reading older messages to the top.
            int scroll = SCROLL.getInt(chat);
            for (GuiMessage message : newest.reversed()) if (ChatTabs.shows(chat, message)) DISPLAY.invoke(chat, message);
            SCROLL.setInt(chat, scroll);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Edits the history (newest first) and tells whether anything was merged. Fresh messages come oldest first, the window is in ticks. */
    boolean merge(List<GuiMessage> history, List<GuiMessage> fresh, float window) {
        boolean merged = false;
        gone.clear();
        made.clear();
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
                gone.add(before.shown);
                made.add(shown);
                merged = true;
            }
            stacks.put(text, new Stack(shown, count));
        }
        return merged;
    }

    /** The same message under another object. */
    void replace(GuiMessage old, GuiMessage now) {
        stacks.replaceAll((text, stack) -> stack.shown == old ? new Stack(now, stack.count) : stack);
    }

    private static int indexOf(List<GuiMessage> history, GuiMessage message) {
        for (int i = 0; i < history.size(); i++) if (history.get(i) == message) return i;
        return -1;
    }
}
