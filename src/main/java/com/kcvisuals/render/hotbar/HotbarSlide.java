package com.kcvisuals.render.hotbar;

/** Smooths the hotbar selection frame position (fractional slot index). Pure math, no Minecraft types. */
public final class HotbarSlide {
    private boolean init;
    private int lastSlot;
    private long lastMs;
    private float pos;

    /** Fractional slot index (0..8) at which the selection frame should be drawn. Call once per frame. */
    public float position(int selectedSlot, long nowMs, double speedMs) {
        if (!init || speedMs <= 0 || Math.abs(selectedSlot - lastSlot) == 8) {
            pos = selectedSlot;
            init = true;
        } else {
            long dt = Math.max(0, nowMs - lastMs);
            double k = 1 - Math.exp(-dt / (speedMs / 3.0));
            pos += (float) ((selectedSlot - pos) * k);
            if (Math.abs(selectedSlot - pos) < 0.001f) pos = selectedSlot;
        }
        lastSlot = selectedSlot;
        lastMs = nowMs;
        return pos;
    }
}
