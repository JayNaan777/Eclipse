package dev.eclipse.live;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import net.minecraft.world.item.component.ItemLore;

/** Collects how the server words things, so patterns that do not fit can be corrected. */
final class ServerText {
    private static final int LINES = 30;

    /** Titles of the last chests, because none is open while the menu is. */
    private final List<String> titles = new ArrayList<>();

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) return;
        String title = screen.getTitle().getString();
        if (titles.contains(title)) return;
        titles.add(title);
        if (titles.size() > LINES) titles.removeFirst();
    }

    String collect(Minecraft mc) {
        Map<String, List<String>> parts = new LinkedHashMap<>();
        parts.put("Sidebar", ServerInfo.sidebar(mc));
        List<String> tab = new ArrayList<>();
        if (mc.getConnection() != null) mc.getConnection().getListedOnlinePlayers().stream().map(player -> player.getTabListDisplayName())
            .filter(Objects::nonNull).map(Component::getString).forEach(tab::add);
        for (String part : new String[] {"header", "footer"}) {
            if (read(PlayerTabOverlay.class, part, mc.gui.getTabList()) instanceof Component text) tab.add(part + ": " + text.getString());
        }
        parts.put("Tab list", tab);
        parts.put("Boss bars", ((Map<?, ?>) read(BossHealthOverlay.class, "events", mc.gui.getBossOverlay())).values().stream()
            .map(bar -> ((BossEvent) bar).getName().getString()).toList());
        List<String> item = new ArrayList<>();
        if (mc.player != null && !mc.player.getMainHandItem().isEmpty()) {
            var held = mc.player.getMainHandItem();
            item.add(held.getHoverName().getString());
            held.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().forEach(line -> item.add(line.getString()));
        }
        parts.put("Held item", item);
        parts.put("Chest titles", titles);
        parts.put("Chat", ChatTabs.history(mc.gui.getChat()).stream().map(message -> message.content().getString()).filter(ServerText::fromServer).limit(LINES).toList());
        return write(parts);
    }

    // shortcut: knows the usual ways to write player chat, compare with the player list if a server has another
    /** Leaves out what players wrote: that is private, and not needed here. */
    static boolean fromServer(String line) {
        // "Alex » hi" is a player, "» Alex placed a Summoning Eye!" is DragSim itself.
        return !line.contains(": ") && line.strip().indexOf('»') <= 0 && !line.strip().startsWith("<");
    }

    static String write(Map<String, List<String>> parts) {
        StringBuilder text = new StringBuilder();
        parts.forEach((name, lines) -> {
            text.append("== ").append(name).append(" ==\n");
            for (String line : lines) if (!line.isBlank()) text.append(line).append('\n');
        });
        return text.toString();
    }

    // Reflection, because a mixin accessor could not be updated live.
    static Object read(Class<?> type, String name, Object from) {
        try {
            Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(from);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
