package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.registry.ModDispenseBehaviors;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(WildycraftMod.MOD_ID)
public final class WildycraftNeoForge {
    public WildycraftNeoForge(IEventBus modEventBus) {
        WildycraftMod.init();
        NeoForgePlatformServices.registerModBusListeners(modEventBus);
        modEventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(ModDispenseBehaviors::register));
        NeoForgeCombatEvents.register();
        NeoForgeDimensionEvents.register();
        NeoForgePlayerEvents.register(modEventBus);
    }
}
