package dev.eclipse.live;

import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** A right-click with armor in your hand puts it on only while you sneak. */
final class ArmorSwap {
    private ArmorSwap() {}

    static void beforeKeys(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.screen != null || mc.player.isShiftKeyDown() || !Eclipse.CONFIG.on("armor_swap", false)) return;
        var worn = mc.player.getMainHandItem().get(DataComponents.EQUIPPABLE);
        if (worn == null || worn.slot().getType() != EquipmentSlot.Type.HUMANOID_ARMOR) return;
        // Someone to talk to or a chest gets the click, not the armor.
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY) return;
        if (mc.hitResult instanceof BlockHitResult block && mc.hitResult.getType() == HitResult.Type.BLOCK && mc.level.getBlockEntity(block.getBlockPos()) != null) return;
        if (EyeGuard.ignore(mc.options.keyUse)) mc.gui.setOverlayMessage(Component.literal("Sneak to swap armor"), false);
    }
}
