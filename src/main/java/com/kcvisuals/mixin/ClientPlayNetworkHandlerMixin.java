package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.TotemPops;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Totem Pops: reports the totem status (35) after vanilla handled it. TAIL is only reached on the client thread
 * (on the network thread forceMainThread throws and re-schedules the packet).
 */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
    @Shadow
    private ClientWorld world;

    @Inject(method = "onEntityStatus", at = @At("TAIL"))
    private void kcvisuals$totem(EntityStatusS2CPacket packet, CallbackInfo ci) {
        if (packet.getStatus() == 35 && world != null) {
            Entity e = packet.getEntity(world);
            if (e != null) {
                TotemPops.onTotemPop(e);
            }
        }
    }
}
