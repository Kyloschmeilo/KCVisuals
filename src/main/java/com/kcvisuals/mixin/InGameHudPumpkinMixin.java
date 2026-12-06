package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.RenderTweaks;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Render Tweaks: skips only the carved pumpkin camera overlay; powder snow and other overlays stay. */
@Mixin(Hud.class)
public abstract class InGameHudPumpkinMixin {
    @Unique
    private static final Identifier KCVISUALS_PUMPKIN = Identifier.withDefaultNamespace("textures/misc/pumpkinblur.png");

    @Inject(method = "extractTextureOverlay", at = @At("HEAD"), cancellable = true)
    private void kcvisuals$pumpkin(GuiGraphicsExtractor context, Identifier texture, float opacity, CallbackInfo ci) {
        if (KCVISUALS_PUMPKIN.equals(texture) && RenderTweaks.hidePumpkin()) {
            ci.cancel();
        }
    }
}
