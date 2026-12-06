package com.kcvisuals.render;

import net.minecraft.client.ClientClockManager;

/** Frozen client clock view at a fixed tick count (Custom Sky fixed time). */
public final class FixedClock extends ClientClockManager.ClientClockInstance {
    private final long ticks;

    public FixedClock(long ticks) {
        this.ticks = ticks;
    }

    @Override
    public long totalTicks() {
        return ticks;
    }

    @Override
    public float partialTick() {
        return 0f;
    }

    @Override
    public float rate() {
        return 0f;
    }
}
