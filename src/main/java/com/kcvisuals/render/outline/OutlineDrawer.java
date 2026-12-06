package com.kcvisuals.render.outline;

import com.kcvisuals.module.visual.BlockOutline;
import com.kcvisuals.render.Shapes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import com.kcvisuals.render.DeferredBuffers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.util.Util;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * Draws the custom block outline (replacing the vanilla one) from the world renderer's outline step, submitted as
 * custom geometry into the same world pass (depth tested like the vanilla outline).
 */
public final class OutlineDrawer {
    private static final OutlineAnimator ANIMATOR = new OutlineAnimator();
    /** Fill is inflated slightly so it does not z-fight with the block's faces. */
    private static final double FILL_INFLATE = 0.002;

    private static final DeferredBuffers BUFFERS = new DeferredBuffers();
    /** Vertices are recorded already transformed by the caller's pose, so they replay under identity. */
    private static final PoseStack IDENTITY = new PoseStack();

    private OutlineDrawer() {}

    /**
     * Called once per frame from the vanilla outline step (with or without a target); also advances the animator.
     */
    public static void render(SubmitNodeCollector collector, PoseStack matrices, LevelRenderState state) {
        DeferredBuffers consumers = BUFFERS;
        BlockOutline m = BlockOutline.instance();
        BlockOutlineRenderState os = state.blockOutlineRenderState;
        VoxelShape shape = os != null && !os.shape().isEmpty() ? os.shape() : null;
        AABB target = shape != null ? shape.bounds().move(os.pos()) : null;
        double glide = m.animated.get() ? m.glideMs.get() : 0.0;
        ANIMATOR.update(target, Util.getMillis(), glide);
        float alpha = ANIMATOR.alpha();
        AABB box = ANIMATOR.current();
        if (box == null || alpha <= 0f) {
            return;
        }
        Vec3 cam = state.cameraRenderState.pos;
        PoseStack.Pose entry = matrices.last();
        boolean settled = shape != null && ANIMATOR.isSettled(target);
        int lineColor = Shapes.alpha(m.color.get(), alpha);
        float width = m.width.getFloat() * Minecraft.getInstance().getWindow().getAppropriateLineWidth() / 2.5f;

        if (m.fill.get()) {
            VertexConsumer quads = consumers.getBuffer(RenderTypes.debugQuads());
            int fillColor = Shapes.alpha(m.fillColor.get(), alpha);
            if (settled) {
                double ox = os.pos().getX() - cam.x, oy = os.pos().getY() - cam.y, oz = os.pos().getZ() - cam.z;
                shape.forAllBoxes((x0, y0, z0, x1, y1, z1) -> fillBox(quads, entry,
                        x0 + ox - FILL_INFLATE, y0 + oy - FILL_INFLATE, z0 + oz - FILL_INFLATE,
                        x1 + ox + FILL_INFLATE, y1 + oy + FILL_INFLATE, z1 + oz + FILL_INFLATE, fillColor));
            } else {
                fillBox(quads, entry, box.minX - cam.x - FILL_INFLATE, box.minY - cam.y - FILL_INFLATE,
                        box.minZ - cam.z - FILL_INFLATE, box.maxX - cam.x + FILL_INFLATE,
                        box.maxY - cam.y + FILL_INFLATE, box.maxZ - cam.z + FILL_INFLATE, fillColor);
            }
        }

        VertexConsumer lines = consumers.getBuffer(RenderTypes.lines());
        if (settled) {
            double ox = os.pos().getX() - cam.x, oy = os.pos().getY() - cam.y, oz = os.pos().getZ() - cam.z;
            shape.forAllEdges((x0, y0, z0, x1, y1, z1) ->
                    line(lines, entry, x0 + ox, y0 + oy, z0 + oz, x1 + ox, y1 + oy, z1 + oz, lineColor, width));
        } else {
            boxEdges(lines, entry, box.minX - cam.x, box.minY - cam.y, box.minZ - cam.z,
                    box.maxX - cam.x, box.maxY - cam.y, box.maxZ - cam.z, lineColor, width);
        }
        consumers.flush(collector, IDENTITY);
    }

    private static void line(VertexConsumer vc, PoseStack.Pose entry, double x0, double y0, double z0,
                             double x1, double y1, double z1, int color, float width) {
        float dx = (float) (x1 - x0), dy = (float) (y1 - y0), dz = (float) (z1 - z0);
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6f) {
            return;
        }
        Vector3f n = new Vector3f(dx / len, dy / len, dz / len);
        vc.addVertex(entry, (float) x0, (float) y0, (float) z0).setColor(color).setNormal(entry, n).setLineWidth(width);
        vc.addVertex(entry, (float) x1, (float) y1, (float) z1).setColor(color).setNormal(entry, n).setLineWidth(width);
    }

    private static void boxEdges(VertexConsumer vc, PoseStack.Pose entry, double x0, double y0, double z0,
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

    private static void fillBox(VertexConsumer vc, PoseStack.Pose entry, double x0, double y0, double z0,
                                double x1, double y1, double z1, int color) {
        quad(vc, entry, color, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1); // bottom
        quad(vc, entry, color, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0); // top
        quad(vc, entry, color, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0); // north
        quad(vc, entry, color, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1); // south
        quad(vc, entry, color, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0); // west
        quad(vc, entry, color, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1); // east
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose entry, int color,
                             double ax, double ay, double az, double bx, double by, double bz,
                             double cx, double cy, double cz, double dx, double dy, double dz) {
        vc.addVertex(entry, (float) ax, (float) ay, (float) az).setColor(color);
        vc.addVertex(entry, (float) bx, (float) by, (float) bz).setColor(color);
        vc.addVertex(entry, (float) cx, (float) cy, (float) cz).setColor(color);
        vc.addVertex(entry, (float) dx, (float) dy, (float) dz).setColor(color);
    }
}
