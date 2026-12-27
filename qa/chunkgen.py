#!/usr/bin/env python3
"""Measures chunk generation in Gielinor and proves that a change to it does not change the world. See qa/chunkgen/README.md."""
import argparse
import gzip
import json
import os
import re
import statistics
import struct
import subprocess
import sys
import time
from array import array
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
HERE = ROOT / "qa" / "chunkgen"
sys.path.insert(0, str(HERE))
import pack  # noqa: E402  (qa/chunkgen/pack.py)
import server  # noqa: E402  (qa/chunkgen/server.py)
from runner import procs  # noqa: E402

TARGETS = ["forge:1.20.1", "neoforge:1.21.1", "neoforge:26.1.2"]
SEEDS = ["42", "1337", "-7006652"]
PARTS = ["blocks", "biomes", "heightmaps", "block entities", "ticks", "structures", "light"]  # As in ChunkPrint.
STAGES = ["structures", "biomes", "noise", "surface", "carvers", "features", "mobs", "light", "save", "write"]
# How many chunks beyond the edge of an area each stage reaches, for the chunks inside to be finished.
RINGS = {"biomes": 3, "noise": 2, "surface": 2, "carvers": 2, "features": 1, "mobs": 0}
SERIAL = ["structures", "surface", "carvers", "features", "mobs"]  # These take turns on one thread, for the whole dimension.
AREA, VIEW, PRINT = 8, 20, 3  # Chunks along each side of a measured square, of the large one and of a hashed one.
# Middles of the squares that the seed's spots do not name, in chunks.
OVERWORLD = [(150, 0), (0, 150), (-150, 0), (0, -150), (220, 220), (-220, 220), (220, -220), (-220, -220)]
OVERWORLD_WARMUP = [(300, 0), (0, 300), (-300, 0), (0, -300)]
WILD = [(400, 400), (-700, 300), (300, -900), (-1500, -1500)]
MAX_BUSY = 1.0  # CPUs that other programs may use while time is measured


def say(text, end="\n"):
    print(text, end=end, flush=True)


def slug(target):
    return target.replace(":", "-")


def prepare(targets, skip):
    """Builds the servers. What `--skip-build` uses must be newer than every source, or it would test other code than there is."""
    stamps = [ROOT / "build" / "qa" / "chunkgen" / ("built-" + slug(target)) for target in targets]
    if skip:
        sources = [p for part in ("common/src", "common/versions", "forge/src", "neoforge/src", "qa/agent") for p in (ROOT / part).rglob("*")
                   if p.is_file() and not {"build", ".gradle"} & set(p.parts[len(ROOT.parts):])]
        newest = max(p.stat().st_mtime for p in sources)
        old = [s.name for s in stamps if not s.exists() or s.stat().st_mtime < newest]
        if old:
            sys.exit("Sources have changed since the last build (%s). Leave out --skip-build." % ", ".join(old))
    else:
        started = time.time()
        say("building")
        built = subprocess.run([str(ROOT / "gradlew"), "--console=plain", "-q", "qaPrepareMultiplayer", "-PqaTargets=" + ",".join(targets)],
                               cwd=ROOT, stdin=subprocess.DEVNULL)
        if built.returncode:
            sys.exit("the build failed")
        for stamp in stamps:
            stamp.touch()
            os.utime(stamp, (started, started))


def step(label, dimension, middle, size, order, **more):
    return {"op": "generate", "label": label, "dimension": dimension, "x": middle[0] - size // 2, "z": middle[1] - size // 2,
            "size": size, "order": order, **more}


def load_spots():
    return json.loads((HERE / "spots.json").read_text())


# ---- Spots ----

def spots(args, out):
    found = {}
    for seed in SEEDS:
        [result] = server.run("neoforge:26.1.2", args.specs, out / ("seed" + seed), seed, [{"op": "spots"}], say)
        found[seed] = {kind: result[kind] for kind in ("lands", "warmup", "borders")}
        say("seed %s: %s" % (seed, {kind: len(v) for kind, v in found[seed].items()}))
    text = json.dumps(found, indent=1)
    (HERE / "spots.json").write_text(re.sub(r"\[\s+(-?\d+),\s+(-?\d+)\s+\]", r"[\1, \2]", text) + "\n")


# ---- Time ----

