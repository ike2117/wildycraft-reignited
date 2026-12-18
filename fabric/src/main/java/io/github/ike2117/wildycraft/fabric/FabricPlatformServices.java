package io.github.ike2117.wildycraft.fabric;

import io.github.ike2117.wildycraft.platform.PlatformServices;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricPlatformServices implements PlatformServices {
    @Override
    public String loaderName() {
        return "Fabric";
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }
}
