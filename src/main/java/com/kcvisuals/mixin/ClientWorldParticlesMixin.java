package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.RenderTweaks;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Render Tweaks: scales the number of debris particles an explosion schedules on the client. */
@Mixin(ClientLevel.class)
public abstract class ClientWorldParticlesMixin {
    @ModifyVariable(method = "trackExplosionEffects", at = @At("HEAD"), argsOnly = true)
    private int kcvisuals$blockCount(int blockCount) {
        return RenderTweaks.explosionBlockParticles(blockCount);
    }
}
