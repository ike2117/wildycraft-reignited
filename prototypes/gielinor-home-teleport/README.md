# Chalk home teleport prototypes

The owner's chosen way into Gielinor grew out of clip 3A in [the entrance prototypes](../gielinor-entrances/README.md):
draw a chalk circle, sit, open a book, and travel. This is the throwaway mock-up, not the feature. Nothing
here is compiled or shipped. Minecraft 26.1.2 (NeoForge) only.

## Clips

| File in `clips/` | What it is |
| --- | --- |
| `circle-A-book-CHOSEN.mp4` | **Chosen (2026-12-27).** Light from the open book reveals the inner circle |
| `circle-0-draws-itself.mp4` | The inner circle draws itself |
| `circle-B-landing.mp4` | It flashes out as the reader drops into their seat |
| `circle-C-drawn-by-hand.mp4` | The character draws it before sitting |
| `first-ending-1-homecoming.mp4` | First version, ending sound 1 |
| `first-ending-2-page-on-the-wind.mp4` | First version, ending sound 2 |
| `first-ending-3-falling-stars.mp4` | First version, ending sound 3 |

The four `circle-` clips use the chosen sound (ending 1 with the wind burst of ending 2) and keep the book
open until after landing. The first versions close it too early.

## Running them again

On a branch made from commit `5b1608c3`, from the repository root, with this folder copied over first:

```sh
cp -r prototypes/gielinor-home-teleport/code/. .
git apply prototypes/gielinor-home-teleport/wiring.patch
python3 tools/portal-prototypes/home_endings.py
python3 tools/portal-prototypes/record.py 4A0 4AA 4AB 4AC   # needs JAVA_HOME, and FFMPEG if not on PATH
```

The code is the latest version, which records the four `circle-` clips. It also holds the earlier entrance
prototypes. The first version's code is not kept, apart from the sounds in `home_endings.py`.
