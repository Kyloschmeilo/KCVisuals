package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.TotemPops;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Totem Pops: reports the totem status (35) after vanilla handled it. TAIL is only reached on the client thread
 * (on the network thread forceMainThread throws and re-schedules the packet).
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPlayNetworkHandlerMixin {
    @Shadow
    private ClientLevel level;

    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void kcvisuals$totem(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        if (packet.getEventId() == 35 && level != null) {
            Entity e = packet.getEntity(level);
            if (e != null) {
                TotemPops.onTotemPop(e);
            }
        }
    }
}
