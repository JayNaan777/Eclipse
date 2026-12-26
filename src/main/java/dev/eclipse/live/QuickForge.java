package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/** Beside the forge's "Select Process" menu, buttons for what you forged last. You still confirm it yourself. */
final class QuickForge {
    private static final String START = "Select Process";
    private static final Set<String> BUTTONS = Set.of("Go Back", "Close", "Next", "Previous", "Next Page", "Previous Page", "");
    private static final int MOST = 6;
    private static final int WIDTH = 100;
    private static final long WAIT = 3000;

    /** "Refining > Mithril Plate", the newest last. */
    private final PhraseList recent = new PhraseList("quick_forge.recent");
    private Event<?> attached;
    private String title = "";
    /** Whether the open menu came from "Select Process", so its items can be forged. */
    private boolean items;
    private String[] wanted;
    private long until;

    void tick(Minecraft mc, long now) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) {
            // The server closes one menu before it opens the next.
            if (now > until) {
                title = "";
                items = false;
            }
            return;
        }
        String shown = Text.plain(screen.getTitle().getString()).strip();
        if (!shown.equals(title)) {
            items = title.equals(START) && !shown.equals("Confirm Process");
            title = shown;
        }
        if (title.equals(START)) until = now + WAIT;
        if (wanted != null && now > until) wanted = null;
        // The items come a moment after the menu.
        if (wanted != null && items && title.equals(wanted[0]) && press(mc, screen, wanted[1])) wanted = null;
        if (!title.equals(START) || !Eclipse.CONFIG.on("quick_forge", true)) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenEvents.afterBackground(screen);
        if (event == attached) return;
        attached = event;
        int x = Math.max(2, (int) ServerText.read(AbstractContainerScreen.class, "leftPos", screen) - WIDTH - 6);
        int y = (int) ServerText.read(AbstractContainerScreen.class, "topPos", screen);
        for (String line : recent.phrases().reversed()) {
            String[] pick = line.split(" > ", 2);
            if (pick.length < 2) continue;
            Screens.getWidgets(screen).add(Button.builder(Component.literal(mc.font.plainSubstrByWidth(pick[1], WIDTH - 8)), pressed -> {
                if (press(mc, screen, pick[0])) wanted = pick;
            }).bounds(x, y, WIDTH, 16).build());
            y += 18;
        }
    }

    /** Remembers what you pick. */
    void clicked(Minecraft mc, int slot) {
        if (!items || !(mc.screen instanceof AbstractContainerScreen<?> screen) || slot < 0 || slot >= screen.getMenu().slots.size()) return;
        Slot at = screen.getMenu().getSlot(slot);
        String name = name(at);
        if (at.container instanceof Inventory || BUTTONS.contains(name)) return;
        remember(recent, title + " > " + name);
    }

    static void remember(PhraseList recent, String pick) {
        recent.remove(pick);
        recent.add(pick);
        List<String> all = recent.phrases();
        if (all.size() > MOST) recent.remove(all.getFirst());
    }

    private static String name(Slot slot) {
        return slot.hasItem() ? Text.plain(slot.getItem().getHoverName().getString()).strip() : "";
    }

    private static boolean press(Minecraft mc, AbstractContainerScreen<?> screen, String name) {
        for (Slot slot : screen.getMenu().slots) {
            if (slot.container instanceof Inventory || !name(slot).equals(name)) continue;
            mc.gameMode.handleContainerInput(screen.getMenu().containerId, slot.index, 0, ContainerInput.PICKUP, mc.player);
            return true;
        }
        return false;
    }
}
