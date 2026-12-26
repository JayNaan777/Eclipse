package dev.eclipse.mixin;

import dev.eclipse.Eclipse;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void eclipse$shake(CallbackInfo ci) {
        if (!Eclipse.ask(true, live -> live.shakes())) ci.cancel();
    }
}