def timed_steps(seed, run, profile):
    here = load_spots()[seed]
    # The large area is where every player arrives, so the plains there make way for others.
    here["lands"]["misthalin_plains"] = here["warmup"].pop("misthalin_plains")
    steps = [step("warmup", "gielinor", at, AREA, "together") for at in here["warmup"].values()]
    steps += [step("warmup", "overworld", at, AREA, "together") for at in OVERWORLD_WARMUP]
    lands = [step(name, "gielinor", at, AREA, "together") for name, at in here["lands"].items()]
    lands += [step("wild lands", "gielinor", WILD[0], AREA, "together"), step("large area", "gielinor", (0, 0), VIEW, "together")]
    # Every run begins with another land, so that none always profits the most from those before it.
    turn = run * 7 % len(lands)
    lands = lands[turn:] + lands[:turn]
    if profile:
        return steps + [{"op": "profile", "period": profile}, *lands, {"op": "profile"}]
    vanilla = [step("overworld %d" % i, "overworld", at, AREA, "together") for i, at in enumerate(OVERWORLD)]
    vanilla.append(step("large area", "overworld", (-700, 300), VIEW, "together"))
    return steps + (lands + vanilla if run % 2 else vanilla + lands)


def quiet(force):
    subprocess.run([str(ROOT / "gradlew"), "--stop", "-q"], cwd=ROOT, stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL)
    time.sleep(2)
    busy = server.busy_cpus()
    if busy > MAX_BUSY and not force:
        sys.exit("Other programs use %.1f CPUs, so no time measured now would mean anything. Try later, or use --force." % busy)
    return busy


def bench(args, out):
    report = {}
    for target in args.targets:
        runs = []
        for i in range(args.runs):
            busy = quiet(args.force)
            folder, cpu, start = out / ("%s-run%d" % (slug(target), i + 1)), server.cpu_ticks(), time.monotonic()
            children = os.times()
            results = server.run(target, args.specs, folder, args.seed, timed_steps(args.seed, i, None), say, args.jvm.split(),
                                 mods=args.mods)
            wall, after = time.monotonic() - start, os.times()
            game = after.children_user + after.children_system - children.children_user - children.children_system
            others = max(0.0, (server.cpu_ticks() - cpu) / os.sysconf("SC_CLK_TCK") - game) / wall
            say("%s run %d: %.0f s, other programs used %.2f CPUs before and %.2f during it" % (target, i + 1, wall, busy, others))
            if others > MAX_BUSY and not args.force:
                sys.exit("Other programs used too much of the machine during this run. Start again.")
            check_complete(target, results, args.mods)
            runs.append([r for r in results if r["label"] != "warmup"])
        report[target] = runs
    (out / "bench.json").write_text(json.dumps(report))
    text = "\n".join(table for target, runs in report.items() for table in bench_tables(target, runs))
    (out / "bench.md").write_text(text)
    say(text)


def spread(values, digits=1):
    middle = statistics.median(values)
    return "%.*f (%.*f to %.*f)" % (digits, middle, digits, min(values), digits, max(values))


def check_complete(target, results, mods=()):
    """Fails if a chunk was not finished, was there before, or did not get all of its neighbours: its time would mean nothing.

    Another mod may do the chunks around an area in its own way, so with some it is enough that the area itself was not there yet."""
    for r in results:
        found = {stage: r["stages"].get(stage, (0, 0))[0] for stage in RINGS}
        expected = {stage: (r["size"] + 2 * ring) ** 2 for stage, ring in RINGS.items()}
        fine = found["mobs"] == expected["mobs"] if mods else found == expected
        if r["finished"] != r["size"] ** 2 or not fine:
            raise server.ServerError("%s, %s: %d finished chunks, and the stages ran for %s chunks instead of %s" % (
                target, r["label"], r["finished"], found, expected))


def taken(result, stage):
    """How often a stage ran for an area and its surroundings, and the milliseconds of that."""
    return result["unloadStages" if stage in ("save", "write") else "stages"].get(stage, (0, 0))


def per_finished(result, stages=STAGES):
    """Milliseconds of work for each finished chunk, with what the unfinished chunks around the area took."""
    return sum(taken(result, stage)[1] for stage in stages) / result["size"] ** 2


def average(result, stage):
    """Milliseconds that a stage takes for one chunk, whether or not that is finished later."""
    calls, ms = taken(result, stage)
    return ms / max(1, calls)


