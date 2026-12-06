package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.AspectRatio;
import com.kcvisuals.render.ScreenMath;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Aspect Ratio, first-person hand part: the hand projection is set up with a narrower width, i.e. stretched by the
 * same factor as the world (see {@link CameraProjectionMixin}).
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererProjectionMixin {
    @ModifyArg(method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Projection;setupPerspective(FFFFF)V"),
            index = 3)
    private float kcvisuals$stretchHand(float width) {
        float f = AspectRatio.factor();
        return f != 1f ? ScreenMath.stretchedWidth(Math.round(width), f) : width;
    }
}
