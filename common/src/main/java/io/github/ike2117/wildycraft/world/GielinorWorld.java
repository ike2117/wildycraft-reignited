package io.github.ike2117.wildycraft.world;

import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.carver.ClassicCaveCarver;
import io.github.ike2117.wildycraft.world.carver.ClassicRavineCarver;
//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?} else {
/*import com.mojang.serialization.Codec;
*///?}
import io.github.ike2117.wildycraft.world.feature.FossilIslandFeature;
import io.github.ike2117.wildycraft.world.feature.GielinorTreeFeature;
import io.github.ike2117.wildycraft.world.feature.GroveFeature;
import io.github.ike2117.wildycraft.world.feature.MonsterRoomFeature;
import io.github.ike2117.wildycraft.world.feature.PlantedTreeFeature;
import io.github.ike2117.wildycraft.world.feature.ScatterFeature;
import io.github.ike2117.wildycraft.world.feature.SnowDriftFeature;
import io.github.ike2117.wildycraft.world.feature.TrollRockFeature;
import io.github.ike2117.wildycraft.world.feature.VolcanicSpiresFeature;
import io.github.ike2117.wildycraft.world.feature.WarCratersFeature;
import io.github.ike2117.wildycraft.world.feature.WarzoneFeature;
import java.util.List;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;

/**
 * Gielinor, a dimension with its own terrain, biomes and 1.6.4 caves. Data files describe all of it; this registers the
 * code they refer to.
 */
public final class GielinorWorld {
    public static final ResourceKey<Level> GIELINOR = ResourceKey.create(Registries.DIMENSION, WildycraftMod.id("gielinor"));

