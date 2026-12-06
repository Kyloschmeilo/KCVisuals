package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.CustomHand;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Custom Hand: view-space offset right after vanilla pushes the per-hand matrix, and rotation/scale right before the
 * item model is submitted (both submit call sites: crossbow and every other item), so the item shrinks around itself.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class HeldItemRendererMixin {
    private static final String ARM = "submitArmWithItem";
    private static final String SUBMIT = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V";

    private static HumanoidArm kcvisuals$arm(PlayerRenderState playerState, InteractionHand hand) {
        HumanoidArm main = playerState.avatarRenderState != null ? playerState.avatarRenderState.mainArm : HumanoidArm.RIGHT;
        return hand == InteractionHand.MAIN_HAND ? main : main.getOpposite();
    }

    @Inject(method = ARM, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void kcvisuals$offset(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, float partialTicks,
            float xRot, InteractionHand hand, float attack, ItemStack item, float inverseArmHeight, PoseStack matrices,
            SubmitNodeCollector queue, int light, CallbackInfo ci) {
        if (CustomHand.active()) {
            CustomHand.instance().applyOffset(matrices, hand == InteractionHand.MAIN_HAND, kcvisuals$arm(playerState, hand));
        }
    }

    @Inject(method = ARM, at = @At(value = "INVOKE", target = SUBMIT))
    private void kcvisuals$itemTransform(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state,
            float partialTicks, float xRot, InteractionHand hand, float attack, ItemStack item, float inverseArmHeight,
            PoseStack matrices, SubmitNodeCollector queue, int light, CallbackInfo ci) {
        if (CustomHand.active()) {
            CustomHand.instance().applyItemTransform(matrices, kcvisuals$arm(playerState, hand));
        }
    }
}
