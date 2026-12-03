package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.CrystalLook;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EndCrystalEntityRenderer;
import net.minecraft.client.render.entity.state.EndCrystalEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Crystal Look: scales the drawn crystal around the entity's feet, right after vanilla's own 2x scale. */
@Mixin(EndCrystalEntityRenderer.class)
public abstract class EndCrystalEntityRendererMixin {
    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/EndCrystalEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;scale(FFF)V", ordinal = 0, shift = At.Shift.AFTER))
    private void kcvisuals$scale(EndCrystalEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue,
                                 CameraRenderState camera, CallbackInfo ci) {
        if (CrystalLook.active()) {
            float s = CrystalLook.instance().scale.get().floatValue();
            if (s != 1f) {
                matrices.scale(s, s, s);
            }
        }
    }
}
