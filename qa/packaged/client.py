#!/usr/bin/env python3
"""Packaged client check: the release jar in a production client that joins a production server.

    python3 -B qa/packaged/client.py [--target forge:1.20.1] [--server-results DIR]

The server check (probe.gradle) runs first and leaves each loader's production server, mods and world. Here
that server starts again without the probe mod, and portablemc starts a production client that joins it.
No test code is loaded on either side. See qa/packaged/README.md.
"""
import argparse
import contextlib
import hashlib
import os
import re
import shutil
import signal
import socket
import struct
import subprocess
import sys
import tarfile
import time
import urllib.request
import uuid
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "qa"))
from runner.display import find_xvfb  # noqa: E402

TARGETS = ("forge:1.20.1", "neoforge:1.21.1", "neoforge:26.1.2")
CACHE = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle")) / "caches" / "wildycraft-qa"
PMC_NAME = "portablemc-5.0.6-linux-x86_64-gnu"
PMC_URL = "https://github.com/theorzr/portablemc/releases/download/v5.0.6/%s.tar.gz" % PMC_NAME
PMC_SHA256 = "9b55d0d75b4e5a30d697109869a301009c5927883d34746ce212605e8a61ecad"
PLAYER = "QaPlayer"
OPTIONS = ("onboardAccessibility:false", "pauseOnLostFocus:false", "tutorialStep:none", "renderDistance:6",
           "soundCategory_master:0.0", "skipMultiplayerWarning:true")
# Console answers that mean a command of the scene did nothing.
BAD_COMMAND = ("<--[HERE]", "No entity was found", "Unknown or incomplete command", "No player was found")
# What a client logs when the jar's assets or client code are broken.
BAD_CLIENT = re.compile(r"Missing textures? in|Unable to load model|Exception loading blockstate"
                        r"|(ERROR|FATAL).*wildycraft|Reported exception thrown")


class CheckFailed(Exception):
    pass


def scene():
    """Console commands that put the mod's blocks, armor and items in front of the player."""
    blocks = ("mithril_ore", "adamantite_ore", "runite_ore", "mithril_block", "adamant_block", "rune_block",
              "prayer_altar", "forinthry_pillar", "magic_log", "magic_leaves", "yew_planks", "teal_mushroom_cap")
    items = ("scythe_of_vitur", "abyssal_whip", "dragon_scimitar", "rune_pickaxe", "prayer_book",
             "prayer_potion_4", "dragon_bones", "primordial_boots", "neitiznot_faceguard")
    commands = ["gamemode creative " + PLAYER, "time set noon", "weather clear",
                "fill -8 199 -2 8 199 10 minecraft:stone", "tp %s 0.5 200 0.5 0 12" % PLAYER]
    commands += ["setblock %d 200 7 wildycraft:%s" % (6 - i, block) for i, block in enumerate(blocks)]
    for x, tier, helm in ((2, "torva", "full_helm"), (0, "dragon", "med_helm"), (-2, "rune", "med_helm")):
        commands.append('summon minecraft:armor_stand %d.5 200 4.5 {Rotation:[180f,0f],Tags:["%s"]}' % (x, tier))
        pieces = [("head", helm), ("chest", "platebody"), ("legs", "platelegs")]
        pieces += [] if tier == "torva" else [("feet", "boots")]
        commands += ["item replace entity @e[tag=%s] armor.%s with wildycraft:%s_%s" % (tier, slot, tier, piece)
                     for slot, piece in pieces]
    commands += ["item replace entity %s hotbar.%d with wildycraft:%s" % (PLAYER, i, item)
                 for i, item in enumerate(items)]
    return commands


