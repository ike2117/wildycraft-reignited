package io.github.ike2117.wildycraft.forge;

import dev.architectury.platform.forge.EventBuses;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.WaystonesRule;
import io.github.ike2117.wildycraft.forge.compat.EveryCompatHook;
import io.github.ike2117.wildycraft.forge.compat.WaystonesHook;
import io.github.ike2117.wildycraft.forge.client.WildycraftForgeClient; // checkstyle:allow r6clientimport: only loaded when FMLEnvironment.dist is CLIENT
import io.github.ike2117.wildycraft.world.GielinorTints;
import net.minecraft.world.level.biome.BiomeSpecialEffects.GrassColorModifier;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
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
        // Biome files name it, so it has to be there before any is read.
        GrassColorModifier.create("WILDYCRAFT_PAINTED", GielinorTints.PAINTED, GielinorTints::grass);
        GrassColorModifier.create("WILDYCRAFT_MYSTIC", GielinorTints.MYSTIC, GielinorTints::mystic);
        WildycraftMod.init();
        ForgeToolTiers.register();
        if (ModList.get().isLoaded("everycomp")) {
            // The class cannot be loaded without that mod.
            EveryCompatHook.register();
        }
        if (ModList.get().isLoaded(WaystonesRule.MOD_ID)) {
            // The same goes for this one.
            modEventBus.addListener(WaystonesHook::onSetup);
        }
        // Architectury makes the blocks at the same event, and the lists of woods come before them.
        modEventBus.addListener(EventPriority.HIGHEST, ForgeWoods::onRegister);
        modEventBus.addListener(ForgeWoods::onSetup);
        modEventBus.addListener(ForgeVillagers::onSetup);
        ForgePrayer.init(modEventBus);
        ForgeHomeTeleport.init(modEventBus);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            WildycraftForgeClient.init(modEventBus);
        }
    }
}
