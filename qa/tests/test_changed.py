#!/usr/bin/env python3
"""Self-tests for diff-based QA change detection. Stdlib only.

    python3 -B qa/tests/test_changed.py -v
"""
from __future__ import annotations

import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

QA = Path(__file__).resolve().parents[1]
REPO = QA.parent
sys.path.insert(0, str(QA))
sys.dont_write_bytecode = True

from runner import changed  # noqa: E402

SUITES = {
    "creative",
    "equipment",
    "gielinor",
    "prayer",
    "smoke",
    "stone",
    "teleport",
    "waystones",
    "woods",
}

TAGS = {
    "smoke",
    "fast",
    "creative",
    "ui",
    "prayer",
    "combat",
    "items",
    "scythe",
    "weapons",
    "armor",
    "progression",
    "visuals",
    "woods",
    "recipes",
    "altars",
    "stone",
    "fog",
    "air",
    "worldgen-map",
    "worldgen-chunks",
    "wilderness",
    "troll",
    "fossil",
    "trees",
    "saplings",
    "lumbridge",
    "footpaths",
    "village",
    "tour",
    "look",
    "teleport",
}

TESTS = {
    "smoke.world",
    "smoke.lockstep",
    "creative.own_tab",
    "prayer.progression",
    "prayer.book_and_ui",
    "equipment.scythe_mechanics",
    "equipment.weapon_models",
    "equipment.winged_armor",
    "woods.boats",
    "woods.altars",
    "stone.behavior",
    "gielinor.distant_fog",
    "gielinor.distant_fog_half",
    "gielinor.distant_fog_caves",
    "gielinor.any_seed",
    "gielinor.borders",
    "gielinor.classic_carvers",
    "teleport.round_trip",
}


def _git(cwd: Path, *args: str) -> str:
    proc = subprocess.run(
        ["git", "-C", str(cwd), *args],
        capture_output=True,
        text=True,
        check=False,
    )
    if proc.returncode != 0:
        raise AssertionError("git %s failed: %s" % (" ".join(args), proc.stderr.strip()))
    return proc.stdout.strip()


