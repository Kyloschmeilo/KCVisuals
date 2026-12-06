package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.OldAnimations;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Old Animations, equip-progress part (26.x moved this state out of the renderer into the local player). */
@Mixin(value = FirstPersonHandsAndItems.class, priority = 900)
public abstract class OldAnimationsEquipMixin {
    @Shadow
    private net.minecraft.world.item.ItemStack mainHandItem;
    @Shadow
    private net.minecraft.world.item.ItemStack offHandItem;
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
    private void kcvisuals$holdEquipped(LocalPlayer player, CallbackInfo ci) {
        if (!OldAnimations.active() || !OldAnimations.instance().noReequip.get()) {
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
}
