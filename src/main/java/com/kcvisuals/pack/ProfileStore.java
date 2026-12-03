package com.kcvisuals.pack;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Named selections stored as one JSON file each, plus the active profile name. Pure Java, no Minecraft types. */
public final class ProfileStore {
    public static final String DEFAULT = "Standard";
    private static final Logger LOG = LoggerFactory.getLogger("KC Visuals");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String INVALID_CHARS = "/\\:*?\"<>|";

    public record LoadResult(Selection selection, List<String> droppedCategories) {}

    private final Path dir;

    public ProfileStore(Path dir) {
        this.dir = dir;
    }

    public List<String> list() {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> s = Files.list(dir)) {
            List<String> names = new ArrayList<>();
            s.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".json"))
                    .forEach(n -> names.add(n.substring(0, n.length() - 5)));
            Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
            return names;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Loads a profile; a missing or corrupt file yields an empty selection. Picks of packs not in the index are dropped. */
    public LoadResult load(String name, PackIndex idx) {
        Path file = file(name);
        Map<String, String> picks = new LinkedHashMap<>();
        boolean glintMigrated = true;
        if (Files.isRegularFile(file)) {
            try {
                JsonElement root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
                glintMigrated = root.getAsJsonObject().has(GLINT_MIGRATED);
                JsonObject p = root.getAsJsonObject().getAsJsonObject("picks");
                if (p != null) {
                    for (Map.Entry<String, JsonElement> e : p.entrySet()) {
                        picks.put(e.getKey(), e.getValue().getAsString());
                    }
                }
            } catch (Exception e) {
                LOG.error("Profile '{}' is corrupt, treating it as empty", name, e);
                picks.clear();
            }
        }
        Map<String, String> kept = new LinkedHashMap<>();
        List<String> dropped = new ArrayList<>();
        for (Map.Entry<String, String> e : picks.entrySet()) {
            if (idx.packs().containsKey(e.getValue())) {
                kept.put(e.getKey(), e.getValue());
            } else {
                dropped.add(e.getKey());
            }
        }
        Selection sel = Selection.of(kept);
        // A stored glint pick, even one whose pack is gone, counts as a decision; only then is nothing migrated.
        return new LoadResult(glintMigrated || picks.containsKey(Category.GLINT_ID) ? sel : migrateGlint(sel), dropped);
    }

    /** Marker written by {@link #save} and {@link #exportString}: the picks already know about the glint category. */
    private static final String GLINT_MIGRATED = "glintMigrated";

    /**
     * Profiles from before the glint category existed took their glint from the {@code armor_layers} pack: that pack
     * becomes the {@code glint} pick, so nobody silently loses their glint. An existing glint pick is never replaced.
     */
    static Selection migrateGlint(Selection sel) {
        String armor = sel.packFor("armor_layers");
        return armor != null && sel.packFor(Category.GLINT_ID) == null ? sel.with(Category.GLINT_ID, armor) : sel;
    }

    public void save(String name, Selection selection) {
        Path file = file(name);
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        root.addProperty(GLINT_MIGRATED, true);
        JsonObject p = new JsonObject();
        selection.picks().forEach(p::addProperty);
        root.add("picks", p);
        writeAtomic(file, GSON.toJson(root));
    }

    public void duplicate(String from, String to) {
        Path src = file(from);
        Path dst = file(to);
        try {
            writeAtomic(dst, Files.readString(src, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** A profile read from a share string. */
    public record Shared(String name, Selection selection) {}

    private static final String SHARE_KIND = "kcvisuals-profile";
    private static final int MAX_SHARE_CHARS = 64 * 1024;
    private static final int MAX_SHARE_PICKS = 512;

    /** One-line JSON for the clipboard: name and picks (category id → pack id). */
    public static String exportString(String name, Selection selection) {
        JsonObject root = new JsonObject();
        root.addProperty("kind", SHARE_KIND);
        root.addProperty("version", 1);
        root.addProperty(GLINT_MIGRATED, true);
        root.addProperty("name", name);
        JsonObject p = new JsonObject();
        selection.picks().forEach(p::addProperty);
        root.add("picks", p);
        return new Gson().toJson(root);
    }

    /**
     * Parses a share string from {@link #exportString}. Throws IllegalArgumentException if the text is not a KC
     * Visuals profile. Non-string picks are skipped; the name is cleaned so it is a valid profile name (or null).
     */
    public static Shared parseShared(String text) {
        if (text == null || text.isBlank() || text.length() > MAX_SHARE_CHARS) {
            throw new IllegalArgumentException("not a profile");
        }
        JsonObject root;
        try {
            JsonElement e = JsonParser.parseString(text.strip());
            root = e.isJsonObject() ? e.getAsJsonObject() : null;
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("not a profile", e);
        }
        if (root == null || !root.has("kind") || !root.get("kind").isJsonPrimitive()
                || !SHARE_KIND.equals(root.get("kind").getAsString())
                || !root.has("picks") || !root.get("picks").isJsonObject()) {
            throw new IllegalArgumentException("not a profile");
        }
        Map<String, String> picks = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("picks").entrySet()) {
            JsonElement v = e.getValue();
            if (picks.size() < MAX_SHARE_PICKS && v.isJsonPrimitive() && v.getAsJsonPrimitive().isString()
                    && !e.getKey().isBlank() && !v.getAsString().isBlank()) {
                picks.put(e.getKey(), v.getAsString());
            }
        }
        String name = null;
        JsonElement n = root.get("name");
        if (n != null && n.isJsonPrimitive() && n.getAsJsonPrimitive().isString()) {
            name = cleanName(n.getAsString());
        }
        Selection shared = Selection.of(picks);
        return new Shared(name, root.has(GLINT_MIGRATED) || picks.containsKey(Category.GLINT_ID) ? shared : migrateGlint(shared));
    }

    /** Removes characters not allowed in profile names; null if nothing valid remains. */
    static String cleanName(String raw) {
        StringBuilder b = new StringBuilder();
        for (char c : raw.toCharArray()) {
            if (INVALID_CHARS.indexOf(c) < 0 && c >= 32) {
                b.append(c);
            }
        }
        String s = b.toString().strip();
        while (s.endsWith(".")) {
            s = s.substring(0, s.length() - 1).strip();
        }
        if (s.length() > 40) {
            s = s.substring(0, 40).strip();
        }
        return s.isEmpty() || s.equals("..") ? null : s;
    }

    public void delete(String name) {
        try {
            Files.deleteIfExists(file(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String active() {
        Path f = dir.resolve("_active.txt");
        try {
            if (Files.isRegularFile(f)) {
                String s = Files.readString(f, StandardCharsets.UTF_8).trim();
                if (!s.isEmpty()) {
                    return s;
                }
            }
        } catch (IOException e) {
            LOG.warn("Could not read active profile", e);
        }
        return DEFAULT;
    }

    public void setActive(String name) {
        checkName(name);
        writeAtomic(dir.resolve("_active.txt"), name);
    }

    private Path file(String name) {
        checkName(name);
        return dir.resolve(name + ".json");
    }

    static void checkName(String name) {
        if (name == null || name.isBlank() || !name.equals(name.strip()) || name.equals(".") || name.equals("..")
                || name.endsWith(".")) {
            throw new IllegalArgumentException("Invalid profile name: '" + name + "'");
        }
        for (char c : name.toCharArray()) {
            if (INVALID_CHARS.indexOf(c) >= 0 || c < 32) {
                throw new IllegalArgumentException("Invalid character in profile name: '" + name + "'");
            }
        }
    }

    private void writeAtomic(Path target, String content) {
        try {
            Files.createDirectories(dir);
            Path tmp = Files.createTempFile(dir, "tmp", ".part");
            Files.writeString(tmp, content, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
