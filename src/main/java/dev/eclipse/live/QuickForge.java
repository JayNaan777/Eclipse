package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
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
import net.minecraft.world.item.Items;

/** Beside the forge and its "Select Process" menu, buttons for what you forged last. You still confirm it yourself. */
final class QuickForge {
    private static final String FORGE = "The Forge";
    private static final String START = "Select Process";
    private static final Set<String> BUTTONS = Set.of("Go Back", "Close", "Next", "Previous", "Next Page", "Previous Page", "");
    private static final int MOST = 12;
    private static final int WIDTH = 100;
    private static final long WAIT = 3000;

    /** "Refining > Mithril Plate", the newest last. */
    private final PhraseList recent = new PhraseList("quick_forge.recent");
    private Event<?> attached;
    private String title = "";
    /** Whether the open menu came from "Select Process", so its items can be forged. */
    private boolean items;
    private String[] wanted;
    /** Whether the pick came from the forge itself, so its category is still to be opened. */
    private boolean category;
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
        if (wanted != null && now > until) wanted = null;
        if (title.equals(START) && wanted == null) until = now + WAIT;
        if (wanted != null && category && title.equals(START) && press(mc, screen, named(wanted[0]))) {
            category = false;
            until = now + WAIT;
        }
        // The items come a moment after the menu.
        if (wanted != null && items && title.equals(wanted[0]) && press(mc, screen, named(wanted[1]))) wanted = null;
        boolean forge = title.equals(FORGE);
        if (!forge && !title.equals(START) || !Eclipse.CONFIG.on("quick_forge", true)) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenEvents.afterBackground(screen);
        if (event == attached) return;
        attached = event;
        int x = Math.max(2, (int) ServerText.read(AbstractContainerScreen.class, "leftPos", screen) - WIDTH - 6);
        int y = (int) ServerText.read(AbstractContainerScreen.class, "topPos", screen);
        for (String line : recent.phrases().reversed().stream().limit((long) Settings.number("quick_forge.count", 6)).toList()) {
            String[] pick = line.split(" > ", 2);
            if (pick.length < 2) continue;
            Button again = Button.builder(Component.literal(mc.font.plainSubstrByWidth(pick[1], WIDTH - 24)), pressed -> {
                // A slot of the forge that is free shows a furnace.
                if (!press(mc, screen, forge ? slot -> slot.getItem().is(Items.FURNACE) : named(pick[0]))) return;
                wanted = pick;
                category = forge;
                until = System.nanoTime() / 1_000_000 + WAIT;
            }).bounds(x, y, WIDTH - 16, 16).build();
            Screens.getWidgets(screen).add(again);
            Screens.getWidgets(screen).add(Button.builder(Component.literal("×"), pressed -> {
                recent.remove(line);
                again.visible = false;
                pressed.visible = false;
            }).bounds(x + WIDTH - 15, y, 15, 16).build());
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

    private static Predicate<Slot> named(String name) {
        return slot -> name(slot).equals(name);
    }

    private static boolean press(Minecraft mc, AbstractContainerScreen<?> screen, Predicate<Slot> wanted) {
        for (Slot slot : screen.getMenu().slots) {
            if (slot.container instanceof Inventory || !wanted.test(slot)) continue;
            mc.gameMode.handleContainerInput(screen.getMenu().containerId, slot.index, 0, ContainerInput.PICKUP, mc.player);
            return true;
        }
        return false;
    }
}
