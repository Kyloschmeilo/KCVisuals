package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.EnchantGlint;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Enchant Glint strength: the glint alpha uniform comes from the accessibility option and is handed to
 * {@code GlobalSettings.set} once per frame; the module's strength multiplies it (1.0 = unchanged, 0 = invisible).
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererGlintMixin {
    @ModifyArg(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/GlobalSettingsUniform;update(IIDJLnet/minecraft/client/DeltaTracker;ILnet/minecraft/world/phys/Vec3;Z)V"),
            index = 2)
    private double kcvisuals$glintStrength(double glintStrength) {
        return EnchantGlint.active() ? glintStrength * EnchantGlint.instance().strength.get() : glintStrength;
    }
}
