"""Build the original Snowfield outpost template and marker textures for Minecraft 1.21.1."""
import gzip
import json
import random
import struct
from pathlib import Path

from PIL import Image, ImageDraw


ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
AIR = "air"


def texture(name, palette, trim):
    texture_rng = random.Random(name)
    image = Image.new("RGB", (16, 16))
    draw = ImageDraw.Draw(image)
    for y in range(16):
        for x in range(16):
            delta = texture_rng.randrange(-10, 11)
            base = trim if y in (1, 14) else palette
            image.putpixel((x, y), tuple(max(0, min(255, value + delta)) for value in base))
    draw.line([(1, 2), (1, 13), (14, 13)], fill=(42, 37, 37))
    draw.line([(2, 2), (14, 2), (14, 12)], fill=trim)
    if name == "top":
        draw.polygon([(8, 3), (12, 8), (8, 12), (4, 8)], fill=(21, 29, 40), outline=(224, 187, 114))
        draw.line([(6, 8), (8, 6), (10, 8)], fill=(255, 225, 155), width=1)
        draw.line([(8, 6), (8, 10)], fill=(255, 225, 155), width=1)
        draw.point((5, 9), fill=(236, 68, 79))
        draw.point((11, 9), fill=(116, 218, 193))
    path = ROOT / "assets/grailwar/textures/block" / f"snowfield_marker_{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def integer(value):
    return struct.pack(">i", value)


def string(value):
    value = value.encode("utf-8")
    return struct.pack(">H", len(value)) + value


def tag(kind, name, payload):
    return bytes([kind]) + string(name) + payload


def compound(*tags):
    return b"".join(tags) + b"\0"


def list_of(kind, values):
    return bytes([kind]) + integer(len(values)) + b"".join(values)


def make_outpost():
    rng = random.Random(587)
    blocks = {}
    tile_entities = {}

    def block(x, y, z, name, **properties):
        if ":" not in name:
            name = "minecraft:" + name
        blocks[x + 20, y, z + 20] = (name, tuple(sorted(properties.items())))

    for x in range(-20, 21):
        for z in range(-20, 23):
            distance = ((x / 18) ** 2 + (z / 10) ** 2) ** 0.5
            if distance < 1:
                # A shallow, terraced impact scar with a glassy seam along the line of the duel.
                y = 0 if distance < 0.53 else 1 if distance < 0.81 else 2
                centerline = round(x * 0.13) + (1 if x % 6 < 3 else 0)
                if abs(z - centerline) <= 1 and abs(x) < 16:
                    surface = rng.choice(("blackstone", "blackstone", "smooth_basalt", "crying_obsidian"))
                else:
                    surface = rng.choice(("cut_sandstone", "sandstone", "smooth_sandstone", "terracotta"))
                for height in range(0, 5):
                    block(x, height, z, surface if height == y else "sandstone" if height < y else AIR)
            elif abs(x) <= 16 and 7 <= z <= 22:
                for y in (0, 1, 2):
                    block(x, y, z, "smooth_sandstone")
            elif distance < 1.18:
                block(x, 2, z, rng.choice(("sandstone", "sandstone", "cut_sandstone")))

    # Asphalt access road, a raised observation plaza and a sheltered instrument room.
    for x in range(-20, 21):
        for z in range(18, 22):
            block(x, 0, z, "sandstone")
            block(x, 1, z, "sandstone")
            block(x, 2, z, "yellow_terracotta" if z == 20 and x % 5 < 2 else "gray_concrete")
    for x in range(-7, 8):
        for z in range(9, 15):
            block(x, 2, z, "polished_andesite" if x % 2 else "smooth_stone")
            block(x, 3, z, "iron_bars" if z == 9 and abs(x) >= 2 else AIR)
    for x in range(7, 16):
        for z in range(10, 18):
            for y in range(3, 9):
                outside = x in (7, 15) or z in (10, 17)
                doorway = x == 7 and 13 <= z <= 14 and y in (3, 4, 5)
                if y == 8:
                    name = "light_gray_concrete" if outside else "smooth_stone"
                elif not outside or doorway:
                    name = AIR
                elif y in (5, 6) and z in (10, 17) and 9 <= x <= 13:
                    name = "cyan_stained_glass"
                else:
                    name = "white_concrete" if y > 4 else "polished_andesite"
                block(x, y, z, name)
    for x in (9, 13):
        block(x, 7, 13, "sea_lantern")
        block(x, 3, 11, "cartography_table" if x == 9 else "smithing_table")
    block(14, 3, 16, "barrel", facing="up", open="false")
    tile_entities[34, 3, 36] = {"id": "minecraft:barrel", "LootTable": "grailwar:chests/snowfield_outpost"}
    for x in (-10, 5):
        for y in range(3, 7):
            block(x, y, 16, "polished_deepslate")
        block(x, 7, 16, "ochre_froglight", axis="y")
    for y in range(9, 13):
        block(13, y, 13, "lightning_rod", facing="up", powered="false", waterlogged="false")
    block(0, 3, 10, "grailwar:snowfield_marker", facing="north")
    block(0, 3, 16, "grailwar:summoning_circle")
    return blocks, tile_entities


