package io.github.ike2117.wildycraft.fabric;

import net.fabricmc.loader.api.FabricLoader;

/**
 * The mod does not depend on Fabric API. These checks let the few Fabric API duties it relies on be done by Fabric
 * API when it is installed, and by this mod's own minimal hooks only when it is not, so nothing happens twice.
 */
public final class FabricApiCompat {
    private FabricApiCompat() {
    }

    /** Fabric API's resource loader exposes every mod's {@code assets} and {@code data} as packs. */
    public static boolean providesModResources() {
        FabricLoader loader = FabricLoader.getInstance();
        return loader.isModLoaded("fabric-resource-loader-v0")
                || loader.isModLoaded("fabric-resource-loader-v1");
    }

    /**
     * Fabric API's registry sync keeps built-in registries open through mod initialization and tracks block state ids
     * and block items for content registered later.
     */
    public static boolean providesLateRegistration() {
        return FabricLoader.getInstance().isModLoaded("fabric-registry-sync-v0");
    }
}
