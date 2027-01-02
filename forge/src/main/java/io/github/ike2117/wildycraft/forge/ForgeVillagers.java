package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * What villagers that are born in Gielinor's deserts, in the Fremennik lands and in Morytania wear, and zombie villagers that appear there. NeoForge has a data file for it, which
 * {@code tools/gielinor/biomes.py} writes. Keep the two in step.
 */
final class ForgeVillagers {
    private ForgeVillagers() {
    }

    static void onSetup(FMLCommonSetupEvent event) {
        // Other mods write to the same table, and setup runs for several mods at once.
        event.enqueueWork(ForgeVillagers::register);
    }

    private static void register() {
        VillagerType.registerBiomeType(GielinorBiome.KHARIDIAN_DESERT.key(), VillagerType.DESERT);
        VillagerType.registerBiomeType(GielinorBiome.KHARIDIAN_OASIS.key(), VillagerType.DESERT);
        VillagerType.registerBiomeType(GielinorBiome.FREMENNIK_ICELANDS.key(), VillagerType.SNOW);
        VillagerType.registerBiomeType(GielinorBiome.FREMENNIK_PEAKS.key(), VillagerType.SNOW);
        VillagerType.registerBiomeType(GielinorBiome.MORYTANIA_SWAMP.key(), VillagerType.SWAMP);
        VillagerType.registerBiomeType(GielinorBiome.MORYTANIA_FOREST.key(), VillagerType.SWAMP);
    }
}
