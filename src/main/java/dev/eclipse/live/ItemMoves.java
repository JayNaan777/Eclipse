package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

/** Where single items are in your hand. Your hands stay, and only you see it. */
final class ItemMoves {
    static final String KEY = "item_moves";
    /** The names the server has for them, or what they are called without one. */
    static final PhraseList ITEMS = new PhraseList(KEY);

    private ItemMoves() {}

    /** What the settings of an item start with. */
    static String key(String item) {
        return KEY + "." + item;
    }

    /** What the settings for this one start with, or null when it stays where it is. */
    static String of(ItemStack stack) {
        if (ITEMS.phrases().isEmpty()) return null;
        String item = KillCounter.name(stack);
        return ITEMS.phrases().contains(item) && Eclipse.CONFIG.on(key(item), true) ? key(item) : null;
    }

    /** Gives an item its own place, and tells which entry it is. Empty when it has no name. */
    static String add(ItemStack stack, Weapons.Arm weapon) {
        String item = KillCounter.name(stack);
        if (item.isEmpty() || ITEMS.phrases().contains(item)) return item;
        ITEMS.add(item);
        // Once every weapon had a place, and not every item. It starts from there.
        if (weapon != null && Weapons.MOVED.stream().allMatch(way -> Eclipse.CONFIG.get(key(item) + way, "").isEmpty())) for (String way : Weapons.MOVED) {
            String old = Eclipse.CONFIG.get(Weapons.AT + weapon.weapon().name() + way, "");
            if (!old.isEmpty()) Eclipse.CONFIG.set(key(item) + way, old);
        }
        Settings.save();
        return item;
    }

    /** Everything but the weapons, which move themselves, also in the hands of Punchy. */
    // shortcut: Punchy draws other items by itself, so there they stay. Worth a look when somebody uses it with this
    static void move(Minecraft mc, Weapons weapons, PoseStack pose, boolean left) {
        ItemStack stack = Hands.drawn(mc, left);
        if (ITEMS.phrases().isEmpty() || stack.isEmpty() || Hands.isFist(stack) || weapons.of(stack) != null) return;
        float[] by = Weapons.by(of(stack));
        if (by != null) pose.mulPose(Weapons.moved(by, Hands.atRest(stack, left), pose.last().pose().getScale(new Vector3f()).x, new Vector3f(), left));
    }
}
