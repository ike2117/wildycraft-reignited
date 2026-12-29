package io.github.ike2117.wildycraft.qa;

import java.util.LinkedHashMap;
import java.util.Map;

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
        tests.put("equipment.scythe_mechanics", EquipmentTests::scytheMechanics);
        tests.put("equipment.scythe_crits", ScytheCritTests::crits);
        tests.put("equipment.scythe_sizes", ScytheSizeTests::sizes);
        tests.put("equipment.scythe_two_handed", EquipmentTests::scytheTwoHanded);
        tests.put("equipment.scythe_rules", ScytheRuleTests::rules);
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
        tests.put("woods.other_mods", OtherWoodTests::altars);
        tests.put("woods.look_sets", WoodUseTests::sets);
        tests.put("woods.look_others", WoodUseTests::look);
        tests.put("stone.behavior", StoneTests::behavior);
        tests.put("stone.recipes", StoneTests::recipes);
        tests.put("stone.unlocks", StoneTests::unlocks);
        tests.put("stone.look", StoneTests::look);
        tests.put("gielinor.classic_carvers", GielinorTests::classicCarvers);
        tests.put("gielinor.atlas", GielinorTests::atlas);
        tests.put("gielinor.any_seed", GielinorSeedTests::anySeed);
        tests.put("gielinor.borders", GielinorSeedTests::borders);
        tests.put("gielinor.islands", GielinorShoreTests::islands);
        tests.put("gielinor.dry_sea", GielinorShoreTests::drySea);
        tests.put("gielinor.oases", GielinorOasisTests::oases);
        tests.put("gielinor.oases_meet", GielinorOasisTests::meet);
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
        tests.put("gielinor.cinder", GielinorGroundTests::cinder);
        tests.put("gielinor.wasteland", GielinorWastelandTests::ground);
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
        tests.put("gielinor.underground", GielinorTests::underground);
        tests.put("gielinor.emeralds", GielinorGroundTests::emeralds);
        tests.put("gielinor.height", GielinorHeightTests::bounds);
        tests.put("gielinor.peaks", GielinorHeightTests::peaks);
        tests.put("gielinor.summit", GielinorHeightTests::summit);
        tests.put("gielinor.fremennik_peaks", GielinorPeaksTests::everywhere);
        tests.put("gielinor.arctic_wind", GielinorPeaksTests::wind);
        tests.put("gielinor.mire_air", GielinorPeaksTests::mire);
        tests.put("gielinor.every_shore", GielinorAirTests::everyShore);
        tests.put("gielinor.river_air", GielinorAirTests::rivers);
        tests.put("gielinor.distant_fog", DistantFogTests::fromOutside);
        tests.put("gielinor.distant_fog_cost", DistantFogCostTests::onlyWhereNeeded);
        tests.put("gielinor.distant_fog_half", DistantFogHalfTests::looksLikeAllOfIt);
        // The last one of these, as it digs where the others look.
        tests.put("gielinor.distant_fog_caves", DistantFogCaveTests::noneUnderground);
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
        tests.put("gielinor.wilderness_lava", GielinorLookTests::wildernessLava);
        tests.put("gielinor.look_misthalin", GielinorLookTests::misthalin);
        tests.put("gielinor.look_wilderness", GielinorLookTests::wilderness);
        tests.put("gielinor.look_fossil_island", GielinorLookTests::fossilIsland);
        tests.put("gielinor.look_kandarin", GielinorLookTests::kandarin);
        tests.put("gielinor.look_tirannwn", GielinorLookTests::tirannwn);
        tests.put("gielinor.look_morytania", GielinorLookTests::morytania);
        tests.put("gielinor.look_desert", GielinorLookTests::desert);
        tests.put("gielinor.look_karamja", GielinorLookTests::karamja);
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
        tests.put("teleport.round_trip", HomeTeleportTests::roundTrip);
        tests.put("teleport.cancel_rules", HomeTeleportTests::cancelRules);
        tests.put("teleport.return_rules", HomeTeleportTests::returnRules);
        tests.put("teleport.client_rules", HomeTeleportTests::clientRules);
        tests.put("teleport.visuals", HomeTeleportTests::visuals);
        tests.put("teleport.gear", HomeTeleportTests::gear);
        return tests;
    }
}
