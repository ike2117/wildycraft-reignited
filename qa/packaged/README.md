# Packaged Fabric 26.1.2 check

The [full gameplay suite](../README.md) includes this check. To run it
alone, without a display or GPU:

```sh
./gradlew -I qa/packaged/probe.gradle :fabric:26.1.2:qaPackaged --max-workers=3
```

The Gradle init script builds a test-only Fabric mod, puts it in an empty
game directory with the release jar, Fabric API, Architectury API and Trinkets Updated,
and starts a dedicated server in production mode. The probe runs during
mod initialization and exits before the EULA check or world creation.

[PackagedProbe](probe/src/wildycraft/qa/PackagedProbe.java) checks that
the game is not in a development environment, that WildyCraft and its
classes load from the release jar with the right version, that the
required mods load, that the jar holds the 3D scythe resource pack, and
that no project output is on the class path. Add
content checks (registry counts, recipes, loot tables) as content lands.

Reports go to `build/qa/packaged/`. Pass
`-PqaPackagedOutput=/absolute/path/to/empty-folder` to choose another
location and `-PqaPackagedTimeout=<seconds>` to change the 300-second
limit. Open `result.json` for each check, and `qa-packaged.log` for the
command and server output.
