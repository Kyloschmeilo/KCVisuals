package com.kcvisuals.render.cooldown;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CooldownRingTest {
    @Test
    void clampsProgress() {
        assertEquals(0f, CooldownRing.clamp(-0.2f));
        assertEquals(1f, CooldownRing.clamp(1.05f));
        assertEquals(0.4f, CooldownRing.clamp(0.4f));
        assertEquals(0f, CooldownRing.clamp(Float.NaN));
    }

    @Test
    void colorEnds() {
        assertEquals(0xFFFF4040, CooldownRing.color(0f, 0xFFFF4040, 0xFF40FF60));
        assertEquals(0xFF40FF60, CooldownRing.color(1f, 0xFFFF4040, 0xFF40FF60));
        assertEquals(0xFF40FF60, CooldownRing.color(1.5f, 0xFFFF4040, 0xFF40FF60));
        assertEquals(0xFFFF4040, CooldownRing.color(-1f, 0xFFFF4040, 0xFF40FF60));
    }

    @Test
    void colorMid() {
        assertEquals(0x80808080, CooldownRing.color(0.5f, 0x00000000, 0xFFFFFFFF));
        assertEquals(0xFFA0A050, CooldownRing.color(0.5f, 0xFFFF4040, 0xFF40FF60));
    }

    @Test
    void fadeAlpha() {
        assertEquals(1f, CooldownRing.fadeAlpha(0.99f, 0));
        assertEquals(1f, CooldownRing.fadeAlpha(0.2f, 9999));
        assertEquals(1f, CooldownRing.fadeAlpha(1f, 0));
        assertEquals(0.5f, CooldownRing.fadeAlpha(1f, 75), 1e-5f);
        assertEquals(0f, CooldownRing.fadeAlpha(1f, 150), 1e-5f);
        assertEquals(0f, CooldownRing.fadeAlpha(1f, 5000));
    }

    @Test
    void arcStartsAtTwelveAndGoesClockwise() {
        // half full: the right side (3 o'clock) is filled, the left side is not
        assertTrue(CooldownRing.arcCovers(5, 0, 0.5f));
        assertFalse(CooldownRing.arcCovers(-5, 0, 0.5f));
        // quarter: just right of 12 o'clock yes, 6 o'clock no
        assertTrue(CooldownRing.arcCovers(1, -5, 0.25f));
        assertFalse(CooldownRing.arcCovers(0, 5, 0.25f));
        assertFalse(CooldownRing.arcCovers(1, -5, 0f));
        assertTrue(CooldownRing.arcCovers(-1, -5, 1f));
    }

    @Test
    void ringRunsStayInsideAnnulus() {
        List<CooldownRing.Run> runs = CooldownRing.ringRuns(10, 3, 1f);
        assertFalse(runs.isEmpty());
        for (CooldownRing.Run r : runs) {
            for (int x = r.x0(); x < r.x1(); x++) {
                double d = Math.hypot(x + 0.5, r.y() + 0.5);
                assertTrue(d >= 10 - 1e-9 && d < 13, "pixel at " + x + "," + r.y() + " d=" + d);
            }
        }
        assertTrue(CooldownRing.ringRuns(10, 3, 0f).isEmpty());
    }
}
