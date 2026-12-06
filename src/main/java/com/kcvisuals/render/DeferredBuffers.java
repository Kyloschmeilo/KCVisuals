package com.kcvisuals.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * Stand-in for the removed {@code MultiBufferSource} (26.x). Modules keep writing vertices through
 * {@link #getBuffer(RenderType)} in immediate style; every call is recorded and, at the end of the frame, replayed
 * into one {@link SubmitNodeCollector#submitCustomGeometry} per render type. Positions are recorded exactly as the
 * module wrote them (already multiplied by its own matrices), so replay happens under the pose passed to
 * {@link #flush}.
 */
public final class DeferredBuffers {
    private final Map<RenderType, Recorder> recorders = new IdentityHashMap<>();
    /** Render types in first-use order, so translucent layers keep the order the modules drew them in. */
    private RenderType[] order = new RenderType[8];
    private int orderSize;

    public VertexConsumer getBuffer(RenderType type) {
        Recorder r = recorders.get(type);
        if (r == null) {
            r = new Recorder();
            recorders.put(type, r);
        }
        if (r.isEmpty()) {
            if (orderSize == order.length) {
                order = Arrays.copyOf(order, orderSize * 2);
            }
            order[orderSize++] = type;
        }
        return r;
    }

    /** Submits everything recorded this frame and clears the recordings (the recorders themselves are reused). */
    public void flush(SubmitNodeCollector collector, PoseStack pose) {
        for (int i = 0; i < orderSize; i++) {
            RenderType type = order[i];
            Recorder r = recorders.get(type);
            if (r.isEmpty()) {
                continue;
            }
            Recorder.Snapshot snap = r.snapshot();
            collector.submitCustomGeometry(pose, type, (p, buffer) -> snap.replay(buffer));
            r.clear();
            order[i] = null;
        }
        orderSize = 0;
    }

    /** Drops anything recorded (used when a frame is aborted). */
    public void clear() {
        for (Recorder r : recorders.values()) {
            r.clear();
        }
        Arrays.fill(order, 0, orderSize, null);
        orderSize = 0;
    }

    /** Records vertex calls into a flat op list. */
    static final class Recorder implements VertexConsumer {
        static final byte VERTEX = 0, COLOR = 1, UV = 2, UV1 = 3, UV2 = 4, UV3 = 5, NORMAL = 6, LINE_WIDTH = 7;

        private byte[] ops = new byte[256];
        private float[] f = new float[768];
        private int opCount;
        private int fCount;

        boolean isEmpty() {
            return opCount == 0;
        }

        void clear() {
            opCount = 0;
            fCount = 0;
        }

        Snapshot snapshot() {
            return new Snapshot(Arrays.copyOf(ops, opCount), Arrays.copyOf(f, fCount));
        }

        private void op(byte op, float a, float b, float c) {
            if (opCount == ops.length) {
                ops = Arrays.copyOf(ops, opCount * 2);
            }
            if (fCount + 3 > f.length) {
                f = Arrays.copyOf(f, f.length * 2);
            }
            ops[opCount++] = op;
            f[fCount++] = a;
            f[fCount++] = b;
            f[fCount++] = c;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            op(VERTEX, x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return setColor((a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF));
        }

        @Override
        public VertexConsumer setColor(int color) {
            op(COLOR, Float.intBitsToFloat(color), 0f, 0f);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            op(UV, u, v, 0f);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            op(UV1, Float.intBitsToFloat(u), Float.intBitsToFloat(v), 0f);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            op(UV2, Float.intBitsToFloat(u), Float.intBitsToFloat(v), 0f);
            return this;
        }

        @Override
        public VertexConsumer setUv3(float u, float v) {
            op(UV3, u, v, 0f);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            op(NORMAL, x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            op(LINE_WIDTH, width, 0f, 0f);
            return this;
        }

        record Snapshot(byte[] ops, float[] f) {
            void replay(VertexConsumer out) {
                int j = 0;
                for (byte op : ops) {
                    float a = f[j], b = f[j + 1], c = f[j + 2];
                    j += 3;
                    switch (op) {
                        case VERTEX -> out.addVertex(a, b, c);
                        case COLOR -> out.setColor(Float.floatToRawIntBits(a));
                        case UV -> out.setUv(a, b);
                        case UV1 -> out.setUv1(Float.floatToRawIntBits(a), Float.floatToRawIntBits(b));
                        case UV2 -> out.setUv2(Float.floatToRawIntBits(a), Float.floatToRawIntBits(b));
                        case UV3 -> out.setUv3(a, b);
                        case NORMAL -> out.setNormal(a, b, c);
                        case LINE_WIDTH -> out.setLineWidth(a);
                        default -> throw new IllegalStateException("op " + op);
                    }
                }
            }
        }
    }
}
