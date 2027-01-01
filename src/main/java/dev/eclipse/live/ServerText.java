package dev.eclipse.live;

import dev.eclipse.DevMode;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.component.ItemLore;

/** Collects how the server words things, so patterns that do not fit can be corrected. */
final class ServerText {
    private static final int LINES = 30;
    private static final int MENUS = 8;

    /** Titles of the last chests, because none is open while the menu is. */
    private final List<String> titles = new ArrayList<>();
    /** What is in the last bazaar, recipe and /rng menus, by title. Recipes without descriptions, or it would be too much to read. */
    private final Map<String, List<String>> menus = new LinkedHashMap<>();
    private int ticks;

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) return;
        String title = screen.getTitle().getString();
        // Only these menus, because what is in your chests is private. The items come a moment after the menu.
        if (ticks++ % 10 == 0 && (Text.clean(title).matches(".*(?:order|bazaar|offer|recipe|how much|how many|rng).*") || Widget.RECIPES.isListed(title))) {
            List<String> items = new ArrayList<>();
            boolean orders = !Text.clean(title).contains("recipe");
            for (Slot slot : screen.getMenu().slots) {
                String name = slot.container instanceof Inventory || !slot.hasItem() ? "" : slot.getItem().getHoverName().getString();
                if (name.isBlank()) continue;
                items.add(slot.index + ": " + slot.getItem().getCount() + "x " + name);
                if (orders) slot.getItem().getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().forEach(line -> items.add("  " + line.getString()));
            }
            menus.remove(title);
            menus.put(title, items);
            if (menus.size() > MENUS) menus.remove(menus.keySet().iterator().next());
        }
        if (titles.contains(title)) return;
        titles.add(title);
        if (titles.size() > LINES) titles.removeFirst();
    }

    String collect(Minecraft mc) {
        Map<String, List<String>> parts = new LinkedHashMap<>();
        parts.put("Eclipse", List.of("Live updates: " + DevMode.status));
        parts.put("Slow parts", LiveMod.SLOW.entrySet().stream().map(part -> part.getKey() + ": " + part.getValue().times() + " times, " + part.getValue().most() + " ms at most").toList());
        parts.put("Stopped after errors", List.copyOf(LiveMod.stopped));
        parts.put("Sidebar", ServerInfo.sidebar(mc));
        parts.put("Mobs", MarkedMobs.report(mc));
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
        menus.forEach((title, items) -> parts.put("Menu " + title, items));
        parts.put("Profit log", Widget.TRACKERS.log());
        parts.put("Bazaar messages", ChatTabs.history(mc.gui.getChat()).stream().map(message -> message.content().getString()).filter(line -> Text.uncoloured(line).startsWith("[Bazaar]")).limit(LINES).toList());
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

    /** Looking one up takes far longer than reading it, and some are read for every particle. */
    private static final Map<Class<?>, Map<String, Field>> FIELDS = new ConcurrentHashMap<>();

    // Reflection, because a mixin accessor could not be updated live.
    static Object read(Class<?> type, String name, Object from) {
        try {
            return FIELDS.computeIfAbsent(type, found -> new ConcurrentHashMap<>()).computeIfAbsent(name, found -> field(type, name)).get(from);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void write(Class<?> type, String name, Object to, Object value) {
        try {
            field(type, name).set(to, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Field field(Class<?> type, String name) {
        try {
            Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
