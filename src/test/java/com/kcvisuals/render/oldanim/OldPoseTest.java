package com.kcvisuals.render.oldanim;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class OldPoseTest {
    private static void assertMatrixEquals(Matrix4f expected, Matrix4f actual) {
        float[] e = new float[16];
        float[] a = new float[16];
        expected.get(e);
        actual.get(a);
        for (int i = 0; i < 16; i++) {
            assertEquals(e[i], a[i], 1e-5f, "element " + i);
        }
    }

    @Test
    void correctionTurnsModernIntoLegacyRightArm() {
        Vector3f c = OldPose.correction(1);
        assertMatrixEquals(OldPose.legacy(1), new Matrix4f().translate(c).mul(OldPose.modern(1)));
    }

    @Test
    void correctionTurnsModernIntoLegacyLeftArm() {
        Vector3f c = OldPose.correction(-1);
        assertMatrixEquals(OldPose.legacy(-1), new Matrix4f().translate(c).mul(OldPose.modern(-1)));
    }

    @Test
    void leftArmIsMirrorOfRight() {
        Vector3f r = OldPose.correction(1);
        Vector3f l = OldPose.correction(-1);
        assertEquals(-r.x, l.x, 1e-6f);
        assertEquals(r.y, l.y, 1e-6f);
        assertEquals(r.z, l.z, 1e-6f);
    }

    @Test
    void legacySwordSitsLowerAndNearerTheCentre() {
        Vector3f c = OldPose.correction(1);
        assertEquals(-0.1f, c.y, 1e-5f);
        assertTrue(c.x < 0f && c.z < 0f);
    }
}