    //? if >=1.21 {
    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BIOME_SOURCE);
    private static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY_FUNCTIONS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.DENSITY_FUNCTION_TYPE);
    //?} else {
    /*private static final DeferredRegister<Codec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BIOME_SOURCE);
    private static final DeferredRegister<Codec<? extends DensityFunction>> DENSITY_FUNCTIONS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.DENSITY_FUNCTION_TYPE);
    *///?}
    private static final DeferredRegister<WorldCarver<?>> CARVERS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.CARVER);
    private static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.FEATURE);
    private static final DeferredRegister<PlacementModifierType<?>> PLACEMENTS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.PLACEMENT_MODIFIER_TYPE);
    private static final DeferredRegister<StructureType<?>> STRUCTURES =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.STRUCTURE_TYPE);
    private static final DeferredRegister<StructurePoolElementType<?>> POOL_ELEMENTS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.STRUCTURE_POOL_ELEMENT);
    private static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.STRUCTURE_PIECE);
    private static final DeferredRegister<StructurePlacementType<?>> STRUCTURE_PLACEMENTS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.STRUCTURE_PLACEMENT);
    private static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.PARTICLE_TYPE);
    private static final List<String> ARCTIC_SOUNDS = List.of("ambient.arctic.loop", "ambient.arctic.additions");
    /** What falls from magic trees. */
    public static final RegistrySupplier<SimpleParticleType> MAGIC_STAR =
            PARTICLES.register("magic_star", () -> new SimpleParticleType(false) { });
    /** What creeps over the ground of Morytania, and what rises from the water of its swamp. */
    public static final RegistrySupplier<SimpleParticleType> MIRE_MIST =
            PARTICLES.register("mire_mist", () -> new SimpleParticleType(false) { });
    public static final RegistrySupplier<SimpleParticleType> SWAMP_BUBBLE =
            PARTICLES.register("swamp_bubble", () -> new SimpleParticleType(false) { });

    /** Snow that a storm drives along the ground in the Fremennik lands. */
    public static final RegistrySupplier<SimpleParticleType> ARCTIC_WIND =
            PARTICLES.register("arctic_wind", () -> new SimpleParticleType(false) { });
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.SOUND_EVENT);

    private GielinorWorld() {
    }

    public static void register() {
        BIOME_SOURCES.register("gielinor", () -> GielinorBiomeSource.CODEC);
        DENSITY_FUNCTIONS.register("landform", GielinorLandform.CODEC::codec);
        DENSITY_FUNCTIONS.register("terrain_curve", TerrainCurve.CODEC::codec);
        CARVERS.register("classic_cave", ClassicCaveCarver::new);
        CARVERS.register("classic_ravine", ClassicRavineCarver::new);
        FEATURES.register("crater_lava", CraterLavaFeature::new);
        FEATURES.register("firm_lake", FirmLakeFeature::new);
        FEATURES.register("lava_river", LavaRiverFeature::new);
        FEATURES.register("lava_crack", LavaCrackFeature::new);
        FEATURES.register("war_craters", WarCratersFeature::new);
        FEATURES.register("warzone", WarzoneFeature::new);
        FEATURES.register("footpath", FootpathFeature::new);
        FEATURES.register("volcanic_spires", VolcanicSpiresFeature::new);
        FEATURES.register("fossil_island", FossilIslandFeature::new);
        FEATURES.register("gielinor_tree", GielinorTreeFeature::new);
        FEATURES.register("planted_tree", PlantedTreeFeature::new);
        FEATURES.register("scatter", ScatterFeature::new);
        FEATURES.register("grove", GroveFeature::new);
        FEATURES.register("snow_drift", SnowDriftFeature::new);
        FEATURES.register("troll_rock", TrollRockFeature::new);
        FEATURES.register("monster_room", MonsterRoomFeature::new);
        PLACEMENTS.register("away_from_arrival", () -> AwayFromArrivalFilter.TYPE);
        PLACEMENTS.register("away_from_lava_rivers", () -> AwayFromLavaRiversFilter.TYPE);
        PLACEMENTS.register("away_from_structures", () -> AwayFromStructuresFilter.TYPE);
        STRUCTURES.register("gielinor", () -> GielinorStructure.TYPE);
        STRUCTURES.register("village", () -> GielinorVillageStructure.TYPE);
        POOL_ELEMENTS.register("village_piece", () -> VillagePiece.TYPE);
        STRUCTURES.register("lumbridge_castle", () -> LumbridgeCastleStructure.TYPE);
        STRUCTURES.register("lumbridge_bridge", () -> LumbridgeBridgeStructure.TYPE);
        STRUCTURE_PIECES.register("lumbridge_bridge", () -> LumbridgeBridgePiece.TYPE);
        STRUCTURE_PLACEMENTS.register("wilderness", () -> WildernessPlacement.TYPE);
        STRUCTURE_PLACEMENTS.register("lumbridge", () -> LumbridgePlacement.TYPE);
        STRUCTURE_PLACEMENTS.register("lumbridge_bridge", () -> LumbridgeBridgePlacement.TYPE);
        BIOME_SOURCES.register();
        DENSITY_FUNCTIONS.register();
        CARVERS.register();
        FEATURES.register();
        PLACEMENTS.register();
        STRUCTURES.register();
        POOL_ELEMENTS.register();
        STRUCTURE_PIECES.register();
        STRUCTURE_PLACEMENTS.register();
        PARTICLES.register();
        // The biomes' files name them.
        for (String sound : ARCTIC_SOUNDS) {
            SOUNDS.register(sound, () -> SoundEvent.createVariableRangeEvent(WildycraftMod.id(sound)));
        }
        SOUNDS.register();
        StructureGuards.register();
        LifecycleEvent.SERVER_LEVEL_LOAD.register(GielinorWorld::check);
        LifecycleEvent.SERVER_LEVEL_UNLOAD.register(GielinorWorld::close);
    }

    /** Says at the start what every chunk would fail with later, and has Gielinor's footpaths ready to be worked out. */
    private static void check(ServerLevel level) {
        String problem = GielinorLands.problem(level);
        if (problem != null) {
            WildycraftMod.LOGGER.error("{}: {}", level.dimension(), problem);
            return;
        }
        GielinorLands lands = GielinorLands.find(level);
        if (lands != null) {
            lands.footpaths(level);
        }
    }

    /** Leaves out the footpaths that were still to be planned ahead of time, so that closing a world does not have to wait for them. */
    private static void close(ServerLevel level) {
        GielinorLands lands = GielinorLands.ofTerrain(level.getChunkSource().randomState().sampler());
        if (lands != null) {
            lands.closeFootpaths();
        }
    }
}
