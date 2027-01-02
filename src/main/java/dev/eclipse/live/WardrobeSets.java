package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Which slot of the wardrobe you wear, told by the armor you saw in each. The menu can close before it says what you put on. */
final class WardrobeSets {
    private static final String SAVED = "wardrobe_keys.sets";
    /** Names from head to feet, one per line. */
    private static final Map<Integer, String> SETS = read(Eclipse.CONFIG.get(SAVED, ""));

    private static final StoragePages PIECES = new StoragePages("eclipse-wardrobe");

    private WardrobeSets() {}

    /** "3 > necron helmet|necron chestplate||" in each line. */
    static Map<Integer, String> read(String saved) {
        return saved.lines().map(line -> line.split(" > ", 2)).filter(parts -> parts.length == 2 && parts[0].matches("\\d{1,2}")).collect(Collectors.toMap(parts -> Integer.parseInt(parts[0]), parts -> parts[1], (one, other) -> other, TreeMap::new));
    }

    static void look(Minecraft mc, AbstractContainerMenu menu) {
        List<Slot> slots = menu.slots.stream().filter(slot -> !(slot.container instanceof Inventory) && slot.hasItem()).toList();
        boolean changed = false;
        for (Slot button : slots) {
            int number = WardrobeKeys.number(PetKeys.name(button));
            if (number == 0) continue;
            List<ItemStack> pieces = Stream.of(36, 27, 18, 9).map(up -> button.index - up)
                .map(index -> slots.stream().filter(slot -> slot.index == index).map(Slot::getItem).filter(piece -> !Prices.name(piece).matches("slot \\d+.*")).findFirst().orElse(ItemStack.EMPTY)).toList();
            // What you wear may be missing in the menu.
            if (WardrobeKeys.isWorn(PetKeys.name(button)) && pieces.stream().allMatch(ItemStack::isEmpty)) pieces = worn(mc);
            keep(mc, Integer.toString(number), pieces);
            String armor = names(pieces);
            // An empty one says nothing about what you wear.
            changed |= armor.equals("|||") ? SETS.remove(number) != null : !armor.equals(SETS.put(number, armor));
        }
        if (!changed) return;
        Eclipse.CONFIG.set(SAVED, SETS.entrySet().stream().map(set -> set.getKey() + " > " + set.getValue()).collect(Collectors.joining("\n")));
        Settings.save();
    }

    private static void keep(Minecraft mc, String number, List<ItemStack> pieces) {
        List<ItemStack> before = pieces(mc).get(number);
        if (pieces.stream().allMatch(ItemStack::isEmpty)) {
            if (before != null) PIECES.forget(Waypoints.world(mc), number);
        } else if (before == null || !ItemStack.listMatches(pieces, before)) PIECES.save(mc.level.registryAccess(), Waypoints.world(mc), number, pieces.stream().map(ItemStack::copy).toList());
    }

    /** From head to feet, by the number of the slot. */
    static Map<String, List<ItemStack>> pieces(Minecraft mc) {
        return mc.level == null ? Map.of() : PIECES.of(mc.level.registryAccess(), Waypoints.world(mc));
    }

    private static List<ItemStack> worn(Minecraft mc) {
        return Stream.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET).map(slot -> mc.player.getItemBySlot(slot)).toList();
    }

    private static String names(List<ItemStack> pieces) {
        return pieces.stream().map(piece -> piece.isEmpty() ? "" : Prices.name(piece)).collect(Collectors.joining("|"));
    }

    /** Its number, or empty. */
    static String number(Minecraft mc) {
        return number(SETS, names(worn(mc)));
    }

    static String number(Map<Integer, String> sets, String worn) {
        return sets.entrySet().stream().filter(set -> set.getValue().equals(worn)).map(set -> set.getKey().toString()).findFirst().orElse("");
    }

    /** "3 necron helmet, necron chestplate" for those you have seen. */
    static List<String> all() {
        return SETS.entrySet().stream().map(set -> set.getKey() + " " + Stream.of(set.getValue().split("\\|")).filter(name -> !name.isEmpty()).collect(Collectors.joining(", "))).toList();
    }
}
