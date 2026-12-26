package dev.eclipse.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.eclipse.Eclipse;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Camera.class)
abstract class CameraMixin {
    // The second call is the usual one, the first is for riding in a minecart.
    @ModifyArg(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 1), index = 0)
    private float eclipse$yaw(float yaw) {
        return Eclipse.ask(yaw, live -> live.yaw(yaw));
    }

    @ModifyArg(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 1), index = 1)
    private float eclipse$pitch(float pitch) {
        return Eclipse.ask(pitch, live -> live.pitch(pitch));
    }

    @WrapMethod(method = "getMaxZoom")
    private float eclipse$distance(float distance, Operation<Float> untilWall) {
        float wanted = Eclipse.ask(distance, live -> live.cameraDistance(distance));
        return Eclipse.ask(true, live -> live.cameraStopsAtWalls()) ? untilWall.call(wanted) : wanted;
    }

    @ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
    private float eclipse$fov(float fov) {
        return Eclipse.ask(fov, live -> live.fov(fov));
    }
}
