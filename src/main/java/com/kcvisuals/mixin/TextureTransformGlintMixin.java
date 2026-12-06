package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.EnchantGlint;
import net.minecraft.client.renderer.state.OptionsRenderState;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Enchant Glint speed: the glint scroll is {@code time * glintSpeed option * 8}; the module's speed multiplies that
 * option value (1.0 = unchanged, 0 = frozen). Visual only; the accessibility option itself is never written.
 */
@Mixin(TextureTransform.class)
public abstract class TextureTransformGlintMixin {
    @Redirect(method = "setupGlintTexturing",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/OptionsRenderState;glintSpeed:D"))
    private static double kcvisuals$glintSpeed(OptionsRenderState options) {
        double v = options.glintSpeed;
        return EnchantGlint.active() ? v * EnchantGlint.instance().speed.get() : v;
    }
}
