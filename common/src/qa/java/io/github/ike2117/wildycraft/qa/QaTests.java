package io.github.ike2117.wildycraft.qa;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalLong;

/** Every gameplay test by id, in the order of qa/tests.json. */
final class QaTests {
    @FunctionalInterface
    interface Test {
        void run(QaContext q) throws Exception;
    }

    private QaTests() {
    }

    static Map<String, Test> all() {
        Map<String, Test> tests = new LinkedHashMap<>();
        tests.put("smoke.world", SmokeTests::world);
        tests.put("smoke.lockstep", SmokeTests::lockstep);
        tests.put("creative.own_tab", CreativeTabTests::ownTab);
        tests.put("creative.vanilla_tabs", CreativeTabTests::vanillaTabs);
        tests.put("prayer.progression", PrayerTests::progression);
        tests.put("prayer.altar_animations", PrayerTests::altarAnimations);
        tests.put("prayer.drops_and_loot", PrayerTests::dropsAndLoot);
        tests.put("prayer.book_and_ui", PrayerTests::bookAndUi);
        tests.put("prayer.drain_and_lifecycle", PrayerTests::drainAndLifecycle);
        tests.put("prayer.respawning", PrayerRespawnTests::respawning);
        tests.put("prayer.combat", PrayerTests::combat);
        tests.put("prayer.bonus", PrayerItemTests::bonus);
        tests.put("prayer.potions", PrayerItemTests::potions);
        tests.put("prayer.monk_workplace", MonkTests::workplace);
        tests.put("prayer.monk_trades", MonkTests::trades);
        tests.put("prayer.monk_zombie", MonkTests::zombie);
        tests.put("prayer.monk_look", MonkTests::look);
        tests.put("equipment.scythe_mechanics", EquipmentTests::scytheMechanics);
        tests.put("equipment.scythe_crits", ScytheCritTests::crits);
        tests.put("equipment.scythe_sizes", ScytheSizeTests::sizes);
        tests.put("equipment.scythe_two_handed", EquipmentTests::scytheTwoHanded);
        tests.put("equipment.scythe_rules", ScytheRuleTests::rules);
        tests.put("equipment.config_session", ConfigSessionTests::session);
        tests.put("equipment.scythe_impact", ScytheImpactTests::impact);
        tests.put("equipment.scythe_click", ScytheImpactTests::click);
        tests.put("equipment.scythe_switch", ScytheSwitchTests::switching);
        tests.put("equipment.scythe_swap", ScytheSwapTests::swapping);
        tests.put("equipment.weapon_models", WeaponModelPackTests::weapons);
        tests.put("equipment.winged_armor", WingedArmorTests::wings);
        tests.put("equipment.scythe_visuals", EquipmentTests::scytheVisuals);
        tests.put("equipment.scythe_unbreakable", ScytheDurabilityTests::unbreakable);
        tests.put("equipment.progression_mining_and_recipes", ProgressionTests::miningAndRecipes);
        tests.put("equipment.progression_scimitars_and_tools", ProgressionTests::scimitarsAndTools);
        tests.put("equipment.progression_armor_and_crit", ProgressionArmorTests::armorAndCrit);
        tests.put("equipment.progression_whips", WhipTests::whips);
        tests.put("woods.like_vanilla", WoodSetTests::likeVanilla);
        tests.put("woods.stripping", WoodSetTests::stripping);
        tests.put("woods.recipes", WoodSetTests::recipes);
        tests.put("woods.unlocks", WoodSetTests::unlocks);
        tests.put("woods.names", WoodSetTests::names);
        tests.put("woods.signs", WoodUseTests::signs);
        tests.put("woods.boats", WoodUseTests::boats);
        tests.put("woods.shelves", WoodUseTests::shelves);
        tests.put("woods.altars", WoodUseTests::altars);
        tests.put("woods.altar_recipe", AltarRecipeTests::other);
        tests.put("woods.other_mods", OtherWoodTests::all);
        tests.put("woods.village_blocks", VillageBlockTests::blocks);
        tests.put("woods.plaster_patterns", VillageBlockTests::patterns);
        tests.put("woods.look_sets", WoodUseTests::sets);
        tests.put("woods.look_others", WoodUseTests::look);
        tests.put("woods.look_village", VillageBlockTests::look);
        tests.put("stone.behavior", StoneTests::behavior);
        tests.put("stone.recipes", StoneTests::recipes);
        tests.put("stone.unlocks", StoneTests::unlocks);
        tests.put("stone.look", StoneTests::look);
        Map<String, QaServerTests.Test> server = QaServerTests.all();
        tests.put("gielinor.classic_carvers", server.get("gielinor.classic_carvers")::run);
        tests.put("gielinor.atlas", server.get("gielinor.atlas")::run);
        tests.put("gielinor.any_seed", server.get("gielinor.any_seed")::run);
        tests.put("gielinor.region_sizes", server.get("gielinor.region_sizes")::run);
        tests.put("gielinor.borders", server.get("gielinor.borders")::run);
        tests.put("gielinor.banks", server.get("gielinor.banks")::run);
        tests.put("gielinor.footpaths", server.get("gielinor.footpaths")::run);
        tests.put("gielinor.closed_worlds", server.get("gielinor.closed_worlds")::run);
        tests.put("gielinor.threads_end", server.get("gielinor.threads_end")::run);
        tests.put("gielinor.planning_ends", server.get("gielinor.planning_ends")::run);
        tests.put("gielinor.footpaths_from_castle", server.get("gielinor.footpaths_from_castle")::run);
        tests.put("gielinor.footpaths_walked", server.get("gielinor.footpaths_walked")::run);
        tests.put("gielinor.islands", server.get("gielinor.islands")::run);
        tests.put("gielinor.dry_sea", server.get("gielinor.dry_sea")::run);
        tests.put("gielinor.oases", server.get("gielinor.oases")::run);
        tests.put("gielinor.oases_meet", server.get("gielinor.oases_meet")::run);
        tests.put("gielinor.lumbridge_everywhere", server.get("gielinor.lumbridge_everywhere")::run);
        tests.put("gielinor.lumbridge_ground", server.get("gielinor.lumbridge_ground")::run);
        tests.put("gielinor.lumbridge_finished", server.get("gielinor.lumbridge_finished")::run);
        tests.put("gielinor.lumbridge_places", server.get("gielinor.lumbridge_places")::run);
        tests.put("gielinor.lumbridge_bridge_places", server.get("gielinor.lumbridge_bridge_places")::run);
        tests.put("gielinor.seeds_near", server.get("gielinor.seeds_near")::run);
        tests.put("gielinor.craters", server.get("gielinor.craters")::run);
        tests.put("gielinor.seeds_far", server.get("gielinor.seeds_far")::run);
        tests.put("gielinor.same_map", server.get("gielinor.same_map")::run);
        tests.put("gielinor.replaced_terrain", server.get("gielinor.replaced_terrain")::run);
        tests.put("gielinor.lakes_sink", server.get("gielinor.lakes_sink")::run);
        tests.put("gielinor.crater_elsewhere", server.get("gielinor.crater_elsewhere")::run);
        tests.put("gielinor.mixed_biomes", server.get("gielinor.mixed_biomes")::run);
        tests.put("gielinor.old_worlds", server.get("gielinor.old_worlds")::run);
        tests.put("gielinor.steady_seeds", server.get("gielinor.steady_seeds")::run);
        tests.put("gielinor.sand_lies", server.get("gielinor.sand_lies")::run);
        tests.put("gielinor.lakes_hold", server.get("gielinor.lakes_hold")::run);
        tests.put("gielinor.village_plan_retries", server.get("gielinor.village_plan_retries")::run);
        tests.put("gielinor.village_steps", server.get("gielinor.village_steps")::run);
        tests.put("gielinor.misthalin_village_plans", server.get("gielinor.misthalin_village_plans")::run);
        tests.put("gielinor.misthalin_village_lanes", server.get("gielinor.misthalin_village_lanes")::run);
        tests.put("gielinor.misthalin_church_monk", server.get("gielinor.misthalin_church_monk")::run);
        tests.put("gielinor.kharidian_village_plans", server.get("gielinor.kharidian_village_plans")::run);
        tests.put("gielinor.kharidian_village_lanes", server.get("gielinor.kharidian_village_lanes")::run);
        tests.put("gielinor.kharidian_sanctuary_monk", server.get("gielinor.kharidian_sanctuary_monk")::run);
        tests.put("gielinor.fremennik_village_plans", server.get("gielinor.fremennik_village_plans")::run);
        tests.put("gielinor.fremennik_village_lanes", server.get("gielinor.fremennik_village_lanes")::run);
        tests.put("gielinor.fremennik_shrine_monk", server.get("gielinor.fremennik_shrine_monk")::run);
        tests.put("gielinor.morytania_village_plans", server.get("gielinor.morytania_village_plans")::run);
        tests.put("gielinor.morytania_village_lanes", server.get("gielinor.morytania_village_lanes")::run);
        tests.put("gielinor.morytania_village_paths", server.get("gielinor.morytania_village_paths")::run);
        tests.put("gielinor.morytania_village_crossings", server.get("gielinor.morytania_village_crossings")::run);
        tests.put("gielinor.morytania_chapel_monk", server.get("gielinor.morytania_chapel_monk")::run);
        tests.put("gielinor.monster_rooms", server.get("gielinor.monster_rooms")::run);
        tests.put("gielinor.cinder", server.get("gielinor.cinder")::run);
        tests.put("gielinor.wasteland", server.get("gielinor.wasteland")::run);
        tests.put("gielinor.wilderness_density", server.get("gielinor.wilderness_density")::run);
        tests.put("gielinor.crater_shapes", server.get("gielinor.crater_shapes")::run);
        tests.put("gielinor.molten_craters", server.get("gielinor.molten_craters")::run);
        tests.put("gielinor.crater_order", server.get("gielinor.crater_order")::run);
        tests.put("gielinor.mounds", server.get("gielinor.mounds")::run);
        tests.put("gielinor.troll_rock", server.get("gielinor.troll_rock")::run);
        tests.put("gielinor.troll_bands", server.get("gielinor.troll_bands")::run);
        tests.put("gielinor.fossil_parts", server.get("gielinor.fossil_parts")::run);
        tests.put("gielinor.tar_stays", server.get("gielinor.tar_stays")::run);
        tests.put("gielinor.arrival", server.get("gielinor.arrival")::run);
        tests.put("gielinor.seamless", server.get("gielinor.seamless")::run);
        tests.put("gielinor.no_steps", server.get("gielinor.no_steps")::run);
        tests.put("gielinor.underground", GielinorTests::underground);
        tests.put("gielinor.emeralds", server.get("gielinor.emeralds")::run);
        tests.put("gielinor.height", GielinorHeightTests::bounds);
        tests.put("gielinor.peaks", server.get("gielinor.peaks")::run);
        tests.put("gielinor.summit", server.get("gielinor.summit")::run);
        tests.put("gielinor.fremennik_peaks", server.get("gielinor.fremennik_peaks")::run);
        tests.put("gielinor.arctic_wind", GielinorPeaksTests::wind);
        tests.put("gielinor.mire_air", GielinorPeaksTests::mire);
        tests.put("gielinor.every_shore", GielinorAirTests::everyShore);
        tests.put("gielinor.river_air", GielinorAirTests::rivers);
        tests.put("gielinor.distant_fog", DistantFogTests::fromOutside);
        tests.put("gielinor.distant_fog_cost", DistantFogCostTests::onlyWhereNeeded);
        tests.put("gielinor.distant_fog_half", DistantFogHalfTests::looksLikeAllOfIt);
        // The last one of these, as it digs where the others look.
        tests.put("gielinor.distant_fog_caves", DistantFogCaveTests::noneUnderground);
        tests.put("gielinor.trees_stand", server.get("gielinor.trees_stand")::run);
        tests.put("gielinor.leaves", server.get("gielinor.leaves")::run);
        tests.put("gielinor.woods", server.get("gielinor.woods")::run);
        tests.put("gielinor.timber", server.get("gielinor.timber")::run);
        tests.put("gielinor.groves", server.get("gielinor.groves")::run);
        tests.put("gielinor.screen", server.get("gielinor.screen")::run);
        tests.put("gielinor.sunflowers", server.get("gielinor.sunflowers")::run);
        tests.put("gielinor.lonely_trees", server.get("gielinor.lonely_trees")::run);
        tests.put("gielinor.bounded_groves", server.get("gielinor.bounded_groves")::run);
        tests.put("gielinor.mushroom_families", server.get("gielinor.mushroom_families")::run);
        tests.put("gielinor.compost", server.get("gielinor.compost")::run);
        tests.put("gielinor.fire", server.get("gielinor.fire")::run);
        tests.put("gielinor.saplings", GielinorSaplingTests::grow);
        tests.put("gielinor.sapling_room", GielinorSaplingTests::room);
        tests.put("gielinor.sapling_sand", GielinorSaplingTests::sand);
        tests.put("gielinor.sapling_rarity", GielinorSaplingTests::rarity);
        tests.put("gielinor.sapling_drops", GielinorSaplingTests::drops);
        tests.put("gielinor.sapling_uses", GielinorSaplingTests::uses);
        tests.put("gielinor.tour_heartland", GielinorTourTests::heartland);
        tests.put("gielinor.tour_north", GielinorTourTests::north);
        tests.put("gielinor.tour_east", GielinorTourTests::east);
        tests.put("gielinor.tour_islands", GielinorTourTests::islands);
        tests.put("gielinor.volcano", GielinorTourTests::volcano);
        tests.put("gielinor.wilderness_lava", server.get("gielinor.wilderness_lava")::run);
        tests.put("gielinor.look_misthalin", GielinorLookTests::misthalin);
        tests.put("gielinor.look_lumbridge", LumbridgeLookTests::look);
        tests.put("gielinor.lumbridge_castle", LumbridgeCastleTests::generates);
        tests.put("gielinor.lumbridge_dock", LumbridgeBridgeTests::dock);
        tests.put("gielinor.lumbridge_bridge", LumbridgeBridgeTests::bridge);
        tests.put("gielinor.look_lumbridge_bridge", LumbridgeBridgeTests::lookAtBridge);
        // After the pictures, as it takes the boats and the fish away.
        tests.put("gielinor.lumbridge_bridge_stays", LumbridgeBridgeTests::stays);
        tests.put("gielinor.look_wilderness", GielinorLookTests::wilderness);
        tests.put("gielinor.look_fossil_island", GielinorLookTests::fossilIsland);
        tests.put("gielinor.look_kandarin", GielinorLookTests::kandarin);
        tests.put("gielinor.look_tirannwn", GielinorLookTests::tirannwn);
        tests.put("gielinor.look_morytania", GielinorLookTests::morytania);
        tests.put("gielinor.look_desert", GielinorLookTests::desert);
        tests.put("gielinor.look_karamja", GielinorLookTests::karamja);
        tests.put("gielinor.look_borders", GielinorLookTests::borders);
        tests.put("gielinor.look_more_borders", GielinorLookTests::moreBorders);
        tests.put("gielinor.look_footpaths", GielinorFootpathLook::ways);
        tests.put("gielinor.look_footpaths_in_lands", GielinorFootpathLook::lands);
        tests.put("gielinor.look_footpaths_ending", GielinorFootpathLook::ends);
        tests.put("gielinor.misthalin_village_look", GielinorVillageLook::misthalin);
        tests.put("gielinor.misthalin_village_buildings", GielinorVillageLook::misthalinBuildings);
        tests.put("gielinor.kharidian_village_look", GielinorVillageLook::kharidian);
        tests.put("gielinor.kharidian_village_buildings", GielinorVillageLook::kharidianBuildings);
        tests.put("gielinor.fremennik_village_look", GielinorVillageLook::fremennik);
        tests.put("gielinor.fremennik_village_buildings", GielinorVillageLook::fremennikBuildings);
        tests.put("gielinor.morytania_village_look", GielinorVillageLook::morytania);
        tests.put("gielinor.morytania_village_buildings", GielinorVillageLook::morytaniaBuildings);
        // After the pictures, as it lights candles.
        tests.put("gielinor.misthalin_villages", GielinorVillageServer::misthalin);
        tests.put("gielinor.kharidian_villages", GielinorVillageServer::kharidian);
        tests.put("gielinor.fremennik_villages", GielinorVillageServer::fremennik);
        tests.put("gielinor.morytania_villages", GielinorVillageServer::morytania);
        tests.put("gielinor.kharidian_abandoned_village", GielinorVillageServer::kharidianAbandoned);
        tests.put("gielinor.kharidian_abandoned_look", GielinorVillageLook::kharidianAbandoned);
        tests.put("gielinor.fremennik_abandoned_village", GielinorVillageServer::fremennikAbandoned);
        tests.put("gielinor.fremennik_abandoned_look", GielinorVillageLook::fremennikAbandoned);
        tests.put("gielinor.look_north", GielinorLookTests::north);
        tests.put("gielinor.look_varlamore", GielinorLookTests::varlamore);
        tests.put("gielinor.look_bark", GielinorLookTests::bark);
        tests.put("gielinor.look_charred", GielinorLookTests::charred);
        tests.put("gielinor.look_magic_leaves", GielinorLookTests::magicLeaves);
        tests.put("gielinor.look_saplings", GielinorSaplingTests::look);
        tests.put("gielinor.reopened_world", GielinorTourTests::reopened);
        // After the landscapes: the search for temples loads chunks far and wide, which leaves the client of 1.20.1 too little memory for these.
        tests.put("gielinor.chaos_temple", ChaosTempleTests::generates);
        tests.put("gielinor.chaos_temple_guards", ChaosTempleTests::guards);
        tests.put("gielinor.chaos_temple_guards_return", ChaosTempleTests::guardsReturn);
        tests.put("gielinor.obelisk_blocks", WildernessLandmarkTests::obeliskBlocks);
        tests.put("gielinor.wilderness_obelisk", WildernessLandmarkTests::obelisk);
        tests.put("gielinor.cinder_keep", WildernessLandmarkTests::cinderKeep);
        tests.put("teleport.round_trip", HomeTeleportTests::roundTrip);
        tests.put("teleport.cancel_rules", HomeTeleportTests::cancelRules);
        tests.put("teleport.return_rules", HomeTeleportTests::returnRules);
        tests.put("teleport.lumbridge_arrival", HomeTeleportTests::lumbridgeArrival);
        tests.put("teleport.client_rules", HomeTeleportTests::clientRules);
        tests.put("teleport.visuals", HomeTeleportTests::visuals);
        tests.put("teleport.gear", HomeTeleportTests::gear);
        tests.put("waystones.optional", WaystonesTests::optional);
        tests.put("waystones.villages", WaystonesVillageTests::misthalinSettings);
        tests.put("waystones.kharidian_villages", WaystonesVillageTests::kharidianSettings);
        tests.put("waystones.fremennik_villages", WaystonesVillageTests::fremennikSettings);
        tests.put("waystones.morytania_villages", WaystonesVillageTests::morytaniaSettings);
        tests.put("waystones.village_stands", WaystonesVillageTests::misthalin);
        tests.put("waystones.kharidian_village_stands", WaystonesVillageTests::kharidian);
        tests.put("waystones.fremennik_village_stands", WaystonesVillageTests::fremennik);
        tests.put("waystones.morytania_village_stands", WaystonesVillageTests::morytania);
        tests.put("waystones.blocks", WaystonesTests::blocks);
        tests.put("waystones.items", WaystonesTests::items);
        tests.put("waystones.durability", WaystonesTests::durability);
        tests.put("waystones.other_mods", WaystonesTests::otherMods);
        tests.put("waystones.button", WaystonesTests::button);
        tests.put("waystones.plates", WaystonesTests::plates);
        tests.put("waystones.portals", WaystonesTests::portals);
        tests.put("waystones.company", WaystonesTests::company);
        tests.put("waystones.chronicle", WaystonesTests::chronicle);
        return tests;
    }

