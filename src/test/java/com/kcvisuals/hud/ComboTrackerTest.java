package com.kcvisuals.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ComboTrackerTest {
    @Test
    void countsHitsInARow() {
        ComboTracker t = new ComboTracker();
        t.hit(0);
        t.hit(500);
        t.hit(1000);
        assertEquals(3, t.combo(1100));
        assertEquals(3, t.best());
    }

    @Test
    void endsAfterTimeout() {
        ComboTracker t = new ComboTracker();
        t.hit(0);
        t.hit(100);
        assertEquals(2, t.combo(100 + ComboTracker.TIMEOUT_MS - 1));
        assertEquals(0, t.combo(100 + ComboTracker.TIMEOUT_MS));
        t.hit(5000);
        assertEquals(1, t.combo(5000));
        assertEquals(2, t.best());
    }

    @Test
    void hitAfterTimeoutStartsNewComboWithoutPolling() {
        ComboTracker t = new ComboTracker();
        t.hit(0);
        t.hit(10_000);
        assertEquals(1, t.combo(10_000));
    }

    @Test
    void hurtBreaksComboButKeepsBest() {
        ComboTracker t = new ComboTracker();
        t.hit(0);
        t.hit(1);
        t.hurt();
        assertEquals(0, t.combo(2));
        t.hit(3);
        assertEquals(1, t.combo(3));
        assertEquals(2, t.best());
        t.reset();
        assertEquals(0, t.best());
    }
}
