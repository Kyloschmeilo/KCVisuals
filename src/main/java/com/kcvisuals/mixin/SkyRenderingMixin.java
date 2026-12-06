package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.CustomSky;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Custom Sky: overrides the overworld sky colour and star brightness after vanilla filled the render state. */
@Mixin(SkyRenderer.class)
public abstract class SkyRenderingMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void kcvisuals$sky(ClientLevel world, float tickProgress, Camera camera, SkyRenderState state, CallbackInfo ci) {
        CustomSky sky = CustomSky.instance();
        if (sky == null || !sky.enabled() || state.skybox != DimensionType.Skybox.OVERWORLD) {
            return;
        }
        int top = sky.top.get();
        state.skyColor = new org.joml.Vector3f(((top >> 16) & 0xFF) / 255f, ((top >> 8) & 0xFF) / 255f, (top & 0xFF) / 255f);
        state.starBrightness = sky.stars.get() ? sky.starBrightness.getFloat() : 0f;
    }
}
