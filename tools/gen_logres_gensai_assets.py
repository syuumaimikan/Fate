"""Generate catalyst icons, recipes and inventory models for the two FGO servants."""
import json
from pathlib import Path
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parents[1] / "src/main/resources"
assets = root / "assets/grailwar"
data = root / "data/grailwar"

for name, color, accent in (("lord_logres", "#f3ca61", "#6ab9e1"),
                            ("kawakami_gensai", "#9fe5f3", "#ba3855")):
    image = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(image)
    draw.polygon([(2, 13), (4, 14), (12, 5), (13, 1), (9, 3), (3, 11)], fill=color)
    draw.line([(2, 10), (6, 14)], fill=accent, width=2)
    draw.line([(1, 15), (4, 12)], fill="#594436", width=2)
    image.save(assets / f"textures/item/catalyst_{name}.png")
    for item, model in ((f"catalyst_{name}", {"parent": "minecraft:item/generated", "textures": {"layer0": f"grailwar:item/catalyst_{name}"}}),
                        (f"rogue_{name}_spawn_egg", {"parent": "minecraft:item/template_spawn_egg"})):
        path = assets / f"models/item/{item}.json"
        path.write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")
    ingredient = "minecraft:gold_ingot" if name == "lord_logres" else "minecraft:amethyst_shard"
    recipe = {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" M ", "ISI", " M "],
              "key": {"M": {"item": ingredient}, "I": {"item": "minecraft:iron_ingot"},
                      "S": {"item": "grailwar:spirit_origin"}},
              "result": {"id": f"grailwar:catalyst_{name}", "count": 1}}
    (data / f"recipe/catalyst_{name}.json").write_text(json.dumps(recipe, indent=2) + "\n", encoding="utf-8")
