"""Generate the Minecraft-style infantry used by Iskandar's army."""
import json
from pathlib import Path
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parents[1] / "src/main/resources/assets/grailwar"
geometry = json.loads((root / "geo/entity/iskandar.geo.json").read_text(encoding="utf-8"))
geometry["minecraft:geometry"][0]["description"]["identifier"] = "geometry.grailwar.hetairoi"
bones = {bone["name"]: bone for bone in geometry["minecraft:geometry"][0]["bones"]}
bones["weapon_r"]["cubes"] = [
    {"origin": [-6.5, 7, -1], "size": [1, 23, 1], "uv": [96, 64]},
    {"origin": [-7, 30, -1.5], "size": [2, 4, 2], "uv": [104, 64]},
]
bones["weapon_l"]["cubes"] = [
    {"origin": [5, 11, -3.2], "size": [7, 8, 1], "uv": [112, 64]},
    {"origin": [7, 13, -3.6], "size": [3, 4, 1], "uv": [128, 64]},
]
bones["head"]["cubes"].append({"origin": [-1, 31.5, -3], "size": [2, 3, 6], "uv": [136, 64]})
(root / "geo/entity/hetairoi.geo.json").write_text(json.dumps(geometry, indent=1) + "\n", encoding="utf-8")

source = Image.open(root / "textures/skin/arthur.png").convert("RGBA")
skin = Image.new("RGBA", (156, 92))
skin.paste(source, (0, 0))
for y in range(64):
    for x in range(64):
        r, g, b, a = skin.getpixel((x, y))
        if a and b > r * 1.12 and b > g * 1.04:
            grey = min(220, int((r + g + b) / 3 * 1.12))
            skin.putpixel((x, y), (grey, grey, max(0, grey - 7), a))
draw = ImageDraw.Draw(skin)
draw.rectangle((96, 64, 103, 91), fill=(104, 69, 39, 255))
draw.rectangle((104, 64, 111, 91), fill=(192, 193, 184, 255))
draw.rectangle((112, 64, 127, 91), fill=(197, 158, 70, 255))
draw.rectangle((128, 64, 135, 91), fill=(230, 194, 96, 255))
draw.rectangle((136, 64, 155, 91), fill=(166, 35, 32, 255))
skin.save(root / "textures/entity/hetairoi.png")
