# With C2ME (2026-12-27)

[C2ME](https://modrinth.com/mod/c2me-neoforge) spreads chunk generation over more threads and compiles the terrain's functions. It was
only measured, with `--mods`; it is no part of Wildycraft. Both NeoForge builds are alphas from its Modrinth page: 0.4.0-alpha.0.103 for
26.1.2 and 0.4.0-alpha.0.124 for 1.21.1. There is no official build for Forge 1.20.1, so that version was not measured.

Until `AtlasInquiry` came in, no chunk of Gielinor generated with C2ME's default settings, on either version: the biomes looked for their
map in the terrain's functions, and C2ME had replaced those with its own. Everything below is with its default settings.

Finished chunks per second, median of three runs (lowest to highest), all on the same day:

| | 26.1.2 without | 26.1.2 with C2ME | 1.21.1 without | 1.21.1 with C2ME |
|---|---|---|---|---|
| Gielinor, all lands | 99.2 (97.5 to 99.4) | 379.7 (373.3 to 383.5) | 98.1 (97.7 to 98.5) | 352.1 (345.6 to 360.3) |
| Gielinor, 20 x 20 chunks | 184.8 (184.2 to 185.1) | 767.8 (723.3 to 829.9) | 183.4 (180.1 to 185.6) | 801.6 (776.7 to 826.4) |
| Overworld | 44.6 (44.3 to 44.6) | 178.2 (176.6 to 184.6) | 40.7 (40.4 to 41.0) | 133.8 (133.4 to 141.6) |
| Overworld, 20 x 20 chunks | 95.9 (95.8 to 96.3) | 492.0 (483.7 to 499.4) | 84.8 (84.5 to 86.2) | 374.9 (374.2 to 382.0) |

1.21.1 ran on an installed production server with the release jar, with and without C2ME: C2ME's mixins do not find their targets in the
development server.

Is it the same world (`identity`, three seeds)?

- 26.1.2: identical in all three.
- 1.21.1: **not identical**. 638, 657 and 583 blocks differ, about 0.001%. All but nine are mushrooms that only C2ME has, mostly
  in and around Morytania and Tirannwn. The nine are moss carpets, a vine, short grass, and three blocks of stone, diorite and andesite.
- The compiled functions are not the reason: with `useDensityFunctionCompiler = false` 1.21.1 has the same blocks in all three seeds. The
  production server without C2ME is identical to the baseline (seed 42).
- Why C2ME adds mushrooms on 1.21.1 was not found out. They need shade, so it may be about the light that they see while features
  generate.

There were no errors in the logs, except notes that C2ME's mixins name client classes that a server does not have.
