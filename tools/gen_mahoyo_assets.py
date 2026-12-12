"""Generate original construct geometry and the markers for the Misaki fights."""

import json
from dataclasses import replace

from PIL import Image, ImageDraw

from gen_snowfield import ROOT
from modeler import Mat, Model
from roster_models import PLAYER_SKINS
from player_skins import draw_skin


def node(model, name, pivot, parent="root"):
    return model.bone(name, parent, pivot=pivot)


def resize(model, scale):
    for bone in model.bones:
        bone.pivot = [v * scale for v in bone.pivot]
        for cube in bone.cubes:
            cube.origin = [v * scale for v in cube.origin]
            cube.size = [v * scale for v in cube.size]
            if cube.pivot:
                cube.pivot = [v * scale for v in cube.pivot]


def snark():
    m = Model("flat_snark", 192, 144, px=2, seed=103)
    m.bone("root", pivot=(0, 16, 0))
    glow = Mat("#82ffd3", "gem", dark="#2a9d84", light="#cdfcda", glow=True)
    dark = Mat("#1a474e", "metal", dark="#131c31", light="#296b64")
    night = Mat("#0a202b", "cloth")
    body = node(m, "body", (0, 16, 0))
    body.cube([-8, 8, -3], [16, 15, 7], dark)
    body.cube([-6, 20, -3.5], [12, 7, 8], dark)
    body.cube([-8, 8, -3.65], [16, 3, 1], dark)
    body.cube([-6, 12, -3.55], [12, 5, 1], night)
    for side in (-1, 1):
        x = side * 6.6
        body.cube([x - 1.8, 22, -2], [4, 8, 5], dark, pivot=[x, 22, 0], rotation=[0, 0, -side * 24])
        body.cube([side * 4 - 1.5, 18.4, -3.76], [3, 2, 1], glow)
        body.cube([side * 4 - 2.25, 12.5, -3.75], [4, 1, 1], glow,
                  pivot=[side * 4, 13, -3.75], rotation=[0, 0, side * 19])
        body.cube([side * 5.2 - 1.4, 6, 1], [3, 7, 6], dark,
                  pivot=[side * 5.2, 9, 2], rotation=[-48, 0, side * 19])
    body.cube([-1.5, 13.2, -3.75], [3, 1, 1], glow)
    body.cube([-3, 8, -4], [6, 2, 1], glow, inflate=-0.2)
    resize(m, 1.62)
    m.save()


def ice():
    m = Model("snark_ice", 128, 128, px=2, seed=171)
    m.bone("root", pivot=(0, 0, 0))
    body = node(m, "body", (0, 11, 0))
    azure = Mat("#609dcc", "gem", dark="#306b9e", light="#a6e8f4")
    frost = Mat("#c0f2f6", "gem", dark="#719cc8", light="#e3faf7", glow=True)
    body.cube([-6, 0, -4], [12, 4, 8], azure)
    for i, (x, y, z, width, height, tilt) in enumerate((
        (-3.5, 2, 0, 5, 20, -11), (1.5, 3, 0, 5, 26, 13), (-1.5, 3, -2.5, 4, 16, 7),
    )):
        body.cube([x - width / 2, y, z - 1.5], [width, height, 4], azure, pivot=[x, y, z], rotation=[i * 6, 0, tilt])
        body.cube([x - 0.4, y + 1, z - 1.65], [1, height - 3, 1], frost,
                  pivot=[x, y, z], rotation=[i * 6, 0, tilt], inflate=-0.15)
    resize(m, 1.3)
    m.save()


def rune():
    m = Model("workshop_rune", 64, 64, px=2, seed=35)
    m.bone("root", pivot=(0, 0, 0))
    body = node(m, "body", (0, 11, 0))
    slab = Mat("#53535c", "stone", light="#755a55")
    orange = Mat("#ffad52", "metal", light="#ffdf91", glow=True)
    body.cube([-6, 0, -5], [12, 4, 10], slab)
    body.cube([-4, 5, -2], [8, 16, 4], slab, rotation=[0, 30, 0], pivot=[0, 10, 0])
    for sign in (-1, 1):
        body.cube([-0.5, 7, sign * 2.25 - 0.5], [1, 11, 1], orange, inflate=-0.12)
        for height, tilt in ((10, 48), (16, -45)):
            body.cube([-0.5, height, sign * 2.3 - 0.5], [1, 5, 1], orange,
                      pivot=[0, height, sign * 2.3], rotation=[0, 0, tilt], inflate=-0.13)
    m.save()


def beast(name, palette, twin=False):
    m = Model(name, 128, 96, px=2, seed=188 if twin else 121)
    m.bone("root", pivot=(0, 0, 0))
    body = node(m, "body", (0, 13, 0))
    hide = Mat(palette[0], "cloth" if twin else "fur", dark=palette[1], light=palette[2])
    light = Mat(palette[3], "gem", glow=True)
    dark = Mat(palette[1], "cloth")
    body.cube([-5, 11, -7], [10, 10, 16], hide)
    body.cube([-5, 16, -8], [10, 8, 7], hide, inflate=0.35)
    head = node(m, "head", (0, 17, -7), "body")
    head.cube([-4, 14, -12], [8, 8, 7], hide)
    head.cube([-3, 14, -15], [6, 4, 4], dark)
    for sign in (-1, 1):
        head.cube([sign * 2.5 - 0.85, 18, -12.6], [2, 1, 1], light)
        head.cube([sign * 3.5 - 0.9, 21, -9], [2, 5, 2], hide,
                  pivot=[sign * 3.5, 22, -8], rotation=[-12, 0, -sign * 16])
        for front in (-1, 1):
            x, z = sign * 4, front * 5
            leg = node(m, ("front" if front < 0 else "back") + ("_l" if sign < 0 else "_r"), (x, 12, z))
            leg.cube([x - 1.5, 2, z - 1.5], [3, 12, 3], hide)
            leg.cube([x - 2, 0, z - 2.5], [4, 3, 4], dark)
    if twin:
        head.cube([-2.5, 14, -15.5], [5, 2, 1], light, inflate=-0.1)
        body.cube([-1, 12, 8], [2, 3, 3], hide)
        resize(m, 0.52)
    else:
        body.cube([-1.75, 10, 8], [4, 4, 10], hide, pivot=[0, 12, 9], rotation=[-17, 0, 0])
        resize(m, 1.16)
    m.save()


