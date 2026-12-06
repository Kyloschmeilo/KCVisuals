package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.OldAnimations;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemInHandRenderer.class, priority = 900)
public abstract class OldAnimationsHeldItemMixin {
    private static final String ARM = "submitArmWithItem";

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

    /**
     * No re-equip dip: vanilla lowers the item after an attack (cooldown) and on a hotbar switch, and keeps drawing
     * the old stack until the progress is below 0.1. Pin the displayed stacks to the real ones and the progress to
     * full every tick, so neither a dip nor a delayed item swap shows.
     */
    @Inject(method = "tick", at = @At("TAIL"))
    private void kcvisuals$holdEquipped(CallbackInfo ci) {
        if (!OldAnimations.active() || !OldAnimations.instance().noReequip.get()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        mainHandItem = player.getMainHandItem();
        offHandItem = player.getOffhandItem();
        mainHandHeight = 1f;
        oMainHandHeight = 1f;
        offHandHeight = 1f;
        oOffHandHeight = 1f;
    }

    @Inject(method = "itemUsed", at = @At("HEAD"), cancellable = true)
    private void kcvisuals$keepEquipped(InteractionHand hand, CallbackInfo ci) {
        if (OldAnimations.active() && OldAnimations.instance().noReequip.get()) {
            ci.cancel();
        }
    }

    /** Block-hit: while a shield is raised with a sword in the main hand, the shield is not drawn in first person. */
    @Inject(method = ARM, at = @At("HEAD"), cancellable = true)
    private void kcvisuals$hideShield(AbstractClientPlayer player, float tickProgress, float pitch, InteractionHand hand,
            float swingProgress, ItemStack item, float equipProgress, PoseStack matrices,
            SubmitNodeCollector queue, int light, CallbackInfo ci) {
        if (hand == InteractionHand.OFF_HAND && OldAnimations.active() && OldAnimations.instance().blockPoseActive(player)) {
            ci.cancel();
        }
    }

    /** Old pose / block pose, applied at the generic (non-crossbow) renderItem call, i.e. ordinal 1. */
    @Inject(method = ARM,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
                    ordinal = 1))
    private void kcvisuals$oldPose(AbstractClientPlayer player, float tickProgress, float pitch, InteractionHand hand,
            float swingProgress, ItemStack item, float equipProgress, PoseStack matrices,
            SubmitNodeCollector queue, int light, CallbackInfo ci) {
        if (OldAnimations.active()) {
            HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
            OldAnimations.instance().applyPose(player, hand, item, arm == HumanoidArm.RIGHT ? 1 : -1, matrices);
        }
    }
}
