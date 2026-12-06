package com.kcvisuals.module.visual;

import com.kcvisuals.gui.Theme;
import com.kcvisuals.module.Module;
import com.kcvisuals.module.setting.BoolSetting;
import com.kcvisuals.module.setting.ColorSetting;
import com.kcvisuals.render.Shapes;
import com.kcvisuals.render.WorldRender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Beam and distance label at the player's own last death point, only in the dimension where it happened. The
 * position is information the player already had (vanilla keeps it as lastDeathLocation for the recovery compass),
 * so it is shown regardless of reduced debug info.
 */
public class DeathMarker extends Module implements WorldRender.Renderer, WorldRender.Ticker, WorldRender.AlwaysTicks {
    public final ColorSetting color = add(new ColorSetting("color", "Color", Theme.ACCENT));
    public final BoolSetting beam = add(new BoolSetting("beam", "Light beam", true));
    public final BoolSetting label = add(new BoolSetting("label", "Show distance", true));

    private ResourceKey<Level> dim;
    private double mx, my, mz;
    private boolean recordedThisDeath;

    public DeathMarker() {
        super("death_marker", "Death Marker", "Marks your last death location in the current dimension.");
    }

    /** Sets the marker explicitly (death observed or restored). */
    public void setMarker(ResourceKey<Level> dimension, double x, double y, double z) {
        dim = dimension;
        mx = x;
        my = y;
        mz = z;
    }

    public void clear() {
        dim = null;
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            // Disconnected: forget the marker (it is restored from the server's lastDeathLocation on join).
            dim = null;
            recordedThisDeath = false;
            return;
        }
        if (p.isDeadOrDying()) {
            if (!recordedThisDeath) {
                setMarker(mc.level.dimension(), p.getX(), p.getY(), p.getZ());
                recordedThisDeath = true;
            }
            return;
        }
        recordedThisDeath = false;
        // Adopt vanilla's lastDeathLocation (sent on respawn/join) when we have no matching exact position.
        Optional<GlobalPos> last = p.getLastDeathLocation();
        if (last.isPresent()) {
            GlobalPos g = last.get();
            BlockPos b = g.pos();
            boolean same = dim != null && dim.equals(g.dimension())
                    && Math.abs(Math.floor(mx) - b.getX()) <= 1 && Math.abs(Math.floor(my) - b.getY()) <= 1
                    && Math.abs(Math.floor(mz) - b.getZ()) <= 1;
            if (!same) {
                setMarker(g.dimension(), b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
            }
        }
    }

    @Override
    public void renderWorld(WorldRender.Frame f) {
        if (dim == null || !dim.equals(f.mc.level.dimension())) {
            return;
        }
        int c = color.get();
        float x = f.rx(mx), y = f.ry(my), z = f.rz(mz);
        if (beam.get()) {
            VertexConsumer q = f.consumers.getBuffer(Shapes.quads());
            Shapes.beam(q, x, y, y + 60f, z, 0.12f, Shapes.alpha(c, 0.75f), Shapes.alpha(c, 0f));
            Shapes.beam(q, x, y, y + 30f, z, 0.3f, Shapes.alpha(c, 0.25f), Shapes.alpha(c, 0f));
            Shapes.ring(q, x, y + 0.02f, z, 0.35f, 0.7f, c, JumpCircles.PINK, 0.6f, 0f);
        }
        if (label.get()) {
            double dist = Math.sqrt(f.mc.player.distanceToSqr(mx, my, mz));
            String text = "Tod · " + Math.round(dist) + " m";
            double cd = Math.sqrt(x * x + (y + 2.2) * (y + 2.2) + z * z);
            float scale = (float) (0.03 * Math.max(1.0, cd / 8.0));
            PoseStack m = f.matrices;
            m.pushPose();
            m.translate(x, y + 2.2f, z);
            m.mulPose(f.mc.gameRenderer.mainCamera().rotation());
            m.scale(scale, -scale, scale);
            Font tr = f.mc.font;
            float w = tr.width(text);
            f.text(m, text, -w / 2f, 0f, 0xFFFFFFFF, false, (c & 0xFFFFFF) | 0x99000000);
            m.popPose();
        }
    }
}
