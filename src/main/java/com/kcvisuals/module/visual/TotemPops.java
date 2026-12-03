package com.kcvisuals.module.visual;

import com.kcvisuals.KCVisuals;
import com.kcvisuals.module.Module;
import com.kcvisuals.module.setting.BoolSetting;
import com.kcvisuals.module.setting.ColorSetting;
import com.kcvisuals.render.Effects;
import com.kcvisuals.render.Shapes;
import com.kcvisuals.render.WorldRender;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Ring, sparks and a pop counter when a player uses a totem of undying. Driven by the totem status the server already
 * sends to every client tracking that player (the same event that plays the vanilla totem particles). Depth tested,
 * so nothing shows through walls. The counter resets when that player dies or you change world.
 */
public class TotemPops extends Module implements WorldRender.Renderer, WorldRender.Ticker {
    public static final int MAX_EFFECTS = 16;
    private static final long LIFETIME_NS = 1_500_000_000L;
    public static final int GOLD = 0xFFFFC83D;

    public final ColorSetting color = add(new ColorSetting("color", "Color", GOLD));
    public final BoolSetting counter = add(new BoolSetting("counter", "Pop counter", true));
    public final BoolSetting self = add(new BoolSetting("self", "Include yourself", false));

    /** Entity id → totems popped since its last death. */
    private final Int2IntOpenHashMap pops = new Int2IntOpenHashMap();
    private final int[] owner = new int[MAX_EFFECTS], seed = new int[MAX_EFFECTS];
    private final double[] ex = new double[MAX_EFFECTS], ey = new double[MAX_EFFECTS], ez = new double[MAX_EFFECTS];
    private final float[] eh = new float[MAX_EFFECTS];
    private final long[] start = new long[MAX_EFFECTS];
    private final String[] label = new String[MAX_EFFECTS];
    private int next;
    private Object lastWorld;

    public TotemPops() {
        super("totem_pops", "Totem Pops", "Ring, sparks and a counter when a player pops a totem.");
    }

    /** Called from the network handler (client thread) for every totem status. */
    public static void onTotemPop(Entity entity) {
        TotemPops m = KCVisuals.modules().get(TotemPops.class);
        if (m != null && m.enabled()) {
            m.pop(entity);
        }
    }

    private void pop(Entity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!(e instanceof PlayerEntity) || (e == mc.player && !self.get())) {
            return;
        }
        int n = pops.addTo(e.getId(), 1) + 1;
        int i = next;
        next = (next + 1) % MAX_EFFECTS;
        owner[i] = e.getId();
        label[i] = n == 1 ? "1 pop" : n + " pops";
        ex[i] = e.getX();
        ey[i] = e.getY();
        ez[i] = e.getZ();
        eh[i] = e.getHeight();
        seed[i] = e.getId() * 31 + n;
        start[i] = System.nanoTime();
    }

    @Override
    public void onDisable() {
        pops.clear();
        java.util.Arrays.fill(start, 0L);
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (mc.world != lastWorld) {
            lastWorld = mc.world;
            onDisable();
        }
        if (mc.world == null || pops.isEmpty()) {
            return;
        }
        ObjectIterator<Int2IntMap.Entry> it = pops.int2IntEntrySet().iterator();
        while (it.hasNext()) {
            Entity e = mc.world.getEntityById(it.next().getIntKey());
            if (e instanceof LivingEntity le && le.isDead()) {
                it.remove();
            }
        }
    }

    @Override
    public void renderWorld(WorldRender.Frame f) {
        long now = System.nanoTime();
        int c = color.get();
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
            float e = Effects.easeOut(Math.min(1f, t * 1.6f));
            float r = 0.4f + e * 1.3f;
            Shapes.ring(q, x, y + 0.03f, z, r * 0.75f, r, c, 0xFF63E66B, 0.85f * (1f - t), 0f);
            // second ring rising along the body
            float ry = y + eh[i] * Math.min(1f, t * 1.4f);
            float rr = 0.55f * (1f - 0.4f * t);
            Shapes.ring(q, x, ry, z, rr * 0.8f, rr, c, c, 0.7f * (1f - t), 0f);
        }
        if (q == null) {
            return;
        }
        VertexConsumer l = f.consumers.getBuffer(Shapes.lines());
        for (int i = 0; i < MAX_EFFECTS; i++) {
            float t = progress(i, now);
            if (t >= 0f) {
                Effects.sparks(l, f.rx(ex[i]), f.ry(ey[i]) + eh[i] * 0.6f, f.rz(ez[i]), 14, seed[i], Math.min(1f, t * 1.5f),
                        1.6f, c, 2.5f);
            }
        }
        if (counter.get()) {
            drawLabels(f, now, c);
        }
    }

    private void drawLabels(WorldRender.Frame f, long now, int c) {
        TextRenderer tr = f.mc.textRenderer;
        MatrixStack m = f.matrices;
        for (int i = 0; i < MAX_EFFECTS; i++) {
            float t = progress(i, now);
            // only the newest pop of a player shows its counter
            if (t < 0f || newer(i, now)) {
                continue;
            }
            Entity e = f.mc.world.getEntityById(owner[i]);
            double bx = e != null ? e.getLerpedPos(f.tickDelta).x : ex[i];
            double by = e != null ? e.getLerpedPos(f.tickDelta).y : ey[i];
            double bz = e != null ? e.getLerpedPos(f.tickDelta).z : ez[i];
            float x = f.rx(bx), y = f.ry(by) + eh[i] + 0.75f + 0.3f * Effects.easeOut(t), z = f.rz(bz);
            float alpha = t < 0.75f ? 1f : 1f - (t - 0.75f) / 0.25f;
            if (alpha < 0.05f) {
                continue;
            }
            float pop = t < 0.12f ? 0.6f + 0.4f * (t / 0.12f) : 1f;
            float scale = 0.028f * pop;
            m.push();
            m.translate(x, y, z);
            m.multiply(f.mc.gameRenderer.getCamera().getRotation());
            m.scale(scale, -scale, scale);
            String s = label[i];
            float w = tr.getWidth(s);
            tr.draw(s, -w / 2f, 0f, Shapes.alpha(c, alpha), true, m.peek().getPositionMatrix(), f.consumers,
                    TextRenderer.TextLayerType.NORMAL, Shapes.alpha(0x99000000, alpha), LightmapTextureManager.MAX_LIGHT_COORDINATE);
            m.pop();
        }
    }

    /** Whether a later, still running effect of the same player exists. */
    private boolean newer(int i, long now) {
        for (int k = 0; k < MAX_EFFECTS; k++) {
            if (k != i && owner[k] == owner[i] && start[k] > start[i] && progress(k, now) >= 0f) {
                return true;
            }
        }
        return false;
    }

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
