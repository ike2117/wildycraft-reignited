# With C2ME (2026-12-26)

[C2ME](https://modrinth.com/mod/c2me-neoforge) spreads chunk generation over more threads. It was only measured, with `--mods`; it is
no part of Wildycraft. Both NeoForge builds are alphas from its Modrinth page: 0.4.0-alpha.0.103 for 26.1.2 and 0.4.0-alpha.0.124 for 1.21.1.
There is no official build for Forge 1.20.1, so that version was not measured.

**With C2ME's default settings no chunk of Gielinor generates**, on either version, and it was the same before any optimisation (checked
on 26.1.2 with 464c40e6). C2ME's density function compiler replaces the terrain functions, and `GielinorAtlas.of` then stops with
"Gielinor's biomes need the climate of Gielinor's own terrain". Everything below ran with this in `config/c2me.toml`:

```toml
version = 3
[vanillaWorldGenOptimizations]
	useDensityFunctionCompiler = false
```

Finished chunks per second, median of three runs (lowest to highest):

| | 26.1.2 without | 26.1.2 with C2ME | 1.21.1 without | 1.21.1 with C2ME |
|---|---|---|---|---|
| Gielinor, all lands | 97.2 (92.7 to 98.5) | 268.9 (266.4 to 344.9) | 82.0 (82.0 to 92.2) | 291.0 (266.6 to 323.6) |
| Gielinor, 20 x 20 chunks | 182.5 (177.8 to 182.6) | 572.2 (379.9 to 596.1) | 150.6 (139.9 to 184.4) | 573.9 (569.0 to 609.8) |
| Overworld | 42.8 (42.3 to 43.2) | 101.2 (98.7 to 139.1) | 32.2 (30.9 to 37.1) | 98.7 (89.3 to 114.0) |
| Overworld, 20 x 20 chunks | 91.8 (84.6 to 92.8) | 287.6 (273.0 to 364.0) | 81.1 (61.5 to 81.8) | 267.2 (237.1 to 275.1) |

- 1.21.1 ran on an installed production server with the release jar, both with and without C2ME: C2ME's mixins do not find their targets in
  the development server. Do not compare its columns with after.md. Without C2ME, that server was slower than the development server.
- `identity`, 26.1.2: identical in all three seeds.
- `identity`, 1.21.1: **not identical** in any of the three seeds. In seed 42, the one compared block by block, 638 blocks differ, and
  every one is a brown mushroom that only C2ME has, mostly in and around Morytania and Tirannwn. Two runs with C2ME gave the same
  blocks, and the production server without it is identical to the baseline (seed 42). The likely reason, not checked further, is that mushrooms ask for the light at their
  place while features generate, and C2ME answers differently there.
- No errors in the logs, except notes that C2ME's mixins name client classes that a server does not have.
