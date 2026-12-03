package com.kcvisuals.hud;

/**
 * Hits in a row without taking damage. The combo ends when you are hurt or when no hit landed for {@link #TIMEOUT_MS}.
 * Time is passed in so it stays testable.
 */
public final class ComboTracker {
    public static final long TIMEOUT_MS = 2000;
    private int combo;
    private int best;
    private long lastHit;

    public void hit(long nowMs) {
        if (combo > 0 && nowMs - lastHit >= TIMEOUT_MS) {
            combo = 0;
        }
        combo++;
        best = Math.max(best, combo);
        lastHit = nowMs;
    }

    /** You took damage: the combo is broken. */
    public void hurt() {
        combo = 0;
    }

    public int combo(long nowMs) {
        if (combo > 0 && nowMs - lastHit >= TIMEOUT_MS) {
            combo = 0;
        }
        return combo;
    }

    /** Highest combo since the last {@link #reset}. */
    public int best() {
        return best;
    }

    /** Milliseconds since the last hit (for animations). */
    public long sinceHit(long nowMs) {
        return nowMs - lastHit;
    }

    public void reset() {
        combo = 0;
        best = 0;
    }
}
