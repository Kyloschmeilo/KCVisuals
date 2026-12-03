package com.kcvisuals.pack;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GlintMigrationTest {
    @TempDir Path dir;

    /** A profile file as written before the glint category existed (no glintMigrated marker). */
    private void writeOldProfile(String name, String picksJson) throws Exception {
        Files.writeString(dir.resolve(name + ".json"), "{\"version\":1,\"picks\":" + picksJson + "}", StandardCharsets.UTF_8);
    }

    @Test
    void armorLayersPickBecomesGlint() throws Exception {
        writeOldProfile("Old", "{\"armor_layers\":\"A.zip\",\"swords\":\"B.zip\"}");
        ProfileStore.LoadResult r = new ProfileStore(dir).load("Old", ProfileStoreTest.index("A.zip", "B.zip"));
        assertEquals("A.zip", r.selection().packFor("glint"));
        assertEquals("A.zip", r.selection().packFor("armor_layers"));
        assertEquals("B.zip", r.selection().packFor("swords"));
        assertTrue(r.droppedCategories().isEmpty());
    }

    @Test
    void existingGlintPickIsNotOverwritten() throws Exception {
        writeOldProfile("Mixed", "{\"armor_layers\":\"A.zip\",\"glint\":\"B.zip\"}");
        ProfileStore.LoadResult r = new ProfileStore(dir).load("Mixed", ProfileStoreTest.index("A.zip", "B.zip"));
        assertEquals("B.zip", r.selection().packFor("glint"));
    }

    @Test
    void storedGlintPickWithMissingPackIsStillADecision() throws Exception {
        writeOldProfile("Gone", "{\"armor_layers\":\"A.zip\",\"glint\":\"Gone.zip\"}");
        ProfileStore.LoadResult r = new ProfileStore(dir).load("Gone", ProfileStoreTest.index("A.zip"));
        assertNull(r.selection().packFor("glint"));
        assertEquals(java.util.List.of("glint"), r.droppedCategories());
    }

    @Test
    void missingArmorPackAddsNoSecondDroppedEntry() throws Exception {
        writeOldProfile("Lost", "{\"armor_layers\":\"Gone.zip\"}");
        ProfileStore.LoadResult r = new ProfileStore(dir).load("Lost", ProfileStoreTest.index("A.zip"));
        assertNull(r.selection().packFor("glint"));
        assertEquals(java.util.List.of("armor_layers"), r.droppedCategories());
    }

    @Test
    void choosingVanillaGlintSticksAfterSaving() {
        ProfileStore s = new ProfileStore(dir);
        s.save("Mine", Selection.of(Map.of("armor_layers", "A.zip"))); // saved by this version: glint is Vanilla
        ProfileStore.LoadResult r = s.load("Mine", ProfileStoreTest.index("A.zip"));
        assertNull(r.selection().packFor("glint"));
    }

    @Test
    void oldShareStringIsMigratedNewOneIsNot() {
        String old = "{\"kind\":\"kcvisuals-profile\",\"version\":1,\"name\":\"X\",\"picks\":{\"armor_layers\":\"A.zip\"}}";
        assertEquals("A.zip", ProfileStore.parseShared(old).selection().packFor("glint"));
        String exported = ProfileStore.exportString("X", Selection.of(Map.of("armor_layers", "A.zip")));
        assertNull(ProfileStore.parseShared(exported).selection().packFor("glint"));
    }
}
