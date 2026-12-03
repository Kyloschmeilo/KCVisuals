package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.OldAnimations;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Old Animations. Priority 900 (lower than Custom Hand's default 1000) so that at the shared renderItem call site
 * this handler runs first and Custom Hand's rotation/scale are applied after (on top of) the old pose; Custom
 * Hand's offset is applied at push() and is outermost either way.
 */
@Mixin(value = HeldItemRenderer.class, priority = 900)
public abstract class OldAnimationsHeldItemMixin {
    @Shadow
    private ItemStack mainHand;
    @Shadow
    private ItemStack offHand;
    @Shadow
    private float equipProgressMainHand;
    @Shadow
    private float lastEquipProgressMainHand;
    @Shadow
    private float equipProgressOffHand;
    @Shadow
    private float lastEquipProgressOffHand;

    /**
     * No re-equip dip: vanilla lowers the item after an attack (cooldown) and on a hotbar switch, and keeps drawing
     * the old stack until the progress is below 0.1. Pin the displayed stacks to the real ones and the progress to
     * full every tick, so neither a dip nor a delayed item swap shows.
     */
    @Inject(method = "updateHeldItems", at = @At("TAIL"))
    private void kcvisuals$holdEquipped(CallbackInfo ci) {
        if (!OldAnimations.active() || !OldAnimations.instance().noReequip.get()) {
            return;
        }
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return;
        }
        mainHand = player.getMainHandStack();
        offHand = player.getOffHandStack();
        equipProgressMainHand = 1f;
        lastEquipProgressMainHand = 1f;
        equipProgressOffHand = 1f;
        lastEquipProgressOffHand = 1f;
    }

    @Inject(method = "resetEquipProgress", at = @At("HEAD"), cancellable = true)
    private void kcvisuals$keepEquipped(Hand hand, CallbackInfo ci) {
        if (OldAnimations.active() && OldAnimations.instance().noReequip.get()) {
            ci.cancel();
        }
    }

    /** Block-hit: while a shield is raised with a sword in the main hand, the shield is not drawn in first person. */
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void kcvisuals$hideShield(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
            float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
            OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        if (hand == Hand.OFF_HAND && OldAnimations.active() && OldAnimations.instance().blockPoseActive(player)) {
            ci.cancel();
        }
    }

    /** Old pose / block pose, applied at the generic (non-crossbow) renderItem call, i.e. ordinal 1. */
    @Inject(method = "renderFirstPersonItem",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V",
                    ordinal = 1))
    private void kcvisuals$oldPose(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
            float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
            OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        if (OldAnimations.active()) {
            Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
            OldAnimations.instance().applyPose(player, hand, item, arm == Arm.RIGHT ? 1 : -1, matrices);
        }
    }
}
