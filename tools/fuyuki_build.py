"""Buildings and landmarks of the large Fuyuki district (called from gen_cities.build_fuyuki).

All designs are original: generic Japanese and Western building types at roughly 1 block = 1 m.
"""
import math
from random import Random

import numpy as np

from citylib import (AIR, VOID, View, bench, blob, box_walls, bus, car, conifer, container, corner_posts, door,
                     flat_roof, full, gable, hedge, hip, interior_lights, irimoya, lamp_post, leaf, light, log, pine,
                     pyramid, sakura, slab, slabs, stair, stairs, stone_lantern, street_light, tree, utility_pole,
                     vending, windows, bush)

G = 10
Y = G + 1


# ============================================================================================ bridge
def arch_bridge(g):
    """Fuyuki Bridge: a red through-arch carrying the bridge street across the river."""
    x0, x1 = 299, 356
    crown, cx, half = 28, (299 + 356) / 2, (356 - 299) / 2

    def f(x):
        return (G - 2) + crown * (1 - ((x - cx) / half) ** 2)

    for x in range(292, 364):
        # deck underside: cross beams and edge girders
        if x % 4 == 0:
            g.fill(x, G - 1, 190, x, G - 1, 211, "light_gray_concrete")
        for z in (188, 189, 212, 213):
            g.set(x, G, z, "red_concrete")
        for z in (189, 212):
            g.fill(x, G - 1, z, x, G + 1, z, "red_concrete")
            g.set(x, G + 2, z, "iron_bars")
    for x in (305, 306, 349, 350):
        g.fill(x, G - 8, 190, x, G - 1, 211, "stone_bricks")
    for z in (188, 213):
        g.fill(296, G - 8, z, 302, G - 2, z + (1 if z == 188 else -1), "stone_bricks")
        g.fill(353, G - 8, z, 359, G - 2, z + (1 if z == 188 else -1), "stone_bricks")
    for x in range(x0, x1 + 1):
        ya, yb = f(x), f(min(x + 1, x1))
        lo, hi = int(round(min(ya, yb))), int(round(max(ya, yb)))
        for z in (188, 189, 212, 213):
            g.fill(x, lo - 1, z, x, hi, z, "red_concrete")
        top = int(round(ya))
        if x % 4 == 3 and top - 1 > G + 2:
            for z in (189, 212):
                g.fill(x, G + 2, z, x, top - 2, z, "red_nether_brick_wall")
        if x % 6 == 3 and top > G + 10:
            g.fill(x, top, 188, x, top, 213, "red_concrete")
            g.fill(x, top - 1, 192, x, top - 1, 209, "red_nether_brick_slab", type="top", waterlogged="false")
    # X-bracing between the cross beams near the crown
    for xa in range(309, 346, 6):
        xb = xa + 6
        ya, yb = int(round(f(xa))), int(round(f(xb)))
        if min(ya, yb) <= G + 10:
            continue
        for t in range(0, 26):
            z = 188 + t
            x = xa + round((xb - xa) * t / 25)
            yy = round(ya + (yb - ya) * t / 25)
            g.set(x, yy, z, "red_concrete")
            g.set(xb - (x - xa), round(yb + (ya - yb) * t / 25), z, "red_concrete")
    for x in (290, 364):
        for za, zb, sz, face in ((186, 187, 188, "south"), (214, 215, 213, "north")):
            g.fill(x, Y, za, x + 1, Y + 2, zb, "polished_andesite")
            slabs(g, x, Y + 3, za, x + 1, zb, "polished_andesite")
            g.sign(x, Y + 1, sz, ["冬木大橋", "Fuyuki Bridge"], facing=face)
    g.mark("fuyuki_bridge", 327, Y, 200)


def footbridge(g):
    """White truss footbridge further south."""
    z1, z2 = 463, 466
    for x in range(292, 366):
        g.fill(x, G, z1, x, G, z2, "smooth_stone")
        g.fill(x, G - 1, z1, x, G - 1, z2, "light_gray_concrete" if x % 3 == 0 else AIR)
        for z in (z1 - 1, z2 + 1):
            g.set(x, G, z, "white_concrete")
            g.set(x, G + 1, z, "white_stained_glass_pane")
            g.set(x, G + 4, z, "white_concrete")
            if x % 4 == 0:
                g.fill(x, G + 1, z, x, G + 3, z, "white_concrete")
            else:
                phase = x % 4
                g.set(x, G + phase, z, "white_concrete") if phase < 4 else None
    for x in range(292, 366, 4):
        g.fill(x, G + 4, z1 - 1, x, G + 4, z2 + 1, "white_concrete")
    for x in (305, 306, 349, 350):
        g.fill(x, G - 8, z1, x, G - 1, z2, "stone_bricks")
    for x in range(296, 362, 8):
        g.set(x, G + 3, z1, "end_rod", facing="down")


