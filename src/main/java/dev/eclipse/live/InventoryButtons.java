package dev.eclipse.live;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

/** Your own commands as buttons above and below the inventory. */
final class InventoryButtons {
    private static final int HEIGHT = 16;
    private static final int GAP = 3;
    /** Half as high as the inventory, which is in the middle of the screen. */
    private static final int HALF = 83;

    final Swaps commands = new Swaps(new PhraseList("inventory_buttons"), (name, command) -> command.matches("/\\S.*"));
    private Event<?> attached;

    void tick(Minecraft mc) {
        if (!(mc.screen instanceof InventoryScreen screen) || commands.pairs().isEmpty()) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenEvents.afterBackground(screen);
        if (event == attached) return;
        attached = event;
        List<String> names = List.copyOf(commands.pairs().keySet());
        List<Integer> widths = names.stream().map(name -> mc.font.width(name) + 10).toList();
        int button = 0;
        List<Integer> rows = rows(widths, screen.width - 2 * GAP);
        // shortcut: two rows, more would leave a small screen
        for (int row = 0; row < Math.min(2, rows.size()); row++) {
            int y = row == 0 ? screen.height / 2 - HALF - GAP - HEIGHT : screen.height / 2 + HALF + GAP;
            int all = widths.subList(button, button + rows.get(row)).stream().mapToInt(width -> width + GAP).sum() - GAP;
            int x = (screen.width - all) / 2;
            for (int i = 0; i < rows.get(row); i++, button++) {
                String name = names.get(button);
                Screens.getWidgets(screen).add(Button.builder(Component.literal(Character.toUpperCase(name.charAt(0)) + name.substring(1)), pressed -> {
                    mc.player.closeContainer();
                    mc.player.connection.sendCommand(commands.pairs().getOrDefault(name, "/").substring(1));
                }).bounds(x, y, widths.get(button), HEIGHT).build());
                x += widths.get(button) + GAP;
            }
        }
    }

    /** How many fit in each row. */
    static List<Integer> rows(List<Integer> widths, int space) {
        List<Integer> rows = new ArrayList<>();
        int used = space + 1;
        for (int width : widths) {
            if (used + width > space) {
                rows.add(0);
                used = 0;
            }
            rows.set(rows.size() - 1, rows.getLast() + 1);
            used += width + GAP;
        }
        return rows;
    }
}
