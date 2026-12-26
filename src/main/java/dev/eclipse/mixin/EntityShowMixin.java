package dev.eclipse.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.eclipse.Eclipse;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityShowMixin {
    @ModifyReturnValue(method = "shouldRender", at = @At("RETURN"))
    private boolean eclipse$shows(boolean visible, @Local(argsOnly = true) Entity entity) {
        return visible && Eclipse.ask(true, live -> live.shows(entity));
    }
}
