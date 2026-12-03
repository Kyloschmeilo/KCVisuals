package com.kcvisuals.render.outline;

import com.kcvisuals.module.visual.BlockOutline;
import com.kcvisuals.render.Shapes;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.state.OutlineRenderState;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Util;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.joml.Vector3f;

/**
 * Draws the custom block outline (replacing the vanilla one) from the world renderer's target-outline step. Depth
 * tested like the vanilla outline because it goes through the same immediate buffers and world pass.
 */
public final class OutlineDrawer {
    private static final OutlineAnimator ANIMATOR = new OutlineAnimator();
    /** Fill is inflated slightly so it does not z-fight with the block's faces. */
    private static final double FILL_INFLATE = 0.002;

    private OutlineDrawer() {}

    /**
     * Called for both passes of the vanilla target outline step (opaque first, then translucent). The animator is
     * advanced once per frame on the opaque pass; drawing happens on the pass that matches the target block.
     */
    public static void render(VertexConsumerProvider.Immediate consumers, MatrixStack matrices, boolean translucentPass,
                              WorldRenderState state) {
        BlockOutline m = BlockOutline.instance();
        OutlineRenderState os = state.outlineRenderState;
        VoxelShape shape = os != null && !os.shape().isEmpty() ? os.shape() : null;
        Box target = shape != null ? shape.getBoundingBox().offset(os.pos()) : null;
        if (!translucentPass) {
            double glide = m.animated.get() ? m.glideMs.get() : 0.0;
            ANIMATOR.update(target, Util.getMeasuringTimeMs(), glide);
        }
        boolean draw = target != null ? os.isTranslucent() == translucentPass : !translucentPass;
        float alpha = ANIMATOR.alpha();
        Box box = ANIMATOR.current();
        if (!draw || box == null || alpha <= 0f) {
            return;
        }
        Vec3d cam = state.cameraRenderState.pos;
        MatrixStack.Entry entry = matrices.peek();
        boolean settled = shape != null && ANIMATOR.isSettled(target);
        int lineColor = Shapes.alpha(m.color.get(), alpha);
        float width = m.width.getFloat() * MinecraftClient.getInstance().getWindow().getMinimumLineWidth() / 2.5f;

        if (m.fill.get()) {
            VertexConsumer quads = consumers.getBuffer(RenderLayers.debugQuads());
            int fillColor = Shapes.alpha(m.fillColor.get(), alpha);
            if (settled) {
                double ox = os.pos().getX() - cam.x, oy = os.pos().getY() - cam.y, oz = os.pos().getZ() - cam.z;
                shape.forEachBox((x0, y0, z0, x1, y1, z1) -> fillBox(quads, entry,
                        x0 + ox - FILL_INFLATE, y0 + oy - FILL_INFLATE, z0 + oz - FILL_INFLATE,
                        x1 + ox + FILL_INFLATE, y1 + oy + FILL_INFLATE, z1 + oz + FILL_INFLATE, fillColor));
            } else {
                fillBox(quads, entry, box.minX - cam.x - FILL_INFLATE, box.minY - cam.y - FILL_INFLATE,
                        box.minZ - cam.z - FILL_INFLATE, box.maxX - cam.x + FILL_INFLATE,
                        box.maxY - cam.y + FILL_INFLATE, box.maxZ - cam.z + FILL_INFLATE, fillColor);
            }
            consumers.drawCurrentLayer();
        }

        VertexConsumer lines = consumers.getBuffer(RenderLayers.lines());
        if (settled) {
            double ox = os.pos().getX() - cam.x, oy = os.pos().getY() - cam.y, oz = os.pos().getZ() - cam.z;
            shape.forEachEdge((x0, y0, z0, x1, y1, z1) ->
                    line(lines, entry, x0 + ox, y0 + oy, z0 + oz, x1 + ox, y1 + oy, z1 + oz, lineColor, width));
        } else {
            boxEdges(lines, entry, box.minX - cam.x, box.minY - cam.y, box.minZ - cam.z,
                    box.maxX - cam.x, box.maxY - cam.y, box.maxZ - cam.z, lineColor, width);
        }
        consumers.drawCurrentLayer();
    }

    private static void line(VertexConsumer vc, MatrixStack.Entry entry, double x0, double y0, double z0,
                             double x1, double y1, double z1, int color, float width) {
        float dx = (float) (x1 - x0), dy = (float) (y1 - y0), dz = (float) (z1 - z0);
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6f) {
            return;
        }
        Vector3f n = new Vector3f(dx / len, dy / len, dz / len);
        vc.vertex(entry, (float) x0, (float) y0, (float) z0).color(color).normal(entry, n).lineWidth(width);
        vc.vertex(entry, (float) x1, (float) y1, (float) z1).color(color).normal(entry, n).lineWidth(width);
    }

    private static void boxEdges(VertexConsumer vc, MatrixStack.Entry entry, double x0, double y0, double z0,
                                 double x1, double y1, double z1, int color, float width) {
        // Bottom and top rectangles.
        line(vc, entry, x0, y0, z0, x1, y0, z0, color, width);
        line(vc, entry, x1, y0, z0, x1, y0, z1, color, width);
        line(vc, entry, x1, y0, z1, x0, y0, z1, color, width);
        line(vc, entry, x0, y0, z1, x0, y0, z0, color, width);
        line(vc, entry, x0, y1, z0, x1, y1, z0, color, width);
        line(vc, entry, x1, y1, z0, x1, y1, z1, color, width);
        line(vc, entry, x1, y1, z1, x0, y1, z1, color, width);
        line(vc, entry, x0, y1, z1, x0, y1, z0, color, width);
        // Verticals.
        line(vc, entry, x0, y0, z0, x0, y1, z0, color, width);
        line(vc, entry, x1, y0, z0, x1, y1, z0, color, width);
        line(vc, entry, x1, y0, z1, x1, y1, z1, color, width);
        line(vc, entry, x0, y0, z1, x0, y1, z1, color, width);
    }

    private static void fillBox(VertexConsumer vc, MatrixStack.Entry entry, double x0, double y0, double z0,
                                double x1, double y1, double z1, int color) {
        quad(vc, entry, color, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1); // bottom
        quad(vc, entry, color, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0); // top
        quad(vc, entry, color, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0); // north
        quad(vc, entry, color, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1); // south
        quad(vc, entry, color, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0); // west
        quad(vc, entry, color, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1); // east
    }

    private static void quad(VertexConsumer vc, MatrixStack.Entry entry, int color,
                             double ax, double ay, double az, double bx, double by, double bz,
                             double cx, double cy, double cz, double dx, double dy, double dz) {
        vc.vertex(entry, (float) ax, (float) ay, (float) az).color(color);
        vc.vertex(entry, (float) bx, (float) by, (float) bz).color(color);
        vc.vertex(entry, (float) cx, (float) cy, (float) cz).color(color);
        vc.vertex(entry, (float) dx, (float) dy, (float) dz).color(color);
    }
}
