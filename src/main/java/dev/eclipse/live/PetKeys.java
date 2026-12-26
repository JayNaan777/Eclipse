package dev.eclipse.live;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/** Keys that open the pet menu and pick one pet. One press picks once. */
final class PetKeys {
    private static final long PATIENCE = 4000;

    final Swaps keys = new Swaps(new PhraseList("pet_keys"), (key, pet) -> Keys.code(key) != -1);
    private final Set<String> held = new HashSet<>();
    private String wanted = "";
    /** The pages it has gone on from, as the pets on them. */
    private final Set<List<String>> passed = new HashSet<>();
    private long until;

    void tick(Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        for (var bind : keys.pairs().entrySet()) {
            if (!InputConstants.isKeyDown(mc.getWindow(), Keys.code(bind.getKey()))) held.remove(bind.getKey());
            // Marked as held in menus too, so typing there never does anything afterwards.
            else if (held.add(bind.getKey()) && mc.screen == null && mc.player != null) {
                wanted = bind.getValue();
                passed.clear();
                until = now + PATIENCE;
                mc.player.connection.sendCommand("pet");
            }
        }
        if (wanted.isEmpty()) return;
        if (now > until || mc.player == null) wanted = "";
        else if (mc.screen instanceof AbstractContainerScreen<?> screen && isPetMenu(screen.getTitle().getString())) pick(mc, screen);
    }

    /** Clicks the pet, or goes on to the next page. */
    private void pick(Minecraft mc, AbstractContainerScreen<?> screen) {
        var menu = screen.getMenu();
        Slot next = null;
        List<String> page = new ArrayList<>();
        for (var slot : menu.slots) {
            if (slot.container instanceof Inventory || !slot.hasItem()) continue;
            String name = slot.getItem().getHoverName().getString();
            if (isPet(name, "")) page.add(name);
            if (Text.clean(name).strip().matches("next(?: page)?")) next = slot;
            if (!isPet(name, wanted)) continue;
            wanted = "";
            // Clicking the pet that is already out would put it away.
            var lore = slot.getItem().get(DataComponents.LORE);
            if (lore != null && lore.lines().stream().anyMatch(line -> isOut(line.getString()))) return;
            mc.gameMode.handleContainerInput(menu.containerId, slot.index, 0, ContainerInput.PICKUP, mc.player);
            return;
        }
        // The items can arrive a moment after the menu, and the old page stays for a moment after the click.
        if (page.isEmpty() || next == null || !passed.add(page)) return;
        until = System.nanoTime() / 1_000_000 + PATIENCE;
        mc.gameMode.handleContainerInput(menu.containerId, next.index, 0, ContainerInput.PICKUP, mc.player);
    }

    static boolean isOut(String lore) {
        return Text.clean(lore).matches(".*click to (?:deactivate|despawn).*");
    }

    static boolean isPetMenu(String title) {
        return Text.clean(title).matches("(?:\\(\\d+/\\d+\\) )?pets\\b.*");
    }

    /** Pets have a level in their name, other buttons do not. */
    static boolean isPet(String item, String wanted) {
        String name = Text.clean(item);
        return name.contains("[lvl ") && Text.hasWords(name, wanted);
    }
}
