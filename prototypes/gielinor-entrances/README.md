# Gielinor entrance prototypes

Throwaway mock-ups of ways into Gielinor, kept for later ideas. Nothing here is compiled, tested or
shipped: it lies outside every Gradle source set. Minecraft 26.1.2 (NeoForge) only, single-player,
no way back, loading hidden and arrival spots picked by hand.

Clips, with sound, of all nine are in [`clips/`](clips/), and on a private page:
<https://claude.ai/artifact/2qcro3jKy8gWoDojp87seV>.

## Kept

All paths are under `code/common/src/main/java/io/github/ike2117/wildycraft/prototype/`. The second
letter of a clip is `look` in the code.

| Clip | File | What the owner said (2026-12-27) |
| --- | --- | --- |
| 1A: wake, runes and bell, rowed in daylight | `MistCrossing.java` (`look == 'A'`, `drawRing`) | Loves all of it |
| 1B: starry mirror at dusk | `MistCrossing.java` (`look == 'B'`, `drawMirror`) | Likes all but the drumbeat on each rune |
| 1C: lantern lane, first person | `MistCrossing.java` (`look == 'C'`, `drawLanterns`, `lane`) | Loves the first person |
| 2B: tabletop world that grows around you | `HomewardPath.java` (`look == 'B'`, `model`, `drawModel`) | Great |
| 3A: chalk circle and column of light | `RunicChalk.java` (`look == 'A'`, `drawColumn`) | Likes it: simple and quick |
| 3C: star map that floats everything up | `RunicChalk.java` (`look == 'C'`, `drawStars`) | Likes the visuals, not the note block sounds |

2A, 2C and 3B were not chosen. Their code is still here because it shares these files.

Shared: `Fx.java` (drawing), `Scene.java`, `ProtoClient.java` (timing, camera veil and travel),
`PortalPrototypes.java` (item, command and arrival). `qa/.../PortalClips.java` scripts the player and
camera for each clip. `code/tools/portal-prototypes/textures.py` drew the textures.

## Running them again

On a branch made from commit `5b1608c3`, from the repository root:

```sh
cp -r prototypes/gielinor-entrances/code/. .
git apply prototypes/gielinor-entrances/wiring.patch
python3 tools/portal-prototypes/record.py 1A 2B 3A   # needs JAVA_HOME, and FFMPEG if not on PATH
```

Copy the `prototypes` folder over first, as that commit does not have it. On a later commit
`wiring.patch` may need merging by hand.

The chosen direction is developed further in [gielinor-home-teleport](../gielinor-home-teleport/README.md).