def portablemc():
    """The pinned launcher, downloaded once and verified."""
    binary = CACHE / PMC_NAME / "portablemc"
    if binary.is_file():
        return binary
    CACHE.mkdir(parents=True, exist_ok=True)
    with urllib.request.urlopen(PMC_URL, timeout=60) as response:
        data = response.read()
    if hashlib.sha256(data).hexdigest() != PMC_SHA256:
        raise CheckFailed("portablemc download does not have the pinned SHA-256")
    archive = CACHE / (PMC_NAME + ".tar.gz")
    archive.write_bytes(data)
    with tarfile.open(archive) as tar:
        member = tar.extractfile(PMC_NAME + "/portablemc")
        if member is None:
            raise CheckFailed("portablemc archive has no launcher")
        binary.parent.mkdir(exist_ok=True)
        binary.write_bytes(member.read())
    binary.chmod(0o755)
    return binary


def build_server_results(targets, out):
    tasks = [":%s:%s:qaPackaged" % tuple(target.split(":")) for target in targets]
    command = [str(ROOT / "gradlew"), "-I", "qa/packaged/probe.gradle", "--continue",
               "-PqaPackagedOutput=%s" % out] + tasks
    if subprocess.run(command, cwd=ROOT, check=False).returncode != 0:
        raise CheckFailed("the packaged server check failed; fix that first")


def server_facts(results):
    """Loader version and Java launcher that the server check used, from its log."""
    text = (results / "qa-packaged.log").read_text(errors="replace")
    loader = re.search(r"^server:\s+\S+?:(forge|neoforge):(\S+) in (.+)$", text, re.M)
    java = re.search(r"^command:\s+(.+?) -Xmx", text, re.M)
    if not loader or not java:
        raise CheckFailed("cannot read %s" % (results / "qa-packaged.log"))
    return loader.group(1), loader.group(2), Path(loader.group(3)), java.group(1)


def free_port():
    with socket.socket() as probe:
        probe.bind(("127.0.0.1", 0))
        return probe.getsockname()[1]


def stage(results, base, installed, port):
    """Copies the server without the probe, and gives the client the same mods."""
    server, game = base / "server", base / "game"
    shutil.copytree(results / "run", server, symlinks=True)
    for probe in (server / "mods").glob("*qa-probe*"):
        probe.unlink()
    if not (server / "libraries").exists():
        (server / "libraries").symlink_to(installed / "libraries")
    properties = (server / "server.properties").read_text()
    # A port of this run's own, and monsters allowed so that a scene may summon them.
    properties = properties.replace("spawn-monsters=false", "spawn-monsters=true")
    properties = re.sub(r"(?m)^server-port=.*$", "server-port=%d" % port, properties)
    (server / "server.properties").write_text(properties)
    shutil.copytree(server / "mods", game / "mods")
    (game / "options.txt").write_text("\n".join(OPTIONS) + "\n")
    return server, game


def wait_for(log, pattern, process, seconds):
    deadline = time.monotonic() + seconds
    while time.monotonic() < deadline:
        found = re.search(pattern, log.read_text(errors="replace"))
        if found:
            return found
        if process.poll() is not None:
            break
        time.sleep(0.5)
    raise CheckFailed("no '%s' in %s" % (pattern, log))


@contextlib.contextmanager
def started(command, log, **kwargs):
    """A process in a group of its own, killed with its children on the way out."""
    with open(log, "wb") as output:
        process = subprocess.Popen(command, stdout=output, stderr=subprocess.STDOUT, start_new_session=True,
                                   **kwargs)
        try:
            yield process
        finally:
            with contextlib.suppress(ProcessLookupError):
                os.killpg(process.pid, signal.SIGKILL)
            process.wait()


def save_png(xwd, out):
    """Converts Xvfb's 32-bit framebuffer dump."""
    data = xwd.read_bytes()
    header = struct.unpack(">25I", data[:100])
    size, width, height, stride, colors = header[0], header[4], header[5], header[12], header[19]
    start = size + colors * 12
    rows = bytearray()
    for y in range(height):
        line = data[start + y * stride:start + y * stride + width * 4]
        rgb = bytearray(width * 3)
        rgb[0::3], rgb[1::3], rgb[2::3] = line[2::4], line[1::4], line[0::4]
        rows += b"\0" + rgb

    def chunk(kind, body):
        return struct.pack(">I", len(body)) + kind + body + struct.pack(">I", zlib.crc32(kind + body))

    out.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0))
                    + chunk(b"IDAT", zlib.compress(bytes(rows))) + chunk(b"IEND", b""))


