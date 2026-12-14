"""Draw original classic Minecraft skins and attach existing equipment to the player rig."""

import json
from math import ceil

from PIL import Image, ImageColor


# Bedrock box UVs use the same layout as a classic 64 by 64 Java Edition player skin.
# Each entry is (animation bone, pivot, origin, size, inner UV, outer UV).
PARTS = {
    "head": ((0, 24, 0), (-4, 24, -4), (8, 8, 8), (0, 0), (32, 0)),
    "torso": ((0, 12, 0), (-4, 12, -2), (8, 12, 4), (16, 16), (16, 32)),
    "arm_r": ((-5, 22, 0), (-8, 12, -2), (4, 12, 4), (40, 16), (40, 32)),
    "arm_l": ((5, 22, 0), (4, 12, -2), (4, 12, 4), (32, 48), (48, 48)),
    "leg_r": ((-2, 12, 0), (-4, 0, -2), (4, 12, 4), (0, 16), (0, 32)),
    "leg_l": ((2, 12, 0), (0, 0, -2), (4, 12, 4), (16, 48), (0, 48)),
}
FACES = ("front", "back", "right", "left", "top", "bottom")
MASK = (48, 37, 57)


def faces(uv, size):
    u, v = uv
    w, h, d = size
    return {
        "front": (u + d, v + d, w, h),
        "back": (u + 2 * d + w, v + d, w, h),
        "right": (u, v + d, d, h),
        "left": (u + d + w, v + d, d, h),
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
    }


def rgb(color):
    return ImageColor.getrgb(color) if isinstance(color, str) else color


def shade(color, value):
    return tuple(max(0, min(255, channel + value)) for channel in color)


