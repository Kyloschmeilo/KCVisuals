package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.Crosshair;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Crosshair: swaps only the vanilla crosshair texture draw (ordinal 0 in renderCrosshair) for the custom one. That
 * call is reached only under vanilla's own conditions (HUD visible, first person, spectator rule, no 3D debug
 * crosshair); the attack indicator draws after it unchanged.
 */
@Mixin(Hud.class)
public abstract class InGameHudCrosshairMixin {
    @Redirect(method = "extractCrosshair",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
                    ordinal = 0))
    private void kcvisuals$crosshair(GuiGraphicsExtractor ctx, RenderPipeline pipeline, Identifier texture, int x, int y, int w, int h) {
        if (Crosshair.active()) {
            Crosshair.instance().draw(ctx);
        } else {
            ctx.blitSprite(pipeline, texture, x, y, w, h);
        }
    }
}
