package io.github.ike2117.wildycraft.forge;

import dev.architectury.platform.forge.EventBuses;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.WhipPoison;
import io.github.ike2117.wildycraft.forge.client.WildycraftForgeClient; // checkstyle:allow r6clientimport: only loaded when FMLEnvironment.dist is CLIENT
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(WildycraftMod.MOD_ID)
public final class WildycraftForge {
    // The constructor-injected FMLJavaModLoadingContext only exists from Forge 47.3; forge_range still allows 47.0.
    @SuppressWarnings("removal")
    public WildycraftForge() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        // Architectury's deferred registers need the mod bus before WildycraftMod.init registers anything.
        EventBuses.registerModEventBus(WildycraftMod.MOD_ID, modEventBus);
        WildycraftMod.init();
        ForgeToolTiers.register();
        ForgePrayer.init(modEventBus);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, WildycraftForge::onDamage);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            WildycraftForgeClient.init(modEventBus);
        }
    }

    /** What is left of a hit after armor, effects and absorption, and after every other mod had its say. */
    private static void onDamage(LivingDamageEvent event) {
        WhipPoison.afterDamage(event.getEntity(), event.getSource(), event.getAmount());
    }
}
