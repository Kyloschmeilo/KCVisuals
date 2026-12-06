package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.CustomHand;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Custom Hand: view-space offset right after vanilla pushes the per-hand matrix, and rotation/scale right before the
 * item model is drawn (both renderItem call sites: crossbow and every other item), so the item shrinks around itself.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class HeldItemRendererMixin {
    private static final String ARM = "submitArmWithItem";
    private static final String RENDER_ITEM = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V";

    private static HumanoidArm kcvisuals$arm(AbstractClientPlayer player, InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
    }

    @Inject(method = ARM, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void kcvisuals$offset(AbstractClientPlayer player, float tickProgress, float pitch, InteractionHand hand,
            float swingProgress, ItemStack item, float equipProgress, PoseStack matrices,
            SubmitNodeCollector queue, int light, CallbackInfo ci) {
        if (CustomHand.active()) {
            CustomHand.instance().applyOffset(matrices, hand == InteractionHand.MAIN_HAND, kcvisuals$arm(player, hand));
        }
    }

    @Inject(method = ARM, at = @At(value = "INVOKE", target = RENDER_ITEM))
    private void kcvisuals$itemTransform(AbstractClientPlayer player, float tickProgress, float pitch, InteractionHand hand,
            float swingProgress, ItemStack item, float equipProgress, PoseStack matrices,
            SubmitNodeCollector queue, int light, CallbackInfo ci) {
        if (CustomHand.active()) {
            CustomHand.instance().applyItemTransform(matrices, kcvisuals$arm(player, hand));
        }
    }
}
