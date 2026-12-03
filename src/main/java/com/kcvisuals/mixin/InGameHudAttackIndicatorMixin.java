package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.AttackCooldown;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.render.RenderTickCounter;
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
@Mixin(InGameHud.class)
public abstract class InGameHudAttackIndicatorMixin {
    @Shadow
    @Final
    private MinecraftClient client;

    @Inject(method = "renderCrosshair",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/option/GameOptions;getAttackIndicator()Lnet/minecraft/client/option/SimpleOption;"))
    private void kcvisuals$drawCooldown(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (AttackCooldown.active() && client.player != null) {
            AttackCooldown.instance().draw(context, client.player.getAttackCooldownProgress(tickCounter.getTickProgress(false)));
        }
    }

    @Redirect(method = "renderCrosshair",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;"))
    private Object kcvisuals$noCrosshairIndicator(SimpleOption<?> option) {
        return AttackCooldown.active() ? AttackIndicator.OFF : option.getValue();
    }

    @Redirect(method = "renderHotbar",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;"))
    private Object kcvisuals$noHotbarIndicator(SimpleOption<?> option) {
        return AttackCooldown.active() ? AttackIndicator.OFF : option.getValue();
    }
}
