package com.kcvisuals.hud;

import com.kcvisuals.gui.Theme;
import com.kcvisuals.gui.widget.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;

/** "KC Visuals 1.0.0 | name | fps | ping | server" strip with an accent bar. */
public final class Watermark extends HudElement {
    private static final int H = 16;

    public Watermark() {
        super("watermark", "Watermark", "Name, FPS, ping and server");
    }

    private static final String TITLE = "KC Visuals " + version();

    private static String version() {
        return com.kcvisuals.KCVisuals.version();
    }

    private String rest = "";
    private int width;

    @Override
    public void prepare(boolean preview) {
        rest = buildRest();
        width = 10 + Draw.font().width(TITLE + rest) + 6;
    }

    private String buildRest() {
        Minecraft mc = mc();
        String name = mc.getUser() != null ? mc.getUser().getName() : "Players";
        return " | " + name + " | " + mc.getFps() + " FPS | " + ping() + " ms | " + server();
    }

    static int ping() {
        Minecraft mc = mc();
        if (mc.player != null && mc.getConnection() != null) {
            PlayerInfo e = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (e != null) {
                return e.getLatency();
            }
        }
        return 0;
    }

    static String server() {
        Minecraft mc = mc();
        ServerData info = mc.getCurrentServer();
        if (info != null) {
            String n = info.name != null && !info.name.isBlank() ? info.name : info.ip;
            return n == null ? "Server" : n;
        }
        return mc.isLocalServer() || mc.level == null ? "Singleplayer" : "Server";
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
    public void render(GuiGraphicsExtractor ctx, int x, int y, boolean preview) {
        int w = width;
        HudStyle.panel(ctx, x, y, w, H);
        HudStyle.accentBar(ctx, x, y, H);
        int ty = y + (H - 8) / 2 + 1;
        int tx = x + 10;
        Draw.text(ctx, TITLE, tx, ty, Theme.ACCENT);
        Draw.text(ctx, rest, tx + Draw.font().width(TITLE), ty, Theme.TEXT);
    }
}