# ============================================================================================ temple
def temple(g, plateau):
    """Mountain temple: stone stairway, two-storey gate, main hall, bell tower, pagoda, lodging and pond."""
    px1, pz1, px2, pz2, yp = plateau
    rng = Random(77)
    s = g.s
    # courtyard: raked gravel with moss margins
    for x in range(px1, px2 + 1):
        for z in range(pz1, pz2 + 1):
            edge = min(x - px1, px2 - x, z - pz1, pz2 - z)
            g.set(x, yp, z, "moss_block" if edge < 3 else "gravel")
    g.fill(93, yp, 112, 97, yp, pz2, "stone_bricks")
    g.fill(94, yp, 112, 96, yp, pz2, "polished_andesite")

    # -------- stairway down the south face
    z, h = pz2 + 1, yp
    steps = 0
    lantern_every = 6
    while h > G:
        landing = steps and steps % 10 == 0
        if landing:
            for _ in range(3):
                g.fill(92, G + 1, z, 98, h, z, "stone_bricks")
                g.fill(92, h, z, 98, h, z, "polished_andesite")
                g.a[91:100, h + 1:, z] = VOID
                z += 1
        h -= 1
        steps += 1
        g.fill(92, G + 1, z, 98, h, z, "stone_bricks")
        stairs(g, 92, h + 1 if h + 1 > G else G + 1, z, 98, z, "stone_brick", "north")
        g.a[91:100, h + 2:, z] = VOID
        for x in (91, 99):
            g.fill(x, G + 1, z, x, h + 1, z, "mossy_stone_bricks" if rng.random() < 0.3 else "stone_bricks")
            g.set(x, h + 2, z, "stone_brick_wall")
            if steps % lantern_every == 0:
                g.set(x, h + 3, z, "lantern", hanging="false", waterlogged="false")
        g.top[91:100, z] = h + 1
        z += 1
        if z > 186:
            break
    foot = z
    g.fill(84, G, foot, 106, G, 189, "gravel")
    for x in (86, 104):
        g.fill(x, Y, foot + 1, x, Y + 2, foot + 2, "stone_bricks")
        g.set(x, Y + 3, foot + 1, "stone_brick_wall")
    g.fill(100, Y, 186, 101, Y + 2, 186, "polished_andesite")
    g.sign(100, Y + 1, 187, ["柳洞寺", "Ryuudou Temple", "↑ 石段", ""], facing="south")
    g.reserved.append((84, foot, 106, 189))
    g.mark("ryuudou_stairs", 95, Y, 188)
    g.mark("ryuudou_temple", 95, yp + 1, 126)

    # -------- sanmon (two-storey gate) on the terrace edge
    gx1, gz1, gx2, gz2 = 87, 131, 103, 139
    y = yp + 1
    g.fill(gx1, yp, gz1, gx2, yp, gz2, "stone_bricks")
    for x in (gx1 + 1, gx1 + 5, gx2 - 5, gx2 - 1):
        for zz in (gz1 + 1, gz2 - 1):
            g.fill(x, y, zz, x, y + 6, zz, "dark_oak_log", axis="y")
    for x in (gx1 + 1, gx2 - 1):
        g.fill(x, y, gz1 + 2, x, y + 5, gz2 - 2, "white_concrete")
        g.fill(x, y, gz1 + 2, x, y, gz2 - 2, "dark_oak_planks")
    for zz in (gz1 + 1, gz2 - 1):
        for xa, xb in ((gx1 + 2, gx1 + 4), (gx2 - 4, gx2 - 2)):
            g.fill(xa, y, zz, xb, y + 5, zz, "dark_oak_fence")
            g.fill(xa, y, zz, xb, y, zz, "dark_oak_planks")
    g.fill(gx1 + 1, y + 7, gz1 + 1, gx2 - 1, y + 7, gz2 - 1, "dark_oak_planks")
    g.fill(gx1 + 1, y + 6, gz1 + 1, gx2 - 1, y + 6, gz1 + 1, "dark_oak_log", axis="x")
    g.fill(gx1 + 1, y + 6, gz2 - 1, gx2 - 1, y + 6, gz2 - 1, "dark_oak_log", axis="x")
    hip(g, gx1 + 1, gz1 + 1, gx2 - 1, gz2 - 1, y + 7, "deepslate_tile", over=2, levels=2)
    g.fill(gx1 + 3, y + 9, gz1 + 2, gx2 - 3, y + 9, gz2 - 2, "dark_oak_planks")
    g.fill(gx1 + 2, y + 10, gz1 + 1, gx2 - 2, y + 10, gz2 - 1, "dark_oak_fence")
    g.fill(gx1 + 3, y + 10, gz1 + 2, gx2 - 3, y + 10, gz2 - 2, VOID)
    box_walls(g, gx1 + 3, gz1 + 2, gx2 - 3, gz2 - 2, y + 10, y + 13, "dark_oak_planks")
    windows(g, gx1 + 3, gz1 + 2, gx2 - 3, gz2 - 2, y + 11, 2, "dark_oak_fence", 2, 1, 0, "ns")
    corner_posts(g, gx1 + 3, gz1 + 2, gx2 - 3, gz2 - 2, y + 10, y + 13, "dark_oak_log")
    irimoya(g, gx1 + 3, gz1 + 2, gx2 - 3, gz2 - 2, y + 14, "deepslate_tile", over=3, hip_levels=2)
    g.sign(95, y + 12, gz2 - 1, ["柳洞寺"], facing="south")
    g.fill(93, y, gz1, 97, y + 5, gz2, VOID)
    g.fill(93, yp, gz1, 97, yp, gz2, "polished_andesite")

    # -------- main hall on a stone podium
    hx1, hz1, hx2, hz2 = 78, 94, 112, 113
    g.fill(hx1, yp + 1, hz1, hx2, yp + 2, hz2, "stone_bricks")
    g.fill(hx1, yp + 2, hz1, hx2, yp + 2, hz2, "polished_andesite")
    stairs(g, 91, yp + 1, hz2 + 1, 99, hz2 + 1, "stone_brick", "north")
    stairs(g, 91, yp + 2, hz2, 99, hz2, "stone_brick", "north")
    fy = yp + 3
    bx1, bz1, bx2, bz2 = hx1 + 3, hz1 + 3, hx2 - 3, hz2 - 4
    g.fill(hx1 + 1, yp + 2, hz1 + 1, hx2 - 1, yp + 2, hz2 - 2, "dark_oak_planks")
    # veranda posts and railing
    for x in range(hx1 + 1, hx2, 4):
        for zz in (hz1 + 1, hz2 - 2):
            g.fill(x, fy, zz, x, fy + 7, zz, "dark_oak_log", axis="y")
    for zz in range(hz1 + 1, hz2 - 1, 4):
        for x in (hx1 + 1, hx2 - 1):
            g.fill(x, fy, zz, x, fy + 7, zz, "dark_oak_log", axis="y")
    for (xa, za, xb, zb) in ((hx1 + 1, hz1 + 1, hx2 - 1, hz1 + 1), (hx1 + 1, hz2 - 2, hx2 - 1, hz2 - 2),
                             (hx1 + 1, hz1 + 1, hx1 + 1, hz2 - 2), (hx2 - 1, hz1 + 1, hx2 - 1, hz2 - 2)):
        g.replace(xa, fy, za, xb, fy, zb, "dark_oak_fence")
    g.fill(92, fy, hz2 - 2, 98, fy, hz2 - 2, VOID)
    # walls: white plaster between dark posts, lattice doors on the front
    box_walls(g, bx1, bz1, bx2, bz2, fy, fy + 6, "white_concrete")
    for x in range(bx1, bx2 + 1, 3):
        for zz in (bz1, bz2):
            g.fill(x, fy, zz, x, fy + 6, zz, "dark_oak_log", axis="y")
    for zz in range(bz1, bz2 + 1, 3):
        for x in (bx1, bx2):
            g.fill(x, fy, zz, x, fy + 6, zz, "dark_oak_log", axis="y")
    g.fill(bx1, fy + 6, bz1, bx2, fy + 6, bz1, "dark_oak_log", axis="x")
    g.fill(bx1, fy + 6, bz2, bx2, fy + 6, bz2, "dark_oak_log", axis="x")
    for x in range(bx1 + 1, bx2, 3):
        g.fill(x, fy, bz2, x + 1, fy + 4, bz2, "dark_oak_fence")
    for x in (93, 94, 96, 97):
        g.fill(x, fy, bz2, x, fy + 3, bz2, VOID)
    g.fill(95, fy, bz2, 95, fy + 3, bz2, VOID)
    windows(g, bx1, bz1, bx2, bz2, fy + 2, 2, "dark_oak_fence", 3, 2, 0, "ew")
    # interior: polished floor, altar dais, candles and hanging lanterns
    g.fill(bx1 + 1, yp + 2, bz1 + 1, bx2 - 1, yp + 2, bz2 - 1, "spruce_planks")
    g.fill(bx1 + 1, fy + 6, bz1 + 1, bx2 - 1, fy + 6, bz2 - 1, "dark_oak_planks")
    g.fill(89, fy, bz1 + 1, 101, fy, bz1 + 3, "dark_oak_planks")
    g.fill(92, fy + 1, bz1 + 1, 98, fy + 1, bz1 + 2, "dark_oak_slab", type="bottom", waterlogged="false")
    g.fill(94, fy + 1, bz1 + 1, 96, fy + 3, bz1 + 1, "gold_block")
    g.set(95, fy + 4, bz1 + 1, "gold_block")
    for x in (90, 100):
        g.set(x, fy + 1, bz1 + 2, "candle", candles="4", lit="true", waterlogged="false")
    for x in range(bx1 + 3, bx2 - 1, 6):
        for zz in (bz1 + 5, bz2 - 3):
            g.set(x, fy + 5, zz, "chain", axis="y")
            g.set(x, fy + 4, zz, "lantern", hanging="true", waterlogged="false")
    g.fill(hx1 + 1, fy + 8, hz1 + 1, hx2 - 1, fy + 8, hz2 - 2, "dark_oak_planks")
    g.fill(hx1 + 1, fy + 7, hz1 + 1, hx2 - 1, fy + 7, hz1 + 1, "dark_oak_log", axis="x")
    g.fill(hx1 + 1, fy + 7, hz2 - 2, hx2 - 1, fy + 7, hz2 - 2, "dark_oak_log", axis="x")
    irimoya(g, hx1 + 1, hz1 + 1, hx2 - 1, hz2 - 2, fy + 9, "deepslate_tile", over=3, hip_levels=4)
    # incense burner and the leyline point in front of the hall
    g.fill(94, yp + 1, 119, 96, yp + 1, 121, "stone_bricks")
    g.set(95, yp + 2, 120, "cauldron")
    g.set(95, yp + 1, 124, "grailwar:leyline_anchor")
    g.mark("leyline_ryuudou", 95, yp + 1, 124)
    for zz in range(116, 132, 5):
        for x in (91, 99):
            stone_lantern(g, x, zz, yp + 1)

    # -------- bell tower (west)
    tx1, tz1, tx2, tz2 = 63, 116, 71, 124
    g.fill(tx1, yp + 1, tz1, tx2, yp + 2, tz2, "stone_bricks")
    for x in (tx1 + 1, tx2 - 1):
        for zz in (tz1 + 1, tz2 - 1):
            g.fill(x, yp + 3, zz, x, yp + 9, zz, "dark_oak_log", axis="y")
    g.fill(tx1 + 1, yp + 10, tz1 + 1, tx2 - 1, yp + 10, tz2 - 1, "dark_oak_planks")
    g.fill(67, yp + 9, tz1 + 1, 67, yp + 9, tz2 - 1, "dark_oak_log", axis="z")
    g.set(67, yp + 8, 120, "bell", attachment="ceiling", facing="north", powered="false")
    g.fill(66, yp + 3, 119, 68, yp + 3, 121, "polished_andesite")
    irimoya(g, tx1 + 1, tz1 + 1, tx2 - 1, tz2 - 1, yp + 11, "deepslate_tile", over=2, hip_levels=2)

    # -------- five-storey pagoda (east)
    cx, cz = 120, 120
    g.fill(cx - 6, yp + 1, cz - 6, cx + 6, yp + 2, cz + 6, "stone_bricks")
    stairs(g, cx - 2, yp + 1, cz + 7, cx + 2, cz + 7, "stone_brick", "north")
    y = yp + 3
    for tier in range(5):
        r = 4 - (tier + 1) // 2
        box_walls(g, cx - r, cz - r, cx + r, cz + r, y, y + 3, "white_concrete")
        corner_posts(g, cx - r, cz - r, cx + r, cz + r, y, y + 3, "red_terracotta")
        for k in (-r + 2, r - 2):
            g.fill(cx + k, y, cz - r, cx + k, y + 3, cz - r, "red_terracotta")
            g.fill(cx + k, y, cz + r, cx + k, y + 3, cz + r, "red_terracotta")
        g.fill(cx - 1, y, cz + r, cx + 1, y + 2, cz + r, "spruce_trapdoor", facing="south", half="bottom",
               open="true", powered="false", waterlogged="false")
        g.fill(cx - r, y + 3, cz - r, cx + r, y + 3, cz + r, "dark_oak_planks")
        hip(g, cx - r, cz - r, cx + r, cz + r, y + 4, "deepslate_tile", over=2, levels=2)
        g.fill(cx - r + 1, y + 5, cz - r + 1, cx + r - 1, y + 5, cz + r - 1, "dark_oak_planks")
        y += 6
    g.fill(cx, y, cz, cx, y + 1, cz, "polished_blackstone")
    g.fill(cx, y + 2, cz, cx, y + 9, cz, "lightning_rod", facing="up", powered="false", waterlogged="false")
    g.set(cx, y + 10, cz, "gold_block")

    # -------- lodging hall (kuri) and the pond
    kx1, kz1, kx2, kz2 = 60, 95, 75, 109
    g.fill(kx1, yp, kz1, kx2, yp, kz2, "spruce_planks")
    box_walls(g, kx1, kz1, kx2, kz2, yp + 1, yp + 4, "white_concrete")
    g.fill(kx1, yp + 1, kz1, kx2, yp + 1, kz2, "dark_oak_planks")
    corner_posts(g, kx1, kz1, kx2, kz2, yp + 1, yp + 4, "dark_oak_log")
    windows(g, kx1, kz1, kx2, kz2, yp + 2, 2, "white_stained_glass_pane", 3, 2, 1)
    g.fill(68, yp + 1, kz2, 68, yp + 2, kz2, VOID)
    interior_lights(g, kx1, kz1, kx2, kz2, yp + 3)
    irimoya(g, kx1, kz1, kx2, kz2, yp + 5, "deepslate_tile", over=2, hip_levels=2)
    for x in range(110, 131):
        for z in range(94, 111):
            d = ((x - 120) / 10.5) ** 2 + ((z - 102) / 8) ** 2 + 0.15 * math.sin(x * 0.9 + z)
            if d < 1:
                g.set(x, yp, z, "water", level=0)
                g.set(x, yp - 1, z, "mud" if d < 0.6 else "gravel")
                if d < 0.6:
                    g.set(x, yp - 2, z, "water", level=0)
                    g.set(x, yp - 1, z, "water", level=0)
                    g.set(x, yp - 3, z, "mud")
                if rng.random() < 0.06:
                    g.set(x, yp + 1, z, "lily_pad")
            elif d < 1.35:
                g.set(x, yp, z, rng.choice(("mossy_cobblestone", "andesite", "moss_block", "stone")))
                if rng.random() < 0.15:
                    g.set(x, yp + 1, z, rng.choice(("mossy_cobblestone", "andesite")))
    for x, z in ((66, 133), (126, 134), (62, 128), (127, 96), (106, 96)):
        pine(g, x, z, yp + 1, Random(x * z))
    g.reserved.append((px1 - 2, pz1 - 2, px2 + 2, pz2 + 2))


def mountain_forest(g, plateau, forest):
    px1, pz1, px2, pz2, _ = plateau
    rng = Random(12)

    def avoid(x, z):
        return (px1 - 3 <= x <= px2 + 3 and pz1 - 3 <= z <= pz2 + 3) or (89 <= x <= 101 and z >= pz2)

    forest(g, 2, 2, 192, 186, 0.62, rng, avoid, ("oak", "spruce", "spruce", "birch", "dark_oak", "maple"))


# ============================================================================================ entry
def build(g, roads, plateau):
    from gen_cities import forest
    arch_bridge(g)
    footbridge(g)
    temple(g, plateau)
    mountain_forest(g, plateau, forest)
    import fuyuki_miyama as mi
    mi.emiya_residence(g)
    mi.tohsaka_residence(g)
    mi.matou_residence(g)
    mi.academy(g)
    mi.arcade(g)
    mi.miyama_blocks(g)
    import fuyuki_shinto as sh
    sh.build(g, roads)
    g.mark("spawn", 282, Y, 192)
