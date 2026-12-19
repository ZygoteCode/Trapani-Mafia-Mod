#!/usr/bin/env python3
"""
Writes the biomes of the city (TF-18, TF-22): they all have the same air, no animals and no plants of their own, and
differ in the colour of their water; the one of Monte Erice is warm enough for the rain not to fall as snow at 750 m.

    python tools/gen_biomi.py

The first one, trapani.json, is written by hand: the others are copies of it with what BIOMES says. Which biome a place
has is in BiomeZones; the colours come from docs/studi/TRAPANI_FEDELTA_VISIVA.md, section 5 (materials 24 to 27).
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "features", "world", "main", "resources", "data", "trapani_mafia", "worldgen", "biome")
FOG = "minecraft:visual/water_fog_color"

# name: (colour of the water, colour under the water)
WATER = {
    "mare_basso": ("#3FBFC6", "#1C6A78"),      # over the sand, down to five metres
    "mare": ("#2C86B0", "#0F3F5C"),            # from there to thirteen
    "mare_aperto": ("#1C5C9C", "#0A2440"),     # the deep blue offshore
    "porto": ("#2E6C73", "#12333A"),           # the green of the harbour
    "salina_fredda": ("#4D8FB5", "#2C5568"),   # the great basins of sea water
    "salina_rosa": ("#D8879C", "#8E4A5E"),     # the alga of the ruffiane and of the caure
    "salina_bianca": ("#CFE6E4", "#A9C4C4"),   # the brine over the salt
}


def main():
    with open(os.path.join(OUT, "trapani.json"), encoding="utf-8") as f:
        base = json.load(f)

    def write(name, change):
        biome = json.loads(json.dumps(base))
        change(biome)
        with open(os.path.join(OUT, name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(biome, f, indent=2)
            f.write("\n")

    for name, (water, fog) in WATER.items():
        def change(biome, water=water, fog=fog):
            biome["effects"]["water_color"] = water.lower()
            biome["attributes"][FOG] = fog.lower()
        write(name, change)

    def mountain(biome):
        # the game takes away 0.00125 for every block over the sea: at 814 the base biome would be cold enough for snow
        biome["temperature"] = 1.6
        biome["effects"]["grass_color"] = "#8D9C56"
        biome["effects"]["foliage_color"] = "#6C8C48"
    write("erice", mountain)
    print("biomes:", ", ".join(sorted(f[:-5] for f in os.listdir(OUT))))


if __name__ == "__main__":
    main()
