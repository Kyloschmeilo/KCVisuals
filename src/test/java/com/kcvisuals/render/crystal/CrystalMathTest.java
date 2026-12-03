package com.kcvisuals.render.crystal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class CrystalMathTest {
    @Test
    void bounceOneIsVanilla() {
        for (float v = -22.4f; v <= -9.6f; v += 0.8f) {
            assertEquals(v, CrystalMath.bounce(v, 1f), 1e-4f);
        }
    }

    @Test
    void bounceZeroFloatsStillAtRestHeight() {
        assertEquals(CrystalMath.BOB_PIVOT, CrystalMath.bounce(-22.4f, 0f), 1e-4f);
        assertEquals(CrystalMath.BOB_PIVOT, CrystalMath.bounce(-9.6f, 0f), 1e-4f);
    }

    @Test
    void bounceTwoDoublesAmplitude() {
        float v = -9.6f;
        assertEquals(CrystalMath.BOB_PIVOT + 2 * (v - CrystalMath.BOB_PIVOT), CrystalMath.bounce(v, 2f), 1e-4f);
    }

    @Test
    void spinScales() {
        assertEquals(0f, CrystalMath.spin(90f, 0f));
        assertEquals(270f, CrystalMath.spin(90f, 3f), 1e-4f);
    }

    @Test
    void tintIsNeverZero() {
        assertNotEquals(0, CrystalMath.tint(0));
        assertEquals(0xFF123456, CrystalMath.tint(0x00123456));
    }
}
