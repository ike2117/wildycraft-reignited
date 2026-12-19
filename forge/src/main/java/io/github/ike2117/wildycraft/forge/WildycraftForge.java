package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.registry.ModDispenseBehaviors;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(WildycraftMod.MOD_ID)
public final class WildycraftForge {
    // The constructor-injected FMLJavaModLoadingContext only exists from Forge 47.3; forge_range still allows 47.0.
    @SuppressWarnings("removal")
    public WildycraftForge() {
        WildycraftMod.init();
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ForgePlatformServices.registerModBusListeners(modEventBus);
        modEventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(ModDispenseBehaviors::register));
        ForgeCombatEvents.register();
        ForgeDimensionEvents.register();
        ForgePlayerEvents.register(modEventBus);
        ForgeNetworking.register();
        ForgeTerrainEvents.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClientSetup.register(modEventBus);
        }
    }
}
