package com.kcvisuals.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProfileShareTest {
    @Test
    void roundTrip() {
        Map<String, String> picks = new LinkedHashMap<>();
        picks.put("sword", "Pack A.zip");
        picks.put("totem", "Pack B");
        String s = ProfileStore.exportString("My PvP", Selection.of(picks));
        assertTrue(!s.contains("\n"), "single line");
        ProfileStore.Shared r = ProfileStore.parseShared("  " + s + "\n");
        assertEquals("My PvP", r.name());
        assertEquals(picks, r.selection().picks());
    }

    @Test
    void rejectsOtherText() {
        assertThrows(IllegalArgumentException.class, () -> ProfileStore.parseShared(""));
        assertThrows(IllegalArgumentException.class, () -> ProfileStore.parseShared("hello"));
        assertThrows(IllegalArgumentException.class, () -> ProfileStore.parseShared("{\"picks\":{}}"));
        assertThrows(IllegalArgumentException.class, () -> ProfileStore.parseShared("[1,2]"));
        assertThrows(IllegalArgumentException.class,
                () -> ProfileStore.parseShared("{\"kind\":\"kcvisuals-profile\",\"picks\":[]}"));
    }

    @Test
    void skipsBadPicksAndCleansName() {
        ProfileStore.Shared r = ProfileStore.parseShared(
                "{\"kind\":\"kcvisuals-profile\",\"name\":\"a/b:c..\",\"picks\":{\"sword\":\"P\",\"x\":3,\"y\":\"\"}}");
        assertEquals("abc", r.name());
        assertEquals(Map.of("sword", "P"), r.selection().picks());
    }

    @Test
    void invalidNameBecomesNull() {
        assertNull(ProfileStore.cleanName("///"));
        assertNull(ProfileStore.cleanName(".."));
        assertEquals(40, ProfileStore.cleanName("x".repeat(80)).length());
    }
}
