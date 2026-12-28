package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.BitSet;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.components.toasts.TutorialToast;

/** Takes away the pop-ups about recipes, advancements and the tutorial. Those of mods and errors stay. */
final class PopUps {
    private PopUps() {}

    /** Every frame, so none of them starts to slide in. */
    static void hide(Minecraft mc) {
        if (!Eclipse.CONFIG.on("hide_popups", false)) return;
        ToastManager toasts = mc.getToastManager();
        ((Deque<?>) ServerText.read(ToastManager.class, "queued", toasts)).removeIf(PopUps::unwanted);
        BitSet taken = (BitSet) ServerText.read(ToastManager.class, "occupiedSlots", toasts);
        for (Iterator<?> shown = ((List<?>) ServerText.read(ToastManager.class, "visibleToasts", toasts)).iterator(); shown.hasNext();) {
            Object each = shown.next();
            if (!unwanted(ServerText.read(each.getClass(), "toast", each))) continue;
            int first = (int) ServerText.read(each.getClass(), "firstSlotIndex", each);
            taken.clear(first, first + (int) ServerText.read(each.getClass(), "occupiedSlotCount", each));
            shown.remove();
        }
    }

    private static boolean unwanted(Object toast) {
        return toast instanceof Toast && (toast instanceof RecipeToast || toast instanceof AdvancementToast || toast instanceof TutorialToast);
    }
}
