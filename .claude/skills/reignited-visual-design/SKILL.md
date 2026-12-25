---
name: reignited-visual-design
description: Use before making, changing or reviewing anything visual in Wildycraft Reignited - item and block icons, textures, worn armor, 3D models, held poses, animations, hit effects, GUI art, or the screenshots, GIFs and option sheets that present them. Covers the owner's taste, consistency checks and how to show proposals. Skip for item stats, damage, balance, drops, recipes and other gameplay or config work with no visual change.
---

# Reignited visual design

The look is **Minecraft first, Old School RuneScape (OSRS) second**: an item should pass for part of vanilla Minecraft, and an OSRS player should still recognize it. The owner's test for an icon is that it belongs in Minecraft, not Terraria.

What the owner asks for in the current request wins over this skill. The named items below are examples of a rule, not a style to copy onto other items.

## Before drawing

1. **Collect real OSRS references** for everything in scope, from the [OSRS Wiki](https://oldschool.runescape.wiki/). Work from them, not from memory: the first Abyssal Tentacle was purple, and the real one is olive-brown with pale spikes.
2. **Keep references outside the repo**, in a temporary folder. Never commit, trace or convert Jagex's images or meshes.
3. **Open the vanilla counterpart**, if there is one, from the Minecraft client jar (Loom caches it at `~/.gradle/caches/fabric-loom/<mc>/minecraft-client.jar`), and our current version of the item.
4. **For a large batch, finish a small, varied sample first** (say an icon, a weapon and an armor set) and get the style approved before doing the rest.

Give substantial art work to Claude Opus: the owner moved it there after other models missed. Small pixel fixes, references, previews and rendering code reviews don't need it.

## Icons and blocks

- **Start from the vanilla texture when a close counterpart exists** (ore, raw ore, ingot, metal block, tool, armor piece). Actually recolor and edit its pixels. Art drawn from scratch "in Minecraft style" was rejected because it didn't look like a retexture.
- **Put the OSRS identity on top**: its metal color, silhouette and one or two defining accents. When several OSRS forms would do, pick the most iconic one, such as a scimitar over a longsword.
- **Draw an original only when vanilla has no good base** or the owner picks one, as with the whips and the Prayer Book. Keep vanilla's pixel size, outline and shading so it sits well in the same hotbar.
- **Use 16×16.** A mega rare may earn 32×32 for extra texture, as the Scythe of Vitur does. Compare both sizes held and swung in game before choosing. A finer icon on an ordinary item looks foreign beside the others.
- **Judge it at slot size.** It must read there and be distinct from its neighbors (hatchet against shovel, one potion against another).
- **Follow the object's angle.** An upright emblem on a tilted book looks pasted on. Tilt the emblem with the surface or pose the whole object upright.
- **Balance made things, vary natural ones.** Matching arms on a star should be equal. A bone pile should look tumbled, not arranged.
- **Keep inventory, dropped and framed displays flat, even with the 3D pack on** (and shelves on 26.1.2). A long, thin 3D model can't be read at icon size.

## Worn armor and 3D models

Worn armor and models are where creativity is welcome, within OSRS proportions.

| Gear | Default look | With the 3D pack |
| --- | --- | --- |
| Standard sets (Mithril to Dragon) | Flat texture | Same |
| Better gear | Flat, or a few modest raised parts where they help | Same, or a more elaborate model |

- **Raise a few modest parts where they help a better piece's silhouette**, such as wings that can't be seen from the front when painted on, or the plates on Torva and Avernic. Other better pieces can stay flat, as Bandos does. When unsure, show both.
- **Keep babies and small armor stands flat.** Skip the raised parts on them.
- **Keep horns, spikes, blades and wings true to the reference's proportions**, not exaggerated. Tall horns on Torva were rejected, and so was removing its spikes entirely. Modest ones, as in OSRS, were right.
- **"More elaborate" means more layers, depth and detail**, not longer spikes.
- **Avoid a sci-fi look.** A Dragon set with a blacked-out visor and hard, dark bands read as Star Wars. Softer dark shades of the metal and an open visor fixed it. Dark colors and closed helms are fine when the reference has them.
- **Check the shape from the front, side and back.** Watch for stacked boxes or bands that only show from the side.
- **The default must look finished without the pack.** The pack is an optional upgrade, and all optional 3D models go in the one pack, **Wildycraft: 3D Models**.

"2D" is ambiguous here. The owner has used "2D Torva" for the default worn armor, which has raised plates, not for its icon. If the target isn't clear, ask.

## Animation and effects

- **Give the motion weight**: a natural rest, a wind-up, the strike, then a visible recovery. A whip lifts up and back and flicks forward. It doesn't shove toward the screen.
- **Rest naturally and out of the way.** Don't fill the view or vanish behind the hotbar, and suit the weapon: a whip hangs low and straight down, an upright scythe sits higher so its blade shows.
- **Keep parts joined in every frame**, including whip links and the hands on a shaft.
- **Make first and third person tell the same story.** If a scythe cuts level in third person, it shouldn't wipe across the screen in first.
- **Judge it at real speed.** A return that looks fine slowed down can look instant in play. Try retiming the visible motion inside the existing swing first, and leave attack speed and hit timing alone.
- **Hit effects must be readable during the swing** and stay brief. If they carry a count, let the player count them. When the owner is happy with an effect, leave it alone.
- **Try the awkward cases**: attacking again mid-swing, left-handed players, an item in the off hand, idle sway.

## Consistency checks

- [ ] Icon, worn armor and 3D model share colors, emblem, trim and wings. When one changes, check the others.
- [ ] The baby texture matches the adult one, simplified where there are too few pixels.
- [ ] Babies and small armor stands have no raised parts or detached held models.
- [ ] Left and right mirror each other where they should, including accent colors.
- [ ] Held blades point the right way in both hands and aren't much darker than their icon.
- [ ] The enchantment glint covers raised parts and 3D models.
- [ ] No stray pixels or broken outlines.
- [ ] Nothing outside the request changed. A cleanup pass once removed gold trim and details the owner liked, so compare every touched file with the old one and keep its defining details.

## Showing it to the owner

- **Propose before replacing a look.** Show the current version, a few options with stable labels (A, B, C), and your pick with a short reason. Apply directly when the owner has named the exact change or asked for it to go in.
- **Let them mix**: a choice per item or piece, not all or nothing.
- **Use the real game** for anything worn, held, moving or on the HUD. A texture file alone isn't enough.
- **Say what is in the game now and what is only a proposal.** Avoid "unchanged", which can sound like an approved fix was dropped.

| Change | Show |
| --- | --- |
| Icon | Enlarged and at slot size, beside vanilla and the old one. In hand too for weapons and tools, or when size or orientation changes |
| Worn armor | Front, side and back, beside its icons, with the pack off and on if they differ. Baby and small stand if affected |
| Set or whole tier | The full outfit with its weapon, and a lineup with the neighboring tiers |
| Animation or effect | First and third person at true speed, plus slow motion for detail. Include a clip of the new version alone, not only side by side |

### Reading the reply

- **Likes it, with flaws:** refine that design and fix only those flaws. Swapping in new concepts was turned down for the scimitars, whip and Dragon armor. Offer new concepts only when asked or when nothing is settled yet.
- **"No" to some pieces of a redo:** apply the approved pieces and make a new proposal for the rejected ones. It doesn't mean keep the old art.
- **"Revert" or "leave the before":** restore exactly that version and stop redesigning it.
- **Several items in one message:** match each answer to its item, and ask only about the ones that are unclear.

## Where things live

Paths are relative to `common/`. `assets` means `src/main/resources/assets/wildycraft`.

| What | Where |
| --- | --- |
| Icons, blocks | `assets/textures/item/`, `assets/textures/block/` |
| GUI and prayer sprites | `assets/textures/gui/sprites/prayer/` |
| Adult worn armor | `assets/textures/models/armor/<set>_layer_1.png` and `_layer_2.png` (leggings). The build moves them to the 26.1 layout, so don't add copies |
| Baby worn armor (26.1.2 only) | `versions/26.1.2/resources/assets/wildycraft/textures/entity/equipment/humanoid_baby/`. A new set also needs `versions/26.1.2/resources/assets/wildycraft/equipment/<set>.json` |
| Raised parts, effects, overheads | `assets/textures/entity/`, drawn by code in `src/main/java/io/github/ike2117/wildycraft/client/equipment/` and `client/prayer/` beside it |
| 3D pack | `packs/resourcepacks/wildycraft_3d/`, plus version-specific models in `versions/<mc>/packs/resourcepacks/wildycraft_3d/` |

The 3D pack has its own copy of the Scythe icon, `packs/resourcepacks/wildycraft_3d/assets/wildycraft/textures/item/scythe_of_vitur_icon.png`. Update it together with `assets/textures/item/scythe_of_vitur.png`.

## Capturing and checking

- **Stills:** the QA suites already take many. `./qa/run --quick --test equipment.weapon_models` covers held weapons, Torva and babies, and `equipment.winged_armor` covers raised wings. `./qa/run --list-tests` shows the rest. Images land under `build/qa/runs/<id>/`. [qa/README.md](../../../qa/README.md) says what to look for in them.
- **GIFs:** there is no command for these. Temporarily call `QaContext.captureFrame` in an existing QA test (a new test must also be listed in `QaTests` and `qa/tests.json`), and revert it afterwards. Don't capture in a checkout another agent is editing, or run two `./qa/run` at once.
- **True-speed clips need several frames per game tick.** One frame per tick makes quick motion look like it snaps. `QaClock` draws 30 frames per second of game time against 20 ticks, so raise that rate temporarily (`FRAME_NANOS`) if you need more.
- **Keep the HUD at default GUI scale** when judging a rest pose, and make sure hiding it hasn't hidden the held item as well.
- **Passing tests don't mean it looks right.** Open the images, and compare all three Minecraft versions if models or rendering code changed.
- **Say when an art change also touches code.** Rendering code follows the rules in [AGENTS.md](../../../AGENTS.md) and needs a code review; a texture swap doesn't.

## Credits

When art is added, or switches between vanilla-derived and original, update **Licensing and attribution** in [README.md](../../../README.md) in the same change. Textures edited from Minecraft's are listed there as Mojang's and not covered by the GPL. Original art is credited by category.
