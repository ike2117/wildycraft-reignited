# Gameplay tests

Run commands from the repository root.

```sh
./qa/run                                # everything, before opening or merging a PR
./qa/run --quick --changed              # while developing: affected tests across all 3 versions
./qa/run --quick --tag fog              # run a focused slice of a large suite
./qa/run --quick --tag trees --skip-build # rerun without rebuilding when sources are unchanged
./qa/run --pictures-for fog             # full run, with extra pictures only for the named suite/tag
./qa/run --pictures                     # full run with every picture (global visuals, terrain or assets)
./qa/run --list-tags
./qa/run --list-tests
./qa/run --target neoforge:26.1.2 --test smoke.world
```

With no options, `./qa/run` makes one Gradle invocation to run
`check collectJars`, try the three [packaged jars](packaged/README.md) on
production servers and prepare the three development targets (Forge 1.20.1,
NeoForge 1.21.1 and NeoForge 26.1.2). Server-only tests run on headless
dedicated servers in parallel with the development clients, which create one
fresh single-player world and run the remaining tests one after the other
with the arena and player reset before each test.
Multiplayer and dedicated-server gameplay has [its own runner](#multiplayer).
The release jars in a real game client have [their own check](packaged/README.md#client-check),
which `./qa/run` does not include.

Every client and server here loads the mods that Wildycraft requires, among
them Apothic Attributes and its library Placebo.

`--quick` or any target, suite, tag, test or `--changed` filter gives a focused
run, which skips the build checks and the packaged jars. `--quick` alone still
runs every test on every target. Combine it with `--changed`, `--tag` or
`--suite` to check one change across all three versions in about 1–3 minutes.
Add `--packaged` to include the packaged jars of the selected targets, or
`--skip-packaged` to leave them out of a full run.

- `--tag NAME` / `--exclude-tag NAME` / `--list-tags`: splits large suites such
  as `gielinor` (`fog`, `air`, `worldgen-map`, `worldgen-chunks`, `wilderness`,
  `troll`, `fossil`, `trees`, `saplings`, `lumbridge`, `footpaths`, `village`, `tour`, `look`) and `equipment`
  (`scythe`, `weapons`, `armor`, `progression`, `visuals`), plus `smoke` and
  `fast`.
- `--changed [REF]`: inspects git changes (against the merge-base with `main`
  on feature branches, or `HEAD` plus the working tree) and picks matching
  suites, tags or tests and scoped `--pictures-for` across all three versions,
  printing why each was chosen. Add `--list-tests` to preview the selection.
- `--pictures-for NAME`: enables extra pictures (and `only_with_pictures`
  tests) only for the named suite or tag, avoiding a full 484-screenshot
  `--pictures` run (397 additional pictures) when only one feature's visuals
  changed.
- `--skip-build`: reuses the last cached launch specs under
  `build/qa/runner-cache/` when no sources or optional-mod settings have
  changed since; refuses with an error if anything changed.
- `--exhaustive`: runs the full 48-seed sweep in `gielinor` on all three
  versions. By default `neoforge:26.1.2` runs all 48 seeds while `1.20.1` and
  `1.21.1` check fingerprints, map sheets, regression seeds and a smaller
  sample.
- `--client-only`: forces every test onto dev clients instead of splitting
  server-only tests onto headless servers.

## Pictures

A run only takes the pictures that a check needs, and a few of the most
telling ones. Every other picture is for a person to judge, and costs more
time than any check. `--pictures` takes them all. **Do that once per
round of work after changing visuals, terrain, plants, fog or assets**, and look
at them (see [Reading a run](#reading-a-run)). It adds:

- the tests that do nothing but take pictures: the twelve landscapes
  `gielinor.look_…`, `gielinor.look_bark`, `look_charred`,
  `look_magic_leaves` and `look_saplings`, `woods.look_sets`,
  `woods.look_others` and `stone.look`
- the views of the regions, cliffs and Karamja's volcano in
  `gielinor.tour_…` and `gielinor.volcano`, and the pictures of
  `gielinor.river_air`, with a longer view
- the frame-by-frame animations and most of the angles in
  `equipment.scythe_visuals`, `weapon_models`, `scythe_switch` and
  `winged_armor`, among them the scythe in 3D

It combines with every filter, as in `./qa/run --quick --suite stone
--pictures`. When only one feature's visuals changed, use `--pictures-for
<suite|tag>` instead of `--pictures` to take extra pictures (and
`only_with_pictures` tests) only for that suite or tag. A picture test also
runs without either flag when `--test`, `--suite` or `--tag` names it (for
example, `--tag saplings` includes `gielinor.look_saplings`). In
[tests.json](tests.json), `pictures` lists what a test takes on top, and
`only_with_pictures` marks a test that has nothing else to do. In both kinds of
run, a picture that is missing or that is not listed fails its test.

## Environment

Use Linux with Python 3.8 or newer, Xvfb, an OpenGL driver and a JDK on
`PATH` or in `JAVA_HOME` (the build uses a JDK 25 toolchain). On a VM without a GPU,
install Mesa's software rendering drivers and set
`LIBGL_ALWAYS_SOFTWARE=1`. The runner needs at least 2 GiB of free disk
space, plus more for Gradle dependencies and Minecraft assets on the
first run.

Each client gets its own virtual display. Set `XVFB_BIN` to override the
search for `Xvfb` on `PATH`. The number of clients that run at a time
follows from the machine: one per two CPUs and 3.5 GiB of available RAM, plus
1 GiB for everything else, so all three need 11.5 GiB. A client was measured to use up
to 3.5 GiB. `--jobs` sets the number, but never to more than the memory holds. Runs may
overlap if there is enough free memory for all of them. Gradle daemons left over from other
builds can take several GiB: `./gradlew --stop` ends them.

## Speed

Nearly all of a run used to be spent waiting for game ticks, at 20 per
second. Clients now run in lockstep
([QaClock](../common/src/qa/java/io/github/ike2117/wildycraft/qa/QaClock.java)):
the game's clock moves on as soon as the client, the integrated server and
the test have finished with the current tick. The game still sees 20 ticks
per second of its own time, none is skipped, and every wait and assertion
counts the same ticks. On 12 virtual CPUs without a GPU, a full run takes about 9
minutes (8:49 measured), and with `--pictures` about twice as long (18:47 with only two clients at a time).
The `gielinor` suite is the largest part of both. The CPUs are the limit
there: two clients for each version, with the tests divided between them, took no less time and more
memory than the machine had.

Two things differ from a game at normal speed:

- While a test only lets time pass, one frame per tick is due, and one in
  four of those is drawn. The same goes for the whole wait for the land
  after a teleport in Gielinor. While the game loads its resources again, or a test only asks the server about a land that nobody is in
  ([GielinorChunks](../common/src/qa/java/io/github/ike2117/wildycraft/qa/GielinorChunks.java)), it is one in sixteen. Around every other action, check and
  screenshot all frames are drawn, 30 per second of game time.
- Races that depend on the wall clock are less likely to show up.

A slow frame, garbage collection or server tick costs no game time: the
other threads wait for it, for up to 10 seconds. `smoke.lockstep` checks
that by hanging each of them in turn.

Work that needs no game, such as checking the maps of many seeds, is spread
over multiple threads (default 4, scaled by `-Dwildycraft.qa.work_threads`
based on concurrency;
[QaWork](../common/src/qa/java/io/github/ike2117/wildycraft/qa/QaWork.java)).
Its results are still checked one by one in a fixed order. The test world is
mapped once per process; only `gielinor.same_map` and `gielinor.reopened_world`, which are about that,
map it again.

### Headless server track

The 61 server-only tests (most of `gielinor`: maps, seeds, chunks, craters,
shores, trees, groves, lava, and tours or the Lumbridge dock when pictures are off) run automatically
on headless dedicated servers (`QaServerRuntime`, no Xvfb or OpenGL, budgeted
at 2.5 GiB of RAM each) unless `--client-only` is passed.

- Server-only selections (`--tag trees`, `--tag wilderness`, `--tag troll`,
  etc.) never start a client or Xvfb at all.
- Mixed and full runs execute each target's headless server and dev client
  concurrently within the machine's RAM budget, merging their outcomes into one
  manifest-ordered summary.
- Gradle uses its warm daemon when RAM allows, and switches to `--no-daemon`
  automatically when free memory is tight for the planned clients and servers.

`--realtime` plays at normal speed and draws every frame. Use it when a
result may depend on that. The multiplayer runner always does, as it
measures delays between processes.

## Reading a run

Open `build/qa/runs/<id>/summary.md` for timings, failures and links to
the evidence. `summary.json` holds the same data for automated use. The
command exits with 0 on success, 1 on failure, 2 for a usage or setup
error and 130 on interruption.

- For a packaged jar, open `packaged/<target>/result.json` and the
  `qa-packaged.log` beside it.
- Check `gradle.log` for build failures. For gameplay issues, start with
  the first failing assertion in the target's `results.jsonl` (or
  `server/results.jsonl` for headless server tests) and read the surrounding
  events in `client.log`, or `server/server.log`.
- `client.log` says how many ticks each test took, and how much of its
  time went into drawing, and for each view of Gielinor how long the chunks, the
  drawing and the search for more to draw took
  ([QaTimes](../common/src/qa/java/io/github/ike2117/wildycraft/qa/QaTimes.java)). Its last lines count how
  often the clock had to go on without the client, the server or the test
  thread. That should be 0, and a test that fails after it says so.
- The runner allows 240 seconds for the first test to start. Use
  `--test-timeout` (default 120 seconds between test events) and
  `--target-timeout` (default 1800 seconds per client, where a full run takes up to about 1300) to change the other
  limits. Each test also has a 110-second deadline inside the game.
- Passing clients discard their worlds. Failed clients keep their game
  folders. Copy anything you want to keep out of `build/` before a clean.

The runner rejects missing, corrupt or blank screenshots, and looks at each while the client goes on with the next test. Still look at
the pictures for missing textures and rendering mistakes, and compare the
same view across loaders. Most of what follows needs `--pictures`.

For `prayer.drain_and_lifecycle`, check that the overhead appears in third
person and disappears in the inventory portrait. The orb should clear the
active effect card in the inventory, the right-side offhand shield in the
left-handed view, and the hotbar attack indicator during cooldown.

For `equipment.weapon_models`, compare the flat sprites with both hands in the
first- and third-person screenshots. Check the hotbar stays flat, the blades
clear the crosshair and the baby husk wears all four pieces of Dragon armor.
For each scimitar, compare the left and right profiles with the pack off and
on. The convex cutting edge should face down and the point should sweep up.
Check that Mithril stays blue in first person and the grip meets each hand.
Compare the front, side, back and both three-quarter Torva portraits, taken
with a narrow field of view. The default has raised plates. The pack replaces
them with layered plate: a low central crest, short blades beside the helm and
on each shoulder, gems on the pauldrons and chest, waist lames, tassets, knee
guards and stepped boots. The blades should stay below the crest and not read as
horns, no plate should flicker, and left and right should mirror each other. Check both hands hang near the bottom of the first-person
view at rest and both abyssal weapons lift, extend and settle in each view.
The test also loads the old 3D Scythe selection before toggling the pack, and with the pack on takes a scythe in hand. Without `--pictures`
it shows the front of both Torva looks, one scimitar, one whip and the husk.

For `equipment.winged_armor`, check that both Neitiznot helms have a small white
wing on each side and the Primordial boots one on each outer ankle, mirrored and
attached to the armor. The glint should be on the helm only in `wings-mixed.png`
and on both in `wings-enchanted.png`, wings included. The baby and the small
armor stand should have no raised wings.

For the `teleport` suite, follow `home_teleport-cast-….png` and `home_teleport-arrival-….png` in the order of their numbers, which are ticks. The
player should turn to the camera, draw a closed circle with the tip of the chalk on its line, sit down and read an open book. Then the star
and the eight runes light up, a column of light rises, and in Gielinor they close the book, stand up and turn away again. There should never
be two books. In `home_teleport-torva-….png` and `home_teleport-left-….png`, armor should bend with the elbows and knees without gaps, and a left-handed
player should do it all the other way round.
No grass or flower should stand in the circle in Gielinor.

The `gielinor` suite draws some of its pictures itself. `gielinor-atlas.png` shows
the biomes around the origin and `gielinor-terrain.png` the heights, water and
borders: north is up, and the red cross marks the origin. `gielinor-cave-slice.png` has the layer at Y 24
from above and a cut from bottom to Y 127 below it. All three should be the same on every
version, or nearly so. `gielinor-seeds-near.png` and `gielinor-seeds-far.png` are sheets with
six worlds of other seeds, about 7,200 and 24,000 blocks across. Misthalin should
always be at the cross, and all else should be as random as in a new Minecraft world: other lands around it in each world, every land
coming again farther out, and nothing that looks like a plan. Fossil Islands are the only land that is always an island, in the
open sea. The seas should be irregular, without a ring of sea around the cross. Misthalin's borders should wind, without long straight
lines and without a circle around the cross. There are always temperate lands between snow and desert. Where two lands touch, their biomes
should mix in patches in a narrow band, and be whole on both sides of it. The far sheet leaves out rivers and beaches, which would only be specks. In the pictures of the tour, each region should be recognisable, without floating rocks or
missing plants. The two pictures of cliffs should show level bands of rock. The mobs of each biome's list are checked by the rules of the game,
by day and by night, except for slimes. The server does that for itself, with nobody there.

`gielinor.footpaths` prints how many footpaths four worlds have and how long they are, `gielinor.footpaths_from_castle` checks
that those from Lumbridge Castle come out of Misthalin in many worlds (more with `--exhaustive`), and `gielinor.footpaths_walked` goes along one and over bridges,
with the banks before and behind them. In
`look-footpaths_….png` a path should be easy to follow but not look built: soft bends, ragged edges, the ground of its land, and no tree on it. The two
pictures of ends should show it break up into patches and stop.

`creative.own_tab` compares the Wildycraft tab with the item registry, so it fails for a new item until that is in a group of
`WildycraftTab`. `creative-tab_1.png` to `_6.png` show the tab from top to bottom.

The `woods` suite covers everything that Gielinor's woods are made into. `woods.like_vanilla` compares each part with vanilla's of spruce,
and `woods.recipes` crafts with every wood, also mixed with others. In the pictures `woods-<wood>.png`, doors, signs, boats and all other
parts of a set should have its colours, and `woods-altars.png` shows an altar of every wood.
`village-blocks.png` shows Timbered Plaster of every wood in its three patterns, whose frames should have the colours of the wood, and Star
Windows, through which one should see the sky. `village-blocks_windows.png` has both Star Windows, the grey one and that of sandstone, in
a wall of the block that frames them and alone. `village-blocks_wooden_windows.png` has the one of every wood on its planks, whose tones the
frame should have.

The `stone` suite covers Forinthry Stone. In `stone-day.png` and `stone-night.png`, with a closer and a farther view of each, the
embers of the smouldering blocks should stay bright at night, also from afar, without lighting anything around them. In
`stone-walls.png` the courses and joints should run on from block to block, and the cracked bricks should be easy to tell from the whole ones.

`woods.other_mods` looks at planks of other mods, of which a normal run has none. To run it with Biomes O' Plenty, with or without
Every Compat, and to try the release jars with both of them on production servers:

```sh
ORG_GRADLE_PROJECT_qaOtherWoods=compat ./qa/run --quick --test woods.other_mods
ORG_GRADLE_PROJECT_qaOtherWoods=planks ./qa/run --quick --test woods.other_mods
./gradlew -I qa/packaged/probe.gradle -PqaPackagedOtherWoods=true --continue :forge:1.20.1:qaPackaged \
    :neoforge:1.21.1:qaPackaged :neoforge:26.1.2:qaPackaged
```

Do this after a change to the altars, to Timbered Plaster, to the wooden Star Windows or to the version of Every Compat. These mods log a few errors of their own. `OTHER_MODS_ERRORS` in
`qa/runner/logscan.py` lists them word for word, and they only count as harmless in such a run. With `compat`, each kind of planks should have its own altar in `woods-other_mods.png`
and its own Timbered Plaster in `woods-other_mods_plaster.png`, with plaster as pale as that of oak, and its own Star Window in `woods-other_mods_windows.png`, with the same glass as all. With `planks` they all make those of oak. The test lists the woods of Biomes O' Plenty itself, so a new version of that may need new names.

`waystones.villages`, `waystones.kharidian_villages`, `waystones.fremennik_villages` and `waystones.morytania_villages` count how many planned villages, and how many of vanilla's plains, desert, snow or taiga on the same ground, have a waystone with each
setting of that mod, and print the shares. They also note how many are abandoned: those have none and are left out of the shares. `waystones.village_stands`,
`waystones.kharidian_village_stands`, `waystones.fremennik_village_stands` and `waystones.morytania_village_stands` have the game build a village with the setting for all of them, and take `waystones-village.png`, `waystones-kharidian_village.png`, `waystones-fremennik_village.png`, `waystones-morytania_village.png` and one
of each from afar: the waystone should stand level and open to a lane, and that of the desert should be of sandstone.

The `waystones` suite checks that warps of the optional mod Waystones stay on their side of Gielinor's border, cost nothing when they are
blocked, and work as usual everywhere else. A normal run has no Waystones, so there each of its tests only checks that nothing needs that mod.
Run it with the real one, and link the release jars against it on production servers, after a change to `WaystonesRule`, `VillageWaystones`, a
`WaystonesHook` or the version of Waystones:

```sh
ORG_GRADLE_PROJECT_qaOtherWoods=waystones ./qa/run --quick --suite waystones
./gradlew -I qa/packaged/probe.gradle -PqaPackagedWaystones=true --continue :forge:1.20.1:qaPackaged \
    :neoforge:1.21.1:qaPackaged :neoforge:26.1.2:qaPackaged
```

`QaWaystones` reaches that mod by the names of its classes and blocks, so a new version of it may need new names there.

To try an older version, which only has to keep the warps of Waystones itself on their side, name its file and those of its libraries by
Modrinth's ids, for one target at a time. The probe then lists the events that this version lacks as missing, which the hook copes with:

```sh
export ORG_GRADLE_PROJECT_qaWaystonesFiles=waystones:HH6C048t,balm:QXfHYVcw
ORG_GRADLE_PROJECT_qaOtherWoods=waystones ./qa/run --quick --target neoforge:1.21.1 --suite waystones
./gradlew -I qa/packaged/probe.gradle -PqaPackagedWaystones=true :neoforge:1.21.1:qaPackaged
```

The `look-…` pictures always show the same places in every region, and `look-bark.png` every log. Compare them with those of an
earlier run after any change to colors, plants, trees or the ground. `gielinor.wilderness_lava` checks that the lava of rivers and
cracks is enclosed, and still lies there after every block of it was told to flow, also where a river comes down from its volcano. Nobody is there: the server keeps
those chunks ticking, and the test fails if they do not tick.
`gielinor.cinder` checks where Forinthry Cinder lies and what it drops, `gielinor.wasteland` that the ground of the Wilderness is calm, has obstacles and never traps anyone, `gielinor.crater_shapes` that no crater is round and
one can walk out of each. `gielinor.crater_order` digs craters into even land that only the test has, one chunk after the other and the other way
round, and checks that both come out the same, that no old ground stands in a molten core and that its lava has no way out, also above caves,
and that every chunk that a crater or shell hole reaches into knows of it, and digs its part of the hole. `gielinor.mounds` checks that Fossil Island has mounds and that they stay small.
`gielinor.troll_rock` checks that Troll Country is made of ledges and walls, and that the walls show level bands of several rocks.
It also finishes chunks that have nothing finished around them and checks that the walls just beyond their edges have their bands already, as ore
would cut into them otherwise. Some of those walls have to be ones that are only steep below powder snow.
`gielinor.troll_bands` goes through all high walls on Troll Country's coasts and inland, and fails if a band of rock stops in the middle of one.
`gielinor.oases` checks that oases lie in the desert with nothing but desert around them, and that one has ponds that
hold their water, grass and palms.

`gielinor.lumbridge_everywhere` checks in many worlds that there is level ground for Lumbridge Castle by the Lum, always at the same place, with the
river at its side, no other land close by and no wall around it. `gielinor.lumbridge_ground` lets the terrain and the caves of several worlds generate there:
no hole in it or just beside it, and no rock above it. `gielinor.lumbridge_finished` looks at finished chunks: no tree, hole or water on it. It also
checks that other dimensions have no such place. In the pictures `look-lumbridge_….png` it should
look like a meadow by the river around the castle and not like a square plate.
`gielinor.lumbridge_places` checks that a world has one place for the castle, that `/locate` finds it, and for many worlds how the castle would stand there:
turned to the river, with water below its landing and before its quay. The river has to be to the east in every world.
`gielinor.lumbridge_castle` compares the castle of the test world with its template, block by block, and checks its foundations, details and
chests, that one can walk from the gate to the altar, the smithy, the wall walk and the landing, and that no monsters appear in it by night. In the pictures
`lumbridge_castle-….png` nothing should float, the quay and the posts of the landing should stand in the water, and the top point of the star should be clear of
the beam. Check the open arch in `entrance`, and that the steps in `stairs` leave the paved way into the alley open (`alley`, `alley_arch`). In `gable` and `windows` the glass
should fill each arch up to its top, without a gap or a block of glass among panes. `water_gate`, `water_gate_up`, `terrace_way`, `terrace` and `landing` show the way through the river tower.
A player-width walker goes from the court to the landing, the terrace and the wall and back without jumping.
`LumbridgePockets` looks for places in the castle, the bridge and the dock that one can walk, jump or fall into but not leave without building or breaking, and fails with where they are.
It also notes the few that take a jump of one block, such as a cauldron.
The castle, bridge and dock checks compare stair edges after Minecraft joins the blocks. Look for continuous trim in `tower_foot`.
`teleport.lumbridge_arrival` lets the Chronicle arrive in its court, also after that was dug up, flooded with lava, filled or closed off by a world border.
After a change to its blocks or its place, look at more than one world: change the seed in `QaSuite` for that, and put it back.
`gielinor.lumbridge_bridge_places` surveys the river of many worlds for the bridge or the dock: no pier in a box of the castle, no more than 8 chunks to reach, and
never a bridge where the river is too wide. It notes how many of each there are. `gielinor.lumbridge_dock` and `gielinor.lumbridge_bridge`
(two other worlds, one with a wide river, which `QaSuite` opens directly via `QaTests.worldOf`) look at finished chunks: everything
is held by something and goes down to the bed of the river, a boat fits below, one can walk to all of it without a jump, there are three rods in
the barrel, no item frames and no monsters. `gielinor.lumbridge_bridge_stays` opens such a world again: the boats are there once and can be taken. In the pictures `lumbridge_bridge…`,
`lumbridge_dock-…`, `look-lumbridge_bridge_…` and `look-lumbridge_dock_west_…`, look from the side and from the water: nothing should hang in the air, the piers and posts should reach
the bed, and the path should lie on the ground on both banks. A patch of sand on the bank may be there in one run and not in another.
The headless servers have structures as well, but none in their Overworld.

`gielinor.screen` checks that evergreens close off the border of Tirannwn at eye level, and that there is room to walk below a
roof of leaves inside.

`gielinor.dry_sea` looks for dry ground in the biomes of seas and rivers, in worlds of several seeds, and `gielinor.islands` checks that
Fossil Islands are joined to no other land and have three large parts, which mix where they meet. `gielinor.fossil_parts` checks what grows in
each of these and that the tar swamp is wet, and `gielinor.tar_stays` that its water is enclosed.
`gielinor.steady_seeds` checks that no feature has moved in the order that its seed depends on. If it fails after a new feature, the other
lands of every world have changed: give the feature a place where it moves no other, and only then add it to the list in the test.
`gielinor.lakes_hold` has the game make lakes of water and lava under sand, red sand and gravel: whatever is then over a hollow or right over a lake has to have turned to stone.
`gielinor.village_plan_retries` joins a few villages by hand and does not take a house that the mod's plan has allowed, as the game does where a waystone stands. Another house has to
find the same room there as if the first had never been asked for, and an empty plot has to be free again later.
`gielinor.village_steps` lays a lane over land of every small shape, without a world, and asks the game itself whether it would keep each stair: on a wide lane all of them, and on a narrow one all
that can be kept at all. So it does on a lane where eight corners in a row depend on each other. It also checks that two chunks agree about the steps between them, also along a row of
corners that is longer than either of them can see.
`gielinor.misthalin_village_plans` plans the villages of many worlds without making a chunk: they are off Lumbridge, have six houses or more, none of which touches another building, no lane lies in another one or close beside it, each leads to a house, and about every other one has a church, but none has two. It
notes how many there are, how many worlds have one close to the middle, how large they are, and how large vanilla's would be on the same ground. `gielinor.misthalin_village_lanes` has three
villages built, and checks that one can walk every step of their lanes both ways, and out of the houses onto them.
It also checks that the steps are joined, also where a gap in the track is filled: no notch between two stairs, corners that the game keeps, and no hole between raised columns. `gielinor.misthalin_villages` looks at one with a church in a world
of its own (`GielinorVillageServer.WORLD`): `/locate` finds it, no house hangs in the air, there are villagers and a golem, all chests hold undamaged loot, one gets out of every
place in the church, and the altar's two candles are out and count once they are lit. In the pictures `village-….png` houses should stand on their ground
without a gap, lanes should lead to their doors, each lamp should have its lantern, and the church should be open up to the altar. For other ground, change that seed.
`gielinor.misthalin_church_monk` lets everybody in a village look for work at once, and checks that the church's altar gets its Monk, who can walk out of the door. About one
church in ten misses its Monk by chance, so up to three villages are tried. The notes say `NO MONK` for each that missed: if that becomes common, something is wrong.
`gielinor.monster_rooms` searches one land of each region for monster rooms, and checks that their spawners have the region's mobs and would work, and that
the chests have their own loot and nothing damaged.
`gielinor.emeralds` digs through whole chunks and checks that emeralds lie in the mountain lands only, and more of them higher up.
`gielinor.height` checks the bounds of the dimension and its clouds, `gielinor.peaks` that the mountains of several seeds are high and fit
below the top, and `gielinor.summit` one real peak, and that the lowlands kept the heights they had before the mountains grew.
`gielinor.fremennik_peaks` checks in a dozen worlds that the Fremennik have high mountains and that a pass leads through them, and
`gielinor.arctic_wind` that the game finds the sounds and the snow of their storm. `gielinor.mire_air` does the same for Morytania's
mist and bubbles.
`gielinor.every_shore` walks from every land over every kind of water and checks that its air stays near the land and fades slowly farther out, and
`gielinor.river_air` that the camera and the sounds have the air of the land on two real rivers, with a short view. In its pictures
`look-river_…`, the sky and the fog should be grey and dark brown, with nothing of the blue that the open sea has.
`gielinor.distant_fog` looks into a dark land from outside and stands in it, each time with and without the fog that shows from afar, and
then again as with a shader pack, under which that fog is also drawn inside the land (`look-distant_fog_shader….png`). It also checks that nothing beyond the end of the land's fog shows through
it then. In `look-distant_fog.png` the land ahead should lie in its own fog, with a soft top and no hard edges.
In `look-distant_fog_off.png` it is clear, and the two pictures from inside should look the same. No shader mod is in the tests: after a change to
`ShaderPacks`, try a real pack with Iris or Oculus.
`gielinor.distant_fog_caves` digs a tunnel and a ravine below that land and checks that neither has any of its fog, that the fog outside still
shows from the mouth of the tunnel (`distant_fog_mouth.png`), that nothing jumps on the way out, and that the cave is known right after a jump
into it and while the ground of other places is not (`distant_fog_unknown.png`).
`gielinor.distant_fog_cost` checks that the fog is not drawn where it would not show, such as inside the swamp and on a river in it, and what its map
keeps of the land around the camera when the view becomes shorter or the ground becomes known late.
The game works that fog out for every second pixel along both sides of the screen. `gielinor.distant_fog_half` checks that it looks like the
fog of a shader that does so for every pixel, which only this test has, also after the window has changed its size and the game has loaded
its resources again. On 1.20.1 and 1.21.1 it also adds a resource pack with a broken shader, then with each of the two shaders of an older version of the mod in turn: the game has
to go on without the fog and have it again after the pack is gone, which is also the time that its resources are loaded again. The pictures `distant_fog_half….png` have both.
`gielinor.chaos_temple` finds the temples around the origin and compares three of them with their template, block by block. It also checks how many of the places that chance picks
in the Wilderness get one, that `/locate` finds them, that chains, banners and the chest's loot table are what they should be, that a data pack cannot give guards a boundless area, that the ground
fits, that one can walk to the altar and the chest, and that the chest has loot. In its pictures nothing should float, and the altar should stand in the
middle of its steps between the candles. `gielinor.chaos_temple_guards` counts its wither skeletons: they come when a player is near, come back after they have been
killed, and stay away in Peaceful and while the game rule forbids mobs. It notes how long that took. `gielinor.chaos_temple_guards_return` opens the world again on
Normal, with a short view and from the south, while some guards are in chunks to the north that are not loaded from there, and then goes in. In the end the
same twelve have to be there, and no new one at any time.
The test world has structures for this, but its Overworld has none.
All three run after the landscapes, as the search for temples leaves the client of 1.20.1 too little memory to draw these in time.
The `gielinor.sapling…` tests grow every kind of Gielinor's saplings, also where there is no room, and count how often they grow and drop.
In `look-planted-trees` the five trees should look like those of the worldgen, and in the pictures of saplings each should differ from its neighbours.
`gielinor.seeds_near` checks that the steps of Troll Country end at its borders, in all of its worlds.
`gielinor.fire` also checks that magic leaves and charred logs give no light. In `look-charred.png`, about two in five charred logs should smoulder, whichever way they lie, and the one in the hotbar should be cold.
`look-charred_later.png` has the same embers at another point of their slow pulse.
`gielinor.groves` lets the trees and rocks of each region grow on a field, chunk after chunk in three different orders, and
checks that the result is the same each time, that every plant can stay, that leaves live and that nothing gives light.
It also checks that Karamja's jungle has bamboo, vines, ferns and broad leaves and that one can walk through it from side to side, and that the dead
trees of the Haunted Woods do not grow into thick pillars.
`gielinor.trees_stand`, `gielinor.leaves` and `gielinor.woods` check that no tree or vine floats or grows into water or a cave, that its
leaves live as long as it stands, and that all of them fall once it is felled, vines included. They also check that trees are made of
ordinary logs and not of those with bark on their ends.
`gielinor.lonely_trees` grows a field where two magic trees would stand together, and `gielinor.bounded_groves` feeds the game
groves with too many kinds of tree. `gielinor.compost` and `gielinor.fire` go through every log and leaf.

`gielinor.kharidian_village_plans`, `kharidian_village_lanes`, `kharidian_sanctuary_monk` and `kharidian_villages` check the same of the villages of the Kharidian Desert, with the tag `kharidian-village`.
`VillageKind` says what differs. Those villages also have a camel, and all their villagers wear what those of a desert do. Four are walked instead of three, as dunes and cliffs are what
goes wrong there: no step may be too high, and no house may be shut in by a raised lane. In the pictures `kharidian_village-….png` awnings should have their banners, lanes should go up in steps
of mud bricks, and no lane should climb a cliff.
`gielinor.kharidian_abandoned_village` looks at one of the few villages with zombies in a world that has one close by (`GielinorVillageServer.LOST_WORLD`): no villager, golem, door or
light, zombies in the clothes of the desert that do not vanish, one of them the Monk, and cobwebs in every house. If a change of the pools moves that village away, take another seed. `gielinor.kharidian_village_plans`
notes those that have one, but only eight in 300 have one with a sanctuary this close, so raise its `SEEDS` for a while. In `kharidian_village-abandoned_….png` the lamps are posts without lanterns. Zombies burn by day, so hardly any are in the pictures.

`gielinor.fremennik_village_plans`, `fremennik_village_lanes`, `fremennik_shrine_monk`, `fremennik_villages` and `fremennik_abandoned_village` check the same of the villages of the Fremennik, with the tag
`fremennik-village`, and the abandoned one is in `GielinorVillageServer.LOST_NORTHERN_WORLD`. The cameras for `fremennik_village-….png` are closer, as one does not see far in that snow. The roofs of boards should be
free of snow but for their horns, the seer's house and the small hut should have round, pointed ones, fish should hang from the racks, and no sky should show inside where a roof meets a wall.
Smoke should rise from the smithy, the smokehouse, the hearth house and the seer's house, each out of the open mouth of a stone chimney that stands clear of its roof, with the fire in a fireplace below.

`gielinor.morytania_village_plans`, `morytania_village_lanes`, `morytania_chapel_monk` and `morytania_villages` check the same of the villages of Morytania, with the tag `morytania-village`. Those have no iron
golem, all of their people but the Monk carry a tag, and no monsters appear below the houses. `gielinor.morytania_village_paths` looks after their path of concrete powder in 16 villages of one world, or 8 in a quick run on
the older versions: each block needs firm ground below and no water beside it, and has to stay after everything next to it has changed. It fails rarely if something is wrong, as caves and springs
have to meet a lane for that. It also checks that no spring of water is at a village.
`gielinor.morytania_village_crossings` lays a lane of theirs down a slope and over water where two chunks meet, in either order of the chunks: boards have to lie over the water, and both have to
come out the same. After a change to how lanes are laid, try other worlds as well (`level-seed` in `qa/runner/server.py`). The cameras for `morytania_village-….png` are
the closest of all, and the pictures are taken at the brightest setting of the game, as the forest is dark by day. Houses should stand on stilts below closed roofs of dark tiles, and the path should be grey with
ragged edges of mud.

> **Warning:** `gielinor.chaos_temple_guards_return` is of doubtful worth. Now and then guards that should be out of reach are loaded, and it fails
> in its setup (for example "10 guards are loaded from the south", where at most 8 are expected). Run it again on its own before treating a failure
> as a fault in the game, and do not take a pass as strong evidence.

If a chunk cannot be generated, the game hangs or crashes and the test runs
into its time limit. The cause is in `client.log`, at "Exception generating new
chunk".

Some of the server's work only ends once time passes, such as unloading chunks on 1.21.1, while in lockstep everyone
waits for the server. So a server that does nothing but read the clock is told that its tick has taken as long as it may,
and while a test waits for a task that the server does not begin, time moves on after a second. `smoke.lockstep` checks
the second. If the clock still goes on without the server or the test thread, `client.log` shows where the server was.

A picture of Gielinor is only taken once the game has drawn everything it can find from there. The trees in it can differ
a little from run to run, as they depend on the order in which the chunks were generated.

## Multiplayer

```sh
python3 -B qa/multiplayer.py --only join,swings,pvp
python3 -B qa/multiplayer.py --target forge:1.20.1 --only join,prayer,home_teleport
```

This starts a development dedicated server and two real clients, Alice and
Bob, and has them play the parts named by `--only` (all by default; see
`--help`). The `latency` part repeats the core checks through a local
proxy that adds 180 ms per round trip. `--skip-build` reuses the launch
specs of an earlier run.

The server accepts any player name, so it only listens on 127.0.0.1. Each
run accepts the Minecraft EULA (`eula=true`) in its own throwaway folder.
Allow 8 GiB of free RAM. The server has 2 GiB of heap and the G1 collector, as a small real server would. With 1 GiB and the
serial collector it used to stand still for half a second at a time, mostly to collect what the development tools keep in memory.
The two clients use G1 here for the same reason, unlike those of `./qa/run`.

Results go to `build/qa/multiplayer/<time>/results.json`. Every process
has a folder there with its `console.log`, its `screenshots` and
`events.jsonl`, the state it had in every tick in which that changed.
Each time a client gets a new player (joining, respawning, changing
dimension), it also logs a `newPlayer` event with the Prayer data it shows
before anything else from the server can arrive, so a gap there is caught
even if no tick falls into it.
In `home_teleport`, a cast that somebody watches is compared with the server, which ends it, and an arrival with the arriving
player's own game: after a lag spike the server's count of an arrival runs ahead of what every player sees, and nothing depends on it.
The `clock` in every `state` answer says when it was so. Compare two answers by it, so that a slow one does not matter.
How far a cast or an arrival should be is asked before and after the viewer, as a server that is stuck does not count 20 ticks a second.
`QaPuppet` in the QA source set answers the runner's requests in each
process; add new ones there and new parts in `qa/multiplayer.py`.

## Chunk generation

`python3 -B qa/chunkgen.py` measures how fast Gielinor generates and checks that a change to the generator leaves every block where it
was. See [chunkgen/README.md](chunkgen/README.md).

## Testing the runner

`python3 -B qa/tests/test_runner.py -v` runs the runner's self-tests with
simulated builds and clients, `python3 -B qa/tests/test_changed.py -v` checks
`--changed` selection, and `python3 -B qa/tests/test_chunkgen.py` runs those
of the chunk generation tools. To check failure reporting in Minecraft,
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
   position in [tests.json](tests.json), with `tags` for filtering (and
   `side` set to `"server"` or `"server_without_pictures"` when the test needs
   no client or player — also register those in `QaServerTests`). The prefix
   before the dot names the suite. List every screenshot by a unique filename
   and take it with `q.screenshot`. Put those that no check needs under
   `pictures`: they are skipped without `--pictures` or a matching
   `--pictures-for`. If getting there takes time, ask `q.pictures()` first.
   Keep assertions out of a test that is `only_with_pictures`.

The harness is never part of a release jar. `gradle/qa.gradle` builds it
into separate jars that only the QA launch specs load.
