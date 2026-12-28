package dev.eclipse.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class SwingMixin {
    @ModifyReturnValue(method = "getCurrentSwingDuration", at = @At("RETURN"))
    private int eclipse$ticks(int ticks) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self != Minecraft.getInstance().player) return ticks;
        return Eclipse.ask(ticks, live -> live.swingTicks(self.getItemInHand(self.swingingArm == null ? InteractionHand.MAIN_HAND : self.swingingArm), ticks));
    }
}
