# Gameplay tests

Run commands from the repository root. Use the full suite before finishing
a milestone. For quick feedback after a change, run just the affected
tests across all targets that share the code.

```sh
./qa/run
./qa/run --list-tests
./qa/run --target fabric:26.1.2 --suite m3
./qa/run --test m3.hoes --test m3.plants
```

The last command runs the farming retest on all six targets. Repeat
`--target` to choose multiple clients. Combining `--suite` and `--test`
selects every test in the named suites plus the individual tests.
The runner executes each selected test once in manifest order.

## Environment

Use Linux with Python 3.8 or newer, Xvfb and an OpenGL driver. On a VM
without a GPU, install Mesa's software rendering drivers. Point
`JAVA_HOME` at JDK 25 and make JDK 17, 21 and 25 available to Gradle
toolchains. The runner checks for at least 2 GiB of free disk space.
Allow more for Gradle dependencies and Minecraft assets on the first run.

```sh
export LIBGL_ALWAYS_SOFTWARE=1
./qa/run --target fabric:26.1.2 --test m3.hoes
```

Each Linux client gets a separate virtual display. Set `XVFB_BIN` to
the executable path to override the search for `local-Xvfb` or `Xvfb`
on `PATH`. Two clients run at a time by default. Use `--jobs 1` on a
machine with limited RAM.

## What runs

The full command uses one Gradle invocation to run `check collectJars`,
exercise the [packaged Fabric 26.1.2 jar](packaged/README.md) without
Fabric API, and prepare the six development clients. Minecraft then
runs in fresh single-player worlds. Multiplayer and dedicated-server
gameplay still need separate tests.

Any target, suite or test filter selects a focused run. It prepares
only the requested clients and skips the full build checks and packaged
probe. Add `--packaged` to include the probe, or follow the linked
instructions to run it on its own. Use `--skip-packaged` to omit the
probe from an otherwise full run.

## Reading a run

Open `build/qa/runs/<id>/summary.md` for timings, failures and links to
the evidence. The runner also writes `summary.json` for automated use.
The command exits with 0 on success, 1 on failure, 2 for a usage or
setup error and 130 on interruption. A failed Gradle task fails the
run even if other targets still launch.

- Check `gradle.log` for build failures. For gameplay issues, start with
  the first failing assertion in the target's `results.jsonl` and read
  the surrounding events in `client.log`.
- The runner allows 240 seconds for the first test to start. Use
  `--test-timeout` to change the 120-second limit between test events
  and `--target-timeout` to change the 480-second limit per client.
  These flags only affect the Python runner. The Java tests have their
  own tick limits and a 110-second deadline per test.
- Passing clients discard their disposable worlds and remapping caches.
  Failed clients keep their game folders for diagnosis. Copy any evidence
  you want to keep outside `build/` before running a Gradle clean.

The runner checks screenshots for missing, corrupt or blank frames.
Inspect the pictures for missing textures, incorrect armor layers,
weapons clipping through the player and dark backgrounds behind
transparent saplings. Compare the same view across loaders on the same
Minecraft version. The Granite Maul uses a 3D model in hand on 26.1.2
and a flat icon on the older versions.

## Coverage and manual checks

The [manifest](tests.json) lists 50 scenarios and 76 screenshots per
client. Tests use a single-player world and reset the player and test
area between scenarios. They set up fixtures with commands, send input
through the client, and check outcomes on the integrated server.

| Suite | Automated gameplay |
| --- | --- |
| `m1` | Creative tabs and search, placement, mining tiers and drops, furnace output and XP, packing and unpacking bars, save and reload |
| `m2` | Equipment search, weapon damage and knockback, armor and health, tool use and crafting |
| `m3` | Terrain and trees, tilling, planting, irrigation, leaf decay, nest rewards and inventory space, drops, crafting and smelting |
| `m10` | Every Wildycraft advancement earned in Survival, the advancements tab, Freezing Aura particles, spawn cap options and death messages |

The farm test checks fruit on adjacent Gielinor Soil and adjacent
Gielinor Farmland on every target. See [the terrain differences](../PORTING.md#terrain-differences-to-revisit)
for how each loader allows it. Random ticks are accelerated for growth
and decay. Timing natural growth and measuring Fortune drop rates require
separate checks. The packaged probe covers every nest roll and amount.
In the client, the partial egg stack test checks what happens on up to
ten attempts, so it may never roll a reward that fits.

For equipment changes, also inspect Black armor, trimmed Rune platelegs,
the knife and K'ril's Cleaver in Creative search on older versions.
Test random godsword effects and the health setting after a restart
using [the equipment checks](../PORTING.md).

### Fabric 1.21.1 knife remainder

No shipped recipe uses up knife durability yet. The packaged 26.1.2
probe tests the crafting remainder directly. To reproduce the earlier
1.21.1 crafter test after changes to crafting hooks, use a disposable
world with commands enabled. Put these two files under that world's
`datapacks/knife-test/` directory, outside the mod's resources.

`pack.mcmeta`

```json
{"pack":{"pack_format":48,"description":"Temporary knife durability check"}}
```

`data/qa/recipe/knife.json`

```json
{
  "type": "minecraft:crafting_shapeless",
  "ingredients": [{"item":"wildycraft:knife"}, {"item":"minecraft:stick"}],
  "result": {"id":"minecraft:diamond"}
}
```

Run `/reload`, check `/datapack list enabled`, and place a crafter facing
an empty chest. Insert a fresh knife and a vanilla stick. Pulse the crafter
once. Expect a diamond and a knife with damage 1. Empty the chest and
repeat with a new stick and a knife from
`/give @s wildycraft:knife[minecraft:damage=19]`. Only the diamond should
reach the chest. Discard the temporary world after the check.

## Testing the runner

Run `python3 -B qa/tests/test_runner.py -v` for self-tests with simulated
builds and clients. A separate check starts two virtual displays when
Xvfb is available. To exercise failure reporting in Minecraft, use
`./qa/run --target fabric:26.1.2 --test m3.hoes --inject-failure`.
Expect exit code 1 and an intentionally failed test in the summary.

## Adding a gameplay check

1. Add a test in the [QA source set](../common/src/qa/java/io/github/ike2117/wildycraft/qa/).
   Use [M1Tests](../common/src/qa/java/io/github/ike2117/wildycraft/qa/M1Tests.java)
   as a reference. The suite resets the testing area and player before
   each test. Set up any other state the test needs so it can run alone.
2. Use `q.input` for gameplay actions. Use `q.server` to inspect the
   integrated server and `q.client` for client state. Wait for a specific
   condition with `q.waitServer` or `q.waitClient` and give it a tick
   limit. Include the observed values in failure messages.
3. Register the method in [QaTests.all()](../common/src/qa/java/io/github/ike2117/wildycraft/qa/QaTests.java)
   and add the same ID in the same position in [tests.json](tests.json).
   The prefix before the dot selects the suite. List every expected
   screenshot by its unique filename and capture it with `q.screenshot`.
4. Run the new test alone on all targets, then in the full suite to catch
   interactions with earlier tests. Update [the packaged checks](packaged/README.md)
   when registry or recipe counts change.

See the [manual gameplay checks](../PORTING.md) for the expected behavior
and the [benchmark notes](BENCHMARK.md) for timing and coverage comparisons.