class PathSelectionTests(unittest.TestCase):
    def select(self, paths, suites=SUITES, tags=TAGS, tests=TESTS, root=None):
        return changed.select_from_paths(paths, set(suites), set(tags), set(tests), root=root)

    def test_prayer_java_client_assets_and_data(self):
        sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/prayer/PrayerService.java",
        ])
        self.assertEqual(sel["suites"], ["prayer"])
        self.assertEqual(sel["pictures_for"], [])
        self.assertEqual(sel["unmatched_paths"], [])

        client_sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/client/prayer/PrayerHud.java",
            "common/src/main/resources/assets/wildycraft/textures/gui/sprites/prayer/orb.png",
            "common/src/main/resources/assets/wildycraft/textures/item/dragon_bones.png",
            "common/src/main/resources/assets/wildycraft/textures/item/charred_bones.png",
            "common/src/main/resources/assets/wildycraft/textures/item/super_restore_4.png",
            "common/src/main/resources/data/wildycraft/tags/item/prayer_bones.json",
            "common/src/main/resources/assets/wildycraft/blockstates/bleached_prayer_altar.json",
        ])
        self.assertEqual(client_sel["suites"], ["prayer"])
        self.assertEqual(client_sel["pictures_for"], ["prayer"])
        self.assertEqual(client_sel["unmatched_paths"], [])

    def test_monk_selects_the_church_test_too(self):
        sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/prayer/MonkVillager.java",
            "common/src/main/resources/data/minecraft/tags/point_of_interest_type/acquirable_job_site.json",
            "common/versions/1.21.1/resources/data/c/tags/block/villager_job_sites.json",
            "common/versions/26.1.2/resources/data/wildycraft/villager_trade/monk/1/charcoal.json",
            "common/versions/26.1.2/resources/data/wildycraft/tags/villager_trade/monk/level_1.json",
            "common/versions/26.1.2/resources/data/wildycraft/trade_set/monk/level_1.json",
            "common/src/main/resources/assets/wildycraft/textures/entity/villager/profession/monk.png",
        ])
        self.assertEqual(sel["suites"], ["prayer"])
        self.assertEqual(sel["tags"], ["prayer"])
        self.assertEqual(sel["unmatched_paths"], [])

    def test_waystones_rule_and_hooks(self):
        sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/compat/WaystonesRule.java",
            "common/src/main/java/io/github/ike2117/wildycraft/compat/VillageWaystones.java",
            "common/src/main/java/io/github/ike2117/wildycraft/mixin/StructureTemplatePoolAccessor.java",
            "common/src/main/resources/data/waystones/worldgen/template_pool/village/misthalin/waystones.json",
            "common/src/main/resources/data/waystones/worldgen/template_pool/village/kharidian/waystones.json",
            "common/src/main/resources/data/waystones/worldgen/template_pool/village/fremennik/waystones.json",
            "common/src/main/resources/data/waystones/worldgen/template_pool/village/morytania/waystones.json",
            "forge/src/main/java/io/github/ike2117/wildycraft/forge/compat/WaystonesHook.java",
            "neoforge/src/main/java/io/github/ike2117/wildycraft/neoforge/compat/WaystonesHook.java",
        ])
        self.assertEqual(sel["suites"], ["teleport", "waystones"])
        self.assertEqual(sel["unmatched_paths"], [])

    def test_equipment_and_3d_pack_pictures(self):
        sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/equipment/ScytheCombat.java",
            "common/src/main/resources/data/wildycraft/tags/entity_type/scythe_large_targets.json",
        ])
        self.assertEqual(sel["suites"], ["equipment"])
        self.assertEqual(sel["pictures_for"], [])

        pack_sel = self.select([
            "common/packs/resourcepacks/wildycraft_3d/pack.png",
            "common/versions/26.1.2/packs/resourcepacks/wildycraft_3d/assets/wildycraft/models/item/scythe.json",
            "common/src/main/java/io/github/ike2117/wildycraft/client/equipment/ArmorWings.java",
            "common/src/main/resources/assets/wildycraft/textures/item/dragon_scimitar.png",
            "common/src/main/resources/assets/wildycraft/textures/item/abyssal_whip.png",
            "common/src/main/resources/assets/wildycraft/blockstates/mithril_ore.json",
        ])
        self.assertEqual(pack_sel["suites"], ["equipment"])
        self.assertEqual(pack_sel["pictures_for"], ["equipment"])
        self.assertEqual(pack_sel["unmatched_paths"], [])

    def test_teleport_and_chronicle(self):
        sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/world/teleport/ChronicleItem.java",
            "common/src/main/resources/data/wildycraft/tags/dimension_type/home_teleport_blocked.json",
        ])
        self.assertEqual(sel["suites"], ["teleport"])
        self.assertEqual(sel["pictures_for"], [])

        pic_sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/client/teleport/HomeCircle.java",
            "common/src/main/resources/assets/wildycraft/textures/item/chronicle.png",
            "common/src/main/resources/assets/wildycraft/textures/entity/home_teleport/props.png",
        ])
        self.assertEqual(pic_sel["suites"], ["teleport"])
        self.assertEqual(pic_sel["pictures_for"], ["teleport"])
        self.assertEqual(pic_sel["unmatched_paths"], [])

    def test_distant_fog_vs_air_vs_worldgen(self):
        fog_sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/client/world/DistantFog.java",
            "common/src/main/java/io/github/ike2117/wildycraft/mixin/client/FogRendererMixin.java",
            "common/src/main/resources/assets/wildycraft/shaders/include/distant_fog.glsl",
        ])
        self.assertEqual(fog_sel["tags"], ["fog"])
        self.assertEqual(fog_sel["pictures_for"], ["fog"])
        self.assertEqual(fog_sel["suites"], [])

        air_sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/client/world/GielinorAir.java",
            "common/src/main/java/io/github/ike2117/wildycraft/client/world/GielinorSky.java",
        ])
        self.assertEqual(air_sel["tags"], ["air", "fog"])
        self.assertEqual(air_sel["pictures_for"], ["air"])

    def test_lumbridge_castle(self):
        """Its place, its blocks and its loot also decide where the Chronicle arrives."""
        for path in ("common/src/main/java/io/github/ike2117/wildycraft/world/LumbridgeCastleStructure.java",
                     "common/src/main/java/io/github/ike2117/wildycraft/world/LumbridgePlacement.java",
                     "common/src/main/java/io/github/ike2117/wildycraft/world/LumbridgeBridgeLayout.java",
                     "common/src/main/java/io/github/ike2117/wildycraft/world/LumbridgeDockDesign.java",
                     "common/src/main/java/io/github/ike2117/wildycraft/world/LumbridgePaths.java",
                     "common/src/main/java/io/github/ike2117/wildycraft/mixin/ChunkGeneratorMixin.java",
                     "common/src/main/resources/data/wildycraft/worldgen/structure/lumbridge_bridge.json",
                     "common/src/main/resources/data/wildycraft/loot_table/chests/lumbridge_fishing.json",
                     "common/src/main/resources/data/wildycraft/structure/lumbridge_castle/castle.nbt"):
            sel = self.select([path])
            self.assertIn("lumbridge", sel["tags"], path)
            self.assertIn("teleport", sel["suites"], path)
            self.assertEqual(sel["unmatched_paths"], [], path)

    def test_footpaths(self):
        for name, pictures in (("FootpathPlanner", []), ("LumbridgeFootpaths", []), ("Footpaths", []), ("FootpathBridge", ["footpaths"])):
            sel = self.select(["common/src/main/java/io/github/ike2117/wildycraft/world/%s.java" % name])
            self.assertEqual((sel["tags"], sel["pictures_for"], sel["unmatched_paths"]), (["footpaths"], pictures, []), name)

    def test_misthalin_villages(self):
        data = "common/src/main/resources/data/wildycraft/"
        for path in ("common/src/main/java/io/github/ike2117/wildycraft/world/GielinorVillageStructure.java",
                     *("common/src/main/java/io/github/ike2117/wildycraft/world/Village%s.java" % name
                       for name in ("Ends", "Ground", "Lanes", "Piece", "Plan", "Slopes", "Style")),
                     data + "structure/misthalin_village/houses/church.nbt",
                     data + "loot_table/chests/misthalin_village_smithy.json",
                     data + "worldgen/template_pool/village/misthalin/houses.json",
                     data + "worldgen/processor_list/street_misthalin.json",
                     data + "worldgen/structure_set/misthalin_village.json",
                     data + "tags/worldgen/biome/has_structure/misthalin_village.json",
                     "common/versions/1.20.1/resources/data/wildycraft/structures/misthalin_village/streets/tee_01.nbt"):
            sel = self.select([path])
            self.assertEqual((sel["suites"], sel["tags"], sel["pictures_for"], sel["unmatched_paths"]), ([], ["village"], ["village"], []), path)

    def test_kharidian_villages(self):
        data = "common/src/main/resources/data/wildycraft/"
        for path in ("common/src/main/java/io/github/ike2117/wildycraft/world/VillageStyle.java",
                     data + "structure/kharidian_village/houses/sanctuary.nbt",
                     data + "loot_table/chests/kharidian_village_smithy.json",
                     data + "worldgen/template_pool/village/kharidian/houses.json",
                     data + "worldgen/processor_list/street_kharidian.json",
                     data + "worldgen/processor_list/zombie_kharidian.json",
                     data + "worldgen/template_pool/village/kharidian/zombie/houses.json",
                     data + "structure/kharidian_village/zombie/houses/sanctuary.nbt",
                     "common/versions/1.21.1/resources/data/neoforge/data_maps/worldgen/biome/villager_types.json",
                     "forge/src/main/java/io/github/ike2117/wildycraft/forge/ForgeVillagers.java",
                     data + "worldgen/structure_set/kharidian_village.json",
                     data + "tags/worldgen/biome/has_structure/kharidian_village.json",
                     "common/versions/1.20.1/resources/data/wildycraft/structures/kharidian_village/streets/tee_01.nbt"):
            sel = self.select([path])
            self.assertEqual((sel["suites"], sel["tags"], sel["pictures_for"], sel["unmatched_paths"]), ([], ["village"], ["village"], []), path)

    def test_fremennik_villages(self):
        data = "common/src/main/resources/data/wildycraft/"
        for path in (data + "structure/fremennik_village/houses/stave_shrine.nbt",
                     data + "structure/fremennik_village/zombie/houses/stave_shrine.nbt",
                     data + "loot_table/chests/fremennik_village_shrine.json",
                     data + "worldgen/template_pool/village/fremennik/houses.json",
                     data + "worldgen/processor_list/street_fremennik.json",
                     data + "worldgen/processor_list/zombie_fremennik.json",
                     data + "worldgen/structure_set/fremennik_village.json",
                     data + "tags/worldgen/biome/has_structure/fremennik_village.json",
                     "common/versions/1.20.1/resources/data/wildycraft/structures/fremennik_village/streets/tee_01.nbt"):
            sel = self.select([path])
            self.assertEqual((sel["suites"], sel["tags"], sel["pictures_for"], sel["unmatched_paths"]), ([], ["village"], ["village"], []), path)

    def test_morytania_villages(self):
        data = "common/src/main/resources/data/wildycraft/"
        for path in (data + "structure/morytania_village/houses/chapel.nbt",
                     data + "structure/morytania_village/villagers/baby.nbt",
                     data + "loot_table/chests/morytania_village_chapel.json",
                     data + "worldgen/template_pool/village/morytania/villagers.json",
                     data + "worldgen/processor_list/street_morytania.json",
                     data + "worldgen/structure_set/morytania_village.json",
                     data + "tags/worldgen/biome/has_structure/morytania_village.json",
                     "common/versions/1.20.1/resources/data/wildycraft/structures/morytania_village/streets/tee_01.nbt"):
            sel = self.select([path])
            self.assertEqual((sel["suites"], sel["tags"], sel["pictures_for"], sel["unmatched_paths"]), ([], ["village"], ["village"], []), path)

    def test_worldgen_carvers_features_and_dimension(self):
        carver_sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/world/carver/ClassicCaveCarver.java",
        ])
        self.assertEqual(carver_sel["tags"], ["worldgen-chunks"])
        self.assertEqual(carver_sel["suites"], [])

        lake_sel = self.select(["common/src/main/java/io/github/ike2117/wildycraft/world/FirmLakeFeature.java"])
        self.assertEqual((lake_sel["tags"], lake_sel["suites"], lake_sel["unmatched_paths"]), (["worldgen-chunks"], [], []))

        feature_sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/world/feature/GielinorTreeFeature.java",
        ])
        self.assertEqual(feature_sel["tags"], ["trees", "worldgen-chunks"])

        map_sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/world/GielinorBiomeSource.java",
            "common/src/main/resources/data/wildycraft/worldgen/density_function/gielinor/offset.json",
            "common/src/main/resources/data/wildycraft/dimension/gielinor.json",
            "common/versions/26.1.2/resources/data/wildycraft/dimension_type/gielinor.json",
        ])
        self.assertEqual(map_sel["tags"], ["tour", "trees", "worldgen-chunks", "worldgen-map"])
        self.assertEqual(map_sel["unmatched_paths"], [])

    def test_woods_boats_saplings_and_compat_altars(self):
        sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/world/boat/GielinorBoat.java",
            "common/src/main/java/io/github/ike2117/wildycraft/client/world/GielinorBoatRenderers.java",
            "common/src/main/java/io/github/ike2117/wildycraft/world/block/GielinorLogBlock.java",
            "forge/src/main/java/io/github/ike2117/wildycraft/forge/compat/EveryCompatAltars.java",
            "common/versions/26.1.2/resources/assets/wildycraft/blockstates/maple_shelf.json",
        ])
        self.assertEqual(sel["suites"], ["woods"])
        self.assertEqual(sel["tags"], [])
        self.assertEqual(sel["pictures_for"], ["woods"])
        self.assertEqual(sel["unmatched_paths"], [])

        sapling_sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/world/block/GielinorSaplingBlock.java",
            "common/src/main/resources/assets/wildycraft/textures/block/maple_sapling.png",
        ])
        self.assertEqual(sapling_sel["suites"], ["woods"])
        self.assertEqual(sapling_sel["tags"], ["saplings"])
        self.assertEqual(sapling_sel["pictures_for"], ["woods"])

    def test_village_blocks(self):
        data = "common/versions/1.20.1/resources/data/wildycraft/"
        plain = [
            "common/src/main/java/io/github/ike2117/wildycraft/world/block/VillageBlocks.java",
            "common/src/main/java/io/github/ike2117/wildycraft/world/block/StarWindowBlock.java",
            "common/src/main/java/io/github/ike2117/wildycraft/world/block/TimberedPlasterBlock.java",
            "common/src/main/java/io/github/ike2117/wildycraft/world/block/OtherPlanksTimberedPlasterRecipe.java",
            "common/src/main/java/io/github/ike2117/wildycraft/world/block/OtherPlanksStarWindowRecipe.java",
            data + "recipes/oak_timbered_plaster.json",
            data + "recipes/star_window.json",
            data + "recipes/sandstone_star_window.json",
            data + "tags/blocks/timbered_plasters.json",
            data + "recipes/spruce_star_window.json",
            data + "tags/blocks/wooden_star_windows.json",
        ]
        for path in plain:
            sel = self.select([path])
            self.assertEqual((sel["suites"], sel["tags"], sel["pictures_for"]), (["creative", "woods"], [], []), path)
        assets = "common/src/main/resources/assets/wildycraft/"
        for path in ("textures/block/dressed_stone.png", "textures/block/dressed_sandstone.png", "textures/block/sandstone_star_glass.png",
                     "textures/every_compat/timbered_plaster_cross.png", "blockstates/star_window.json"):
            self.assertEqual(self.select([assets + path])["pictures_for"], ["woods"], path)

    def test_forinthry_stone(self):
        sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/world/block/ForinthryStone.java",
            "common/src/main/resources/data/wildycraft/loot_table/blocks/forinthry_stone.json",
        ])
        self.assertEqual(sel["suites"], ["stone"])
        self.assertEqual(sel["pictures_for"], [])

        pic_sel = self.select([
            "common/src/main/resources/assets/wildycraft/textures/block/forinthry_cinder.png",
        ])
        self.assertEqual(pic_sel["suites"], ["stone"])
        self.assertEqual(pic_sel["pictures_for"], ["stone"])

    def test_wilderness_landmarks(self):
        data = "common/src/main/resources/data/wildycraft/"
        plain = [
            "common/src/main/java/io/github/ike2117/wildycraft/world/block/ObeliskBlocks.java",
            "common/src/main/java/io/github/ike2117/wildycraft/world/block/ObeliskBlock.java",
            data + "loot_table/chests/cinder_keep.json",
            "common/versions/1.20.1/resources/data/wildycraft/loot_tables/blocks/obelisk_lantern.json",
            data + "worldgen/structure_set/wilderness_sites.json",
            data + "worldgen/structure/wilderness_obelisk.json",
            "common/src/main/java/io/github/ike2117/wildycraft/world/WildernessPlacement.java",
            "common/src/main/java/io/github/ike2117/wildycraft/world/WildernessSites.java",
        ]
        shown = [
            "common/src/main/resources/assets/wildycraft/textures/block/obelisk_lantern.png",
            "common/versions/26.1.2/resources/assets/wildycraft/models/block/obelisk_lantern.json",
            data + "structure/wilderness_obelisk/obelisk.nbt",
            "common/versions/1.20.1/resources/data/wildycraft/structures/cinder_keep/keep.nbt",
        ]
        for path in plain + shown:
            with self.subTest(path=path):
                sel = self.select([path])
                self.assertEqual((sel["suites"], sel["tags"]), ([], ["wilderness", "worldgen-chunks"]))
                self.assertEqual(sel["pictures_for"], ["wilderness"] if path in shown else [])

    def test_monster_room_loot(self):
        sel = self.select(["common/src/main/resources/data/wildycraft/loot_table/chests/monster_room.json"])
        self.assertEqual(sel["tags"], ["wilderness", "worldgen-chunks"])
        self.assertEqual(sel["unmatched_paths"], [])

    def test_creative_tab(self):
        sel = self.select([
            "common/src/main/java/io/github/ike2117/wildycraft/WildycraftTab.java",
        ])
        self.assertEqual(sel["suites"], ["creative"])
        self.assertEqual(sel["tags"], [])
        self.assertEqual(sel["unmatched_paths"], [])

    def test_qa_test_class_lookup_against_real_repo(self):
        sel = self.select(
            ["common/src/qa/java/io/github/ike2117/wildycraft/qa/DistantFogHalfTests.java"],
            root=REPO,
        )
        self.assertEqual(sel["tests"], ["gielinor.distant_fog_half"])
        self.assertEqual(sel["suites"], [])
        self.assertEqual(sel["tags"], [])
        self.assertEqual(sel["unmatched_paths"], [])

        multi = self.select(
            ["common/src/qa/java/io/github/ike2117/wildycraft/qa/EquipmentTests.java"],
            root=REPO,
        )
        self.assertIn("equipment.scythe_mechanics", multi["tests"])
        self.assertEqual(multi["unmatched_paths"], [])

    def test_qa_server_tests_registry_supported(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            qa_dir = root / "common/src/qa/java/io/github/ike2117/wildycraft/qa"
            qa_dir.mkdir(parents=True)
            (qa_dir / "QaServerTests.java").write_text(
                'tests.put("smoke.lockstep", SmokeTests::lockstep);\n',
                encoding="utf-8",
            )
            sel = self.select(
                ["common/src/qa/java/io/github/ike2117/wildycraft/qa/SmokeTests.java"],
                root=root,
            )
            self.assertEqual(sel["tests"], ["smoke.lockstep"])
            self.assertEqual(sel["unmatched_paths"], [])

    def test_docs_only_vs_docs_with_code(self):
        docs_sel = self.select(["README.md", "qa/README.md", ".github/workflows/ci.yml", "LICENSE"])
        self.assertEqual(docs_sel["tags"], ["smoke"])
        self.assertEqual(docs_sel["suites"], [])
        self.assertEqual(docs_sel["unmatched_paths"], [])
        self.assertTrue(any("no gameplay files" in w.lower() for w in docs_sel["warnings"]))

        docs_no_tags = self.select(["README.md"], tags=set())
        self.assertEqual(docs_no_tags["suites"], ["smoke"])
        self.assertEqual(docs_no_tags["tags"], [])

        mixed_sel = self.select([
            "README.md",
            "common/src/main/java/io/github/ike2117/wildycraft/WildycraftTab.java",
        ])
        self.assertEqual(mixed_sel["suites"], ["creative"])
        self.assertEqual(mixed_sel["tags"], [])
        self.assertEqual(mixed_sel["warnings"], [])

    def test_shared_and_unmapped_files_warn(self):
        paths = [
            "common/src/main/java/io/github/ike2117/wildycraft/WildycraftMod.java",
            "common/src/main/java/io/github/ike2117/wildycraft/compat/ServerCompat.java",
            "common/src/main/java/io/github/ike2117/wildycraft/mixin/PlayerMixin.java",
            "build.gradle",
            "stonecutter.gradle",
            "qa/runner/cli.py",
            "qa/tests.json",
            "common/src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json",
            "common/src/qa/java/io/github/ike2117/wildycraft/qa/QaTests.java",
            "common/src/qa/java/io/github/ike2117/wildycraft/qa/QaContext.java",
        ]
        sel = self.select(paths, root=REPO)
        self.assertEqual(sel["tags"], ["smoke"])
        self.assertEqual(len(sel["unmatched_paths"]), len(paths))
        self.assertTrue(any("WildycraftMod.java" in w for w in sel["warnings"]))

        no_tags = self.select(["build.gradle"], tags=set())
        self.assertEqual(no_tags["suites"], ["smoke"])
        self.assertEqual(no_tags["unmatched_paths"], ["build.gradle"])

    def test_empty_selection_and_filtering(self):
        empty = self.select([])
        self.assertEqual(empty["tags"], ["smoke"])
        self.assertEqual(empty["suites"], [])
        self.assertTrue(empty["warnings"])

        filtered = self.select(
            ["common/src/main/java/io/github/ike2117/wildycraft/client/world/DistantFog.java"],
            suites={"smoke"},
            tags=set(),
            tests=set(),
        )
        self.assertEqual(filtered["suites"], ["smoke"])
        self.assertEqual(filtered["tags"], [])
        self.assertEqual(filtered["pictures_for"], [])

    def test_deduplication_and_windows_separators(self):
        sel = self.select([
            r".\common\src\main\java\io\github\ike2117\wildycraft\WildycraftTab.java",
            "common/src/main/java/io/github/ike2117/wildycraft/WildycraftTab.java",
        ])
        self.assertEqual(sel["suites"], ["creative"])
        self.assertEqual(sel["matched_paths"], [
            "common/src/main/java/io/github/ike2117/wildycraft/WildycraftTab.java",
        ])


class GitChangedFilesTests(unittest.TestCase):
    def _init_repo(self, path: Path) -> None:
        _git(path, "init", "-b", "main")
        _git(path, "config", "user.email", "qa@example.com")
        _git(path, "config", "user.name", "QA Bot")
        (path / ".gitignore").write_text("*.ignored\n", encoding="utf-8")
        (path / "README.md").write_text("hello\n", encoding="utf-8")
        (path / "tab.java").write_text("class A {}\n", encoding="utf-8")
        _git(path, "add", ".")
        _git(path, "commit", "-m", "initial")

    def test_main_branch_diffs_head_and_untracked(self):
        with tempfile.TemporaryDirectory() as tmp:
            repo = Path(tmp)
            self._init_repo(repo)
            (repo / "README.md").write_text("updated\n", encoding="utf-8")
            (repo / "new file.txt").write_text("untracked\n", encoding="utf-8")
            (repo / "skip.ignored").write_text("ignored\n", encoding="utf-8")
            paths, base = changed.changed_files(repo)
            self.assertEqual(paths, ["README.md", "new file.txt"])
            self.assertEqual(base, "HEAD")

    def test_feature_branch_uses_merge_base_with_main(self):
        with tempfile.TemporaryDirectory() as tmp:
            repo = Path(tmp)
            self._init_repo(repo)
            _git(repo, "checkout", "-b", "feature/fog")
            (repo / "DistantFog.java").write_text("class DistantFog {}\n", encoding="utf-8")
            _git(repo, "add", "DistantFog.java")
            _git(repo, "commit", "-m", "add fog")

            # Advance main so merge-base differs from main tip.
            _git(repo, "checkout", "main")
            (repo / "main_only.txt").write_text("main\n", encoding="utf-8")
            _git(repo, "add", "main_only.txt")
            _git(repo, "commit", "-m", "main change")

            _git(repo, "checkout", "feature/fog")
            (repo / "untracked.md").write_text("note\n", encoding="utf-8")

            paths, base = changed.changed_files(repo)
            self.assertEqual(paths, ["DistantFog.java", "untracked.md"])
            self.assertIn("merge-base with main", base)

    def test_explicit_ref_and_invalid_ref(self):
        with tempfile.TemporaryDirectory() as tmp:
            repo = Path(tmp)
            self._init_repo(repo)
            base_sha = _git(repo, "rev-parse", "HEAD")
            (repo / "tab.java").write_text("class A { int x; }\n", encoding="utf-8")
            _git(repo, "add", "tab.java")
            _git(repo, "commit", "-m", "edit tab")
            (repo / "extra.txt").write_text("extra\n", encoding="utf-8")

            paths, base = changed.changed_files(repo, ref=base_sha)
            self.assertEqual(paths, ["extra.txt", "tab.java"])
            self.assertIn(base_sha[:10], base)

            with self.assertRaises(changed.ChangedError):
                changed.changed_files(repo, ref="does-not-exist-ref")
            with self.assertRaises(changed.ChangedError):
                changed.changed_files(repo, ref="--output=/tmp/evil")

    def test_non_git_directory_raises(self):
        with tempfile.TemporaryDirectory() as tmp:
            with self.assertRaises(changed.ChangedError):
                changed.changed_files(Path(tmp))

    def test_select_changed_with_and_without_manifest_tags(self):
        with tempfile.TemporaryDirectory() as tmp:
            repo = Path(tmp)
            self._init_repo(repo)
            tab_path = repo / "common/src/main/java/io/github/ike2117/wildycraft/WildycraftTab.java"
            tab_path.parent.mkdir(parents=True)
            tab_path.write_text("class WildycraftTab {}\n", encoding="utf-8")

            manifest_with_tags = [
                {"id": "smoke.world", "tags": ["smoke", "fast"]},
                {"id": "creative.own_tab", "tags": ["creative", "ui"]},
            ]
            sel = changed.select_changed(repo, manifest_with_tags)
            self.assertEqual(sel["suites"], ["creative"])
            self.assertEqual(sel["base"], "HEAD")
            self.assertEqual(sel["unmatched_paths"], [])

            manifest_no_tags = [
                {"id": "smoke.world"},
                {"id": "creative.own_tab"},
            ]
            sel_plain = changed.select_changed(repo, manifest_no_tags)
            self.assertEqual(sel_plain["suites"], ["creative"])
            self.assertEqual(sel_plain["tags"], [])
            self.assertEqual(sel_plain["base"], "HEAD")

    def test_cross_cutting_regressions_against_real_repo(self):
        real_manifest = json.loads((REPO / "qa" / "tests.json").read_text(encoding="utf-8"))["tests"]
        known_suites, known_tags, known_tests = changed._known_from_manifest(real_manifest)

        # Editing GielinorTourTests.java must enable pictures_for tour so client tour methods actually run.
        sel_tour = changed.select_from_paths(
            ["common/src/qa/java/io/github/ike2117/wildycraft/qa/GielinorTourTests.java"],
            known_suites, known_tags, known_tests, root=REPO,
        )
        self.assertIn("gielinor.tour_heartland", sel_tour["tests"])
        self.assertIn("tour", sel_tour["pictures_for"])

        # OtherPlanksAltarRecipe.java touches both prayer and woods (woods.altar_recipe).
        sel_altar = changed.select_from_paths(
            ["common/src/main/java/io/github/ike2117/wildycraft/prayer/OtherPlanksAltarRecipe.java",
             "common/src/main/java/io/github/ike2117/wildycraft/crafting/OtherPlanksRecipe.java"],
            known_suites, known_tags, known_tests, root=REPO,
        )
        self.assertEqual(sel_altar["suites"], ["prayer", "woods"])

        # PlantedTreeFeature.java touches saplings in addition to trees/worldgen-chunks.
        sel_tree = changed.select_from_paths(
            ["common/src/main/java/io/github/ike2117/wildycraft/world/feature/PlantedTreeFeature.java"],
            known_suites, known_tags, known_tests, root=REPO,
        )
        self.assertIn("saplings", sel_tree["tags"])
        self.assertIn("trees", sel_tree["tags"])

        # forinthry_cinder loot table touches both stone and wilderness (gielinor.cinder).
        sel_cinder = changed.select_from_paths(
            ["common/src/main/resources/data/wildycraft/loot_table/blocks/forinthry_cinder.json"],
            known_suites, known_tags, known_tests, root=REPO,
        )
        self.assertIn("stone", sel_cinder["suites"])
        self.assertIn("wilderness", sel_cinder["tags"])


if __name__ == "__main__":
    unittest.main()
