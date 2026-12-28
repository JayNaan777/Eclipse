package dev.eclipse.mixin;

import dev.eclipse.Eclipse;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
abstract class SlotClickMixin {
    @Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
    private void eclipse$click(int container, int slot, int button, ContainerInput input, Player player, CallbackInfo ci) {
        if (!Eclipse.ask(true, live -> live.allowSlotClick(slot, button, input))) ci.cancel();
    }
}
