package dev.eclipse.mixin;

import dev.eclipse.Eclipse;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundEngine.class)
abstract class SoundMixin {
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void eclipse$sound(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> result) {
        if (sound != null && !Eclipse.ask(true, live -> live.allowSound(sound))) result.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
    }
}
