package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.platform.PlatformServices;
import net.minecraftforge.fml.loading.FMLLoader;

public final class ForgePlatformServices implements PlatformServices {
    @Override
    public String loaderName() {
        return "Forge";
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLLoader.isProduction();
    }
}
