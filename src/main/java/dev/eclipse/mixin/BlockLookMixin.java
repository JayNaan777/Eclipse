package dev.eclipse.mixin;

import dev.eclipse.Eclipse;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BlockStateModelSet.class)
abstract class BlockLookMixin {
    @ModifyVariable(method = "get", at = @At("HEAD"), argsOnly = true)
    private BlockState eclipse$look(BlockState state) {
        return Eclipse.ask(state, live -> live.look(state));
    }
}
