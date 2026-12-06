package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.AspectRatio;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Aspect Ratio, world part: stretches the extracted world projection horizontally. A horizontally stretched
 * projection only narrows the visible area, so the (unchanged) culling frustum stays correct.
 */
@Mixin(Camera.class)
public abstract class CameraProjectionMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void kcvisuals$stretchWorld(CameraRenderState cameraState, DeltaTracker deltaTracker, CallbackInfo ci) {
        float f = AspectRatio.factor();
        if (f != 1f) {
            cameraState.projectionMatrix.scaleLocal(f, 1f, 1f);
        }
    }
}
