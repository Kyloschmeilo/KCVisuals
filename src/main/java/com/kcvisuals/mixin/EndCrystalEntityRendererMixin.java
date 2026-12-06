package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.CrystalLook;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Crystal Look: scales the drawn crystal around the entity's feet, right after vanilla's own 2x scale. */
@Mixin(EndCrystalRenderer.class)
public abstract class EndCrystalEntityRendererMixin {
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V", ordinal = 0, shift = At.Shift.AFTER))
    private void kcvisuals$scale(EndCrystalRenderState state, PoseStack matrices, SubmitNodeCollector queue,
                                 CameraRenderState camera, CallbackInfo ci) {
        if (CrystalLook.active()) {
            float s = CrystalLook.instance().scale.get().floatValue();
            if (s != 1f) {
                matrices.scale(s, s, s);
            }
        }
    }
}
