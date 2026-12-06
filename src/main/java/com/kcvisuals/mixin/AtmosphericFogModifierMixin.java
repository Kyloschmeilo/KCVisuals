package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.CustomSky;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Custom Sky, atmospheric (air) fog only. Vanilla uses the first matching fog modifier (lava, powder snow,
 * blindness, darkness, water, then atmospheric), so these hooks never run while an effect or fluid fog applies.
 */
@Mixin(AtmosphericFogEnvironment.class)
public abstract class AtmosphericFogModifierMixin {
    @Inject(method = "getBaseColor", at = @At("RETURN"), cancellable = true)
    private void kcvisuals$horizon(ClientLevel world, Camera camera, int viewDistance, float tickProgress,
            CallbackInfoReturnable<org.joml.Vector3fc> cir) {
        CustomSky sky = CustomSky.instance();
        if (sky != null && sky.enabled() && world.dimensionType().skybox() == DimensionType.Skybox.OVERWORLD) {
            int c = sky.horizon.get();
            cir.setReturnValue(new org.joml.Vector3f(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f));
        }
    }

    @Inject(method = "setupFog", at = @At("TAIL"))
    private void kcvisuals$noFog(FogData data, Camera camera, ClientLevel world, float viewDistanceBlocks,
            DeltaTracker tickCounter, CallbackInfo ci) {
        // Overworld only: Nether/End fog is gameplay-relevant visibility and stays vanilla.
        boolean overworld = world.dimensionType().skybox() == DimensionType.Skybox.OVERWORLD;
        CustomSky.setAtmosphericFog(overworld);
        if (overworld && CustomSky.removeFog()) {
            data.environmentalStart = Float.MAX_VALUE;
            data.environmentalEnd = Float.MAX_VALUE;
        }
    }
}
