package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.platform.PlatformServices;
import net.neoforged.fml.loading.FMLLoader;

public final class NeoForgePlatformServices implements PlatformServices {
    @Override
    public String loaderName() {
        return "NeoForge";
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        //? if >=26.1 {
        return !FMLLoader.getCurrent().isProduction();
        //?} else {
        /*return !FMLLoader.isProduction();
        *///?}
    }
}
