package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.BlockOutline;
import com.kcvisuals.render.outline.OutlineDrawer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the vanilla block target outline while Block Outline is on. The method runs twice per frame (opaque pass
 * with {@code false}, translucent pass with {@code true}); {@link OutlineDrawer} handles both. Only drawing is
 * replaced, the target itself (what is hit or broken) is untouched.
 */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererBlockOutlineMixin {
    @Inject(method = "renderTargetBlockOutline", at = @At("HEAD"), cancellable = true)
    private void kcvisuals$outline(VertexConsumerProvider.Immediate consumers, MatrixStack matrices, boolean translucent,
                                   WorldRenderState state, CallbackInfo ci) {
        if (BlockOutline.active()) {
            OutlineDrawer.render(consumers, matrices, translucent, state);
            ci.cancel();
        }
    }
}
