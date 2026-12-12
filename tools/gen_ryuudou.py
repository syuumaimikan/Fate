"""Build an explorable Ryuudou Temple-inspired mountain approach.

Reference: Fate/side material, Mount Enzou / Ryuudou Temple; the temple hall
and incense burner associated with Yugyou-ji. The Minecraft plan is adapted
for traversal rather than presented as a measured replica.
"""

import json

from gen_locations import Location
from gen_snowfield import ROOT


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf8")


def build():
    m = Location("ryuudou_temple", 65, 89, 3, 410)
    m.base("stone", "grass_block")
    # The broad approach rises one block per two metres, with retaining walls.
    for z in range(25, 62):
        h = 4 + (61 - z) * 2 // 3
        for x in range(3, 62):
            if 23 <= x <= 41:
                material = "stone_bricks" if 27 <= x <= 37 else "andesite"
            else:
                material = "grass_block" if x < 21 or x > 43 else "stone_bricks"
            m.box(x, 4, z, x, h, z, material)
    top = 28
    m.box(3, 4, 3, 61, top, 11, "stone")
    m.box(3, top, 3, 61, top, 11, "stone_bricks")
    m.box(4, top, 12, 60, top, 24, "stone_bricks")
    m.box(4, 4, 12, 60, top - 1, 24, "stone")
    # Leave standing room above the stepped path; the roofed mountain gate
    # frames the approach without blocking it.
    for x in (24, 40):
        for z in (30, 35):
            m.box(x, 18, z, x + 1, 33, z + 1, "dark_oak_log")
    m.box(23, 33, 29, 42, 34, 37, "dark_oak_planks")
    for inset in range(4):
        m.box(22 + inset, 35 + inset, 28 + inset, 43 - inset, 35 + inset, 38 - inset, "deepslate_tiles")
    for z in range(40, 62, 8):
        for x in (21, 43):
            h = 4 + (61 - z) * 2 // 3
            m.box(x, h + 1, z, x, h + 2, z, "stone_brick_wall")
            m.block(x, h + 3, z, "lantern")
    # Main hall, raised veranda, open entrance and an altar under its roof.
    m.hall(13, 4, 51, 19, 9, "dark_oak_planks", "deepslate_tiles", y=top, gabled=True, storeys=False)
    m.box(12, top, 20, 52, top, 23, "spruce_planks")
    for x in (14, 20, 26, 38, 44, 50):
        m.box(x, top + 1, 20, x, top + 7, 20, "dark_oak_log")
    m.box(14, top + 8, 20, 50, top + 8, 21, "deepslate_tiles")
    m.box(28, top + 1, 19, 36, top + 4, 20, "air")
    m.box(28, top + 1, 7, 36, top + 1, 9, "dark_oak_planks")
    m.box(30, top + 2, 7, 34, top + 3, 7, "gold_block")
    m.block(32, top + 2, 9, "grailwar:leyline_anchor")
    # Incense burner in the forecourt and paths around it.
    m.box(29, top + 1, 23, 35, top + 1, 23, "stone_bricks")
    for x in (30, 34):
        m.box(x, top + 2, 23, x, top + 4, 23, "dark_oak_fence")
    m.box(29, top + 5, 22, 35, top + 5, 24, "deepslate_tiles")
    m.sign(25, 4, 66, "柳洞寺", "Ryuudou Temple")
    for x, z in ((8, 68), (16, 72), (49, 72), (57, 67), (8, 52), (56, 50)):
        m.tree(x, z)
    m.save()

    data = ROOT / "data/grailwar"
    name = "ryuudou_temple"
    write_json(data / f"worldgen/structure/{name}.json", {
        "type": "minecraft:jigsaw", "biomes": "#grailwar:has_structure/ryuudou_temple",
        "step": "surface_structures", "spawn_overrides": {}, "terrain_adaptation": "beard_thin",
        "start_pool": f"grailwar:{name}", "size": 1, "start_height": {"absolute": -3},
        "project_start_to_heightmap": "WORLD_SURFACE_WG", "max_distance_from_center": 80,
        "use_expansion_hack": False,
    })
    write_json(data / f"worldgen/template_pool/{name}.json", {"fallback": "minecraft:empty", "elements": [{
        "weight": 1, "element": {"element_type": "minecraft:single_pool_element", "projection": "rigid",
                                  "location": f"grailwar:{name}", "processors": "minecraft:empty"},
    }]})
    write_json(data / f"worldgen/structure_set/{name}.json", {
        "structures": [{"structure": f"grailwar:{name}", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "salt": 80369845, "spacing": 56, "separation": 24},
    })
    write_json(data / f"tags/worldgen/biome/has_structure/{name}.json", {
        "values": ["minecraft:meadow", "minecraft:forest", "minecraft:cherry_grove"],
    })


if __name__ == "__main__":
    build()
