package com.kcvisuals.mixin;

import com.kcvisuals.KCVisuals;
import com.kcvisuals.pack.GeneratedPackProvider;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric API 0.141.6 only offers built-in packs shipped inside a mod jar, so the generated folder pack is added here:
 * to the client's resource pack manager (recognised by its vanilla default-pack provider) only, never to data packs.
 */
@Mixin(PackRepository.class)
public abstract class ResourcePackManagerMixin {
    @Shadow
    @Final
    @Mutable
    private Set<RepositorySource> sources;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void kcvisuals$addGeneratedPack(RepositorySource[] given, CallbackInfo ci) {
        boolean client = false;
        for (RepositorySource p : given) {
            if (p instanceof ClientPackSource) {
                client = true;
                break;
            }
        }
        if (client) {
            this.sources = new LinkedHashSet<>(this.sources);
            this.sources.add(new GeneratedPackProvider(
                    () -> KCVisuals.pathsOrDefault().generatedPack()));
        }
    }
}
