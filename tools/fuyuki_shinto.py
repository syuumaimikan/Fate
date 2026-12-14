"""Shinto (east bank): elevated railway and station, towers, mall, central park, hill church, harbour.
Original designs at roughly 1 block = 1 m."""
import math
from random import Random

from citylib import (AIR, VOID, View, bench, box_walls, bush, bus, car, conifer, container, corner_posts, door,
                     flat_roof, full, gable, hedge, hip, interior_lights, lamp_post, light, pyramid, sakura, slab, slabs,
                     stair, stairs, stone_lantern, tree, vending, windows)
from fuyuki_houses import kids_park

G = 10
Y = G + 1
DECK = G + 9

STYLES = {
    "blue": ("light_blue_stained_glass", "light_gray_concrete", "smooth_stone"),
    "dark": ("gray_stained_glass", "polished_deepslate", "black_concrete"),
    "white": ("glass", "white_concrete", "white_concrete"),
    "teal": ("cyan_stained_glass", "white_concrete", "light_gray_concrete"),
    "bronze": ("brown_stained_glass", "smooth_sandstone", "cut_sandstone"),
    "black": ("black_stained_glass", "polished_blackstone", "polished_blackstone"),
}


# ============================================================================================ towers
def tower(g, x1, z1, x2, z2, floors, style, rng, tiers=((0, 0),), crown="helipad", mullion=3, lobby=True):
    glass, frame, band = STYLES[style]
    fh = 4
    top_f = floors
    for ti, (start, inset) in enumerate(tiers):
        end = tiers[ti + 1][0] if ti + 1 < len(tiers) else top_f
        a1, b1, a2, b2 = x1 + inset, z1 + inset, x2 - inset, z2 - inset
        ya, yb = G + start * fh, G + end * fh
        box_walls(g, a1, b1, a2, b2, ya + 1, yb, glass)
        for x in range(a1, a2 + 1):
            if (x - a1) % mullion == 0 or x == a2:
                g.fill(x, ya + 1, b1, x, yb, b1, frame)
                g.fill(x, ya + 1, b2, x, yb, b2, frame)
        for z in range(b1, b2 + 1):
            if (z - b1) % mullion == 0 or z == b2:
                g.fill(a1, ya + 1, z, a1, yb, z, frame)
                g.fill(a2, ya + 1, z, a2, yb, z, frame)
        for f in range(start, end + 1):
            y0 = G + f * fh
            if f < end:
                g.fill(a1 + 1, y0, b1 + 1, a2 - 1, y0, b2 - 1, "smooth_stone")
                interior_lights(g, a1 + 1, b1 + 1, a2 - 1, b2 - 1, y0 + 3, 7, rng.choice((11, 13, 15)))
            box_walls(g, a1, b1, a2, b2, y0, y0, band)
        # setback terrace on the floor below this tier
        if ti:
            pa1, pb1, pa2, pb2 = x1 + tiers[ti - 1][1], z1 + tiers[ti - 1][1], x2 - tiers[ti - 1][1], z2 - tiers[ti - 1][1]
            g.fill(pa1, ya, pb1, pa2, ya, pb2, "smooth_stone")
            box_walls(g, pa1, pb1, pa2, pb2, ya + 1, ya + 1, "glass_pane")
    # core
    cx, cz = (x1 + x2) // 2, (z1 + z2) // 2
    box_walls(g, cx - 2, cz - 2, cx + 2, cz + 2, G + 1, G + top_f * fh, "light_gray_concrete")
    # lobby: double-height glazing and doors on every side
    if lobby:
        a1, b1, a2, b2 = x1 + tiers[0][1], z1 + tiers[0][1], x2 - tiers[0][1], z2 - tiers[0][1]
        g.fill(a1 + 1, G + fh, b1 + 1, a2 - 1, G + fh, b2 - 1, VOID)
        g.fill(cx - 2, G + fh, cz - 2, cx + 2, G + fh, cz + 2, "light_gray_concrete")
        box_walls(g, a1, b1, a2, b2, G + 1, G + 2 * fh - 1, "glass")
        for x in range(a1, a2 + 1, 6):
            g.fill(x, G + 1, b1, x, G + 2 * fh - 1, b1, frame)
            g.fill(x, G + 1, b2, x, G + 2 * fh - 1, b2, frame)
        for z in range(b1, b2 + 1, 6):
            g.fill(a1, G + 1, z, a1, G + 2 * fh - 1, z, frame)
            g.fill(a2, G + 1, z, a2, G + 2 * fh - 1, z, frame)
        for (x, z) in ((cx, b1), (cx, b2), (a1, cz), (a2, cz)):
            g.fill(x - (1 if z in (b1, b2) else 0), G + 1, z - (0 if z in (b1, b2) else 1),
                   x + (1 if z in (b1, b2) else 0), G + 3, z + (0 if z in (b1, b2) else 1), VOID)
        g.fill(a1, G, b1, a2, G, b2, "polished_andesite")
    # roof and crown
    inset = tiers[-1][1]
    a1, b1, a2, b2 = x1 + inset, z1 + inset, x2 - inset, z2 - inset
    yt = G + top_f * fh
    g.fill(a1, yt, b1, a2, yt, b2, "gray_concrete")
    box_walls(g, a1, b1, a2, b2, yt + 1, yt + 1, frame)
    mx, mz = (a1 + a2) // 2, (b1 + b2) // 2
    if crown == "helipad":
        r = min(a2 - a1, b2 - b1) // 2 - 2
        for x in range(a1 + 1, a2):
            for z in range(b1 + 1, b2):
                d = math.hypot(x - mx, z - mz)
                if abs(d - r) < 0.6:
                    g.set(x, yt, z, "yellow_concrete")
        for dz in range(-3, 4):
            g.set(mx - 2, yt, mz + dz, "white_concrete")
            g.set(mx + 2, yt, mz + dz, "white_concrete")
        for dx in range(-1, 2):
            g.set(mx + dx, yt, mz, "white_concrete")
        for (x, z) in ((a1 + 1, b1 + 1), (a2 - 1, b2 - 1)):
            g.fill(x, yt + 1, z, x, yt + 4, z, "iron_bars")
            g.set(x, yt + 5, z, "redstone_block")
    elif crown == "spire":
        g.fill(mx - 3, yt + 1, mz - 3, mx + 3, yt + 4, mz + 3, frame)
        g.fill(mx - 1, yt + 5, mz - 1, mx + 1, yt + 8, mz + 1, frame)
        g.fill(mx, yt + 9, mz, mx, yt + 20, mz, "iron_bars")
        g.fill(mx, yt + 21, mz, mx, yt + 23, mz, "lightning_rod", facing="up", powered="false", waterlogged="false")
        g.set(mx, yt + 15, mz, "redstone_block")
        g.set(mx, yt + 9, mz, "redstone_block")
    elif crown == "plain":
        g.fill(mx - 4, yt + 1, mz - 3, mx + 4, yt + 5, mz + 3, "light_gray_concrete")
        for x in range(mx - 4, mx + 5, 2):
            g.set(x, yt + 5, mz - 4, "iron_bars")
        g.fill(a2 - 3, yt + 1, b1 + 2, a2 - 3, yt + 9, b1 + 2, "iron_bars")
        g.set(a2 - 3, yt + 10, b1 + 2, "redstone_block")
    elif crown == "lantern":
        for k in range(4):
            box_walls(g, a1 + 2 + 2 * k, b1 + 2 + 2 * k, a2 - 2 - 2 * k, b2 - 2 - 2 * k, yt + 1 + 2 * k, yt + 2 + 2 * k,
                      glass if k % 2 == 0 else frame)
            g.fill(a1 + 3 + 2 * k, yt + 2 + 2 * k, b1 + 3 + 2 * k, a2 - 3 - 2 * k, yt + 2 + 2 * k, b2 - 3 - 2 * k,
                   "sea_lantern" if k == 3 else VOID)
    # rooftop plant boxes
    if crown != "lantern":
        g.fill(a1 + 2, yt + 1, b1 + 2, a1 + 5, yt + 3, b1 + 4, "light_gray_concrete")
        g.fill(a2 - 5, yt + 1, b2 - 4, a2 - 2, yt + 2, b2 - 2, "light_gray_concrete")
    g.reserved.append((x1 - 1, z1 - 1, x2 + 1, z2 + 1))
    return yt


