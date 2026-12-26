package dev.eclipse.mixin;

import dev.eclipse.Eclipse;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
abstract class DropMixin {
    @Inject(method = "drop(Z)Z", at = @At("HEAD"), cancellable = true)
    private void eclipse$drop(CallbackInfoReturnable<Boolean> result) {
        if (!Eclipse.ask(true, live -> live.allowDrop())) result.setReturnValue(false);
    }
}