def head_pixel(d, face, x, y):
    skin, hair, eyes, trim, top = map(rgb, (d.skin, d.hair, d.eyes, d.trim, d.top))
    if d.detail in ("visor", "skull", "mask", "veil"):
        if face != "front":
            return shade(top, 10 if face == "top" else -5), None
        if d.detail == "skull" and 1 <= x <= 6 and 2 <= y <= 6:
            if (x, y) in ((1, 2), (6, 2), (1, 6), (6, 6), (3, 5), (4, 5)):
                return shade(top, -12), None
            if y == 4 and x in (1, 2, 5, 6):
                return (31, 27, 35), None
            return shade(trim, -17 if y >= 5 else 7), None
        if y in (4, 5) and x in (1, 2, 5, 6):
            eye = eyes if d.detail == "visor" else shade(trim, -20)
            return eye if y == 4 or x in (2, 5) else shade(eye, -30), None
        return shade(top, 7 if y in (0, 1, 6) else -5), None

    hooded = d.detail in ("hood", "hat")
    if face == "front":
        fringe = {
            "spikes": (3, 1, 2, 0, 1, 2, 0, 2),
            "tail": (4, 2, 2, 1, 1, 2, 3, 4),
            "long": (6, 3, 2, 1, 1, 2, 3, 7),
            "bob": (6, 3, 3, 2, 1, 2, 3, 6),
            "bun": (5, 2, 1, 1, 2, 3, 2, 5),
            "braid": (5, 3, 2, 2, 1, 1, 2, 5),
            "waves": (4, 2, 1, 2, 3, 3, 2, 4),
            "short": (3, 2, 1, 1, 2, 1, 2, 3),
            "balding": (1, -1, -1, -1, -1, -1, -1, 1),
            "none": (-1,) * 8,
        }[d.hair_style]
        if hooded and (y <= 1 or x in (0, 7)):
            return shade(top, -9), shade(top, 13 if y == 1 else 2)
        if d.detail == "fox" and y <= 2 and (x <= 1 or x >= 6):
            return hair, shade(trim, -24 if y == 1 else 4)
        if y <= fringe[x]:
            strand = shade(hair, 18 if (x + y // 2) % 4 == 1 else 5)
            if y == 2 and x in (3, 4) and d.detail in ("circlet", "crown", "horn"):
                return hair, trim
            if d.detail == "red_streak" and x == 2:
                return strand, (162, 52, 59)
            return strand, strand if y == fringe[x] else None
        if x in (1, 2, 5, 6) and y in (4, 5):
            if x in (2, 5):
                color = shade(eyes, -32) if y == 4 else shade(eyes, 14)
            else:
                color = shade(hair, -34) if y == 4 else (250, 241, 231)
            return color, None
        if d.detail == "glasses" and ((y == 3 and x not in (0, 7)) or (y == 5 and x == 3)):
            return shade(skin, 4), shade(top, -24)
        if d.detail == "mark" and (x, y) == (6, 6):
            return shade(skin, -54), None
        if d.detail == "beard" and (y == 7 or (y == 6 and x in (0, 1, 6, 7))):
            return shade(hair, -12), None
        if y == 6 and x in (1, 6) and d.hair_style in ("bob", "bun", "braid", "long"):
            return shade(skin, -13), None
        return shade(skin, -9 if y == 7 or x in (0, 7) else 5), None

    if hooded:
        return shade(top, 4), shade(top, 15) if y in (1, 2) and face != "bottom" else None
    length = 8 if d.hair_style in ("bob", "long", "braid") else 5 if face == "back" else 4
    if d.hair_style in ("balding", "none"):
        length = 3 if d.hair_style == "balding" and face != "top" else 0
    if face != "bottom" and (y < length or (face == "top" and length)):
        return shade(hair, 13 if (x + y // 3) % 4 <= 1 else -7), None
    return shade(skin, -12), None


def outfit_pixel(d, part, face, x, y, width):
    skin, hair, top, bottom, trim = map(rgb, (d.skin, d.hair, d.top, d.bottom, d.trim))
    side = face in ("left", "right")
    edge = x in (0, width - 1)
    armor = d.silhouette.startswith("plate")
    robe = d.silhouette in ("robe", "kimono", "plate_dress", "split")
    bare = d.silhouette in ("bare", "fur")
    if part == "torso":
        if face == "bottom":
            return shade(bottom, -17), None
        if face == "top":
            return shade(top, 11), None
        base = skin if bare and y <= 7 else top
        color = shade(base, -12 if edge or side else 7 if y < 4 else 0)
        layer = None
        if face == "front":
            if d.detail == "golden_king":
                if y >= 7:
                    color = shade(top, -22 if x in (2, 5) else 5)
                if (x, y) in ((2, 2), (5, 2), (3, 3), (4, 3), (2, 5), (5, 5), (3, 6), (4, 6)):
                    layer = shade(trim, 16)
                if y in (4, 8) and x in (3, 4):
                    layer = (101, 39, 32)
            elif armor:
                if y < 6 and x in (1, 2, 5, 6) and y >= abs(3 - x) // 2:
                    color = shade(top, 15 if x in (2, 5) else -12)
                if y == 5 + (x in (3, 4)) and not edge:
                    layer = trim
                if y >= 7 and d.silhouette == "plate_dress":
                    color = shade(bottom, 16 if x in (2, 5) else 0)
            elif d.detail in ("archer_coat", "jacket", "hood", "collar") or d.silhouette == "coat":
                if x in (2, 3, 4, 5):
                    color = shade(bottom, 8)
                if x in (2, 5) and y < 8:
                    layer = shade(trim, -19)
            elif y < 3 and x in (3, 4):
                color = shade(skin, -7)
            if d.detail in ("cross", "tie", "sash", "knight", "lancer_lines"):
                if (x, y) in ((3, 2), (3, 3), (3, 4), (3, 5), (4, 3)):
                    layer = shade(trim, 7)
            if d.detail == "archer_coat":
                if x in (1, 6) and y <= 8:
                    layer = shade(top, 15)
                if (x, y) in ((2, 4), (3, 5), (4, 5), (5, 4), (2, 9), (5, 9)):
                    layer = shade(trim, 11)
            if d.detail == "fox" and 6 <= y <= 8:
                layer = shade(trim, 1 if y == 7 else -24)
            if d.detail == "shield_knight" and x in (2, 5) and 3 <= y <= 8:
                layer = shade(trim, 10)
            if d.detail == "clay_robe" and y in range(2, 10) and x in (3, 4):
                layer = shade(top, -24 if x == 3 else 13)
            elif y == 9 and (robe or armor) and d.detail != "golden_king":
                layer = shade(trim, -7)
            if d.hair_style in ("long", "braid") and (
                (x == 1 and y <= 3) or (x == 6 and y <= (6 if d.detail == "clay_robe" else 4))
            ):
                layer = shade(hair, 9 if x == 6 else -9)
        if face == "back":
            if d.detail in ("golden_king", "blue_cape", "red_cape", "white_cape") and 0 < x < 7:
                cape = rgb({"golden_king": "#a12436", "blue_cape": "#354c9b",
                            "red_cape": "#b33945", "white_cape": "#eeeee8"}[d.detail])
                layer = shade(cape, 14 if x == 2 else -15 if x in (1, 5) else 0)
            if d.hair_style in ("long", "tail", "braid"):
                width_at_y = max(1, (3 if d.hair_style == "long" else 2) - y // 4)
                if abs(x - 4) < width_at_y and y < (11 if d.detail == "clay_robe" else 7):
                    layer = shade(hair, 15 if x == 3 else -9 if x == 5 else 0)
        return color, layer

    if part.startswith("arm"):
        if d.detail == "puppet_red" and y < 10 and face != "bottom":
            return shade(bottom, 5 if not side and not edge else -8), None
        if face == "bottom" or y >= 10:
            hand = shade(top, -20) if d.detail in ("knight", "golden_king", "visor", "shield_knight", "crest", "veins") else skin
            return shade(hand, -6), None
        if face == "top":
            return shade(skin if bare else top, 14), None
        color = shade(skin if bare else top, -11 if edge or side else 6)
        if armor and y < 4:
            return color, shade(trim if y == 3 else top, 13 if not edge else -10)
        if y in (8, 9) and (not bare or d.detail in ("lines", "scars")):
            return color, shade(trim, -13 if y == 9 else 6)
        return color, None

    fabric = top if robe or d.detail == "golden_king" else bottom
    if face in ("top", "bottom"):
        return shade(fabric, -10 if face == "top" else -35), None
    if y >= 9:
        shoe = shade(bottom, -18)
        if armor and d.detail != "clay_robe":
            shoe = shade(top, -17)
        return shade(shoe, -13 if y == 11 else 6), shade(shoe, 12) if y == 10 and face == "front" else None
    layer = None
    if d.detail == "golden_king" and (face == "back" or (side and y <= 6)):
        layer = shade((161, 36, 54), -16 if edge else 8)
    elif armor and face == "front" and (y in (2, 7) or (x in (1, 2) and y in (3, 4))):
        layer = shade(trim, 3 if y == 2 else -12)
    elif robe and y == 7:
        layer = shade(trim, -8)
    if fabric == top and robe and y >= 4:
        fabric = tuple(round(a + (b - a) * (y - 4) / 6) for a, b in zip(top, trim))
    return shade(fabric, -17 if side else -10 if edge else 5), layer


def draw_skin(d):
    skin = Image.new("RGBA", (64, 64))
    for part, (_, _, size, inner, outer) in PARTS.items():
        inner_faces = faces(inner, size)
        outer_faces = faces(outer, size)
        for face in FACES:
            u, v, width, height = inner_faces[face]
            layer_u, layer_v, _, _ = outer_faces[face]
            for y in range(height):
                for x in range(width):
                    base, layer = (head_pixel(d, face, x, y) if part == "head"
                                   else outfit_pixel(d, part, face, x, y, width))
                    if part == "head" and face == "front" and d.detail == "blindfold" and 1 <= x <= 6 and y in (4, 5):
                        layer = shade(MASK, -9 if y == 5 else 8)
                    skin.putpixel((u + x, v + y), (*base, 255))
                    if layer is not None:
                        skin.putpixel((layer_u + x, layer_v + y), (*layer, 255))
    return skin


def translate(point, offset):
    return [round(value + change, 4) for value, change in zip(point, offset)]


# Accessory bones that keep their own cubes on the player rig (authored in player-rig space).
ACCESSORY_BONES = ("headwear", "wings", "halo", "orbit", "cape", "veil")


def use_player_rig(resources, name, appearance):
    path = resources / f"geo/entity/{name}.geo.json"
    data = json.loads(path.read_text(encoding="utf-8"))
    model = data["minecraft:geometry"][0]
    bones = {bone["name"]: bone for bone in model["bones"]}

    # Keep named attachment and animation bones. Draw forearms and shins as part of
    # the straight player limbs and bind held items directly to those limbs.
    translations = {}
    equipment_cubes = []
    for bone_name, bone in bones.items():
        if bone_name in ("weapon", "weapon_r", "weapon_l"):
            side = -1 if bone_name != "weapon_l" else 1
            bone["parent"] = "arm_r" if side < 0 else "arm_l"
            x, y, z = bone["pivot"]
            translations[bone_name] = (side * 6 - x, 13 - y, -z)
        elif bone.get("parent") in translations:
            translations[bone_name] = translations[bone["parent"]]

        if bone_name in ACCESSORY_BONES and appearance.detail in (
                "bat_wings", "seraph", "alien_horn", "captain", "fairy_king", "hood_down", "queen"):
            equipment_cubes.extend(bone.get("cubes", []))
        elif bone_name in translations:
            offset = translations[bone_name]
            bone["pivot"] = translate(bone["pivot"], offset)
            for cube in bone.get("cubes", []):
                equipment_cubes.append(cube)
                cube["origin"] = translate(cube["origin"], offset)
                if "pivot" in cube:
                    cube["pivot"] = translate(cube["pivot"], offset)
        else:
            bone.pop("cubes", None)

    for part, (pivot, origin, size, inner, outer) in PARTS.items():
        bone = bones[part]
        bone["pivot"] = pivot
        bone.pop("rotation", None)
        bone["cubes"] = [
            {"origin": origin, "size": size, "uv": inner},
            {"origin": origin, "size": size, "uv": outer, "inflate": 0.5 if part == "head" else 0.25},
        ]
    if "head_tracking" in bones:
        bones["head_tracking"]["pivot"] = PARTS["head"][0]

    skin = draw_skin(appearance)
    skin_path = resources / f"textures/skin/{name}.png"
    skin_path.parent.mkdir(exist_ok=True)
    skin.save(skin_path)
    atlas_skin = skin.copy()

    # Copy only the used equipment UV rectangles from the older atlas. Keep the
    # first 64 rows available for the classic skin and the removable blindfold.
    description = model["description"]
    old_size = (description["texture_width"], description["texture_height"])
    equipment_uvs = []
    atlas_width = 96 if appearance.detail == "blindfold" else 64
    atlas_height = 64
    for cube in equipment_cubes:
        u, v = cube["uv"]
        w, h, d = (max(1, ceil(length)) for length in cube["size"])
        box = (u, v, u + 2 * (w + d), v + h + d)
        equipment_uvs.append(box)
        atlas_width = max(atlas_width, box[2])
        atlas_height = max(atlas_height, 64 + box[3])
        cube["uv"][1] += 64
    atlas_size = (atlas_width, atlas_height)
    description.update(texture_width=atlas_width, texture_height=atlas_height)

    if appearance.detail == "blindfold":
        # The PNG has a cosmetic fold by default. The entity shows it via its
        # existing state-dependent bone so opening the eyes reveals the skin.
        for x in range(41, 47):
            for y in range(12, 14):
                atlas_skin.putpixel((x, y), (0, 0, 0, 0))
        bones["blindfold"]["cubes"] = [
            {"origin": [-4, 24, -4], "size": [8, 8, 8], "uv": [64, 0], "inflate": 0.5},
        ]

    for suffix in ("", "_glowmask"):
        png = resources / f"textures/entity/{name}{suffix}.png"
        if not png.exists():
            continue
        with Image.open(png) as source:
            old = source.convert("RGBA").resize(old_size, Image.Resampling.NEAREST)
        atlas = Image.new("RGBA", atlas_size)
        for u, v, right, bottom in equipment_uvs:
            atlas.paste(old.crop((u, v, right, bottom)), (u, v + 64))
        if not suffix:
            atlas.paste(atlas_skin, (0, 0))
            if appearance.detail == "blindfold":
                for x in range(73, 79):
                    for y in range(12, 14):
                        atlas.putpixel((x, y), (*shade(MASK, -9 if y == 13 else 8), 255))
        if suffix and not atlas.getchannel("A").getbbox():
            png.unlink()
        else:
            atlas.save(png)
    path.write_text(json.dumps(data, indent=1) + "\n", encoding="utf-8")
