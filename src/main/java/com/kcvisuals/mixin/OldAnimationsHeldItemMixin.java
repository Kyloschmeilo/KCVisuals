package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.OldAnimations;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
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

/** Old Animations, first-person drawing part (the equip-progress part lives in {@link OldAnimationsEquipMixin}). */
@Mixin(value = FirstPersonHandsAndItemsRenderer.class, priority = 900)
public abstract class OldAnimationsHeldItemMixin {
    private static final String ARM = "submitArmWithItem";

    /** Block-hit: while a shield is raised with a sword in the main hand, the shield is not drawn in first person. */
    @Inject(method = ARM, at = @At("HEAD"), cancellable = true)
    private void kcvisuals$hideShield(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state,
            float partialTicks, float xRot, InteractionHand hand, float attack, ItemStack item, float inverseArmHeight,
            PoseStack matrices, SubmitNodeCollector queue, int light, CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (hand == InteractionHand.OFF_HAND && player != null && OldAnimations.active()
                && OldAnimations.instance().blockPoseActive(player)) {
            ci.cancel();
        }
    }

    /** Old pose / block pose, applied at the generic (non-crossbow) item submit, i.e. ordinal 1. */
    @Inject(method = ARM, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V",
            ordinal = 1))
    private void kcvisuals$oldPose(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state,
            float partialTicks, float xRot, InteractionHand hand, float attack, ItemStack item, float inverseArmHeight,
            PoseStack matrices, SubmitNodeCollector queue, int light, CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && OldAnimations.active()) {
            HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
            OldAnimations.instance().applyPose(player, hand, item, arm == HumanoidArm.RIGHT ? 1 : -1, matrices);
        }
    }
}
