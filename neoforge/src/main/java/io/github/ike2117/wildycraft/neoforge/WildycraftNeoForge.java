package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(WildycraftMod.MOD_ID)
public final class WildycraftNeoForge {
    public WildycraftNeoForge(IEventBus modEventBus) {
        WildycraftMod.init();
        NeoForgePlatformServices.registerModBusListeners(modEventBus);
        NeoForgeCombatEvents.register();
    }
}
