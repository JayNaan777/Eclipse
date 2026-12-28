package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwingAnimationType;

/** How your hand swings, for everything and for single items with their own settings. Only you see it: clicks and damage stay the same. */
final class Swings {
    static final String ALL = "animation";
    private static final String ITEMS = "animation.items";

    /** Parts of names. */
    final PhraseList items;

    Swings() {
        List<String> names = new ArrayList<>();
        for (String saved : Eclipse.CONFIG.get(ITEMS, "").lines().toList()) {
            String[] old = old(saved);
            names.add(old == null ? saved : old[0]);
            if (old == null) continue;
            Eclipse.CONFIG.set(key(old[0]) + ".speed", old[1]);
            Eclipse.CONFIG.set(key(old[0]) + ".style", old[2]);
        }
        if (!names.isEmpty()) Eclipse.CONFIG.set(ITEMS, String.join("\n", names));
        items = new PhraseList(ITEMS);
    }

    /** The name, speed and style of an entry from when they were saved as "hyperion > 50% Spin", or null. */
    static String[] old(String saved) {
        String[] pair = Swaps.parse(saved);
        String[] how = pair == null ? new String[0] : pair[1].split("% ");
        return how.length == 2 ? new String[] {pair[0], how[0], how[1]} : null;
    }

    /** What the settings of an item start with. */
    static String key(String item) {
        return "animation.item." + item;
    }

    /** What the settings for this one start with, or null when it swings as always. */
    private String of(ItemStack stack) {
        if (!items.phrases().isEmpty()) {
            String fits = Looks.fits(stack.getHoverName().getString(), items.phrases().stream().filter(item -> Eclipse.CONFIG.on(key(item), true)).toList());
            if (fits != null) return key(fits);
        }
        return Eclipse.CONFIG.on(ALL, false) ? ALL : null;
    }

    int ticks(ItemStack stack, int normal) {
        String key = of(stack);
        return key == null ? normal : ticks(normal, Settings.number(key + ".speed", 100));
    }

    static int ticks(int normal, float speed) {
        return Math.max(1, Math.round(normal * 100 / Math.max(1, speed)));
    }

    /** Moves the hand, and tells how the game swings it on top of that. */
    SwingAnimationType swing(ItemStack stack, PoseStack pose, boolean left, float progress, SwingAnimationType normal) {
        String key = of(stack);
        if (key == null) return normal;
        int side = left ? -1 : 1;
        // Out fast and back slowly, as the game does it.
        float out = Mth.sin(Mth.sqrt(progress) * Mth.PI);
        float cm = out / 100;
        pose.translate(side * cm * Settings.number(key + ".x", 0), cm * Settings.number(key + ".y", 0), -cm * Settings.number(key + ".z", 0));
        String style = Eclipse.CONFIG.get(key + ".style", "Normal");
        // Around where the viewmodel puts it, not around where it would be without.
        View.move(pose, left, 1);
        pose.mulPose(Axis.XP.rotationDegrees(out * Settings.number(key + ".tilt", 0) - (style.equals("Spin") ? 360 * progress : 0)));
        pose.mulPose(Axis.YP.rotationDegrees(side * out * Settings.number(key + ".turn", 0)));
        pose.mulPose(Axis.ZP.rotationDegrees(side * out * Settings.number(key + ".roll", 0)));
        View.move(pose, left, -1);
        if (style.equals("Push")) pose.translate(0, 0, -out / 2);
        return switch (style) {
            case "Stab" -> SwingAnimationType.STAB;
            case "Spin", "Push", "None" -> SwingAnimationType.NONE;
            default -> normal;
        };
    }
}
