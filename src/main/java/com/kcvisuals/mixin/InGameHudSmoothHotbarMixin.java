package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.SmoothHotbar;
import com.kcvisuals.render.hotbar.HotbarSlide;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Smooth Hotbar: shifts only the x of the selection-frame texture draw (the second drawGuiTexture in renderHotbar,
 * ordinal 1; ordinal 0 is the bar itself). The real selected slot is never touched.
 */
@Mixin(InGameHud.class)
public abstract class InGameHudSmoothHotbarMixin {
    @Shadow
    protected abstract PlayerEntity getCameraPlayer();

    private final HotbarSlide kcvisuals$slide = new HotbarSlide();

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V",
                    ordinal = 1),
            index = 2)
    private int kcvisuals$slideX(int x) {
        if (!SmoothHotbar.active()) return x;
        PlayerEntity player = getCameraPlayer();
        if (player == null) return x;
        int sel = player.getInventory().getSelectedSlot();
        float pos = kcvisuals$slide.position(sel, Util.getMeasuringTimeMs(), SmoothHotbar.instance().speedMs.get());
        return x + Math.round((pos - sel) * 20f);
    }
}
