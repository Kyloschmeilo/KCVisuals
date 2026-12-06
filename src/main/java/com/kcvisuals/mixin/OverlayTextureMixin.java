package com.kcvisuals.mixin;

import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Access to the 16×16 entity overlay texture so HitColor can recolour its hurt rows. */
@Mixin(OverlayTexture.class)
public interface OverlayTextureMixin {
    @Accessor("texture")
    DynamicTexture kcvisuals$texture();
}
