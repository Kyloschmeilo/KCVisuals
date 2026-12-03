package com.kcvisuals.render.glint;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class GlintTintTest {
    @Test
    void whiteTakesTheTintColour() {
        int[] px = {0xFFFFFFFF};
        GlintTint.tint(px, 0x8040CC);
        assertEquals(0xFF8040CC, px[0]);
    }

    @Test
    void alphaIsPreserved() {
        int[] px = {0x80FFFFFF};
        GlintTint.tint(px, 0x8040CC);
        assertEquals(0x808040CC, px[0]);
    }

    @Test
    void blackStaysBlack() {
        int[] px = {0xFF000000};
        GlintTint.tint(px, 0x8040CC);
        assertEquals(0xFF000000, px[0]);
    }

    @Test
    void vanillaColourLeavesPixelsAlone() {
        int[] px = {0xFF582A8F, 0x80102030};
        int[] copy = px.clone();
        GlintTint.recolor(px, 0xFF8040CC);
        assertArrayEquals(copy, px);
    }

    @Test
    void recolorReachesOtherHuesFromPurpleBase() {
        int[] px = {0xFF582A8F, 0xFF301050};
        GlintTint.recolor(px, 0xFF00FF00);
        assertEquals(0xFF008F00, px[0]); // keeps the pixel's brightness (0x8F), new hue
        assertEquals(0xFF005000, px[1]);
    }

    @Test
    void normaliseKeepsHue() {
        assertEquals(0xA050FF, GlintTint.normalise(0x8040CC));
        assertEquals(0xFF0000, GlintTint.normalise(0x400000));
        assertEquals(0, GlintTint.normalise(0));
    }

    @Test
    void everyFrameOfAnAnimatedStripIsTinted() throws Exception {
        BufferedImage strip = new BufferedImage(2, 4, BufferedImage.TYPE_INT_ARGB); // two 2x2 frames
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 2; x++) {
                strip.setRGB(x, y, 0xFFFFFFFF);
            }
        }
        ByteArrayOutputStream in = new ByteArrayOutputStream();
        ImageIO.write(strip, "png", in);
        byte[] out = GlintTint.recolorPng(in.toByteArray(), 0x00FF00);
        BufferedImage res = ImageIO.read(new ByteArrayInputStream(out));
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 2; x++) {
                assertEquals(0xFF00FF00, res.getRGB(x, y));
            }
        }
    }

    @Test
    void garbageIsReportedAsNull() {
        assertNull(GlintTint.recolorPng(new byte[] {1, 2, 3}, 0x00FF00));
    }
}
