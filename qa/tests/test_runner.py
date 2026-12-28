#!/usr/bin/env python3
"""Self-tests for the QA orchestrator. Stdlib only, no Gradle or Minecraft.

    python3 -B qa/tests/test_runner.py        (add -v for names)

End-to-end cases run qa/run's main() in a subprocess against a throwaway checkout
whose gradlew, java and Xvfb are the fakes in qa/tests/fakes/.
"""
import json
import os
import signal
import socket
import subprocess
import sys
import tempfile
import textwrap
import time
import unittest
from concurrent.futures import Future, ThreadPoolExecutor
from pathlib import Path
from unittest import mock

QA = Path(__file__).resolve().parents[1]
FAKES = Path(__file__).resolve().parent / "fakes"
REPO = QA.parent
sys.path.insert(0, str(QA))
sys.path.insert(0, str(FAKES))
sys.dont_write_bytecode = True

import multiplayer  # noqa: E402
from pngmaker import png_bytes  # noqa: E402
from runner import cli, client, display, gradle, logscan, manifest, png, procs, puppets, report, results  # noqa: E402

POSIX = os.name == "posix"
TESTS = {"tests": [
    {"id": "m1.metals", "screenshots": ["metals.png"]},
    {"id": "m2.armor", "screenshots": ["armor-1p.png", "armor-3p.png"]},
    {"id": "m3.hoes", "screenshots": []},
    {"id": "m3.plants", "screenshots": ["plants.png"]},
]}
IDS = [t["id"] for t in TESTS["tests"]]
# The same with pictures that are only taken with --pictures, some of them by a test that does nothing else.
OPTIONAL = {"tests": [
    {"id": "m1.metals", "screenshots": ["metals.png"], "pictures": ["metals-back.png"]},
    {"id": "m1.look", "screenshots": ["look.png"], "only_with_pictures": True},
    {"id": "m3.hoes", "screenshots": [], "pictures": ["hoes.png"]},
]}


def alive(pid):
    try:
        os.kill(pid, 0)
    except OSError:
        return False
    try:  # a zombie still "exists"; treat it as gone
        with open("/proc/%d/stat" % pid) as f:
            return f.read().split(")")[-1].split()[0] != "Z"
    except OSError:
        return True


class Jobs(unittest.TestCase):
    def jobs(self, gib, cpus, clients=3, wanted=None):
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "meminfo"
            p.write_text("MemTotal: 99999999 kB\nMemAvailable: %d kB\n" % (gib * 1024 ** 2))
            with mock.patch("os.cpu_count", return_value=cpus), mock.patch.object(cli, "MEMINFO", str(p)):
                return cli._jobs(clients, wanted)

    def test_fits_the_machine(self):
        self.assertEqual([self.jobs(*machine)[0] for machine in ((1, 16), (8, 16), (12, 6), (64, 1), (64, 64))],
                         [1, 2, 3, 1, 3])
        with mock.patch.object(cli, "MEMINFO", "/nonexistent/meminfo"):
            self.assertEqual(cli.fitting_jobs(), 2)

    def test_never_more_than_the_memory_holds(self):
        self.assertEqual(self.jobs(8, 64, wanted=3), (2, True))
        self.assertEqual(self.jobs(64, 2, wanted=3), (3, False), "the CPUs are up to the user")
        self.assertEqual(self.jobs(64, 64, clients=1, wanted=3), (1, False))


class Complete(unittest.TestCase):
    """Only a result for every selected test on every selected target is a pass."""
    TARGETS = ["forge:1.20.1", "neoforge:26.1.2"]

    def passed(self, target, *ids):
        rec = cli._not_run(target, [{"id": i} for i in ids], "passed", "")
        rec.update(passed=True, exit_code=0, issues=[])
        for t in rec["tests"]:
            t.update(status="passed", passed=True)
        return rec

    def conclude(self, *records):
        summary = {"selection": {"targets": self.TARGETS, "tests": ["a.a", "a.b"], "packaged": []}, "issues": [],
                   "targets": list(records), "gradle": {"passed": True}, "status": "running"}
        with tempfile.TemporaryDirectory() as d, mock.patch.object(report, "write"):
            code = cli._conclude(Path(d), Path(d), summary, time.monotonic(), lambda line: None)
        self.assertEqual(code == 0, summary["passed"])
        return code, " ".join(summary["issues"])

    def test_all_there(self):
        self.assertEqual(self.conclude(*[self.passed(t, "a.a", "a.b") for t in self.TARGETS]), (0, ""))

    def test_lost_results(self):
        one = self.passed(self.TARGETS[0], "a.a", "a.b")
        self.assertEqual(self.conclude(one), (1, "not run: neoforge:26.1.2"))
        self.assertEqual(self.conclude()[0], 1)
        for ids, missing in ((["a.a"], "a.b"), (["a.b"], "a.a"), ([], "a.a, a.b")):
            code, issues = self.conclude(one, self.passed(self.TARGETS[1], *ids))
            self.assertEqual(code, 1)
            self.assertIn("missing: " + missing, issues)
        for ids in (["a.a", "a.b", "a.b"], ["a.b", "a.a"]):
            self.assertEqual(self.conclude(one, self.passed(self.TARGETS[1], *ids))[0], 1, "twice or in another order")

    def test_broken_worker(self):
        future = Future()
        future.set_exception(BrokenPipeError("no one listens"))
        broken = cli._record(self.TARGETS[1], [{"id": "a.a"}, {"id": "a.b"}], future)
        code, issues = self.conclude(self.passed(self.TARGETS[0], "a.a", "a.b"), broken)
        self.assertEqual(code, 1)
        self.assertIn("runner error: BrokenPipeError: no one listens", issues)


