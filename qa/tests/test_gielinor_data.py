#!/usr/bin/env python3
"""Checks that Gielinor's data files are the ones tools/gielinor/generate.py writes."""
import gzip
import json
import re
import struct
import subprocess
import sys
import unittest
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


def read_nbt(data):
    """What is in a file of the game's binary format, without the code that writes ours: names and lists as Python has them."""
    at = 0

    def take(form):
        nonlocal at
        value = struct.unpack_from(">" + form, data, at)
        at += struct.calcsize(">" + form)
        return value[0]

    def text():
        nonlocal at
        size = take("H")
        at += size
        return data[at - size:at].decode("utf-8")

    def value(kind):
        if kind == 3:
            return take("i")
        if kind == 6:
            return take("d")
        if kind == 8:
            return text()
        if kind == 9:
            inner = take("b")
            return [value(inner) for _ in range(take("i"))]
        if kind != 10:
            raise ValueError("a tag of kind %d" % kind)
        found = {}
        for inner in iter(lambda: take("b"), 0):
            name = text()
            found[name] = value(inner)
        return found

    kind, name = take("b"), text()
    found = value(kind)
    if name or at != len(data):
        raise ValueError("more than one thing in the file")
    return found


def land(rule):
    """The blocks that a rule can place."""
    if rule["type"] == "minecraft:condition":
        return land(rule["then_run"])
    if rule["type"] == "minecraft:block":
        return {rule["result_state"]["Name"]}
    return {block for part in rule["sequence"] for block in land(part)}