def pooled(results):
    """The sums of several areas, as if they were one."""
    whole = {"size": sum(r["size"] ** 2 for r in results) ** 0.5, "stages": {}, "unloadStages": {}}
    for key in ("wallMs", "cpuMs", "gcMs", "jitMs", "allocatedMb"):
        whole[key] = sum(r[key] for r in results)
    for kind in ("stages", "unloadStages"):
        for r in results:
            for name, (calls, ms) in r[kind].items():
                before = whole[kind].get(name, (0, 0))
                whole[kind][name] = (before[0] + calls, before[1] + ms)
    return whole


def bench_tables(target, runs):
    groups = [("**Gielinor, all lands**", lambda r: r["dimension"] == "gielinor" and r["label"] != "large area"),
              ("**Overworld**", lambda r: r["dimension"] == "overworld" and r["label"] != "large area"),
              ("Gielinor, %d x %d chunks" % (VIEW, VIEW), lambda r: r["dimension"] == "gielinor" and r["label"] == "large area"),
              ("Overworld, %d x %d chunks" % (VIEW, VIEW), lambda r: r["dimension"] == "overworld" and r["label"] == "large area")]
    names = sorted(r["label"] for r in runs[0] if r["dimension"] == "gielinor" and r["label"] != "large area")
    groups += [(name, lambda r, name=name: r["label"] == name) for name in names]
    rows = [(name, [pooled([r for r in run if of(r)]) for run in runs]) for name, of in groups]
    yield "## %s, %d runs, median (lowest to highest)\n" % (target, len(runs))
    yield ("| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk "
           "| serial thread busy | serial limit, chunks per second | MB per finished chunk |")
    yield "|---|---|---|---|---|---|---|---|"
    for name, wholes in rows:
        serial = [per_finished(w, SERIAL) for w in wholes]
        yield "| %s | %s | %s | %s | %s | %.0f%% | %.0f | %.1f |" % (
            name, spread([w["size"] ** 2 / w["wallMs"] * 1000 for w in wholes]), spread([per_finished(w) for w in wholes], 2),
            spread([w["cpuMs"] / w["size"] ** 2 for w in wholes]), spread(serial, 2),
            100 * statistics.median(s * w["size"] ** 2 / w["wallMs"] for s, w in zip(serial, wholes)), 1000 / statistics.median(serial),
            statistics.median(w["allocatedMb"] / w["size"] ** 2 for w in wholes))
    for title, cost in (("Work by stage, ms per finished chunk", lambda w, s: per_finished(w, [s])),
                        ("Average of each stage, ms for one chunk, finished or not", average)):
        yield "\n### %s\n" % title
        yield "| | " + " | ".join(STAGES) + " |\n|---" + "|---" * len(STAGES) + "|"
        for name, wholes in rows:
            yield "| %s | %s |" % (name, " | ".join("%.2f" % statistics.median(cost(w, s) for w in wholes) for s in STAGES))
    yield "\n### Features of all lands, average ms per finished chunk and highest in one land\n"
    yield "| feature | average | highest |\n|---|---|---|"
    yield from feature_rows(rows)
    yield ""


def feature_rows(rows):
    def cost(whole, feature):
        return per_finished(whole, [feature])
    wholes, lands = rows[0][1], rows[4:]
    features = {f for w in wholes for f in w["stages"] if f.startswith("feature ")}
    ranked = sorted(features, key=lambda f: -statistics.median(cost(w, f) for w in wholes))
    for feature in ranked[:30]:
        most, where = max((statistics.median(cost(w, feature) for w in of), name) for name, of in lands)
        yield "| %s | %.3f | %.2f in %s |" % (feature[8:], statistics.median(cost(w, feature) for w in wholes), most, where)


# ---- Profile ----

def profile(args, out):
    for target in args.targets:
        quiet(args.force)
        folder = out / slug(target)
        new = target.endswith("26.1.2")
        check_complete(target, server.run(target, args.specs, folder, args.seed, timed_steps(args.seed, 0, "2ms" if new else "10 ms"), say))
        java = Path(json.loads((args.specs / "neoforge-26.1.2-server.json").read_text())["command"][0])
        subprocess.run([str(java), str(HERE / "ProfileReport.java"), str(folder / "chunkgen.jfr"), str(folder / "profile.tsv")], check=True)
        text = profile_text(target, folder / "profile.tsv")
        (folder / "profile.md").write_text(text)
        say(text + "\nMore in %s; the recording is beside it." % (folder / "profile.tsv"))


