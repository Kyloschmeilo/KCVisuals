package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.AttackCooldown;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Attack Cooldown. Draws the restyled indicator from inside {@code renderCrosshair}, just before vanilla reads the
 * attack-indicator option: that is after the crosshair and inside all of vanilla's conditions (first person,
 * spectator rule, no 3D debug crosshair), but independent of the vanilla option. Both vanilla indicators (crosshair
 * and hotbar) are switched off by reading the option as OFF. Does not touch the crosshair texture draw that
 * InGameHudCrosshairMixin redirects.
 */
@Mixin(Hud.class)
public abstract class InGameHudAttackIndicatorMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "extractCrosshair",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/Options;attackIndicator()Lnet/minecraft/client/OptionInstance;"))
    private void kcvisuals$drawCooldown(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
        if (AttackCooldown.active() && minecraft.player != null) {
            AttackCooldown.instance().draw(context, minecraft.player.getAttackStrengthScale(tickCounter.getGameTimeDeltaPartialTick(false)));
        }
    }

    @Redirect(method = "extractCrosshair",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
    private Object kcvisuals$noCrosshairIndicator(OptionInstance<?> option) {
        return AttackCooldown.active() ? AttackIndicatorStatus.OFF : option.get();
    }

    @Redirect(method = "extractItemHotbar",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
    private Object kcvisuals$noHotbarIndicator(OptionInstance<?> option) {
        return AttackCooldown.active() ? AttackIndicatorStatus.OFF : option.get();
    }
}
