package com.kcvisuals.render.crystal;

/** Pure maths for Crystal Look. */
public final class CrystalMath {
    /** Model-space Y (pixels) of the bob at rest: vanilla getYOffset(age) * 16 where sin(age * 0.2) == 0. */
    public static final float BOB_PIVOT = -1.1f * 16f;

    private CrystalMath() {
    }

    /** Vanilla bob value (getYOffset * 16) scaled around its resting height; bounce 1 = vanilla, 0 = floats still. */
    public static float bounce(float vanillaBob, float bounce) {
        return BOB_PIVOT + (vanillaBob - BOB_PIVOT) * bounce;
    }

    /** Vanilla spin angle (age * 3 degrees) scaled by the spin setting. */
    public static float spin(float vanillaAngle, float spin) {
        return vanillaAngle * spin;
    }

    /** Opaque ARGB for a part tint (cutout layer ignores alpha anyway); 0 would mean "no tint" so it is never returned. */
    public static int tint(int argb) {
        return argb | 0xFF000000;
    }
}
