"""Paintings for the houses of the magi, painted from original scenes (no characters, no text).

The source pictures in tools/data/paintings/ were generated from written prompts and are scaled here to 32 pixels a
block, a little finer than vanilla's 16 so the brushwork survives. Writes the painting textures, their variants, the
placeable tag and the mod logo.
"""
import json
from pathlib import Path

from PIL import Image, ImageFilter

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources"
SRC = Path(__file__).resolve().parent / "data/paintings"
PX = 32

# name, width and height in blocks, English and Japanese titles
PAINTINGS = [
    ("einzbern_winter", 3, 2, "Castle in the Snow", "雪の森の城"),
    ("harbour_bridge", 3, 2, "The Great Bridge at Night", "夜の冬木大橋"),
    ("crimson_moon", 2, 2, "Crimson Moon", "紅い月"),
    ("sword_hill", 3, 2, "Hill of Swords", "剣の丘"),
    ("temple_stairs", 2, 3, "Steps to the Mountain Gate", "山門への石段"),
    ("hillside_mansion", 3, 3, "Mansion on the Hill", "坂の上の洋館"),
    ("grail_altar", 2, 2, "The Cup Beneath the Mountain", "山の下の杯"),
    ("flower_field", 3, 2, "The Far Garden", "遠き花の園"),
    ("clock_tower", 2, 2, "Clock Tower", "時計塔"),
]


def fit(im, w, h):
    """Crops the picture to the painting's shape around its middle, then scales it down in halves to keep it crisp."""
    ar = w / h
    sw, sh = im.size
    if sw / sh > ar:
        cw = round(sh * ar)
        im = im.crop(((sw - cw) // 2, 0, (sw - cw) // 2 + cw, sh))
    else:
        ch = round(sw / ar)
        im = im.crop((0, (sh - ch) // 2, sw, (sh - ch) // 2 + ch))
    while im.width // 2 >= w * 2:
        im = im.resize((im.width // 2, im.height // 2), Image.LANCZOS)
    im = im.resize((w, h), Image.LANCZOS)
    return im.filter(ImageFilter.UnsharpMask(radius=1.0, percent=55, threshold=2))


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(value, f, indent=2, ensure_ascii=False)
        f.write("\n")


def main():
    for name, w, h, _, _ in PAINTINGS:
        im = fit(Image.open(SRC / f"{name}.jpg").convert("RGB"), w * PX, h * PX)
        out = ROOT / f"assets/grailwar/textures/painting/{name}.png"
        out.parent.mkdir(parents=True, exist_ok=True)
        im.save(out, optimize=True)
        write_json(ROOT / f"data/grailwar/painting_variant/{name}.json", {"asset_id": f"grailwar:{name}", "width": w, "height": h})
    write_json(ROOT / "data/minecraft/tags/painting_variant/placeable.json",
               {"replace": False, "values": [f"grailwar:{n}" for n, *_ in PAINTINGS]})
    # the logo shown in the mod list: the title and the cup, cut from the black around them
    logo = Image.open(SRC / "logo.jpg").convert("RGB")
    logo = logo.crop((40, 30, logo.width - 40, logo.height - 40))
    logo = logo.resize((logo.width // 2, logo.height // 2), Image.LANCZOS)
    logo.save(ROOT / "grailwar_logo.png", optimize=True)


if __name__ == "__main__":
    main()
