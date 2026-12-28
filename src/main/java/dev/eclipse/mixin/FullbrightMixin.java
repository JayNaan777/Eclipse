package dev.eclipse.mixin;

import dev.eclipse.Eclipse;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
abstract class FullbrightMixin {
    @Inject(method = "extract", at = @At("TAIL"))
    private void eclipse$fullbright(LightmapRenderState state, float partialTick, CallbackInfo ci) {
        if (Eclipse.CONFIG.on("fullbright", false)) state.ambientColor = LightmapRenderStateExtractor.WHITE;
    }
}
