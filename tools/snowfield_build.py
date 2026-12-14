"""Snowfield district: a young city in the American West. The northern canyon, the western forest, the eastern
lake and wetlands and the southern desert with the battle scar surround a downtown grid (towers, grand hotel,
city hall, police headquarters, hospital, casino strip) and suburbs. Original designs, about 1 block = 1 m."""
import math
from random import Random

import numpy as np

from citylib import (AIR, VOID, Grid, View, bench, box_walls, car, conifer, door, flat_roof, gable, interior_lights,
                     lamp_post, light, pine, slabs, stairs, tree, windows)
from fuyuki_houses import kids_park, subdivide
from fuyuki_shinto import plaza, tower
from gen_cities import Roads, forest
import snowfield_lots as lots

W, D, H, G = 704, 640, 184, 10
Y = G + 1
CITY = (124, 96, 571, 503)        # x1, z1, x2, z2 of the street grid
RAIL_Z = 506                      # railway ballast z..z+5


# ============================================================================================ terrain
def strata_column(g, x, z, height, top):
    bands = [g.s(b) for b in ("red_terracotta", "orange_terracotta", "terracotta", "red_sandstone",
                              "brown_terracotta", "white_terracotta", "orange_terracotta", "smooth_red_sandstone")]
    shift = int(3 * math.sin(x * 0.045) + 2 * math.cos(z * 0.06))
    for yy in range(G + 1, G + height + 1):
        g.a[x, yy, z] = bands[((yy + shift) // 3) % len(bands)]
    g.a[x, G + height, z] = g.s(top)
    g.top[x, z] = G + height


def canyon(g, rng):
    """Red-rock mesas north of the city, cut by the highway and crossed by a dry wash."""
    phases = [(rng.random() * 6.28, rng.random() * 6.28, 0.012 + rng.random() * 0.03) for _ in range(6)]
    for x in range(g.W):
        for z in range(0, 96):
            edge = max(0.0, min(1.0, (88 - z) / 34))
            if edge <= 0:
                continue
            n = sum(math.sin(x * f + p) * math.cos(z * f * 1.4 + q) for p, q, f in phases) / 3
            h = edge * (24 + 16 * n)
            q = 7
            band = h % q
            h = int(h // q) * q + (int((band - 4.5) * 2.8) if band > 4.5 else 0)
            # the highway cut and the dry wash
            road = abs(x - 340.5)
            if road < 17:
                h = 0
            elif road < 24:
                h = min(h, int((road - 17) * 3))
            wz = 44 + 9 * math.sin(x / 41)
            if abs(z - wz) < 7 and road >= 17:
                g.a[x, G, z] = AIR
                g.a[x, G - 1, z] = g.s("sand" if (x + z) % 3 else "gravel")
                g.top[x, z] = G - 1
                continue
            if abs(z - wz) < 11:
                h = min(h, int((abs(z - wz) - 7) * 2))
            g.a[x, G, z] = g.s("red_sand")
            if h > 0:
                strata_column(g, x, z, h, "red_sand" if band <= 4.5 else "terracotta")
    # scattered scrub on the canyon floor
    for _ in range(500):
        x, z = rng.randrange(g.W), rng.randrange(0, 92)
        t = g.top[x, z]
        if g.name(x, t, z) in ("minecraft:red_sand", "minecraft:sand") and g.a[x, t + 1, z] == VOID:
            g.set(x, t + 1, z, "dead_bush" if rng.random() < 0.7 else "cactus")
    g.sign(354, Y, 84, ["北の渓谷", "Northern Canyon"], rotation=4)
    g.mark("northern_canyon", 356, Y, 70)


def forest_land(g, rng, avoid):
    """Low wooded hills west of the city with a lodge, a stone circle and a fire lookout."""
    phases = [(rng.random() * 6.28, rng.random() * 6.28, 0.03 + rng.random() * 0.05) for _ in range(4)]
    for x in range(0, 118):
        for z in range(96, RAIL_Z - 2):
            if 296 <= z <= 305:
                g.set(x, G, z, "dirt_path" if (x + z) % 5 else "coarse_dirt")
                continue
            n = sum(math.sin(x * f + p) * math.cos(z * f + q) for p, q, f in phases)
            h = int(max(0, 1.5 + 2.2 * n) * min(1.0, (118 - x) / 20) * min(1.0, abs(z - 300.5) / 12))
            top = "podzol" if rng.random() < 0.25 else "grass_block"
            if h > 0:
                g.raise_column(x, z, h, top)
            else:
                g.set(x, G, z, top)
    # clearing with the stone circle and leyline anchor
    cx, cz = 62, 200
    for x in range(cx - 12, cx + 13):
        for z in range(cz - 12, cz + 13):
            r = math.hypot(x - cx, z - cz)
            if r <= 12:
                g.a[x, G + 1:G + 10, z] = VOID
                g.set(x, G, z, "grass_block" if r > 4 else "mossy_stone_bricks")
                g.top[x, z] = G
    for a in range(0, 360, 30):
        x, z = cx + round(9 * math.cos(math.radians(a))), cz + round(9 * math.sin(math.radians(a)))
        h = 3 + (a // 30) % 2
        g.fill(x, Y, z, x, G + h, z, "mossy_cobblestone" if a % 60 else "stone")
    g.fill(cx - 1, Y, cz - 1, cx + 1, Y, cz + 1, "chiseled_stone_bricks")
    g.set(cx, Y + 1, cz, "grailwar:leyline_anchor")
    g.mark("leyline_forest", cx, Y + 1, cz)
    g.sign(cx, Y, cz + 6, ["西の森", "Western Forest"], rotation=0)
    g.reserved.append((cx - 12, cz - 12, cx + 12, cz + 12))
    # lodge at the end of the forest road
    g.a[28:69, G + 1:G + 12, 270:296] = VOID
    g.top[28:69, 270:296] = G
    v = View.lot(g, 30, 272, 66, 294, "s")
    y = G
    v.fill(0, y, 0, v.w - 1, y, v.d - 1, "grass_block")
    v.fill(4, y, 4, v.w - 5, y, v.d - 7, "spruce_planks")
    for f in range(2):
        b = y + 4 * f
        box_walls(v, 4, 4, v.w - 5, v.d - 7, b + 1, b + 4, "spruce_log")
        for vv in range(4, v.d - 6):
            v.set(4, b + 1, vv, "spruce_log", axis="z")
            v.set(v.w - 5, b + 1, vv, "spruce_log", axis="z")
        windows(v, 4, 4, v.w - 5, v.d - 7, b + 2, 2, "glass_pane", 4, 2, 1)
        v.fill(5, b + 4, 5, v.w - 6, b + 4, v.d - 8, "spruce_planks") if f == 0 else None
        interior_lights(v, 4, 4, v.w - 5, v.d - 7, b + 3, 5, 12)
    gable(v, 4, 4, v.w - 5, v.d - 7, y + 9, "dark_oak", "x", 2, "spruce_planks", pitch=1.0)
    v.fill(v.w // 2 - 1, y + 1, v.d - 7, v.w // 2, y + 2, v.d - 7, VOID)
    door(v, v.w // 2 - 1, y + 1, v.d - 7, "spruce", "north", "left")
    door(v, v.w // 2, y + 1, v.d - 7, "spruce", "north", "right")
    v.fill(6, y, v.d - 6, v.w - 7, y, v.d - 3, "spruce_planks")
    for u in range(6, v.w - 6, 4):
        v.fill(u, y + 1, v.d - 3, u, y + 3, v.d - 3, "spruce_fence")
    slabs(v, 6, y + 4, v.d - 6, v.w - 7, v.d - 3, "dark_oak")
    v.fill(v.w - 8, y + 1, 3, v.w - 6, y + 14, 3, "cobblestone")
    v.sign(v.w // 2 + 3, y + 1, v.d - 1, ["フォレスト・ロッジ", "Forest Lodge"], rotation=0)
    v.mark("forest_lodge", v.w // 2, y + 1, v.d)
    g.reserved.append((30, 272, 66, 294))
    # fire lookout tower
    lx, lz = 34, 430
    for x in range(lx - 8, lx + 9):
        for z in range(lz - 8, lz + 9):
            g.a[x, G + 1:G + 30, z] = VOID
            g.set(x, G, z, "grass_block")
            g.top[x, z] = G
    for (dx, dz) in ((-3, -3), (3, -3), (-3, 3), (3, 3)):
        g.fill(lx + dx, Y, lz + dz, lx + dx, G + 16, lz + dz, "stripped_spruce_log", axis="y")
    g.fill(lx - 4, G + 17, lz - 4, lx + 4, G + 17, lz + 4, "spruce_planks")
    box_walls(g, lx - 3, lz - 3, lx + 3, lz + 3, G + 18, G + 20, "spruce_planks")
    windows(g, lx - 3, lz - 3, lx + 3, lz + 3, G + 19, 1, "glass_pane", 2, 1, 0)
    from citylib import pyramid
    pyramid(g, lx - 4, lz - 4, lx + 4, lz + 4, G + 21, "dark_oak_planks", 1)
    g.fill(lx, Y, lz - 3, lx, G + 17, lz - 3, "ladder", facing="north", waterlogged="false")
    g.reserved.append((lx - 5, lz - 5, lx + 5, lz + 5))
    forest(g, 0, 98, 117, RAIL_Z - 4, 0.9, rng, avoid, kinds=("spruce", "spruce", "spruce", "birch", "dark_oak", "oak"))
    g.mark("western_forest", 100, Y, 300)


def lake(g, rng):
    """Lake with wetlands, a marina, a boardwalk and a lakeside path east of the city."""
    cx, cz, rx, rz = 636, 290, 58, 170
    water = g.s("water", level=0)
    road = (g.roads.cw > 0) | g.roads.sw | g.roads.med
    for x in range(568, g.W):
        for z in range(96, RAIL_Z - 2):
            if road[x, z]:
                continue
            d = ((x - cx) / rx) ** 2 + ((z - cz) / rz) ** 2 + 0.07 * math.sin(x * 0.11 + z * 0.07)
            if x >= g.W - 3 or z >= RAIL_Z - 5:
                d = max(d, 1.6)
            if d < 1:
                depth = max(1, min(8, int(1 + 8 * (1 - d))))
                g.a[x, G, z] = AIR
                g.a[x, G - depth:G, z] = water
                g.a[x, G - depth - 1, z] = g.s("clay" if d > 0.6 else "mud")
                g.top[x, z] = G - 1
                if d > 0.8 and rng.random() < 0.06:
                    g.set(x, G, z, "lily_pad")
            elif d < 1.45:
                r = rng.random()
                if r < 0.3:
                    g.a[x, G, z] = water
                    g.a[x, G - 1, z] = g.s("mud")
                    if rng.random() < 0.1:
                        g.set(x, G + 1, z, "lily_pad")
                else:
                    g.set(x, G, z, "mud" if r < 0.45 else ("grass_block" if r < 0.9 else "moss_block"))
                    if r > 0.45 and rng.random() < 0.5:
                        g.set(x, G + 1, z, rng.choice(("short_grass", "short_grass", "fern")))
                    elif r < 0.45 and rng.random() < 0.3:
                        for k in range(rng.randint(1, 3)):
                            g.set(x, G + 1 + k, z, "sugar_cane", age=0)
            else:
                g.set(x, G, z, "grass_block")
    # boardwalk loop through the southern wetlands
    for t in range(0, 200):
        a = math.radians(70 + t * 0.6)
        x, z = round(cx + rx * 1.22 * math.cos(a)), round(cz + rz * 1.12 * math.sin(a))
        if 570 < x < g.W - 3 and 98 < z < RAIL_Z - 6:
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    g.a[x + dx, G + 1:G + 4, z + dz] = VOID
                    g.set(x + dx, G, z + dz, "spruce_planks")
    # marina and boathouse at the end of the boulevard
    for x in range(574, 604):
        for z in range(298, 304):
            g.set(x, G, z, "spruce_planks")
            g.a[x, G - 4:G, z] = g.s("water", level=0) if x > 590 else g.a[x, G - 4:G, z]
        if x % 4 == 0:
            g.fill(x, G - 4, 297, x, G, 297, "stripped_spruce_log", axis="y")
            g.fill(x, G - 4, 304, x, G, 304, "stripped_spruce_log", axis="y")
    for z0 in (286, 312):
        for x in range(590, 612):
            g.set(x, G, z0, "spruce_planks")
            g.set(x, G, z0 + 1, "spruce_planks")
        for x in range(590, 612, 4):
            g.set(x, G + 1, z0, "spruce_fence")
    for z in range(286, 314):
        g.set(590, G, z, "spruce_planks")
    v = View.lot(g, 572, 306, 588, 318, "w")
    box_walls(v, 1, 1, v.w - 2, v.d - 3, G + 1, G + 4, "white_concrete")
    v.fill(2, G, 2, v.w - 3, G, v.d - 4, "spruce_planks")
    windows(v, 1, 1, v.w - 2, v.d - 3, G + 2, 1, "glass_pane", 3, 1, 1)
    gable(v, 1, 1, v.w - 2, v.d - 3, G + 5, "dark_prismarine", "x", 1, "white_concrete")
    v.fill(v.w // 2, G + 1, v.d - 3, v.w // 2, G + 2, v.d - 3, VOID)
    door(v, v.w // 2, G + 1, v.d - 3, "spruce", "north")
    g.sign(586, G + 1, 296, ["マリーナ", "Lake Marina"], rotation=4)
    for z in range(110, RAIL_Z - 8, 14):
        if g.name(574, G, z) == "minecraft:grass_block":
            lamp_post(g, 574, z, G + 1, 3, "lantern")
            tree(g, 577, z + 7, G + 1, rng.choice(("oak", "birch")), Random(z), 0.9) \
                if g.name(577, G, z + 7) == "minecraft:grass_block" else None
    g.sign(575, G + 1, 470, ["東の湖沼地帯", "Eastern Wetlands"], rotation=4)
    g.mark("snowfield_lake", cx, G - 1, cz)
    g.mark("eastern_wetlands", 600, G + 1, 470)


def railway(g, rng):
    """Freight line between the town and the desert, with a level crossing and a standing train."""
    z0 = RAIL_Z
    for x in range(g.W):
        g.a[x, G + 1:G + 4, z0 - 1:z0 + 7] = VOID
        g.fill(x, G, z0, x, G, z0 + 5, "gravel")
        g.set(x, G, z0 - 1, "coarse_dirt")
        g.set(x, G, z0 + 6, "coarse_dirt")
        for z in (z0 + 1, z0 + 4):
            g.set(x, G + 1, z, "rail", shape="east_west", waterlogged="false")
    for x in (326, 355):
        for z in (z0 - 2, z0 + 7):
            g.fill(x, G + 1, z, x, G + 4, z, "iron_bars")
            g.set(x, G + 5, z, "red_concrete")
            g.sign(x, G + 3, z + (1 if z > z0 else -1), ["踏切", "RAILROAD", "CROSSING"],
                   facing="south" if z > z0 else "north")
    # a freight train waiting west of the crossing
    x = 60
    z = z0 + 1
    for k in range(14):
        kind = "loco" if k == 0 else rng.choice(("box", "box", "tank", "hopper"))
        length = 12 if kind == "loco" else 13
        for i in range(length):
            for j in (-1, 0, 1):
                g.set(x + i, G + 2, z + j, "black_concrete" if j else "gray_concrete")
                if kind == "loco":
                    col = "yellow_concrete" if i < 9 else "black_concrete"
                    for yy in range(G + 3, G + 6):
                        g.set(x + i, yy, z + j, col)
                    if i >= 9:
                        g.fill(x + i, G + 6, z + j, x + i, G + 7, z + j, "yellow_concrete")
                        if j != 0 and i == 10:
                            g.set(x + i, G + 6, z + j, "black_stained_glass")
                elif kind == "box":
                    col = ("brown_terracotta", "red_terracotta", "orange_terracotta")[(k * 7) % 3]
                    for yy in range(G + 3, G + 7):
                        g.set(x + i, yy, z + j, col if i % 4 else "iron_block")
                elif kind == "tank":
                    for yy in range(G + 3, G + 6):
                        if j == 0 or yy == G + 4:
                            g.set(x + i, yy, z + j, "light_gray_concrete" if 0 < i < length - 1 else "gray_concrete")
                else:
                    for yy in range(G + 3, G + 6):
                        g.set(x + i, yy, z + j, "gray_terracotta" if j or yy < G + 5 else "coal_block")
        x += length + 1
    g.mark("railway", 200, G + 1, z0 - 2)


def desert(g, rng, avoid):
    """Dunes, scrub, a butte and the scar left by the clash in the desert south of the tracks."""
    z_start = RAIL_Z + 7
    sx, sz = 196, 582
    phases = [(rng.random() * 6.28, rng.random() * 6.28) for _ in range(3)]
    keep = (g.roads.cw > 0) | g.roads.sw | g.roads.med
    for r in g.reserved:
        keep[max(0, r[0]):r[2] + 1, max(0, r[1]):r[3] + 1] = True
    for x in range(g.W):
        for z in range(z_start, g.D):
            if keep[x, z]:
                continue
            g.set(x, G, z, "sand" if rng.random() < 0.85 else "red_sand")
            if abs(x - 340.5) < 13:
                continue
            if ((x - sx) / 30) ** 2 + ((z - sz) / 22) ** 2 < 1:
                continue
            dune = 1.8 * math.sin(x * 0.07 + phases[0][0] + z * 0.03) + 1.4 * math.cos(z * 0.18 + phases[1][1]) \
                + 0.8 * math.sin(x * 0.21 + z * 0.13 + phases[2][0])
            h = int(max(0, dune) * min(1.0, (z - z_start) / 12))
            if h > 0:
                g.fill(x, G + 1, z, x, G + h - 1, z, "sandstone")
                g.set(x, G + h, z, "sand")
                g.top[x, z] = G + h
    # butte
    bx, bz, br = 600, 598, 20
    for x in range(bx - br - 6, bx + br + 7):
        for z in range(bz - br - 6, min(g.D - 1, bz + br + 7)):
            r = math.hypot(x - bx, (z - bz) * 1.2) + 2 * math.sin(x * 0.5 + z * 0.3)
            if r < br:
                strata_column(g, x, z, 30 if r < br - 3 else int(30 - (r - br + 3) * 6), "red_sand")
            elif r < br + 6:
                strata_column(g, x, z, max(1, int((br + 6 - r) * 1.5)), "red_sand")
    # scrub
    for _ in range(900):
        x, z = rng.randrange(g.W), rng.randrange(z_start, g.D)
        t = g.top[x, z]
        if keep[x, z] or abs(x - 340.5) < 14 or g.a[x, t + 1, z] != VOID:
            continue
        if g.name(x, t, z) not in ("minecraft:sand", "minecraft:red_sand"):
            continue
        if ((x - sx) / 32) ** 2 + ((z - sz) / 24) ** 2 < 1:
            continue
        if rng.random() < 0.4:
            for k in range(rng.randint(1, 4)):
                g.set(x, t + 1 + k, z, "cactus", age=0)
        else:
            g.set(x, t + 1, z, "dead_bush")
    scar(g, sx, sz)
    lots.billboard(g, 362, 600, "west", ["スノーフィールドへようこそ", "WELCOME TO", "SNOWFIELD"], "blue", rng)
    lots.billboard(g, 318, 560, "east", ["カジノ街まで 2km", "CASINO STRIP", "NEXT EXIT"], "red", rng)
    g.sign(330, G + 1, 630, ["スノーフィールド", "SNOWFIELD", "CITY LIMIT"], rotation=8)


def scar(g, cx, cz):
    """Shallow elliptical crater with a glassy scorch line; the marker on its south rim faces the impact."""
    rx, rz = 24, 17
    for x in range(cx - rx - 4, cx + rx + 5):
        for z in range(cz - rz - 4, cz + rz + 5):
            dist = ((x - cx) / rx) ** 2 + ((z - cz) / rz) ** 2
            if dist < 1:
                depth = 2 if dist < 0.45 else 1
                line = abs(z - cz) <= 1 and abs(x - cx) < rx - 6
                g.a[x, G - depth + 1:G + 8, z] = AIR
                g.a[x, G - depth, z] = g.s("smooth_basalt" if line else ("red_sandstone" if (x + z) % 3 else "terracotta"))
                g.top[x, z] = G - depth
            elif dist < 1.35:
                g.a[x, G + 1:G + 8, z] = VOID
                g.set(x, G + 1, z, "red_sand")
                if dist < 1.15:
                    g.set(x, G + 2, z, "red_sand")
                g.top[x, z] = G + (2 if dist < 1.15 else 1)
    mz = cz + 11
    g.set(cx, G - 1, mz, "grailwar:snowfield_marker", facing="north")
    g.sign(cx - 2, G, mz + 1, ["南の砂漠の傷跡", "Desert Scar"], rotation=8)
    g.mark("desert_scar", cx, G - 1, mz)


# ============================================================================================ city
def suburb(g, x1, z1, x2, z2, rng, faces="ns", adobe=0.35):
    lots_, inner = subdivide(x1, z1, x2, z2, rng, faces, lot=(16, 21), depth=(24, 30))
    lots.fill_us_lots(g, lots_, rng, adobe)
    ix1, iz1, ix2, iz2 = inner
    if ix2 - ix1 >= 2 and iz2 - iz1 >= 2:
        g.fill(ix1, G, iz1, ix2, G, iz2, "grass_block")
        for x in range(ix1 + 3, ix2 - 1, 9):
            tree(g, x, (iz1 + iz2) // 2, Y, rng.choice(("oak", "birch", "dark_oak")), rng, 0.9)


def downtown(g, rng):
    # north-west block: three towers around a plaza with a sculpture
    plaza(g, 234, 194, 329, 289, rng)
    tower(g, 238, 198, 280, 240, 27, "blue", rng, ((0, 0), (8, 3), (20, 6)), "spire")
    tower(g, 288, 198, 325, 234, 18, "white", rng, ((0, 0), (12, 3)), "helipad", mullion=4)
    tower(g, 238, 250, 276, 285, 13, "bronze", rng, ((0, 0), (9, 3)), "plain", mullion=4)
    sx, sz = 304, 264
    for dx in range(-8, 9):
        for dz in range(-8, 9):
            r = math.hypot(dx, dz)
            if r <= 8:
                g.set(sx + dx, G, sz + dz, "polished_diorite" if r > 7 else "smooth_quartz")
    for k in range(10):
        a = k * 0.6
        g.set(sx + round(2 * math.cos(a)), Y + k, sz + round(2 * math.sin(a)), "gold_block")
    for a in range(0, 360, 45):
        bench(g, sx + round(10 * math.cos(math.radians(a))), sz + round(10 * math.sin(math.radians(a))), Y, "north", 1)
    g.mark("snowfield_downtown", 304, Y, 252)
    # grand hotel: the tallest tower, entrance canopy on the north road, podium with a roof pool
    plaza(g, 352, 194, 449, 289, rng, trees=False)
    tower(g, 380, 204, 430, 254, 36, "teal", rng, ((0, 0), (8, 4), (24, 8), (31, 12)), "spire")
    g.fill(395, Y + 4, 196, 419, Y + 4, 203, "smooth_quartz")
    for x in (395, 419):
        g.fill(x, Y, 196, x, Y + 3, 196, "quartz_pillar", axis="y")
    for x in range(396, 419, 3):
        g.set(x, Y + 3, 197, "end_rod", facing="down")
    for x in (398, 405, 412):
        car(g, x, 197, Y, "x", "yellow")
    g.fill(399, Y + 5, 196, 415, Y + 7, 196, "black_concrete")
    for x in (402, 407, 412):
        g.sign(x, Y + 6, 195, ["スノーフィールド・グランドホテル", "SNOWFIELD GRAND"], facing="north", glow=True,
               color="yellow")
    px1, pz1, px2, pz2 = 356, 262, 446, 286
    for f in range(3):
        b = G + 4 * f
        g.fill(px1, b, pz1, px2, b, pz2, "smooth_stone")
        box_walls(g, px1, pz1, px2, pz2, b + 1, b + 4, "smooth_quartz")
        windows(g, px1, pz1, px2, pz2, b + 2, 2, "cyan_stained_glass", 3, 2, 1)
        interior_lights(g, px1, pz1, px2, pz2, b + 4, 6, 13)
    top = G + 12
    flat_roof(g, px1, pz1, px2, pz2, top, "smooth_quartz", None)
    box_walls(g, px1, pz1, px2, pz2, top + 1, top + 1, "glass_pane")
    g.fill(370, top - 1, 268, 410, top, 280, "smooth_quartz")
    g.fill(371, top - 1, 269, 409, top, 279, "water", level=0)
    for x in range(372, 410, 4):
        g.fill(x, top + 1, 282, x + 1, top + 1, 282, "white_wool")
    g.reserved.append((352, 194, 449, 289))
    g.mark("grand_hotel", 407, Y, 192)
    # south-east block: city hall, an office tower and a parking garage
    lots.city_hall(g, rng)
    plaza(g, 405, 312, 449, 399, rng, trees=False)
    tower(g, 410, 316, 446, 354, 16, "dark", rng, ((0, 0), (11, 3)), "helipad")
    garage(g, 408, 362, 447, 397, 5)


def garage(g, x1, z1, x2, z2, levels):
    for k in range(levels):
        b = G + 3 * k
        g.fill(x1, b, z1, x2, b, z2, "smooth_stone")
        for x in range(x1, x2 + 1, 6):
            for z in (z1, z2):
                g.fill(x, b + 1, z, x, b + 2, z, "light_gray_concrete")
        for z in range(z1, z2 + 1, 6):
            for x in (x1, x2):
                g.fill(x, b + 1, z, x, b + 2, z, "light_gray_concrete")
        box_walls(g, x1, z1, x2, z2, b + 1, b + 1, "smooth_stone_slab") if k else None
        light(g, (x1 + x2) // 2, b + 2, (z1 + z2) // 2, 12)
        for x in range(x1 + 2, x2 - 3, 4):
            if (x + k) % 3:
                car(g, x, z1 + 3, b + 1, "z", rng=Random(x * 13 + k))
    g.fill(x1, G + 3 * levels, z1, x2, G + 3 * levels, z2, "smooth_stone")
    box_walls(g, x1, z1, x2, z2, G + 3 * levels + 1, G + 3 * levels + 1, "light_gray_concrete")
    g.fill(x2 - 3, G + 1, z1 + 1, x2 - 1, G + 3 * levels, z1 + 3, "light_gray_concrete")
    g.reserved.append((x1, z1, x2, z2))


def hospital(g, rng):
    plaza(g, 464, 194, 555, 289, rng, trees=False)
    tower(g, 476, 202, 540, 244, 10, "white", rng, ((0, 0), (5, 4)), "helipad", mullion=4)
    g.fill(494, Y + 4, 195, 522, Y + 4, 201, "smooth_quartz")
    for x in (494, 522):
        g.fill(x, Y, 195, x, Y + 3, 195, "white_concrete")
    g.fill(498, Y + 5, 201, 518, Y + 6, 201, "red_concrete")
    g.sign(508, Y + 5, 200, ["救急 EMERGENCY"], facing="north", glow=True, color="white")
    g.fill(504, G + 14, 201, 512, G + 16, 201, "white_concrete")
    g.fill(507, G + 13, 201, 509, G + 17, 201, "red_concrete")
    g.fill(505, G + 15, 201, 511, G + 15, 201, "red_concrete")
    g.sign(500, Y + 1, 194, ["スノーフィールド中央病院", "Snowfield Central Hospital"], rotation=8)
    for x in (498, 503):
        car(g, x, 196, Y, "x", "white")
        g.set(x + 1, Y + 2, 196, "red_stained_glass")
    g.fill(500, G, 220, 504, G, 224, "white_concrete")
    g.set(502, Y, 222, "grailwar:leyline_anchor")
    g.mark("leyline_hospital", 502, Y, 222)
    for x in range(468, 553, 3):
        for (za, zb) in ((252, 258), (266, 272), (278, 284)):
            g.fill(x, G, za, x, G, zb, "white_concrete")
            if rng.random() < 0.5:
                car(g, x + 1, za + 1, Y, "z", rng=rng)
    g.mark("snowfield_hospital", 508, Y, 192)
    g.reserved.append((464, 194, 555, 289))


def casino_strip(g, rng):
    g.fill(234, G, 414, 329, G, 489, "polished_andesite")
    g.fill(352, G, 414, 449, G, 489, "polished_andesite")
    lots.casino(View.lot(g, 236, 416, 284, 488, "e"), rng, ("シルバー・メサ", "SILVER MESA"),
                ("light_gray_concrete", "iron_block", "light_blue_stained_glass"))
    lots.casino(View.lot(g, 288, 416, 328, 488, "e"), rng, ("ラッキースター", "LUCKY STAR"),
                ("purple_terracotta", "gold_block", "magenta_stained_glass"))
    lots.casino(View.lot(g, 353, 416, 402, 488, "w"), rng, ("デザートクラウン", "DESERT CROWN"),
                ("red_terracotta", "gold_block", "orange_stained_glass"), anchor="leyline_casino")
    tower(g, 410, 424, 446, 470, 22, "bronze", rng, ((0, 0), (16, 3)), "lantern", mullion=3)
    for x in range(404, 409):
        for yy in range(G + 4, G + 15, 4):
            g.fill(x, yy, 440, x, yy, 452, "smooth_quartz")
    g.fill(404, G + 1, 440, 409, G + 15, 440, "gold_block")
    g.fill(404, G + 1, 452, 409, G + 15, 452, "gold_block")
    for z in range(416, 489, 8):
        for x in (333, 348):
            lamp_post(g, x, z, Y, 4, "ochre_froglight") if g.a[x, Y, z] == VOID else None
    g.mark("casino_strip", 352, Y, 452)
    g.reserved.append((234, 414, 329, 489))
    g.reserved.append((352, 414, 449, 489))


def industry(g, rng):
    g.fill(130, G, 414, 219, G, 489, "gray_concrete")
    lots.warehouse(g, 134, 418, 172, 446, 11, rng, ["スノーフィールド貨物", "Snowfield Freight"])
    lots.warehouse(g, 178, 418, 216, 446, 9, rng, ["第2倉庫", "Warehouse 2"])
    lots.water_tower(g, 150, 470, ["SNOWFIELD"])
    for x in range(178, 216, 7):
        for k in range(2):
            from citylib import container
            container(g, x, 456, Y + 3 * k, "x", rng.choice(("red", "blue", "orange", "green", "white")))
    lots.warehouse(g, 178, 470, 216, 486, 7, rng, ["貨物駅", "Freight Depot"])


def build():
    g = Grid("snowfield", W, D, H, G, 1931)
    g.fill(0, G, 0, W - 1, G, D - 1, "grass_block")
    g.fill(0, G, 0, W - 1, G, 95, "red_sand")
    roads = Roads(g, "us")
    reserved = []
    g.reserved = reserved

    def avoid(x, z):
        return any(r[0] <= x <= r[2] and r[1] <= z <= r[3] for r in reserved)

    g.avoid = avoid
    rng = Random(77)
    # --- street grid (x east, z south)
    roads.add(330, 0, 351, 639, "arterial")          # Central Avenue: canyon highway to desert highway
    roads.add(118, 290, 571, 311, "arterial")        # Snowfield Boulevard
    for z in (96, 180, 400, 490):
        roads.add(124, z, 571, z + 13, "main")
    for x in (220, 450, 556):
        roads.add(x, 96, x + 13, 503, "main")
    roads.add(118, 96, 123, 503, "local")             # forest edge road
    roads.add(130, 236, 219, 241, "local")            # suburb cross streets
    roads.add(130, 354, 219, 359, "local")
    roads.add(234, 135, 329, 140, "local")
    roads.add(352, 135, 449, 140, "local")
    roads.add(464, 444, 555, 449, "local")
    canyon(g, rng)
    railway(g, rng)
    roads.paint()
    g.roads = roads
    # --- city blocks
    lots.mission_church(g, rng)
    suburb(g, 234, 110, 329, 134, rng, "n", 0.3)
    suburb(g, 234, 141, 329, 179, rng, "ns", 0.3)
    suburb(g, 352, 110, 449, 134, rng, "n", 0.3)
    suburb(g, 352, 141, 449, 179, rng, "ns", 0.3)
    lots.high_school(g, rng)
    suburb(g, 130, 194, 219, 235, rng, "ns", 0.35)
    suburb(g, 130, 242, 219, 289, rng, "ns", 0.35)
    downtown(g, rng)
    hospital(g, rng)
    suburb(g, 130, 312, 219, 353, rng, "ns", 0.45)
    suburb(g, 130, 360, 219, 399, rng, "ns", 0.45)
    lots.police_hq(g, rng)
    lots.strip_mall(g, rng)
    industry(g, rng)
    casino_strip(g, rng)
    suburb(g, 464, 414, 555, 443, rng, "n", 0.5)
    suburb(g, 464, 450, 555, 489, rng, "ns", 0.5)
    # --- surroundings
    forest_land(g, rng, avoid)
    lake(g, rng)
    lots.roadside(g, rng)
    desert(g, rng, avoid)
    roads.furniture(avoid)
    g.mark("spawn", 331, Y, 280)
    return g
