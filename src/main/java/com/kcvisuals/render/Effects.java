package com.kcvisuals.render;

import net.minecraft.client.render.VertexConsumer;

/** Shared, allocation-free burst effects (sparks, lightning bolts) in camera-relative coordinates. */
public final class Effects {
    private static final float GOLDEN_ANGLE = 2.39996323f;

    private Effects() {}

    /** Ease-out cubic, 0..1. */
    public static float easeOut(float t) {
        float u = 1f - Math.max(0f, Math.min(1f, t));
        return 1f - u * u * u;
    }

    /**
     * {@code n} short streaks flying outward from the centre, spread over a sphere biased upwards; {@code t} is the
     * effect progress 0..1. Directions are derived from {@code seed}, so they stay stable across frames.
     */
    public static void sparks(VertexConsumer lines, float cx, float cy, float cz, int n, int seed, float t,
                              float reach, int color, float width) {
        if (t >= 1f) {
            return;
        }
        float head = easeOut(t) * reach;
        float tail = easeOut(Math.max(0f, t - 0.12f)) * reach;
        float drop = 0.6f * t * t; // slight gravity
        int c0 = Shapes.alpha(color, 1f - t);
        int c1 = Shapes.alpha(color, 0f);
        for (int i = 0; i < n; i++) {
            float y = 1f - 1.2f * (i + 0.5f) / n; // 1 .. -0.2: mostly upwards
            float r = (float) Math.sqrt(Math.max(0f, 1f - y * y));
            float a = i * GOLDEN_ANGLE + seed * 0.618f;
            float dx = (float) Math.cos(a) * r, dz = (float) Math.sin(a) * r;
            Shapes.line(lines, cx + dx * head, cy + y * head - drop, cz + dz * head,
                    cx + dx * tail, cy + y * tail - drop * 0.6f, cz + dz * tail, c0, c1, width);
        }
    }

    /**
     * Jagged bolt from {@code height} blocks above the origin down to it, as xyz offsets (count = segments + 1
     * points). Random only at creation time.
     */
    public static float[] bolt(java.util.Random rnd, float height, int segments) {
        float[] pts = new float[(segments + 1) * 3];
        for (int i = 0; i <= segments; i++) {
            float k = (float) i / segments;
            boolean end = i == 0 || i == segments;
            pts[i * 3] = end ? 0f : (rnd.nextFloat() - 0.5f) * 1.4f;
            pts[i * 3 + 1] = height * (1f - k);
            pts[i * 3 + 2] = end ? 0f : (rnd.nextFloat() - 0.5f) * 1.4f;
        }
        return pts;
    }

    /** Draws a bolt (offsets from {@link #bolt}) at the camera-relative origin with a soft glow line underneath. */
    public static void drawBolt(VertexConsumer lines, float ox, float oy, float oz, float[] pts, int color, float alpha) {
        int n = pts.length / 3;
        for (int i = 0; i + 1 < n; i++) {
            float x0 = ox + pts[i * 3], y0 = oy + pts[i * 3 + 1], z0 = oz + pts[i * 3 + 2];
            float x1 = ox + pts[i * 3 + 3], y1 = oy + pts[i * 3 + 4], z1 = oz + pts[i * 3 + 5];
            int glow = Shapes.alpha(color, 0.35f * alpha);
            Shapes.line(lines, x0, y0, z0, x1, y1, z1, glow, glow, 9f);
            int core = Shapes.alpha(Shapes.lerpColor(color, 0xFFFFFFFF, 0.7f), alpha);
            Shapes.line(lines, x0, y0, z0, x1, y1, z1, core, core, 3f);
        }
    }
}
