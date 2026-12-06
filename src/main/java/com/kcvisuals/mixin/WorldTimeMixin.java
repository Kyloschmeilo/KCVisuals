package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.CustomSky;
import net.minecraft.client.ClientClockManager;
import net.minecraft.core.Holder;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Custom Sky fixed time: 26.x drives the day cycle (sun, sky colour, stars) from the overworld world clock. While a
 * fixed time is set, the client reports that clock at the chosen time of day; the day count is kept, so the moon
 * phase does not jump. Server clock updates still reach the real clock.
 */
@Mixin(ClientClockManager.class)
public abstract class WorldTimeMixin {
    @Inject(method = "getTotalTicks", at = @At("RETURN"), cancellable = true)
    private void kcvisuals$fixedTime(Holder<WorldClock> definition, CallbackInfoReturnable<Long> cir) {
        long fixed = CustomSky.fixedTimeOfDay();
        if (fixed >= 0 && definition.is(WorldClocks.OVERWORLD)) {
            cir.setReturnValue(Math.floorDiv(cir.getReturnValueJ(), 24000L) * 24000L + fixed);
        }
    }
}
