package com.kcvisuals.hud;

import com.kcvisuals.gui.KCScreen;
import com.kcvisuals.gui.hud.HudEditorScreen;
import com.kcvisuals.gui.widget.Draw;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

/** Hooks the HUD into the Fabric HudElementRegistry (drawn above the vanilla layers). */
public final class HudRenderer {
    private HudRenderer() {}

    public static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("kcvisuals", "hud"), (ctx, tick) -> render(ctx));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            HudManager.get().resetAll();
        });
    }

    private static void render(GuiGraphicsExtractor ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gui.hud.isHidden()) {
            return;
        }
        if (mc.gui.screen() instanceof KCScreen || mc.gui.screen() instanceof HudEditorScreen) {
            return;
        }
        Draw.beginFrame();
        Keystrokes.poll();
        HudManager.get().renderAll(ctx, ctx.guiWidth(), ctx.guiHeight(), false);
    }
}
