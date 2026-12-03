package com.kcvisuals.hud;

import com.kcvisuals.gui.Theme;
import com.kcvisuals.gui.widget.Draw;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Util;

/**
 * Hits in a row without taking damage. A hit counts when you attack a living entity that is not in its hurt
 * cooldown (a hit during the cooldown deals no damage). Shown only while a combo is running.
 */
public final class ComboCounter extends HudElement {
    private static final int H = 24;
    private final ComboTracker tracker = new ComboTracker();
    private int lastHurtTime;
    private int combo;
    private float flash;
    private String main = "", sub = "";

    public ComboCounter() {
        super("combo", "Combo Counter", "Hits in a row without taking damage");
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (enabled() && world.isClient() && player == MinecraftClient.getInstance().player
                    && entity instanceof LivingEntity le && le.isAlive() && le.hurtTime == 0) {
                tracker.hit(Util.getMeasuringTimeMs());
                flash = 1f;
            }
            return ActionResult.PASS;
        });
    }

    @Override
    public void prepare(boolean preview) {
        long now = Util.getMeasuringTimeMs();
        PlayerEntity p = mc().player;
        if (p != null) {
            if (p.hurtTime > lastHurtTime) {
                tracker.hurt();
            }
            lastHurtTime = p.hurtTime;
        }
        combo = preview ? 7 : tracker.combo(now);
        main = combo + " Combo";
        sub = "Best " + (preview ? 12 : tracker.best());
        flash = Draw.approach(flash, 0f);
    }

    @Override
    public void reset() {
        tracker.reset();
        lastHurtTime = 0;
    }

    @Override
    public boolean visible(boolean preview) {
        return preview || combo > 0;
    }

    @Override
    public int width(boolean preview) {
        return 16 + Draw.font().getWidth(main) + 10 + Draw.font().getWidth(sub) + 8;
    }

    @Override
    public int height(boolean preview) {
        return H;
    }

    @Override
    public void render(DrawContext ctx, int x, int y, boolean preview) {
        int w = width(preview);
        HudStyle.panel(ctx, x, y, w, H);
        if (flash > 0.01f) {
            Draw.roundRect(ctx, x, y, w, H, 4, Theme.withAlpha(Theme.ACCENT, 0.35f * flash));
        }
        HudStyle.accentBar(ctx, x + 2, y + 2, H - 4);
        int ty = y + (H - 8) / 2 + 1;
        Draw.text(ctx, main, x + 12, ty, Theme.mix(Theme.ACCENT, 0xFFFFFFFF, 0.25f + 0.75f * flash));
        Draw.text(ctx, sub, x + 12 + Draw.font().getWidth(main) + 10, ty, Theme.TEXT_FAINT);
    }
}
