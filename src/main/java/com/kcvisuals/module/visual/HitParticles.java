package com.kcvisuals.module.visual;

import com.kcvisuals.KCVisuals;
import com.kcvisuals.module.Module;
import com.kcvisuals.module.setting.ColorSetting;
import com.kcvisuals.module.setting.ModeSetting;
import com.kcvisuals.module.setting.NumberSetting;
import com.kcvisuals.render.Shapes;
import com.kcvisuals.render.WorldRender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;

/**
 * Client-only sprite particles (hearts, stars or sparks) around an entity the player attacks. Drawn as billboarded,
 * depth-tested textured quads from the world render hook; nothing is sent to the server.
 */
public class HitParticles extends Module implements WorldRender.Renderer {
    public static final String MODE_HEARTS = "Hearts";
    public static final String MODE_STARS = "Stars";
    public static final String MODE_SPARKS = "Sparks";
    public static final int MAX_PARTICLES = 128;
    private static final Identifier HEART = Identifier.fromNamespaceAndPath(KCVisuals.MOD_ID, "textures/particle/heart.png");
    private static final Identifier STAR = Identifier.fromNamespaceAndPath(KCVisuals.MOD_ID, "textures/particle/star.png");
    private static final Identifier SPARK = Identifier.fromNamespaceAndPath(KCVisuals.MOD_ID, "textures/particle/spark.png");
    private static final float GRAVITY = -2.2f; // blocks/s²

    public final NumberSetting count = add(new NumberSetting("count", "Count", 6, 1, 20, 1));
    public final ModeSetting mode = add(new ModeSetting("mode", "Type", MODE_HEARTS, MODE_HEARTS, MODE_STARS, MODE_SPARKS));
    public final ColorSetting color = add(new ColorSetting("color", "Color", JumpCircles.PINK));

    // Ring buffer: start position, velocity (blocks/s), size, lifetime (s), start time.
    private final double[] px = new double[MAX_PARTICLES], py = new double[MAX_PARTICLES], pz = new double[MAX_PARTICLES];
    private final float[] vx = new float[MAX_PARTICLES], vy = new float[MAX_PARTICLES], vz = new float[MAX_PARTICLES];
    private final float[] psize = new float[MAX_PARTICLES], life = new float[MAX_PARTICLES];
    private final long[] start = new long[MAX_PARTICLES];
    private int next;
    private Object lastWorld;

    public HitParticles() {
        super("hit_particles", "Hit Particles", "Hearts, stars or sparks around the target when you hit.");
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            Minecraft mc = Minecraft.getInstance();
            if (enabled() && world.isClientSide() && player == mc.player) {
                burst(entity);
            }
            return InteractionResult.PASS;
        });
    }

    @Override
    public void onDisable() {
        java.util.Arrays.fill(start, 0L);
    }

    /** Spawns {@link #count} particles around the entity's body. */
    public void burst(Entity target) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        lastWorld = target.level();
        double cx = target.getX(), cz = target.getZ();
        double cy = target.getY() + target.getBbHeight() * 0.6;
        double r = Math.max(0.3, target.getBbWidth() * 0.6);
        int n = count.getInt();
        for (int k = 0; k < n; k++) {
            int i = next;
            next = (next + 1) % MAX_PARTICLES;
            double a = rnd.nextDouble() * Math.PI * 2;
            float dx = (float) Math.cos(a), dz = (float) Math.sin(a);
            px[i] = cx + dx * r;
            py[i] = cy + (rnd.nextDouble() - 0.5) * target.getBbHeight() * 0.5;
            pz[i] = cz + dz * r;
            float speed = 0.6f + rnd.nextFloat() * 0.8f;
            vx[i] = dx * speed;
            vz[i] = dz * speed;
            vy[i] = 1.2f + rnd.nextFloat() * 1.0f;
            psize[i] = 0.12f + rnd.nextFloat() * 0.08f;
            life[i] = 0.7f + rnd.nextFloat() * 0.4f;
            start[i] = System.nanoTime();
        }
    }

    private Identifier texture() {
        return switch (mode.get()) {
            case MODE_STARS -> STAR;
            case MODE_SPARKS -> SPARK;
            default -> HEART;
        };
    }

    @Override
    public void renderWorld(WorldRender.Frame f) {
        if (f.mc.level != lastWorld) {
            java.util.Arrays.fill(start, 0L); // particles never carry over into another world
            lastWorld = f.mc.level;
            return;
        }
        long now = System.nanoTime();
        int c = color.get();
        PoseStack m = f.matrices;
        VertexConsumer vc = null;
        for (int i = 0; i < MAX_PARTICLES; i++) {
            if (start[i] == 0L) {
                continue;
            }
            float s = (now - start[i]) / 1e9f;
            float t = s / life[i];
            if (t >= 1f) {
                start[i] = 0L;
                continue;
            }
            if (vc == null) {
                vc = f.consumers.getBuffer(RenderTypes.text(texture()));
            }
            float x = f.rx(px[i] + vx[i] * s);
            float y = f.ry(py[i] + vy[i] * s + 0.5 * GRAVITY * s * s);
            float z = f.rz(pz[i] + vz[i] * s);
            float fade = t < 0.6f ? 1f : 1f - (t - 0.6f) / 0.4f;
            float size = psize[i] * (t < 0.1f ? t / 0.1f : 1f);
            int col = Shapes.alpha(c, fade);
            m.pushPose();
            m.translate(x, y, z);
            m.mulPose(f.mc.gameRenderer.mainCamera().rotation());
            m.scale(size, -size, size);
            Matrix4f pose = m.last().pose();
            int light = LightCoordsUtil.FULL_BRIGHT;
            // Same orientation and winding as glyph quads drawn with this billboard transform.
            vc.addVertex(pose, -0.5f, -0.5f, 0f).setColor(col).setUv(0f, 0f).setLight(light);
            vc.addVertex(pose, -0.5f, 0.5f, 0f).setColor(col).setUv(0f, 1f).setLight(light);
            vc.addVertex(pose, 0.5f, 0.5f, 0f).setColor(col).setUv(1f, 1f).setLight(light);
            vc.addVertex(pose, 0.5f, -0.5f, 0f).setColor(col).setUv(1f, 0f).setLight(light);
            m.popPose();
        }
    }
}
