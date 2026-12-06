package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.CustomSky;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Custom Sky "Nebel aus": the render-distance fade band collapses onto the render distance edge (start = end), but
 * only in frames where the atmospheric modifier was the active one (see AtmosphericFogModifierMixin). Nothing beyond
 * the loaded render distance becomes visible.
 */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    private static final String SETUP = "setupFog(Lnet/minecraft/client/Camera;ILnet/minecraft/client/DeltaTracker;FLnet/minecraft/client/multiplayer/ClientLevel;)Lnet/minecraft/client/renderer/fog/FogData;";

    @Inject(method = SETUP, at = @At("HEAD"))
    private void kcvisuals$reset(Camera camera, int renderDistanceInChunks, DeltaTracker deltaTracker, float darken,
            ClientLevel level, CallbackInfoReturnable<FogData> cir) {
        CustomSky.setAtmosphericFog(false);
    }

    @Inject(method = SETUP, at = @At("RETURN"))
    private void kcvisuals$renderDistanceStart(Camera camera, int renderDistanceInChunks, DeltaTracker deltaTracker,
            float darken, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
        if (CustomSky.removeFog()) {
            FogData fog = cir.getReturnValue();
            fog.renderDistanceStart = fog.renderDistanceEnd;
        }
    }
}
