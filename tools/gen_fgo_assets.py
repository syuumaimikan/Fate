"""Catalyst icons, recipes and inventory models for the FGO heroes added after Lord Logres and Gensai."""
import json
from pathlib import Path
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parents[1] / "src/main/resources"
assets = root / "assets/grailwar"
data = root / "data/grailwar"

# name, main colour, accent, crafting ingredient, icon shape
HEROES = (
    ("lilith", "#e56aa2", "#2a1f2e", "minecraft:apple", "apple"),
    ("metatron_jeanne", "#ffe08a", "#fbf7ec", "minecraft:gold_ingot", "feather"),
    ("u_olga_marie", "#9a7bff", "#ff8a4c", "minecraft:ender_eye", "planet"),
    ("nemo_noah", "#62c3ff", "#e6c463", "minecraft:heart_of_the_sea", "ark"),
    ("oberon", "#cfe6ff", "#1b1e38", "minecraft:glow_berries", "moth"),
    ("castoria", "#64a8dc", "#e8c45a", "minecraft:bell", "staff"),
    ("morgan", "#8aa8e8", "#121024", "minecraft:prismarine_shard", "spear"),
)


def icon(shape, color, accent):
    image = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(image)
    if shape == "apple":
        d.ellipse((3, 5, 13, 14), fill=color)
        d.line((8, 5, 9, 2), fill="#5a3a2a", width=1)
        d.polygon([(9, 3), (12, 2), (11, 4)], fill="#6fbf6a")
        d.point((5, 8), fill="#ffd6ea")
    elif shape == "feather":
        d.polygon([(3, 14), (12, 2), (13, 4), (5, 14)], fill=color)
        d.line((3, 14, 12, 3), fill=accent)
        d.ellipse((10, 6, 12, 8), fill="#f0c24a")
    elif shape == "planet":
        d.ellipse((4, 4, 12, 12), fill=color)
        d.arc((1, 6, 15, 10), 0, 360, fill=accent)
        d.point((6, 6), fill="#ffffff")
    elif shape == "ark":
        d.polygon([(1, 9), (15, 9), (12, 13), (4, 13)], fill="#8a5a32")
        d.rectangle((5, 5, 11, 9), fill="#b07a44")
        d.line((1, 14, 15, 14), fill=color)
        d.arc((2, 1, 14, 13), 200, 340, fill=accent)
    elif shape == "moth":
        d.polygon([(8, 8), (1, 3), (2, 11)], fill=color)
        d.polygon([(8, 8), (15, 3), (14, 11)], fill=color)
        d.line((8, 4, 8, 13), fill=accent, width=2)
    elif shape == "staff":
        d.line((3, 14, 12, 4), fill="#f1ece0", width=1)
        d.ellipse((10, 1, 15, 6), outline=accent)
        d.point((12, 3), fill=color)
    else:
        d.line((2, 14, 13, 3), fill=accent, width=2)
        d.polygon([(11, 2), (15, 1), (14, 5)], fill=color)
        d.line((3, 13, 12, 4), fill=color)
    return image


for name, color, accent, ingredient, shape in HEROES:
    icon(shape, color, accent).save(assets / f"textures/item/catalyst_{name}.png")
    for item, model in ((f"catalyst_{name}", {"parent": "minecraft:item/generated", "textures": {"layer0": f"grailwar:item/catalyst_{name}"}}),
                        (f"rogue_{name}_spawn_egg", {"parent": "minecraft:item/template_spawn_egg"})):
        (assets / f"models/item/{item}.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")
    recipe = {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" M ", "ISI", " M "],
              "key": {"M": {"item": ingredient}, "I": {"item": "minecraft:iron_ingot"},
                      "S": {"item": "grailwar:spirit_origin"}},
              "result": {"id": f"grailwar:catalyst_{name}", "count": 1}}
    (data / f"recipe/catalyst_{name}.json").write_text(json.dumps(recipe, indent=2) + "\n", encoding="utf-8")
