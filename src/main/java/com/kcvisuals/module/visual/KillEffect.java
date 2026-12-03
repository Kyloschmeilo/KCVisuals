package com.kcvisuals.module.visual;

import com.kcvisuals.gui.Theme;
import com.kcvisuals.module.Module;
import com.kcvisuals.module.setting.ColorSetting;
import com.kcvisuals.module.setting.ModeSetting;
import com.kcvisuals.render.Effects;
import com.kcvisuals.render.Shapes;
import com.kcvisuals.render.WorldRender;
import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.Random;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;

/**
 * Effect where an entity dies that you hit within the last {@link #WINDOW_MS} ms: a lightning bolt or a burst (ring
 * and sparks), optionally with a sound. Client-side only; uses the health the client already receives.
 */
public class KillEffect extends Module implements WorldRender.Renderer, WorldRender.Ticker {
    public static final String LIGHTNING = "Lightning", BURST = "Burst";
    public static final String SOUND_THUNDER = "Thunder", SOUND_ORB = "Orb", SOUND_NONE = "None";
    public static final long WINDOW_MS = 3000;
    public static final int MAX_EFFECTS = 8;
    private static final long LIFETIME_NS = 1_200_000_000L;

    public final ModeSetting mode = add(new ModeSetting("mode", "Effect", LIGHTNING, LIGHTNING, BURST));
    public final ColorSetting color = add(new ColorSetting("color", "Color", Theme.ACCENT));
    public final ModeSetting sound = add(new ModeSetting("sound", "Sound", SOUND_THUNDER, SOUND_THUNDER, SOUND_ORB, SOUND_NONE));

    /** Entity id → time of your last hit (ms). */
    private final Int2LongOpenHashMap recent = new Int2LongOpenHashMap();
    private final double[] ex = new double[MAX_EFFECTS], ey = new double[MAX_EFFECTS], ez = new double[MAX_EFFECTS];
    private final float[][] bolts = new float[MAX_EFFECTS][];
    private final long[] start = new long[MAX_EFFECTS];
    private final int[] seed = new int[MAX_EFFECTS];
    private final Random rnd = new Random();
    private int next;
    private Object lastWorld;

    public KillEffect() {
        super("kill_effect", "Kill Effect", "Lightning or a burst where something you hit dies.");
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (enabled() && world.isClient() && player == MinecraftClient.getInstance().player
                    && entity instanceof LivingEntity) {
                recent.put(entity.getId(), System.currentTimeMillis());
            }
            return ActionResult.PASS;
        });
    }

    @Override
    public void onDisable() {
        recent.clear();
        java.util.Arrays.fill(start, 0L);
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (mc.world != lastWorld) {
            lastWorld = mc.world;
            onDisable();
        }
        if (mc.world == null || recent.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        ObjectIterator<Int2LongMap.Entry> it = recent.int2LongEntrySet().iterator();
        while (it.hasNext()) {
            Int2LongMap.Entry e = it.next();
            Entity ent = mc.world.getEntityById(e.getIntKey());
            if (ent instanceof LivingEntity le && (le.isDead() || le.getHealth() <= 0f)) {
                trigger(mc, le);
                it.remove();
            } else if (ent == null || now - e.getLongValue() > WINDOW_MS) {
                it.remove();
            }
        }
    }

    /** Starts the effect at the entity's position (also usable as a preview). */
    public void trigger(MinecraftClient mc, Entity target) {
        int i = next;
        next = (next + 1) % MAX_EFFECTS;
        ex[i] = target.getX();
        ey[i] = target.getY();
        ez[i] = target.getZ();
        bolts[i] = Effects.bolt(rnd, 14f, 9);
        seed[i] = rnd.nextInt(1000);
        start[i] = System.nanoTime();
        if (mc.world != null) {
            switch (sound.get()) {
                case SOUND_THUNDER -> mc.world.playSoundClient(ex[i], ey[i], ez[i], SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER,
                        SoundCategory.PLAYERS, 0.45f, 1.2f, false);
                case SOUND_ORB -> mc.world.playSoundClient(ex[i], ey[i], ez[i], SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
                        SoundCategory.PLAYERS, 0.8f, 0.7f, false);
                default -> {}
            }
        }
    }

    @Override
    public void renderWorld(WorldRender.Frame f) {
        long now = System.nanoTime();
        int c = color.get();
        boolean lightning = LIGHTNING.equals(mode.get());
        // Quads first, then lines: fetching another layer's buffer invalidates the previous consumer.
        VertexConsumer q = null;
        for (int i = 0; i < MAX_EFFECTS; i++) {
            float t = progress(i, now);
            if (t < 0f) {
                continue;
            }
            if (q == null) {
                q = f.consumers.getBuffer(Shapes.quads());
            }
            float x = f.rx(ex[i]), y = f.ry(ey[i]), z = f.rz(ez[i]);
            float r = 0.3f + Effects.easeOut(t) * 2.2f;
            Shapes.ring(q, x, y + 0.03f, z, r * 0.8f, r, c, JumpCircles.PINK, 0.9f * (1f - t), 0f);
            if (lightning && t < 0.5f) {
                float a = 1f - t / 0.5f;
                Shapes.beam(q, x, y, y + 14f, z, 0.35f, Shapes.alpha(c, 0.35f * a), Shapes.alpha(c, 0f));
            }
        }
        if (q == null) {
            return;
        }
        VertexConsumer l = f.consumers.getBuffer(Shapes.lines());
        for (int i = 0; i < MAX_EFFECTS; i++) {
            float t = progress(i, now);
            if (t < 0f) {
                continue;
            }
            float x = f.rx(ex[i]), y = f.ry(ey[i]), z = f.rz(ez[i]);
            if (lightning) {
                if (t < 0.45f) {
                    // flicker: two quick flashes
                    float a = (t < 0.08f || (t > 0.16f && t < 0.3f)) ? 1f : 0.35f;
                    Effects.drawBolt(l, x, y, z, bolts[i], c, a * (1f - t / 0.45f));
                }
                Effects.sparks(l, x, y + 0.2f, z, 10, seed[i], t, 1.4f, c, 2.5f);
            } else {
                Effects.sparks(l, x, y + 0.9f, z, 22, seed[i], t, 2.2f, c, 3f);
            }
        }
    }

    /** Progress 0..1 of effect i, or -1 if inactive. */
    private float progress(int i, long now) {
        if (start[i] == 0L) {
            return -1f;
        }
        float t = (float) (now - start[i]) / LIFETIME_NS;
        if (t >= 1f) {
            start[i] = 0L;
            return -1f;
        }
        return t;
    }
}
