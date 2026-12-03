package com.kcvisuals.render.oldanim;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Pure math for the 1.7/1.8 first-person item pose.
 *
 * <p>Modern (1.9+) and legacy (1.8) clients share the swing rotations, but differ in the item display transform:
 * modern handheld items use {@code rot(0,-90,25) trans(1.13,3.2,1.13) scale 0.68} after a net-identity arm yaw,
 * while 1.8 used {@code rotY(45) scale(0.4)} followed by {@code rot(0,-135,25) trans(0,4,2) scale 1.7}.
 * Both give the same rotation and scale; only the translation differs, so a single translation in front of the
 * modern display transform reproduces the legacy placement. {@code side} is +1 for the right arm, -1 for the left
 * (x translation and the Y/Z rotations are mirrored, as vanilla does for left-handed display transforms).
 */
public final class OldPose {
    public static final float[] MODERN_ROT = {0f, -90f, 25f};
    public static final float[] MODERN_TRANS = {1.13f, 3.2f, 1.13f};
    public static final float MODERN_SCALE = 0.68f;

    public static final float[] LEGACY_ROT = {0f, -135f, 25f};
    public static final float[] LEGACY_TRANS = {0f, 4f, 2f};
    public static final float LEGACY_SCALE = 1.7f;
    public static final float LEGACY_ARM_SCALE = 0.4f;
    public static final float LEGACY_ARM_YAW = 45f;

    /** Vanilla's own pose for a non-shield item that blocks (1.21.11 HeldItemRenderer, UseAction.BLOCK). */
    public static final float BLOCK_TX = -0.14142136f;
    public static final float BLOCK_TY = 0.08f;
    public static final float BLOCK_TZ = 0.14142136f;
    public static final float BLOCK_ROT_X = -102.25f;
    public static final float BLOCK_ROT_Y = 13.365f;
    public static final float BLOCK_ROT_Z = 78.05f;

    private OldPose() {
    }

    /** Translation (in the arm frame, before the item's display transform) that turns the modern pose into the 1.8 one. */
    public static Vector3f correction(int side) {
        Vector3f legacy = new Vector3f(side * LEGACY_TRANS[0], LEGACY_TRANS[1], LEGACY_TRANS[2])
                .div(16f).mul(LEGACY_ARM_SCALE).rotateY((float) Math.toRadians(side * LEGACY_ARM_YAW));
        Vector3f modern = new Vector3f(side * MODERN_TRANS[0], MODERN_TRANS[1], MODERN_TRANS[2]).div(16f);
        return legacy.sub(modern);
    }

    /** An item display transform (translate, rotate XYZ, scale), mirrored for the left arm. */
    public static Matrix4f display(float[] rot, float[] trans, float scale, int side) {
        return new Matrix4f()
                .translate(side * trans[0] / 16f, trans[1] / 16f, trans[2] / 16f)
                .rotate(new Quaternionf().rotationXYZ((float) Math.toRadians(rot[0]),
                        (float) Math.toRadians(side * rot[1]), (float) Math.toRadians(side * rot[2])))
                .scale(scale);
    }

    /** Modern item placement relative to the arm frame. */
    public static Matrix4f modern(int side) {
        return display(MODERN_ROT, MODERN_TRANS, MODERN_SCALE, side);
    }

    /** 1.8 item placement relative to the arm frame (arm yaw and 0.4 scale folded in). */
    public static Matrix4f legacy(int side) {
        return new Matrix4f().rotateY((float) Math.toRadians(side * LEGACY_ARM_YAW)).scale(LEGACY_ARM_SCALE)
                .mul(display(LEGACY_ROT, LEGACY_TRANS, LEGACY_SCALE, side));
    }
}
