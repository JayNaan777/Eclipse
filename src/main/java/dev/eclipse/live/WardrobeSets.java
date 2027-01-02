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

/** Which slot of the wardrobe you wear, told by the armor you saw in each. The menu can close before it says what you put on. */
final class WardrobeSets {
    private static final String SAVED = "wardrobe_keys.sets";
    /** Names from head to feet, one per line. */
    private static final Map<Integer, String> SETS = read(Eclipse.CONFIG.get(SAVED, ""));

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
            // What you wear may be missing in the menu.
            String armor = WardrobeKeys.isWorn(PetKeys.name(button)) ? worn(mc) : Stream.of(36, 27, 18, 9).map(up -> button.index - up)
                .map(index -> slots.stream().filter(slot -> slot.index == index).map(slot -> Prices.name(slot.getItem())).filter(name -> !name.matches("slot \\d+.*")).findFirst().orElse("")).collect(Collectors.joining("|"));
            // An empty one says nothing about what you wear.
            changed |= armor.equals("|||") ? SETS.remove(number) != null : !armor.equals(SETS.put(number, armor));
        }
        if (!changed) return;
        Eclipse.CONFIG.set(SAVED, SETS.entrySet().stream().map(set -> set.getKey() + " > " + set.getValue()).collect(Collectors.joining("\n")));
        Settings.save();
    }

    private static String worn(Minecraft mc) {
        return Stream.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET).map(slot -> mc.player.getItemBySlot(slot)).map(piece -> piece.isEmpty() ? "" : Prices.name(piece)).collect(Collectors.joining("|"));
    }

    /** Its number, or empty. */
    static String number(Minecraft mc) {
        return number(SETS, worn(mc));
    }

    static String number(Map<Integer, String> sets, String worn) {
        return sets.entrySet().stream().filter(set -> set.getValue().equals(worn)).map(set -> set.getKey().toString()).findFirst().orElse("");
    }

    /** "3 necron helmet, necron chestplate" for those you have seen. */
    static List<String> all() {
        return SETS.entrySet().stream().map(set -> set.getKey() + " " + Stream.of(set.getValue().split("\\|")).filter(name -> !name.isEmpty()).collect(Collectors.joining(", "))).toList();
    }
}
