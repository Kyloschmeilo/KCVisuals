package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.RenderTweaks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Render Tweaks: lowers or hides the first-person fire overlay (the burning state itself is unchanged). */
@Mixin(ScreenEffectRenderer.class)
public abstract class InGameOverlayRendererMixin {
    @Unique
    private static boolean kcvisuals$pushed;

    @Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
    private static void kcvisuals$fireHead(PoseStack matrices, SubmitNodeCollector consumers, TextureAtlasSprite sprite, CallbackInfo ci) {
        if (RenderTweaks.hideFire()) {
            ci.cancel();
            return;
        }
        float drop = RenderTweaks.fireDrop();
        kcvisuals$pushed = drop != 0f;
        if (kcvisuals$pushed) {
            matrices.pushPose();
            matrices.translate(0f, drop, 0f);
        }
    }

    @Inject(method = "submitFire", at = @At("TAIL"))
    private static void kcvisuals$fireTail(PoseStack matrices, SubmitNodeCollector consumers, TextureAtlasSprite sprite, CallbackInfo ci) {
        if (kcvisuals$pushed) {
            kcvisuals$pushed = false;
            matrices.popPose();
        }
    }
}
