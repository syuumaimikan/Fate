"""Large tiled districts for /grailwar district: Fuyuki and Snowfield.

Run: python tools/gen_cities.py [fuyuki|snowfield] [--preview <png>] [--no-write]
Writes data/grailwar/structure/<district>/t_<x>_<z>.nbt plus data/grailwar/districts/<district>.json.
The geography follows the existing district (river between Miyama and Shinto, the red arch bridge, the
mountain temple, the hill church and the harbour); every building design here is original.
1 block is about 1 m; the city is compressed in plan but buildings are close to real size.
"""
import math
import sys
from random import Random

import numpy as np

from citylib import (AIR, VOID, Grid, View, bench, blob, box_walls, bus, car, conifer, container, corner_posts, door,
                     flat_roof, full, gable, hedge, hip, interior_lights, irimoya, lamp_post, leaf, light, log, pine,
                     preview, pyramid, sakura, slab, slabs, stair, stairs, stone_lantern, street_light, tree,
                     utility_pole, vending, windows, bush)

W, D, H, G = 640, 576, 150, 10
Y = G + 1


# ============================================================================================ roads
PROFILES = {
    # S sidewalk, C carriageway, M median; per-offset markings are added in paint()
    "arterial": "SSSSCCCCCCMMCCCCCCSSSS",
    "main": "SSSCCCCCCCCSSS",
    "local": "CCCCCC",
    "alley": "CCCC",
    "deck": "SSSSCCCCCCCCCCCCCCSSSS",
}


