package com.kcvisuals.hud;

import com.kcvisuals.gui.Theme;
import com.kcvisuals.gui.widget.Draw;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;

/** XYZ of the player plus the facing direction. */
public final class Coordinates extends HudElement {
    private static final int H = 26;

    public Coordinates() {
        super("coords", "Coordinates", "XYZ and facing direction");
    }

    private String xyz = "";
    private String facing = "";
    private int width;
    private boolean shown;

    @Override
    public void prepare(boolean preview) {
        PlayerEntity p = mc().player;
        // reduced debug info (servers hiding coordinates) must be respected outside the editor preview
        shown = preview || (p != null && !mc().player.hasReducedDebugInfo());
        if (!shown) {
            return;
        }
        xyz = preview ? "X 128.5   Y 64.0   Z -312.2" : buildXyz(p);
        facing = preview ? "Facing: North (-Z)" : buildFacing(p);
        width = 10 + Math.max(Draw.font().getWidth(xyz), Draw.font().getWidth(facing)) + 6;
    }

    @Override
    public boolean visible(boolean preview) {
        return shown;
    }

    private static String buildXyz(PlayerEntity p) {
        if (p == null) {
            return "X 128.5   Y 64.0   Z -312.2";
        }
        return String.format(Locale.ROOT, "X %.1f   Y %.1f   Z %.1f", p.getX(), p.getY(), p.getZ());
    }

    private static String buildFacing(PlayerEntity p) {
        if (p == null) {
            return "Facing: North (-Z)";
        }
        String dir = switch (p.getHorizontalFacing()) {
            case NORTH -> "North (-Z)";
            case SOUTH -> "South (+Z)";
            case EAST -> "East (+X)";
            case WEST -> "West (-X)";
            default -> "";
        };
        return "Facing: " + dir;
    }

    @Override
    public int width(boolean preview) {
        return width;
    }

    @Override
    public int height(boolean preview) {
        return H;
    }

    @Override
    public void render(DrawContext ctx, int x, int y, boolean preview) {
        HudStyle.panel(ctx, x, y, width, H);
        HudStyle.accentBar(ctx, x, y, H);
        Draw.text(ctx, xyz, x + 10, y + 4, Theme.TEXT);
        Draw.text(ctx, facing, x + 10, y + 14, Theme.TEXT_DIM);
    }
}
