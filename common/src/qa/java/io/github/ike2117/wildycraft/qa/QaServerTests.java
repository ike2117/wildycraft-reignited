package io.github.ike2117.wildycraft.qa;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every headless server-capable gameplay test by id. Must never reference client classes or {@link QaContext} so
 * dedicated-server runs stay DistCleaner-safe on Forge 1.20.1 and NeoForge 1.21.1.
 */
final class QaServerTests {
    @FunctionalInterface
    interface Test {
        void run(QaServerContext q) throws Exception;
    }

    private QaServerTests() {
    }

    static Map<String, Test> all() {
        Map<String, Test> tests = new LinkedHashMap<>();
        tests.put("gielinor.classic_carvers", GielinorAtlasTests::classicCarvers);
        tests.put("gielinor.atlas", GielinorAtlasTests::atlas);
        tests.put("gielinor.any_seed", GielinorSeedTests::anySeed);
        tests.put("gielinor.region_sizes", GielinorSeedTests::regionSizes);
        tests.put("gielinor.borders", GielinorBorderTests::borders);
        tests.put("gielinor.banks", GielinorBankTests::banks);
        tests.put("gielinor.footpaths", GielinorFootpathTests::planned);
        tests.put("gielinor.closed_worlds", GielinorFootpathTests::closed);
        tests.put("gielinor.threads_end", GielinorFootpathTests::threadsEnd);
        tests.put("gielinor.planning_ends", GielinorFootpathTests::planningEnds);
        tests.put("gielinor.footpaths_from_castle", GielinorFootpathTests::fromCastle);
        tests.put("gielinor.footpaths_walked", GielinorFootpathTests::walked);
        tests.put("gielinor.islands", GielinorShoreTests::islands);
        tests.put("gielinor.dry_sea", GielinorShoreTests::drySea);
        tests.put("gielinor.oases", GielinorOasisTests::oases);
        tests.put("gielinor.oases_meet", GielinorOasisTests::meet);
        tests.put("gielinor.lumbridge_everywhere", LumbridgeSiteTests::everywhere);
        tests.put("gielinor.lumbridge_ground", LumbridgeSiteTests::ground);
        tests.put("gielinor.lumbridge_finished", LumbridgeSiteTests::finished);
        tests.put("gielinor.lumbridge_places", LumbridgePlaceTests::places);
        tests.put("gielinor.lumbridge_bridge_places", LumbridgeBridgePlaceTests::places);
        tests.put("gielinor.seeds_near", GielinorSeedTests::near);
        tests.put("gielinor.craters", GielinorSeedTests::craters);
        tests.put("gielinor.seeds_far", GielinorSeedTests::far);
        tests.put("gielinor.same_map", GielinorSeedTests::sameMap);
        tests.put("gielinor.replaced_terrain", GielinorSeedTests::replacedTerrain);
        tests.put("gielinor.lakes_sink", GielinorGroundTests::lakesSink);
        tests.put("gielinor.crater_elsewhere", GielinorGroundTests::craterElsewhere);
        tests.put("gielinor.mixed_biomes", GielinorGroundTests::mixedBiomes);
        tests.put("gielinor.old_worlds", GielinorGroundTests::oldWorlds);
        tests.put("gielinor.steady_seeds", GielinorGroundTests::steadySeeds);
        tests.put("gielinor.sand_lies", GielinorGroundTests::sandLies);
        tests.put("gielinor.lakes_hold", GielinorGroundTests::lakesHold);
        tests.put("gielinor.village_plan_retries", VillagePlanTests::retries);
        tests.put("gielinor.village_steps", VillageStepTests::steps);
        tests.put("gielinor.misthalin_village_plans", GielinorVillageTests::misthalin);
        tests.put("gielinor.misthalin_village_lanes", VillageLanes::misthalin);
        tests.put("gielinor.misthalin_church_monk", ChurchMonkServer::church);
        tests.put("gielinor.kharidian_village_plans", GielinorVillageTests::kharidian);
        tests.put("gielinor.kharidian_village_lanes", VillageLanes::kharidian);
        tests.put("gielinor.kharidian_sanctuary_monk", ChurchMonkServer::sanctuary);
        tests.put("gielinor.fremennik_village_plans", GielinorVillageTests::fremennik);
        tests.put("gielinor.fremennik_village_lanes", VillageLanes::fremennik);
        tests.put("gielinor.fremennik_shrine_monk", ChurchMonkServer::staveShrine);
        tests.put("gielinor.morytania_village_plans", GielinorVillageTests::morytania);
        tests.put("gielinor.morytania_village_lanes", VillageLanes::morytania);
        tests.put("gielinor.morytania_village_paths", VillagePathTests::morytania);
        tests.put("gielinor.morytania_village_crossings", VillageCrossingTests::morytania);
        tests.put("gielinor.morytania_chapel_monk", ChurchMonkServer::chapel);
        tests.put("gielinor.monster_rooms", MonsterRoomTests::rooms);
        tests.put("gielinor.cinder", GielinorGroundTests::cinder);
        tests.put("gielinor.wasteland", GielinorWastelandTests::ground);
        tests.put("gielinor.wilderness_density", WildernessDensityTests::density);
        tests.put("gielinor.crater_shapes", GielinorWastelandTests::craterShapes);
        tests.put("gielinor.molten_craters", GielinorWastelandTests::moltenCraters);
        tests.put("gielinor.crater_order", CraterOrderTests::sameInAnyOrder);
        tests.put("gielinor.mounds", GielinorGroundTests::mounds);
        tests.put("gielinor.troll_rock", GielinorGroundTests::trollRock);
        tests.put("gielinor.troll_bands", GielinorShoreTests::trollBands);
        tests.put("gielinor.fossil_parts", GielinorShoreTests::fossilParts);
        tests.put("gielinor.tar_stays", GielinorShoreTests::tarStays);
        tests.put("gielinor.arrival", GielinorGroundTests::arrival);
        tests.put("gielinor.seamless", GielinorGroundTests::seamless);
        tests.put("gielinor.no_steps", GielinorGroundTests::noSteps);
        tests.put("gielinor.emeralds", GielinorGroundTests::emeralds);
        tests.put("gielinor.peaks", GielinorPeakHeightTests::peaks);
        tests.put("gielinor.summit", GielinorPeakHeightTests::summit);
        tests.put("gielinor.fremennik_peaks", GielinorFremennikTests::everywhere);
        tests.put("gielinor.trees_stand", GielinorTreeTests::stand);
        tests.put("gielinor.leaves", GielinorTreeTests::leaves);
        tests.put("gielinor.woods", GielinorTreeTests::woods);
        tests.put("gielinor.timber", GielinorTreeTests::timber);
        tests.put("gielinor.groves", GielinorGroveTests::sameInAnyOrder);
        tests.put("gielinor.screen", GielinorScreenTests::screen);
        tests.put("gielinor.sunflowers", GielinorGroveTests::sunflowers);
        tests.put("gielinor.lonely_trees", GielinorGroveTests::lonelyTrees);
        tests.put("gielinor.bounded_groves", GielinorGroveTests::boundedLists);
        tests.put("gielinor.mushroom_families", GielinorTreeTests::families);
        tests.put("gielinor.compost", GielinorTreeTests::compost);
        tests.put("gielinor.fire", GielinorTreeTests::fire);
        tests.put("gielinor.tour_heartland", GielinorTourServer::heartland);
        tests.put("gielinor.tour_north", GielinorTourServer::north);
        tests.put("gielinor.tour_east", GielinorTourServer::east);
        tests.put("gielinor.tour_islands", GielinorTourServer::islands);
        tests.put("gielinor.volcano", GielinorTourServer::volcano);
        tests.put("gielinor.wilderness_lava", GielinorLavaTests::wildernessLava);
        return tests;
    }
}
