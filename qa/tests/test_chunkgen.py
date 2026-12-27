"""Self-tests of qa/chunkgen.py that need no game: python3 -B qa/tests/test_chunkgen.py"""
import gzip
import struct
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

QA = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(QA))
import chunkgen  # noqa: E402
import pack  # noqa: E402
import server  # noqa: E402


def dump(path, last):
    """One chunk of one section, all stone but for its last block, as ChunkPrint writes it."""
    names = ["Block{minecraft:stone}", last]
    data = struct.pack(">iii", 3, -4, 1) + struct.pack(">i", 2) + b"".join(struct.pack(">H", len(n)) + n.encode() for n in names)
    data += struct.pack(">4096H", *[0] * 4095, 1) + struct.pack(">i", 1) + struct.pack(">H", 1) + b"b" + struct.pack(">64H", *[0] * 64)
    path.parent.mkdir(parents=True)
    path.write_bytes(gzip.compress(data))


class ChunkGenTest(unittest.TestCase):
    def test_one_changed_part_is_found(self):
        same = " ".join(["0" * 8] * 7)
        light = " ".join(["0" * 8] * 6 + ["1" * 8])
        self.assertEqual([], chunkgen.compare({"a": {"0,0": same}}, {"a": {"0,0": same}}))
        self.assertEqual(["  a: light in 1 of 1 chunks"], chunkgen.compare({"a": {"0,0": same}}, {"a": {"0,0": light}}))
        self.assertTrue(chunkgen.compare({}, {"a": {"0,0": same}}))
        self.assertTrue(chunkgen.compare({"a": {"0,0": same}}, {"a": {"0,1": same}}))

    def test_one_changed_block_is_found(self):
        with tempfile.TemporaryDirectory() as folder:
            before, after = Path(folder) / "before", Path(folder) / "after"
            dump(before / "blocks" / "a.gz", "Block{minecraft:dirt}")
            dump(after / "blocks" / "a.gz", "Block{minecraft:sand}")
            self.assertEqual(0, chunkgen.main(["diff", str(before), str(before)]))
            self.assertEqual(1, chunkgen.main(["diff", str(before), str(after)]))

    def test_unfinished_and_old_chunks_are_noticed(self):
        stages = {"biomes": [196, 1], "noise": [144, 1], "surface": [144, 72], "carvers": [144, 1], "features": [100, 55], "mobs": [64, 0]}
        area = {"label": "a", "size": 8, "finished": 64, "stages": stages, "unloadStages": {"save": [196, 64]}}
        chunkgen.check_complete("any", [area])
        for changed in ({**area, "finished": 63}, {**area, "stages": {**stages, "mobs": [63, 0]}}, {**area, "stages": {**stages, "noise": [0, 0]}}):
            with self.assertRaises(server.ServerError):
                chunkgen.check_complete("any", [changed])

    def test_work_around_an_area_counts(self):
        area = {"size": 8, "stages": {"surface": [144, 72], "features": [100, 56]}, "unloadStages": {"save": [196, 64]}}
        self.assertEqual(2.0, chunkgen.per_finished(area, ["surface", "features"]))
        self.assertEqual(0.5, chunkgen.average(area, "surface"))
        self.assertEqual(1.0, chunkgen.per_finished(area, ["save"]))

    def test_every_border_is_checked_once(self):
        shares = chunkgen.shared_borders()
        all_borders = {name for of in chunkgen.load_spots().values() for name in of["borders"]}
        self.assertEqual(sorted(all_borders), sorted(name for share in shares.values() for name in share))

    def test_other_programs_are_noticed(self):
        quiet = server.busy_cpus(1)
        busy = subprocess.Popen([sys.executable, "-c", "while True: pass"])
        try:
            self.assertGreater(server.busy_cpus(2), min(0.7, quiet + 0.3))
        finally:
            busy.kill()
            busy.wait()

    def test_test_pack_covers_every_biome_and_version(self):
        for version in pack.FORMATS:
            files = dict(pack.files(QA.parent / "common", version))
            self.assertEqual(22, sum("/worldgen/biome/" in path for path in files), version)


if __name__ == "__main__":
    unittest.main()
