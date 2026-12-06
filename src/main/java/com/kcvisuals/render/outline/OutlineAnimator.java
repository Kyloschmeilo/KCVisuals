package com.kcvisuals.render.outline;

import net.minecraft.world.phys.AABB;

/**
 * Smoothly follows a target box. Each of the six box coordinates (two corners) is smoothed exponentially with time
 * constant {@code glideMs / 3}, so after {@code glideMs} about 95 % of the distance is covered. Pure logic, no
 * rendering; time is passed in by the caller.
 */
public final class OutlineAnimator {
    /** Gap in milliseconds after which the box snaps to a new target instead of flying across. */
    static final long SNAP_GAP_MS = 300;
    private static final double SETTLED_EPS = 0.001;

    private final double[] cur = new double[6];
    private boolean hasBox;
    private float alpha;
    private boolean hadUpdate;
    private long lastUpdateMs;
    private boolean hasSeenTarget;
    private long lastSeenTargetMs;
    private boolean lost;
    private long lostAtMs;

    /** @param target the block's outline bounding box (world coordinates), or null when no block is targeted */
    public void update(AABB target, long nowMs, double glideMs) {
        long dt = hadUpdate ? Math.max(0, nowMs - lastUpdateMs) : 0;
        if (target != null) {
            boolean snap = !hasBox
                    || !hadUpdate
                    || dt > SNAP_GAP_MS
                    || !hasSeenTarget
                    || nowMs - lastSeenTargetMs > SNAP_GAP_MS
                    || glideMs <= 0;
            double[] t = {target.minX, target.minY, target.minZ, target.maxX, target.maxY, target.maxZ};
            if (snap) {
                System.arraycopy(t, 0, cur, 0, 6);
            } else {
                double k = 1.0 - Math.exp(-dt / (glideMs / 3.0));
                for (int i = 0; i < 6; i++) {
                    cur[i] += (t[i] - cur[i]) * k;
                }
            }
            hasBox = true;
            alpha = 1f;
            hasSeenTarget = true;
            lastSeenTargetMs = nowMs;
            lost = false;
        } else if (hasBox) {
            if (!lost) {
                lost = true;
                lostAtMs = nowMs;
            }
            alpha = glideMs <= 0 ? 0f : (float) Math.max(0.0, 1.0 - (nowMs - lostAtMs) / glideMs);
            if (alpha <= 0f) {
                hasBox = false;
                alpha = 0f;
            }
        }
        hadUpdate = true;
        lastUpdateMs = nowMs;
    }

    /** The currently displayed box, or null when nothing is shown. */
    public AABB current() {
        return hasBox ? new AABB(cur[0], cur[1], cur[2], cur[3], cur[4], cur[5]) : null;
    }

    public float alpha() {
        return hasBox ? alpha : 0f;
    }

    /** True when the displayed box is within 0.001 of the target on every coordinate. */
    public boolean isSettled(AABB target) {
        if (!hasBox || target == null) {
            return false;
        }
        return Math.abs(cur[0] - target.minX) < SETTLED_EPS && Math.abs(cur[1] - target.minY) < SETTLED_EPS
                && Math.abs(cur[2] - target.minZ) < SETTLED_EPS && Math.abs(cur[3] - target.maxX) < SETTLED_EPS
                && Math.abs(cur[4] - target.maxY) < SETTLED_EPS && Math.abs(cur[5] - target.maxZ) < SETTLED_EPS;
    }
}
