# Chunk generation: speed, profile and identity

[chunkgen.py](../chunkgen.py) starts development servers and has them generate land that nobody has been to. It needs no display.

```sh
python3 -B qa/chunkgen.py identity --target neoforge:26.1.2 --seeds 42   # did I change the world? 1 minute
python3 -B qa/chunkgen.py bench                                          # how fast is it? 5 minutes
python3 -B qa/chunkgen.py profile                                        # where does the time go? 1 minute
python3 -B qa/chunkgen.py identity                                       # all versions and seeds, 11 minutes
python3 -B qa/chunkgen.py identity --pack                                # with a changed Gielinor, 3 minutes
```

`--target` picks a version and can be repeated. `bench` and `profile` take `neoforge:26.1.2` without it, `identity` all three.
`--skip-build` uses what the last run has built, and refuses if a source is newer. Results go to `build/qa/chunkgen/<time>/`.

`bench` and `identity` can run with other mods, for one version: `--mods FILE...` copies jars into the server's `mods` folder and
other files into its `config` folder. The jars are only for that run: do not add them to the repository. A mod that spreads the work
over more threads makes the columns about serial work meaningless.

The places are in [spots.json](spots.json): for each of three seeds one inside every biome, one more for warming up, and one on
every border between two biomes. They stay the same whatever happens to the generator. Only make new ones, with
`chunkgen.py spots`, after the lands themselves have moved, and record a new baseline then.

## Speed

`bench` starts a server three times. Each warms up with about 20 areas that are not measured, then generates 8 x 8 finished chunks in
every biome and at 8 places in the Overworld, and one area of 20 x 20 in both. All chunks of an area are asked for at once, as
for a player who arrives. Each run begins with another land. Before each run it stops the Gradle daemons, and it refuses to
measure while other programs use more than one CPU.

- **Finished chunks per second** is what a player sees. It includes the half-finished chunks around the area, of which a small
  area has many, so only compare areas of the same size.
- **Work per finished chunk** adds up the time of all stages, also for the chunks around the area, and divides it by the finished
  chunks. For 64 finished chunks the game makes the biomes of 196, the noise, surface and carvers of 144 and the features of 100.
- **Serial work** is the part of that in structures, surface, carvers, features and mobs, which the game runs on one thread at a
  time for a whole dimension. **Serial thread busy** is how much of the time it ran.
- **Serial limit** is 1000 divided by the serial work: the finished chunks per second if that thread never had to wait. More CPUs
  or less work elsewhere cannot get past it, only less serial work can. In practice it is a little lower, as the thread also does
  things that are not timed. It is higher for a large area, with fewer chunks around each finished one.
- **Average of each stage** is for one chunk, finished or not. It hardly depends on the size of the area, so it is good for comparing
  one stage before and after a change. Do not add the averages up to work out a limit: the stages do not run equally often.

The three serial numbers mean nothing once something, such as C2ME, runs those stages on several threads at once.

`bench` and `profile` fail unless every chunk that was asked for came back finished and in its place, and each stage ran for just the
chunks that a new area needs. The game marks a request as done when it has given up on a chunk too, so waiting is not enough.

The times of stages and features come from hooks that the QA agent adds
([StageTimers](../agent/src/main/java/io/github/ike2117/wildycraft/qa/agent/StageTimers.java)). The first sampling of the
terrain's 2D functions happens in `biomes`, as that is where the game makes a chunk's noise.

[before.md](before.md) has the results from before anything was optimised. [after.md](after.md) has the latest, and
[c2me.md](c2me.md) those with C2ME.

## Profile

`profile` records the same areas of Gielinor once with Java's flight recorder. On 26.1.2 it samples by CPU time, on the other
versions by the clock. `profile.md` says how much is in the mod's own code, in the game's code that it calls, in the game's
code that works on the mod's data files, and in the rest of the game. `profile.tsv` has longer lists, also by line, and
`chunkgen.jfr` opens in JDK Mission Control.

## Identity

`identity` generates chunks inside every biome, on the borders and far out, and compares them with [baseline](baseline): for
each chunk a hash of its blocks, biomes, heightmaps, block entities, scheduled ticks, structures and light. If anything
differs it exits with 1. To see the blocks, run it with the old code too and compare the two folders:

```sh
python3 -B qa/chunkgen.py diff build/qa/chunkgen/<old> build/qa/chunkgen/<new>
```

The chunks get their features one after the other in a fixed order, and each run of the same code gives the same hashes. In a normal
game the order depends on the threads and on where players go, and the game's features depend on the order: a tree, a patch
of grass or a vein of ore that reaches into the next chunk may come before or after what grows there. `--order` shows that:
`reversed` and `shuffled` are other fixed orders, and `together` asks for all chunks at once, as `bench` does. With these
the comparison is expected to fail. On 26.1.2 with seed 42, about 0.01% of the blocks differ with `together`, not the same ones each time, and 0.05% with `shuffled`:
plants, leaves, logs and mushrooms, and ore against dirt and gravel. Biomes, structures and block entities are always the same.

So `identity` shows that a change leaves these chunks as they were for the same order. It cannot prove that a change to the threads
keeps the order that the game would have had, as there is none. Differences that small are no allowance for an optimisation: in the
same order there must be none at all. It also does not see:

- anything between the stages, such as wrong terrain that a later stage happens to cover;
- mobs and other entities, and what a structure keeps about its pieces beyond the blocks they placed;
- the order of scheduled ticks, and what happens when they run;
- chunks that were saved and loaded again, or generated by several threads at once, as features come one after the other;
- with `--pack`, borders between biomes, other seeds and each change of the pack on its own.

A change to the threads or to features, structures or saving needs tests of its own for these.

After a change that is meant to change the world, record a new baseline with `--record`, on the same commit. Never do that for an optimisation.

## Other mods

`identity --pack` does the same in one seed with a data pack that changes Gielinor in the ways that other mods and packs do: an ore
and a plant from biome modifiers, a carver in every biome's file, a structure, a surface rule, noise caves in the final
density and higher land in one of the terrain's functions. It fails if any of the first five is nowhere to be found, or if
the result differs from its own baseline. So a fast path that only knows the mod's own data does not pass.

It cannot stand in for mods that change the generator with mixins, such as C2ME, Lithostitched or TerraBlender.
