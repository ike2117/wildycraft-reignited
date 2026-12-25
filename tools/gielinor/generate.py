#!/usr/bin/env python3
"""Writes Gielinor's data files for every Minecraft version. See README.md in this folder.

    python3 tools/gielinor/generate.py                 write the files
    python3 tools/gielinor/generate.py --check         fail if a file is not what this script writes
    python3 tools/gielinor/generate.py --splines JAR   also take the terrain splines from a vanilla client jar
"""
import argparse
import json
import sys
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import biomes  # noqa: E402
import features  # noqa: E402
import surface  # noqa: E402
import terrain  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
SHARED = "common/src/main/resources"
VERSIONED = "common/versions/%s/resources"
VERSIONS = ("1.20.1", "1.21.1", "26.1.2")


def build():
    """Returns {path from the repository root: JSON value}."""
    files = {}

    def shared(path, value):
        files["%s/data/%s.json" % (SHARED, path)] = value

    def versioned(version, path, value):
        files["%s/data/%s.json" % (VERSIONED % version, path)] = value

    shared("wildycraft/dimension/gielinor", terrain.dimension(list(biomes.BIOMES)))
    for name, value in terrain.density_functions().items():
        shared("wildycraft/worldgen/density_function/gielinor/" + name, value)
    for name, value in terrain.noises().items():
        shared("wildycraft/worldgen/noise/" + name, value)
    for name, value in terrain.carvers().items():
        shared("wildycraft/worldgen/configured_carver/" + name, value)
    for name, value in features.configured().items():
        shared("wildycraft/worldgen/configured_feature/" + name, value)
    for name, value in features.placed().items():
        shared("wildycraft/worldgen/placed_feature/" + name, value)
    for name, values in biomes.tags().items():
        namespace, path = name.split(":")
        shared("%s/tags/worldgen/biome/%s" % (namespace, path), {"values": values})

    rules = surface.rules()
    for version in VERSIONS:
        modern = version == "26.1.2"
        versioned(version, "wildycraft/dimension_type/gielinor", terrain.dimension_type(version))
        versioned(version, "wildycraft/worldgen/noise_settings/gielinor", terrain.noise_settings(modern, rules))
        for name, value in features.trees(modern).items():
            versioned(version, "wildycraft/worldgen/configured_feature/" + name, value)
        for name in biomes.BIOMES:
            versioned(version, "wildycraft/worldgen/biome/" + name, biomes.biome(name, modern))
    return files


def take_splines(jar):
    """The three terrain splines are vanilla's, reading Gielinor's noises instead of the overworld's."""
    with zipfile.ZipFile(jar) as archive:
        for name in terrain.SPLINES:
            text = archive.read("data/minecraft/worldgen/density_function/overworld/%s.json" % name).decode()
            for noise in ("continents", "erosion", "ridges", "ridges_folded"):
                text = text.replace('"minecraft:overworld/%s"' % noise, '"wildycraft:gielinor/%s"' % noise)
            write(ROOT / SHARED / "data/wildycraft/worldgen/density_function/gielinor/splines" / (name + ".json"),
                  json.loads(text))


def render(value):
    return json.dumps(value, indent=2, ensure_ascii=False) + "\n"


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(render(value), encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="only compare the files")
    parser.add_argument("--splines", metavar="JAR", help="vanilla client jar to take the terrain splines from")
    args = parser.parse_args()
    if args.splines:
        take_splines(args.splines)

    files = build()
    stale = []
    for path, value in files.items():
        target = ROOT / path
        if not target.is_file() or target.read_text(encoding="utf-8") != render(value):
            stale.append(path)
            if not args.check:
                write(target, value)
    if args.check and stale:
        print("Not what tools/gielinor/generate.py writes:\n  " + "\n  ".join(stale))
        return 1
    print("%d files, %d %s" % (len(files), len(stale), "stale" if args.check else "written"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
