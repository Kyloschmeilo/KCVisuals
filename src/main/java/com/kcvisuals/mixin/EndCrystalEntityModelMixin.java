package com.kcvisuals.mixin;

import com.kcvisuals.module.visual.CrystalLook;
import com.kcvisuals.render.crystal.CrystalMath;
import com.kcvisuals.render.crystal.CrystalTint;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.EndCrystalEntityModel;
import net.minecraft.client.render.entity.state.EndCrystalEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Crystal Look: spin, bounce, colour and bottom plate. All of it happens in setAngles (which the renderer runs just
 * before drawing), so only the drawn model changes, never the entity.
 */
@Mixin(EndCrystalEntityModel.class)
public abstract class EndCrystalEntityModelMixin {
    private static final String SET_ANGLES = "setAngles(Lnet/minecraft/client/render/entity/state/EndCrystalEntityRenderState;)V";

    @Shadow @org.spongepowered.asm.mixin.Final public ModelPart base;
    @Shadow @org.spongepowered.asm.mixin.Final public ModelPart outerGlass;
    @Shadow @org.spongepowered.asm.mixin.Final public ModelPart innerGlass;
    @Shadow @org.spongepowered.asm.mixin.Final public ModelPart cube;

    /** age * 3 (spin angle in degrees). */
    @ModifyVariable(method = SET_ANGLES, at = @At("STORE"), ordinal = 0)
    private float kcvisuals$spin(float angle) {
        return CrystalLook.active() ? CrystalMath.spin(angle, CrystalLook.instance().spin.get().floatValue()) : angle;
    }

    /** getYOffset(age) * 16 (bob in model pixels). */
    @ModifyVariable(method = SET_ANGLES, at = @At("STORE"), ordinal = 1)
    private float kcvisuals$bounce(float bob) {
        return CrystalLook.active() ? CrystalMath.bounce(bob, CrystalLook.instance().bounce.get().floatValue()) : bob;
    }

    @Inject(method = SET_ANGLES, at = @At("TAIL"))
    private void kcvisuals$look(EndCrystalEntityRenderState state, CallbackInfo ci) {
        boolean on = CrystalLook.active();
        int core = 0;
        int frame = 0;
        if (on) {
            CrystalLook m = CrystalLook.instance();
            // Both white = vanilla (no tags). Otherwise tag every part absolutely: children inherit the parent colour,
            // so an untagged core would pick up the frame tint.
            boolean vanilla = (m.coreColor.get() & 0xFFFFFF) == 0xFFFFFF && (m.frameColor.get() & 0xFFFFFF) == 0xFFFFFF;
            core = vanilla ? 0 : CrystalMath.tint(m.coreColor.get());
            frame = vanilla ? 0 : CrystalMath.tint(m.frameColor.get());
            if (m.hidePlate.get()) {
                base.visible = false;
            }
        }
        ((CrystalTint) (Object) cube).kcvisuals$setCrystalTint(core);
        ((CrystalTint) (Object) innerGlass).kcvisuals$setCrystalTint(frame);
        ((CrystalTint) (Object) outerGlass).kcvisuals$setCrystalTint(frame);
        ((CrystalTint) (Object) base).kcvisuals$setCrystalTint(frame);
    }
}
