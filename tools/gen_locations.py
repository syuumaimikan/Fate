"""Original Minecraft district and encounter layouts for Fuyuki, Snowfield and Misaki."""

import json
import math
import struct
from itertools import product
from random import Random

from gen_snowfield import ROOT, compound, list_of, string, tag, write_structure


class Location:
    def __init__(self, name, width, depth, ground, seed):
        self.name = name
        self.width = width
        self.depth = depth
        self.ground = ground
        self.random = Random(seed)
        self.blocks = {}
        self.tiles = {}
        self.entities = []

    def block(self, x, y, z, name, **properties):
        if ":" not in name:
            name = "minecraft:" + name
        assert 0 <= x < self.width and y >= 0 and 0 <= z < self.depth, (self.name, x, y, z)
        self.blocks[x, y, z] = (name, tuple(sorted(properties.items())))

    def box(self, x1, y1, z1, x2, y2, z2, name, **properties):
        for x, y, z in product(range(x1, x2 + 1), range(y1, y2 + 1), range(z1, z2 + 1)):
            self.block(x, y, z, name, **properties)

    def base(self, foundation, surface):
        self.box(0, 0, 0, self.width - 1, self.ground - 1, self.depth - 1, foundation)
        self.box(0, self.ground, 0, self.width - 1, self.ground, self.depth - 1, surface)

    def surface(self, x1, z1, x2, z2, material):
        self.box(x1, self.ground, z1, x2, self.ground, z2, material)

    def line(self, a, b, material):
        count = max(abs(v - w) for v, w in zip(a, b))
        for i in range(count + 1):
            self.block(*(round(v + (w - v) * i / max(1, count)) for v, w in zip(a, b)), material)

    def sign(self, x, y, z, ja, en, rotation="0"):
        self.block(x, y, z, "dark_oak_sign", rotation=rotation)
        messages = (ja, en, "", "")
        face = compound(
            tag(9, "messages", list_of(8, [string(json.dumps({"text": line}, ensure_ascii=False)) for line in messages])),
            tag(8, "color", string("black")),
        )
        self.tiles[x, y, z] = compound(tag(8, "id", string("minecraft:sign")),
                                       tag(10, "front_text", face), tag(10, "back_text", face))

    def lamp(self, x, z, post="polished_deepslate_wall", light="sea_lantern"):
        y = self.ground
        self.box(x, y + 1, z, x, y + 3, z, post)
        self.block(x, y + 4, z, light)

    def boulevard(self, x1, z1, x2, z2):
        self.surface(x1, z1, x2, z2, "gray_concrete")
        if x2 - x1 > z2 - z1:
            for z in (z1, z2):
                self.surface(x1, z, x2, z, "smooth_stone")
            for x in range(x1 + 2, x2, 7):
                self.surface(x, (z1 + z2) // 2, min(x + 2, x2), (z1 + z2) // 2, "yellow_concrete")
        else:
            for x in (x1, x2):
                self.surface(x, z1, x, z2, "smooth_stone")
            for z in range(z1 + 2, z2, 7):
                self.surface((x1 + x2) // 2, z, (x1 + x2) // 2, min(z + 2, z2), "yellow_concrete")

    def tree(self, x, z, y=None, kind="oak"):
        y = self.ground + 1 if y is None else y
        height = self.random.randint(4, 6)
        self.box(x, y, z, x, y + height, z, f"{kind}_log")
        for dx, dz, dy in product(range(-2, 3), range(-2, 3), range(-2, 3)):
            if abs(dx) + abs(dz) + abs(dy) > 4 or (dx == dz == 0 and dy <= 0):
                continue
            self.block(x + dx, y + height + dy, z + dz, f"{kind}_leaves", persistent="true")

    def hall(self, x1, z1, x2, z2, height, wall, roof, glass="glass", y=None, gabled=False, storeys=True):
        y = self.ground if y is None else y
        self.box(x1, y, z1, x2, y, z2, "polished_andesite")
        self.box(x1 + 1, y, z1 + 1, x2 - 1, y, z2 - 1, "spruce_planks")
        top = y + height
        for z in (z1, z2):
            self.box(x1, y + 1, z, x2, top, z, wall)
        for x in (x1, x2):
            self.box(x, y + 1, z1, x, top, z2, wall)
        for story in range(y + 2, top - 1, 4):
            for x in range(x1 + 2, x2 - 1, 3):
                for z in (z1, z2):
                    self.box(x, story, z, x + 1, story + 1, z, glass)
            for z in range(z1 + 2, z2 - 1, 3):
                for x in (x1, x2):
                    self.box(x, story, z, x, story + 1, z + 1, glass)
            if storeys and story > y + 2:
                self.box(x1 + 1, story - 2, z1 + 1, x2 - 1, story - 2, z2 - 1, "spruce_planks")
                self.box(x2 - 2, story - 3, z1 + 1, x2 - 2, story - 1, z1 + 1, "air")
        if storeys and height >= 9:
            self.box(x2 - 1, y + 1, z1 + 1, x2 - 1, top - 1, z1 + 1, "ladder", facing="west")
        middle = (x1 + x2) // 2
        self.box(middle - 1, y + 1, z2, middle + 1, y + 2, z2, "air")
        self.block(middle, y + 3, z2, "sea_lantern")
        for floor in range(y + 3, top - 1, 4):
            for x in range(x1 + 3, x2 - 2, 6):
                for z in (z1 + 1, z2 - 1):
                    self.block(x, floor, z, "light", level=str(self.random.randint(7, 13)))
        self.box(x1, top, z1, x2, top, z2, roof)
        if gabled:
            for offset in range(1, (x2 - x1) // 2 + 1):
                self.box(x1 + offset, top + offset, z1, x1 + offset, top + offset, z2, roof)
                self.box(x2 - offset, top + offset, z1, x2 - offset, top + offset, z2, roof)
                self.box(x1 + offset, top + offset, z1, x2 - offset, top + offset, z1, roof)
                self.box(x1 + offset, top + offset, z2, x2 - offset, top + offset, z2, roof)

    def save(self):
        max_y = max(y for _, y, _ in self.blocks) + 1
        write_structure(self.name, (self.width, max_y, self.depth), self.blocks, self.tiles, self.entities)

    # ------------------------------------------------------------------ paintings
    FACING = {"south": (0, 0, 1, 0), "west": (1, -1, 0, 0), "north": (2, 0, -1, 0), "east": (3, 1, 0, 0)}
    NOT_WALL = ("air", "glass", "pane", "door", "fence", "bars", "carpet", "torch", "lantern", "sign", "button", "lever",
                "rail", "leaves", "slab", "stairs", "wall", "banner", "chain", "candle", "pot", "bed", "chest", "barrel",
                "water", "lava", "vine", "grass", "fern", "flower", "tulip", "rose", "sapling", "plate", "head", "skull",
                "lamp", "rod", "bookshelf", "shelf", "ladder", "scaffolding", "snow", "light", "anvil", "table", "stand")

    def _name(self, x, y, z):
        b = self.blocks.get((x, y, z))
        return "air" if b is None else b[0].split(":")[-1]

    NATURAL = {"dirt", "coarse_dirt", "grass_block", "podzol", "stone", "gravel", "sand", "deepslate", "andesite", "granite",
               "diorite", "tuff", "mud", "clay", "snow_block", "ice", "packed_ice", "rooted_dirt"}

    def _wall(self, x, y, z):
        n = self._name(x, y, z)
        return n not in self.NATURAL and not any(w in n for w in self.NOT_WALL)

    def _open(self, x, y, z):
        return self._name(x, y, z) in ("air", "cave_air")

    def hang(self, x, y, z, facing, variant, w, h):
        """Hangs painting {variant} ({w} x {h} blocks) facing {facing} with its anchor block at x, y, z."""
        data, *_ = self.FACING[facing]
        nbt = compound(tag(8, "id", string("minecraft:painting")), tag(8, "variant", string(variant)),
                       tag(1, "facing", bytes([data])), tag(3, "TileX", struct.pack(">i", x)),
                       tag(3, "TileY", struct.pack(">i", y)), tag(3, "TileZ", struct.pack(">i", z)))
        self.entities.append((x + 0.5, y + 0.5, z + 0.5, nbt))

    def hang_paintings(self, paintings, seed, spacing=7, inside=6, y_range=None):
        """Finds bare stretches of indoor wall and hangs each of {paintings} ((variant, w, h), ...) on one, eye-high above
        a floor, at least {spacing} blocks apart. A wall counts as indoor when there is a ceiling within {inside} blocks
        above the painting. Returns the anchors used."""
        rng = Random(seed)
        # every open block standing against a wall, with the way it faces out of that wall
        cells = []
        for (wx, wy, wz) in sorted(self.blocks):
            if (y_range and not y_range[0] <= wy <= y_range[1]) or not self._wall(wx, wy, wz):
                continue
            for facing, (_, fx, fz, _) in self.FACING.items():
                if self._open(wx + fx, wy, wz + fz):
                    cells.append((wx + fx, wy, wz + fz, facing))
        rng.shuffle(cells)
        used, taken = [], set()
        for variant, w, h in paintings:
            spot = None
            for (x, y, z, face) in cells:
                for facing, (_, fx, fz, _) in ((face, self.FACING[face]),):
                    # an even-sized painting grows towards the counter-clockwise side of the way it faces
                    rx, rz = {"south": (1, 0), "north": (-1, 0), "west": (0, 1), "east": (0, -1)}[facing]
                    lo_u, hi_u = -((w - 1) // 2), w // 2
                    lo_v, hi_v = -((h - 1) // 2), h // 2
                    bottom = y + lo_v
                    # eye-high: one open block between the floor and the painting's lower edge
                    below = self._name(x, bottom - 2, z)
                    if not (self._open(x, bottom - 1, z) and (self._wall(x, bottom - 2, z) or "carpet" in below)):
                        continue
                    ok = True
                    for u in range(lo_u, hi_u + 1):
                        for v in range(lo_v, hi_v + 1):
                            cx, cy, cz = x + rx * u, y + v, z + rz * u
                            if (cx, cy, cz) in taken or not self._open(cx, cy, cz) or not self._wall(cx - fx, cy, cz - fz) \
                                    or not self._open(cx + fx, cy, cz + fz):
                                ok = False
                                break
                        if not ok:
                            break
                    if not ok:
                        continue
                    top = y + hi_v
                    if not any(self._wall(x, top + k, z) for k in range(1, inside + 1)):
                        continue
                    if any((x - ux) ** 2 + (z - uz) ** 2 + (y - uy) ** 2 < spacing ** 2 for ux, uy, uz in used):
                        continue
                    spot = (x, y, z, facing, rx, rz, lo_u, hi_u, lo_v, hi_v)
                    break
                if spot:
                    break
            if not spot:
                continue
            x, y, z, facing, rx, rz, lo_u, hi_u, lo_v, hi_v = spot
            for u in range(lo_u, hi_u + 1):
                for v in range(lo_v, hi_v + 1):
                    taken.add((x + rx * u, y + v, z + rz * u))
            used.append((x, y, z))
            self.hang(x, y, z, facing, variant, w, h)
        return used


def fuyuki():
    m = Location("fuyuki_city", 256, 224, 4, 19)
    m.base("dirt", "grass_block")
    # Unchanged river axis across the downtown and residential banks.
    for z in range(m.depth):
        for x in range(53, 70):
            m.block(x, 0, z, "gravel")
            m.box(x, 1, z, x, 3, z, "water")
            m.block(x, 4, z, "air")
        for x in (52, 70):
            m.box(x, 0, z, x, 4, z, "stone_bricks")
        for x in (50, 51, 71, 72):
            m.block(x, 4, z, "stone")

    m.boulevard(5, 47, 122, 55)
    m.boulevard(75, 20, 83, 103)
    m.boulevard(28, 35, 35, 103)
    m.boulevard(78, 78, 126, 84)
    for x in range(51, 72):
        m.box(x, 5, 47, x, 5, 55, "gray_concrete")
        m.block(x, 5, 51, "yellow_concrete" if x % 6 < 3 else "gray_concrete")
        for z in (47, 55):
            m.block(x, 5, z, "smooth_stone")
            m.block(x, 6, z, "orange_concrete")
            m.block(x, 7, z, "iron_bars")
        # Reopen the river below the central span.
        if 53 <= x <= 69:
            m.box(x, 4, 47, x, 4, 55, "air")
    for z in (47, 55):
        for x in (51, 61, 71):
            m.box(x, 6, z, x, 12, z, "red_terracotta")
        m.line((51, 7, z), (61, 12, z), "orange_concrete")
        m.line((61, 12, z), (71, 7, z), "orange_concrete")
        m.line((51, 12, z), (61, 7, z), "red_terracotta")
        m.line((61, 7, z), (71, 12, z), "red_terracotta")
    for x in (50, 72):
        m.box(x, 5, 48, x, 5, 54, "smooth_stone_stairs", facing="east" if x == 50 else "west")
    m.sign(47, 5, 56, "冬木大橋", "Fuyuki Bridge")
    m.sign(73, 5, 46, "未遠川", "Mion River", "8")

    # The west bank slopes toward Ryuudou Temple. Gardens have walkable gates.
    for z in range(2, 30):
        for x in range(2, 29):
            h = min(6, 1 + min(x - 1, 29 - x, z - 1, 30 - z) // 2)
            m.box(x, 5, z, x, 4 + h, z, "stone" if h == 1 else "grass_block")
    m.box(9, 5, 8, 23, 10, 20, "stone_bricks")
    m.hall(10, 8, 22, 19, 5, "dark_oak_planks", "deepslate_tiles", y=10, gabled=True)
    for z in range(20, 32):
        rise = 10 - (z - 20) // 2
        m.box(14, 5, z, 18, rise, z, "stone_bricks")
        m.box(14, rise + 1, z, 18, 11, z, "air")
    for x in (13, 19):
        m.box(x, 8, 24, x, 13, 24, "dark_oak_log")
    m.box(12, 14, 23, 20, 14, 25, "deepslate_tiles")
    m.surface(15, 30, 17, 46, "cobblestone")
    m.sign(17, 5, 34, "柳洞寺", "Ryuudou Temple")
    m.block(16, 11, 17, "grailwar:leyline_anchor")

    m.hall(7, 63, 25, 78, 5, "white_terracotta", "dark_oak_planks", gabled=True)
    m.hall(9, 80, 17, 88, 4, "spruce_planks", "deepslate_tiles", gabled=True)
    m.surface(16, 79, 16, 91, "stone")
    m.sign(18, 5, 89, "衛宮邸", "Emiya Residence")
    for x in (6, 26):
        m.box(x, 5, 61, x, 6, 90, "white_terracotta")
    m.box(6, 5, 90, 14, 6, 90, "white_terracotta")
    m.box(18, 5, 90, 26, 6, 90, "white_terracotta")
    m.block(22, 5, 85, "grailwar:leyline_anchor")
    m.hall(37, 63, 48, 77, 9, "quartz_bricks", "gray_terracotta", "light_blue_stained_glass")
    m.sign(42, 5, 79, "穂群原学園", "Homurahara")
    m.surface(36, 80, 49, 98, "coarse_dirt")
    m.hall(37, 21, 46, 32, 8, "bricks", "dark_prismarine", gabled=True)
    m.sign(42, 5, 33, "遠坂邸", "Tohsaka Residence")
    m.hall(34, 6, 45, 16, 7, "mud_bricks", "deepslate_tiles", gabled=True)
    m.sign(39, 5, 17, "間桐邸", "Matou Residence")
    m.surface(6, 38, 27, 41, "andesite")
    for x, z, trim, top in ((6, 31, "stripped_spruce_log", "dark_oak_planks"), (16, 32, "bricks", "spruce_planks"),
                            (6, 58, "white_terracotta", "dark_prismarine"), (17, 58, "sandstone", "mangrove_planks")):
        m.hall(x, z, x + 7, z + 5, 4, trim, top, gabled=True)
    m.sign(9, 5, 40, "深山商店街", "Miyama Shops")
    for x, z in ((37, 87), (51, 59), (72, 32), (72, 72)):
        m.lamp(x, z, "stone_brick_wall")
    for x, z in ((5, 39), (25, 37), (43, 14), (43, 37), (3, 98), (21, 95), (47, 58)):
        m.tree(x, z)

    for x, z, w, d, height, brick in (
        (87, 23, 13, 15, 19, "smooth_quartz"), (108, 25, 12, 17, 23, "gray_concrete"),
        (89, 59, 15, 12, 15, "light_gray_concrete"), (108, 59, 13, 14, 17, "white_concrete"),
        (88, 89, 13, 12, 11, "bricks"),
    ):
        m.hall(x, z, x + w, z + d, height, brick, "polished_andesite", "light_blue_stained_glass")
    m.hall(108, 89, 122, 101, 8, "stone_bricks", "deepslate_tiles", "purple_stained_glass", gabled=True)
    m.box(113, 13, 88, 117, 23, 91, "stone_bricks")
    m.box(112, 23, 87, 118, 23, 92, "deepslate_tiles")
    m.box(114, 24, 89, 116, 28, 90, "polished_deepslate")
    m.box(113, 27, 89, 117, 27, 89, "iron_bars")
    m.sign(115, 5, 103, "冬木教会", "Fuyuki Church")
    m.block(115, 5, 96, "grailwar:leyline_anchor")
    m.sign(86, 5, 57, "新都", "Shinto")
    m.sign(24, 5, 57, "深山町", "Miyama")
    m.hall(96, 6, 119, 16, 7, "smooth_stone", "gray_concrete", "light_blue_stained_glass")
    m.sign(106, 5, 18, "新都駅", "Shinto Station")
    m.boulevard(82, 15, 95, 20)
    for x, z in ((11, 46), (27, 57), (49, 45), (73, 59), (84, 46), (106, 55), (125, 46), (85, 85)):
        m.lamp(x, z)

    for x1, z1, x2, z2 in (
        (28, 103, 35, 166), (3, 118, 49, 124), (3, 145, 49, 151),
        (75, 103, 83, 166), (122, 47, 190, 55), (122, 78, 190, 84),
        (126, 15, 134, 165), (153, 15, 161, 165), (79, 118, 177, 124), (79, 145, 177, 151),
    ):
        m.boulevard(x1, z1, x2, z2)
    for z in (108, 130, 155):
        for x, roof in ((6, "deepslate_tiles"), (18, "spruce_planks"), (39, "dark_prismarine")):
            m.hall(x, z, x + 8, z + 7, 5, "white_terracotta", roof, gabled=True)
            m.tree(x + 2, z + 9, kind="birch")
    for x, z, w, d, height, wall in (
        (88, 108, 13, 8, 12, "light_gray_concrete"), (105, 108, 14, 8, 9, "bricks"),
        (88, 129, 14, 12, 17, "white_concrete"), (108, 128, 13, 14, 25, "cyan_terracotta"),
        (138, 21, 11, 17, 25, "smooth_quartz"), (138, 59, 11, 14, 19, "gray_concrete"),
        (138, 91, 11, 17, 29, "white_concrete"), (138, 130, 11, 11, 15, "brown_terracotta"),
        (166, 26, 18, 15, 8, "bricks"), (166, 60, 18, 13, 8, "light_gray_concrete"),
        (166, 91, 18, 15, 9, "gray_concrete"), (164, 130, 11, 11, 12, "white_concrete"),
    ):
        m.hall(x, z, x + w, z + d, height, wall, "polished_andesite", "light_blue_stained_glass")
    m.surface(86, 154, 123, 167, "moss_block")
    m.surface(89, 157, 120, 158, "gravel")
    for x in (89, 98, 108, 119):
        m.tree(x, 162, kind="birch")
        m.lamp(x, 155)
    m.sign(91, 5, 159, "未遠川河畔公園", "Mion Riverside Park")
    m.sign(29, 5, 116, "深山町住宅街", "Miyama South")
    m.sign(162, 5, 55, "新都臨港地区", "Shinto Waterfront")
    m.box(188, 1, 19, 195, 3, 168, "water")
    m.box(188, 4, 19, 195, 4, 168, "air")
    m.box(187, 1, 19, 187, 4, 168, "stone_bricks")
    for z in (36, 68, 100, 136, 156):
        m.surface(184, z, 195, z + 3, "spruce_planks")
        for x in (188, 194):
            m.box(x, 1, z, x, 6, z, "dark_oak_log")
            m.block(x, 7, z, "lantern")
    for z in (71, 110, 141):
        m.box(180, 5, z, 180, 16, z, "yellow_terracotta")
        m.box(177, 16, z, 194, 16, z, "yellow_terracotta")
        m.box(192, 10, z, 192, 15, z, "chain")
    for z in (20, 43, 62, 86, 112, 127, 153, 165):
        for x in (74, 124, 162, 185):
            m.lamp(x, z)

    # Additional walkable blocks extend the existing road grid south and east.
    for road in ((28, 167, 35, 220), (3, 184, 49, 190), (3, 211, 49, 217),
                 (75, 167, 83, 220), (126, 166, 134, 220), (153, 166, 161, 220),
                 (75, 184, 248, 190), (75, 211, 248, 217),
                 (205, 20, 213, 220), (237, 20, 245, 220),
                 (196, 47, 250, 55), (196, 78, 250, 84),
                 (196, 118, 250, 124), (196, 145, 250, 151)):
        m.boulevard(*road)
    for z in (171, 195):
        for x, roof in ((6, "deepslate_tiles"), (18, "spruce_planks"), (39, "dark_prismarine")):
            m.hall(x, z, x + 8, z + 7, 5, "white_terracotta", roof, gabled=True)
            m.tree(x + 2, z + 9, kind="birch")
    for x, z, height, wall in ((88, 169, 13, "white_concrete"), (107, 169, 19, "gray_concrete"),
                               (88, 194, 16, "light_gray_concrete"), (108, 194, 23, "cyan_terracotta"),
                               (138, 170, 18, "smooth_quartz"), (165, 170, 13, "bricks"),
                               (138, 195, 21, "white_concrete"), (165, 195, 15, "brown_terracotta")):
        m.hall(x, z, x + 12, z + 10, height, wall, "polished_andesite", "light_blue_stained_glass")
    for z in (24, 60, 90, 130, 158, 171, 195):
        m.hall(216, z, 233, z + 10, 13 + (z % 3) * 4,
               "light_gray_concrete", "polished_andesite", "light_blue_stained_glass")
        m.lamp(214, z + 2)
    m.sign(39, 5, 181, "深山町南地区", "Miyama South")
    m.sign(135, 5, 183, "新都南地区", "Shinto South")
    m.sign(214, 5, 57, "新都東地区", "Shinto East")
    m.save()


def snowfield():
    m = Location("snowfield_city", 142, 124, 4, 31)
    m.base("terracotta", "smooth_sandstone")
    m.boulevard(16, 48, 125, 58)
    m.boulevard(63, 20, 73, 98)
    m.boulevard(62, 83, 137, 90)
    for x, z, w, d, h, wall, glass in (
        (29, 25, 11, 15, 19, "terracotta", "orange_stained_glass"),
        (45, 25, 14, 15, 26, "brown_terracotta", "orange_stained_glass"),
        (77, 22, 13, 19, 28, "gray_concrete", "light_blue_stained_glass"),
        (96, 28, 18, 13, 19, "smooth_quartz", "light_blue_stained_glass"),
        (28, 63, 12, 14, 11, "light_gray_concrete", "cyan_stained_glass"),
        (45, 62, 12, 14, 16, "smooth_quartz", "blue_stained_glass"),
        (80, 64, 24, 15, 12, "white_concrete", "cyan_stained_glass"),
    ):
        m.hall(x, z, x + w, z + d, h, wall, "smooth_stone", glass)
    m.sign(90, 5, 80, "スノーフィールド病院", "Hospital")
    m.box(82, 17, 78, 102, 17, 78, "white_concrete")
    m.box(91, 13, 79, 93, 15, 79, "white_concrete")
    m.block(92, 14, 79, "red_concrete")
    for x, y in ((91, 14), (93, 14), (92, 13), (92, 15)):
        m.block(x, y, 79, "red_concrete")
    m.block(92, 5, 74, "grailwar:leyline_anchor")
    m.hall(109, 61, 127, 76, 10, "polished_deepslate", "gray_concrete", "blue_stained_glass")
    m.box(110, 11, 76, 126, 11, 76, "blue_concrete")
    m.box(110, 13, 76, 126, 13, 76, "light_blue_stained_glass")
    m.sign(118, 5, 78, "警察署", "Police Department")
    m.block(118, 5, 69, "grailwar:leyline_anchor")
    for x, z in ((16, 46), (23, 61), (42, 45), (59, 61), (75, 45), (94, 61), (115, 44), (126, 60)):
        m.lamp(x, z, light="pearlescent_froglight")

    m.hall(83, 92, 103, 109, 10, "red_terracotta", "red_nether_bricks", "magenta_stained_glass")
    for x in range(84, 103):
        m.block(x, 13, 109, "ochre_froglight" if x % 3 else "pearlescent_froglight")
        m.block(x, 12, 110, "gold_block" if x % 2 else "red_nether_bricks")
    m.hall(107, 91, 125, 108, 17, "black_terracotta", "red_nether_bricks", "magenta_stained_glass")
    for x in range(85, 102, 4):
        m.box(x, 5, 106, x, 12, 106, "stripped_birch_log")
    m.sign(93, 5, 111, "カジノ街", "Casino Strip")
    m.block(93, 5, 100, "grailwar:leyline_anchor")
    for x, z in product(range(8, 26, 4), range(9, 42, 5)):
        m.tree(x + m.random.randint(-1, 1), z, kind="spruce")
    m.sign(20, 5, 44, "西の森", "Western Forest")
    m.block(17, 5, 19, "grailwar:leyline_anchor")
    for x, z in product(range(115, 141), range(6, 46)):
        if ((x - 133) / 16) ** 2 + ((z - 24) / 21) ** 2 < 1:
            m.block(x, 2, z, "clay")
            m.block(x, 3, z, "water")
            m.block(x, 4, z, "air")
    m.box(118, 4, 43, 139, 4, 44, "spruce_planks")
    m.sign(134, 5, 44, "東の湖沼地帯", "Eastern Wetlands")
    for x, z in product(range(27, 113), range(0, 17)):
        r = round(9 - z * 0.67 + 1.8 * math.sin(x / 5))
        if abs(x - 69) < 7 or r <= 0:
            continue
        m.box(x, 5, z, x, 4 + r, z, "red_sandstone" if (r + z) % 4 else "terracotta")
    m.sign(71, 5, 20, "北の渓谷", "Northern Canyon")
    for x, z in product(range(18, 59), range(87, 123)):
        dist = ((x - 39) / 22) ** 2 + ((z - 104) / 16) ** 2
        if dist >= 1:
            continue
        depth = 2 if dist < 0.45 else 1
        material = "smooth_basalt" if abs(z - 104) <= 1 and 22 < x < 55 else "red_sandstone"
        m.block(x, 4 - depth, z, material)
        m.box(x, 5 - depth, z, x, 4, z, "air")
    for x, z in product(range(3, 70), range(96, 124)):
        if 16 < x < 61 and z < 123:
            continue
        dune = int(max(0, 1.6 * math.sin(x * 0.12 + z * 0.19) + 1.25 * math.cos(z * 0.45)))
        if dune > 0:
            m.box(x, 5, z, x, 4 + dune, z, "sandstone")
    m.block(39, 3, 115, "grailwar:snowfield_marker", facing="north")
    m.sign(37, 4, 116, "南の砂漠", "Desert Scar")
    m.save()


def park():
    m = Location("misaki_amusement_park", 116, 118, 2, 79)
    m.base("stone", "deepslate_bricks")
    m.box(14, 3, 20, 52, 9, 48, "air")
    m.surface(14, 15, 52, 48, "polished_deepslate")
    for x, z in product(range(15, 53, 5), range(21, 48, 5)):
        m.block(x, 2, z, "polished_andesite")
    for x in (5, 60):
        m.box(x, 3, 5, x, 4, 54, "polished_blackstone_brick_wall")
    for x, z in ((11, 28), (11, 41), (22, 50), (44, 50), (54, 42), (54, 28), (31, 9)):
        m.lamp(x, z, "stone_brick_wall", "ochre_froglight")
    m.hall(6, 32, 10, 38, 4, "dark_oak_planks", "dark_prismarine", "orange_stained_glass")
    m.hall(55, 32, 59, 38, 4, "dark_oak_planks", "dark_prismarine", "orange_stained_glass")
    for dx, dz in product(range(-7, 8), repeat=2):
        radius = math.hypot(dx, dz)
        if radius <= 7.25:
            m.block(18 + dx, 3, 15 + dz, "dark_oak_planks" if radius < 6 else "red_terracotta")
            m.block(18 + dx, 5 + round((7.25 - radius) * 0.53), 15 + dz,
                    "ochre_froglight" if 6 < radius and (dx + dz) % 3 == 0 else
                    "red_terracotta" if (dx > 0) == (dz > 0) else "white_terracotta")
    for x, z in ((13, 12), (15, 19), (21, 11), (23, 18)):
        m.box(x, 4, z, x, 6, z, "spruce_fence")
    m.box(18, 4, 15, 18, 8, 15, "gold_block")
    m.block(18, 9, 15, "ochre_froglight")
    # Ferris wheel. Two continuous rims, spokes, trusses, and colored gondolas.
    cx, cy, cz, radius = 46, 14, 13, 10
    for layer in (cz, cz + 2):
        rim = [(round(cx + math.cos(i * math.tau / 48) * radius),
                round(cy + math.sin(i * math.tau / 48) * radius), layer) for i in range(48)]
        for i, point in enumerate(rim):
            m.line(point, rim[(i + 1) % len(rim)], "dark_prismarine" if layer == cz else "yellow_stained_glass")
            if i % 4 == 0:
                m.line((cx, cy, layer), point, "waxed_oxidized_copper" if layer == cz else "white_stained_glass")
                m.block(*point, "sea_lantern" if layer == cz else "ochre_froglight")
                if layer == cz + 2 and point[1] > 4:
                    m.block(point[0], point[1] - 1, layer + 1, ("red_concrete", "yellow_concrete", "cyan_concrete")[i // 4 % 3])
        for x in (39, 53):
            m.line((x, 3, layer), (cx, cy, layer), "gray_concrete")
    for point in rim:
        if (point[0] + point[1]) % 3 == 0:
            m.block(*point, "ochre_froglight")
    m.box(cx - 1, cy - 1, cz + 3, cx + 1, cy + 1, cz + 3, "ochre_froglight")
    track = [(6, 6, 7), (15, 11, 7), (24, 11, 5), (32, 17, 5),
             (42, 9, 4), (55, 8, 4), (59, 8, 16), (59, 11, 26)]
    for a, b in zip(track, track[1:]):
        m.line(a, b, "waxed_copper_block")
        m.line((a[0], a[1] + 1, a[2]), (b[0], b[1] + 1, b[2]), "iron_bars")
    for x, y, z in track:
        m.box(x, 3, z, x, y - 1, z, "polished_deepslate_wall")
    m.surface(25, 52, 40, 84, "andesite")
    m.sign(30, 3, 54, "三咲の遊園地", "Misaki Amusement Park")
    m.block(33, 3, 42, "grailwar:park_marker", facing="north")
    m.sign(32, 3, 43, "遊園地の残響", "Start encounter")
    m.box(37, 3, 58, 56, 10, 81, "air")
    m.hall(37, 58, 56, 81, 7, "blue_terracotta", "polished_deepslate", "light_blue_stained_glass", storeys=False)
    for x in (39, 54):
        for z in range(60, 80, 4):
            m.box(x, 3, z, x, 6, z + 2, "light_blue_stained_glass")
            m.block(x, 7, z + 1, "sea_lantern")
    for x, z in ((41, 69), (53, 64), (52, 75)):
        m.box(x, 3, z, x + 1, 6, z, "gray_stained_glass")
    m.surface(39, 82, 48, 84, "andesite")
    m.sign(48, 3, 83, "ミラーハウス", "Mirror House")
    m.block(46, 3, 77, "grailwar:mirror_marker", facing="north")
    for x1, z1, x2, z2 in ((58, 28, 111, 32), (31, 53, 109, 56), (64, 29, 69, 113), (38, 89, 105, 93),
                            (39, 84, 43, 98), (93, 31, 97, 106)):
        m.surface(x1, z1, x2, z2, "polished_andesite")
    for z in (25, 40, 52, 66, 79, 95, 110):
        for x in (63, 71, 92, 99):
            m.lamp(x, z, "polished_blackstone_brick_wall", "ochre_froglight")
    # The elevated coaster loops around the eastern rides.
    coaster = [(73, 4, 26), (73, 11, 15), (82, 21, 8), (99, 24, 8), (109, 15, 15),
               (110, 6, 34), (101, 9, 48), (108, 15, 72), (108, 11, 94),
               (98, 5, 105), (78, 7, 105), (75, 18, 80), (76, 16, 62), (73, 4, 43), (73, 4, 26)]
    for a, b in zip(coaster, coaster[1:]):
        for dz in (0, 1):
            m.line((a[0], a[1], a[2] + dz), (b[0], b[1], b[2] + dz), "waxed_copper_block")
        m.line((a[0], a[1] + 1, a[2]), (b[0], b[1] + 1, b[2]), "iron_bars")
    for x, y, z in coaster[:-1]:
        m.box(x, 3, z, x, y - 1, z, "polished_deepslate_wall")
        m.box(x, 3, z + 1, x, y - 1, z + 1, "polished_deepslate_wall")
        m.block(x, y + 1, z + 1, "ochre_froglight")
    # Pendulum ride with a colored gondola and a bumper car pavilion.
    for x in (85, 103):
        for z in (35, 46):
            m.line((x, 3, z), (x, 16, 41), "blue_terracotta")
    m.box(85, 16, 41, 103, 16, 41, "waxed_cut_copper")
    m.line((94, 15, 41), (94, 8, 45), "iron_block")
    m.box(91, 7, 44, 97, 7, 47, "red_concrete")
    for x in range(91, 98, 2):
        m.block(x, 8, 47, "ochre_froglight")
    m.hall(76, 66, 91, 85, 7, "red_terracotta", "dark_prismarine", "orange_stained_glass", storeys=False)
    for x, z, color in ((79, 70, "cyan"), (83, 80, "yellow"), (87, 74, "red"), (87, 81, "lime")):
        m.box(x, 3, z, x + 1, 3, z + 2, f"{color}_concrete")
        m.block(x, 4, z + 1, "polished_blackstone_stairs", facing="north")
    m.hall(45, 98, 59, 111, 5, "spruce_planks", "red_terracotta", "orange_stained_glass", gabled=True)
    m.sign(74, 3, 29, "コースター", "Roller Coaster")
    m.sign(90, 3, 48, "振り子塔", "Pendulum")
    m.sign(84, 3, 87, "バンパーカー", "Bumper Cars")
    for x, z in ((22, 57), (24, 68), (20, 98), (34, 105), (57, 98), (62, 111), (72, 110), (106, 110)):
        m.surface(x - 2, z - 2, x + 2, z + 2, "moss_block")
        m.tree(x, z, kind="spruce")
    m.save()


def workshop():
    m = Location("misaki_puppet_workshop", 46, 38, 2, 42)
    m.base("deepslate", "polished_deepslate")
    m.box(4, 3, 4, 41, 9, 31, "air")
    m.hall(3, 3, 42, 32, 8, "deepslate_bricks", "deepslate_tiles", "gray_stained_glass", storeys=False)
    m.box(5, 2, 5, 40, 2, 30, "dark_oak_planks")
    for x in (7, 37):
        m.box(x, 3, 5, x, 9, 29, "polished_blackstone_brick_wall")
        for z in (6, 11, 16, 21, 26):
            m.block(x, 5, z, "ochre_froglight")
            m.block(x + (1 if x == 7 else -1), 4, z, "bookshelf")
            m.block(x + (1 if x == 7 else -1), 3, z, "crafting_table")
    m.surface(13, 7, 32, 27, "polished_deepslate")
    for z in (8, 16, 24):
        m.box(8, 9, z, 36, 9, z, "dark_oak_log", axis="x")
        for x in (14, 29):
            m.block(x, 8, z, "chain")
            m.block(x, 7, z, "lantern", hanging="true")
    for x, z in ((15, 10), (30, 10), (15, 22), (30, 22)):
        m.block(x, 3, z, "light", level="12")
    for x, z in ((17, 15), (22, 12), (27, 15)):
        m.block(x, 2, z, "cut_copper")
    m.block(22, 3, 23, "grailwar:workshop_marker", facing="north")
    m.sign(20, 3, 25, "橙子の工房", "Puppet Workshop")
    m.save()


def fuyuki_observatory():
    m = Location("fuyuki_observatory", 35, 35, 3, 71)
    m.base("stone", "grass_block")
    m.surface(7, 7, 27, 27, "stone_bricks")
    for x in (7, 27):
        for z in (7, 27):
            m.box(x, 4, z, x, 8, z, "stone_brick_wall")
            m.block(x, 9, z, "lantern", hanging="false")
    for x in range(10, 25):
        for z in range(10, 25):
            d = (x - 17) ** 2 + (z - 17) ** 2
            if 30 <= d <= 48:
                m.block(x, 3, z, "polished_andesite")
            elif d < 30:
                m.block(x, 3, z, "smooth_stone")
    m.block(17, 4, 17, "grailwar:leyline_anchor")
    m.hall(3, 2, 12, 10, 5, "stone_bricks", "deepslate_tiles", gabled=True)
    m.box(6, 4, 4, 6, 5, 4, "bookshelf")
    m.block(9, 4, 5, "lectern", facing="south", has_book="false", powered="false")
    m.surface(16, 27, 18, 34, "cobblestone")
    m.sign(18, 4, 28, "霊脈観測所", "Leyline Observatory")
    for x, z in ((3, 15), (3, 29), (30, 4), (30, 30)):
        m.tree(x, z)
    m.save()


def snowfield_church():
    m = Location("snowfield_church", 38, 43, 3, 73)
    m.base("sandstone", "sand")
    m.surface(5, 7, 32, 37, "smooth_sandstone")
    m.hall(8, 8, 29, 33, 10, "smooth_sandstone", "cut_sandstone", "blue_stained_glass", gabled=True, storeys=False)
    m.box(17, 4, 33, 20, 7, 33, "air")
    m.surface(18, 34, 19, 42, "sandstone")
    for z in (12, 16, 20, 24):
        m.box(11, 4, z, 15, 4, z, "spruce_stairs", facing="north")
        m.box(22, 4, z, 26, 4, z, "spruce_stairs", facing="north")
    m.box(16, 4, 10, 21, 4, 12, "polished_andesite")
    m.block(18, 5, 10, "lectern", facing="south", has_book="false", powered="false")
    for x in (9, 28):
        m.box(x, 4, 31, x, 16, 31, "cut_sandstone")
        m.block(x, 17, 31, "sea_lantern")
    m.sign(21, 4, 36, "中央教会", "Central Church")
    m.save()


def misaki_worldgen():
    from gen_mahoyo_assets import write_json

    data = ROOT / "data/grailwar"
    names = ("misaki_amusement_park", "misaki_puppet_workshop", "fuyuki_observatory")
    for name in names:
        write_json(data / f"worldgen/structure/{name}.json", {
            "type": "minecraft:jigsaw", "biomes": "#grailwar:has_structure/misaki_locations",
            "step": "surface_structures", "spawn_overrides": {}, "terrain_adaptation": "beard_thin",
            "start_pool": f"grailwar:{name}", "size": 1, "start_height": {"absolute": -2},
            "project_start_to_heightmap": "WORLD_SURFACE_WG",
            "max_distance_from_center": 82 if name == "misaki_amusement_park" else 56,
            "use_expansion_hack": False,
        })
        write_json(data / f"worldgen/template_pool/{name}.json", {"fallback": "minecraft:empty", "elements": [{
            "weight": 1, "element": {"element_type": "minecraft:single_pool_element", "projection": "rigid",
                                      "location": f"grailwar:{name}", "processors": "minecraft:empty"},
        }]})
    write_json(data / "worldgen/structure_set/misaki_locations.json", {
        "structures": [{"structure": f"grailwar:{name}", "weight": 1} for name in names],
        "placement": {"type": "minecraft:random_spread", "salt": 80369829, "spacing": 45, "separation": 16},
    })
    write_json(data / "tags/worldgen/biome/has_structure/misaki_locations.json", {
        "values": ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow"],
    })
    write_json(data / "worldgen/structure/snowfield_church.json", {
        "type": "minecraft:jigsaw", "biomes": "#grailwar:has_structure/snowfield_church",
        "step": "surface_structures", "spawn_overrides": {}, "terrain_adaptation": "beard_thin",
        "start_pool": "grailwar:snowfield_church", "size": 1, "start_height": {"absolute": -3},
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "max_distance_from_center": 48, "use_expansion_hack": False,
    })
    write_json(data / "worldgen/template_pool/snowfield_church.json", {
        "fallback": "minecraft:empty", "elements": [{
            "weight": 1, "element": {"element_type": "minecraft:single_pool_element", "projection": "rigid",
                                      "location": "grailwar:snowfield_church", "processors": "minecraft:empty"},
        }],
    })
    write_json(data / "worldgen/structure_set/snowfield_church.json", {
        "structures": [{"structure": "grailwar:snowfield_church", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "salt": 80369831, "spacing": 38, "separation": 15},
    })
    write_json(data / "tags/worldgen/biome/has_structure/snowfield_church.json", {
        "values": ["minecraft:desert", "minecraft:badlands", "minecraft:wooded_badlands"],
    })
    write_json(data / "recipe/leyline_anchor.json", {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" A ", "DCD", "DDD"],
        "key": {"A": {"item": "minecraft:amethyst_shard"}, "D": {"item": "minecraft:polished_deepslate"},
                "C": {"item": "minecraft:copper_ingot"}},
        "result": {"id": "grailwar:leyline_anchor", "count": 1},
    })


if __name__ == "__main__":
    # Fuyuki City and Snowfield are now tiled districts from tools/gen_cities.py; fuyuki() and snowfield() are kept
    # only for reference.
    for location in (park, workshop, fuyuki_observatory, snowfield_church):
        location()
    misaki_worldgen()
