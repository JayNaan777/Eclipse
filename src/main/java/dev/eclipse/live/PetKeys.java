package dev.eclipse.live;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Keys that open the pet menu and pick one pet. One press picks once. */
class PetKeys {
    private static final long PATIENCE = 4000;

    final Swaps keys;
    private final String command;
    private final Set<String> held = new HashSet<>();
    private String wanted = "";
    /** The pages it has gone on from, as the pets on them. */
    private final Set<List<String>> passed = new HashSet<>();
    private long until;

    PetKeys() {
        this("pet_keys", "pet");
    }

    PetKeys(String saved, String command) {
        keys = new Swaps(new PhraseList(saved), (key, pet) -> Keys.code(key) != -1);
        this.command = command;
    }

    void tick(Minecraft mc) {
        long now = System.nanoTime() / 1_000_000;
        for (var bind : keys.pairs().entrySet()) {
            if (!Keys.isDown(mc, Keys.code(bind.getKey()))) held.remove(bind.getKey());
            // Marked as held in menus too, so typing there never does anything afterwards.
            else if (held.add(bind.getKey()) && mc.screen == null && mc.player != null) {
                want(bind.getValue());
                mc.player.connection.sendCommand(command);
            }
        }
        if (wanted.isEmpty()) return;
        if (now > until || mc.player == null) wanted = "";
        else if (mc.screen instanceof AbstractContainerScreen<?> screen && isMenu(screen.getTitle().getString())) pick(mc, screen);
    }

    final void want(String what) {
        wanted = what;
        passed.clear();
        until = System.nanoTime() / 1_000_000 + PATIENCE;
    }

    /** Picks it from the menu that is open, or from its first page when that one is further back. */
    void want(Minecraft mc, AbstractContainerMenu menu, String what, boolean back) {
        want(what);
        if (!back) return;
        // Or it would go on from here until the first page is there.
        passed.add(page(menu));
        mc.player.connection.sendCommand(command);
    }

    boolean isBusy() {
        return !wanted.isEmpty();
    }

    boolean isWanted(String what) {
        return wanted.equals(what);
    }

    void stop() {
        wanted = "";
    }

    private List<String> page(AbstractContainerMenu menu) {
        return menu.slots.stream().filter(slot -> !(slot.container instanceof Inventory) && slot.hasItem()).map(PetKeys::name).filter(this::isChoice).toList();
    }

    /** Clicks the pet, or goes on to the next page. */
    private void pick(Minecraft mc, AbstractContainerScreen<?> screen) {
        var menu = screen.getMenu();
        List<Slot> slots = menu.slots.stream().filter(slot -> !(slot.container instanceof Inventory) && slot.hasItem()).toList();
        List<String> page = page(menu);
        Slot found = slots.stream().filter(slot -> isWanted(slot, slots, wanted)).findFirst().orElse(null);
        if (found != null) {
            wanted = "";
            // Clicking the pet that is already out would put it away.
            if (!isOn(found.getItem())) mc.gameMode.handleContainerInput(menu.containerId, found.index, button(), ContainerInput.PICKUP, mc.player);
            return;
        }
        Slot next = slots.stream().filter(slot -> Text.clean(name(slot)).strip().matches("next(?: page)?")).findFirst().orElse(null);
        // The items can arrive a moment after the menu, and the old page stays for a moment after the click.
        if (page.isEmpty() || next == null || !passed.add(page)) return;
        until = System.nanoTime() / 1_000_000 + PATIENCE;
        mc.gameMode.handleContainerInput(menu.containerId, next.index, 0, ContainerInput.PICKUP, mc.player);
    }

    static String name(Slot slot) {
        return slot.getItem().getHoverName().getString();
    }

    /** The left mouse button. */
    int button() {
        return 0;
    }

    boolean isMenu(String title) {
        return isPetMenu(title);
    }

    /** Whether that is one of the things to pick from, and not a button of the menu. */
    boolean isChoice(String item) {
        return isPet(item, "");
    }

    boolean isWanted(Slot slot, List<Slot> all, String wanted) {
        return isPet(name(slot), wanted);
    }

    boolean isOn(ItemStack stack) {
        return Lore.of(stack).stream().anyMatch(PetKeys::isOut);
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
