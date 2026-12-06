package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.RenderTweaks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Render Tweaks: scales the totem pop item (GameRenderer.showFloatingItem → renderFloatingItem) around itself, right
 * after vanilla's own 0.8 scale; 0 % skips the item. The pop sound, particles and the totem itself are unchanged.
 */
@Mixin(ScreenEffectRenderer.class)
public abstract class TotemAnimationMixin {
    @Inject(method = "renderItemActivationAnimation", at = @At("HEAD"), cancellable = true)
    private void kcvisuals$hide(net.minecraft.client.renderer.state.level.PlayerRenderState playerState, PoseStack matrices, float tickProgress, SubmitNodeCollector queue, CallbackInfo ci) {
        if (RenderTweaks.totemScale() <= 0f) {
            ci.cancel();
        }
    }

    @Inject(method = "renderItemActivationAnimation",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V", ordinal = 0, shift = At.Shift.AFTER))
    private void kcvisuals$scale(net.minecraft.client.renderer.state.level.PlayerRenderState playerState, PoseStack matrices, float tickProgress, SubmitNodeCollector queue, CallbackInfo ci) {
        float s = RenderTweaks.totemScale();
        if (s != 1f) {
            matrices.scale(s, s, s);
        }
    }
}
