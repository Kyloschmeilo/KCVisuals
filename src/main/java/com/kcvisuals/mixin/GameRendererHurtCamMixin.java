package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.RenderTweaks;
import com.kcvisuals.render.ScreenMath;
import net.minecraft.client.renderer.state.OptionsRenderState;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Render Tweaks hurt-cam off: the damage tilt strength read inside tiltViewWhenHurt becomes 0 (same as the vanilla
 * option at 0 %). The death roll in the same method and the option value itself are untouched.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererHurtCamMixin {
    @Redirect(method = "bobHurt",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/OptionsRenderState;damageTiltStrength:D"))
    private double kcvisuals$tilt(OptionsRenderState options) {
        return ScreenMath.hurtTilt(options.damageTiltStrength, RenderTweaks.hurtCamOff());
    }
}
