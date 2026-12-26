package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;

/** Turns codes such as :heart: into symbols while you type in the chat box. */
final class Emojis {
    private static final Pattern CODE = Pattern.compile(":(\\w+):");
    /** Only symbols Minecraft's own font can draw, so everyone sees them. */
    private static final Map<String, String> SYMBOLS = Map.ofEntries(
        Map.entry("heart", "❤"), Map.entry("star", "★"), Map.entry("star2", "☆"), Map.entry("skull", "☠"), Map.entry("smile", "☺"), Map.entry("sad", "☹"),
        Map.entry("yes", "✔"), Map.entry("no", "✖"), Map.entry("sun", "☀"), Map.entry("cloud", "☁"), Map.entry("umbrella", "☂"), Map.entry("snowman", "☃"),
        Map.entry("comet", "☄"), Map.entry("snow", "❄"), Map.entry("flower", "✿"), Map.entry("music", "♫"), Map.entry("note", "♪"), Map.entry("sword", "⚔"),
        Map.entry("zap", "⚡"), Map.entry("warn", "⚠"), Map.entry("flag", "⚑"), Map.entry("peace", "☮"), Map.entry("yinyang", "☯"), Map.entry("pick", "⛏"),
        Map.entry("mail", "✉"), Map.entry("pencil", "✎"), Map.entry("scissors", "✂"), Map.entry("right", "→"), Map.entry("left", "←"), Map.entry("up", "↑"),
        Map.entry("down", "↓"), Map.entry("infinity", "∞"), Map.entry("crown", "♔"), Map.entry("diamond", "♦"), Map.entry("club", "♣"), Map.entry("spade", "♠"));

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof ChatScreen screen) || !Eclipse.CONFIG.on("emojis", true)) return;
        EditBox box = Calculator.chatBox(screen);
        if (box == null) return;
        String text = box.getValue();
        String better = replace(text);
        if (better.equals(text)) return;
        int fromEnd = text.length() - box.getCursorPosition();
        box.setValue(better);
        box.moveCursorTo(Math.max(0, better.length() - fromEnd), false);
    }

    static String replace(String text) {
        return CODE.matcher(text).replaceAll(found -> SYMBOLS.getOrDefault(found.group(1).toLowerCase(java.util.Locale.ROOT), found.group()));
    }

    static String all() {
        return String.join(" ", SYMBOLS.keySet().stream().sorted().toList());
    }
}