def profile_text(target, path, most=25):
    tables, samples = {}, 1
    for line in path.read_text().splitlines():
        table, row, count = line.split("\t")
        if table == "samples":
            samples = int(count)
        else:
            tables.setdefault(table, []).append((row, int(count)))
    text = ["## %s, %d samples" % (target, samples)]
    for table in ("kind", "stage", "stage and kind", "own time", "within mod methods", "called from the mod"):
        text += ["\n### %s\n" % table.capitalize(), "| | share |", "|---|---|"]
        text += ["| %s | %.1f%% |" % (row, 100 * count / samples) for row, count in tables.get(table, [])[:most]]
    return "\n".join(text)


# ---- Identity ----

def shared_borders():
    """Each pair of lands that meet in some world, given to one of the worlds in which they do, about as many to each."""
    here, shares = load_spots(), {seed: [] for seed in SEEDS}
    for name in sorted({name for of in here.values() for name in of["borders"]}):
        min((shares[s] for s in SEEDS if name in here[s]["borders"]), key=len).append(name)
    return shares


def print_steps(seed, order, out):
    here = load_spots()[seed]
    borders = {name: here["borders"][name] for name in shared_borders()[seed]}
    squares = [*here["lands"].items(), *borders.items(), *(("wild lands %d" % i, at) for i, at in enumerate(WILD))]
    if order == "shuffled":
        squares.reverse()
    return [step(name, "gielinor", at, PRINT, order, hash=str(out / ("%s.gz" % name.replace("|", "+").replace(" ", "_"))))
            for name, at in squares]


def take_prints(args, target, seed, order, folder):
    """Hashes by place and chunk. The blocks themselves stay in the folder."""
    steps, prepare = print_steps(seed, order, folder / "blocks"), None
    if args.pack:
        steps = [s for s in steps if s["label"] in load_spots()[seed]["lands"]]
        prepare = lambda packs: pack.write(packs / "wildycraft-qa", ROOT / "common", target.split(":")[1])  # noqa: E731
    results = server.run(target, args.specs, folder, seed, steps, say, prepare=prepare, mods=args.mods)
    if args.pack:
        found = {name.split("[")[0] for file in (folder / "blocks").glob("*.gz") for of in read_blocks(file).values() for name in of[0][0]}
        missing = [what for what, marker in pack.MARKERS.items() if "Block{%s}" % marker not in found]
        if missing:
            raise server.ServerError("nothing in the world shows these changes of the test data pack: " + ", ".join(missing))
    return {r["label"]: r["chunks"] for r in sorted(results, key=lambda r: r["label"])}


def baseline_path(target, packed):
    return HERE / "baseline" / (slug(target) + ("-pack" if packed else "") + ".json")


def identity(args, out):
    failed = False
    for target in args.targets:
        path = baseline_path(target, args.pack)
        known = json.loads(path.read_text()) if path.exists() else {}
        for seed in SEEDS[:1] if args.pack else args.seeds.split(","):
            start = time.monotonic()
            found = take_prints(args, target, seed, args.order, out / ("%s-seed%s" % (slug(target), seed)))
            chunks = sum(len(c) for c in found.values())
            say("%s seed %s: %d chunks in %.0f s" % (target, seed, chunks, time.monotonic() - start))
            if args.record:
                known[seed] = found
                path.parent.mkdir(exist_ok=True)
                path.write_text(compact(known))
                continue
            differing = compare(known.get(seed, {}), found)
            failed |= bool(differing)
            say("\n".join(differing) if differing else "  identical to the baseline")
    say("All blocks are in %s" % out)
    if failed:
        say("NOT IDENTICAL. To see which blocks differ, run `qa/chunkgen.py diff` on this folder and on one of the old code.")
    return 1 if failed else 0


def compact(prints):
    """One line for each chunk, so that a commit shows which ones changed."""
    return json.dumps(prints, indent=0, sort_keys=True) + "\n"


def compare(before, after):
    lines = []
    if set(before) != set(after):
        lines.append("  other places: %s" % sorted(set(before) ^ set(after))[:10])
    for place in sorted(set(before) & set(after)):
        old, new = before[place], after[place]
        if set(old) != set(new):
            lines.append("  %s: other chunks" % place)
            continue
        parts = {part: sum(old[c].split()[i] != new[c].split()[i] for c in old) for i, part in enumerate(PARTS)}
        if any(parts.values()):
            lines.append("  %s: %s of %d chunks" % (place, ", ".join("%s in %d" % p for p in parts.items() if p[1]), len(old)))
    return lines


