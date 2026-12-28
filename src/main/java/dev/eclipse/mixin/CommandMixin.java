package dev.eclipse.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.eclipse.Eclipse;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ClientPacketListener.class)
abstract class CommandMixin {
    @WrapMethod(method = "sendCommand")
    private void eclipse$command(String command, Operation<Void> send) {
        String changed = Eclipse.ask(command, live -> live.command(command));
        if (changed != null) send.call(changed);
    }
}
