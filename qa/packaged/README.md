# Packaged Fabric 26.1.2 check

The [full gameplay suite](../README.md) includes this check. To run it
alone without a display or a GPU, set `JAVA_HOME` to JDK 25 and run
the following command from the repository root.

```sh
./gradlew -I qa/packaged/probe.gradle :fabric:26.1.2:qaPackaged --max-workers=3
```

Gradle writes a fresh report under `build/qa/packaged/`. To choose another
location, pass `-PqaPackagedOutput=/absolute/path/to/new-or-empty-folder`.
The server process has 300 seconds to finish by default. Set
`-PqaPackagedTimeout=60` to limit it to a minute.

## What gets tested

The Gradle init script builds a test-only Fabric mod in the target's
`build/qaPackaged/` directory. It copies that mod and the verified release
jar into an empty game directory, then starts Fabric Loader in production
mode with no Fabric API. The probe runs during dedicated-server initialization
and exits before the EULA check or world creation.

| Source | Checks |
| --- | --- |
| [PackagedProbe](probe/src/wildycraft/qa/PackagedProbe.java) | Loaded mods, version, class path and origin of the loaded Wildycraft classes |
| [Reloaded](probe/src/wildycraft/qa/Reloaded.java) | Registry counts, server data reload, tags, crafting, smelting, fuels and loot tables |
| [KnifeChecks](probe/src/wildycraft/qa/KnifeChecks.java) | Crafting remainders at damage 0, 18 and 19, including unchanged inputs |
| [ConfigChecks](probe/src/wildycraft/qa/ConfigChecks.java) | First launch, overrides, missing settings, unknown keys and recovery from malformed input |
| [NestChecks](probe/src/wildycraft/qa/NestChecks.java) | All 260 combinations of reward roll and quantity, including the order of random draws |
| [EncounterChecks](probe/src/wildycraft/qa/EncounterChecks.java) | Encounter block entity types, empty one-creature traps, the Dream Potion item and the four spawner presets |

When adding content, update the expected counts in `Reloaded.java` and
extend the relevant checks. Use the client tests for world interactions,
such as opening a nest with a full inventory. This probe covers one
packaged target and stops before server startup completes.

## Reading a failure

Open `result.json` for each check's name, status and detail. The report
starts with `passed` set to false. Gradle requires a successful process
exit and a complete set of results with a matching check count and
unique run identifier. A crash, timeout, stale result or failed check
fails the task.

See `qa-packaged.log` for the release jar path and SHA-256, Java command,
server output and checks. The isolated `run/` folder retains the two
jars, test configuration, logs and raw results.
