"""Writes Ryuudou Temple on Mount Enzou (see temple_ryuudou for the design), its loot and its world generation."""

import json

from gen_snowfield import ROOT
from gen_wilds import item


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf8")


def build():
    import temple_ryuudou
    m = temple_ryuudou.build()
    m.hang_paintings([("temple_stairs", 2, 3)], 410, y_range=(temple_ryuudou.T + 3, temple_ryuudou.T + 8))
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
    write_json(data / "loot_table/chests/ryuudou_temple.json", {"type": "minecraft:chest", "pools": [
        # the witch of the mountain's ritual knife and the gatekeeper's long blade, and the lunch a friend brings up
        {"rolls": 1, "entries": [item("catalyst_medea", 3), item("catalyst_kojiro", 2), item("master_grimoire", 1),
                                 item("emiya_bento", 2)]},
        {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5}, "entries": [
            item("minecraft:candle", 3, (2, 5)), item("minecraft:paper", 3, (3, 8)), item("minecraft:gold_nugget", 3, (2, 7)),
            item("minecraft:bread", 2, (1, 3)), item("minecraft:honey_bottle", 1), item("minecraft:sweet_berries", 2, (3, 8)),
            item("minecraft:emerald", 2, (1, 2)), item("seal_ink", 2), item("mercury_chalk", 1)]},
    ]})
    write_json(data / f"tags/worldgen/biome/has_structure/{name}.json", {
        "values": ["minecraft:meadow", "minecraft:forest", "minecraft:cherry_grove"],
    })


if __name__ == "__main__":
    build()
