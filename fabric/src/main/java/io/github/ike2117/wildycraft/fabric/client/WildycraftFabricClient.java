package io.github.ike2117.wildycraft.fabric.client;

import io.github.ike2117.wildycraft.client.WildycraftClient;
import net.fabricmc.api.ClientModInitializer;

public final class WildycraftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        WildycraftClient.init();
    }
}
