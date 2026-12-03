package com.kcvisuals.mixin;

import com.kcvisuals.render.crystal.CrystalTint;
import net.minecraft.client.model.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Crystal Look: lets the end crystal model give individual parts their own colour. Untagged parts are untouched. */
@Mixin(ModelPart.class)
public abstract class CrystalModelPartMixin implements CrystalTint {
    @Unique
    private int kcvisuals$crystalTint;

    @Override
    public void kcvisuals$setCrystalTint(int argb) {
        this.kcvisuals$crystalTint = argb;
    }

    @ModifyVariable(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;III)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int kcvisuals$tint(int color) {
        return kcvisuals$crystalTint != 0 ? kcvisuals$crystalTint : color;
    }
}
