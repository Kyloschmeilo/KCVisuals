package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.EnchantGlint;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Enchant Glint strength: the glint alpha uniform comes from the accessibility option and is handed to
 * {@code GlobalSettings.set} once per frame; the module's strength multiplies it (1.0 = unchanged, 0 = invisible).
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererGlintMixin {
    @ModifyArg(method = "render(Lnet/minecraft/client/render/RenderTickCounter;Z)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gl/GlobalSettings;set(IIDJLnet/minecraft/client/render/RenderTickCounter;ILnet/minecraft/client/render/Camera;Z)V"),
            index = 2)
    private double kcvisuals$glintStrength(double glintStrength) {
        return EnchantGlint.active() ? glintStrength * EnchantGlint.instance().strength.get() : glintStrength;
    }
}
