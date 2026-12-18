package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.fabric.ModResourcePackSource;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.server.packs.PackType;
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
 * Adds this mod's pack to every pack repository that serves vanilla's built-in pack: the client resource repository
 * and each server data repository. The built-in source's {@link PackType} picks the side, so no client-only class is
 * touched on a dedicated server.
 */
@Mixin(PackRepository.class)
abstract class PackRepositoryMixin {
    @Shadow
    @Final
    @Mutable
    private Set<RepositorySource> sources;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void wildycraft$addModResources(RepositorySource[] repositorySources, CallbackInfo ci) {
        if (!ModResourcePackSource.isNeeded()) {
            return;
        }
        Set<PackType> packTypes = EnumSet.noneOf(PackType.class);
        for (RepositorySource source : repositorySources) {
            if (source instanceof BuiltInPackSourceAccessor builtIn) {
                packTypes.add(builtIn.wildycraft$getPackType());
            }
        }
        if (packTypes.isEmpty()) {
            return;
        }
        Set<RepositorySource> extended = new LinkedHashSet<>(sources);
        for (PackType packType : packTypes) {
            extended.add(new ModResourcePackSource(packType));
        }
        sources = Collections.unmodifiableSet(extended);
    }
}
