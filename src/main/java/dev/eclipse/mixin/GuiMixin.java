package dev.eclipse.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.eclipse.Eclipse;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Gui.class)
abstract class GuiMixin {
    @ModifyExpressionValue(method = "extractCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"))
    private boolean eclipse$crosshair(boolean firstPerson) {
        return Eclipse.ask(firstPerson, live -> live.crosshair(firstPerson));
    }
}
