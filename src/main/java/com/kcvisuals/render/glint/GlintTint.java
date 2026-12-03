package com.kcvisuals.render.glint;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Recolours glint textures. Pure Java (no Minecraft types). The work is per pixel, so every frame of an animated
 * strip is treated the same way and the {@code .mcmeta} stays valid.
 */
public final class GlintTint {
    /** The module's default colour; it means "keep the texture as it is", so the default looks like vanilla. */
    public static final int VANILLA_RGB = 0x8040CC;

    private GlintTint() {}

    /** Multiplies the RGB channels of every pixel by {@code rgb} (0xRRGGBB, alpha bits ignored); alpha is kept. */
    public static void tint(int[] argb, int rgb) {
        int tr = (rgb >> 16) & 0xFF;
        int tg = (rgb >> 8) & 0xFF;
        int tb = rgb & 0xFF;
        for (int i = 0; i < argb.length; i++) {
            int p = argb[i];
            int r = mul((p >> 16) & 0xFF, tr);
            int g = mul((p >> 8) & 0xFF, tg);
            int b = mul(p & 0xFF, tb);
            argb[i] = (p & 0xFF000000) | (r << 16) | (g << 8) | b;
        }
    }

    private static int mul(int a, int b) {
        return (a * b + 127) / 255;
    }

    /**
     * Replaces every pixel by a grey of the same brightness (its brightest channel; alpha is kept). The vanilla glint
     * is already purple, so a plain multiply could never reach other hues; this gives the tint a neutral base that
     * keeps the texture's own brightness (the armor glint is much dimmer than the item glint).
     */
    public static void greyscale(int[] argb) {
        for (int i = 0; i < argb.length; i++) {
            int p = argb[i];
            int v = Math.max((p >> 16) & 0xFF, Math.max((p >> 8) & 0xFF, p & 0xFF));
            argb[i] = (p & 0xFF000000) | (v << 16) | (v << 8) | v;
        }
    }

    /** Scales a colour so its brightest channel is 255, keeping the hue (black stays black). */
    public static int normalise(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int m = Math.max(r, Math.max(g, b));
        if (m == 0) {
            return 0;
        }
        return ((r * 255 / m) << 16) | ((g * 255 / m) << 8) | (b * 255 / m);
    }

    /** True when {@code rgb} leaves the textures unchanged (the module's default colour). */
    public static boolean isVanilla(int rgb) {
        return (rgb & 0xFFFFFF) == VANILLA_RGB;
    }

    /** Recolours the pixels: nothing for the vanilla colour, otherwise grey base times the normalised colour. */
    public static void recolor(int[] argb, int rgb) {
        if (isVanilla(rgb)) {
            return;
        }
        greyscale(argb);
        tint(argb, normalise(rgb & 0xFFFFFF));
    }

    /**
     * Decodes a PNG, recolours it and encodes it again. Returns the original bytes for the vanilla colour and null
     * when the data is not a readable PNG.
     */
    public static byte[] recolorPng(byte[] png, int rgb) {
        if (isVanilla(rgb)) {
            return png;
        }
        try {
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(png));
            if (src == null) {
                return null;
            }
            int w = src.getWidth();
            int h = src.getHeight();
            int[] px = src.getRGB(0, 0, w, h, null, 0, w);
            recolor(px, rgb);
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            out.setRGB(0, 0, w, h, px, 0, w);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(out, "png", bytes);
            return bytes.toByteArray();
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
