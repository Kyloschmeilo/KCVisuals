package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.EnchantGlint;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.render.TextureTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Enchant Glint speed: the glint scroll is {@code time * glintSpeed option * 8}; the module's speed multiplies that
 * option value (1.0 = unchanged, 0 = frozen). Visual only; the accessibility option itself is never written.
 */
@Mixin(TextureTransform.class)
public abstract class TextureTransformGlintMixin {
    @Redirect(method = "getGlintTransformation",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;"))
    private static Object kcvisuals$glintSpeed(SimpleOption<?> option) {
        Object v = option.getValue();
        if (EnchantGlint.active() && v instanceof Double d) {
            return d * EnchantGlint.instance().speed.get();
        }
        return v;
    }
}
