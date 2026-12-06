package com.kcvisuals.pack;

import com.kcvisuals.KCPaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Offers the generated folder ({@link KCPaths#generatedPack()}) to the client resource pack manager. */
public final class GeneratedPackProvider implements RepositorySource {
    public static final String PACK_ID = "kcvisuals:custom";
    private static final Logger LOGGER = LoggerFactory.getLogger("KC Visuals");
    private static final PackSelectionConfig POSITION =
            new PackSelectionConfig(false, Pack.Position.TOP, false);

    private final Supplier<Path> dir;

    public GeneratedPackProvider(Supplier<Path> dir) {
        this.dir = dir;
    }

    @Override
    public void loadPacks(Consumer<Pack> adder) {
        Path path = dir.get();
        if (path == null) {
            return;
        }
        try {
            if (!Files.isRegularFile(path.resolve("pack.mcmeta"))) {
                PackBuilder.writeMcmeta(path);
            }
        } catch (IOException e) {
            LOGGER.error("Cannot prepare generated pack at {}", path, e);
            return;
        }
        PackLocationInfo info = new PackLocationInfo(
                PACK_ID, Component.literal(KCPaths.CUSTOM_PACK_NAME), PackSource.DEFAULT, Optional.empty());
        Pack profile = Pack.readMetaAndCreate(
                info, new PathPackResources.PathResourcesSupplier(path), PackType.CLIENT_RESOURCES, POSITION);
        if (profile == null) {
            LOGGER.error("Generated pack at {} has unreadable metadata", path);
            return;
        }
        adder.accept(profile);
    }
}
