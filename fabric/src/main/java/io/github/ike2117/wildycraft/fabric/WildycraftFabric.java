package io.github.ike2117.wildycraft.fabric;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.fabricmc.api.ModInitializer;

public final class WildycraftFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        WildycraftMod.init();
        FabricPrayer.init();
    }
}