def troll():
    m = Model("thames_troll", 128, 128, px=2, seed=26)
    m.bone("root", pivot=(0, 0, 0))
    body = node(m, "body", (0, 25, 0))
    stone = Mat("#688080", "rock", dark="#3a5357", light="#95a7a4")
    arch = Mat("#9ba7a5", "stone", dark="#5f7070")
    runes = Mat("#a1e7e9", "gem", glow=True)
    body.cube([-8, 16, -5], [16, 17, 10], stone)
    body.cube([-10, 29, -5.7], [20, 5, 11], arch)
    body.cube([-4.5, 33, -3.5], [9, 8, 7], stone)
    body.cube([-3, 36, -3.75], [6, 2, 1], runes, inflate=-0.1)
    for sign, label in ((-1, "l"), (1, "r")):
        shoulder = node(m, f"front_{label}", (sign * 11, 29, 0), "body")
        shoulder.cube([sign * 11 - 3, 12, -3.5], [6, 18, 7], stone)
        shoulder.cube([sign * 11 - 3, 10, -4.5], [6, 5, 8], arch)
        leg = node(m, f"back_{label}", (sign * 4, 16, 0))
        leg.cube([sign * 4 - 3, 0, -4], [6, 17, 8], stone)
        body.cube([sign * 5 - 1.5, 21, -5.2], [3, 7, 1], arch,
                  pivot=[sign * 5, 23, -5], rotation=[0, 0, sign * 15])
    m.save()


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def markers():
    mod = ROOT / "assets/grailwar"
    for name, dark, middle, accent in (
        ("leyline_anchor", "#102635", "#2a5766", "#80eacf"),
        ("park_marker", "#123837", "#2b6959", "#a5ef84"),
        ("workshop_marker", "#3b231f", "#754b3d", "#f4bc76"),
        ("mirror_marker", "#1a2544", "#3c5477", "#b3d4ee"),
    ):
        for face in ("top", "side"):
            image = Image.new("RGB", (16, 16), dark)
            draw = ImageDraw.Draw(image)
            draw.rectangle((1, 1, 14, 14), outline=middle)
            draw.rectangle((3, 3, 12, 12), outline=middle)
            if face == "top":
                draw.line((8, 3, 12, 8, 8, 12, 3, 8, 8, 3), fill=accent)
                draw.line((5, 8, 11, 8), fill=accent)
                draw.line((8, 5, 8, 11), fill=accent)
            else:
                draw.line((5, 4, 5, 11), fill=middle)
                draw.line((7, 9, 10, 5, 10, 11), fill=accent)
            image.save(mod / f"textures/block/{name}_{face}.png")
        model = f"grailwar:block/{name}"
        write_json(mod / f"models/block/{name}.json", {
            "parent": "minecraft:block/cube_bottom_top",
            "textures": {face: f"grailwar:block/{name}_{'top' if face == 'top' else 'side'}"
                         for face in ("top", "side", "bottom")},
        })
        write_json(mod / f"models/item/{name}.json", {"parent": model})
        facings = (("",) if name == "leyline_anchor" else tuple(f"facing={direction}" for direction in ("north", "east", "south", "west")))
        write_json(mod / f"blockstates/{name}.json", {"variants": {facing: {"model": model} for facing in facings}})
        write_json(ROOT / f"data/grailwar/loot_table/blocks/{name}.json", {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"grailwar:{name}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}],
        })


def animations_and_skin():
    mod = ROOT / "assets/grailwar"
    idle = {"loop": True, "animation_length": 2,
            "bones": {"body": {"rotation": {"0.0": [0, -2, 0], "1.0": [0, 2, 0], "2.0": [0, -2, 0]}}}}
    legs = {}
    for name, sign in (("front_l", 1), ("front_r", -1), ("back_l", -1), ("back_r", 1)):
        legs[name] = {"rotation": {"0.0": [26 * sign, 0, 0], "0.4": [-26 * sign, 0, 0], "0.8": [26 * sign, 0, 0]}}
    write_json(mod / "animations/entity/mahoyo_construct.animation.json", {
        "format_version": "1.8.0", "animations": {"idle": idle, "walk": {"loop": True, "animation_length": 0.8, "bones": legs}},
    })
    costume = replace(PLAYER_SKINS["aoko"], hair="#293246", eyes="#66ABDB", top="#883C47", bottom="#283044",
                      trim="#643444", silhouette="split", detail="puppet_red")
    puppet = draw_skin(costume)
    puppet.save(mod / "textures/entity/circuit_doll.png")


if __name__ == "__main__":
    snark()
    ice()
    rune()
    beast("beowulf", ("#c8983c", "#72552e", "#ffd581", "#fff0b7"))
    beast("ploy_twin", ("#ba8794", "#6d4b65", "#e0afbc", "#e6eafa"), twin=True)
    troll()
    markers()
    animations_and_skin()
