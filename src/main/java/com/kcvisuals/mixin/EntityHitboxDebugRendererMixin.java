package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.HitboxStyle;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Restyles the vanilla F3+B hitbox boxes (only drawn while that debug entry is on). Only the stroke colour and width
 * of the {@link GizmoStyle} change; the {@link AABB} argument is untouched, so the box size stays vanilla.
 */
@Mixin(EntityHitboxDebugRenderer.class)
public abstract class EntityHitboxDebugRendererMixin {
    @ModifyArg(method = "showHitboxes",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/gizmos/Gizmos;cuboid(Lnet/minecraft/world/phys/AABB;Lnet/minecraft/gizmos/GizmoStyle;)Lnet/minecraft/gizmos/GizmoProperties;"),
            index = 1)
    private GizmoStyle kcvisuals$style(GizmoStyle style) {
        HitboxStyle m = HitboxStyle.instance();
        return m != null && m.enabled() ? m.restyle(style) : style;
    }
}