def plaza(g, x1, z1, x2, z2, rng, trees=True):
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            g.set(x, G, z, "polished_andesite" if (x // 3 + z // 3) % 2 else "polished_granite")
    if trees:
        for x in range(x1 + 3, x2 - 2, 9):
            for z in (z1 + 2, z2 - 2):
                g.set(x, G, z, "grass_block")
                tree(g, x, z, Y, rng.choice(("birch", "oak")), rng, 0.85)


# ============================================================================================ railway
def railway(g, roads):
    xa, xb = 452, 463
    for z in range(g.D):
        g.fill(xa, DECK, z, xb, DECK, z, "smooth_stone")
        g.fill(xa + 1, DECK + 1, z, xb - 1, DECK + 1, z, "gravel")
        for x in (455, 460):
            g.set(x, DECK + 2, z, "rail", shape="north_south", waterlogged="false")
        for x in (xa, xb):
            g.fill(x, DECK + 1, z, x, DECK + 2, z, "light_gray_concrete")
            g.set(x, DECK - 1, z, "light_gray_concrete")
        if z % 16 == 0:
            for x in (xa, xb):
                g.fill(x, DECK + 3, z, x, DECK + 7, z, "iron_bars")
            g.fill(xa, DECK + 8, z, xb, DECK + 8, z, "iron_bars")
        for x in (455, 460):
            g.set(x, DECK + 7, z, "chain", axis="z")
    for z in range(4, g.D - 2, 20):
        if 118 <= z <= 190 or roads.cw[457, z] or roads.cw[457, z + 1]:
            continue
        g.fill(456, Y, z, 459, DECK - 2, z + 1, "light_gray_concrete")
        g.fill(xa, DECK - 1, z, xb, DECK - 1, z + 1, "light_gray_concrete")
        g.fill(455, DECK - 2, z, 460, DECK - 2, z + 1, "light_gray_concrete")
    g.reserved.append((xa, 0, xb, g.D - 1))


def station(g, rng):
    """Shinto Station: concourse under the viaduct, side platforms with canopies, a parked train."""
    z1, z2 = 120, 189
    sx1, sx2 = 440, 475
    # platforms
    g.fill(444, DECK, z1, 471, DECK, z2, "smooth_stone")
    for (pa, pb, edge, tactile) in ((444, 453, 453, 452), (462, 471, 462, 463)):
        g.fill(pa, DECK + 1, z1, pb, DECK + 2, z2, "smooth_stone")
        g.fill(tactile, DECK + 2, z1, tactile, DECK + 2, z2, "yellow_terracotta")
        g.fill(edge, DECK + 2, z1, edge, DECK + 2, z2, "white_concrete")
        mid = (pa + pb) // 2
        for z in range(z1 + 3, z2, 9):
            g.fill(mid, DECK + 3, z, mid, DECK + 7, z, "light_gray_concrete")
            bench(g, mid + 1, z + 3, DECK + 3, "east", 2, "z")
        g.fill(pa, DECK + 8, z1, pb, DECK + 8, z2, "smooth_quartz_slab", type="bottom", waterlogged="false")
        for z in range(z1 + 2, z2, 6):
            g.set(mid, DECK + 7, z, "end_rod", facing="down")
        for z in range(z1 + 8, z2 - 4, 18):
            g.fill(mid - 2, DECK + 6, z, mid + 2, DECK + 6, z, "white_concrete")
    g.fill(454, DECK + 1, z1, 454, DECK + 2, z2, VOID)
    g.fill(461, DECK + 1, z1, 461, DECK + 2, z2, VOID)
    for x in (452, 463):
        g.fill(x, DECK + 1, z1, x, DECK + 2, z2, "smooth_stone")
    # station hall
    g.fill(sx1, G, z1 + 2, sx2, G, z2 - 2, "polished_andesite")
    box_walls(g, sx1, z1 + 2, sx2, z2 - 2, Y, DECK - 1, "glass")
    for x in range(sx1, sx2 + 1, 5):
        g.fill(x, Y, z1 + 2, x, DECK - 1, z1 + 2, "white_concrete")
        g.fill(x, Y, z2 - 2, x, DECK - 1, z2 - 2, "white_concrete")
    for z in range(z1 + 2, z2 - 1, 5):
        g.fill(sx1, Y, z, sx1, DECK - 1, z, "white_concrete")
        g.fill(sx2, Y, z, sx2, DECK - 1, z, "white_concrete")
    for x in (sx1, sx2):
        g.fill(x, Y, 148, x, Y + 3, 160, VOID)
    g.fill(sx1 + 1, DECK - 1, z1 + 3, sx2 - 1, DECK - 1, z2 - 3, "smooth_stone")
    interior_lights(g, sx1, z1 + 2, sx2, z2 - 2, DECK - 2, 6, 15)
    # ticket gates and machines
    for x in range(sx1 + 6, sx2 - 5, 2):
        g.set(x, Y, 140, "smooth_quartz")
        g.set(x, Y, 168, "smooth_quartz")
    for z in range(z1 + 6, 136, 2):
        vending(g, sx1 + 1, z, Y, "east", "white")
    g.fill(452, Y, 128, 463, DECK - 2, 133, "light_gray_concrete")
    # stairs up to both platforms
    for (x0, x1_) in ((446, 448), (465, 467)):
        rise = DECK + 2 - G
        for i in range(rise):
            z = 172 - i
            stairs(g, x0, Y + i, z, x1_, z, "smooth_quartz", "north")
            g.fill(x0, Y, z, x1_, Y + i - 1, z, "smooth_stone") if i else None
        g.fill(x0, DECK - 1, 172 - rise, x1_, DECK + 2, 172, VOID)
        for i in range(rise):
            stairs(g, x0, Y + i, 172 - i, x1_, 172 - i, "smooth_quartz", "north")
        g.fill(x0 - 1, Y, 172 - rise, x0 - 1, DECK + 3, 172, "glass_pane")
        g.fill(x1_ + 1, Y, 172 - rise, x1_ + 1, DECK + 3, 172, "glass_pane")
    # name board and clock on the west front
    g.fill(sx1, DECK - 4, 140, sx1, DECK - 2, 168, "white_concrete")
    g.fill(sx1, DECK - 4, 140, sx1, DECK - 4, 168, "blue_concrete")
    for z in (150, 154, 158):
        g.sign(sx1 - 1, DECK - 3, z, ["新都駅", "SHINTO STATION"], facing="west")
    g.sign(sx2 + 1, DECK - 3, 154, ["新都駅", "SHINTO STATION"], facing="east")
    for dz in range(-3, 4):
        for dy in range(-3, 4):
            r = math.hypot(dz, dy)
            if r < 3.4:
                g.set(sx1 - 1, DECK + 5 + dy, 154 + dz, "quartz_block" if r > 2.4 else "white_concrete")
    g.fill(sx1 - 1, DECK + 5, 154, sx1 - 1, DECK + 7, 154, "black_concrete")
    g.fill(sx1 - 1, DECK + 5, 155, sx1 - 1, DECK + 5, 156, "black_concrete")
    g.fill(sx1, DECK + 1, 150, sx1, DECK + 9, 158, "white_concrete")
    # a commuter train standing at the east track
    for c in range(3):
        za, zb = 124 + c * 21, 143 + c * 21
        for z in range(za, zb + 1):
            for x in (459, 460, 461):
                g.set(x, DECK + 3, z, "light_gray_concrete")
                g.set(x, DECK + 4, z, "lime_concrete" if x != 460 else "white_concrete")
                g.set(x, DECK + 5, z, ("black_stained_glass" if (z - za) % 5 else "white_concrete") if x != 460 else "white_concrete")
                g.set(x, DECK + 6, z, "light_gray_concrete")
            if (z - za) % 7 == 3:
                for x in (459, 461):
                    g.set(x, DECK + 4, z, "gray_stained_glass")
                    g.set(x, DECK + 5, z, "gray_stained_glass")
        for x in (459, 460, 461):
            for z in (za, zb):
                g.set(x, DECK + 5, z, "black_stained_glass")
        g.fill(460, DECK + 7, za + 6, 460, DECK + 8, za + 6, "iron_bars")
    for x in (459, 461):
        g.set(x, DECK + 4, 124, "sea_lantern")
        g.set(x, DECK + 4, 185, "sea_lantern")
    g.mark("shinto_station", sx1 - 4, Y, 154)
    g.reserved.append((sx1, z1, sx2, z2))


def station_plaza(g, rng):
    x1, z1, x2, z2 = 380, 120, 439, 189
    plaza(g, x1, z1, x2, z2, rng, trees=False)
    # bus bays with shelters
    g.fill(x1 + 2, G, z1 + 1, x2 - 2, G, z1 + 9, "gray_concrete")
    g.fill(x1 + 2, G, z1 + 10, x2 - 2, G, z1 + 12, "smooth_stone")
    for x in range(x1 + 4, x2 - 6, 14):
        slabs(g, x, Y + 3, z1 + 10, x + 8, z1 + 12, "smooth_stone", "top")
        for xx in (x, x + 8):
            g.fill(xx, Y, z1 + 12, xx, Y + 2, z1 + 12, "iron_bars")
        bench(g, x + 2, z1 + 11, Y, "north", 4)
    for i, x in enumerate((x1 + 5, x1 + 21, x1 + 37)):
        bus(g, x, z1 + 3, Y, "x", 11, ("lime_concrete", "orange_concrete", "light_blue_concrete")[i])
    # taxi pool
    g.fill(x1 + 2, G, z2 - 9, x2 - 2, G, z2 - 1, "gray_concrete")
    for x in range(x1 + 4, x2 - 6, 6):
        car(g, x, z2 - 6, Y, "x", "yellow" if x % 12 < 6 else "black")
    # clock tower and planting
    cx, cz = 410, 155
    g.fill(cx - 1, Y, cz - 1, cx + 1, Y + 13, cz + 1, "stone_bricks")
    g.fill(cx - 1, Y + 14, cz - 1, cx + 1, Y + 14, cz + 1, "polished_andesite")
    g.fill(cx - 1, Y + 11, cz - 1, cx + 1, Y + 13, cz + 1, "quartz_block")
    g.set(cx, Y + 15, cz, "lantern", hanging="false", waterlogged="false")
    for (x, z) in ((cx - 12, cz - 12), (cx + 12, cz - 12), (cx - 12, cz + 12), (cx + 12, cz + 12)):
        g.fill(x - 2, G, z - 2, x + 2, G, z + 2, "grass_block")
        sakura(g, x, z, Y, rng, 0.9)
        for k in range(4):
            bench(g, x - 2, z + 3, Y, "north", 2)
    g.sign(x1 + 2, Y, cz, ["新都駅前広場", "Station Plaza"], rotation=4)
    g.reserved.append((x1, z1, x2, z2))


# ============================================================================================== mall
def mall(g, rng):
    x1, z1, x2, z2 = 384, 216, 447, 300
    fh, floors = 5, 5
    top = G + fh * floors
    g.fill(380, G, 212, 451, G, 329, "polished_andesite")
    ax1, ax2, az1, az2 = 404, 427, 232, 284
    for f in range(floors):
        y0 = G + f * fh
        g.fill(x1, y0, z1, x2, y0, z2, "smooth_quartz" if f else "polished_diorite")
        box_walls(g, x1, z1, x2, z2, y0 + 1, y0 + fh - 1, "white_concrete")
        windows(g, x1, z1, x2, z2, y0 + 2, 2, "light_blue_stained_glass_pane", 4, 3, 1, "nsew")
        if f:
            g.fill(ax1, y0, az1, ax2, y0, az2, VOID)
            for (a, b, c, d) in ((ax1, az1, ax2, az1), (ax1, az2, ax2, az2), (ax1, az1, ax1, az2), (ax2, az1, ax2, az2)):
                g.fill(a, y0 + 1, b, c, y0 + 1, d, "white_stained_glass_pane")
        # shops lining the atrium
        for x in range(x1 + 2, ax1 - 2, 8):
            g.fill(x, y0 + 1, az1, x, y0 + 4, az2, "white_concrete")
            color = rng.choice(("red", "orange", "yellow", "lime", "cyan", "light_blue", "pink", "purple"))
            g.fill(x + 1, y0 + 4, az1, x + 7, y0 + 4, az1, f"{color}_concrete")
        for x in range(ax2 + 3, x2 - 1, 8):
            g.fill(x, y0 + 1, az1, x, y0 + 4, az2, "white_concrete")
        interior_lights(g, x1, z1, x2, z2, y0 + fh - 1, 6, 15)
    # escalators in the atrium
    for f in range(floors - 1):
        y0 = G + f * fh
        x = ax1 + 4 + (f % 2) * 12
        for i in range(fh):
            stairs(g, x, y0 + 1 + i, az1 + 10 + i, x + 1, az1 + 10 + i, "smooth_quartz", "south")
            g.fill(x - 1, y0 + 1 + i, az1 + 10 + i, x - 1, y0 + 2 + i, az1 + 10 + i, "glass_pane")
            g.fill(x + 2, y0 + 1 + i, az1 + 10 + i, x + 2, y0 + 2 + i, az1 + 10 + i, "glass_pane")
    # glass atrium front with entrance
    g.fill(ax1, Y, z1, ax2, top + 4, z1, "glass")
    for x in range(ax1, ax2 + 1, 4):
        g.fill(x, Y, z1, x, top + 4, z1, "smooth_quartz")
    g.fill(ax1, top + 4, z1, ax2, top + 4, z1 + 16, "glass")
    g.fill(ax1 + 8, Y, z1, ax2 - 8, Y + 3, z1, VOID)
    for f in range(floors):
        g.fill(ax1 + 1, G + f * fh, z1 + 1, ax2 - 1, G + f * fh, z1 + 14, VOID) if f else None
    # brand panels on the facade
    for i, (xa, color) in enumerate(((x1 + 3, "red"), (x1 + 15, "blue"), (ax2 + 5, "orange"), (ax2 + 17, "green"))):
        g.fill(xa, G + 14, z1 - 1, xa + 8, G + 19, z1 - 1, f"{color}_concrete")
        g.fill(xa + 2, G + 16, z1 - 1, xa + 6, G + 17, z1 - 1, "white_concrete")
    # rooftop car park
    g.fill(x1, top, z1, x2, top, z2, "gray_concrete")
    box_walls(g, x1, z1, x2, z2, top + 1, top + 1, "smooth_stone")
    for x in range(x1 + 3, x2 - 2, 3):
        for z in (z1 + 22, z1 + 44, z1 + 66):
            g.fill(x, top, z - 3, x, top, z + 3, "white_concrete")
            if rng.random() < 0.55:
                car(g, x + 1, z - 2, top + 1, "z", rng=rng)
    for x in range(x1 + 6, x2, 16):
        lamp_post(g, x, z1 + 33, top + 1, 4, "sea_lantern")
    g.fill(x2 - 10, top + 1, z1 + 2, x2 - 2, top + 8, z1 + 4, "white_concrete")
    g.sign(x2 - 6, top + 6, z1 + 1, ["新都ショッピングセンター", "Shinto Shopping Center"], facing="north")
    # ground car park
    for x in range(382, 450, 3):
        g.fill(x, G, 304, x, G, 310, "white_concrete")
        g.fill(x, G, 318, x, G, 324, "white_concrete")
        for z in (305, 319):
            if rng.random() < 0.6 and x + 2 < 450:
                car(g, x + 1, z, Y, "z", rng=rng)
    g.mark("shinto_mall", (ax1 + ax2) // 2, Y, z1 - 3)
    g.reserved.append((380, 212, 451, 329))


# ============================================================================================== park
def central_park(g, rng):
    x1, z1, x2, z2 = 380, 344, 521, 469
    g.fill(x1, G, z1, x2, G, z2, "grass_block")
    cx, cz = 416, 406
    px, pz = 492, 410

    def path(x, z, w=2, mat="dirt_path"):
        for dx in range(-w // 2, w - w // 2):
            for dz in range(-w // 2, w - w // 2):
                if x1 <= x + dx <= x2 and z1 <= z + dz <= z2:
                    g.set(x + dx, G, z + dz, mat)

    for x in range(x1, x2 + 1):
        path(x, z1 + 3, 3)
        path(x, z2 - 3, 3)
    for z in range(z1, z2 + 1):
        path(x1 + 3, z, 3)
        path(x2 - 3, z, 3)
    for t in range(0, 101):
        path(round(x1 + 3 + (cx - x1 - 3) * t / 100), round(z1 + 3 + (cz - z1 - 3) * t / 100), 3)
        path(round(x1 + 3 + (cx - x1 - 3) * t / 100), round(z2 - 3 + (cz - z2 + 3) * t / 100), 3)
        path(round(cx + (x2 - 3 - cx) * t / 100), round(cz + (z1 + 3 - cz) * t / 100), 3)
        path(round(cx + (x2 - 3 - cx) * t / 100), round(cz + (z2 - 3 - cz) * t / 100), 3)
    # central plaza with fountain
    for dx in range(-16, 17):
        for dz in range(-16, 17):
            r = math.hypot(dx, dz)
            x, z = cx + dx, cz + dz
            if r <= 15:
                g.set(x, G, z, "polished_andesite" if int(r) % 4 else "stone_bricks")
            if r <= 7:
                g.set(x, G, z, "quartz_block" if r > 6 else "water", **({} if r > 6 else {"level": "0"}))
                if r > 6:
                    slab(g, x, Y, z, "smooth_quartz")
                else:
                    g.set(x, G - 1, z, "light_blue_concrete")
    g.fill(cx - 1, Y, cz - 1, cx + 1, Y + 1, cz + 1, "quartz_block")
    g.fill(cx, Y + 2, cz, cx, Y + 5, cz, "quartz_pillar", axis="y")
    g.set(cx, Y + 6, cz, "sea_lantern")
    for a in range(0, 360, 30):
        x, z = cx + round(13 * math.cos(math.radians(a))), cz + round(13 * math.sin(math.radians(a)))
        lamp_post(g, x, z, Y, 3, "lantern") if a % 60 == 0 else bench(g, x, z, Y, "north", 1)
    for a in range(0, 360, 20):
        x, z = cx + round(19 * math.cos(math.radians(a))), cz + round(19 * math.sin(math.radians(a)))
        sakura(g, x, z, Y, Random(a), 0.9)
    # pond with an island and a wooden bridge
    for x in range(px - 24, px + 25):
        for z in range(pz - 32, pz + 33):
            d = ((x - px) / 21) ** 2 + ((z - pz) / 29) ** 2 + 0.08 * math.sin(x * 0.4 + z * 0.3)
            island = ((x - px - 4) / 5) ** 2 + ((z - pz + 6) / 6) ** 2 < 1
            if d < 1 and not island and x1 <= x <= x2:
                g.set(x, G, z, "water", level=0)
                g.set(x, G - 1, z, "water", level=0)
                g.set(x, G - 2, z, "clay" if d > 0.5 else "mud")
                if rng.random() < 0.03:
                    g.set(x, Y, z, "lily_pad")
            elif d < 1.15 and not island and x1 <= x <= x2:
                g.set(x, G, z, rng.choice(("sand", "gravel", "andesite")))
    tree(g, px + 4, pz - 6, Y, "oak", rng, 1.3)
    for z in range(pz - 30, pz + 31):
        if g.name(px - 6, G, z) == "minecraft:water":
            g.fill(px - 7, G, z, px - 5, G, z, "spruce_planks")
            g.fill(px - 8, Y, z, px - 8, Y, z, "spruce_fence")
            g.fill(px - 4, Y, z, px - 4, Y, z, "spruce_fence")
    # open-air stage
    sx, sz = 400, 450
    g.fill(sx - 8, G, sz - 4, sx + 8, Y, sz + 4, "smooth_stone")
    g.fill(sx - 8, Y + 1, sz + 4, sx + 8, Y + 6, sz + 4, "white_concrete")
    g.fill(sx - 9, Y + 7, sz - 4, sx + 9, Y + 7, sz + 4, "smooth_quartz_slab", type="bottom", waterlogged="false")
    for x in (sx - 8, sx + 8):
        g.fill(x, Y + 1, sz - 4, x, Y + 6, sz - 4, "white_concrete")
    for row in range(3):
        for x in range(sx - 7, sx + 8):
            stair(g, x, Y, sz - 8 - row * 2, "smooth_quartz", "north")
    # trees across the lawns
    for _ in range(320):
        x, z = rng.randint(x1 + 2, x2 - 2), rng.randint(z1 + 2, z2 - 2)
        if 452 <= x <= 463 or g.name(x, G, z) != "minecraft:grass_block" or g.a[x, Y, z] != VOID:
            continue
        if math.hypot(x - cx, z - cz) < 22 or abs(x - sx) < 11 and abs(z - sz) < 13:
            continue
        if any(g.a[x + dx, Y, z + dz] != VOID for dx in (-2, 0, 2) for dz in (-2, 0, 2)
               if x1 <= x + dx <= x2 and z1 <= z + dz <= z2):
            continue
        kind = rng.choice(("oak", "oak", "birch", "spruce", "sakura", "dark_oak"))
        if kind == "spruce":
            conifer(g, x, z, Y, rng)
        elif kind == "sakura":
            sakura(g, x, z, Y, rng)
        else:
            tree(g, x, z, Y, kind, rng, rng.choice((1.0, 1.2, 1.4)))
    for x in range(x1 + 8, x2, 14):
        for z in (z1 + 5, z2 - 5):
            if not 452 <= x <= 463:
                lamp_post(g, x, z, Y, 3, "lantern")
    kids_park(View.lot(g, 500, 446, 518, 466, "n"), rng)
    g.fill(384, Y, 372, 390, Y + 3, 378, "white_concrete")
    gable(g, 384, 372, 390, 378, Y + 4, "dark_prismarine", "x", 1, "white_concrete")
    for x in (x1 + 1,):
        g.sign(x, Y, cz, ["冬木中央公園", "Fuyuki Central Park"], rotation=4)
    g.mark("central_park", cx, Y, cz + 18)
    g.reserved.append((x1, z1, x2, z2))


# ============================================================================================ church
def stairway(g, xa, xb, z_top, y_top, rng, mat="stone_brick"):
    """Stone steps descending southward from (z_top, y_top) to the ground with landings."""
    z, h, steps = z_top, y_top, 0
    while h > G:
        if steps and steps % 8 == 0:
            for _ in range(2):
                g.fill(xa, G + 1, z, xb, h, z, full(mat))
                g.a[xa:xb + 1, h + 1:, z] = VOID
                z += 1
        h -= 1
        steps += 1
        g.fill(xa, G + 1, z, xb, h, z, full(mat))
        stairs(g, xa, h + 1, z, xb, z, mat, "north")
        g.a[xa:xb + 1, h + 2:, z] = VOID
        for x in (xa - 1, xb + 1):
            g.fill(x, G + 1, z, x, h + 2, z, full(mat))
        z += 1
    return z


def church(g, rng):
    """Gothic church on the hill above the harbour, with cemetery and rectory."""
    hx1, hz1, hx2, hz2, hh = 548, 6, 597, 100, 12
    for x in range(522, 600):
        for z in range(0, 126):
            dx = max(hx1 - x, 0, x - hx2)
            dz = max(hz1 - z, 0, z - hz2)
            h = int(round(hh - 0.55 * math.hypot(dx, dz)))
            if h > 0:
                g.raise_column(x, z, h, "grass_block")
                if x >= 598:
                    g.fill(x, Y, z, x, G + h, z, "stone_bricks")
    yc = G + hh
    g.fill(560, yc, 84, 579, yc, 100, "gravel")
    stairway(g, 566, 572, 101, yc, rng)
    g.fill(564, G, 123, 574, G, 125, "gravel")
    g.fill(574, Y, 124, 575, Y + 2, 124, "polished_andesite")
    g.sign(574, Y + 1, 125, ["冬木教会", "Fuyuki Church"], facing="south")
    g.mark("fuyuki_church", 569, Y, 128)
    # nave
    nx1, nz1, nx2, nz2 = 560, 26, 579, 72
    g.fill(nx1, yc, nz1, nx2, yc, nz2, "polished_andesite")
    for x in range(nx1 + 1, nx2):
        for z in range(nz1 + 1, nz2):
            g.set(x, yc, z, "polished_andesite" if (x + z) % 2 else "polished_diorite")
    box_walls(g, nx1, nz1, nx2, nz2, yc + 1, yc + 14, "smooth_quartz")
    box_walls(g, nx1, nz1, nx2, nz2, yc + 1, yc + 2, "stone_bricks")
    colors = ("blue", "light_blue", "red", "purple", "yellow", "magenta", "cyan", "blue", "orange")
    for z in range(nz1 + 4, nz2 - 2, 6):
        for x in (nx1, nx2):
            for y in range(yc + 5, yc + 12):
                for dz in (-1, 0, 1):
                    if y == yc + 11 and dz:
                        continue
                    g.set(x, y, z + dz, f"{rng.choice(colors)}_stained_glass")
        for x, out in ((nx1, -1), (nx2, 1)):
            g.fill(x + out, yc + 1, z + 3, x + out, yc + 12, z + 3, "stone_bricks")
            g.fill(x + 2 * out, yc + 1, z + 3, x + 2 * out, yc + 7, z + 3, "stone_bricks")
            stair(g, x + 2 * out, yc + 8, z + 3, "stone_brick", "east" if out < 0 else "west")
            stair(g, x + out, yc + 13, z + 3, "stone_brick", "east" if out < 0 else "west")
    g.fill(nx1, yc + 15, nz1, nx2, yc + 15, nz2, "smooth_quartz")
    gable(g, nx1, nz1, nx2, nz2, yc + 15, "deepslate_tile", "z", 1, "smooth_quartz")
    # apse
    ax, az, ar = 569.5, nz1, 9.5
    for x in range(nx1, nx2 + 1):
        for z in range(nz1 - 11, nz1 + 1):
            r = math.hypot(x - ax, z - az)
            if r <= ar:
                g.set(x, yc, z, "quartz_block")
                if r > ar - 1.2:
                    g.fill(x, yc + 1, z, x, yc + 12, z, "smooth_quartz")
                    if yc + 5 <= yc + 10 and (x + z) % 3 == 0:
                        g.fill(x, yc + 5, z, x, yc + 10, z, f"{rng.choice(colors)}_stained_glass")
    for k in range(10):
        for x in range(nx1 - 1, nx2 + 2):
            for z in range(nz1 - 12, nz1 + 1):
                r = math.hypot(x - ax, z - az)
                if ar - k + 0.5 >= r > ar - k - 0.8:
                    g.set(x, yc + 13 + k, z, "deepslate_tiles")
    g.fill(nx1 + 1, yc + 1, nz1 - 6, nx2 - 1, yc + 12, nz1, VOID)
    for x in range(nx1 + 1, nx2):
        for z in range(nz1 - 9, nz1 + 1):
            if math.hypot(x - ax, z - az) < ar - 1.2:
                g.fill(x, yc + 1, z, x, yc + 12, z, VOID)
    # interior: chancel, altar, pews, chandeliers, organ
    g.fill(nx1 + 1, yc + 1, nz1 - 6, nx2 - 1, yc + 1, nz1 + 6, "quartz_block")
    stairs(g, nx1 + 1, yc + 1, nz1 + 7, nx2 - 1, nz1 + 7, "quartz", "north")
    g.fill(567, yc + 2, nz1 + 1, 572, yc + 2, nz1 + 2, "quartz_block")
    for x in (567, 572):
        g.set(x, yc + 3, nz1 + 1, "candle", candles="4", lit="true", waterlogged="false")
    g.fill(569, yc + 2, nz1 - 6, 570, yc + 9, nz1 - 6, "gold_block")
    g.fill(567, yc + 7, nz1 - 6, 572, yc + 7, nz1 - 6, "gold_block")
    for z in range(nz1 + 10, nz2 - 4, 2):
        for xa, xb in ((nx1 + 2, 567), (572, nx2 - 2)):
            stairs(g, xa, yc + 1, z, xb, z, "dark_oak", "south")
    g.fill(568, yc + 1, nz1 + 8, 571, yc + 1, nz2 - 1, "red_carpet")
    g.set(569, yc + 1, nz1 + 9, "grailwar:leyline_anchor")
    g.mark("leyline_church", 569, yc + 1, nz1 + 9)
    for z in range(nz1 + 12, nz2 - 4, 12):
        g.fill(569, yc + 10, z, 569, yc + 14, z, "chain", axis="y")
        for dx, dz in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            g.set(569 + dx, yc + 9, z + dz, "lantern", hanging="true", waterlogged="false")
        g.set(569, yc + 9, z, "chain", axis="y")
    for x in range(nx1 + 2, nx2 - 1):
        h = 6 + abs(x - 569) // 2 * -1 + 4
        g.fill(x, yc + 4, nz2 - 1, x, yc + 4 + max(3, h), nz2 - 1, "lightning_rod" if x % 2 else "iron_bars",
               **({"facing": "up", "powered": "false", "waterlogged": "false"} if x % 2 else {}))
    interior_lights(g, nx1, nz1, nx2, nz2, yc + 13, 6, 12)
    # bell tower with rose window and spire
    tx1, tz1, tx2, tz2 = 563, 73, 576, 86
    g.fill(tx1, yc, tz1, tx2, yc, tz2, "polished_andesite")
    box_walls(g, tx1, tz1, tx2, tz2, yc + 1, yc + 34, "smooth_quartz")
    corner_posts(g, tx1, tz1, tx2, tz2, yc + 1, yc + 36, "stone_bricks")
    g.fill(tx1 + 1, yc + 1, tz1, tx2 - 1, yc + 14, tz1, VOID)
    for x in range(567, 573):
        for y in range(yc + 1, yc + 8):
            if y < yc + 7 or 568 <= x <= 571:
                g.set(x, y, tz2, VOID)
    door(g, 568, yc + 1, tz2, "dark_oak", "north", "left")
    door(g, 569, yc + 1, tz2, "dark_oak", "north", "right")
    door(g, 570, yc + 1, tz2, "dark_oak", "north", "left")
    door(g, 571, yc + 1, tz2, "dark_oak", "north", "right")
    stairs(g, 566, yc, tz2 + 1, 573, tz2 + 1, "stone_brick", "north")
    rx, ry = 569.5, yc + 17
    for x in range(tx1 + 1, tx2):
        for y in range(yc + 11, yc + 24):
            r = math.hypot(x - rx, y - ry)
            if r < 5:
                ang = int((math.degrees(math.atan2(y - ry, x - rx)) + 360) // 45)
                block = "yellow_stained_glass" if r < 1.5 else (
                    ("red_stained_glass", "blue_stained_glass")[ang % 2] if r < 3.5 else "purple_stained_glass")
                g.set(x, y, tz2, block)
            elif r < 5.8:
                g.set(x, y, tz2, "stone_bricks")
    for y in range(yc + 27, yc + 33):
        for x in range(567, 573):
            if y < yc + 32 or 568 <= x <= 571:
                for z in (tz1, tz2):
                    g.set(x, y, z, VOID)
        for z in range(tz1 + 4, tz2 - 3):
            if y < yc + 32 or tz1 + 5 <= z <= tz2 - 4:
                for x in (tx1, tx2):
                    g.set(x, y, z, VOID)
    g.fill(tx1 + 1, yc + 26, tz1 + 1, tx2 - 1, yc + 26, tz2 - 1, "dark_oak_planks")
    g.set(569, yc + 31, 79, "bell", attachment="ceiling", facing="north", powered="false")
    g.fill(569, yc + 32, 79, 570, yc + 33, 80, "dark_oak_planks")
    g.fill(tx1, yc + 35, tz1, tx2, yc + 35, tz2, "stone_bricks")
    for x in (tx1, tx2):
        for z in (tz1, tz2):
            g.fill(x, yc + 36, z, x, yc + 38, z, "stone_bricks")
            g.set(x, yc + 39, z, "stone_brick_wall")
    top = pyramid(g, tx1 + 1, tz1 + 1, tx2 - 1, tz2 - 1, yc + 36, "deepslate_tiles", 3)
    g.fill(569, top, 79, 570, top + 4, 80, "gold_block")
    g.fill(569, top + 3, 78, 570, top + 3, 81, "gold_block")
    # cemetery
    for x in range(585, 597, 3):
        for z in range(22, 94, 4):
            g.set(x, yc + 1, z, rng.choice(("chiseled_stone_bricks", "cobblestone_wall", "polished_andesite",
                                            "stone_brick_wall")))
            if rng.random() < 0.5:
                g.set(x, yc + 2, z, "cobblestone_wall")
            if rng.random() < 0.2:
                g.set(x, yc + 1, z + 1, rng.choice(("poppy", "white_tulip", "lily_of_the_valley", "cornflower")))
    for z in range(20, 96, 8):
        conifer(g, 583, z, yc + 1, rng, 13)
    for (a, b, c, d) in ((582, 18, 597, 18), (582, 96, 597, 96), (582, 18, 582, 96)):
        g.fill(a, yc + 1, b, c, yc + 2, d, "iron_bars")
    # rectory
    v = View.lot(g, 538, 28, 555, 48, "e", y=yc)
    box_walls(v, 1, 1, v.w - 2, v.d - 3, yc + 1, yc + 8, "stone_bricks")
    v.fill(2, yc, 2, v.w - 3, yc, v.d - 4, "spruce_planks")
    v.fill(1, yc + 4, 1, v.w - 2, yc + 4, v.d - 3, "spruce_planks")
    windows(v, 1, 1, v.w - 2, v.d - 3, yc + 2, 2, "glass_pane", 3, 1, 1)
    windows(v, 1, 1, v.w - 2, v.d - 3, yc + 6, 2, "glass_pane", 3, 1, 1)
    v.fill(v.w // 2, yc + 1, v.d - 3, v.w // 2, yc + 2, v.d - 3, VOID)
    door(v, v.w // 2, yc + 1, v.d - 3, "spruce", "north")
    interior_lights(v, 1, 1, v.w - 2, v.d - 3, yc + 3, 5, 12)
    gable(v, 1, 1, v.w - 2, v.d - 3, yc + 9, "deepslate_tile", "x", 1, "stone_bricks")
    for (x, z) in ((554, 70), (552, 88), (588, 104), (548, 14), (594, 10)):
        tree(g, x, z, g.top[x, z] + 1, "oak", rng, 1.2)
    for z in range(30, 96, 10):
        lamp_post(g, 558, z, yc + 1, 3, "lantern")
    g.reserved.append((522, 0, 599, 131))


# =========================================================================================== harbour
def warehouse(g, x1, z1, x2, z2, h, rng, number):
    color = rng.choice(("light_gray_concrete", "white_concrete", "cyan_terracotta", "light_blue_terracotta"))
    g.fill(x1, G, z1, x2, G, z2, "smooth_stone")
    box_walls(g, x1, z1, x2, z2, Y, G + h, color)
    for x in range(x1, x2 + 1, 2):
        g.fill(x, Y + 1, z1, x, G + h, z1, "light_gray_concrete" if color != "light_gray_concrete" else "smooth_stone")
        g.fill(x, Y + 1, z2, x, G + h, z2, "light_gray_concrete" if color != "light_gray_concrete" else "smooth_stone")
    for z in range(z1 + 4, z2 - 6, 10):
        g.fill(x2, Y, z, x2, Y + 5, z + 5, "iron_block")
        g.fill(x2, Y, z + 1, x2, Y + 5, z + 4, "smooth_stone")
    windows(g, x1, z1, x2, z2, G + h - 2, 1, "glass_pane", 4, 2, 1)
    interior_lights(g, x1, z1, x2, z2, G + h - 1, 8, 12)
    from fuyuki_houses import hip_low
    gable(g, x1, z1, x2, z2, G + h + 1, "polished_andesite", "z" if z2 - z1 > x2 - x1 else "x", 1, color, pitch=0.5)
    g.sign(x2 + 1, Y + 7, (z1 + z2) // 2, [f"第{number}倉庫", f"Warehouse {number}"], facing="east")
    g.reserved.append((x1, z1, x2, z2))


def gantry_crane(g, cz, colors):
    a, b = colors
    for x in (587, 596):
        for z in (cz - 7, cz + 6):
            for y in range(Y, G + 25):
                for dx in (0, 1):
                    for dz in (0, 1):
                        g.set(x + dx, y, z + dz, a if (y // 4) % 2 else b)
    for z in (cz - 7, cz + 7):
        g.fill(587, G + 23, z, 597, G + 25, z, a)
    for x in (587, 597):
        g.fill(x, G + 23, cz - 7, x, G + 25, cz + 7, a)
    # boom over the berth and back over the yard
    for x in range(572, 636):
        for z in (cz - 1, cz + 1):
            g.set(x, G + 27, z, a)
            g.set(x, G + 29, z, a if x % 3 else b)
        g.set(x, G + 27, cz, a)
        if x % 3 == 0:
            g.fill(x, G + 28, cz - 1, x, G + 28, cz + 1, b)
    g.fill(587, G + 26, cz - 4, 597, G + 26, cz + 4, a)
    g.fill(588, G + 30, cz - 3, 596, G + 33, cz + 3, "white_concrete")
    windows(g, 588, cz - 3, 596, cz + 3, G + 31, 1, "glass_pane", 2, 1, 0)
    # A-frame and stays
    for x in (590, 594):
        g.fill(x, G + 30, cz, x, G + 42, cz, a)
    g.fill(590, G + 42, cz, 594, G + 42, cz, a)
    for (xe, ye) in ((634, G + 29), (573, G + 29)):
        n = abs(xe - 592)
        for t in range(n + 1):
            g.set(round(592 + (xe - 592) * t / n), round(G + 42 + (ye - G - 42) * t / n), cz, "iron_bars")
    g.fill(612, G + 24, cz - 1, 614, G + 26, cz + 1, "glass")
    g.fill(612, G + 26, cz - 1, 614, G + 26, cz + 1, a)
    g.fill(622, G + 18, cz, 622, G + 26, cz, "chain", axis="y")
    g.fill(619, G + 17, cz - 3, 625, G + 17, cz + 3, b)
    g.set(592, G + 43, cz, "redstone_block")


def cargo_ship(g, rng):
    x1, x2, z1, z2 = 606, 630, 352, 462
    cxm = (x1 + x2) / 2
    hw = (x2 - x1) / 2
    for z in range(z1, z2 + 1):
        taper = 1.0 if z < z2 - 14 else max(0.15, (z2 - z) / 14)
        half = hw * taper
        if z < z1 + 3:
            half = hw * (0.75 + 0.25 * (z - z1) / 3)
        for x in range(x1 - 1, x2 + 2):
            off = abs(x - cxm)
            if off > half + 0.5:
                continue
            edge = off > half - 0.9 or z in (z1,)
            for y in range(G - 7, G + 5):
                if edge or y == G - 7:
                    block = "red_concrete" if y <= G - 3 else ("white_concrete" if y == G + 3 else "black_concrete")
                    g.set(x, y, z, block)
                elif y == G + 4:
                    g.set(x, y, z, "red_terracotta")
                elif y == G - 2:
                    g.set(x, y, z, "smooth_stone")
                else:
                    g.set(x, y, z, AIR)
            if edge:
                g.set(x, G + 5, z, "iron_bars")
    # superstructure at the stern
    sx1, sx2, sz1, sz2 = 610, 626, 362, 375
    for deck in range(5):
        y0 = G + 5 + deck * 3
        box_walls(g, sx1 + deck // 2, sz1, sx2 - deck // 2, sz2, y0, y0 + 2, "white_concrete")
        g.fill(sx1 + deck // 2, y0 + 1, sz2, sx2 - deck // 2, y0 + 1, sz2, "black_stained_glass")
        g.fill(sx1 + deck // 2, y0 + 3, sz1, sx2 - deck // 2, y0 + 3, sz2, "white_concrete")
        interior_lights(g, sx1, sz1, sx2, sz2, y0 + 2, 5, 13)
    g.fill(sx1 - 3, G + 19, sz2 - 2, sx2 + 3, G + 19, sz2, "white_concrete")
    g.fill(sx1 - 3, G + 20, sz2, sx2 + 3, G + 20, sz2, "iron_bars")
    g.fill(616, G + 21, sz1 + 2, 620, G + 26, sz1 + 6, "red_concrete")
    g.fill(616, G + 27, sz1 + 2, 620, G + 27, sz1 + 6, "black_concrete")
    g.fill(618, G + 21, sz2 - 3, 618, G + 30, sz2 - 3, "iron_bars")
    g.fill(615, G + 28, sz2 - 3, 621, G + 28, sz2 - 3, "iron_bars")
    # containers on deck
    palette = ("red", "blue", "orange", "green", "gray", "white", "cyan", "brown", "light_blue", "yellow")
    for z in range(380, 446, 7):
        for x in range(609, 627, 3):
            height = rng.randint(1, 4)
            for k in range(height):
                container(g, x, z, G + 5 + 3 * k, "z", rng.choice(palette))
    g.fill(615, G + 5, 450, 621, G + 6, 452, "iron_block")
    g.sign(618, G + 1, z1 - 1, ["冬木丸", "FUYUKI MARU"], facing="north")
    g.mark("cargo_ship", 618, G + 20, 370)


def lighthouse(g, rng):
    # breakwater with tetrapod-like blocks
    for x in range(600, 632):
        g.fill(x, G - 10, 546, x, G, 551, "stone_bricks")
        g.fill(x, G, 546, x, G, 551, "smooth_stone")
        for z in (544, 545, 552, 553):
            if rng.random() < 0.7:
                g.fill(x, G - 9, z, x, G - 3 + rng.randint(0, 2), z, rng.choice(("polished_andesite", "andesite",
                                                                                   "smooth_stone")))
    cx, cz = 628, 548.5
    for x in range(623, 634):
        for z in range(543, 555):
            r = math.hypot(x - cx, z - cz)
            if r <= 3.6:
                g.fill(x, G - 10, z, x, G, z, "stone_bricks")
                for y in range(Y, G + 26):
                    if r > 2.6:
                        g.set(x, y, z, "white_concrete" if (y - G) % 8 < 2 else "red_concrete")
                g.set(x, G + 26, z, "white_concrete")
            if r <= 4.6:
                g.set(x, G + 26, z, "white_concrete")
                if r > 3.6:
                    g.set(x, G + 27, z, "iron_bars")
    g.fill(627, G + 27, 547, 629, G + 29, 550, "glass")
    g.fill(628, G + 27, 548, 628, G + 29, 549, "sea_lantern")
    for x in range(626, 631):
        for z in range(546, 552):
            if math.hypot(x - cx, z - cz) < 2.8:
                g.set(x, G + 30, z, "red_concrete")
    g.set(628, G + 31, 548, "red_concrete")
    g.mark("lighthouse", 610, Y, 548)


def harbour(g, rng):
    # quay apron and bollards
    for z in range(132, 576):
        g.fill(584, G, z, 599, G, z, "smooth_stone")
        g.set(586, G, z, "yellow_concrete")
        if z % 12 == 0:
            g.set(598, Y, z, "polished_blackstone_wall")
        if z % 8 == 0:
            g.fill(601, G - 3, z, 601, G - 1, z, "black_concrete")
    for z in range(344, 470):
        for x in (587, 597):
            g.set(x, Y, z, "rail", shape="north_south", waterlogged="false")
    for i, cz in enumerate((372, 408, 444)):
        gantry_crane(g, cz, (("red_concrete", "white_concrete"), ("blue_concrete", "white_concrete"),
                             ("red_concrete", "white_concrete"))[i])
    # container yard
    palette = ("red", "blue", "orange", "green", "gray", "white", "cyan", "brown", "light_blue", "yellow", "lime")
    g.fill(536, G, 344, 583, G, 469, "gray_concrete")
    for x in range(539, 581, 4):
        if (x - 539) % 16 == 12:
            continue
        for z in range(347, 465, 7):
            height = rng.choice((0, 1, 2, 2, 3, 3, 4))
            for k in range(height):
                container(g, x, z, Y + 3 * k, "z", rng.choice(palette))
    g.fill(538, G, 344, 538, G, 469, "yellow_concrete")
    # warehouses
    n = 1
    for (x1, z1, x2, z2, h) in ((538, 134, 580, 160, 12), (538, 164, 580, 187, 10), (538, 214, 580, 246, 13),
                                (538, 252, 580, 290, 12), (538, 296, 580, 327, 11), (538, 486, 580, 512, 12),
                                (538, 518, 580, 546, 12), (538, 552, 580, 573, 10)):
        warehouse(g, x1, z1, x2, z2, h, rng, n)
        n += 1
    cargo_ship(g, rng)
    lighthouse(g, rng)
    g.sign(583, Y, 337, ["冬木港", "Fuyuki Port"], rotation=12)
    g.mark("fuyuki_port", 590, Y, 400)
    g.reserved.append((536, 132, 599, 575))


# ======================================================================================= apartments
def danchi(g, rng):
    """Public housing slabs with balconies to the south and stair cores to the north."""
    g.fill(380, G, 484, 451, G, 575, "grass_block")
    for i, z0 in enumerate((490, 516, 542)):
        x1, x2, z1, z2 = 384, 447, z0, z0 + 9
        floors = 5
        for f in range(floors):
            b = G + 3 * f
            g.fill(x1, b, z1, x2, b, z2, "smooth_stone")
            box_walls(g, x1, z1, x2, z2, b + 1, b + 2, "white_concrete" if i % 2 == 0 else "smooth_sandstone")
            for x in range(x1 + 1, x2, 4):
                g.fill(x, b + 1, z2, x + 2, b + 2, z2, "glass_pane")
                g.fill(x, b + 1, z1, x, b + 2, z1, "white_stained_glass_pane")
                light(g, x + 1, b + 2, z1 + 4, 11)
            if f:
                slabs(g, x1, b, z2 + 1, x2, z2 + 2, "smooth_stone", "top")
                g.fill(x1, b + 1, z2 + 2, x2, b + 1, z2 + 2, "white_concrete")
                for x in range(x1 + 2, x2, 6):
                    g.set(x, b + 2, z2 + 2, "white_wool") if rng.random() < 0.15 else None
        top = G + 3 * floors
        flat_roof(g, x1, z1, x2, z2, top, "smooth_stone", "smooth_stone_slab")
        for x in range(x1 + 8, x2 - 4, 16):
            g.fill(x, Y, z1 - 3, x + 3, top, z1 - 1, "light_gray_concrete")
            g.fill(x + 1, Y, z1 - 2, x + 2, top - 1, z1 - 2, VOID)
            g.fill(x + 1, Y, z1 - 2, x + 1, top, z1 - 2, "ladder", facing="east", waterlogged="false")
            g.fill(x + 1, Y, z1 - 3, x + 2, Y + 1, z1 - 3, VOID)
            for f in range(floors):
                g.fill(x + 1, G + 3 * f + 1, z1 - 1, x + 2, G + 3 * f + 2, z1 - 1, VOID)
        g.sign(x1 - 1, Y + 2, z1 + 4, [f"{i + 1}号棟", f"Block {i + 1}"], facing="west")
        for x in range(x1, x2, 4):
            if rng.random() < 0.5:
                car(g, x, z1 - 8, Y, "x", rng=rng)
    kids_park(View.lot(g, 384, 556, 410, 573, "n"), rng)
    for x in range(414, 448, 7):
        tree(g, x, 565, Y, rng.choice(("oak", "birch")), rng)
    g.reserved.append((380, 484, 451, 575))


def hospital(g, rng):
    x1, z1, x2, z2 = 470, 492, 515, 522
    plaza(g, 464, 484, 521, 575, rng, trees=False)
    tower(g, x1, z1, x2, z2, 8, "white", rng, ((0, 0), (5, 3)), "helipad", mullion=4)
    g.fill(484, G + 4, z1 - 6, 501, G + 4, z1 - 1, "smooth_quartz")
    for x in (484, 501):
        g.fill(x, Y, z1 - 6, x, G + 3, z1 - 6, "white_concrete")
    g.fill(487, G + 9, z1 - 1, 498, G + 11, z1 - 1, "white_concrete")
    g.fill(492, G + 9, z1 - 1, 493, G + 11, z1 - 1, "lime_concrete")
    g.fill(491, G + 10, z1 - 1, 494, G + 10, z1 - 1, "lime_concrete")
    g.sign(489, G + 6, z1 - 1, ["冬木総合病院", "Fuyuki General Hospital"], facing="north")
    car(g, 476, z1 - 5, Y, "x", "white")
    g.fill(476, Y, z1 - 5, 479, Y, z1 - 4, "red_nether_bricks")
    for x in range(468, 518, 3):
        g.fill(x, G, 530, x, G, 536, "white_concrete")
        if rng.random() < 0.6 and x + 2 < 518:
            car(g, x + 1, 531, Y, "z", rng=rng)
    for x in range(470, 518, 8):
        tree(g, x, 560, Y, "oak", rng)
    g.mark("fuyuki_hospital", 492, Y, z1 - 9)


# ============================================================================================ entry
def build(g, roads):
    rng = Random(808)
    railway(g, roads)
    station(g, rng)
    station_plaza(g, rng)
    # north: hotel and offices
    plaza(g, 380, 0, 451, 113, rng)
    tower(g, 390, 14, 432, 52, 22, "bronze", rng, ((0, 0), (3, 3), (18, 6)), "lantern", mullion=3)
    g.mark("shinto_hotel", 411, Y, 56)
    tower(g, 386, 66, 446, 106, 7, "white", rng, ((0, 0),), "plain", mullion=4)
    # CBD east of the station
    plaza(g, 464, 0, 521, 189, rng)
    tower(g, 470, 4, 516, 36, 14, "white", rng, ((0, 0), (10, 2)), "plain", mullion=4)
    tower(g, 474, 48, 512, 86, 20, "dark", rng, ((0, 0), (4, 3), (16, 7)), "helipad")
    tower(g, 482, 124, 514, 156, 26, "blue", rng, ((0, 0), (4, 2), (20, 5)), "spire")
    g.mark("shinto_towers", 498, Y, 160)
    g.fill(464, G, 162, 521, G, 189, "polished_andesite")
    for x in range(468, 520, 8):
        sakura(g, x, 172, Y, rng, 0.85)
    # south of the bridge street
    mall(g, rng)
    plaza(g, 464, 212, 521, 329, rng)
    tower(g, 468, 216, 500, 248, 18, "teal", rng, ((0, 0), (12, 3)), "helipad")
    tower(g, 472, 262, 516, 322, 12, "bronze", rng, ((0, 0), (6, 4)), "plain", mullion=4)
    central_park(g, rng)
    church(g, rng)
    harbour(g, rng)
    danchi(g, rng)
    hospital(g, rng)
    g.sign(381, Y, 214, ["新都", "Shinto"], rotation=8)