def write_outpost():
    blocks, tile_entities = make_outpost()
    write_structure("snowfield_outpost", (41, 13, 43), blocks, tile_entities)


def write_structure(name, size, blocks, tile_entities, entities=()):
    """{entities} are (x, y, z, nbt) with x, y, z the entity's position and nbt its compound payload: the block it is
    anchored to is the one containing that position."""
    palette = sorted(set(blocks.values()))
    indices = {state: index for index, state in enumerate(palette)}
    states = []
    for block_name, properties in palette:
        entry = [tag(8, "Name", string(block_name))]
        if properties:
            entry.append(tag(10, "Properties", compound(*(tag(8, key, string(value)) for key, value in properties))))
        states.append(compound(*entry))
    records = []
    for pos in sorted(blocks, key=lambda point: (point[1], point[0], point[2])):
        entry = [
            tag(9, "pos", list_of(3, [integer(value) for value in pos])),
            tag(3, "state", integer(indices[blocks[pos]])),
        ]
        if pos in tile_entities:
            entity = tile_entities[pos]
            if isinstance(entity, dict):
                entity = compound(*(tag(8, key, string(value)) for key, value in entity.items()))
            entry.append(tag(10, "nbt", entity))
        records.append(compound(*entry))
    nbt = tag(10, "", compound(
        tag(3, "DataVersion", integer(3955)),
        tag(9, "size", list_of(3, [integer(value) for value in size])),
        tag(9, "palette", list_of(10, states)),
        tag(9, "blocks", list_of(10, records)),
        tag(9, "entities", list_of(10, [compound(
            tag(9, "pos", list_of(6, [struct.pack(">d", v) for v in (x, y, z)])),
            tag(9, "blockPos", list_of(3, [integer(int(v // 1)) for v in (x, y, z)])),
            tag(10, "nbt", nbt)) for x, y, z, nbt in entities])),
    ))
    path = ROOT / f"data/grailwar/structure/{name}.nbt"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(gzip.compress(nbt, mtime=0))


def clash_animations():
    gilgamesh = {
        "arm_r": {"rotation": {"0.0": [0, 0, 0], "0.7": [-52, -12, -8], "1.9": [-78, 7, -7], "3.2": [-78, 7, -7], "4.0": [0, 0, 0]}},
        "forearm_r": {"rotation": {"0.0": [0, 0, 0], "0.7": [-25, 0, 0], "1.9": [60, 0, 0], "3.2": [60, 0, 0], "4.0": [0, 0, 0]}},
        "cape": {"rotation": {"0.0": [0, 0, 0], "1.4": [20, 0, 5], "1.9": [55, 0, -8], "2.45": [20, 0, 8], "4.0": [0, 0, 0]}},
    }
    for ring, rotation in enumerate((1080, -1440, 1800)):
        gilgamesh[f"ea_seg{ring}"] = {"rotation": {
            "0.0": [0, 0, 0], "0.6": [0, 0, 0], "1.9": [0, 0, rotation], "3.45": [0, 0, rotation * 2],
        }}
    enkidu = {
        "root": {
            "position": {"0.0": [0, 0, 0], "0.8": [0, 9, 0], "1.82": [0, 9, 0], "3.2": [0, 9, 0], "4.0": [0, 0, 0]},
            "scale": {"0.0": [1, 1, 1], "1.72": [1, 1, 1], "1.91": [0, 0, 0], "3.2": [0, 0, 0], "3.6": [1, 1, 1]},
        },
        "arm_r": {"rotation": {"0.0": [0, 0, 0], "1.6": [-42, 0, 32], "3.3": [-35, 0, 20], "4.0": [0, 0, 0]}},
        "arm_l": {"rotation": {"0.0": [0, 0, 0], "1.6": [-42, 0, -32], "3.3": [-35, 0, -20], "4.0": [0, 0, 0]}},
        "hair_long": {"rotation": {"0.0": [0, 0, 0], "1.6": [31, 0, 0], "4.0": [0, 0, 0]}},
    }
    for character, bones in (("gilgamesh", gilgamesh), ("enkidu", enkidu)):
        path = ROOT / f"assets/grailwar/animations/entity/{character}.animation.json"
        data = json.loads(path.read_text(encoding="utf-8"))
        data["animations"]["snowfield_clash"] = {"animation_length": 4.0, "bones": bones}
        path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    texture("top", (87, 78, 72), (169, 123, 66))
    texture("side", (68, 62, 59), (152, 104, 59))
    write_outpost()
    clash_animations()