    /**
     * The world seed a test runs in, or empty for the usual test world ({@link GielinorMap#SEED}). Consecutive tests on the same world
     * share it without closing and reopening the usual world in between.
     */
    static OptionalLong worldOf(String id) {
        return switch (id) {
            case "gielinor.lumbridge_bridge", "gielinor.look_lumbridge_bridge", "gielinor.lumbridge_bridge_stays" ->
                    OptionalLong.of(LumbridgeBridgeServer.USUAL);
            case "gielinor.lumbridge_dock" -> OptionalLong.of(LumbridgeBridgeServer.WIDE);
            case "gielinor.look_borders", "gielinor.look_more_borders", "gielinor.look_footpaths", "gielinor.look_footpaths_in_lands",
                    "gielinor.look_footpaths_ending", "gielinor.footpaths_walked" ->
                    OptionalLong.of(GielinorLookTests.BORDERS);
            case "gielinor.misthalin_village_look", "gielinor.misthalin_village_buildings" -> OptionalLong.of(GielinorVillageLook.WORLD);
            case "gielinor.kharidian_village_look", "gielinor.kharidian_village_buildings" -> OptionalLong.of(GielinorVillageLook.DESERT_WORLD);
            case "gielinor.fremennik_village_look", "gielinor.fremennik_village_buildings" -> OptionalLong.of(GielinorVillageLook.NORTHERN_WORLD);
            case "gielinor.morytania_village_look", "gielinor.morytania_village_buildings" -> OptionalLong.of(GielinorVillageLook.HAUNTED_WORLD);
            case "gielinor.misthalin_villages", "gielinor.kharidian_villages", "gielinor.fremennik_villages", "gielinor.morytania_villages" -> OptionalLong.of(GielinorVillageServer.WORLD);
            case "gielinor.kharidian_abandoned_village", "gielinor.kharidian_abandoned_look" -> OptionalLong.of(GielinorVillageServer.LOST_WORLD);
            case "gielinor.fremennik_abandoned_village", "gielinor.fremennik_abandoned_look" -> OptionalLong.of(GielinorVillageServer.LOST_NORTHERN_WORLD);
            case "waystones.village_stands", "waystones.kharidian_village_stands", "waystones.fremennik_village_stands", "waystones.morytania_village_stands" -> OptionalLong.of(WaystonesVillageTests.WORLD);
            default -> OptionalLong.empty();
        };
    }
}
