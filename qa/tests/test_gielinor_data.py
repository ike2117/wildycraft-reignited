#!/usr/bin/env python3
"""Checks that Gielinor's data files are the ones tools/gielinor/generate.py writes."""
import json
import subprocess
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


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
        for texture in used:
            self.assertTrue((assets / "textures/block" / (texture.split("/")[-1] + ".png")).is_file(), texture)
        for kind in ("*_log*.png", "*_leaves.png", "*_mushroom_*.png"):
            for path in (assets / "textures/block").glob(kind):
                self.assertIn("wildycraft:block/" + path.stem, used)


if __name__ == "__main__":
    unittest.main()
