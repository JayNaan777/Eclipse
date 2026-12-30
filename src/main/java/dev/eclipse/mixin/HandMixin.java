package dev.eclipse.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.eclipse.Eclipse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwingAnimationType;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class HandMixin {
    @Shadow
    private ItemStack mainHandItem;
    @Shadow
    private ItemStack offHandItem;
    @Shadow
    private float mainHandHeight;
    @Shadow
    private float oMainHandHeight;
    @Shadow
    private float offHandHeight;
    @Shadow
    private float oOffHandHeight;

    @Unique
    private final Matrix4f eclipse$before = new Matrix4f();

    // Around the whole method, because some mods draw the hands themselves at its start.
    @WrapMethod(method = "renderHandsWithItems")
    private void eclipse$hands(float delta, PoseStack pose, SubmitNodeCollector nodes, LocalPlayer player, int light, Operation<Void> draw) {
        eclipse$before.set(pose.last().pose());
        pose.pushPose();
        Eclipse.run(live -> live.hands(pose));
        draw.call(delta, pose, nodes, player, light);
        pose.popPose();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void eclipse$equip(CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        // In a boat the hands are down for another reason.
        if (player.isHandsBusy() || Eclipse.ask(true, live -> live.reequips())) return;
        mainHandItem = player.getMainHandItem();
        offHandItem = player.getOffhandItem();
        mainHandHeight = oMainHandHeight = offHandHeight = oOffHandHeight = 1;
    }

    @ModifyExpressionValue(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/SwingAnimation;type()Lnet/minecraft/world/item/SwingAnimationType;"))
    private SwingAnimationType eclipse$swing(SwingAnimationType type, @Local(argsOnly = true) ItemStack stack, @Local(argsOnly = true) PoseStack pose, @Local HumanoidArm arm, @Local(argsOnly = true, ordinal = 2) float progress) {
        return Eclipse.ask(type, live -> live.swing(stack, pose, arm == HumanoidArm.LEFT, progress, type));
    }

    @Inject(method = "renderItem", at = @At("HEAD"))
    private void eclipse$move(CallbackInfo ci, @Local(argsOnly = true) ItemDisplayContext context, @Local(argsOnly = true) PoseStack pose) {
        if (context.firstPerson()) Eclipse.run(live -> live.hand(pose, context.leftHand()));
    }

    // As late as possible, so that what other mods do to the hand is in it.
    @Inject(method = "renderItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void eclipse$held(CallbackInfo ci, @Local(argsOnly = true) ItemStack stack, @Local(argsOnly = true) ItemDisplayContext context, @Local(argsOnly = true) PoseStack pose, @Local ItemStackRenderState item) {
        if (context.firstPerson()) Eclipse.run(live -> live.held(stack, context.leftHand(), item, eclipse$before, pose.last().pose()));
    }
}
