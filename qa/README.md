# Gameplay tests

Run commands from the repository root.

```sh
./qa/run            # everything, before a merge
./qa/run --quick    # while developing
./qa/run --list-tests
./qa/run --target fabric:26.1.2 --test smoke.world
```

With no options, `./qa/run` makes one Gradle invocation to run
`check collectJars`, check the [packaged Fabric jar](packaged/README.md)
and prepare the six development clients (Fabric and Forge 1.20.1, Fabric
and NeoForge 1.21.1 and 26.1.2). Each client then creates one fresh
single-player world and runs every test in it, one after the other. The
arena and the player are reset before each test.
Multiplayer and dedicated-server gameplay has [its own runner](#multiplayer).

`--quick` runs every test on three of the clients, which cover each
Minecraft version and each loader once: Forge 1.20.1, NeoForge 1.21.1 and
Fabric 26.1.2. It does not replace the full run. Combine it with `--suite`
or `--test` to check one change in about a minute.

`--quick` or any target, suite or test filter gives a focused run, which
skips the build checks and the packaged probe. Add `--packaged` to include the
probe, or `--skip-packaged` to leave it out of a full run.

## Environment

Use Linux with Python 3.8 or newer, Xvfb, an OpenGL driver and a JDK on
`PATH` or in `JAVA_HOME` (the build uses a JDK 25 toolchain). On a VM without a GPU,
install Mesa's software rendering drivers and set
`LIBGL_ALWAYS_SOFTWARE=1`. The runner needs at least 2 GiB of free disk
space, plus more for Gradle dependencies and Minecraft assets on the
first run.

Each client gets its own virtual display. Set `XVFB_BIN` to override the
search for `Xvfb` on `PATH`. The number of clients that run at a time
follows from the machine: one per two CPUs and 2.5 GiB of available RAM.
Use `--jobs` to set it yourself, and do not start two runs at once.

## Speed

Nearly all of a run used to be spent waiting for game ticks, at 20 per
second. Clients now run in lockstep
([QaClock](../common/src/qa/java/io/github/ike2117/wildycraft/qa/QaClock.java)):
the game's clock moves on as soon as the client, the integrated server and
the test have finished with the current tick. The game still sees 20 ticks
per second of its own time, none is skipped, and every wait and assertion
counts the same ticks. On 6 cores without a GPU, a full run takes about 5
minutes instead of 22.

Two things differ from a game at normal speed:

- While a test only lets time pass, one frame per tick is due, and one in
  four of those is drawn. Around every action, check and screenshot all
  frames are drawn, 30 per second of game time.
- Races that depend on the wall clock are less likely to show up.

A slow frame, garbage collection or server tick costs no game time: the
other threads wait for it, for up to 10 seconds. `smoke.lockstep` checks
that by hanging each of them in turn.

`--realtime` plays at normal speed and draws every frame. Use it when a
result may depend on that. The multiplayer runner always does, as it
measures delays between processes.

## Reading a run

Open `build/qa/runs/<id>/summary.md` for timings, failures and links to
the evidence. `summary.json` holds the same data for automated use. The
command exits with 0 on success, 1 on failure, 2 for a usage or setup
error and 130 on interruption.

- Check `gradle.log` for build failures. For gameplay issues, start with
  the first failing assertion in the target's `results.jsonl` and read the
  surrounding events in `client.log`.
- `client.log` says how many ticks each test took. Its last lines count how
  often the clock had to go on without the client, the server or the test
  thread. That should be 0, and a test that fails after it says so.
- The runner allows 240 seconds for the first test to start. Use
  `--test-timeout` (default 120 seconds between test events) and
  `--target-timeout` (default 600 seconds per client) to change the other
  limits. Each test also has a 110-second deadline inside the game.
- Passing clients discard their worlds. Failed clients keep their game
  folders. Copy anything you want to keep out of `build/` before a clean.

The runner rejects missing, corrupt or blank screenshots. Still look at
the pictures for missing textures and rendering mistakes, and compare the
same view across loaders.

For `prayer.drain_and_lifecycle`, check that the overhead appears in third
person and disappears in the inventory portrait. The orb should clear the
active effect card in the inventory, the right-side offhand shield in the
left-handed view, and the hotbar attack indicator during cooldown.

## Multiplayer

```sh
python3 -B qa/multiplayer.py --only join,swings,pvp
python3 -B qa/multiplayer.py --target forge:1.20.1 --only join,prayer
```

This starts a development dedicated server and two real clients, Alice and
Bob, and has them play the parts named by `--only` (all by default; see
`--help`). The `latency` part repeats the core checks through a local
proxy that adds 180 ms per round trip. `--skip-build` reuses the launch
specs of an earlier run.

The server accepts any player name, so it only listens on 127.0.0.1. Each
run accepts the Minecraft EULA (`eula=true`) in its own throwaway folder.
Allow 7 GiB of free RAM.

Results go to `build/qa/multiplayer/<time>/results.json`. Every process
has a folder there with its `console.log`, its `screenshots` and
`events.jsonl`, the state it had in every tick in which that changed.
Each time a client gets a new player (joining, respawning, changing
dimension), it also logs a `newPlayer` event with the Prayer data it shows
before anything else from the server can arrive, so a gap there is caught
even if no tick falls into it.
`QaPuppet` in the QA source set answers the runner's requests in each
process; add new ones there and new parts in `qa/multiplayer.py`.

## Optional mods

`ORG_GRADLE_PROJECT_qaApothic=true ./qa/run --target neoforge:26.1.2 --suite prayer`
adds Apothic Attributes and Placebo to the Forge and NeoForge development
clients (use `--target forge:1.20.1` or `neoforge:1.21.1` for the older
versions), to check the prayer crit compatibility with them installed. They are never
dependencies of the release jar.

## Testing the runner

`python3 -B qa/tests/test_runner.py -v` runs the runner's self-tests with
simulated builds and clients. To check failure reporting in Minecraft,
add `--inject-failure` to a focused run and expect exit code 1.

## Adding a gameplay check

1. Add a method to a test class in the
   [QA source set](../common/src/qa/java/io/github/ike2117/wildycraft/qa/).
   Use [SmokeTests](../common/src/qa/java/io/github/ike2117/wildycraft/qa/SmokeTests.java)
   as a starting point. The arena and player are reset before each test.
2. Use `q.input` for gameplay actions, `q.server` to inspect the
   integrated server and `q.client` for client state. Wait with
   `q.waitServer` or `q.waitClient` and a tick limit, and put the observed
   values in failure messages.
3. Register the method in `QaTests.all()` and add the same ID in the same
   position in [tests.json](tests.json). The prefix before the dot names
   the suite. List every screenshot by a unique filename and take it with
   `q.screenshot`.

The harness is never part of a release jar. `gradle/qa.gradle` builds it
into separate jars that only the QA launch specs load.
