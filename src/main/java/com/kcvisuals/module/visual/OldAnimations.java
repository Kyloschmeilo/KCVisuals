package com.kcvisuals.module.visual;

import com.kcvisuals.module.Module;
import com.kcvisuals.module.setting.BoolSetting;
import com.kcvisuals.render.oldanim.OldPose;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ShieldItem;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.joml.Vector3f;

/**
 * 1.7/1.8 style first-person item animations (see OldAnimationsHeldItemMixin). Purely visual: which item is used,
 * and all input handling, stay vanilla. (Round 2; see docs/superpowers/specs/2026-12-03-kc-visuals-neue-features-design.md.)
 */
public class OldAnimations extends Module {
    private static OldAnimations instance;

    public final BoolSetting noReequip = add(new BoolSetting("no_reequip", "No re-equip dip", true));
    public final BoolSetting oldPose = add(new BoolSetting("old_pose", "1.7 item pose", true));
    public final BoolSetting blockHit = add(new BoolSetting("block_hit", "Block-hit pose (shield)", true));

    public OldAnimations() {
        super("old_animations", "Old Animations", "1.7/1.8 style first-person item animations.");
        instance = this;
    }

    public static OldAnimations instance() {
        return instance;
    }

    public static boolean active() {
        return instance != null && instance.enabled();
    }

    private static boolean isSword(ItemStack stack) {
        return stack.isIn(ItemTags.SWORDS);
    }

    /** Swords and tools that use the flat "handheld" model; spears have their own pose and are left alone. */
    private static boolean isHandheldTool(ItemStack stack) {
        return stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES) || stack.isIn(ItemTags.PICKAXES)
                || stack.isIn(ItemTags.SHOVELS) || stack.isIn(ItemTags.HOES);
    }

    /**
     * True while a shield is actually raised in the off hand and the main hand holds a sword (and the module's
     * block-hit toggle is on). An empty off hand, or a non-shield item in use, never matches.
     */
    public boolean blockPoseActive(AbstractClientPlayerEntity player) {
        return blockHit.get() && player.isUsingItem() && player.getActiveHand() == Hand.OFF_HAND
                && player.getActiveItem().getItem() instanceof ShieldItem && isSword(player.getMainHandStack());
    }

    /** Applies the old pose to the matrix stack right before an item is drawn. Both transforms are view-space no-ops otherwise. */
    public void applyPose(AbstractClientPlayerEntity player, Hand hand, ItemStack item, int side, MatrixStack matrices) {
        if (hand == Hand.MAIN_HAND && blockPoseActive(player) && isSword(item)) {
            matrices.translate(side * OldPose.BLOCK_TX, OldPose.BLOCK_TY, OldPose.BLOCK_TZ);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(OldPose.BLOCK_ROT_X));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * OldPose.BLOCK_ROT_Y));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * OldPose.BLOCK_ROT_Z));
            return;
        }
        boolean usingThisHand = player.isUsingItem() && player.getActiveHand() == hand;
        if (oldPose.get() && !usingThisHand && isHandheldTool(item)) {
            Vector3f c = OldPose.correction(side);
            matrices.translate(c.x, c.y, c.z);
        }
    }
}
