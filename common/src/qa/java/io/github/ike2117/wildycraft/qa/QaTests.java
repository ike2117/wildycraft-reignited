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
        tests.put("m1.creative", M1Tests::creative);
        tests.put("m1.blocks", M1Tests::blocks);
        tests.put("m1.mining", M1Tests::mining);
        tests.put("m1.smelting", M1Tests::smelting);
        tests.put("m1.crafting", M1Tests::crafting);
        tests.put("m1.persistence", M1Tests::persistence);
        tests.put("m2.creative", M2Tests::creative);
        tests.put("m2.weapons", M2Tests::weapons);
        tests.put("m2.armor", M2Tests::armor);
        tests.put("m2.tools", M2Tests::tools);
        tests.put("m2.crafting", M2Tests::crafting);
        tests.put("m3.scene", M3Tests::scene);
        tests.put("m3.hoes", M3Tests::hoes);
        tests.put("m3.plants", M3Tests::plants);
        tests.put("m3.hydration", M3Tests::hydration);
        tests.put("m3.trees", M3Tests::trees);
        tests.put("m3.leaves", M3Tests::leaves);
        tests.put("m3.nest_drops", M3Tests::nestDrops);
        tests.put("m3.crafting", M3Tests::crafting);
        tests.put("m3.smelting", M3Tests::smelting);
        tests.put("m4.creative", M4Tests::creative);
        tests.put("m4.crafting", M4Tests::crafting);
        tests.put("m4.dispensers", M4Tests::dispensers);
        tests.put("m4.staves", M4Tests::staves);
        tests.put("m4.freeze_staff", M4Tests::freezeStaff);
        tests.put("m5.creative", M5Tests::creative);
        tests.put("m5.crafting", M5Tests::crafting);
        tests.put("m5.food_fishing", M5Tests::foodFishing);
        tests.put("m5.ranged", M5Tests::ranged);
        tests.put("m5.potions_effects", M5Tests::potionsEffects);
        tests.put("m6.creative", M6Tests::creative);
        tests.put("m6.crafting", M6Tests::crafting);
        tests.put("m6.inventory", M6Tests::inventory);
        tests.put("m6.combat_effects", M6Tests::combatEffects);
        tests.put("m6.persistence", M6Tests::persistence);
        tests.put("m7.creative", M7Tests::creative);
        tests.put("m7.portal", M7Tests::portal);
        tests.put("m7.terrain", M7Tests::terrain);
        tests.put("m7.sleep_spawn", M7Tests::sleepSpawn);
        tests.put("m8.creative", M8Tests::creative);
        tests.put("m8.mobs_combat", M8Tests::mobsCombat);
        tests.put("m8.familiars", M8Tests::familiars);
        tests.put("m8.encounters_traps", M8Tests::encountersTraps);
        tests.put("m8.persistence", M8Tests::persistence);
        tests.put("m9.creative", M9Tests::creative);
        tests.put("m9.rewards_crafting", M9Tests::rewardsCrafting);
        tests.put("m9.lunar_examine", M9Tests::lunarExamine);
        tests.put("m9.structures", M9Tests::structures);
        tests.put("m10.advancements", M10Tests::advancements);
        tests.put("m10.parity", M10Tests::parity);
        return tests;
    }
}
