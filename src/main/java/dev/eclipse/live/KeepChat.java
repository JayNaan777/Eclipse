package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.GuiMessage;

/** What was said before you left is still there when you join again. */
final class KeepChat {
    private static final int MOST = 100;

    private List<GuiMessage> kept = List.of();
    private boolean inside;

    void tick(Minecraft mc) {
        boolean before = inside;
        inside = mc.level != null && mc.player != null;
        if (!inside) return;
        List<GuiMessage> history = ChatTabs.history(mc.gui.getChat());
        // Only after joining. In the middle of the game you cleared it yourself.
        if (!before && !kept.isEmpty() && Eclipse.CONFIG.on("keep_chat", false) && !history.contains(kept.getFirst())) {
            history.addAll(kept.subList(0, Math.clamp(MOST - history.size(), 0, kept.size())));
            mc.gui.getChat().rescaleChat();
        }
        if (history.isEmpty() ? !kept.isEmpty() : kept.isEmpty() || kept.getFirst() != history.getFirst()) kept = List.copyOf(history);
    }
}
