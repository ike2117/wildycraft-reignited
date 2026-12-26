# Packaged jars

Development clients run the project's classes with Mojang's names. Players
run a jar that Gradle has merged, transformed and, on Forge 1.20.1, renamed.
This check starts what players run: a production dedicated server of each
loader, installed with its official installer, with only these files in
`mods/`:

- the release jar, the same file that `collectJars` copies
- the published jars of Architectury API, Curios, Apothic Attributes and
  Placebo, in the versions of `versions/<version>/gradle.properties`
- a small test-only mod that does the checking ([probe](probe))

A full `./qa/run` includes it, and so does a focused run with `--packaged`.
To run it alone, without a display or GPU:

```sh
./gradlew -I qa/packaged/probe.gradle --continue :forge:1.20.1:qaPackaged \
    :neoforge:1.21.1:qaPackaged :neoforge:26.1.2:qaPackaged
```

All three take about 20 seconds and 2 GiB of RAM once the servers are
installed. The first run downloads them (500 MB together, under a minute on a
fast connection) to `caches/wildycraft-qa/servers` in the Gradle user home,
where every checkout shares them. Delete a folder there to install it again.
With `--offline`, a server that is not installed yet makes the check fail.

An installer only runs if its SHA-256 is the one in
`versions/<version>/gradle.properties`, next to the loader's version. It
then checks its own downloads against the hashes it carries. To move to
another loader version, take the new value from the `.sha256` file beside
the installer on `maven.minecraftforge.net` or
`maven.neoforged.net/releases`, and compare it with `sha256sum` of a copy
you downloaded.

Mods only load after the Minecraft EULA check, so each run accepts the EULA
(`eula=true`) in its own throwaway folder. The server listens on 127.0.0.1
only, on a free port.

## What it checks

- The release jar is staged unchanged, and still is after the run. Nothing
  but the mods above is installed, and the class and module paths hold only
  the installed server.
- The loader says it is a production dedicated server. WildyCraft and its
  classes load from the release jar, with the right version, and all four
  required mods load.
- The jar holds the 3D weapon pack for its Minecraft version, byte for byte
  as in the sources.
- Every common and server mixin is applied to its target class, and the mixin
  configs do not tolerate a target that is missing.
- Every method and field that the jar's common code uses from Minecraft, the
  loader and the other mods exists on this server under that name. This finds
  code that was not renamed for 1.20.1, even if nothing runs it here. Code
  for Every Compat, which is optional, is only checked when that is installed:
  [how](../README.md#reading-a-run).
- The server makes a world, answers `/wildycraft scythe inspect` from the
  jar's own data pack, logs no error about WildyCraft, and stops with exit
  code 0 within 180 seconds.

A missing, incomplete or old result fails, as does a server that crashes or
hangs.

## What it cannot check

A dedicated server has no client classes. For client mixins the check only
looks whether their classes are in the jar, and it leaves the mod's `client`
packages out of the method and field check. No player joins, so gameplay on
the packaged jar is not tested either. An override that kept its development
name is not found, as it looks like a method of the mod's own.

## Reports

Reports go to `build/qa/packaged/<time>/<target>/`, or to
`build/qa/runs/<id>/packaged/<target>/` from `./qa/run`. Open `result.json`
for each check and `qa-packaged.log` for the command and the server's output.
`-PqaPackagedOutput=/absolute/path` chooses another folder and
`-PqaPackagedTimeout=<seconds>` another limit.

When a mixin becomes empty on some version, name it in
[MixinChecks](probe/common/wildycraft/qa/MixinChecks.java). When the mod
requires another mod, add it to `requiredMods` and `requiredIds` in
[probe.gradle](probe.gradle).
