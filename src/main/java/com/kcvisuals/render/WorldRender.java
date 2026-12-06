package com.kcvisuals.render;

import com.kcvisuals.KCVisuals;
import com.kcvisuals.module.Module;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/**
 * Dispatches world rendering to visual modules. Hooked into {@link LevelRenderEvents#COLLECT_SUBMITS}: vertices the
 * modules write are recorded by {@link DeferredBuffers} and submitted as custom geometry with the entities, so everything
 * drawn here is depth tested against terrain and entities (nothing is visible through walls).
 */
public final class WorldRender {
    /** Implemented by modules that draw into the world. */
    public interface Renderer {
        void renderWorld(Frame frame);
    }

    /** Implemented by modules that need a client tick while enabled. */
    public interface Ticker {
        void tick(Minecraft mc);
    }

    /** Per-frame state; one mutable instance is reused every frame. */
    public static final class Frame {
        public Minecraft mc;
        public PoseStack matrices;
        public final DeferredBuffers consumers = new DeferredBuffers();
        public SubmitNodeCollector collector;
        public double camX, camY, camZ;
        public float tickDelta;

        /**
         * World text at the current pose of {@code m} (replaces {@code Font.drawInBatch}, removed in 26.x). Full
         * bright, depth tested like the rest of the frame.
         */
        public void text(PoseStack m, String s, float x, float y, int color, boolean shadow, int background) {
            collector.submitText(m, x, y, FormattedCharSequence.forward(s, Style.EMPTY), shadow, Font.DisplayMode.NORMAL,
                    LightCoordsUtil.FULL_BRIGHT, color, background, 0);
        }

        /** Camera-relative float coordinate helpers. */
        public float rx(double x) {
            return (float) (x - camX);
        }

        public float ry(double y) {
            return (float) (y - camY);
        }

        public float rz(double z) {
            return (float) (z - camZ);
        }
    }

    private static final Frame FRAME = new Frame();
    private static final java.util.Set<Module> FAILED = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    /** Snapshot of the registered modules (registration is complete before {@link #register()}); avoids per-frame copies. */
    private static List<Module> modules = List.of();

    private WorldRender() {}

    public static void register() {
        modules = KCVisuals.modules().all();
        LevelRenderEvents.COLLECT_SUBMITS.register(WorldRender::render);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            for (Module m : modules) {
                if (m instanceof Ticker t && (m.enabled() || alwaysTicks(m) && !FAILED.contains(m))) {
                    try {
                        t.tick(mc);
                        if (m.enabled()) {
                            FAILED.remove(m); // re-enabled by the user and working again
                        }
                    } catch (RuntimeException e) {
                        KCVisuals.LOGGER.error("Fehler im Tick von {}", m.id(), e);
                        FAILED.add(m); // AlwaysTicks modules would otherwise keep failing every tick
                        m.setEnabled(false);
                    }
                }
            }
        });
    }

    /** Modules that must keep observing state while disabled (e.g. the death marker remembers deaths). */
    private static boolean alwaysTicks(Module m) {
        return m instanceof AlwaysTicks;
    }

    /** Marker: {@link Ticker#tick} is called even while the module is disabled. */
    public interface AlwaysTicks {}

    private static void render(LevelRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        Vec3 cam = mc.gameRenderer.mainCamera().position();
        Frame f = FRAME;
        f.mc = mc;
        f.matrices = new PoseStack();
        f.collector = ctx.submitNodeCollector();
        f.camX = cam.x;
        f.camY = cam.y;
        f.camZ = cam.z;
        f.tickDelta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        for (Module m : modules) {
            if (m.enabled() && m instanceof Renderer r) {
                try {
                    r.renderWorld(f);
                } catch (RuntimeException e) {
                    KCVisuals.LOGGER.error("Fehler beim Rendern von {}", m.id(), e);
                    m.setEnabled(false);
                }
            }
        }
        f.consumers.flush(f.collector, IDENTITY);
    }

    /** Modules write camera-relative coordinates under an identity pose; replay happens under the same. */
    private static final PoseStack IDENTITY = new PoseStack();
}