class Pictures(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.folder = Path(folder.name)
        self.pictures = client.Pictures([{"id": "a.a", "screenshots": ["one.png", "two.png"]}], self.folder)
        self.addCleanup(self.pictures.close)

    def test_judged_once_while_nothing_changes(self):
        (self.folder / "one.png").write_bytes(png_bytes(64, 36))
        self.pictures.finished("a.a")
        self.pictures.close()
        with mock.patch.object(png, "check_png", side_effect=AssertionError("judged again")):
            self.assertEqual(self.pictures.judge("one.png"), (64, 36, None))
            self.assertEqual(self.pictures.judge("two.png")[2], "missing")

    def test_judged_again_after_a_change(self):
        for name in ("one.png", "two.png"):
            (self.folder / name).write_bytes(png_bytes(64, 36))
        self.pictures.finished("a.a")
        self.pictures.close()
        (self.folder / "one.png").write_bytes(png_bytes(64, 36, blank=True))
        (self.folder / "two.png").unlink()
        self.assertIn("blank", self.pictures.judge("one.png")[2])
        self.assertEqual(self.pictures.judge("two.png")[2], "missing")

    def test_judged_without_a_result(self):
        (self.folder / "one.png").write_bytes(png_bytes(64, 36)[:-20])
        self.assertIn("truncated", self.pictures.judge("one.png")[2])


class Manifest(unittest.TestCase):
    def load(self, data):
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "tests.json"
            p.write_text(json.dumps(data))
            return manifest.load_manifest(p)

    def test_valid_and_selection(self):
        m = self.load(TESTS)
        self.assertEqual([t["id"] for t in manifest.select_tests(m, [], [])], IDS)
        sel = manifest.select_tests(m, ["m3"], ["m1.metals"])
        self.assertEqual([t["id"] for t in sel], ["m1.metals", "m3.hoes", "m3.plants"])

    def test_rejects_bad_manifests(self):
        bad = [
            {"tests": []},
            {"tests": [{"id": "m1.a"}, {"id": "m1.a"}]},
            {"tests": [{"id": "nodot"}]},
            {"tests": [{"id": "m1.a", "screenshots": ["../x.png"]}]},
            {"tests": [{"id": "m1.a", "screenshots": ["a.png"]}, {"id": "m1.b", "screenshots": ["a.png"]}]},
            {"tests": [{"id": "m1.a", "screenshots": ["a.jpg"]}]},
            {"tests": [{"id": "m1.a", "pictures": "a.png"}]},
            {"tests": [{"id": "m1.a", "pictures": ["../x.png"]}]},
            {"tests": [{"id": "m1.a", "screenshots": ["a.png"], "pictures": ["a.png"]}]},
            {"tests": [{"id": "m1.a", "screenshots": ["a.png"]}, {"id": "m1.b", "pictures": ["a.png"]}]},
            {"tests": [{"id": "m1.a", "only_with_pictures": "yes"}]},
            {"tests": [{"id": "m1.a", "pictures": ["a.png"], "only_with_pictures": True}]},
        ]
        for data in bad:
            with self.assertRaises(manifest.ManifestError, msg=data):
                self.load(data)
        with self.assertRaises(manifest.ManifestError):
            manifest.load_manifest(Path("/nonexistent/tests.json"))

    def test_pictures_only_when_asked(self):
        def chosen(*args):
            return {t["id"]: t["screenshots"] for t in manifest.select_tests(self.load(OPTIONAL), *args)}
        self.assertEqual(chosen([], []), {"m1.metals": ["metals.png"], "m3.hoes": []})
        self.assertEqual(chosen([], [], True), {"m1.metals": ["metals.png", "metals-back.png"], "m1.look": ["look.png"],
                                                "m3.hoes": ["hoes.png"]})
        # Naming a test or its suite is asking for it, but not for the pictures that others take on top.
        self.assertEqual(chosen([], ["m1.look"]), {"m1.look": ["look.png"]})
        self.assertEqual(chosen(["m1"], []), {"m1.metals": ["metals.png"], "m1.look": ["look.png"]})

    def test_the_real_manifest(self):
        tests = manifest.load_manifest(QA / "tests.json")
        usual, every = manifest.select_tests(tests, [], []), manifest.select_tests(tests, [], [], True)
        self.assertEqual([t["id"] for t in every], [t["id"] for t in tests])
        self.assertTrue(set(t["id"] for t in usual) < set(t["id"] for t in every))

    def test_unknown_selection(self):
        m = self.load(TESTS)
        with self.assertRaises(manifest.ManifestError):
            manifest.select_tests(m, ["m9"], [])
        with self.assertRaises(manifest.ManifestError):
            manifest.select_tests(m, [], ["m3.hoe"])
        self.assertEqual(manifest.normalize_target("forge-1.20.1"), "forge:1.20.1")
        with self.assertRaises(manifest.ManifestError):
            manifest.normalize_target("quilt:26.1.2")


class Png(unittest.TestCase):
    def check(self, data):
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "s.png"
            p.write_bytes(data)
            return png.check_png(p)

    def test_good(self):
        self.assertEqual(self.check(png_bytes(64, 36)), (64, 36, None))

    def test_problems(self):
        good = png_bytes()
        self.assertIn("blank", self.check(png_bytes(blank=True))[2])
        self.assertIn("truncated", self.check(good[:-20])[2])
        self.assertIn("empty", self.check(b"")[2])
        self.assertIn("not a PNG", self.check(b"GIF89a....")[2])
        corrupt = bytearray(good)
        corrupt[40] ^= 0xFF
        self.assertIsNotNone(self.check(bytes(corrupt))[2])

    def test_real_screenshots_if_present(self):
        shots = sorted((REPO / "build" / "qa" / "m3").glob("*.png"))[:20]
        for s in shots:
            self.assertIsNone(png.check_png(s)[2], s)


class Results(unittest.TestCase):
    TOKEN = "t" * 32

    def run_lines(self, records, raw_tail=""):
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "results.jsonl"
            p.write_text("".join(json.dumps(r) + "\n" for r in records) + raw_tail)
            return results.validate(p, self.TOKEN, IDS[:2])

    def ok_records(self, token=None):
        tok = token or self.TOKEN
        recs = []
        for tid in IDS[:2]:
            recs.append({"type": "TEST_START", "run_token": tok, "id": tid})
            recs.append({"type": "TEST_RESULT", "run_token": tok, "id": tid, "passed": True,
                         "detail": "", "duration_ms": 3})
        recs.append({"type": "SUITE_COMPLETE", "run_token": tok, "passed": True})
        return recs

    def test_ok(self):
        tests, complete, issues = self.run_lines(self.ok_records())
        self.assertEqual(issues, [])
        self.assertTrue(complete)
        self.assertTrue(all(t["status"] == "passed" for t in tests.values()))

    def test_missing_file(self):
        with tempfile.TemporaryDirectory() as d:
            _, _, issues = results.validate(Path(d) / "none.jsonl", self.TOKEN, IDS[:2])
        self.assertIn("not written", issues[0])

    def test_stale_token_never_counts(self):
        tests, complete, issues = self.run_lines(self.ok_records(token="s" * 32))
        self.assertIsNone(complete)
        self.assertTrue(any("stale" in i for i in issues))
        self.assertTrue(all(t["status"] == "missing" for t in tests.values()))

    def test_sequence_errors(self):
        r = self.ok_records()
        cases = {
            "duplicate": r[:2] + [r[1]] + r[2:],
            "out of order": r[2:4] + r[0:2] + r[4:],
            "missing": r[:2] + r[4:],
            "no SUITE_COMPLETE": r[:4],
            "after SUITE_COMPLETE": r + [r[0]],
            "unknown type": r[:4] + [{"type": "LOG", "run_token": self.TOKEN}] + r[4:],
            "malformed": r[:1] + [dict(r[1], passed="true")] + r[2:],
            "invalid id": [dict(r[0], id=[])] + r[1:],
            "FATAL": r[:2] + [{"type": "FATAL", "run_token": self.TOKEN, "detail": "boom"}],
            "unexpected test": r[:4] + [{"type": "TEST_START", "run_token": self.TOKEN, "id": "m9.x"}] + r[4:],
        }
        for name, recs in cases.items():
            tests, complete, issues = self.run_lines(recs)
            bad = issues or [t for t in tests.values() if t["status"] != "passed"]
            self.assertTrue(bad, name)
        _, _, issues = self.run_lines(r[:4] + [dict(r[4], passed=True)], raw_tail='{"type": "TES')
        self.assertTrue(any("incomplete line" in i for i in issues))

    def test_inconsistent_suite_complete(self):
        r = self.ok_records()
        r[1] = dict(r[1], passed=False)
        _, _, issues = self.run_lines(r)
        self.assertTrue(any("claims success" in i for i in issues))


class PackagedResults(unittest.TestCase):
    TARGET = "forge:1.20.1"

    def read(self, text):
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / "packaged" / "forge-1.20.1" / "result.json"
            path.parent.mkdir(parents=True)
            path.write_text(text)
            return gradle.read_packaged(Path(d), self.TARGET)

    def test_only_a_complete_pass_passes(self):
        check = {"name": "a", "passed": True, "detail": ""}
        good = {"target": self.TARGET, "passed": True, "checks": [check]}
        self.assertEqual((self.read(json.dumps(good))["passed"], self.read(json.dumps(good))["issues"]), (True, []))
        for bad in ("", "[]", json.dumps(good)[:-5], json.dumps(dict(good, checks=[])), json.dumps(dict(good, passed=False)),
                    json.dumps(dict(good, passed="yes")), json.dumps(dict(good, checks=[{"name": "a"}])),
                    json.dumps(dict(good, checks=[check, dict(check, passed=1)])), json.dumps(dict(good, target=None))):
            with self.subTest(bad):
                result = self.read(bad)
                self.assertFalse(result["passed"])
                self.assertTrue(result["issues"])


class LogScan(unittest.TestCase):
    NOISE = textwrap.dedent("""\
        [17:12:45] [Render thread/ERROR] (Minecraft) Error while loading the narrator
        com.mojang.text2speech.Narrator$InitializeException: Failed to load library flite
        \tSuppressed: java.io.IOException: Native library (linux-x86-64/libflite.so) not found in resource path (/home/u/wildycraft/neoforge/build)
        [17:12:45] [Render thread/ERROR] (Minecraft) Failed to verify authentication
        [17:12:47] [Download-1/ERROR] (Minecraft) Failed to fetch Realms feature flags
        [17:12:47] [Render thread/WARN] (Minecraft) Missing sound for event: minecraft:item.goat_horn.play
        [18Dec2026 17:25:33.743] [Render thread/INFO] [net.minecraft.client.renderer.texture.TextureAtlas/]: Created: 1024x1024x4 minecraft:textures/atlas/blocks.png-atlas
        [17:35:09] [Render thread/ERROR] (Minecraft) ########## GL ERROR ##########
        [17:35:09] [Render thread/ERROR] (Minecraft) @ Render
        [17:35:09] [Render thread/ERROR] (Minecraft) 65547: X11: Standard cursor shape unavailable
        [17:35:10] [Render thread/INFO] (Minecraft) [System] [CHAT] Dropped 1 [Magic Leaves] from loot table wildycraft:blocks/magic_leaves
        [07:55:00] [main/ERROR] (Minecraft) No data fixer registered for wildycraft:green_dragon
        [17:35:10] [main/WARN] (JarSelector) Attempted to select a dependency jar for JarJar which was passed in as source: library:mixinextras.neoforge.
        """)

    def scan(self, extra=""):
        return logscan.scan((self.NOISE + extra).splitlines())

    def test_known_noise_is_clean(self):
        self.assertEqual(self.scan(), [])

    def test_real_logs_if_present(self):
        logs = sorted((REPO / "build" / "qa" / "m3").glob("**/*-client.log"))
        for log in logs:
            self.assertEqual(logscan.scan_file(log), [], log)

    def test_connection_closed_on_leaving(self):
        head = "[23:25:07] [Netty Server IO #1/ERROR] [minecraft/Connection]: Exception caught in connection\n"
        closed = "java.nio.channels.ClosedChannelException: null\n"
        netty = "\tat MC-BOOTSTRAP/io.netty.transport@4.1/io.netty.channel.local.LocalChannel.doWrite(L.java:368) ~[n.jar] {}\n"
        java = "\tat java.base/java.lang.Thread.run(Thread.java:1583) [?:?] {}\n"
        self.assertEqual(self.scan(head + closed + netty + java), [])
        for bad in (head, head + closed, head + "java.io.IOException: null\n" + netty,
                    head + closed + netty + "\tat net.minecraft.network.Connection.tick(C.java:1)\n",
                    head + closed + netty + "Caused by: java.lang.IllegalStateException\n"):
            self.assertTrue(self.scan(bad), bad)

    def test_flags_real_problems(self):
        cases = [
            "[Render thread/ERROR] (Minecraft) Real failure\n",
            "\x1b[32m[1:0:0] [Render thread/ERROR]\x1b[0m (Minecraft) Real failure\n",
            "[1:0:0] [main/ERROR] (Minecraft) Couldn't connect to realms wildycraft:x\n",
            "[1:0:0] [Render thread/WARN] (Minecraft) Unable to load model: 'wildycraft:item/rune_hoe'\n",
            "[1:0:0] [main/ERROR] (Mixin) Mixin apply for mod wildycraft failed wildycraft.mixins.json:HoeMixin\n",
            "[1:0:0] [Worker-Main-2/ERROR] (Minecraft) Couldn't parse data file wildycraft:recipes/x.json\n",
            "[1:0:0] [Render thread/ERROR] (Minecraft) 1282: Invalid operation\n",
            "[1:0:0] [Server thread/WARN] (Minecraft) Wildycraft config key wildycraft:hoes ignored\n",
            "[1:0:0] [main/WARN] (wildycraft) Could not load config\n",
            "[1:0:0] [main/WARN] [wildycraft/]: Could not load config\n",
            "[1:0:0] [Server thread/INFO] (Minecraft) handled\njava.lang.NullPointerException\n"
            "\tat io.github.ike2117.wildycraft.item.HoeItem.useOn(HoeItem.java:40)\n",
            "#@!@# Game crashed! Crash report saved to: crash-reports/x.txt\n",
            "[1:0:0] [main/ERROR] (Minecraft) No data fixer registered for wildycraft:x\njava.lang.IllegalArgumentException\n",
            "[1:0:0] [main/ERROR] (Minecraft) No data fixer registered for minecraft:x\n",
        ]
        for text in cases:
            self.assertTrue(self.scan(text), text)

    BEGIN = "[1:0:0] [Server thread/INFO] (wildycraft) QA expect begin scythe-settings t1\n"
    END = "[1:0:0] [Server thread/INFO] (wildycraft) QA expect end scythe-settings t1\n"
    FILE = "/home/a b/game/config/wildycraft/scythe_targets.json"
    WARNING = "[1:0:0] [Server thread/WARN] (wildycraft) 3 problems in %s, first ones: pig is odd\n" % FILE
    BROKEN = "[1:0:0] [Server thread/ERROR] (wildycraft) Could not read %s: End of input\n" % FILE

    def test_expected_problems(self):
        self.assertEqual(self.scan(self.BEGIN + self.WARNING + self.BROKEN + self.END), [])
        forge = (self.BEGIN + self.WARNING + self.BROKEN + self.END).replace("(wildycraft)", "[wildycraft/]:")
        self.assertEqual(self.scan(forge), [])
        self.assertEqual(self.scan(self.BEGIN + self.WARNING + self.END + self.BEGIN + self.BROKEN + self.END), [])

    def test_expected_shader_problems(self):
        begin = self.BEGIN.replace("scythe-settings", "fog-shaders").replace("Server", "Render")
        end = self.END.replace("scythe-settings", "fog-shaders").replace("Server", "Render")
        old = ("[1:0:0] [Render thread/ERROR] (wildycraft) The shader wildycraft:distant_fog_half is not one for this version of the mod. "
               "There is no distant fog.\n")
        broken = ("[1:0:0] [Render thread/ERROR] (wildycraft) Cannot load the shaders of the distant fog\n"
                  "net.minecraft.server.ChainedJsonException: Invalid shaders/core/distant_fog.json: Couldn't compile fragment program "
                  "(file/wildycraft_qa_fog, wildycraft:distant_fog) : 0:13(1): error: syntax error\n"
                  "\tat io.github.ike2117.wildycraft.forge.client.WildycraftForgeClient.onShaders(WildycraftForgeClient.java:136)\n")
        self.assertEqual(self.scan(begin + broken + end + begin + old + end), [])
        for text in (old, broken, begin + old.replace("Render", "Server") + end, begin + broken.replace("file/wildycraft_qa_fog", "wildycraft") + end,
                     begin + old + "\tat io.github.ike2117.wildycraft.Fog.draw(Fog.java:1)\n" + end,
                     begin.replace("Render", "Server") + old + end.replace("Render", "Server"), begin + broken):
            self.assertTrue(self.scan(text), text)

    def test_only_expected_problems(self):
        begin, end, warning, broken = self.BEGIN, self.END, self.WARNING, self.BROKEN
        cases = [
            warning,
            broken,
            warning + begin + end,
            begin + end + broken,
            begin + warning,
            begin,
            end,
            begin + begin + end,
            begin + broken + end.replace("t1", "t2"),
            begin.replace("scythe", "other") + end.replace("scythe", "other"),
            begin.replace("Server", "Render") + broken + end.replace("Server", "Render"),
            begin.replace("(wildycraft)", "(Minecraft)") + broken + end.replace("(wildycraft)", "(Minecraft)"),
            begin + broken.replace("Server", "Render") + end,
            begin + broken.replace("(wildycraft)", "(Minecraft)") + end,
            begin + broken.replace("ERROR", "FATAL") + end,
            begin + broken.replace("scythe_targets", "other") + end,
            begin + broken + "\tat io.github.ike2117.wildycraft.X.y(X.java:1)\n" + end,
            begin + broken.replace("End of input", "MixinApplyError") + end,
            begin + "[1:0:0] [Server thread/ERROR] (wildycraft) Something else\n" + end,
            begin + "[1:0:0] [Server thread/ERROR] (Minecraft) Real failure\n" + end,
        ]
        for text in cases:
            self.assertTrue(self.scan(text), text)

    SPAWNS = ("[1:0:0] [Server thread/ERROR] [ne.ne.ne.se.ServerLifecycleHooks/]: %s\n\t - minecraft:allay\n"
              % logscan.OTHER_MODS_ERRORS["planks"][0][0])
    ONLY_IN = "[1:0:0] [modloading-worker-0/ERROR] (OnlyInWarningsHandler) %s\n"

    def scan_with(self, mods, extra):
        return logscan.scan((self.NOISE + extra).splitlines(), mods)

    def test_errors_of_other_mods(self):
        """Only with those mods, and only word for word."""
        compat = self.SPAWNS + "".join(self.ONLY_IN % message for message, _ in logscan.OTHER_MODS_ERRORS["compat"][1:])
        self.assertEqual(self.scan_with("planks", self.SPAWNS), [])
        self.assertEqual(self.scan_with("compat", compat), [])
        self.assertEqual(len(self.scan_with("planks", compat)), 4)
        for mods in ("none", "", "other"):
            self.assertEqual(len(self.scan_with(mods, compat)), 5, mods)
        self.assertEqual(len(self.scan(compat)), 5)
        for bad in (self.SPAWNS + "\t - wildycraft:green_dragon\n",
                    self.SPAWNS + "\t - minecraft:vex\n",
                    self.SPAWNS.replace("allay", "vex"),
                    self.SPAWNS.replace("ERROR", "FATAL"),
                    self.SPAWNS.replace("[ne.ne.ne.se.ServerLifecycleHooks/]:", "(wildycraft)"),
                    self.SPAWNS + "\tat io.github.ike2117.wildycraft.X.y(X.java:1)\n",
                    self.ONLY_IN % "@OnlyIn used on class net.mehvahdjukaar.every_compat.misc.Other",
                    self.ONLY_IN % "The mod wildycraft uses the @OnlyIn annotation; the runtime member-stripping behaviour of this "
                                   "annotation is no longer present, which may lead to issues if that behaviour was relied upon",
                    "[1:0:0] [Render thread/ERROR] (biomesoplenty) Real failure\n",
                    "[1:0:0] [Render thread/ERROR] (Minecraft) Real failure\n"):
            for mods in ("none", "planks", "compat"):
                self.assertTrue(self.scan_with(mods, bad), (mods, bad))

    def test_which_other_mods(self):
        self.assertEqual(client.other_mods(["java", "-Dwildycraft.qa.other_woods=compat", "Main"]), "compat")
        self.assertEqual(client.other_mods(["java", "Main"]), "none")

    def test_mipmaps(self):
        no_atlas = self.NOISE.replace("blocks.png-atlas", "other.png-atlas")
        self.assertTrue(any("no blocks atlas" in i for i in logscan.scan(no_atlas.splitlines())))
        x0 = self.NOISE.replace("1024x1024x4", "1024x1024x0")
        self.assertTrue(any("mipmap" in i for i in logscan.scan(x0.splitlines())))


class Viewer:
    """A client that shows an arrival. The answer to one of its requests may be late, on its way there or on its way back."""

    def __init__(self, name, speed=20, late=None, waits=0.0, answers=0.0):
        self.name, self.speed, self.late, self.waits, self.answers = name, speed, late, waits, answers
        self.began, self.asked = time.monotonic(), 0

    def ask(self, op):
        self.asked += 1
        time.sleep(self.waits if self.asked == self.late else 0)
        now = time.monotonic()
        state = {"clock": 5000 + now, "players": {"Bob": {"teleport": "ARRIVING", "teleportAge": 10 + int(self.speed * (now - self.began))}}}
        time.sleep(self.answers if self.asked == self.late else 0)
        return state


class ArrivalGoesOn(unittest.TestCase):
    @staticmethod
    def watch(*viewers):
        return multiplayer.arrival_goes_on(viewers, "Bob", pause=0.5)

    def test_a_late_answer_of_either_client_does_not_matter(self):
        lates = [{"late": n, delay: 0.6} for n in (1, 2) for delay in ("waits", "answers")]
        cases = [case for late in lates for case in ((late, {}), ({}, late))]
        with ThreadPoolExecutor(len(cases)) as pool:
            seen = list(pool.map(lambda case: self.watch(Viewer("Alice", **case[0]), Viewer("Bob", **case[1])), cases))
        for case, (passed, observed) in zip(cases, seen):
            with self.subTest(case=case):
                self.assertTrue(passed, observed)

    def test_a_late_answer_does_not_put_a_picture_out_of_step(self):
        for late in ({"late": 1, "waits": 0.6}, {"late": 1, "answers": 0.6}):
            for alice, bob in ((late, {}), ({}, late)):
                with self.subTest(alice=alice, bob=bob):
                    self.assertTrue(*multiplayer.compare_teleport(Viewer("Alice", **alice), "Bob", Viewer("Bob", **bob)))

    def test_a_picture_that_runs_ahead_of_a_stuck_server_fails(self):
        passed, observed = multiplayer.compare_teleport(Viewer("Alice", late=1, waits=0.5), "Bob", Viewer("server", 0))
        self.assertFalse(passed, observed)

    def test_answers_that_are_always_late_fail(self):
        alice = Viewer("Alice", waits=0.5)
        with mock.patch.object(alice, "ask", side_effect=lambda op: (setattr(alice, "late", alice.asked + 1), Viewer.ask(alice, op))[1]):
            passed, observed = multiplayer.compare_teleport(alice, "Bob", Viewer("Bob"))
        self.assertFalse(passed, observed)
        self.assertEqual(alice.asked, 5)

    def test_a_picture_out_of_step_fails(self):
        behind, ahead = Viewer("Alice"), Viewer("Alice")
        behind.began += 0.4
        ahead.began -= 0.4
        for alice in (behind, ahead):
            self.assertFalse(multiplayer.compare_teleport(alice, "Bob", Viewer("Bob"))[0])

    def test_an_arrival_that_stands_still_fails(self):
        for alice, bob in ((0, 0), (0, 20), (20, 0)):
            with self.subTest(alice=alice, bob=bob):
                self.assertFalse(self.watch(Viewer("Alice", alice), Viewer("Bob", bob))[0])
        self.assertFalse(self.watch(Viewer("Alice", 0, 2, waits=0.6), Viewer("Bob", 0))[0])

    def test_an_arrival_that_is_over_or_out_of_sight_fails(self):
        for player in ({"teleport": "IDLE"}, None):
            gone = mock.Mock()
            gone.name, gone.ask.return_value = "Alice", {"clock": 0.0, "players": {"Bob": player} if player else {}}
            self.assertFalse(self.watch(gone, Viewer("Bob"))[0])


@unittest.skipUnless(POSIX, "POSIX process groups")
class Processes(unittest.TestCase):
    def test_stop_after_launcher_exits(self):
        p = procs.start([sys.executable, "-c",
                         "import subprocess; child = subprocess.Popen(['sleep', '60'], "
                         "stdout=subprocess.DEVNULL); print(child.pid)"], stdout=subprocess.PIPE)
        child = int(p.stdout.readline())
        p.stdout.close()
        try:
            self.assertEqual(p.wait(timeout=5), 0)
            self.assertTrue(alive(child))
            self.assertEqual(procs.stop(p), 0)
            deadline = time.monotonic() + 2
            while alive(child) and time.monotonic() < deadline:
                time.sleep(0.02)
            self.assertFalse(alive(child))
        finally:
            if alive(child) and os.getpgid(child) == p.pid:
                os.kill(child, signal.SIGKILL)

    def test_cleanup_never_follows_a_redirected_game_folder(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            world = root / "original" / "saves" / "precious"
            world.mkdir(parents=True)
            game = root / "game"
            game.symlink_to(root / "original", target_is_directory=True)
            self.assertEqual(client._remove_disposable(game), 0)
            self.assertTrue(world.exists())

    def test_stop_escalates_to_kill(self):
        p = procs.start([sys.executable, "-c",
                         "import signal,time; signal.signal(signal.SIGTERM, signal.SIG_IGN); "
                         "print('ready', flush=True); time.sleep(60)"], stdout=subprocess.PIPE)
        p.stdout.readline()
        t = time.monotonic()
        code = procs.stop(p, grace=0.5)
        p.stdout.close()
        self.assertEqual(code, -signal.SIGKILL)
        self.assertLess(time.monotonic() - t, 5)

    def test_puppet_stop_closes_its_connection(self):
        near, far = socket.socketpair()
        puppet = puppets.Puppet.__new__(puppets.Puppet)
        puppet.name, puppet.log = "fake", "none"
        puppet.proc = procs.start(["sleep", "60"])
        puppet._socket, puppet._file = near, near.makefile("rw", encoding="utf-8")
        far.close()  # the game died without an answer
        self.assertEqual(puppet.stop(), -signal.SIGTERM)
        self.assertEqual(near.fileno(), -1)
        self.assertIsNone(puppet._file)
        puppet.stop()

    def test_multiplayer_stops_everything_on_sigterm_and_sighup(self):
        for sig in (signal.SIGTERM, signal.SIGHUP):
            with self.subTest(sig=sig), tempfile.TemporaryDirectory() as d:
                self.interrupt_multiplayer(Path(d), sig)

    def interrupt_multiplayer(self, root, sig):
        game, specs = root / "game", root / "build" / "qa" / "multiplayer" / "specs"
        game.write_text("#!/bin/sh\necho $$ > fake.pid\nexec sleep 120\n")
        game.chmod(0o755)
        specs.mkdir(parents=True)
        for name in ("forge-1.20.1", "forge-1.20.1-server"):
            (specs / (name + ".json")).write_text(json.dumps({"target": "forge:1.20.1", "command": [str(game)]}))
        code = ("import sys; from pathlib import Path; sys.path.insert(0, %r); import multiplayer; "
                "multiplayer.ROOT = Path(%r); sys.exit(multiplayer.main())" % (str(QA), str(root)))
        env = dict(os.environ, FAKE_QA_STATE=str(root), XVFB_BIN=str(FAKES / "fake_xvfb.py"))
        p = subprocess.Popen([sys.executable, "-B", "-c", code, "--target", "forge:1.20.1", "--skip-build"], env=env,
                             stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
        files, deadline = [], time.monotonic() + 30
        while time.monotonic() < deadline and len(files) < 5:
            files = [f for f in [*(root / "build").rglob("fake.pid"), *root.glob("xvfb-*.pid")] if f.read_text()]
            time.sleep(0.05)
        pids = [int(f.read_text()) for f in files]
        p.send_signal(sig)
        out, _ = p.communicate(timeout=30)
        try:
            self.assertEqual(len(pids), 5, out)
            self.assertEqual(p.returncode, 130, out)
            self.assertEqual([pid for pid in pids if alive(pid)], [], "left running")
        finally:
            for pid in filter(alive, pids):
                os.kill(pid, signal.SIGKILL)

    def test_fake_xvfb_display_and_env(self):
        with tempfile.TemporaryDirectory() as d:
            os.environ["FAKE_QA_STATE"] = d
            with display.Xvfb(str(FAKES / "fake_xvfb.py"), Path(d) / "xvfb.log") as x:
                self.assertRegex(x.display, r"^:\d+$")
                pid = x.proc.pid
            self.assertFalse(alive(pid))
        env = display.client_env({"XAUTHORITY": "/x", "WAYLAND_DISPLAY": "w", "DISPLAY": ":1"}, ":7")
        self.assertEqual(env["DISPLAY"], ":7")
        self.assertNotIn("XAUTHORITY", env)
        self.assertNotIn("WAYLAND_DISPLAY", env)

    def test_missing_xvfb_bin_is_actionable(self):
        old = os.environ.get("XVFB_BIN")
        os.environ["XVFB_BIN"] = "/nonexistent/Xvfb"
        try:
            with self.assertRaises(display.DisplayError) as cm:
                display.find_xvfb()
            self.assertIn("XVFB_BIN", str(cm.exception))
        finally:
            os.environ.pop("XVFB_BIN") if old is None else os.environ.__setitem__("XVFB_BIN", old)

    @unittest.skipUnless(display.needs_xvfb(), "Linux only")
    def test_real_xvfb_if_available(self):
        try:
            binary = display.find_xvfb() if not os.environ.get("XVFB_BIN") else None
        except display.DisplayError:
            binary = None
        if not binary:
            self.skipTest("no Xvfb on PATH")
        with tempfile.TemporaryDirectory() as d:
            with display.Xvfb(binary, Path(d) / "xvfb.log") as a, display.Xvfb(binary, Path(d) / "b.log") as b:
                self.assertNotEqual(a.display, b.display)


@unittest.skipUnless(POSIX, "uses POSIX fakes")
class EndToEnd(unittest.TestCase):
    """Drive qa/run against a fake checkout."""

    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name) / "checkout"
        self.state = Path(self.tmp.name) / "state"
        (self.root / "qa" / "packaged").mkdir(parents=True)
        self.state.mkdir()
        (self.root / "qa" / "tests.json").write_text(json.dumps(TESTS))
        (self.root / "qa" / "packaged" / "probe.gradle").write_text("// fake\n")
        gw = self.root / "gradlew"
        gw.write_text('#!/bin/sh\nexec "%s" "%s" "$@"\n' % (sys.executable, FAKES / "fake_gradlew.py"))
        gw.chmod(0o755)

        self.memory(64)

    def tearDown(self):
        self.tmp.cleanup()

    def memory(self, gib):
        (self.state / "meminfo").write_text("MemAvailable: %d kB\n" % (gib * 1024 ** 2))

    def configure(self, **cfg):
        (self.state / "config.json").write_text(json.dumps(cfg))

    def env(self):
        env = dict(os.environ, FAKE_QA_STATE=str(self.state), XVFB_BIN=str(FAKES / "fake_xvfb.py"),
                   XAUTHORITY="/stale/cookie", PYTHONDONTWRITEBYTECODE="1")
        env.setdefault("JAVA_HOME", sys.prefix)
        return env

    def start(self, *args):
        # Exercise the actual watchdog and escalation paths with short grace periods
        # for fake clients. Minecraft gets its full shutdown window in normal runs.
        code = ("import sys; sys.path.insert(0, %r); from runner.cli import main; "
                "from runner import cli, client; cli.MEMINFO = %r; client.STOP_GRACE = 0.5; client.EXIT_GRACE = 1; "
                "sys.exit(main(sys.argv[1:], root=%r))" % (str(QA), str(self.state / "meminfo"), str(self.root)))
        return subprocess.Popen([sys.executable, "-B", "-c", code] + list(args), env=self.env(),
                                stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)

    def qa(self, *args, timeout=120):
        p = self.start(*args)
        out, _ = p.communicate(timeout=timeout)
        return p.returncode, out, self.summary()

    def summary(self):
        runs = sorted((self.root / "build" / "qa" / "runs").glob("*/summary.json"),
                      key=lambda p: p.stat().st_mtime_ns)  # run ids only order to the second
        return json.loads(runs[-1].read_text()) if runs else None

    def target(self, summary, name):
        return next(t for t in summary["targets"] if t["target"] == name)

    def test_full_run_passes(self):
        self.configure()
        code, out, s = self.qa()
        self.assertEqual(code, 0, out)
        argv = json.loads((self.state / "gradle-argv.json").read_text())
        for task in ("check", "collectJars", "qaPrepare", "-I", "--max-workers=3"):
            self.assertIn(task, argv)
        self.assertEqual([a for a in argv if a.endswith(":qaPackaged")],
                         [":forge:1.20.1:qaPackaged", ":neoforge:1.21.1:qaPackaged", ":neoforge:26.1.2:qaPackaged"])
        self.assertTrue((self.root / "qa" / "packaged" / "probe.gradle").samefile(argv[argv.index("-I") + 1]))
        self.assertIn("-PqaTargets=" + ",".join(manifest.TARGETS), argv)
        run = Path(s["run_dir"])
        self.assertIn("-PqaSpecDir=%s" % (run / "specs"), argv)
        self.assertTrue(s["passed"])
        self.assertIn("-PqaPackagedOutput=%s" % (run / "packaged"), argv)
        self.assertEqual([(p["target"], p["passed"], p["checks"]) for p in s["packaged"]],
                         [(t, True, 2) for t in manifest.TARGETS])
        self.assertEqual(len(s["targets"]), 3)
        for t in s["targets"]:
            d = run / t["dir"]
            spec = json.loads((d / "run-spec.json").read_text())
            self.assertEqual(spec["tests"], IDS)
            self.assertEqual(spec["game_dir"], str(d / "game"))
            self.assertFalse(spec["inject_failure"])
            self.assertFalse(spec["realtime"])
            self.assertIn("maxFps:260", (d / "game" / "options.txt").read_text())
            self.assertTrue((d / "game" / "options.txt").read_text().count("mipmapLevels:4"))
            self.assertFalse((d / "game" / "saves").exists(), "world should be cleaned after a pass")
            self.assertTrue((d / "client.log").stat().st_size > 0)
            env = json.loads((d / "fake-env.json").read_text())
            self.assertIsNone(env["XAUTHORITY"])
            self.assertRegex(env["DISPLAY"], r"^:\d+$")
            self.assertTrue(all(sh["problem"] is None for x in t["tests"] for sh in x["screenshots"]))
        md = (run / "summary.md").read_text()
        self.assertIn("PASSED", md)
        self.assertIn("(forge-1.20.1/screenshots/metals.png)", md)
        self.assertIn("| Packaged jar, forge:1.20.1 | PASS | - | [result.json](packaged/forge-1.20.1/result.json), 2 checks |", md)
        for pidfile in self.state.glob("xvfb-*.pid"):
            self.assertFalse(alive(int(pidfile.read_text())), "Xvfb left running")

    def test_focused_run(self):
        self.configure(host_display=True)
        code, out, s = self.qa("--target", "forge:1.20.1", "--suite", "m3", "--jobs", "1")
        self.assertEqual(code, 0, out)
        argv = json.loads((self.state / "gradle-argv.json").read_text())
        self.assertNotIn("check", argv)
        self.assertNotIn("-I", argv)
        self.assertFalse([a for a in argv if "ackaged" in a])
        self.assertEqual(s["packaged"], [])
        self.assertIn("-PqaTargets=forge:1.20.1", argv)
        self.assertEqual(s["selection"]["tests"], ["m3.hoes", "m3.plants"])
        self.assertEqual([t["target"] for t in s["targets"]], ["forge:1.20.1"])
        if display.needs_xvfb():
            env = json.loads((Path(s["run_dir"]) / "forge-1.20.1" / "fake-env.json").read_text())
            self.assertRegex(env["DISPLAY"], r"^:[5-8]\d\d$")
            self.assertIsNone(env["XAUTHORITY"])
            self.assertIsNone(env["WAYLAND_DISPLAY"])

    def test_quick_run(self):
        self.configure()
        code, out, s = self.qa("--quick", "--realtime")
        self.assertEqual(code, 0, out)
        self.assertNotIn("check", json.loads((self.state / "gradle-argv.json").read_text()))
        self.assertFalse(s["selection"]["full"])
        self.assertEqual(s["selection"]["tests"], IDS)
        self.assertEqual([t["target"] for t in s["targets"]], list(manifest.TARGETS))
        for t in s["targets"]:
            d = Path(s["run_dir"]) / t["dir"]
            self.assertTrue(json.loads((d / "run-spec.json").read_text())["realtime"])
            self.assertIn("maxFps:30", (d / "game" / "options.txt").read_text())

    def test_pictures(self):
        """The spec tells the client, and with --pictures none of them may be missing."""
        self.configure()
        (self.root / "qa" / "tests.json").write_text(json.dumps(OPTIONAL))
        for args, tests, shots in (([], 2, 1), (["--pictures"], 3, 4)):
            code, out, s = self.qa("--target", "forge:1.20.1", *args)
            self.assertEqual(code, 0, out)
            self.assertEqual(s["selection"]["pictures"], bool(args))
            t = s["targets"][0]
            self.assertEqual((len(t["tests"]), sum(len(x["screenshots"]) for x in t["tests"])), (tests, shots))
            spec = json.loads((Path(s["run_dir"]) / t["dir"] / "run-spec.json").read_text())
            self.assertEqual((spec["pictures"], len(spec["tests"])), (bool(args), tests))
        self.assertIn("with all pictures", (Path(s["run_dir"]) / "summary.md").read_text())
        self.configure(modes={"forge:1.20.1": "no_pictures"})
        code, out, s = self.qa("--target", "forge:1.20.1", "--pictures")
        self.assertEqual(code, 1, out)
        self.assertEqual([t["status"] for t in s["targets"][0]["tests"]], ["failed", "passed", "failed"])
        self.configure()
        self.assertIn("1 more with --pictures", self.qa("--list-tests")[1])

    def test_little_memory(self):
        self.memory(7)
        self.configure()
        code, out, s = self.qa("--quick", "--jobs", "3")
        self.assertEqual(code, 0, out)
        self.assertEqual((s["selection"]["jobs"], len(s["targets"])), (1, 3))
        self.assertIn("the free memory does not hold more", out)

    def test_worker_that_cannot_report(self):
        """Its client finishes, but the line that says so cannot be printed."""
        self.configure()
        patch = ("from runner import cli\nfmt = cli.report.fmt_secs\n"
                 "def broken(s):\n    import threading\n"
                 "    if threading.current_thread() is not threading.main_thread(): raise UnicodeError('no such letter')\n"
                 "    return fmt(s)\ncli.report.fmt_secs = broken\n")
        p = subprocess.run([sys.executable, "-B", "-c", "import sys; sys.path.insert(0, %r)\n%s"
                            "sys.exit(cli.main(['--target', 'forge:1.20.1'], root=%r))"
                            % (str(QA), patch, str(self.root))], env=self.env(), capture_output=True, text=True, timeout=60)
        self.assertEqual(p.returncode, 1, p.stdout + p.stderr)
        self.assertIn("runner error: UnicodeError", " ".join(self.summary()["issues"]))

    def test_list_and_usage_errors(self):
        self.configure()
        code, out, _ = self.qa("--list-tests", "--suite", "m3")
        self.assertEqual(code, 0)
        self.assertIn("m3.plants", out)
        self.assertNotIn("m1.metals", out)
        self.assertFalse((self.root / "build").exists(), "--list-tests must not create a run")
        self.assertEqual(self.qa("--target", "quilt:26.1.2")[0], 2)
        self.assertEqual(self.qa("--test", "m3.nope")[0], 2)
        self.assertEqual(self.qa("--test", "")[0], 2)
        self.assertEqual(self.qa("--target-timeout", "NaN")[0], 2)
        self.assertEqual(self.qa("--test-timeout", "inf")[0], 2)
        (self.root / "qa" / "tests.json").unlink()
        code, out, _ = self.qa("--target", "forge:1.20.1")
        self.assertEqual(code, 2)
        self.assertIn("tests.json not found", out)

    def test_missing_xvfb_fails_fast(self):
        if not display.needs_xvfb():
            self.skipTest("Linux only")
        self.configure()
        p = subprocess.run([sys.executable, "-B", "-c",
                            "import sys; sys.path.insert(0, %r); from runner.cli import main; "
                            "sys.exit(main(['--target', 'forge:1.20.1'], root=%r))" % (str(QA), str(self.root))],
                           env=dict(self.env(), XVFB_BIN="", PATH="/nonexistent"),
                           capture_output=True, text=True, timeout=60)
        self.assertEqual(p.returncode, 2, p.stdout)
        self.assertIn("Xvfb", p.stdout)
        self.assertFalse((self.state / "gradle-argv.json").exists(), "no Gradle without a display")

    def test_failure_before_first_test_cannot_pass(self):
        self.configure(modes={"forge:1.20.1": "aborted_suite"})
        code, out, s = self.qa("--target", "forge:1.20.1")
        self.assertEqual(code, 1, out)
        self.assertFalse(s["passed"])
        self.assertIn("missing tests: m1.metals", out)

    def pairs(self, modes):
        """Spread the modes over runs of both targets and yield (mode, target record, summary)."""
        for i in range(0, len(modes), 2):
            batch = dict(zip(manifest.TARGETS, modes[i:i + 2]))
            self.configure(modes=batch)
            code, out, s = self.qa("--target", ",".join(batch))
            self.assertEqual(code, 1, out)
            self.assertFalse(s["passed"])
            for target, mode in batch.items():
                yield mode, self.target(s, target), s

    def test_failure_modes_fail_closed(self):
        expect = {"crash": ["client exited with code 1", "crash"],
                  "stale": ["stale or foreign run_token"],
                  "duplicate": ["already has a result"],
                  "missing_test": [],
                  "blank_png": [],
                  "bad_log": ["mipmap", "missing asset", "data/recipe validation"]}
        for mode, t, s in self.pairs(list(expect)):
            with self.subTest(mode):
                self.assertFalse(t["passed"])
                self.assertTrue(t["tests"])
                for needle in expect[mode]:
                    self.assertIn(needle, " ".join(t["issues"]))
                if mode == "crash":
                    self.assertTrue((Path(s["run_dir"]) / t["dir"] / "game" / "saves").exists(),
                                    "failed targets keep their world for debugging")
                if mode == "missing_test":
                    self.assertEqual(t["tests"][-1]["status"], "not run")
                if mode == "blank_png":
                    self.assertIn("blank", t["tests"][0]["detail"])

    def test_more_failure_modes(self):
        expect = {"fail_test": "", "missing_png": "missing", "truncated_png": "truncated",
                  "no_complete": "no SUITE_COMPLETE", "exit_nonzero": "exited with code 3",
                  "fatal": "FATAL: render thread died"}
        for mode, t, _ in self.pairs(list(expect)):
            with self.subTest(mode):
                self.assertFalse(t["passed"])
                if mode == "fail_test":
                    self.assertEqual(t["tests"][0]["status"], "failed")
                elif mode in ("missing_png", "truncated_png"):
                    self.assertIn(expect[mode], t["tests"][0]["detail"])
                else:
                    self.assertIn(expect[mode], " ".join(t["issues"]))

    def test_packaged_choice(self):
        self.configure()
        code, out, s = self.qa("--target", "forge:1.20.1", "--suite", "m3", "--packaged")
        self.assertEqual(code, 0, out)
        argv = json.loads((self.state / "gradle-argv.json").read_text())
        self.assertEqual([a for a in argv if a.endswith(":qaPackaged")], [":forge:1.20.1:qaPackaged"])
        self.assertNotIn("check", argv)
        self.assertEqual([p["target"] for p in s["packaged"]], ["forge:1.20.1"])
        code, out, s = self.qa("--skip-packaged")
        self.assertEqual(code, 0, out)
        argv = json.loads((self.state / "gradle-argv.json").read_text())
        self.assertIn("check", argv)
        self.assertFalse([a for a in argv if "ackaged" in a])
        self.assertFalse(s["selection"]["packaged"])
        self.assertEqual(self.qa("--packaged", "--skip-packaged")[0], 2)

    def test_packaged_failures_fail_closed(self):
        self.configure(packaged={"forge:1.20.1": "fail", "neoforge:1.21.1": "none", "neoforge:26.1.2": "foreign"})
        code, out, s = self.qa()
        self.assertEqual(code, 1, out)
        self.assertTrue(all(t["passed"] for t in s["targets"]), "only the packaged jars should fail")
        forge, neo21, neo26 = s["packaged"]
        self.assertEqual(forge["failed_checks"], ["mixins"])
        self.assertIn("packaged check failed: mixins - PlayerMixin missing", forge["issues"])
        self.assertEqual(neo21["issues"], ["packaged probe wrote no result.json"])
        self.assertEqual(neo26["issues"], ["packaged result.json is for 'forge:9.9'"])
        self.assertFalse(any(p["passed"] for p in s["packaged"]))
        self.assertIn("neoforge:1.21.1: packaged probe wrote no result.json", s["issues"])
        self.configure(packaged={"forge:1.20.1": "lying"})
        code, out, s = self.qa("--target", "forge:1.20.1", "--packaged")
        self.assertEqual(code, 1, out)
        self.assertIn("claims success but 1 check(s) failed", " ".join(s["packaged"][0]["issues"]))

    def test_test_timeout_kills_client(self):
        self.configure(modes={"forge:1.20.1": "hang"})
        t0 = time.monotonic()
        code, out, s = self.qa("--target", "forge:1.20.1", "--test-timeout", "2")
        self.assertEqual(code, 1, out)
        self.assertLess(time.monotonic() - t0, 60)
        t = s["targets"][0]
        self.assertEqual([x["status"] for x in t["tests"]], ["passed", "timeout", "not run", "not run"])
        self.assertIn("test timeout: m2.armor", " ".join(t["issues"]))
        pid = int((Path(s["run_dir"]) / "forge-1.20.1" / "fake.pid").read_text())
        self.assertFalse(alive(pid))

    def test_target_timeout_and_linger(self):
        self.configure(modes={"forge:1.20.1": "hang_startup", "neoforge:26.1.2": "linger"})
        code, out, s = self.qa("--target", "forge:1.20.1,neoforge:26.1.2", "--target-timeout", "3")
        self.assertEqual(code, 1, out)
        self.assertIn("target timeout after 3s", " ".join(self.target(s, "forge:1.20.1")["issues"]))
        linger = self.target(s, "neoforge:26.1.2")
        self.assertTrue(all(t["passed"] for t in linger["tests"]))
        self.assertFalse(linger["passed"])
        self.assertIn("did not exit", " ".join(linger["issues"]))

    def test_wrong_order(self):
        self.configure(modes={"forge:1.20.1": "wrong_order"})
        code, out, s = self.qa("--target", "forge:1.20.1")
        self.assertEqual(code, 1, out)
        self.assertIn("out of order", " ".join(s["targets"][0]["issues"]))

    def test_inject_failure(self):
        self.configure(modes={"neoforge:26.1.2": "ignore_inject"})
        code, out, s = self.qa("--target", "forge:1.20.1", "--target", "neoforge:26.1.2", "--inject-failure")
        self.assertEqual(code, 1, out)
        a, b = self.target(s, "forge:1.20.1"), self.target(s, "neoforge:26.1.2")
        self.assertTrue(json.loads((Path(s["run_dir"]) / "forge-1.20.1" / "run-spec.json").read_text())["inject_failure"])
        self.assertEqual(a["tests"][0]["status"], "failed")
        self.assertEqual(a["issues"], [], "a nonzero exit after a reported failure is expected")
        self.assertIn("no test reported a failure", " ".join(b["issues"]))

    def test_gradle_failure_still_runs_exported_targets(self):
        self.configure(exit=1, failed_tasks=[":neoforge:26.1.2:releaseJar"], bad_spec=["neoforge:26.1.2"])
        code, out, s = self.qa()
        self.assertEqual(code, 1, out)
        self.assertEqual(s["gradle"]["failed_tasks"], [":neoforge:26.1.2:releaseJar"])
        self.assertIn("expected neoforge:26.1.2", " ".join(self.target(s, "neoforge:26.1.2")["issues"]))
        self.assertTrue(self.target(s, "forge:1.20.1")["passed"])
        self.assertIn("Gradle failed (exit 1)", " ".join(s["issues"]))

    def test_missing_launch_spec(self):
        self.configure(no_spec=["neoforge:26.1.2"])
        code, out, s = self.qa("--target", "neoforge:26.1.2")
        self.assertEqual(code, 1, out)
        self.assertIn("no launch spec", " ".join(s["targets"][0]["issues"]))

    def test_exit_code_must_match_results(self):
        self.configure(modes={"forge:1.20.1": "exit_zero_fail"})
        code, out, s = self.qa("--target", "forge:1.20.1")
        self.assertEqual(code, 1, out)
        self.assertIn("exited with code 0 although tests failed", " ".join(s["targets"][0]["issues"]))

    def test_interrupt_during_gradle(self):
        self.configure(sleep=600)
        p = self.start("--target", "forge:1.20.1")
        pidfile = self.state / "gradle.pid"
        deadline = time.monotonic() + 30
        while time.monotonic() < deadline and not (pidfile.exists() and pidfile.read_text()):
            time.sleep(0.1)
        pid = int(pidfile.read_text())
        p.send_signal(signal.SIGTERM)
        out, _ = p.communicate(timeout=30)
        self.assertEqual(p.returncode, 130, out)
        self.assertFalse(alive(pid), "Gradle left running")
        self.assertEqual(self.summary()["status"], "interrupted")

    def test_interrupt_tears_down(self):
        self.configure(modes={"forge:1.20.1": "ignore_term", "neoforge:26.1.2": "hang"})
        p = self.start("--target", "forge:1.20.1", "--target", "neoforge:26.1.2", "--jobs", "2")
        runs = self.root / "build" / "qa" / "runs"
        deadline = time.monotonic() + 60
        pids = []
        while time.monotonic() < deadline and len(pids) < 2:
            pids = [int(f.read_text()) for f in runs.glob("*/*/fake.pid") if f.read_text()]
            time.sleep(0.2)
        self.assertEqual(len(pids), 2, "clients did not start")
        time.sleep(1)
        p.send_signal(signal.SIGINT)
        out, _ = p.communicate(timeout=60)
        self.assertEqual(p.returncode, 130, out)
        s = self.summary()
        self.assertEqual(s["status"], "interrupted")
        self.assertEqual({t["status"] for t in s["targets"]}, {"interrupted"})
        for pid in pids:
            self.assertFalse(alive(pid), "client %d left running" % pid)
        for pidfile in self.state.glob("xvfb-*.pid"):
            self.assertFalse(alive(int(pidfile.read_text())), "Xvfb left running")


if __name__ == "__main__":
    unittest.main()