def play(base, server, server_log, client, client_log, screenshot):
    """Waits for the join, sets the scene and checks that the client is still there."""
    wait_for(server_log, PLAYER + " joined the game", client, 180)
    time.sleep(5)
    server.stdin.write(("\n".join(scene()) + "\n").encode())
    server.stdin.flush()
    time.sleep(15)
    save_png(base / "Xvfb_screen0", screenshot)
    text = server_log.read_text(errors="replace")
    if client.poll() is not None or PLAYER + " left the game" in text:
        raise CheckFailed("the client did not stay connected")
    for line in text.splitlines():
        if any(bad in line for bad in BAD_COMMAND):
            raise CheckFailed("a command of the scene failed: %s" % line)
    for line in client_log.read_text(errors="replace").splitlines():
        if BAD_CLIENT.search(line):
            raise CheckFailed("client log: %s" % line[:300])


def check(target, results, base, pmc):
    loader, version, installed, java = server_facts(results)
    port = free_port()
    server_dir, game = stage(results, base, installed, port)
    arguments = next(server_dir.glob("libraries/net/*/*/%s/unix_args.txt" % version), None)
    if arguments is None:
        raise CheckFailed("no production server in %s" % installed)
    launcher = [str(pmc), "--main-dir", str(CACHE / "client"), "start", "%s::%s" % (loader, version),
                "--mc-dir", str(game), "--jvm", java, "--jvm-arg=-Xmx2G", "--resolution", "1280x720",
                "-u", PLAYER]
    server_log, client_log = base / "server.log", base / "client.log"
    command = [java, "-Xmx1g", "@%s" % arguments.relative_to(server_dir), "nogui"]
    with started(command, server_log, cwd=server_dir, stdin=subprocess.PIPE) as server:
        wait_for(server_log, r"Done \(", server, 120)
        display = [find_xvfb(), "-displayfd", "1", "-screen", "0", "1280x720x24", "-fbdir", str(base),
                   "-nolisten", "tcp"]
        with started(display, base / "xvfb.log") as xvfb:
            number = wait_for(base / "xvfb.log", r"(?m)^(\d+)$", xvfb, 20).group(1)
            env = dict(os.environ, DISPLAY=":" + number, LIBGL_ALWAYS_SOFTWARE="1")
            join = ["--join-server", "127.0.0.1", "--join-server-port", str(port)]
            with started(launcher + join, client_log, cwd=game, env=env) as client:
                play(base, server, server_log, client, client_log, base / "scene.png")


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--target", action="append", choices=TARGETS, help="default: all three")
    parser.add_argument("--server-results", type=Path,
                        help="output of an earlier packaged server check, instead of running it now")
    args = parser.parse_args()
    targets = args.target or TARGETS
    out = ROOT / "build" / "qa" / "client" / (time.strftime("%Y%m%d-%H%M%S-") + uuid.uuid4().hex[:6])
    out.mkdir(parents=True)
    failures = 0
    try:
        pmc = portablemc()
        results = args.server_results.resolve() if args.server_results else out / "server-check"
        if not args.server_results:
            build_server_results(targets, results)
    except (CheckFailed, OSError) as error:
        print("FAIL setup: %s" % error)
        return 1
    for target in targets:
        base = out / target.replace(":", "-")
        base.mkdir()
        began = time.monotonic()
        try:
            check(target, results / base.name, base, pmc)
            print("PASS %s in %.0fs: %s" % (target, time.monotonic() - began, base / "scene.png"))
        except (CheckFailed, OSError) as error:
            failures += 1
            print("FAIL %s: %s (logs in %s)" % (target, error, base))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
