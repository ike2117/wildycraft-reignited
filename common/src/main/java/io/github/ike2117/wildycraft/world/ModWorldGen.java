package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.platform.PlatformServices;

public final class ModWorldGen {
    private ModWorldGen() {
    }

    public static void register() {
        PlatformServices.INSTANCE.registerBiomeSource(GielinorBiomeSource.CODEC);
        PlatformServices.INSTANCE.registerChunkGenerator(GielinorChunkGenerator.CODEC);
    }
}
