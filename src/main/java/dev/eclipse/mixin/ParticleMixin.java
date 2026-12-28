package dev.eclipse.mixin;

import dev.eclipse.Eclipse;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
abstract class ParticleMixin {
    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void eclipse$particle(ParticleOptions particle, double x, double y, double z, double xd, double yd, double zd, CallbackInfoReturnable<Particle> result) {
        if (!Eclipse.ask(true, live -> live.allowParticle(particle))) result.setReturnValue(null);
    }
}
