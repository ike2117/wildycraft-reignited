package wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiomeLayers;
import io.github.ike2117.wildycraft.world.LegacyTerrain;
import io.github.ike2117.wildycraft.world.structure.GielinorStructurePlanner;
import io.github.ike2117.wildycraft.world.structure.WildySchematic;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;

/** Milestone 9 checks: new registries, menus, special recipe serializers, packaged schematics, and planner. */
final class StructuresRewardsChecks {
    private static final List<String> BLOCKS = List.of(
            "halloween_candy_box", "kalphite_sand", "kalphite_hive");
    private static final List<String> ITEMS = List.of(
            "halloween_candy_box", "kalphite_sand", "kalphite_hive",
            "tooth_half", "loop_half", "crystal_key", "clue_scroll", "monster_examine_book",
            "cook_food_tablet", "plank_make_tablet", "tune_bane_tablet",
            "cure_other_tablet", "cure_me_tablet", "cure_group_tablet",
            "fertile_soil_tablet", "instant_farm_tablet", "disruption_shield_tablet",
            "heal_other_tablet", "vengeance_other_tablet", "vengeance_tablet",
            "vengeance_group_tablet", "heal_group_tablet");
    private static final List<String> ENTITIES = List.of("tablet_spell", "monster_examine_spell");
    private static final List<String> SERIALIZERS = List.of(
            "bake_food", "plank_make", "charge_monster_examine", "tune_weapon");

    private record SchematicSpec(String name, int spawners, int chests) {
    }

    private static final List<SchematicSpec> SCHEMATICS = List.of(
            new SchematicSpec("black_knights_fortress", 8, 5),
            new SchematicSpec("dark_wizards_circle", 1, 0),
            new SchematicSpec("dark_wizards_tower", 1, 2),
            new SchematicSpec("lighthouse", 0, 0),
            new SchematicSpec("lighthouse_underground", 5, 0),
            new SchematicSpec("lunar_isle", 2, 0),
            new SchematicSpec("pyramid", 72, 4),
            new SchematicSpec("slayer_tower", 18, 0));

    private StructuresRewardsChecks() {
    }

    static void run(Checks checks) {
        for (String name : BLOCKS) {
            checks.check("block wildycraft:" + name, BuiltInRegistries.BLOCK.containsKey(Reloaded.id("wildycraft:" + name)), name);
        }
        for (String name : ITEMS) {
            checks.check("item wildycraft:" + name, BuiltInRegistries.ITEM.containsKey(Reloaded.id("wildycraft:" + name)), name);
        }
        for (String name : ENTITIES) {
            checks.check("entity wildycraft:" + name, BuiltInRegistries.ENTITY_TYPE.containsKey(Reloaded.id("wildycraft:" + name)), name);
        }
        checks.check("treasure_trail menu", BuiltInRegistries.MENU.containsKey(Reloaded.id("wildycraft:treasure_trail")), "treasure_trail");
        for (String name : SERIALIZERS) {
            checks.check("recipe serializer wildycraft:" + name,
                    BuiltInRegistries.RECIPE_SERIALIZER.containsKey(Reloaded.id("wildycraft:" + name)), name);
        }
        for (SchematicSpec spec : SCHEMATICS) {
            WildySchematic schematic = WildySchematic.get(spec.name());
            checks.check("schematic " + spec.name() + " blocks", schematic.blockCount() > 0 && schematic.paletteSize() > 0,
                    schematic.blockCount() + " blocks, " + schematic.paletteSize() + " palette");
            checks.check("schematic " + spec.name() + " spawners", schematic.spawners.size() == spec.spawners(),
                    schematic.spawners.size() + " (expected " + spec.spawners() + ")");
            checks.check("schematic " + spec.name() + " chests", schematic.chests.size() == spec.chests(),
                    schematic.chests.size() + " (expected " + spec.chests() + ")");
        }
        LegacyTerrain terrain = new LegacyTerrain(42L, new GielinorBiomeLayers(42L));
        GielinorStructurePlanner planner = GielinorStructurePlanner.forSeed(42L);
        int planned = 0;
        for (int cx = -2; cx <= 2; cx++) {
            for (int cz = -2; cz <= 2; cz++) {
                planned += planner.plan(terrain, cx, cz).size();
            }
        }
        checks.check("GielinorStructurePlanner ran cleanly on seed 42", planned >= 0, "planned=" + planned);
    }
}
