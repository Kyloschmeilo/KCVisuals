package com.kcvisuals.pack;

import com.kcvisuals.module.visual.EnchantGlint;
import com.kcvisuals.render.glint.GlintTint;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.Function;

/**
 * What {@link PackBuilder} needs from the Enchant Glint module, passed in so the build itself stays pure.
 *
 * @param enabled module on; when off the {@code glint} category is skipped and the glint stays vanilla
 * @param rgb tint colour (0xRRGGBB)
 * @param vanilla reads a file of the game's own assets by path relative to {@code assets/minecraft/} (null if absent)
 */
public record GlintOptions(boolean enabled, int rgb, Function<String, byte[]> vanilla) {
    public static final GlintOptions OFF = new GlintOptions(false, GlintTint.VANILLA_RGB, path -> null);

    /** True when the built pack must recolour glint textures (module on and a non-default colour). */
    public boolean recolors() {
        return enabled && !GlintTint.isVanilla(rgb);
    }

    /** Part of the pack stamp, so a changed module state or colour rebuilds the pack at the next launch. */
    public String stampSalt() {
        return enabled ? "glint:" + Integer.toHexString(rgb & 0xFFFFFF) : "glint:off";
    }

    /** The module's current state, with vanilla textures read from the game's default resource pack. */
    public static GlintOptions current() {
        EnchantGlint m = EnchantGlint.instance();
        if (m == null || !m.enabled()) {
            return OFF;
        }
        return new GlintOptions(true, m.color.get() & 0xFFFFFF, GlintOptions::readVanilla);
    }

    private static byte[] readVanilla(String path) {
        try {
            var pack = net.minecraft.client.Minecraft.getInstance().getVanillaPackResources().fullResources();
            var supplier = pack.getResource(net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                    net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft", path));
            if (supplier == null) {
                return null;
            }
            try (InputStream in = supplier.get()) {
                return in.readAllBytes();
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
