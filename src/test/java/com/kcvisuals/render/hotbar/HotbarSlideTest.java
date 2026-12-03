package com.kcvisuals.render.hotbar;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HotbarSlideTest {
    @Test
    void settlesOnSlot() {
        HotbarSlide s = new HotbarSlide();
        s.position(2, 0, 80);
        s.position(5, 10, 80);
        assertEquals(5f, s.position(5, 2000, 80), 0.001f);
    }

    @Test
    void slidesBetweenNeighbours() {
        HotbarSlide s = new HotbarSlide();
        s.position(2, 0, 80);
        s.position(2, 1000, 80);
        s.position(3, 1000, 80);
        float mid = s.position(3, 1030, 80);
        assertTrue(mid > 2f && mid < 3f, "was " + mid);
    }

    @Test
    void wrapJumps() {
        HotbarSlide s = new HotbarSlide();
        s.position(8, 0, 80);
        assertEquals(0f, s.position(0, 1000, 80), 0f);
        s.position(0, 2000, 80);
        assertEquals(8f, s.position(8, 2001, 80), 0f);
    }

    @Test
    void zeroSpeedIsInstant() {
        HotbarSlide s = new HotbarSlide();
        s.position(1, 0, 0);
        assertEquals(4f, s.position(4, 1, 0), 0f);
    }
}