class Roads:
    def __init__(self, g, style="jp"):
        """style "jp" paints Japanese white markings; "us" adds yellow centre and median lines."""
        self.g = g
        self.style = style
        self.items = []
        self.cw = np.zeros((g.W, g.D), np.int8)
        self.sw = np.zeros((g.W, g.D), bool)
        self.med = np.zeros((g.W, g.D), bool)
        self.mark = np.zeros((g.W, g.D), np.int32)
        self.kind = np.zeros((g.W, g.D), np.int8)

    def add(self, x1, z1, x2, z2, kind):
        along_x = (x2 - x1) >= (z2 - z1)
        profile = PROFILES[kind]
        width = (z2 - z1 + 1) if along_x else (x2 - x1 + 1)
        assert width == len(profile), (kind, x1, z1, x2, z2, width)
        self.items.append((x1, z1, x2, z2, kind, along_x))
        g = self.g
        level = {"alley": 1, "local": 2, "main": 3, "arterial": 4, "deck": 4}[kind]
        for i, code in enumerate(profile):
            if along_x:
                sl = (slice(x1, x2 + 1), z1 + i)
            else:
                sl = (x1 + i, slice(z1, z2 + 1))
            if code == "C":
                self.cw[sl] += 1
            elif code == "S":
                self.sw[sl] = True
            elif code == "M":
                self.med[sl] = True
            self.kind[sl] = np.maximum(self.kind[sl], level)
        # lane markings
        white, yellow = g.s("white_concrete"), g.s("yellow_concrete")
        length = (x2 - x1 + 1) if along_x else (z2 - z1 + 1)
        lines = {"arterial": [(4, white, 0), (17, white, 0), (7, white, 1), (14, white, 1)],
                 "main": [(7, white, 1)], "local": [(1, white, 0), (4, white, 0)], "alley": [], "deck": [(11, yellow, 0)]}
        if self.style == "us":
            lines = {"arterial": [(4, white, 0), (17, white, 0), (7, white, 1), (14, white, 1), (9, yellow, 0),
                                  (12, yellow, 0)],
                     "main": [(6, yellow, 0), (7, yellow, 0)], "local": [], "alley": [],
                     "deck": [(10, yellow, 0), (11, yellow, 0)]}
        for offset, block, dashed in lines[kind]:
            for t in range(length):
                if dashed and (t // 3) % 2:
                    continue
                if along_x:
                    self.mark[x1 + t, z1 + offset] = block
                else:
                    self.mark[x1 + offset, z1 + t] = block

    def paint(self):
        g, rng = self.g, Random(5)
        y = g.G
        asphalt, patch = g.s("gray_concrete"), g.s("gray_concrete_powder")
        noise = np.array([[rng.random() for _ in range(g.D)] for _ in range(g.W)])
        surface = g.a[:, y, :]
        carriage = self.cw > 0
        surface[carriage] = np.where(noise[carriage] < 0.07, patch, asphalt)
        single = (self.cw == 1) & (self.mark > 0)
        surface[single] = self.mark[single]
        side = self.sw & ~carriage
        surface[side] = g.s("polished_andesite")
        median = self.med & ~carriage
        surface[median] = g.s("grass_block")
        g.a[:, y + 1, :][median] = g.s("oak_leaves", persistent="true", distance="1", waterlogged="false")
        # curbs and tactile paving lines on sidewalks
        for (x1, z1, x2, z2, kind, along_x) in self.items:
            prof = PROFILES[kind]
            for i, code in enumerate(prof):
                if code != "S":
                    continue
                near_road = (i + 1 < len(prof) and prof[i + 1] == "C") or (i > 0 and prof[i - 1] == "C")
                tactile = kind in ("arterial", "deck") and i in (1, len(prof) - 2)
                block = "smooth_stone" if near_road else ("yellow_terracotta" if tactile else None)
                if kind == "arterial" and not near_road and not tactile:
                    block = "polished_granite"
                if block is None:
                    continue
                cells = (slice(x1, x2 + 1), z1 + i) if along_x else (x1 + i, slice(z1, z2 + 1))
                mask = np.zeros((g.W, g.D), bool)
                mask[cells] = True
                mask &= side
                surface[mask] = g.s(block)
        # crossings: plain asphalt inside, zebra stripes on each approach of main/arterial roads
        majors = [r for r in self.items if r[4] in ("main", "arterial")]
        for a in majors:
            for b in majors:
                if a is b or a[5] == b[5]:
                    continue
                ox1, oz1 = max(a[0], b[0]), max(a[1], b[1])
                ox2, oz2 = min(a[2], b[2]), min(a[3], b[3])
                if ox1 > ox2 or oz1 > oz2:
                    continue
                # zebra across road a just outside the overlap
                prof = PROFILES[a[4]]
                cw_offsets = [i for i, c in enumerate(prof) if c in "CM"]
                for side_x in ((ox1 - 5, ox1 - 2), (ox2 + 2, ox2 + 5)) if a[5] else ((oz1 - 5, oz1 - 2), (oz2 + 2, oz2 + 5)):
                    for t in range(side_x[0], side_x[1] + 1):
                        for i in cw_offsets:
                            if a[5]:
                                x, z = t, a[1] + i
                            else:
                                x, z = a[0] + i, t
                            if 0 <= x < g.W and 0 <= z < g.D:
                                surface[x, z] = g.s("white_concrete") if i % 2 == 0 else asphalt
                                g.a[x, y + 1, z] = VOID
                # stop line
                for i in cw_offsets:
                    for t in ((ox1 - 7,) if a[5] else (oz1 - 7,)) + ((ox2 + 7,) if a[5] else (oz2 + 7,)):
                        x, z = (t, a[1] + i) if a[5] else (a[0] + i, t)
                        if 0 <= x < g.W and 0 <= z < g.D and self.cw[x, z] == 1:
                            surface[x, z] = g.s("white_concrete")
        self.surface_done = True

    def furniture(self, avoid):
        """Street lights, trees and signals along the sidewalks."""
        g, y = self.g, self.g.G + 1
        for (x1, z1, x2, z2, kind, along_x) in self.items:
            prof = PROFILES[kind]
            length = (x2 - x1 + 1) if along_x else (z2 - z1 + 1)
            if kind in ("arterial", "main", "deck"):
                # pole on the curb row, arm over the carriageway
                curbs = [i for i, c in enumerate(prof) if c == "S" and ((i + 1 < len(prof) and prof[i + 1] == "C")
                                                                          or (i > 0 and prof[i - 1] == "C"))]
                for ci, i in enumerate(curbs):
                    toward = 1 if i + 1 < len(prof) and prof[i + 1] == "C" else -1
                    for t in range(6 + ci * 8, length - 3, 16):
                        x, z = (x1 + t, z1 + i) if along_x else (x1 + i, z1 + t)
                        if self.cw[x, z] or not self.sw[x, z] or avoid(x, z) or g.a[x, y, z] != VOID:
                            continue
                        facing = ("south" if toward > 0 else "north") if along_x else ("east" if toward > 0 else "west")
                        street_light(g, x, z, y, facing, h=7 if kind == "arterial" else 6, reach=2)
                    # street trees in pits a few blocks off the lights
                    if kind == "arterial":
                        tree_i = i - 2 * toward
                        for t in range(14 + ci * 8, length - 3, 16):
                            x, z = (x1 + t, z1 + tree_i) if along_x else (x1 + tree_i, z1 + t)
                            if 0 <= x < g.W and 0 <= z < g.D and self.sw[x, z] and not self.cw[x, z] \
                                    and not avoid(x, z) and g.a[x, y, z] == VOID:
                                g.set(x, g.G, z, "grass_block")
                                tree(g, x, z, y, "birch", Random(x * 7 + z), 0.8)
            elif kind == "local":
                for t in range(5, length - 2, 15):
                    x, z = (x1 + t, z1) if along_x else (x1, z1 + t)
                    # utility poles stand just outside the road on the lot edge if it is free
                    px, pz = (x, z - 1) if along_x else (x - 1, z)
                    if 0 <= px < g.W and 0 <= pz < g.D and not self.cw[px, pz] and g.a[px, y, pz] == VOID \
                            and not avoid(px, pz):
                        utility_pole(g, px, pz, y, "x" if along_x else "z")


# ============================================================================================ water
def river(g, x0=292):
    """Mion river channel 72 wide: promenade, grass slope, low terrace, revetment, water."""
    a, s = g.a, g.s
    grass, path, wall = s("grass_block"), s("gravel"), s("stone_bricks")
    water, bed, sand = s("water", level=0), s("gravel"), s("sand")
    rng = Random(8)
    for z in range(g.D):
        for i in range(72):
            x = x0 + i
            j = min(i, 71 - i)  # distance from the outer edge
            a[x, :G + 1, z] = VOID
            if j <= 2:
                a[x, G, z] = path
            elif j <= 6:
                drop = 1 if j <= 4 else 2
                a[x, G - drop, z] = grass
                a[x, G - drop + 1:G + 1, z] = AIR
            elif j <= 12:
                a[x, G - 2, z] = path if j in (9, 10) else grass
                a[x, G - 1:G + 1, z] = AIR
            elif j == 13:
                a[x, G - 8:G - 1, z] = wall
                a[x, G - 1:G + 1, z] = AIR
            else:
                a[x, G - 8, z] = sand if rng.random() < 0.3 else bed
                a[x, G - 7:G - 2, z] = water
                a[x, G - 2:G + 1, z] = AIR
    # weirs at the district edge keep the river inside the placed area
    for z in (0, g.D - 1):
        a[x0 + 13:x0 + 59, G - 8:G - 2, z] = wall
    # cherry trees and lamps along both promenades
    for z in range(4, g.D - 4, 9):
        for x in (x0 + 1, x0 + 70):
            if a[x, G + 1, z] == VOID:
                sakura(g, x, z, G + 1, Random(x + z * 31), 0.9)
    for z in range(8, g.D - 4, 18):
        for x in (x0 + 2, x0 + 69):
            lamp_post(g, x, z, G + 1, 3, "lantern")
    # low terrace benches
    for z in range(20, g.D - 10, 36):
        bench(g, x0 + 8, z, G - 1, "west", 2, "z")
        bench(g, x0 + 63, z, G - 1, "east", 2, "z")
    g.mark("mion_river", x0 + 10, G - 1, 300)


def sea(g, x0=600):
    a, s = g.a, g.s
    water, sand, wall, edge = s("water", level=0), s("sand"), s("stone_bricks"), s("smooth_stone")
    a[x0:, :G + 1, :] = VOID
    a[x0:, G - 10, :] = sand
    a[x0:, G - 9:G - 1, :] = water
    a[x0:, G - 1:G + 1, :] = AIR
    a[x0, G - 10:G + 1, :] = wall
    a[x0, G, :] = edge
    a[x0 + 1:, G - 9:G - 1, 0] = wall
    a[x0 + 1:, G - 9:G - 1, g.D - 1] = wall
    a[g.W - 1, G - 9:G - 1, :] = wall


# ============================================================================================ terrain
def mountain(g):
    """Mount Enzou: noisy hill with a flat temple terrace cut into its south face."""
    cx, cz, rx, rz, peak = 95, 84, 92, 84, 58
    px1, pz1, px2, pz2, ph = 58, 92, 132, 140, 30
    rng = Random(3)
    phases = [(rng.random() * 6.28, rng.random() * 6.28, 0.03 + rng.random() * 0.05) for _ in range(5)]
    heights = np.zeros((g.W, g.D), np.int32)
    for x in range(0, 200):
        for z in range(0, 190):
            r = math.hypot((x - cx) / rx, (z - cz) / rz)
            if r >= 1:
                continue
            h0 = peak * (1 - r) ** 1.25
            h0 += sum(2.2 * math.sin(x * f + p) * math.cos(z * f * 1.3 + q) for p, q, f in phases) * (1 - r)
            dx = max(px1 - x, 0, x - px2)
            dz = max(pz1 - z, 0, z - pz2)
            d = math.hypot(dx, dz)
            h = ph + max(-1.25 * d, min(h0 - ph, 0.9 * d))
            h = max(0, min(h, h0 + 30))
            if r > 0.88:
                h = min(h, h0)
            heights[x, z] = int(round(h))
    for x in range(0, 200):
        for z in range(0, 190):
            h = heights[x, z]
            if h <= 0:
                continue
            neighbours = [heights[x + dx, z + dz] for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                          if 0 <= x + dx < g.W and 0 <= z + dz < g.D]
            steep = h - min(neighbours) >= 3
            top = "stone" if steep and rng.random() < 0.7 else ("coarse_dirt" if rng.random() < 0.05 else "grass_block")
            g.raise_column(x, z, h, top)
    g.heights = heights
    return (px1, pz1, px2, pz2, G + ph)


def forest(g, x1, z1, x2, z2, density, rng, avoid, kinds=("oak", "spruce", "birch", "oak", "dark_oak")):
    for x in range(x1, x2 + 1, 3):
        for z in range(z1, z2 + 1, 3):
            if rng.random() > density:
                continue
            xx, zz = x + rng.randint(-1, 1), z + rng.randint(-1, 1)
            if not (0 <= xx < g.W and 0 <= zz < g.D) or avoid(xx, zz):
                continue
            top = g.top[xx, zz]
            if g.name(xx, top, zz) != "minecraft:grass_block" or g.a[xx, top + 1, zz] != VOID:
                continue
            kind = rng.choice(kinds)
            if kind == "spruce":
                conifer(g, xx, zz, top + 1, rng)
            elif kind == "maple":
                h = rng.randint(4, 5)
                g.fill(xx, top + 1, zz, xx, top + h, zz, "dark_oak_log", axis="y")
                for dx in range(-2, 3):
                    for dz in range(-2, 3):
                        for dy in range(-1, 2):
                            if dx * dx + dz * dz + dy * dy * 2 <= 6 and rng.random() < 0.85:
                                g.set(xx + dx, top + h + dy, zz + dz, "nether_wart_block")
            else:
                tree(g, xx, zz, top + 1, kind, rng, rng.choice((1.0, 1.1, 1.3)))


# ============================================================================================ main
def build_fuyuki():
    g = Grid("fuyuki", W, D, H, G, 1989)
    g.fill(0, G, 0, W - 1, G, D - 1, "grass_block")
    roads = Roads(g)
    reserved = []  # rectangles that must not receive street furniture

    def avoid(x, z):
        return any(r[0] <= x <= r[2] and r[1] <= z <= r[3] for r in reserved)

    # --- road network (x east, z south); major roads run through their crossings
    roads.add(0, 190, 291, 211, "arterial")           # Miyama side of the bridge street
    roads.add(292, 190, 363, 211, "deck")             # Fuyuki Bridge deck
    roads.add(364, 190, 599, 211, "arterial")         # Shinto side
    roads.add(196, 0, 209, 575, "main")               # Miyama north-south (mountain foot)
    roads.add(0, 330, 291, 343, "main")
    roads.add(366, 0, 379, 575, "main")               # Shinto river road
    roads.add(522, 126, 535, 575, "main")             # Shinto east road (south of the church hill)
    roads.add(366, 330, 599, 343, "main")
    roads.add(366, 470, 599, 483, "main")
    roads.add(375, 114, 451, 119, "local")
    roads.add(205, 112, 291, 117, "local")
    roads.add(0, 400, 291, 405, "local")
    roads.add(0, 462, 291, 467, "local")
    roads.add(60, 339, 65, 404, "local")
    roads.add(120, 339, 125, 575, "local")
    roads.add(250, 339, 255, 575, "local")
    roads.add(531, 126, 599, 131, "local")

    river(g)
    sea(g)
    plateau = mountain(g)

    roads.paint()
    g.roads = roads
    g.reserved = reserved
    g.avoid = avoid

    import fuyuki_build
    fuyuki_build.build(g, roads, plateau)

    roads.furniture(avoid)
    return g


def build_snowfield():
    import snowfield_build
    return snowfield_build.build()


if __name__ == "__main__":
    args = [a for a in sys.argv[1:]]
    name = args[0] if args and not args[0].startswith("--") else "fuyuki"
    city = {"fuyuki": build_fuyuki, "snowfield": build_snowfield}[name]()
    if "--preview" in args:
        i = args.index("--preview")
        out = args[i + 1] if len(args) > i + 1 else name + ".png"
        preview(city, out)
        print("preview", out)
    if "--no-write" not in args:
        manifest = city.write(name, {"name": name})
        print("tiles", len(manifest["tiles"]), "size", manifest["size"], "palette", len(city.pal))
