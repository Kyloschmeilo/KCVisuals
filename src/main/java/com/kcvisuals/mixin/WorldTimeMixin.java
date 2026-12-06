package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.CustomSky;
import net.minecraft.client.ClientClockManager;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.clock.ClockNetworkState;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Custom Sky fixed time: 26.x drives the day cycle (sun, sky colour, stars) from the overworld world clock. While a
 * fixed time is set, the client hands out a frozen view of that clock at the chosen time of day; the day count is
 * kept, so the moon phase does not jump. Only the client side is affected.
 */
@Mixin(ClientClockManager.class)
public abstract class WorldTimeMixin {
    /** Set while server clock updates are applied: those must reach the real clock, not the frozen view. */
    @Unique
    private boolean kcvisuals$updating;

    @Inject(method = "handleUpdates", at = @At("HEAD"))
    private void kcvisuals$updatesStart(long gameTime, Map<Holder<WorldClock>, ClockNetworkState> updates, CallbackInfo ci) {
        kcvisuals$updating = true;
    }

    @Inject(method = "handleUpdates", at = @At("RETURN"))
    private void kcvisuals$updatesEnd(long gameTime, Map<Holder<WorldClock>, ClockNetworkState> updates, CallbackInfo ci) {
        kcvisuals$updating = false;
    }

    @Inject(method = "getInstance", at = @At("RETURN"), cancellable = true)
    private void kcvisuals$fixedTime(Holder<WorldClock> definition, CallbackInfoReturnable<ClientClockManager.ClientClockInstance> cir) {
        long fixed = CustomSky.fixedTimeOfDay();
        if (fixed >= 0 && !kcvisuals$updating && definition.is(WorldClocks.OVERWORLD)) {
            long real = cir.getReturnValue().totalTicks();
            cir.setReturnValue(new com.kcvisuals.render.FixedClock(Math.floorDiv(real, 24000L) * 24000L + fixed));
        }
    }

}
