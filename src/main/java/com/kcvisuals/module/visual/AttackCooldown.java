package com.kcvisuals.module.visual;

import com.kcvisuals.module.Module;
import com.kcvisuals.module.setting.BoolSetting;
import com.kcvisuals.module.setting.ColorSetting;
import com.kcvisuals.module.setting.ModeSetting;
import com.kcvisuals.module.setting.NumberSetting;
import com.kcvisuals.render.cooldown.CooldownRing;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

/** Restyled attack cooldown indicator at the crosshair. (Round 2; see docs/superpowers/specs/2026-12-03-kc-visuals-neue-features-design.md.) */
public class AttackCooldown extends Module {
    private static AttackCooldown instance;

    public final ModeSetting style = add(new ModeSetting("style", "Style", "Ring", "Ring", "Bar"));
    public final ColorSetting colorStart = add(new ColorSetting("color_start", "Colour (charging)", 0xFFFF4040));
    public final ColorSetting colorEnd = add(new ColorSetting("color_end", "Colour (ready)", 0xFF40FF60));
    public final NumberSetting radius = add(new NumberSetting("radius", "Size", 8, 4, 20, 1));
    public final NumberSetting thickness = add(new NumberSetting("thickness", "Thickness", 2, 1, 5, 0.5));
    public final BoolSetting hideWhenFull = add(new BoolSetting("hide_when_full", "Hide when ready", true));

    public AttackCooldown() {
        super("attack_cooldown", "Attack Cooldown", "Restyled attack cooldown indicator at the crosshair.");
        instance = this;
    }

    /** Time the cooldown became full (frame clock), or -1 while charging. */
    private long fullSinceMs = -1;

    /**
     * Draws the indicator at the screen centre. Called by InGameHudAttackIndicatorMixin from inside vanilla's
     * crosshair rendering, i.e. only when vanilla would draw a crosshair. {@code radius} and {@code thickness} are
     * GUI pixels, rasterised at real screen resolution; {@code radius} is the inner edge of the ring.
     */
    public void draw(DrawContext ctx, float progress) {
        float p = CooldownRing.clamp(progress);
        long now = Util.getMeasuringTimeMs();
        if (p < 1f) {
            fullSinceMs = -1;
        } else if (fullSinceMs < 0) {
            fullSinceMs = now;
        }
        float fade = hideWhenFull.get() ? CooldownRing.fadeAlpha(p, fullSinceMs < 0 ? 0 : now - fullSinceMs) : 1f;
        if (fade <= 0f) {
            return;
        }
        int argb = CooldownRing.color(p, colorStart.get(), colorEnd.get());
        int alpha = Math.round(((argb >>> 24) & 0xFF) * fade);
        if (alpha <= 0) {
            return;
        }
        int fill = (alpha << 24) | (argb & 0xFFFFFF);
        int track = (Math.round(0x50 * fade) << 24);

        float scale = Math.max(1, MinecraftClient.getInstance().getWindow().getScaleFactor());
        int cx = Math.round(ctx.getScaledWindowWidth() * scale / 2f);
        int cy = Math.round(ctx.getScaledWindowHeight() * scale / 2f);
        double th = Math.max(1.0, thickness.get() * scale);
        double r = radius.get() * scale;

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1f / scale, 1f / scale);
        if ("Bar".equals(style.get())) {
            int w = Math.round((float) (2 * r));
            int h = Math.max(1, Math.round((float) th));
            int x0 = cx - w / 2;
            int y0 = cy + Math.round((float) r) + Math.round(4 * scale);
            ctx.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + h + 1, track);
            ctx.fill(x0, y0, x0 + Math.round(w * p), y0 + h, fill);
        } else {
            for (CooldownRing.Run run : CooldownRing.ringRuns(r, th, 1f)) {
                ctx.fill(cx + run.x0(), cy + run.y(), cx + run.x1(), cy + run.y() + 1, track);
            }
            for (CooldownRing.Run run : CooldownRing.ringRuns(r, th, p)) {
                ctx.fill(cx + run.x0(), cy + run.y(), cx + run.x1(), cy + run.y() + 1, fill);
            }
        }
        ctx.getMatrices().popMatrix();
    }

    public static AttackCooldown instance() {
        return instance;
    }

    public static boolean active() {
        return instance != null && instance.enabled();
    }
}
