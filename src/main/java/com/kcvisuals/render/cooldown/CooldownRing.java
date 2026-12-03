package com.kcvisuals.render.cooldown;

import java.util.ArrayList;
import java.util.List;

/** Pure maths for the attack cooldown indicator (no Minecraft types). */
public final class CooldownRing {
    /** Fade-out time once the cooldown is full. */
    public static final long FADE_MS = 150;

    /** Horizontal run of pixels {@code [x0, x1)} in row {@code y}, relative to the ring centre. */
    public record Run(int y, int x0, int x1) {}

    private CooldownRing() {}

    /** Progress limited to 0..1 (vanilla can report slightly more; NaN counts as 0). */
    public static float clamp(float progress) {
        if (Float.isNaN(progress) || progress < 0f) {
            return 0f;
        }
        return Math.min(progress, 1f);
    }

    /** Per-channel linear blend of two ARGB colours; progress is clamped first. */
    public static int color(float progress, int argbStart, int argbEnd) {
        float t = clamp(progress);
        int out = 0;
        for (int shift = 24; shift >= 0; shift -= 8) {
            int a = (argbStart >>> shift) & 0xFF;
            int b = (argbEnd >>> shift) & 0xFF;
            int v = Math.round(a + (b - a) * t);
            out |= (Math.max(0, Math.min(255, v))) << shift;
        }
        return out;
    }

    /** 1 while charging; once full, fades linearly to 0 over {@link #FADE_MS}. */
    public static float fadeAlpha(float progress, long msSinceFull) {
        if (clamp(progress) < 1f) {
            return 1f;
        }
        return Math.max(0f, Math.min(1f, 1f - msSinceFull / (float) FADE_MS));
    }

    /**
     * True if the pixel offset (dx, dy from the centre, y down) lies within the arc that starts at 12 o'clock and
     * runs clockwise for {@code progress} of a full turn.
     */
    public static boolean arcCovers(double dx, double dy, float progress) {
        float p = clamp(progress);
        if (p <= 0f) {
            return false;
        }
        if (p >= 1f) {
            return true;
        }
        double turn = Math.atan2(dx, -dy) / (2 * Math.PI); // 0 at 12 o'clock, clockwise positive
        if (turn < 0) {
            turn += 1;
        }
        return turn < p;
    }

    /**
     * Pixel runs of a ring segment: inner radius {@code inner}, width {@code thickness} (both in pixels), filled
     * clockwise from 12 o'clock up to {@code progress}. Offsets are relative to the centre point; a pixel counts when
     * its centre lies in the annulus.
     */
    public static List<Run> ringRuns(double inner, double thickness, float progress) {
        List<Run> out = new ArrayList<>();
        if (clamp(progress) <= 0f || thickness <= 0) {
            return out;
        }
        double ro = inner + thickness;
        int min = (int) Math.floor(-ro) - 1, max = (int) Math.ceil(ro) + 1;
        for (int y = min; y <= max; y++) {
            double dy = y + 0.5;
            int start = Integer.MIN_VALUE;
            for (int x = min; x <= max + 1; x++) {
                double dx = x + 0.5;
                double d2 = dx * dx + dy * dy;
                boolean in = x <= max && d2 < ro * ro && d2 >= inner * inner && arcCovers(dx, dy, progress);
                if (in && start == Integer.MIN_VALUE) {
                    start = x;
                } else if (!in && start != Integer.MIN_VALUE) {
                    out.add(new Run(y, start, x));
                    start = Integer.MIN_VALUE;
                }
            }
        }
        return out;
    }
}