class GielinorData(unittest.TestCase):
    def test_files_are_generated(self):
        run = subprocess.run([sys.executable, "-B", str(ROOT / "tools/gielinor/generate.py"), "--check"],
                             stdout=subprocess.PIPE, stderr=subprocess.STDOUT, universal_newlines=True, timeout=60)
        self.assertEqual(run.returncode, 0, run.stdout)

    def test_no_file_is_left_over(self):
        sys.path.insert(0, str(ROOT / "tools/gielinor"))
        sys.dont_write_bytecode = True
        import generate
        known = {str(ROOT / path) for path in generate.build()}
        for folder in ("common/src/main/resources", *("common/versions/%s/resources" % v for v in generate.VERSIONS)):
            for path in (ROOT / folder / "data/wildycraft/worldgen").rglob("*.json"):
                self.assertIn(str(path), known, "nothing writes this file any more")
            for path in (ROOT / folder / "data/wildycraft").rglob("*.nbt"):
                self.assertIn(str(path), known, "nothing writes this file any more")

    def test_structures_are_complete(self):
        """Every block and item of the mod that they use exists, chests have their loot, and all versions have the same files."""
        sys.path.insert(0, str(ROOT / "tools/gielinor"))
        sys.dont_write_bytecode = True
        import generate
        import structures
        assets = ROOT / "common/src/main/resources/assets/wildycraft"
        blocks = {"wildycraft:" + path.stem for path in (assets / "blockstates").glob("*.json")}
        items = {"wildycraft:" + path.stem for path in (assets / "items").glob("*.json")}
        files = generate.build()
        for name, build in structures.STRUCTURES.items():
            made = build()
            for template in made["templates"].values():
                names = {state["Name"] for state in template["palette"]}
                self.assertEqual({each for each in names if each.startswith("wildycraft:")} - blocks, set())
                jigsaws = [each["nbt"]["name"] for each in template["blocks"] if each.get("nbt", {}).get("id") == "minecraft:jigsaw"]
                # A village is joined from pieces. Everything else is one piece about its anchor.
                if name.endswith("_village"):
                    self.assertTrue(jigsaws)
                    self.assertNotIn(structures.ANCHOR, jigsaws)
                else:
                    self.assertEqual(jigsaws.count(structures.ANCHOR), 1, name)
                for table in {each["nbt"]["LootTable"] for each in template["blocks"] if "LootTable" in each.get("nbt", {})}:
                    self.assertIn(table.split(":")[1], made["loot"])
            for table in made["loot"].values():
                found = {entry["name"] for pool in table["pools"] for entry in pool["entries"] if "name" in entry}
                self.assertEqual({each for each in found if each.startswith("wildycraft:")} - items, set())
        for path, value in files.items():
            if path.endswith(".nbt"):
                self.assertEqual(gzip.decompress(value)[:3], b"\x0a\x00\x00", path)

    def test_chaos_temple_has_its_details(self):
        """Read from the files themselves: what newer versions store in another way is there in the way of 1.20.1, which they convert."""
        for path in ("common/src/main/resources/data/wildycraft/structure", "common/versions/1.20.1/resources/data/wildycraft/structures"):
            template = read_nbt(gzip.decompress((ROOT / path / "chaos_temple/nave.nbt").read_bytes()))
            self.assertEqual(template["DataVersion"], 3465)
            blocks = [(template["palette"][each["state"]], each.get("nbt"), each["pos"]) for each in template["blocks"]]
            self.assertEqual([state.get("Properties") for state, _, _ in blocks if state["Name"] == "minecraft:chain"], [{"axis": "y"}] * 8)
            self.assertEqual([(state["Name"], state["Properties"]) for state, _, _ in blocks if state["Name"].endswith("banner")],
                             [("minecraft:red_wall_banner", {"facing": "south"})] * 5)
            for state, nbt, _ in blocks:
                if state["Name"].endswith("banner"):
                    self.assertEqual(nbt, {"id": "minecraft:banner", "Patterns": [
                        {"Pattern": name, "Color": 15} for name in ("gru", "gru", "sku", "bts")]})
            self.assertEqual([nbt for state, nbt, _ in blocks if state["Name"] == "minecraft:chest"],
                             [{"id": "minecraft:chest", "LootTable": "wildycraft:chests/chaos_temple"}])
            self.assertFalse([state for state, _, _ in blocks if "spawner" in state["Name"]])
            guards = json.loads((ROOT / "common/src/main/resources/data/wildycraft/worldgen/structure/chaos_temple.json").read_text(encoding="utf-8"))["guards"]
            for low, high, size in zip(guards["from"], guards["to"], template["size"]):
                self.assertTrue(0 <= low <= high < size, "guards appear outside of the template")

    def test_chaos_temple_loot(self):
        """Up to adamant, with a small chance of a rune bar or dragon bones and nothing better."""
        for path in ("common/src/main/resources/data/wildycraft/loot_table", "common/versions/1.20.1/resources/data/wildycraft/loot_tables"):
            pools = json.loads((ROOT / path / "chests/chaos_temple.json").read_text(encoding="utf-8"))["pools"]
            chance = {}
            for pool in pools:
                total = sum(entry["weight"] for entry in pool["entries"])
                for entry in pool["entries"]:
                    chance[entry.get("name")] = entry["weight"] / total
            self.assertLessEqual({"wildycraft:" + name for name in (
                "big_bones", "charred_bones", "prayer_potion_2", "prayer_potion_3", "mithril_bar", "adamant_bar", "mithril_scimitar", "mithril_med_helm",
                "adamant_scimitar", "adamant_med_helm", "rune_bar", "dragon_bones")}, set(chance))
            for rare in ("wildycraft:rune_bar", "wildycraft:dragon_bones"):
                self.assertLess(chance[rare], 0.05, rare)
            best = re.compile(r"rune_|raw_runite|runite_|dragon_|torva_|bandos_|abyssal_|primordial_|avernic_|scythe_|neitiznot|fighter_torso|superior_bones|"
                              r"boss_remains|kraken_|chronicle|altar|netherite|diamond|elytra|enchanted_golden_apple|totem_of_undying|spawner|_spawn_egg")
            self.assertEqual({name for name in chance if name and best.search(name)}, {"wildycraft:rune_bar", "wildycraft:dragon_bones"})

    def test_no_damaged_loot(self):
        """Owner's rule: what a chest holds is new."""
        for path in ("common/src/main/resources/data/wildycraft/loot_table", "common/versions/1.20.1/resources/data/wildycraft/loot_tables"):
            tables = list((ROOT / path / "chests").glob("*.json"))
            self.assertGreaterEqual(len(tables), 6)
            for table in tables:
                self.assertNotIn("set_damage", table.read_text(encoding="utf-8"), table.name)

    def test_monster_room_loot(self):
        """Vanilla's dungeon chest and a little of the mod's: up to adamant bars, and mithril gear."""
        sys.path.insert(0, str(ROOT / "tools/gielinor"))
        sys.dont_write_bytecode = True
        import structures
        items = {"wildycraft:" + path.stem for path in (ROOT / "common/src/main/resources/assets/wildycraft/items").glob("*.json")}
        best = re.compile(r"rune_|runite|dragon|adamant_(?!bar)|netherite|diamond|totem|elytra")
        for old in (False, True):
            names = {entry["name"] for pool in structures.monster_room_loot(old)["pools"] for entry in pool["entries"] if "name" in entry}
            ours = {name for name in names if name.startswith("wildycraft:")}
            self.assertEqual(ours, {"wildycraft:" + name for name in (
                "big_bones", "prayer_potion_1", "prayer_potion_2", "mithril_bar", "adamant_bar", "mithril_scimitar", "mithril_med_helm")})
            self.assertEqual(ours - items, set())
            self.assertEqual({name for name in names if best.search(name)}, {"minecraft:diamond_horse_armor"})

    def templates(self, name):
        """The blocks of a template as (state, data, position), once for each of its two copies."""
        for path in ("common/src/main/resources/data/wildycraft/structure", "common/versions/1.20.1/resources/data/wildycraft/structures"):
            template = read_nbt(gzip.decompress((ROOT / path / (name + ".nbt")).read_bytes()))
            self.assertEqual((template["DataVersion"], template["entities"]), (3465, []))
            yield template["size"], [(template["palette"][each["state"]], each.get("nbt"), each["pos"]) for each in template["blocks"]]

    def test_wilderness_obelisk_has_its_details(self):
        """Four posts on a deck, and nothing to open or to fight."""
        for size, blocks in self.templates("wilderness_obelisk/obelisk"):
            self.assertEqual(size, [20, 8, 20])
            names = [state["Name"] for state, _, _ in blocks]
            for name, count in {"eye_runestone": 5, "trident_runestone": 4, "inlay_tile": 16, "lantern": 4, "capstone": 4}.items():
                self.assertEqual(names.count("wildycraft:obelisk_" + name), count, name)
            self.assertEqual([pos for state, nbt, pos in blocks if nbt], [[9, 0, 10]], "only the anchor has data")
            self.assertFalse([name for name in names if "spawner" in name or "chest" in name])

    def test_cinder_keep_has_its_details(self):
        """In the way of 1.20.1, as for the chaos temple."""
        for size, blocks in self.templates("cinder_keep/keep"):
            self.assertEqual(size, [19, 24, 23])
            names = [state["Name"] for state, _, _ in blocks]
            self.assertEqual([state["Properties"] for state, _, _ in blocks if state["Name"] == "minecraft:chain"], [{"axis": "y"}] * 2)
            for name, count in {"iron_chain": 0, "jigsaw": 1, "brewing_stand": 1, "campfire": 2, "barrel": 5, "skeleton_skull": 3, "wither_skeleton_skull": 2,
                                "chest": 1, "spawner": 0, "stripped_charred_log": 0}.items():
                self.assertEqual(names.count("minecraft:" + name), count, name)
            self.assertEqual(names.count("wildycraft:stripped_charred_log"), 3)
            self.assertEqual({state["Properties"]["lit"] for state, _, _ in blocks if state["Name"] == "minecraft:campfire"}, {"true"})
            banners = [(state["Name"], state["Properties"]["facing"], nbt) for state, nbt, _ in blocks if state["Name"].endswith("banner")]
            cloth = {"id": "minecraft:banner", "Patterns": [{"Pattern": name, "Color": 15} for name in ("gru", "sku", "bts")]}
            self.assertCountEqual(banners, [("minecraft:red_wall_banner", side, cloth) for side in ("south", "west")])
            self.assertEqual([(nbt, pos) for state, nbt, pos in blocks if state["Name"] == "minecraft:chest"],
                             [({"id": "minecraft:chest", "LootTable": "wildycraft:chests/cinder_keep"}, [10, 15, 2])])

    def test_wilderness_landmarks_keep_apart(self):
        """Obelisks and temples share a grid, and keeps, which are more frequent and spread by the land, keep off its places."""
        folder = ROOT / "common/src/main/resources/data/wildycraft/worldgen/structure_set"
        sites, keeps = [json.loads((folder / (name + ".json")).read_text(encoding="utf-8")) for name in ("wilderness_sites", "cinder_keep")]
        self.assertEqual([each["structure"] for each in sites["structures"]], ["wildycraft:wilderness_obelisk", "wildycraft:chaos_temple"])
        self.assertEqual([each["structure"] for each in keeps["structures"]], ["wildycraft:cinder_keep"])
        # StructureSites looks up to 36 blocks away, and a keep's path reaches 17 blocks from its middle.
        placement = keeps["placement"]
        self.assertGreater(16 * sites["placement"]["separation"], 2 * (36 + 17))
        self.assertGreater(16 * placement["apart"], 2 * (36 + 17))
        # Squares that take their turns at the same time do not look at each other.
        self.assertLessEqual(placement["apart"], placement["spacing"])
        self.assertEqual(placement["other_set"], "wildycraft:wilderness_sites")
        self.assertGreaterEqual(16 * placement["off_others"], 2 * 36 + 17 + 17)
        structure = json.loads((folder.parent / "structure/cinder_keep.json").read_text(encoding="utf-8"))
        self.assertEqual(placement["room"], structure["room"])

    def test_cinder_keep_loot(self):
        """Bones and potions. Whoever wants metal or gear has to face the temple's guards."""
        for path in ("common/src/main/resources/data/wildycraft/loot_table", "common/versions/1.20.1/resources/data/wildycraft/loot_tables"):
            pools = json.loads((ROOT / path / "chests/cinder_keep.json").read_text(encoding="utf-8"))["pools"]
            names = {entry["name"] for pool in pools for entry in pool["entries"] if "name" in entry}
            self.assertLessEqual({"minecraft:bone"} | {"wildycraft:" + name for name in (
                "big_bones", "charred_bones", "prayer_potion_1", "prayer_potion_4", "super_restore_1", "prayer_regeneration_potion_2")}, names)
            best = re.compile(r"mithril|adamant|rune_|runite|dragon|torva_|bandos_|abyssal_|primordial_|avernic_|scythe|neitiznot|fighter_torso|superior|"
                              r"boss_remains|kraken_|chronicle|altar|netherite|diamond|elytra|enchanted|totem|spawner|_spawn_egg|_bar$|ingot|_sword|_helm|obelisk")
            self.assertEqual({name for name in names if best.search(name)}, set())

    def test_obelisk_blocks_are_complete(self):
        """Each has its looks in every version, its name and its place among what pickaxes dig. None drops anything or has a recipe."""
        sys.path.insert(0, str(ROOT / "tools/gielinor"))
        sys.dont_write_bytecode = True
        import generate
        import obelisk_blocks
        assets = ROOT / "common/src/main/resources/assets/wildycraft"

        def load(path):
            return json.loads(path.read_text(encoding="utf-8"))

        names = load(assets / "lang/en_us.json")
        old = ROOT / "common/versions/1.20.1/resources/data"
        new = ROOT / "common/src/main/resources/data"
        dug = [load(path)["values"] for path in (new / "minecraft/tags/block/mineable/pickaxe.json", old / "minecraft/tags/blocks/mineable/pickaxe.json")]
        used = set()
        for name in obelisk_blocks.BLOCKS:
            self.assertIn("block.wildycraft." + name, names)
            for tag in dug:
                self.assertIn("wildycraft:" + name, tag)
            for path in (new / "wildycraft/loot_table/blocks", old / "wildycraft/loot_tables/blocks"):
                self.assertEqual(load(path / (name + ".json")), {"type": "minecraft:block", "random_sequence": "wildycraft:blocks/" + name})
            self.assertEqual(load(assets / ("models/item/%s.json" % name)), {"parent": "wildycraft:block/" + name})
            self.assertEqual(load(assets / ("items/%s.json" % name))["model"]["model"], "wildycraft:block/" + name)
            for version, word in {"1.20.1": "forge_data", "1.21.1": "neoforge_data", "26.1.2": "light_emission"}.items():
                own = ROOT / ("common/versions/%s/resources/assets/wildycraft" % version) if name in obelisk_blocks.LIT else assets
                model = load(own / ("models/block/%s.json" % name))
                self.assertEqual(sum(word in element for element in model["elements"]), int(name in obelisk_blocks.LIT), (name, version))
                used |= {texture.split("/")[1] for texture in model["textures"].values()}
        pictures = {path.stem for path in (assets / "textures/block").glob("obelisk_*.png")}
        self.assertEqual(used - {"forinthry_stone"}, pictures)
        for picture in pictures:
            path = assets / ("textures/block/%s.png" % picture)
            moves = path.with_name(path.name + ".mcmeta").is_file()
            self.assertEqual(moves, picture.endswith(("_glow", "_core")), picture)
            self.assertEqual(struct.unpack(">II", path.read_bytes()[16:24]), (16, 64 if moves else 16), picture)
        for folder in (new, *(ROOT / ("common/versions/%s/resources/data" % version) for version in generate.VERSIONS)):
            for path in (each for kind in ("recipe", "recipes") for each in folder.glob("*/%s/**/*.json" % kind)):
                self.assertNotIn("wildycraft:obelisk_", path.read_text(encoding="utf-8"), path)

    def test_obelisk_textures_are_painted(self):
        """The pictures are the ones that the script paints. Only the pixels count, as not every Python compresses alike."""
        sys.path.insert(0, str(ROOT / "tools/gielinor"))
        sys.dont_write_bytecode = True
        import obelisk_textures

        def pixels(data):
            at = data.index(b"IDAT")
            return zlib.decompress(data[at + 4:at + 4 + struct.unpack(">I", data[at - 4:at])[0]])

        for name, (painter, frames) in obelisk_textures.pictures().items():
            path = obelisk_textures.FOLDER / ("obelisk_%s.png" % name)
            self.assertEqual(pixels(path.read_bytes()), pixels(obelisk_textures.png(painter, frames)), name)

    def test_village_blocks_are_complete(self):
        """Each has its looks, a name, a recipe, a drop and its place among what axes or pickaxes break, in every version that has its wood."""
        sys.path.insert(0, str(ROOT / "tools/gielinor"))
        sys.dont_write_bytecode = True
        import generate
        import village_blocks

        def load(path):
            return json.loads(path.read_text(encoding="utf-8"))

        shared = ROOT / "common/src/main/resources"
        names = load(shared / "assets/wildycraft/lang/en_us.json")
        self.assertEqual(names["block_type.wildycraft.timbered_plaster"], "%s Timbered Plaster")
        self.assertEqual(names["block_type.wildycraft.star_window"], "%s Star Window")
        used = set()
        for version, count in (("1.20.1", 18), ("1.21.1", 18), ("26.1.2", 19)):
            own, s = ROOT / ("common/versions/%s/resources" % version), "s" if version == "1.20.1" else ""
            plasters = ["%s_timbered_plaster" % wood for wood in village_blocks.plasters(version)]
            framed = ["%s_star_window" % wood for wood in village_blocks.plasters(version)]
            self.assertEqual(len(set(plasters)), count)

            def find(path):
                (found,) = [root / path for root in (shared, own) if (root / path).is_file()]
                return found

            for kind in ("block", "item"):
                for tag, members in (("timbered_plasters", plasters), ("wooden_star_windows", framed)):
                    values = load(own / ("data/wildycraft/tags/%s%s/%s.json" % (kind, s, tag)))["values"]
                    self.assertEqual(values, ["wildycraft:" + name for name in members])
            axes = load(own / ("data/minecraft/tags/block%s/mineable/axe.json" % s))["values"]
            self.assertLessEqual({"#wildycraft:timbered_plasters", "#wildycraft:wooden_star_windows"}, set(axes))
            kept = load(own / ("data/minecraft/tags/item%s/non_flammable_wood.json" % s))["values"]
            self.assertLessEqual({"wildycraft:%s_star_window" % wood for wood in ("crimson", "warped", "charred")}, set(kept))
            dug = (own if s else shared) / ("data/minecraft/tags/block%s/mineable/pickaxe.json" % s)
            windows = ("star_window", "sandstone_star_window")
            self.assertLessEqual({"wildycraft:" + name for name in windows}, set(load(dug)["values"]))
            for name in (*windows, *framed, *plasters):
                self.assertIn("block.wildycraft." + name, names)
                made = load(own / ("data/wildycraft/recipe%s/%s.json" % (s, name)))["result"]
                self.assertEqual(made, {"item" if s else "id": "wildycraft:" + name, "count": 4})
                self.assertTrue((own / ("data/wildycraft/advancement%s/recipes/building_blocks/%s.json" % (s, name))).is_file())
                loot = load((own if s else find("data/wildycraft/loot_table/blocks/%s.json" % name).parents[4]) / (
                    "data/wildycraft/loot_table%s/blocks/%s.json" % (s, name)))
                self.assertEqual(loot["pools"][0]["entries"], [{"type": "minecraft:item", "name": "wildycraft:" + name}])
                find("assets/wildycraft/items/%s.json" % name), find("assets/wildycraft/models/item/%s.json" % name)
                for look in load(find("assets/wildycraft/blockstates/%s.json" % name))["variants"].values():
                    model = load(find("assets/wildycraft/models/block/%s.json" % look["model"].split("/")[1]))
                    for texture in model["textures"].values():
                        texture = texture["sprite"] if isinstance(texture, dict) else texture
                        if texture.startswith("#"):
                            continue
                        used.add(find("assets/wildycraft/textures/%s.png" % texture.split(":")[1]))
        import village_textures
        painted = set(village_textures.pictures())
        self.assertEqual(used, {path for path in painted if path.parent != village_textures.MASKS})
        there = {path for root in (shared, *(ROOT / ("common/versions/%s/resources" % version) for version in generate.VERSIONS))
                 for pattern in ("*timbered_plaster*.png", "*star_window*.png") for path in root.rglob(pattern)}
        self.assertEqual(there - painted, set())

    def test_village_textures_are_painted(self):
        """As those of the obelisk. What Every Compat may recolor are exactly the pixels that differ from wood to wood."""
        sys.path.insert(0, str(ROOT / "tools/gielinor"))
        sys.dont_write_bytecode = True
        import village_textures as textures

        def pixels(data):
            at = data.index(b"IDAT")
            return zlib.decompress(data[at + 4:at + 4 + struct.unpack(">I", data[at - 4:at])[0]])

        for path, painter in textures.pictures().items():
            self.assertEqual(pixels(path.read_bytes()), pixels(textures.png(painter, 1)), path.name)
        for pattern in textures.PATTERNS:
            mask = textures.pictures()[textures.MASKS / ("timbered_plaster_%s.png" % pattern)]
            oak, spruce = (textures.timbered(textures.WOODS[wood], textures.PLASTER, pattern) for wood in ("oak", "spruce"))
            for u, v in ((u, v) for u in range(16) for v in range(16)):
                self.assertEqual(mask(u, v, 0) is None, oak(u, v, 0) != spruce(u, v, 0), (pattern, u, v))

    def village_templates(self, village, altar_house, land):
        """{path within the village: ({position: block with its properties}, its data by position)} as the files have them."""
        folder = ROOT / "common/src/main/resources/data/wildycraft/structure" / village
        old = ROOT / "common/versions/1.20.1/resources/data/wildycraft/structures" / village
        paths = sorted(path.relative_to(folder) for path in folder.rglob("*.nbt"))
        self.assertEqual(paths, sorted(path.relative_to(old) for path in old.rglob("*.nbt")))
        found = {}
        for path in paths:
            self.assertEqual((folder / path).read_bytes(), (old / path).read_bytes(), path)
            template = read_nbt(gzip.decompress((folder / path).read_bytes()))
            self.assertEqual(template["DataVersion"], 3465, path)
            if path.as_posix() in ("houses/%s.nbt" % altar_house, "zombie/houses/%s.nbt" % altar_house):
                # Who becomes the Monk, right in front of the altar.
                (monk,), altar = template["entities"], next(i for i, each in enumerate(template["palette"]) if each["Name"] == "wildycraft:prayer_altar")
                x, y, z = next(each["pos"] for each in template["blocks"] if each["state"] == altar)
                self.assertEqual((monk["blockPos"], monk["pos"]), ([x, y, z + 1], [x + 0.5, y, z + 1.5]))
                # A zombie has been one already, and stays until somebody comes.
                is_lost = path.parts[0] == "zombie"
                self.assertEqual((monk["nbt"]["id"], monk["nbt"]["VillagerData"]["profession"], monk["nbt"].get("PersistenceRequired")),
                                 ("minecraft:zombie_villager", "wildycraft:monk", 1) if is_lost else ("minecraft:villager", "minecraft:none", None))
                # One that hangs in the air when it first looks for work walks off to another place.
                self.assertEqual((monk["nbt"]["VillagerData"]["type"], monk["nbt"]["OnGround"]), (land, 1))
            elif path.parts[0] == "villagers":
                self.check_villager(path.stem, template, land)
            else:
                self.assertEqual(template["entities"], [], "nothing but blocks")
            names = []
            for state in template["palette"]:
                more = ",".join("%s=%s" % each for each in sorted(state.get("Properties", {}).items()))
                names.append(state["Name"] + ("[%s]" % more if more else ""))
            found[path.with_suffix("").as_posix()] = ({tuple(each["pos"]): names[each["state"]] for each in template["blocks"]},
                                                      {tuple(each["pos"]): each["nbt"] for each in template["blocks"] if "nbt" in each})
        return found

    def check_villager(self, name, template, land):
        """A village that has people of its own, whom later changes can tell from the Monk. Otherwise they are as vanilla's."""
        (one,) = template["entities"]
        nbt = one["nbt"]
        self.assertEqual((nbt["id"], nbt["OnGround"], nbt["Tags"]), ("minecraft:villager", 1, ["wildycraft:morytania_villager"]), name)
        self.assertEqual((nbt["VillagerData"]["type"], nbt["VillagerData"]["profession"]), (land, "minecraft:nitwit" if name == "nitwit" else "minecraft:none"), name)
        self.assertEqual(nbt.get("Age", 0) < 0, name == "baby")

    def misthalin(self):
        return self.village_templates("misthalin_village", "church", "minecraft:plains")

    def kharidian(self, lost=False):
        """Those of villages with people, or else of abandoned ones, by the same names."""
        made = self.village_templates("kharidian_village", "sanctuary", "minecraft:desert")
        return {name.removeprefix("zombie/"): each for name, each in made.items() if name.startswith("zombie/") == lost}

    def fremennik(self, lost=False):
        made = self.village_templates("fremennik_village", "stave_shrine", "minecraft:snow")
        return {name.removeprefix("zombie/"): each for name, each in made.items() if name.startswith("zombie/") == lost}

    def morytania(self):
        """All but the people."""
        made = self.village_templates("morytania_village", "chapel", "minecraft:swamp")
        return {name: each for name, each in made.items() if not name.startswith("villagers/")}

    def test_misthalin_village_templates(self):
        made = self.misthalin()
        self.assertEqual(sorted(name for name in made if not name.startswith(("streets/", "terminators/"))),
                         ["houses/" + name for name in ("church", "drover", "forge", "granary", "hearth", "low_cottage", "merchant", "weaver")]
                         + ["town_centers/market_square"])
        other = re.compile("(?<!dark_)(spruce|birch|jungle|acacia|dark_oak|mangrove|cherry|bamboo|crimson|warped|pale_oak|willow|yew|magic|maple|teak|mahogany)_"
                           "(planks|log|wood|stairs|slab|fence|fence_gate|door|trapdoor|sign|leaves|timbered_plaster|star_window|button|pressure_plate)")
        for name, (blocks, _) in made.items():
            for block in set(blocks.values()):
                self.assertNotRegex(block, r"short_grass|iron_chain|copper_(lantern|chain|bars|chest)|_shelf|_frame\b|minecraft:(tuff|crafter|trial)", name)
                self.assertNotRegex(block, other, "%s has a second wood" % name)

    def test_village_buildings_can_be_walked(self):
        """Nothing in them floats, and one gets to all that they offer, and out again."""
        sys.path[:0] = [str(ROOT / "tools/gielinor"), str(ROOT / "qa/tests")]
        sys.dont_write_bytecode = True
        import village_drawing
        import village_walk
        for name, (blocks, data) in [*self.misthalin().items(), *self.kharidian().items(), *self.kharidian(lost=True).items(),
                                     *self.fremennik().items(), *self.fremennik(lost=True).items(), *self.morytania().items()]:
            if name.startswith(("streets/", "terminators/")):
                continue
            # As the game leaves them: jigsaw blocks become what they stand for.
            final = {pos: data[pos]["final_state"] if "jigsaw" in block else block for pos, block in blocks.items()}
            solid = {pos: block.replace("minecraft:", "") for pos, block in final.items() if block not in ("minecraft:air", "minecraft:structure_void")}
            self.assertEqual(village_drawing.loose(solid), [], "%s has blocks that hang on nothing" % name)
            area = (0, 0, max(pos[0] for pos in blocks), max(pos[2] for pos in blocks))
            self.assertEqual(village_walk.check_walk(solid, area), [], name)

    def test_every_desert_awning_can_be_built(self):
        """The files have one of the kinds in desert_drawing.AWNINGS. The others stay ready to be picked."""
        import desert_drawing
        import desert_village
        import village_drawing
        import village_walk
        picked = desert_drawing.AWNING
        try:
            for desert_drawing.AWNING in desert_drawing.AWNINGS:
                for name, (cells, jigsaws, corners, _, _) in desert_village.pieces().items():
                    if corners:
                        continue
                    final = {**cells, **{pos: data["final_state"] for pos, (_, data) in jigsaws.items()}}
                    solid = {pos: block for pos, block in final.items() if block not in ("minecraft:air", "minecraft:structure_void")}
                    xs, zs = [pos[0] for pos in final], [pos[2] for pos in final]
                    self.assertEqual(village_drawing.loose(solid), [], (desert_drawing.AWNING, name))
                    self.assertEqual(village_walk.check_walk(solid, (min(xs), min(zs), max(xs), max(zs))), [], (desert_drawing.AWNING, name))
        finally:
            desert_drawing.AWNING = picked

    def test_misthalin_village_church(self):
        self.check_altar(*self.misthalin()["houses/church"])

    def check_altar(self, blocks, data):
        """One altar, and two candles that nobody has lit close enough to count."""
        altars = [pos for pos, block in blocks.items() if block.startswith("wildycraft:prayer_altar")]
        self.assertEqual(len(altars), 1)
        x, y, z = altars[0]
        candles = {pos: block for pos, block in blocks.items() if "candle[" in block}
        self.assertEqual(len(candles), 2)
        for pos, block in candles.items():
            self.assertIn("lit=false", block)
            self.assertEqual(pos[1], y)
            self.assertLessEqual(max(abs(pos[0] - x), abs(pos[2] - z)), 2)
        pools = [each["pool"] for each in data.values() if each.get("id") == "minecraft:jigsaw"]
        # The one for the altar is in the template itself: the game may join nothing to the last piece of a lane.
        self.assertEqual([each for each in pools if each.endswith("/villagers")], [])

    def test_misthalin_village_pools(self):
        """The sum decides how often the mod Waystones has its one draw, and the church's share how many villages have one: see HOUSES_BY_NAME."""
        pools = ROOT / "common/src/main/resources/data/wildycraft/worldgen/template_pool/village/misthalin"
        houses = json.loads((pools / "houses.json").read_text(encoding="utf-8"))
        weights = {each["element"].get("location", "nothing").split("/")[-1]: each["weight"] for each in houses["elements"]}
        self.assertEqual((sum(weights.values()), weights["church"], weights["nothing"]), (337, 49, 14))
        templates = self.misthalin()
        named = {each["element"]["location"].split("misthalin_village/")[1] for path in pools.glob("*.json")
                 for each in json.loads(path.read_text(encoding="utf-8"))["elements"] if "location" in each["element"]}
        self.assertEqual(named, set(templates))

    def test_village_waystones(self):
        """The pool that Waystones looks for by the name of ours, to put one in every village. They are that mod's own ones of vanilla's plains, desert, snowy lands and taiga, but for the houses."""
        data = ROOT / "common/src/main/resources/data"
        files = sorted(str(path.relative_to(data / "waystones")) for path in (data / "waystones").rglob("*") if path.is_file())
        self.assertEqual(files, ["worldgen/template_pool/village/%s/waystones.json" % land for land in ("fremennik", "kharidian", "misthalin", "morytania")])
        for land, building in (("fremennik", "waystones:village/common/waystone"), ("kharidian", "waystones:village/desert/waystone"), ("misthalin", "waystones:village/common/waystone"),
                               ("morytania", "waystones:village/common/waystone")):
            pool = json.loads((data / "waystones/worldgen/template_pool/village" / land / "waystones.json").read_text(encoding="utf-8"))
            self.assertEqual(pool["fallback"], "wildycraft:village/%s/houses" % land)
            self.assertEqual([(each["weight"], each["element"]["location"], each["element"]["projection"]) for each in pool["elements"]], [(1, building, "rigid")])
            for path in (data / "wildycraft/worldgen/template_pool/village" / land).rglob("*.json"):
                self.assertNotIn("waystones:", path.read_text(encoding="utf-8"))

    def test_kharidian_village_templates(self):
        made = self.kharidian()
        self.assertEqual(sorted(name for name in made if name.startswith(("houses/", "town_centers/"))),
                         ["houses/" + name for name in ("courtyard_house", "low_house", "mason", "merchant", "sanctuary", "smithy", "spice_store", "terrace_house")]
                         + ["town_centers/market_square"])
        self.assertEqual((sum(name.startswith("streets/") for name in made), sum(name.startswith("terminators/") for name in made)), (7, 2))
        known = {path.stem for path in (ROOT / "common/src/main/resources/assets/wildycraft/blockstates").glob("*.json")}
        wood = re.compile("(oak|spruce|birch|jungle|acacia|mangrove|cherry|bamboo|crimson|warped|willow|yew|magic|maple|bleached|charred)_"
                          "(planks|log|wood|stairs|slab|fence|fence_gate|door|trapdoor|sign|leaves|timbered_plaster|star_window|button|pressure_plate)")
        for name, (blocks, _) in made.items():
            used = set(blocks.values())
            for block in used:
                namespace, bare = block.split("[")[0].split(":")
                # Palm is the mod's, and nothing of it is vanilla's.
                self.assertEqual(namespace == "wildycraft", bare in known, block)
                self.assertNotRegex(block, r"short_grass|iron_chain|copper_(lantern|chain|bars|chest)|_shelf|_frame\b|minecraft:(tuff|crafter|trial)|grass_block|lattice", name)
                self.assertNotRegex(block, wood, "%s has a second wood" % name)
                if "cut_copper" in bare:
                    self.assertTrue(bare.startswith("waxed_"), "%s would change its color in %s" % (bare, name))
            if name.startswith("houses/"):
                self.assertTrue(any("palm_" in block for block in used), name)

    def test_no_slot_over_a_door(self):
        """A closed door is thin and lies at the outer face of its wall. What is right above it has to reach that face, as a whole block does."""
        carved = {"wildycraft:palm_door": "minecraft:chiseled_sandstone", "minecraft:oak_door": "minecraft:chiseled_stone_bricks"}
        lintels = []
        for made in (self.misthalin(), self.kharidian(), self.kharidian(lost=True), self.fremennik(), self.fremennik(lost=True), self.morytania()):
            for name, (blocks, _) in made.items():
                for (x, y, z), block in blocks.items():
                    if "_door[" not in block or "half=upper" not in block:
                        continue
                    above = blocks[(x, y + 1, z)]
                    self.assertNotRegex(above, "star_window|_pane|trapdoor|air$", "%s at %s" % (name, (x, y, z)))
                    if above == carved.get(block.split("[")[0]):
                        lintels.append(name.split("/")[1])
        six = ["courtyard_house", "low_house", "mason", "merchant", "spice_store", "terrace_house"]
        self.assertEqual(sorted(lintels), sorted(["church", *six, *six]))

    def test_kharidian_village_has_work_and_beds(self):
        """Every job site of vanilla's that its buildings are for, a bed for everybody, and chests of their own."""
        self.check_work_and_beds(self.kharidian(), "houses/sanctuary", "minecraft:village/desert/villagers")

    def check_work_and_beds(self, made, altar_house, villagers):
        work, beds = set(), {}
        for name, (blocks, data) in made.items():
            names = [block.split("[")[0].split(":")[1] for block in blocks.values()]
            work |= set(names)
            beds[name] = sum("part=foot" in block for block in blocks.values())
            tables = {each["LootTable"] for each in data.values() if "LootTable" in each}
            if name.startswith("houses/"):
                self.assertEqual(len(tables), 1, name)
                people = [each for each in data.values() if each.get("pool") == villagers]
                self.assertEqual(len(people), 0 if name == altar_house else 1, name)
                self.assertGreaterEqual(beds[name], len(people), name)
        self.assertEqual({"blast_furnace", "smithing_table", "grindstone", "stonecutter", "fletching_table", "composter", "loom", "cartography_table", "smoker",
                          "lectern", "brewing_stand", "barrel", "water_cauldron", "bell", "prayer_altar"} - work, set())
        self.assertGreaterEqual(sum(beds.values()), 11)

    def test_kharidian_village_sanctuary(self):
        blocks, data = self.kharidian()["houses/sanctuary"]
        self.check_altar(blocks, data)
        size = [max(pos[i] for pos in blocks) + 1 for i in range(3)]
        self.assertEqual(size, [21, 34, 24])
        # The round dome that the owner picked, by its widest ring: 15 blocks across.
        # Only near its middle, as the bell tower has a dome beside it.
        copper = {(y, z) for (x, y, z), block in blocks.items() if "cut_copper" in block and 5 <= x <= 15 and y >= 17}
        widest = max(max(z for yy, z in copper if yy == y) - min(z for yy, z in copper if yy == y) + 1 for y in {y for y, _ in copper})
        self.assertEqual(widest, 15)

    def test_kharidian_village_square(self):
        """Who appears there. The camel's piece of vanilla's only fits a jigsaw block without a name."""
        blocks, data = self.kharidian()["town_centers/market_square"]
        pools = sorted(each["pool"] for each in data.values() if each.get("id") == "minecraft:jigsaw")
        self.assertEqual(pools, ["minecraft:village/common/cats", "minecraft:village/common/iron_golem", "minecraft:village/desert/camel",
                                 *["minecraft:village/desert/villagers"] * 2, *["wildycraft:village/kharidian/streets"] * 4])
        (x, y, z), camel = next((pos, each) for pos, each in data.items() if each.get("pool") == "minecraft:village/desert/camel")
        self.assertEqual((camel["name"], camel["target"], camel["joint"]), ("minecraft:empty", "minecraft:empty", "aligned"))
        self.assertIn("orientation=up_", blocks[(x, y, z)])
        for dz in (-1, 0, 1):
            self.assertEqual({blocks[(x, y + up, z + dz)] for up in range(1, 5)}, {"minecraft:air"})

    def test_kharidian_village_pools(self):
        """278 draws in all, which decides how often Waystones has its one. No pool is called after a desert, as Waystones has one by that name."""
        data = ROOT / "common/src/main/resources/data/wildycraft/worldgen"
        pools = data / "template_pool/village/kharidian"
        for folder in (pools, pools / "zombie"):
            houses = json.loads((folder / "houses.json").read_text(encoding="utf-8"))
            weights = {each["element"].get("location", "nothing").split("/")[-1]: each["weight"] for each in houses["elements"]}
            self.assertEqual((sum(weights.values()), weights["sanctuary"], weights["nothing"]), (278, 56, 13))
        named = {each["element"]["location"].split("kharidian_village/")[1] for path in pools.rglob("*.json")
                 for each in json.loads(path.read_text(encoding="utf-8"))["elements"] if "location" in each["element"]}
        self.assertEqual(named, {*self.kharidian(), *("zombie/" + name for name in self.kharidian(lost=True))})
        rules = json.loads((data / "processor_list/street_kharidian.json").read_text(encoding="utf-8"))["processors"][0]["rules"]
        self.assertEqual({rule["output_state"]["Name"] for rule in rules}, {"wildycraft:palm_planks"})
        track = {block.split("[")[0] for name, (blocks, _) in self.kharidian().items() if name.startswith(("streets/", "terminators/"))
                 for (_, y, _), block in blocks.items() if y == 0}
        self.assertEqual(track, {rule["input_predicate"]["block"] for rule in rules})

    def test_fremennik_village_templates(self):
        made = self.fremennik()
        self.assertEqual(sorted(name for name in made if name.startswith(("houses/", "town_centers/"))),
                         ["houses/" + name for name in ("furrier", "hearth_house", "quarry_shed", "seer_house", "smithy", "smokehouse", "stave_shrine", "turf_hut")]
                         + ["town_centers/market_square"])
        self.assertEqual((sum(name.startswith("streets/") for name in made), sum(name.startswith("terminators/") for name in made)), (7, 2))
        known = {path.stem for path in (ROOT / "common/src/main/resources/assets/wildycraft/blockstates").glob("*.json")}
        wood = re.compile("(oak|birch|jungle|acacia|mangrove|cherry|bamboo|crimson|warped|willow|yew|magic|maple|palm|bleached|charred)_"
                          "(planks|log|wood|stairs|slab|fence|fence_gate|door|trapdoor|sign|leaves|timbered_plaster|star_window|button|pressure_plate)")
        for name, (blocks, _) in made.items():
            used = set(blocks.values())
            for block in used:
                namespace, bare = block.split("[")[0].split(":")
                self.assertEqual(namespace == "wildycraft", bare in known, block)
                self.assertNotRegex(block, r"short_grass|iron_chain|copper_(lantern|chain|bars|chest)|_shelf|_frame\b|minecraft:(tuff|crafter|trial|water$)|grass_block", name)
                self.assertNotRegex(block, wood, "%s has a second wood" % name)
            if name.startswith("houses/"):
                self.assertTrue(any("spruce_" in block for block in used), name)

    def test_fremennik_village_is_of_logs(self):
        """Low houses of logs and boards, with no dark stone or slate, field stones only where there is fire or work with stone, and nothing by a fire that burns like hay."""
        high = {}
        for name, (blocks, _) in self.fremennik().items():
            used = {block.split("[")[0].split(":")[1] for block in blocks.values()}
            self.assertEqual({block for block in used if re.search("deepslate_|stone_bricks|blackstone", block)}, set(), name)
            self.assertEqual(used & {"hay_block", "item_frame"}, set(), name) if name.startswith(("houses/", "town_centers/")) else None
            if name.startswith("houses/"):
                solid = {pos: block for pos, block in blocks.items() if block not in ("minecraft:air", "minecraft:structure_void")}
                high[name.split("/")[1]] = max(y for _, y, _ in solid)
                stones = sum(bool(re.search("cobble|andesite|minecraft:stone$", block)) for block in solid.values())
                self.assertLess(stones, {"smithy": 110, "hearth_house": 80, "seer_house": 90, "smokehouse": 90}.get(name.split("/")[1], 10), name)
                timber = sum("spruce_" in block for block in solid.values())
                self.assertGreater(timber, 150, name)
        shrine = high.pop("stave_shrine")
        self.assertLess(shrine, 16)
        self.assertLess(max(high.values()), shrine)

    def test_fremennik_village_roofs_and_goods(self):
        """The owner wants no roofs that look like dirt, and neither buttons nor, on the tables, whole blocks of wool as goods."""
        for lost in (False, True):
            made = self.fremennik(lost)
            for name, (blocks, _) in made.items():
                self.assertEqual({block for block in blocks.values() if "_button" in block}, set(), name)
                if name.startswith("houses/"):
                    # Counted from the floor, which has the most blocks that can be earth.
                    floor = min(y for (_, y, _), block in blocks.items() if "_door[" in block) - 1
                    earth = {block for (_, y, _), block in blocks.items() if y > floor and re.search("dirt|mud|podzol|mycelium|grass_block", block)}
                    self.assertEqual(earth, set(), name)
            square = set(made["town_centers/market_square"][0].values())
            self.assertEqual({block for block in square if re.search("_wool|packed_ice", block)}, set())
            # Hides in front of the furrier's lie on tables as well.
            blocks = made["houses/furrier"][0]
            front = max(z for (_, _, z), block in blocks.items() if "spruce_log" in block)
            self.assertEqual([pos for pos, block in blocks.items() if "_wool" in block and pos[2] >= front - 1], [])

    def test_no_log_sticks_out_of_a_fremennik_roof(self):
        """Walls and posts end below the roof over them, and nothing but boards, as those of horns, stands on a roof."""
        for lost in (False, True):
            for name, (blocks, _) in self.fremennik(lost).items():
                if not name.startswith("houses/"):
                    continue
                solid = {pos: block for pos, block in blocks.items() if block not in ("minecraft:air", "minecraft:structure_void")}
                top = {}
                for x, y, z in solid:
                    top[(x, z)] = max(y, top.get((x, z), y))
                floor = min(y for (_, y, _), block in solid.items() if "_door[" in block) - 1
                logs = {pos: block for pos, block in solid.items() if re.search(r"spruce_(log|wood)\[", block)}
                # Braces are stairs as well, but upside down, and carry a beam.
                on_roof = [pos for pos in logs if re.search(r"spruce_(stairs\[.*half=bottom|slab\[)", solid.get((pos[0], pos[1] - 1, pos[2]), ""))]
                self.assertEqual(on_roof, [], name)
                # Wherever there is a roof, an upright log that one sees from above has come through it. Firewood lies, and low stakes have a tip.
                self.assertEqual([pos for pos, block in logs.items() if "axis=y" in block and pos[1] > floor + 2 and top[(pos[0], pos[2])] == pos[1]], [], name)

    def test_fremennik_roofs_are_closed(self):
        """Nobody sees or falls into a house from above, and no snow gets in: all columns that are open to the sky are joined to the land around, but for flues, in which nobody fits."""
        # What one sees or falls past, or what is too thin to be a roof.
        thin = re.compile("air$|void$|_banner|lantern|chain|fence|_wall$|_pane|_door|trapdoor|dripstone|carpet|candle|cobweb")
        for lost in (False, True):
            for name, (blocks, _) in self.fremennik(lost).items():
                if not name.startswith("houses/"):
                    continue
                floor = min(y for (_, y, _), block in blocks.items() if "_door[" in block) - 1
                covered = {(x, z) for (x, y, z), block in blocks.items() if y > floor + 2 and not thin.search(block.split("[")[0])}
                columns = {(x, z) for x, _, z in blocks}
                around = {(x, z) for x in range(-1, max(x for x, _ in columns) + 2) for z in range(-1, max(z for _, z in columns) + 2)}
                opened = around - covered
                todo, seen = [(-1, -1)], {(-1, -1)}
                while todo:
                    x, z = todo.pop()
                    for there in ((x + 1, z), (x - 1, z), (x, z + 1), (x, z - 1)):
                        if there in opened - seen:
                            seen.add(there)
                            todo.append(there)
                flues = {(x, z) for (x, _, z), block in blocks.items() if "campfire[" in block}
                self.assertEqual(sorted(opened - seen - flues), [], "%s has holes in its roof" % name)

    def test_fremennik_chimneys(self):
        """Each house with a hearth has one fire, in a fireplace, and over it a closed flue that is open at its top, well above the roof. Nobody fits into it."""
        hearths = {"houses/smithy", "houses/seer_house", "houses/smokehouse", "houses/hearth_house"}
        whole = re.compile("minecraft:(cobblestone|andesite|stone)$")
        sides = ((1, 0), (-1, 0), (0, 1), (0, -1))
        for lost in (False, True):
            for name, (blocks, _) in self.fremennik(lost).items():
                if not name.startswith("houses/"):
                    continue
                fires = [pos for pos, block in blocks.items() if "campfire[" in block]
                self.assertEqual([block for block in blocks.values() if re.search("(furnace|smoker).*lit=true", block)], [], name)
                self.assertTrue(all("signal_fire=true" in blocks[pos] for pos in fires), name)
                if name not in hearths:
                    # The shrine has two fires on stones before its door, under the sky.
                    self.assertEqual(len(fires), 2 if name == "houses/stave_shrine" else 0, name)
                    for x, y, z in fires:
                        self.assertEqual({block for (bx, by, bz), block in blocks.items() if (bx, bz) == (x, z) and by > y}, {"minecraft:air"}, name)
                    continue
                self.assertEqual(len(fires), 1, name)
                x, y, z = fires[0]
                self.assertRegex(blocks[(x, y - 1, z)], whole)
                # Only the front is open, below a hood that is one block high, so that nobody walks into the fire.
                for dx in (-1, 0, 1):
                    self.assertEqual(blocks[(x + dx, y, z + 1)], "minecraft:air", name)
                    self.assertIn("cobblestone_stairs[facing=north,half=top", blocks[(x + dx, y + 1, z + 1)], name)
                for dx, dz in sides[:2] + sides[3:]:
                    self.assertRegex(blocks[(x + dx, y, z + dz)], whole, name)
                # A chain leaves 6.5 of 16 pixels on either side: room for smoke, which is 4 wide, but for nobody. Smoke gets stuck below the end of one, so it starts at the fire.
                top = y
                while blocks.get((x, top + 1, z)) == "minecraft:chain[axis=y]":
                    top += 1
                    for dx, dz in sides:
                        beside = blocks[(x + dx, top, z + dz)]
                        if not whole.search(beside):
                            self.assertIn("cobblestone_stairs", beside, "%s: the flue is open at %s" % (name, (x, top, z)))
                self.assertEqual({block for (bx, by, bz), block in blocks.items() if (bx, bz) == (x, z) and by > top}, {"minecraft:air"}, "%s: the smoke is caught" % name)
                # It stands at least two blocks above all of the roof, horns included.
                self.assertGreaterEqual(top, 2 + max(by for (_, by, _), block in blocks.items() if "spruce_" in block), name)
                # That smoke rises by 0.07 blocks in each of at least 280 ticks, and fades in the last 60.
                self.assertLess(top - y, 12, name)

    def test_fremennik_village_has_work_and_beds(self):
        self.check_work_and_beds(self.fremennik(), "houses/stave_shrine", "minecraft:village/snowy/villagers")

    def test_fremennik_village_shrine(self):
        blocks, data = self.fremennik()["houses/stave_shrine"]
        self.check_altar(blocks, data)
        self.assertEqual([max(pos[i] for pos in blocks) + 1 for i in (0, 2)], [19, 22])
        # On a carpet, a villager is too tall for a door.
        door = next(pos for pos, block in blocks.items() if "_door[" in block and "half=lower" in block)
        self.assertEqual([pos for pos, block in blocks.items() if "_carpet" in block and abs(pos[0] - door[0]) + abs(pos[2] - door[2]) < 3], [])

    def test_fremennik_village_square(self):
        _, data = self.fremennik()["town_centers/market_square"]
        pools = sorted(each["pool"] for each in data.values() if each.get("id") == "minecraft:jigsaw")
        self.assertEqual(pools, ["minecraft:village/common/cats", "minecraft:village/common/iron_golem", *["minecraft:village/snowy/villagers"] * 2,
                                 *["wildycraft:village/fremennik/streets"] * 4])

    def test_fremennik_village_pools(self):
        """As those of the desert."""
        data = ROOT / "common/src/main/resources/data/wildycraft/worldgen"
        pools = data / "template_pool/village/fremennik"
        for folder in (pools, pools / "zombie"):
            houses = json.loads((folder / "houses.json").read_text(encoding="utf-8"))
            weights = {each["element"].get("location", "nothing").split("/")[-1]: each["weight"] for each in houses["elements"]}
            self.assertEqual((sum(weights.values()), weights["stave_shrine"], weights["nothing"]), (379, 46, 17))
        named = {each["element"]["location"].split("fremennik_village/")[1] for path in pools.rglob("*.json")
                 for each in json.loads(path.read_text(encoding="utf-8"))["elements"] if "location" in each["element"]}
        self.assertEqual(named, {*self.fremennik(), *("zombie/" + name for name in self.fremennik(lost=True))})
        rules = json.loads((data / "processor_list/street_fremennik.json").read_text(encoding="utf-8"))["processors"][0]["rules"]
        self.assertEqual({rule["output_state"]["Name"] for rule in rules}, {"minecraft:spruce_planks"})
        track = {block.split("[")[0] for name, (blocks, _) in self.fremennik().items() if name.startswith(("streets/", "terminators/"))
                 for (_, y, _), block in blocks.items() if y == 0}
        self.assertEqual(track, {rule["input_predicate"]["block"] for rule in rules})

    def test_morytania_village_templates(self):
        made = self.morytania()
        self.assertEqual(sorted(name for name in made if name.startswith(("houses/", "town_centers/"))),
                         ["houses/" + name for name in ("butcher", "chapel", "counting_house", "general_store", "haberdasher", "smithy", "stilt_cottage", "tavern")]
                         + ["town_centers/market_square"])
        self.assertEqual((sum(name.startswith("streets/") for name in made), sum(name.startswith("terminators/") for name in made)), (7, 2))
        known = {path.stem for path in (ROOT / "common/src/main/resources/assets/wildycraft/blockstates").glob("*.json")}
        wood = re.compile("(oak|spruce|birch|jungle|acacia|mangrove|cherry|bamboo|crimson|warped|yew|magic|maple|palm|bleached|charred)_"
                          "(planks|log|wood|stairs|slab|fence|fence_gate|door|trapdoor|sign|leaves|timbered_plaster|star_window|button|pressure_plate)")
        for name, (blocks, _) in made.items():
            used = set(blocks.values())
            for block in used:
                namespace, bare = block.split("[")[0].split(":")
                self.assertEqual(namespace == "wildycraft", bare in known, block)
                self.assertNotRegex(block, r"short_grass|iron_chain|copper_(lantern|chain|bars|chest)|_shelf|_frame\b|minecraft:(tuff|crafter|trial|water$)|concrete$", name)
                self.assertNotRegex(block, wood, "%s has a second wood" % name)
            if name.startswith("houses/"):
                self.assertTrue(any("willow_" in block for block in used), name)

    def test_morytania_village_has_work_and_beds(self):
        self.check_work_and_beds(self.morytania(), "houses/chapel", "wildycraft:village/morytania/villagers")

    def test_morytania_village_chapel(self):
        blocks, data = self.morytania()["houses/chapel"]
        self.check_altar(blocks, data)
        self.assertEqual([max(pos[i] for pos in blocks) + 1 for i in (0, 2)], [19, 23])
        door = next(pos for pos, block in blocks.items() if "_door[" in block and "half=lower" in block)
        self.assertEqual([pos for pos, block in blocks.items() if "_carpet" in block and abs(pos[0] - door[0]) + abs(pos[2] - door[2]) < 3], [])

    def test_morytania_village_square(self):
        """No golem: the werewolves to come guard the place themselves."""
        _, data = self.morytania()["town_centers/market_square"]
        pools = sorted(each["pool"] for each in data.values() if each.get("id") == "minecraft:jigsaw")
        self.assertEqual(pools, ["minecraft:village/common/cats", *["wildycraft:village/morytania/streets"] * 4, *["wildycraft:village/morytania/villagers"] * 2])

    def test_morytania_village_path_is_on_the_ground(self):
        """Concrete powder falls and hardens. In the templates it only lies in the lowest layer, which the ground is below, and by no water. VillageGround sees to the rest."""
        found = 0
        for name, (blocks, _) in self.morytania().items():
            for (x, y, z), block in blocks.items():
                if block != "minecraft:gray_concrete_powder":
                    continue
                found += 1
                self.assertEqual(y, 0, name)
                for beside in ((x + 1, y, z), (x - 1, y, z), (x, y, z + 1), (x, y, z - 1), (x, y + 1, z)):
                    self.assertNotRegex(blocks.get(beside, ""), "minecraft:water|waterlogged=true", name)
        self.assertGreater(found, 300)

    def test_morytania_village_pools(self):
        """As those of the desert, but none of them are abandoned."""
        data = ROOT / "common/src/main/resources/data/wildycraft/worldgen"
        pools = data / "template_pool/village/morytania"
        houses = json.loads((pools / "houses.json").read_text(encoding="utf-8"))
        weights = {each["element"].get("location", "nothing").split("/")[-1]: each["weight"] for each in houses["elements"]}
        self.assertEqual((sum(weights.values()), weights["chapel"], weights["nothing"]), (304, 41, 14))
        named = {each["element"]["location"].split("morytania_village/")[1] for path in pools.rglob("*.json")
                 for each in json.loads(path.read_text(encoding="utf-8"))["elements"] if "location" in each["element"]}
        self.assertEqual(named, {*self.morytania(), "villagers/unemployed", "villagers/nitwit", "villagers/baby"})
        self.assertFalse((pools / "zombie").exists())
        gravity, rule = json.loads((data / "processor_list/street_morytania.json").read_text(encoding="utf-8"))["processors"]
        # The game lowers a lane only after its rules, which would otherwise look for water at the height of its piece.
        self.assertEqual(gravity, {"processor_type": "minecraft:gravity", "heightmap": "WORLD_SURFACE_WG", "offset": -1})
        rules = rule["rules"]
        # Water would harden the path.
        spring = json.loads((data / "placed_feature/spring_water.json").read_text(encoding="utf-8"))
        self.assertIn({"type": "wildycraft:away_from_structures"}, spring["placement"])
        self.assertEqual({rule["input_predicate"]["block"]: rule["output_state"]["Name"] for rule in rules},
                         {"minecraft:gray_concrete_powder": "wildycraft:willow_planks", "minecraft:mud": "minecraft:water"})
        track = {block.split("[")[0] for name, (blocks, _) in self.morytania().items() if name.startswith(("streets/", "terminators/"))
                 for (_, y, _), block in blocks.items() if y == 0} - {"minecraft:structure_void"}
        self.assertEqual(track, {rule["input_predicate"]["block"] for rule in rules})

    def test_morytania_village_has_no_monsters(self):
        """It is dark below its houses."""
        made = json.loads((ROOT / "common/src/main/resources/data/wildycraft/worldgen/structure/morytania_village.json").read_text(encoding="utf-8"))
        self.assertEqual(made["spawn_overrides"], {"monster": {"bounding_box": "piece", "spawns": []}})

    def test_abandoned_villages(self):
        self.check_abandoned("kharidian", self.kharidian(), self.kharidian(lost=True))
        self.check_abandoned("fremennik", self.fremennik(), self.fremennik(lost=True))

    def check_abandoned(self, land, living, dead):
        """One square in fifty. Its pieces are those of other villages, but for who appears there, and only join each other."""
        data = ROOT / "common/src/main/resources/data/wildycraft/worldgen"
        pools = data / "template_pool/village" / land
        centers = json.loads((pools / "town_centers.json").read_text(encoding="utf-8"))["elements"]
        lost = "wildycraft:zombie_" + land
        self.assertEqual([(each["weight"], each["element"]["location"].split(land + "_village/")[1], each["element"]["processors"]) for each in centers],
                         [(49, "town_centers/market_square", "minecraft:empty"), (1, "zombie/town_centers/market_square", lost)])
        self.assertFalse((pools / "zombie/town_centers.json").exists())
        self.assertEqual(set(living), set(dead))
        for name, (blocks, more) in dead.items():
            used = {each["pool"] for each in more.values() if each.get("id") == "minecraft:jigsaw"} - {"minecraft:empty", "minecraft:village/common/cats"}
            self.assertEqual({pool for pool in used if "/zombie/" not in pool}, set(), name)
            self.assertEqual({pos: block for pos, block in blocks.items() if "jigsaw" not in block and "jigsaw" not in living[name][0][pos]},
                             {pos: block for pos, block in living[name][0].items() if "jigsaw" not in block}, name)
        for name in ("houses", "streets", "terminators"):
            pool = json.loads((pools / "zombie" / (name + ".json")).read_text(encoding="utf-8"))
            self.assertIn(pool["fallback"], ("minecraft:empty", "wildycraft:village/%s/zombie/terminators" % land))
            for each in (each["element"] for each in pool["elements"] if "location" in each["element"]):
                self.assertTrue(each["location"].startswith("wildycraft:%s_village/zombie/" % land), each)
                self.assertEqual(each["processors"], lost if name == "houses" else "wildycraft:street_" + land)
        rules = json.loads((data / ("processor_list/zombie_%s.json" % land)).read_text(encoding="utf-8"))["processors"][0]["rules"]
        after = {(rule["input_predicate"].get("tag") or rule["input_predicate"]["block"]): rule["output_state"]["Name"] for rule in rules}
        self.assertEqual({block for block, now in after.items() if now == "minecraft:air"}, {"minecraft:doors", "minecraft:lantern"})
        self.assertEqual({now for now in after.values()}, {"minecraft:air", "minecraft:campfire", "minecraft:cobweb"})
        self.assertEqual([rule["output_state"]["Properties"]["lit"] for rule in rules if rule["output_state"]["Name"] == "minecraft:campfire"], ["false"])
        self.assertTrue(all(rule["input_predicate"]["probability"] <= 0.1 for rule in rules if rule["output_state"]["Name"] == "minecraft:cobweb"))
        # All lights that the buildings have are lanterns and campfires.
        everything = {block for blocks, _ in dead.values() for block in blocks.values()}
        self.assertEqual({block for block in everything if re.search("torch|glowstone|shroomlight|sea_lantern|soul_lantern|lit=true", block)},
                         {"minecraft:campfire[facing=south,lit=true,signal_fire=true]"})

    def test_villagers_wear_the_clothes_of_their_land(self):
        """NeoForge reads a file. Forge is told by ForgeVillagers, which has to name the same lands."""
        for version in ("1.21.1", "26.1.2"):
            path = ROOT / "common/versions" / version / "resources/data/neoforge/data_maps/worldgen/biome/villager_types.json"
            self.assertEqual(json.loads(path.read_text(encoding="utf-8")), {"values": {"#wildycraft:is_kharidian": {"villager_type": "minecraft:desert"},
                                                                                        "#wildycraft:is_fremennik": {"villager_type": "minecraft:snow"},
                                                                                        "#wildycraft:is_morytania": {"villager_type": "minecraft:swamp"}}})
        java = (ROOT / "forge/src/main/java/io/github/ike2117/wildycraft/forge/ForgeVillagers.java").read_text(encoding="utf-8")
        told = re.findall(r"GielinorBiome\.(\w+)\.key\(\), VillagerType\.(\w+)", java)
        for land, clothes in (("kharidian", "DESERT"), ("fremennik", "SNOW"), ("morytania", "SWAMP")):
            lands = json.loads((ROOT / ("common/src/main/resources/data/wildycraft/tags/worldgen/biome/is_%s.json" % land)).read_text(encoding="utf-8"))["values"]
            self.assertEqual(["wildycraft:" + name.lower() for name, kind in told if kind == clothes], lands)

    def test_misthalin_village_loot(self):
        self.check_village_loot("misthalin", "church")

    def test_kharidian_village_loot(self):
        self.check_village_loot("kharidian", "sanctuary")

    def test_fremennik_village_loot(self):
        self.check_village_loot("fremennik", "shrine")

    def test_morytania_village_loot(self):
        self.check_village_loot("morytania", "chapel")

    def check_village_loot(self, land, altar_house):
        """Useful early, and nothing better than iron."""
        tables = sorted((ROOT / "common/src/main/resources/data/wildycraft/loot_table/chests").glob(land + "_village_*.json"))
        self.assertEqual([path.stem.split("_")[-1] for path in tables], sorted([altar_house, "granary", "house", "merchant", "smithy"]))
        for path in tables:
            text = path.read_text(encoding="utf-8")
            self.assertNotRegex(text, "diamond|netherite|mithril|adamant|rune|dragon|enchant|set_damage", path.name)

    def test_lumbridge_castle_has_its_details(self):
        """As above, and what the owner chose: the star over the altar, and no bed."""
        for path in ("common/src/main/resources/data/wildycraft/structure", "common/versions/1.20.1/resources/data/wildycraft/structures"):
            template = read_nbt(gzip.decompress((ROOT / path / "lumbridge_castle/castle.nbt").read_bytes()))
            self.assertEqual((template["DataVersion"], template["size"]), (3465, [48, 39, 39]))
            blocks = {tuple(each["pos"]): (template["palette"][each["state"]], each.get("nbt")) for each in template["blocks"]}
            self.assertEqual(len(blocks), len(template["blocks"]), "two blocks in one place")
            names = [state["Name"].split(":")[1] for state, _ in blocks.values()]
            for name, count in {"chain": 26, "anvil": 1, "crafting_table": 1, "furnace": 2, "oak_prayer_altar": 1, "chest": 2, "jigsaw": 1}.items():
                self.assertEqual(names.count(name), count, name)
            self.assertIn("grass", names)
            self.assertFalse([name for name in names if name in ("iron_chain", "short_grass", "spawner", "water") or name.endswith("_bed")])
            banners = [(state["Name"], nbt) for state, nbt in blocks.values() if state["Name"].endswith("banner")]
            self.assertEqual(len(banners), 11)
            for name, nbt in banners:
                self.assertEqual([each["Pattern"] for each in nbt["Patterns"]], ["mr", "bo"], name)
            self.assertEqual({nbt["LootTable"] for state, nbt in blocks.values() if state["Name"] == "minecraft:chest"},
                             {"wildycraft:chests/lumbridge_castle_smithy", "wildycraft:chests/lumbridge_castle_chapel"})
            # The river's highest block is in layer 3.
            drain = [state["Properties"]["waterlogged"] for (x, y, _), (state, _) in blocks.items() if state["Name"] == "minecraft:iron_bars" and y == 3]
            self.assertTrue(drain and set(drain) == {"true"}, "the drain is not in the river")
            self.check_castle_openings(blocks)
            self.assertEqual(self.star_of(blocks), ["       ", "       ", "   #   ", "  _#_  ", " ##### ", "  -#-  ", "   #   "])

    def check_castle_openings(self, blocks):
        """Coordinates in the builder, before the template shifts its lowest corner to zero."""
        def at(x, y, z):
            return blocks[x + 22, y + 9, z + 19][0]

        for z in range(-1, 2):
            for y in range(3, 6):
                self.assertEqual(at(5, y, z)["Name"], "minecraft:air")
        # The steps to the wall, and those down to the river.
        for i in range(7):
            for z in (-14, -13):
                self.check_step(at, (-7 + i, 1 + i, z), "east")
        for i in range(5):
            for z in (-16, -15, -14):
                self.check_step(at, (18 + i, -i, z), "west")
        # Whole rectangles of panes behind the arches, and no other glass.
        for z in (-7, 7):
            for y in range(19, 23):
                for x in (10, 11, 12):
                    self.assertEqual(at(x, y, z)["Name"], "minecraft:light_blue_stained_glass_pane")
                for x in (9, 13):
                    self.assertNotEqual(at(x, y, z)["Name"], "minecraft:air")
        for y in range(13, 16):
            for z in (-1, 0, 1):
                self.assertEqual(at(5, y, z)["Name"], "minecraft:glass_pane")
        self.assertFalse([state["Name"] for state, _ in blocks.values() if state["Name"].endswith("glass")])

    def check_step(self, at, place, facing):
        """A stair with room for a player over it."""
        x, y, z = place
        self.assertEqual((at(x, y, z)["Name"], at(x, y, z)["Properties"]["facing"]), ("minecraft:stone_brick_stairs", facing))
        for up in (1, 2):
            self.assertEqual(at(x, y + up, z)["Name"], "minecraft:air")

    def star_of(self, blocks):
        """From the top, on the wall over the altar, all of it before blue cloth."""
        signs = {"minecraft:bamboo_planks": lambda _: "#", "minecraft:bamboo_slab": lambda state: "_" if state["Properties"]["type"] == "bottom" else "-"}
        rows = []
        for y in range(26, 19, -1):
            self.assertEqual({blocks[39, y, z][0]["Name"] for z in range(16, 23)}, {"minecraft:blue_wool"})
            before = [blocks[38, y, z][0] for z in range(16, 23)]
            rows.append("".join(signs.get(state["Name"], lambda _: " ")(state) for state in before))
        return rows

    def test_lumbridge_castle_loot(self):
        """For the first day: food, plain tools and what the smithy and the chapel use."""
        for path in ("common/src/main/resources/data/wildycraft/loot_table", "common/versions/1.20.1/resources/data/wildycraft/loot_tables"):
            for chest, usual in (("smithy", {"minecraft:coal", "minecraft:iron_ingot", "minecraft:torch", "minecraft:bread"}),
                                 ("chapel", {"minecraft:bone", "wildycraft:big_bones", "minecraft:white_candle", "minecraft:bread"})):
                pools = json.loads((ROOT / path / ("chests/lumbridge_castle_%s.json" % chest)).read_text(encoding="utf-8"))["pools"]
                names = {entry["name"] for pool in pools for entry in pool["entries"] if "name" in entry}
                self.assertLessEqual(usual, names)
                best = re.compile(r"mithril|adamant|rune_|runite|dragon|torva_|bandos_|abyssal_|primordial_|avernic_|scythe|neitiznot|fighter_torso|superior|"
                                  r"boss_remains|kraken_|chronicle|altar|netherite|diamond|elytra|enchanted|totem|spawner|_spawn_egg|_bed$")
                self.assertEqual({name for name in names if best.search(name)}, set())

    def test_lumbridge_bridge(self):
        """Java builds it, so there is no template. It never shapes the land, and there are three rods wherever people fish."""
        data = ROOT / "common/src/main/resources/data/wildycraft"
        structure = json.loads((data / "worldgen/structure/lumbridge_bridge.json").read_text(encoding="utf-8"))
        self.assertEqual((structure["type"], structure["step"], structure["terrain_adaptation"]),
                         ("wildycraft:lumbridge_bridge", "vegetal_decoration", "none"))
        self.assertEqual(structure["spawn_overrides"], {"monster": {"bounding_box": "piece", "spawns": []}})
        placement = json.loads((data / "worldgen/structure_set/lumbridge_bridge.json").read_text(encoding="utf-8"))["placement"]
        self.assertEqual(placement, {"type": "wildycraft:lumbridge_bridge"})
        for path in ("common/src/main/resources/data/wildycraft/loot_table", "common/versions/1.20.1/resources/data/wildycraft/loot_tables"):
            (pool,) = json.loads((ROOT / path / "chests/lumbridge_fishing.json").read_text(encoding="utf-8"))["pools"]
            self.assertEqual((pool["rolls"], [entry["name"] for entry in pool["entries"]]), (3, ["minecraft:fishing_rod"]))

    def test_blocks_are_complete(self):
        """Every one has its textures and a name, and no texture is there for nothing."""
        sys.path.insert(0, str(ROOT / "tools/gielinor"))
        sys.dont_write_bytecode = True
        import blocks
        assets = ROOT / "common/src/main/resources/assets/wildycraft"
        names = json.loads((assets / "lang/en_us.json").read_text(encoding="utf-8"))
        used = set()
        for name, look in blocks.BLOCKS.items():
            self.assertIn("block.wildycraft." + name, names)
            used |= {path for path in blocks.model(name, look)["textures"].values()}
            if look == "column":
                used |= {"wildycraft:block/" + kind for kind in blocks.barks(name)}
        for texture in used:
            self.assertTrue((assets / "textures/block" / (texture.split("/")[-1] + ".png")).is_file(), texture)
        import woods
        for wood in woods.WOODS:
            self.assertIn("block.wildycraft.%s_planks" % wood, names)
        self.check_models(assets, [assets], woods.WOODS, used)
        # Shelves and pale oak are only in the newest version.
        import generate
        for version in generate.VERSIONS:
            own = ROOT / ("common/versions/%s/resources/assets/wildycraft" % version)
            found = set()
            self.check_models(own, [own, assets], woods.WOODS, found)
            for kind in ("*_shelf.png", "*_prayer_altar.png"):
                pictures = {"wildycraft:block/" + path.stem for path in (own / "textures/block").glob(kind)}
                self.assertEqual(pictures - found, set())
                self.assertEqual(bool(pictures), version == "26.1.2", kind)
            if version == "26.1.2":
                self.assertEqual({"wildycraft:block/%s_shelf" % wood for wood in woods.WOODS} - found, set())
                self.assertIn("wildycraft:block/pale_oak_prayer_altar", found)
        for kind in ("*_log*.png", "*_leaves.png", "*_mushroom_*.png", "*_planks.png", "*door*.png", "*_shelf.png", "*_prayer_altar.png"):
            for path in (assets / "textures/block").glob(kind):
                self.assertIn("wildycraft:block/" + path.stem, used)

    def test_stone_is_complete(self):
        """Every block of Forinthry Stone has its pictures, its name and its place among what pickaxes dig, and no recipe hides another."""
        sys.path.insert(0, str(ROOT / "tools/gielinor"))
        sys.dont_write_bytecode = True
        import stones
        assets = ROOT / "common/src/main/resources/assets/wildycraft"
        names = json.loads((assets / "lang/en_us.json").read_text(encoding="utf-8"))
        dug = [json.loads((ROOT / path).read_text(encoding="utf-8"))["values"] for path in (
            "common/src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json",
            "common/versions/1.20.1/resources/data/minecraft/tags/blocks/mineable/pickaxe.json")]
        used = {stones.texture(name + layer) for name in stones.SMOULDERING for layer in ("", "_glow")}
        for name in stones.BLOCKS:
            self.assertIn("block.wildycraft." + name, names)
            for tag in dug:
                self.assertIn("wildycraft:" + name, tag)
            if name not in stones.SMOULDERING:
                used |= {texture for model in stones.models(name).values() for texture in model["textures"].values()}
        pictures = {stones.texture(path.stem) for path in (assets / "textures/block").glob("*forinthry*.png")}
        self.assertEqual(pictures - {stones.texture(stones.CINDER)}, used)
        for name in stones.SMOULDERING:
            size = (assets / ("textures/block/%s_glow.png" % name)).read_bytes()[16:24]
            self.assertEqual(struct.unpack(">II", size), (16, 64))
            self.assertTrue((assets / ("textures/block/%s_glow.png.mcmeta" % name)).is_file())
        count = len(stones.SMELTED) + len(stones.CRAFTED) + sum(len(made) for made in stones.CARVED.values())
        for version in stones.woods.VERSIONS:
            self.assertEqual(len(stones.recipes(version)), count)

    def check_models(self, folder, assets, woods, used):
        """Whether the models of the woods in a folder have their textures in one of some others. Adds those to a set."""
        for path in (folder / "models").rglob("*.json"):
            if path.stem.endswith("_prayer_altar") or any(wood + "_" in path.stem for wood in woods):
                textures = json.loads(path.read_text(encoding="utf-8")).get("textures", {}).values()
                for texture in (t.split(":")[1] for t in textures if t.startswith("wildycraft:")):
                    self.assertTrue(any((root / "textures" / (texture + ".png")).is_file() for root in assets), "%s in %s" % (texture, path))
                    used.add("wildycraft:" + texture)

    def test_some_charred_logs_smoulder(self):
        """Whichever way they lie. Their ends stay as they are, the glow moves slowly, and the item is a cold one."""
        assets = ROOT / "common/src/main/resources/assets/wildycraft"

        def load(path):
            return json.loads((assets / path).read_text(encoding="utf-8"))

        states = load("blockstates/charred_log.json")["variants"]
        self.assertEqual(len(states), 6)
        for state, models in states.items():
            ends = "_bark" if "bark=true" in state else ""
            self.assertEqual([(model["model"], model["weight"]) for model in models],
                             [("wildycraft:block/charred_log%s%s" % (look, ends), weight)
                              for look, weight in (("", 3), ("_glowing", 1), ("_glowing_2", 1))])
            self.assertEqual(len({(model.get("x"), model.get("y")) for model in models}), 1, state)
        for look in ("", "_glowing", "_glowing_2"):
            self.assertEqual(load("models/block/charred_log%s.json" % look)["textures"], {
                "end": "wildycraft:block/charred_log_top", "side": "wildycraft:block/charred_log" + look})
            size = (assets / ("textures/block/charred_log%s.png" % look)).read_bytes()[16:24]
            self.assertEqual(struct.unpack(">II", size), (16, 64 if look else 16))
            if look:
                self.assertEqual(load("textures/block/charred_log%s.png.mcmeta" % look),
                                 {"animation": {"frametime": 14, "interpolate": True}})
        self.assertEqual(load("models/item/charred_log.json"), {"parent": "wildycraft:block/charred_log"})
        self.assertEqual(load("items/charred_log.json")["model"]["model"], "wildycraft:block/charred_log")

    def test_fog_is_the_same_in_old_versions(self):
        """Only 26.1 and later read it from the biomes. The others have it in Java."""
        sys.path.insert(0, str(ROOT / "tools/gielinor"))
        sys.dont_write_bytecode = True
        import biomes
        java = (ROOT / "common/src/main/java/io/github/ike2117/wildycraft/client/world/GielinorFog.java").read_text(encoding="utf-8")
        found = {name.lower(): tuple(number.strip() for number in numbers.split(","))
                 for name, numbers in re.findall(r"new Mist\(GielinorBiome\.(\w+), ([^)]*)\)", java)}
        self.assertEqual(found, {name: tuple(str(number) for number in data["mist"]) + (str(data.get("murk", "ANY")),)
                                 for name, data in biomes.BIOMES.items() if "mist" in data})

    def test_caves_cut_the_wilderness(self):
        """Or they would end below a crust of its ground."""
        sys.path.insert(0, str(ROOT / "tools/gielinor"))
        sys.dont_write_bytecode = True
        import surface
        import terrain
        dug = terrain.carvers()["classic_cave"]["config"]["replaceable"]

        def of_wilderness(rule):
            if rule.get("if_true", {}).get("biome_is") == ["wildycraft:wilderness"]:
                return [rule]
            return [found for inner in [*rule.get("sequence", []), *([rule["then_run"]] if "then_run" in rule else [])]
                    for found in of_wilderness(inner)]

        wilderness = of_wilderness(surface.tops()) + of_wilderness(surface.fillers())
        self.assertEqual(len(wilderness), 2)
        blocks = {block for rule in wilderness for block in land(rule)}
        self.assertIn("wildycraft:forinthry_cinder", blocks)
        self.assertEqual(blocks - set(dug), set())

    def test_caves_open_in_every_land(self):
        """Only sand and what lies under water has never been cut."""
        sys.path.insert(0, str(ROOT / "tools/gielinor"))
        sys.dont_write_bytecode = True
        import surface
        import terrain
        dug = terrain.carvers()["classic_cave"]["config"]["replaceable"]
        self.assertEqual(land(surface.tops()) - set(dug), {"minecraft:sand", "minecraft:sandstone", "minecraft:clay"})


if __name__ == "__main__":
    unittest.main()
