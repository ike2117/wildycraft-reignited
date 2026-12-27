"""Starts one development server that carries out a list of chunk generation steps. See qa/chunkgen/README.md."""
import json
import os
import shutil
import subprocess
import sys
import time

from runner import client, logscan, procs

PROPERTIES = {
    "server-ip": "127.0.0.1", "server-port": "0", "online-mode": "false", "level-type": "minecraft:normal",
    "generate-structures": "true", "view-distance": "4", "simulation-distance": "4", "spawn-monsters": "false",
    "spawn-animals": "false", "spawn-npcs": "false", "difficulty": "peaceful", "max-tick-time": "-1",
    "pause-when-empty-seconds": "-1", "sync-chunk-writes": "false", "motd": "Wildycraft chunkgen",
}
# The heap is fixed, so that a run is not slower because the heap had to grow first. The last option lets the profiler name
# the right lines in compiled code.
JVM = ["-Xms6g", "-Xmx6g", "-XX:+UseG1GC", "-XX:+UnlockDiagnosticVMOptions", "-XX:+DebugNonSafepoints",
       "-XX:FlightRecorderOptions=stackdepth=512"]
SILENCE = 900.0  # seconds between two results


class ServerError(Exception):
    pass


def cpu_ticks():
    """Clock ticks that all of the machine's CPUs were busy for, without those that waited for a disk."""
    with open("/proc/stat") as stat:
        fields = [int(f) for f in stat.readline().split()[1:]]
    return sum(fields[:3]) + sum(fields[5:8])


def busy_cpus(seconds=3.0):
    before, start = cpu_ticks(), time.monotonic()
    time.sleep(seconds)
    return (cpu_ticks() - before) / os.sysconf("SC_CLK_TCK") / (time.monotonic() - start)


def run(target, spec_dir, folder, seed, steps, say, jvm=(), prepare=None, mods=()):
    """Returns the results of the steps, in their order. `prepare` may put data packs into the world's folder first, and `mods` are
    jars of other mods to run with, and settings for them."""
    folder.mkdir(parents=True)
    argv, env = client.load_spec(spec_dir / (target.replace(":", "-") + "-server.json"), target)
    argv = [a for a in argv if not a.startswith(("-Xmx", "-XX:+UseSerialGC"))]
    argv[1:1] = [*JVM, *jvm, "-Dwildycraft.qa.spec=chunkgen", "-Dwildycraft.qa.runtime=ChunkGenServer",
                 "-Dwildycraft.qa.side=server", "-Dwildycraft.qa.timers=true"]
    (folder / "eula.txt").write_text("eula=true\n")  # This throwaway folder's own acceptance, as in qa/multiplayer.py.
    client.write_scythe_settings(folder)
    (folder / "server.properties").write_text("".join("%s=%s\n" % kv for kv in {**PROPERTIES, "level-seed": seed}.items()))
    (folder / "chunkgen-plan.json").write_text(json.dumps(steps))
    for file in mods:
        place = folder / ("mods" if file.suffix == ".jar" else "config")
        place.mkdir(exist_ok=True)
        shutil.copy(file, place)
    if prepare:
        prepare(folder / "world" / "datapacks")
    log = folder / "console.log"
    with open(log, "wb") as out:
        proc = procs.start(argv, cwd=folder, env={**os.environ, **env}, stdout=out, stderr=subprocess.STDOUT)
    try:
        results = _watch(proc, folder, log, len(steps), say)
        if proc.wait(timeout=120) != 0:
            raise ServerError("the server exited with %s; see %s" % (proc.returncode, log))
    except subprocess.TimeoutExpired:
        raise ServerError("the server did not stop; see %s" % log)
    finally:
        procs.stop(proc)
        shutil.rmtree(folder / "world", ignore_errors=True)
    issues = [i for i in logscan.scan_file(log) if not i.startswith("no blocks atlas")]
    if mods:  # A server names every client class that another mod's mixins are for, and C2ME every function that it calls as it is.
        harmless = ("which is not present on the dedicated server", "for invalid dist DEDICATED_SERVER", "Generating DelegateNode for type")
        issues = [i for i in issues if not any(text in i for text in harmless)]
    if issues:
        raise ServerError("%s: %s" % (log, issues[:5]))
    return results


def _watch(proc, folder, log, expected, say):
    file, results, last = folder / "chunkgen-results.jsonl", [], time.monotonic()
    while proc.poll() is None:
        time.sleep(0.5)
        lines = file.read_text().splitlines() if file.exists() else []
        if len(lines) > len(results):
            last = time.monotonic()
            results = lines
            if sys.stdout.isatty():
                say("  %d results" % len(results), end="\r")
        elif time.monotonic() - last > SILENCE:
            raise ServerError("no result for %d s; see %s" % (SILENCE, log))
    results = file.read_text().splitlines() if file.exists() else []
    planned = json.loads((folder / "chunkgen-plan.json").read_text())
    if len(results) != sum(step["op"] != "profile" for step in planned):
        raise ServerError("only %d results for %d steps; see %s" % (len(results), expected, log))
    return [json.loads(line) for line in results]
