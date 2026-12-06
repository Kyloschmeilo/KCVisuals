package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.BlockOutline;
import com.kcvisuals.render.outline.OutlineDrawer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the vanilla block target outline while Block Outline is on. 26.x submits the outline once per frame
 * (whenever outlines are shown, also without a target, so the fade-out keeps running). Only drawing is replaced,
 * the target itself (what is hit or broken) is untouched.
 */
@Mixin(LevelRenderer.class)
public abstract class WorldRendererBlockOutlineMixin {
    @Inject(method = "submitBlockOutline", at = @At("HEAD"), cancellable = true)
    private void kcvisuals$outline(PoseStack matrices, SubmitNodeCollector collector, LevelRenderState state, CallbackInfo ci) {
        if (BlockOutline.active()) {
            OutlineDrawer.render(collector, matrices, state);
            ci.cancel();
        }
    }
}