def read_blocks(path):
    """{(x, z): (blocks, biomes)} of a file that ChunkPrint wrote; each is a list of names and an array of places in it."""
    data, at, chunks = gzip.open(path, "rb").read(), 0, {}
    while at < len(data):
        x, z, sections = struct.unpack_from(">iii", data, at)
        at += 12
        parts = []
        for values in (4096 * sections, 64 * sections):
            [count] = struct.unpack_from(">i", data, at)
            at, names = at + 4, []
            for _ in range(count):
                [length] = struct.unpack_from(">H", data, at)
                names.append(data[at + 2:at + 2 + length].decode())
                at += 2 + length
            places = array("H", data[at:at + 2 * values])
            places.byteswap()
            parts.append((names, places))
            at += 2 * values
        chunks[x, z] = parts
    return chunks


def diff(args, _):
    total = {}
    for old in sorted(args.before.glob("**/blocks/*.gz")):
        new = args.after / old.relative_to(args.before)
        if not new.exists():
            say("%s is missing" % new)
            continue
        before, after = read_blocks(old), read_blocks(new)
        for (x, z), parts in before.items():
            (names, places), (new_names, new_places) = parts[0], after[x, z][0]
            changed = [i for i in range(len(places)) if names[places[i]] != new_names[new_places[i]]]
            for i in changed:
                pair = "%s -> %s" % (names[places[i]], new_names[new_places[i]])
                total[pair] = total.get(pair, 0) + 1
            if changed:
                i = changed[0]
                say("%s chunk %d,%d: %d blocks, the first at %d %d %d: %s -> %s" % (
                    old.relative_to(args.before), x, z, len(changed), x * 16 + (i & 15), i >> 8, z * 16 + (i >> 4 & 15),
                    names[places[i]], new_names[new_places[i]]))
    say("%d blocks differ" % sum(total.values()))
    for pair, count in sorted(total.items(), key=lambda p: -p[1])[:30]:
        say("  %6d  %s" % (count, pair))
    return 1 if total else 0


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    for name, action in (("bench", bench), ("profile", profile), ("identity", identity), ("spots", spots), ("diff", diff)):
        command = commands.add_parser(name)
        command.set_defaults(action=action)
        if name == "diff":
            command.add_argument("before", type=Path)
            command.add_argument("after", type=Path)
            continue
        command.add_argument("--target", dest="targets", action="append", choices=TARGETS, help="default: %s" % (
            "all" if name == "identity" else "neoforge:26.1.2"))
        if name in ("bench", "identity"):
            command.add_argument("--mods", nargs="+", type=Path, default=[], metavar="FILE",
                                 help="jars of other mods to run with, and files for their config folder, for one --target")
        command.add_argument("--skip-build", action="store_true", help="use what the last run built")
        if name in ("bench", "profile"):
            command.add_argument("--seed", default=SEEDS[0], choices=SEEDS)
            command.add_argument("--force", action="store_true", help="measure even if other programs are busy")
        if name == "bench":
            command.add_argument("--runs", type=int, default=3, help="servers started one after the other for each version")
            command.add_argument("--jvm", default="", help="more options for the game's Java")
        if name == "identity":
            command.add_argument("--record", action="store_true", help="make what is generated now the baseline")
            command.add_argument("--seeds", default=",".join(SEEDS))
            command.add_argument("--pack", action="store_true", help="with a data pack that changes Gielinor as other mods do, "
                                 "in one seed")
            command.add_argument("--order", default="rows", choices=["rows", "reversed", "shuffled", "together"])
    args = parser.parse_args(argv)
    if args.command == "diff":
        return args.action(args, None)
    if getattr(args, "mods", None) and (len(args.targets or []) != 1 or getattr(args, "record", False)):
        parser.error("--mods needs one --target, and its chunks can be no baseline")
    args.targets = args.targets or (TARGETS if args.command == "identity" else ["neoforge:26.1.2"])
    out = ROOT / "build" / "qa" / "chunkgen" / time.strftime("%Y%m%d-%H%M%S")
    out.mkdir(parents=True)
    args.specs = ROOT / "build" / "qa" / "specs"
    prepare(sorted({*args.targets, "neoforge:26.1.2"}), args.skip_build)
    procs.install_signal_handlers()
    try:
        return args.action(args, out)
    except server.ServerError as e:
        say("FAILED: %s" % e)
        return 2
    finally:
        procs.stop_all()


if __name__ == "__main__":
    sys.exit(main())
