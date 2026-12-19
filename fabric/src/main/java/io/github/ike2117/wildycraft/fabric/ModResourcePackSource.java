package io.github.ike2117.wildycraft.fabric;

import io.github.ike2117.wildycraft.WildycraftMod;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
//? if >=1.20.5 {
import java.util.Optional;
//?}
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.network.chat.Component;
//? if >=1.20.5 {
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
//?} else {
/*import net.minecraft.SharedConstants;
*///?}
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
//? if >=1.20.5 {
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.server.packs.repository.PackCompatibility;
//?}
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.world.flag.FeatureFlagSet;

/**
 * Exposes this mod's own {@code assets} or {@code data} as a built-in, always-enabled pack.
 *
 * <p>Fabric Loader on its own does not turn mod jars into resource or data packs; Fabric API's resource loader does.
 * This source is added by {@code PackRepositoryMixin} only when that module is absent, so the mod's resources load
 * exactly once with or without Fabric API, on the client and on a dedicated server.
 */
public final class ModResourcePackSource implements RepositorySource {
    private final PackType packType;

    public ModResourcePackSource(PackType packType) {
        this.packType = packType;
    }

    public static boolean isNeeded() {
        return !FabricApiCompat.providesModResources();
    }

    @Override
    public void loadPacks(Consumer<Pack> consumer) {
        ModContainer mod = FabricLoader.getInstance().getModContainer(WildycraftMod.MOD_ID).orElseThrow();
        Component title = Component.literal(mod.getMetadata().getName());
        // Production jars have a single root; development runs may split classes and resources across several.
        List<Path> roots = mod.getRootPaths().stream()
                .filter(root -> Files.isDirectory(root.resolve(packType.getDirectory())))
                .toList();
        String version = mod.getMetadata().getVersion().getFriendlyString();
        for (int i = 0; i < roots.size(); i++) {
            String id = i == 0 ? WildycraftMod.MOD_ID : WildycraftMod.MOD_ID + "_" + i;
            consumer.accept(createPack(id, title, version, roots.get(i)));
        }
    }

    private Pack createPack(String id, Component title, String version, Path root) {
        // Keep the required pack at the bottom so user packs can override its textures.
        //? if >=1.20.5 {
        // Supplying KnownPack marks dynamic registry entries (such as damage types) as stable instead of experimental.
        return new Pack(
                new PackLocationInfo(id, title, PackSource.BUILT_IN,
                        Optional.of(new KnownPack(WildycraftMod.MOD_ID, id, version))),
                new PathPackResources.PathResourcesSupplier(root),
                new Pack.Metadata(title, PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of()),
                new PackSelectionConfig(true, Pack.Position.BOTTOM, false)
        );
        //?} else {
        /*return Pack.create(
                id,
                title,
                true,
                name -> new PathPackResources(name, root, true),
                new Pack.Info(title, SharedConstants.getCurrentVersion().getPackVersion(packType), FeatureFlagSet.of()),
                packType,
                Pack.Position.BOTTOM,
                false,
                PackSource.BUILT_IN
        );
        *///?}
    }
}
