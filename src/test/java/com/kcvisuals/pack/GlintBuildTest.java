package com.kcvisuals.pack;

import static org.junit.jupiter.api.Assertions.*;

import com.kcvisuals.render.glint.GlintTint;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GlintBuildTest {
    static final String ITEM = "textures/misc/enchanted_glint_item.png";
    static final String ARMOR = "textures/misc/enchanted_glint_armor.png";
    static final String MC = "assets/minecraft/";
    static CategoryRegistry reg;

    @BeforeAll
    static void loadRegistry() throws IOException {
        try (InputStream in = GlintBuildTest.class.getResourceAsStream("/assets/kcvisuals/categories.json")) {
            reg = CategoryRegistry.load(in);
        }
    }

    static byte[] png(int argb) throws IOException {
        BufferedImage img = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 2; y++) {
            for (int x = 0; x < 2; x++) {
                img.setRGB(x, y, argb);
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    static int pixel(Path file) throws IOException {
        return ImageIO.read(file.toFile()).getRGB(0, 0);
    }

    static void pack(Path dir, String name, Map<String, byte[]> files) throws IOException {
        Files.createDirectories(dir.resolve("packs"));
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(dir.resolve("packs").resolve(name)))) {
            for (Map.Entry<String, byte[]> e : files.entrySet()) {
                z.putNextEntry(new ZipEntry(e.getKey()));
                z.write(e.getValue());
                z.closeEntry();
            }
        }
    }

    /** Vanilla stand-in: every glint png is white, with a mcmeta. */
    static GlintOptions options(boolean enabled, int rgb) {
        Map<String, byte[]> vanilla = new HashMap<>();
        try {
            vanilla.put(ITEM, png(0xFFFFFFFF));
            vanilla.put(ARMOR, png(0xFFFFFFFF));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        vanilla.put(ITEM + ".mcmeta", "{\"texture\":{\"blur\":true}}".getBytes(StandardCharsets.UTF_8));
        return new GlintOptions(enabled, rgb, vanilla::get);
    }

    PackBuilder.BuildReport build(Path dir, Selection sel, GlintOptions glint) {
        PackIndex idx = PackScanner.scan(dir.resolve("packs"), reg);
        return PackBuilder.build(sel, idx, reg, dir.resolve("out"), glint);
    }

    @Test
    void moduleOffSkipsTheGlintCategory(@TempDir Path dir) throws Exception {
        pack(dir, "A.zip", Map.of(MC + ITEM, png(0xFFFFFFFF)));
        build(dir, Selection.of(Map.of("glint", "A.zip")), GlintOptions.OFF);
        assertFalse(Files.exists(dir.resolve("out/" + MC + ITEM)));
    }

    @Test
    void moduleOnCopiesThePackGlintUntouchedForTheDefaultColour(@TempDir Path dir) throws Exception {
        byte[] original = png(0xFF123456);
        pack(dir, "A.zip", Map.of(MC + ITEM, original));
        build(dir, Selection.of(Map.of("glint", "A.zip")), options(true, GlintTint.VANILLA_RGB));
        assertArrayEquals(original, Files.readAllBytes(dir.resolve("out/" + MC + ITEM)));
        assertFalse(Files.exists(dir.resolve("out/" + MC + ARMOR))); // the default colour writes no vanilla copies
    }

    @Test
    void packGlintIsRecolouredAndMissingFilesComeFromVanilla(@TempDir Path dir) throws Exception {
        pack(dir, "A.zip", Map.of(MC + ITEM, png(0xFFFFFFFF), MC + ITEM + ".mcmeta", "{\"copied\":1}".getBytes(StandardCharsets.UTF_8)));
        build(dir, Selection.of(Map.of("glint", "A.zip")), options(true, 0x00FF00));
        assertEquals(0xFF00FF00, pixel(dir.resolve("out/" + MC + ITEM)));
        assertEquals("{\"copied\":1}", Files.readString(dir.resolve("out/" + MC + ITEM + ".mcmeta"))); // unchanged
        assertEquals(0xFF00FF00, pixel(dir.resolve("out/" + MC + ARMOR))); // not in the pack: vanilla, recoloured
    }

    @Test
    void vanillaPickIsReadFromTheGameAndRecoloured(@TempDir Path dir) throws Exception {
        Files.createDirectories(dir.resolve("packs"));
        PackBuilder.BuildReport r = build(dir, Selection.empty(), options(true, 0xFF0000));
        assertEquals(0xFFFF0000, pixel(dir.resolve("out/" + MC + ITEM)));
        assertEquals(0xFFFF0000, pixel(dir.resolve("out/" + MC + ARMOR)));
        assertEquals("{\"texture\":{\"blur\":true}}", Files.readString(dir.resolve("out/" + MC + ITEM + ".mcmeta")));
        assertEquals(3, r.filesWritten());
    }

    @Test
    void armorLayersNoLongerOwnsTheArmorGlint() {
        assertFalse(reg.get("armor_layers").matches(ARMOR));
        assertTrue(reg.get("glint").matches(ARMOR));
        assertTrue(reg.get("glint").hidden());
    }
}
