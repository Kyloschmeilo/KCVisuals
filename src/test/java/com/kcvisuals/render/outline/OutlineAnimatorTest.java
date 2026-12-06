package com.kcvisuals.render.outline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

class OutlineAnimatorTest {
    private static final AABB A = new AABB(0, 0, 0, 1, 1, 1);
    private static final AABB B = new AABB(10, 0, 0, 11, 1, 1);

    /** Settles on a box with short steps; returns the time after settling. */
    private static long settle(OutlineAnimator a, AABB box, long start, double glide) {
        long t = start;
        for (int i = 0; i < 30; i++) {
            a.update(box, t, glide);
            t += 16;
        }
        return t;
    }

    @Test
    void glideZeroIsInstant() {
        OutlineAnimator a = new OutlineAnimator();
        long t = settle(a, A, 1000, 0);
        a.update(B, t, 0);
        assertEquals(10.0, a.current().minX, 1e-9);
        assertEquals(1.0, a.alpha(), 1e-9);
    }

    @Test
    void movesTowardTarget() {
        OutlineAnimator a = new OutlineAnimator();
        long t = settle(a, A, 1000, 80);
        long end = t + 80;
        for (; t <= end; t += 16) {
            a.update(B, t, 80);
        }
        // 80..96 ms after the switch: more than 90 % of the 10 block distance is covered.
        assertTrue(a.current().minX > 9.0, "minX=" + a.current().minX);
        assertTrue(a.current().minX <= 10.0);
    }

    @Test
    void snapsAfterGap() {
        OutlineAnimator a = new OutlineAnimator();
        long t = settle(a, A, 1000, 80);
        // Pause (game paused or window unfocused): no update for 5 seconds, then a far-away target.
        a.update(B, t + 5000, 80);
        assertEquals(10.0, a.current().minX, 1e-9);
        assertEquals(1.0, a.alpha(), 1e-9);
    }

    @Test
    void snapsWhenTargetReturnsAfterLongNoTargetPeriod() {
        OutlineAnimator a = new OutlineAnimator();
        long t = settle(a, A, 1000, 300);
        long end = t + 1000;
        for (; t < end; t += 16) {
            a.update(null, t, 300);
        }
        a.update(B, t, 300);
        assertEquals(10.0, a.current().minX, 1e-9);
    }

    @Test
    void fadesWhenNoTarget() {
        OutlineAnimator a = new OutlineAnimator();
        long t = settle(a, A, 1000, 100);
        a.update(null, t, 100);
        assertNotNull(a.current());
        a.update(null, t + 50, 100);
        float mid = a.alpha();
        assertTrue(mid > 0f && mid < 1f, "mid=" + mid);
        a.update(null, t + 120, 100);
        assertEquals(0f, a.alpha(), 1e-6);
        assertNull(a.current());
    }

    @Test
    void noTargetEverMeansNothing() {
        OutlineAnimator a = new OutlineAnimator();
        a.update(null, 1000, 80);
        assertNull(a.current());
        assertEquals(0f, a.alpha(), 1e-6);
    }

    @Test
    void resizesBetweenShapes() {
        OutlineAnimator a = new OutlineAnimator();
        AABB full = new AABB(0, 0, 0, 1, 1, 1);
        AABB slab = new AABB(0, 0, 0, 1, 0.5, 1);
        long t = settle(a, full, 1000, 80);
        double prev = a.current().maxY;
        assertEquals(1.0, prev, 1e-6);
        for (int i = 0; i < 12; i++) {
            a.update(slab, t, 80);
            t += 16;
            double h = a.current().maxY;
            assertTrue(h <= prev + 1e-12 && h >= 0.5 - 1e-12, "h=" + h);
            prev = h;
        }
        assertTrue(prev < 0.55, "prev=" + prev);
    }

    @Test
    void settledDetection() {
        OutlineAnimator a = new OutlineAnimator();
        settle(a, A, 1000, 80);
        assertTrue(a.isSettled(A));
        assertFalse(a.isSettled(B));
    }
}
