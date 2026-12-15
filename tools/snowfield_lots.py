"""Lot builders for Snowfield: American suburban and Southwestern houses, civic buildings, casinos, roadside
stops. Builders take a View (u along the street, v from the back to the street front) unless noted.
All designs are original."""
import math
from random import Random

from citylib import (AIR, VOID, View, bench, box_walls, bush, car, conifer, corner_posts, door, flat_roof, gable, hedge,
                     interior_lights, lamp_post, light, slab, slabs, stair, stairs, tree, windows)
from fuyuki_houses import hip_low, lot_ground

SIDING = ["birch_planks", "white_concrete", "light_blue_terracotta", "white_terracotta", "smooth_sandstone",
          "stripped_birch_wood", "light_gray_concrete", "birch_planks", "cyan_terracotta", "white_concrete"]
US_ROOFS = ["deepslate_tile", "dark_oak", "spruce", "stone_brick", "deepslate_tile", "polished_blackstone",
            "deepslate_tile", "mud_brick"]
STUCCO = ["smooth_sandstone", "white_terracotta", "terracotta", "cut_sandstone", "smooth_sandstone",
          "pink_terracotta", "white_terracotta"]
DOORS = ("spruce", "dark_oak", "oak", "birch", "jungle", "mangrove")
NEON = ("ochre_froglight", "pearlescent_froglight", "verdant_froglight", "sea_lantern", "shroomlight")


# ============================================================================================ houses
def us_house(v, rng):
    """Suburban house: lawn, porch, attached garage with driveway, fenced back yard, sometimes a pool."""
    w, d, y = v.w, v.d, v.y
    lot_ground(v)
    fs = 7 if d >= 26 else 5
    hd = min(13, d - fs - 5)
    if hd < 7 or w < 12:
        return yard(v, rng)
    garage = w >= 18
    hu1, hu2 = 2, w - 3 - (7 if garage else 0)
    if hu2 - hu1 < 6:
        garage, hu2 = False, w - 3
    hv2 = d - 1 - fs
    hv1 = hv2 - hd + 1
    floors = 2 if rng.random() < 0.55 else 1
    wall = rng.choice(SIDING)
    trim = "stripped_spruce_wood" if wall in ("white_concrete", "birch_planks", "stripped_birch_wood") else "white_concrete"
    roof = rng.choice(US_ROOFS)
    v.fill(hu1, y, hv1, hu2, y, hv2, "stone_bricks")
    v.fill(hu1 + 1, y, hv1 + 1, hu2 - 1, y, hv2 - 1, rng.choice(("oak_planks", "spruce_planks", "birch_planks")))
    for f in range(floors):
        b = y + 4 * f
        box_walls(v, hu1, hv1, hu2, hv2, b + 1, b + 3, wall)
        corner_posts(v, hu1, hv1, hu2, hv2, b + 1, b + 3, trim)
        v.fill(hu1, b + 4, hv1, hu2, b + 4, hv2, "spruce_planks")
        windows(v, hu1, hv1, hu2, hv2, b + 2, 1, "glass_pane", 3, 1, 1, "nsew")
        light(v, (hu1 + hu2) // 2, b + 3, (hv1 + hv2) // 2, 12)
    top = y + 4 * floors
    # front door, porch and walk
    du = hu1 + 2 if (hu2 - hu1) < 9 else (hu1 + hu2) // 2
    v.set(du, y + 1, hv2, VOID)
    v.set(du, y + 2, hv2, VOID)
    door(v, du, y + 1, hv2, rng.choice(DOORS), "north")
    pu1, pu2 = max(hu1, du - 3), min(hu2, du + 3)
    v.fill(pu1, y, hv2 + 1, pu2, y, hv2 + 3, "spruce_planks")
    for u in (pu1, pu2):
        v.fill(u, y + 1, hv2 + 3, u, y + 3, hv2 + 3, "white_concrete" if trim == "white_concrete" else "spruce_fence")
    slabs(v, pu1, y + 4, hv2 + 1, pu2, hv2 + 3, roof if roof not in ("mud_brick",) else "spruce")
    if rng.random() < 0.5:
        stair(v, pu1 + 1, y + 1, hv2 + 2, "spruce", "west")
    v.fill(du, y, hv2 + 4, du, y, d - 1, "smooth_stone")
    # mailbox at the curb
    mu = du + 2 if du + 2 < w - 1 else du - 2
    v.set(mu, y + 1, d - 1, "spruce_fence")
    v.set(mu, y + 2, d - 1, "barrel", facing="up", open="false")
    # garage and driveway
    if garage:
        gu1, gu2, gv1 = hu2 + 1, w - 3, hv2 - 7
        v.fill(gu1, y, gv1, gu2, y, hv2, "smooth_stone")
        box_walls(v, gu1, gv1, gu2, hv2, y + 1, y + 3, wall)
        v.fill(gu1 + 1, y + 1, hv2, gu2 - 1, y + 2, hv2, "white_concrete")
        v.fill(gu1 + 1, y + 3, hv2, gu2 - 1, y + 3, hv2, trim)
        gable(v, gu1, gv1, gu2, hv2, y + 4, roof, "z", 1, wall, pitch=0.5)
        v.fill(gu1 + 1, y, hv2 + 1, gu2 - 1, y, d - 1, "smooth_stone")
        if rng.random() < 0.65:
            car(v, gu1 + 2, hv2 + 2, y + 1, "z", rng=rng)
    elif rng.random() < 0.5:
        v.fill(w - 3, y, hv2 - 2, w - 2, y, d - 1, "smooth_stone")
        car(v, w - 3, d - 5, y + 1, "z", rng=rng)
    # upper floor ladder and a few furnishings
    if floors == 2:
        v.set(hu2 - 1, y + 4, hv1 + 1, VOID)
        v.fill(hu2 - 1, y + 1, hv1 + 1, hu2 - 1, y + 4, hv1 + 1, "ladder", facing="south", waterlogged="false")
        bed = rng.choice(("red", "blue", "white", "light_blue", "green", "yellow"))
        v.set(hu1 + 1, y + 5, hv1 + 1, f"{bed}_bed", part="head", facing="north", occupied="false")
        v.set(hu1 + 1, y + 5, hv1 + 2, f"{bed}_bed", part="foot", facing="north", occupied="false")
    v.set(hu1 + 2, y + 1, hv1 + 2, "spruce_fence")
    v.set(hu1 + 2, y + 2, hv1 + 2, "spruce_pressure_plate", powered="false")
    stair(v, hu1 + 3, y + 1, hv1 + 2, "spruce", "west")
    v.set(hu1 + 1, y + 1, hv2 - 1, "bookshelf")
    # roof
    gable(v, hu1, hv1, hu2, hv2, top, roof, "x", 1, wall, pitch=rng.choice((0.5, 1.0)))
    if rng.random() < 0.4:
        cu = hu1 + 1
        v.fill(cu, y + 1, hv1 - 1, cu + 1, top + 4, hv1 - 1, "bricks")
    # back yard: wooden fence, pool or play set, tree
    if hv1 >= 4:
        v.fill(0, y + 1, 0, w - 1, y + 1, 0, "spruce_fence")
        v.fill(0, y + 1, 0, 0, y + 1, hv1, "spruce_fence")
        v.fill(w - 1, y + 1, 0, w - 1, y + 1, hv1, "spruce_fence")
        if hv1 >= 9 and w >= 14 and rng.random() < 0.3:
            v.fill(3, y, 2, w - 5, y, hv1 - 3, "smooth_quartz")
            v.fill(4, y, 3, w - 6, y, hv1 - 4, "water", level=0)
            v.fill(4, y - 1, 3, w - 6, y - 1, hv1 - 4, "light_blue_concrete")
        elif rng.random() < 0.5:
            tree(v, 3, 2, y + 1, rng.choice(("oak", "birch", "dark_oak")), rng, 0.9)
        else:
            v.fill(w - 5, y + 1, 2, w - 5, y + 3, 2, "spruce_fence")
            v.fill(w - 3, y + 1, 2, w - 3, y + 3, 2, "spruce_fence")
            v.fill(w - 5, y + 4, 2, w - 3, y + 4, 2, "spruce_planks")
    if rng.random() < 0.6:
        tree(v, 2 if du > 5 else w - 4, d - 3, y + 1, rng.choice(("oak", "birch")), rng, 0.85)


def adobe_house(v, rng):
    """Southwestern house: stucco walls, flat roof with parapet and vigas or a low tile roof, desert garden."""
    w, d, y = v.w, v.d, v.y
    lot_ground(v)
    for u in range(w):
        for vv in range(d):
            r = rng.random()
            v.set(u, y, vv, "coarse_dirt" if r < 0.45 else ("sand" if r < 0.8 else "red_sand"))
    fs = 6 if d >= 24 else 4
    hd = min(12, d - fs - 4)
    if hd < 7 or w < 12:
        return yard(v, rng, desert=True)
    carport = w >= 17
    hu1, hu2 = 2, w - 3 - (6 if carport else 0)
    hv2 = d - 1 - fs
    hv1 = hv2 - hd + 1
    wall = rng.choice(STUCCO)
    tile_roof = rng.random() < 0.45
    v.fill(hu1, y, hv1, hu2, y, hv2, "terracotta")
    v.fill(hu1 + 1, y, hv1 + 1, hu2 - 1, y, hv2 - 1, rng.choice(("spruce_planks", "terracotta", "mud_bricks")))
    two = not tile_roof and rng.random() < 0.3 and hu2 - hu1 >= 10
    box_walls(v, hu1, hv1, hu2, hv2, y + 1, y + 4, wall)
    windows(v, hu1, hv1, hu2, hv2, y + 2, 2, "glass_pane", 4, 1, 1, "nsew")
    light(v, (hu1 + hu2) // 2, y + 4, (hv1 + hv2) // 2, 12)
    top = y + 5
    du = (hu1 + hu2) // 2
    v.fill(du, y + 1, hv2, du, y + 2, hv2, VOID)
    door(v, du, y + 1, hv2, rng.choice(("spruce", "dark_oak", "jungle")), "north")
    v.fill(du - 1, y + 3, hv2, du + 1, y + 3, hv2, "cut_sandstone")
    if tile_roof:
        v.fill(hu1, top, hv1, hu2, top, hv2, "spruce_planks")
        hip_low(v, hu1, hv1, hu2, hv2, top, "brick", 1)
    else:
        flat_roof(v, hu1, hv1, hu2, hv2, top, wall, None)
        v.fill(hu1, top + 1, hv1, hu2, top + 1, hv1, wall)
        v.fill(hu1, top + 1, hv2, hu2, top + 1, hv2, wall)
        v.fill(hu1, top + 1, hv1, hu1, top + 1, hv2, wall)
        v.fill(hu2, top + 1, hv1, hu2, top + 1, hv2, wall)
        for u in range(hu1 + 1, hu2, 2):
            v.set(u, top - 1, hv2 + 1, "stripped_spruce_log", axis="z")
        if two:
            u1, u2 = hu1, hu1 + (hu2 - hu1) // 2
            box_walls(v, u1, hv1, u2, hv1 + hd // 2, top + 1, top + 4, wall)
            windows(v, u1, hv1, u2, hv1 + hd // 2, top + 2, 2, "glass_pane", 3, 1, 1, "nsew")
            flat_roof(v, u1, hv1, u2, hv1 + hd // 2, top + 5, wall, None)
            v.fill(u1, top + 6, hv1, u2, top + 6, hv1, wall)
            v.fill(u1, top + 6, hv1 + hd // 2, u2, top + 6, hv1 + hd // 2, wall)
        if rng.random() < 0.5:
            v.fill(hu2 - 2, top + 1, hv1 + 1, hu2 - 2, top + 2, hv1 + 1, "terracotta")
    # entry courtyard wall with a gate
    if fs >= 5:
        for u in range(1, w - 1):
            if abs(u - du) > 1 and not (carport and u >= hu2 + 1):
                v.set(u, y + 1, d - 2, "sandstone_wall")
        v.fill(du, y, hv2 + 1, du, y, d - 1, "smooth_sandstone")
    # carport
    if carport:
        cu1, cu2 = hu2 + 1, w - 2
        for (u, vv) in ((cu2, hv2 - 6), (cu2, hv2 + 1)):
            v.fill(u, y + 1, vv, u, y + 3, vv, "stripped_spruce_log", axis="y")
        slabs(v, cu1, y + 4, hv2 - 6, cu2, hv2 + 1, "spruce")
        v.fill(cu1, y, hv2 - 6, cu2 - 1, y, d - 1, "smooth_stone")
        if rng.random() < 0.7:
            car(v, cu1 + 1, hv2 - 4, y + 1, "z", rng=rng)
    # desert garden
    for _ in range(max(2, w * d // 70)):
        u, vv = rng.randint(1, w - 2), rng.randint(1, d - 2)
        if v.name(u, y + 1, vv) != "void":
            continue
        if hu1 - 1 <= u <= hu2 + 1 and hv1 - 1 <= vv <= hv2 + 1:
            continue
        r = rng.random()
        if r < 0.35:
            v.set(u, y, vv, "sand")
            for k in range(rng.randint(1, 3)):
                v.set(u, y + 1 + k, vv, "cactus", age=0)
        elif r < 0.7:
            v.set(u, y + 1, vv, "dead_bush")
        else:
            v.set(u, y + 1, vv, rng.choice(("potted_cactus", "potted_dead_bush", "decorated_pot")))
    if rng.random() < 0.3:
        tree(v, w - 3, 2, y + 1, "acacia", rng, 0.9)


def yard(v, rng, desert=False):
    lot_ground(v, "coarse_dirt" if desert else "grass_block")
    for _ in range(max(1, v.w * v.d // 80)):
        u, vv = rng.randint(1, max(1, v.w - 2)), rng.randint(1, max(1, v.d - 2))
        if desert:
            v.set(u, v.y + 1, vv, "dead_bush")
        else:
            tree(v, u, vv, v.y + 1, rng.choice(("oak", "birch")), rng, 0.8)


def fill_us_lots(g, lots, rng, adobe=0.35):
    for (x1, z1, x2, z2, front) in lots:
        v = View.lot(g, x1, z1, x2, z2, front)
        if rng.random() < adobe:
            adobe_house(v, rng)
        else:
            us_house(v, rng)


# ===================================================================================== civic buildings
def mission_church(g, rng):
    """Southwestern mission church with a bell gable, tiled roof, cloister garden and cemetery.
    Front faces south onto the main road."""
    y = g.G
    x1, x2 = 132, 217
    g.fill(x1, y, 112, x2, y, 178, "grass_block")
    # forecourt and walk
    g.fill(156, y, 160, 176, y, 178, "smooth_sandstone")
    for x in range(156, 177):
        for z in range(160, 179):
            if (x + z) % 4 == 0:
                g.set(x, y, z, "terracotta")
    nx1, nx2, nz1, nz2 = 158, 174, 118, 158
    wall, trim = "white_terracotta", "smooth_sandstone"
    g.fill(nx1, y, nz1, nx2, y, nz2, "terracotta")
    box_walls(g, nx1, nz1, nx2, nz2, y + 1, y + 11, wall)
    box_walls(g, nx1, nz1, nx2, nz2, y + 1, y + 1, trim)
    for z in range(nz1 + 4, nz2 - 2, 6):
        for x in (nx1, nx2):
            g.fill(x, y + 6, z, x, y + 9, z, "yellow_stained_glass")
            g.set(x, y + 10, z, trim)
        for x, out in ((nx1 - 1, "east"), (nx2 + 1, "west")):
            g.fill(x, y + 1, z + 3, x, y + 8, z + 3, trim)
            stair(g, x, y + 9, z + 3, "smooth_sandstone", out)
    g.fill(nx1, y + 12, nz1, nx2, y + 12, nz2, "spruce_planks")
    gable(g, nx1, nz1, nx2, nz2, y + 12, "brick", "z", 1, wall, pitch=0.5)
    # bell gable (espadana) rising above the front wall
    fz = nz2
    for x in range(nx1 - 3, nx2 + 4):
        dx = abs(x - 166)
        h = 22 - int(dx * dx / 9)
        h = max(h, 12)
        g.fill(x, y + 1, fz, x, y + h, fz, wall)
        g.fill(x, y + 1, fz + 1, x, y + h, fz + 1, wall)
        g.set(x, y + h + 1, fz, trim)
        g.set(x, y + h + 1, fz + 1, trim)
    for (bx, by) in ((162, y + 15), (170, y + 15), (166, y + 19)):
        g.fill(bx - 1, by - 1, fz, bx + 1, by + 1, fz + 1, AIR)
        g.set(bx, by + 1, fz, "bell", attachment="ceiling", facing="south", powered="false")
        g.set(bx, by + 1, fz + 1, trim)
    g.fill(166, y + 24, fz, 166, y + 27, fz, "gold_block")
    g.fill(165, y + 26, fz, 167, y + 26, fz, "gold_block")
    # arched door and steps
    g.fill(164, y + 1, fz, 168, y + 5, fz + 1, AIR)
    g.fill(165, y + 6, fz, 167, y + 6, fz + 1, AIR)
    for x in (164, 168):
        stair(g, x, y + 5, fz + 1, "smooth_sandstone", "east" if x == 164 else "west", "top")
    door(g, 165, y + 1, fz, "dark_oak", "south", "left")
    door(g, 167, y + 1, fz, "dark_oak", "south", "right")
    g.set(166, y + 1, fz, AIR)
    # interior: pews, altar and gilded retablo
    for z in range(nz1 + 12, nz2 - 3, 2):
        stairs(g, nx1 + 2, y + 1, z, 164, z, "dark_oak", "south")
        stairs(g, 168, y + 1, z, nx2 - 2, z, "dark_oak", "south")
    g.fill(165, y + 1, nz1 + 11, 167, y + 1, nz2 - 1, "red_carpet")
    g.fill(nx1 + 1, y + 1, nz1 + 1, nx2 - 1, y + 1, nz1 + 7, "smooth_sandstone")
    g.fill(164, y + 2, nz1 + 4, 168, y + 2, nz1 + 5, "smooth_quartz")
    for x in (164, 168):
        g.set(x, y + 3, nz1 + 4, "candle", candles="3", lit="true", waterlogged="false")
    g.fill(162, y + 2, nz1 + 1, 170, y + 9, nz1 + 1, "gold_block")
    g.fill(164, y + 3, nz1 + 1, 168, y + 8, nz1 + 1, "orange_terracotta")
    g.fill(166, y + 4, nz1 + 1, 166, y + 8, nz1 + 1, "gold_block")
    g.fill(165, y + 7, nz1 + 1, 167, y + 7, nz1 + 1, "gold_block")
    interior_lights(g, nx1, nz1, nx2, nz2, y + 10, 5, 12)
    for z in range(nz1 + 8, nz2, 10):
        g.fill(166, y + 9, z, 166, y + 11, z, "chain", axis="y")
        g.set(166, y + 8, z, "lantern", hanging="true", waterlogged="false")
    # cloister on the east side around a garden with a fountain
    cx1, cx2, cz1, cz2 = 176, 212, 122, 156
    g.fill(cx1, y, cz1, cx2, y, cz2, "smooth_sandstone")
    for (a, b, c, d) in ((cx1, cz1, cx2, cz1 + 4), (cx1, cz2 - 4, cx2, cz2), (cx2 - 4, cz1, cx2, cz2)):
        g.fill(a, y + 1, b, c, y + 4, d, wall)
        g.fill(a + 1, y + 1, b + 1, c - 1, y + 3, d - 1, AIR)
        g.fill(a, y + 5, b, c, y + 5, d, "spruce_planks")
        hip_low(g, a, b, c, d, y + 5, "brick", 0)
    # arcades facing the garden
    for x in range(cx1 + 1, cx2 - 4, 3):
        for z in (cz1 + 4, cz2 - 4):
            g.fill(x + 1, y + 1, z, x + 2, y + 2, z, AIR)
    for z in range(cz1 + 5, cz2 - 4, 3):
        g.fill(cx2 - 4, y + 1, z + 1, cx2 - 4, y + 2, z + 2, AIR)
    gx, gz = (cx1 + cx2 - 4) // 2, (cz1 + cz2) // 2
    g.fill(cx1 + 1, y, cz1 + 5, cx2 - 5, y, cz2 - 5, "grass_block")
    for x in range(cx1 + 1, cx2 - 4):
        g.set(x, y, gz, "smooth_sandstone")
    for z in range(cz1 + 5, cz2 - 4):
        g.set(gx, y, z, "smooth_sandstone")
    g.fill(gx - 2, y + 1, gz - 2, gx + 2, y + 1, gz + 2, "smooth_sandstone")
    g.fill(gx - 1, y + 1, gz - 1, gx + 1, y + 1, gz + 1, "water", level=0)
    g.set(gx, y + 2, gz, "chiseled_sandstone")
    for (x, z) in ((cx1 + 4, cz1 + 8), (cx2 - 8, cz1 + 8), (cx1 + 4, cz2 - 8), (cx2 - 8, cz2 - 8)):
        tree(g, x, z, y + 1, "acacia", Random(x + z), 0.8)
    # cemetery on the west side
    g.fill(134, y, 116, 154, y, 156, "grass_block")
    for x in range(137, 153, 3):
        for z in range(119, 154, 4):
            g.set(x, y + 1, z, "spruce_fence")
            g.set(x, y + 2, z, "spruce_fence")
            g.set(x, y + 1, z + 1, rng.choice(("poppy", "cornflower", "white_tulip", "oxeye_daisy", "short_grass")))
    for z in range(116, 158, 6):
        conifer(g, 134, z, y + 1, Random(z), 11)
    for (a, b, c, d) in ((133, 115, 155, 115), (133, 115, 133, 157), (133, 157, 155, 157)):
        g.fill(a, y + 1, b, c, y + 1, d, "sandstone_wall")
    g.sign(166, y + 1, 177, ["スノーフィールド教会", "Snowfield Church"], rotation=0)
    for x in (157, 175):
        lamp_post(g, x, 170, y + 1, 3, "lantern")
    g.mark("city_church", 166, y + 1, 175)
    g.reserved.append((132, 112, 217, 178))


def city_hall(g, rng):
    """Neoclassical city hall with a portico facing Central Avenue and a copper dome."""
    y = g.G
    x1, z1, x2, z2 = 362, 330, 400, 384
    g.fill(352, y, 314, 404, y, 398, "polished_andesite")
    for x in range(352, 405):
        for z in range(314, 399):
            if (x + z) % 6 == 0:
                g.set(x, y, z, "smooth_stone")
    g.fill(x1, y + 1, z1, x2, y + 2, z2, "smooth_quartz")
    top = y + 17
    box_walls(g, x1 + 1, z1 + 1, x2 - 1, z2 - 1, y + 3, top, "smooth_quartz")
    for f in range(3):
        b = y + 3 + 5 * f
        g.fill(x1 + 2, b - 1, z1 + 2, x2 - 2, b - 1, z2 - 2, "polished_andesite")
        windows(g, x1 + 1, z1 + 1, x2 - 1, z2 - 1, b + 1, 3, "glass_pane", 4, 2, 1, "nesw")
        interior_lights(g, x1 + 2, z1 + 2, x2 - 2, z2 - 2, b + 3, 6, 13)
    g.fill(x1 + 1, top, z1 + 1, x2 - 1, top, z2 - 1, "smooth_quartz")
    box_walls(g, x1, z1, x2, z2, top + 1, top + 2, "quartz_bricks")
    # portico on the west front
    px1, pz1, pz2 = 355, 343, 371
    g.fill(px1, y + 1, pz1, x1, y + 2, pz2, "smooth_quartz")
    for k in range(3):
        stairs(g, px1 - 1 - k, y + 2 - k, pz1, px1 - 1 - k, pz2, "quartz", "east") if k < 2 else None
    for z in range(pz1 + 1, pz2, 3):
        g.fill(px1 + 1, y + 3, z, px1 + 1, y + 13, z, "quartz_pillar", axis="y")
    g.fill(px1, y + 14, pz1, x1, y + 15, pz2, "smooth_quartz")
    gable(g, px1, pz1, x1, pz2, y + 16, "quartz", "x", 0, "smooth_quartz", pitch=0.5)
    g.fill(x1 + 1, y + 3, 354, x1 + 1, y + 7, 360, AIR)
    for z in range(354, 361, 2):
        door(g, x1 + 1, y + 3, z, "dark_oak", "west")
    # dome on a drum
    cx, cz = (x1 + x2) // 2, (z1 + z2) // 2
    for dx in range(-9, 10):
        for dz in range(-9, 10):
            r = math.hypot(dx, dz)
            if 7.6 < r <= 8.6:
                for yy in range(top + 1, top + 7):
                    g.set(cx + dx, yy, cz + dz, "glass" if (yy - top) in (2, 3, 4) and (dx + dz) % 2 else "smooth_quartz")
            if r <= 8.6:
                h = math.sqrt(max(0.0, 8.6 ** 2 - r * r))
                g.set(cx + dx, top + 7 + int(h), cz + dz, "waxed_oxidized_copper")
                if r > 7.6:
                    g.fill(cx + dx, top + 7, cz + dz, cx + dx, top + 7 + int(h), cz + dz, "waxed_oxidized_copper")
    for dx in range(-9, 10):
        for dz in range(-9, 10):
            r = math.hypot(dx, dz)
            if r <= 8.6:
                h = int(math.sqrt(max(0.0, 8.6 ** 2 - r * r)))
                for yy in range(top + 7, top + 7 + h):
                    nb = [math.hypot(dx + a, dz + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
                    if any(n > 8.6 or int(math.sqrt(max(0.0, 8.6 ** 2 - n * n))) < yy - top - 7 for n in nb):
                        g.set(cx + dx, yy, cz + dz, "waxed_oxidized_copper")
    g.fill(cx - 1, top + 16, cz - 1, cx + 1, top + 18, cz + 1, "smooth_quartz")
    g.set(cx, top + 19, cz, "gold_block")
    g.set(cx, top + 20, cz, "lightning_rod", facing="up", powered="false", waterlogged="false")
    # fountain and lawns
    fx, fz = 357, 324
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            r = math.hypot(dx, dz)
            if r <= 4.2:
                g.set(fx + dx, y + 1, fz + dz, "smooth_quartz" if r > 3.2 else "water", **({} if r > 3.2 else {"level": 0}))
    g.fill(fx, y + 1, fz, fx, y + 3, fz, "quartz_pillar", axis="y")
    for (a, b) in ((357, 390), (380, 392), (396, 318)):
        tree(g, a, b, y + 1, "oak", Random(a + b), 1.1)
    for z in range(316, 398, 10):
        lamp_post(g, 353, z, y + 1, 3, "lantern")
    g.sign(354, y + 1, 357, ["スノーフィールド市庁舎", "Snowfield City Hall"], rotation=4)
    g.mark("city_hall", 352, y + 1, 357)
    g.reserved.append((352, 314, 404, 398))


def police_hq(g, rng):
    """Concrete police headquarters: banded windows, blue fascia, roof helipad and radio mast, motor pool."""
    y = g.G
    x1, z1, x2, z2 = 240, 318, 312, 360
    floors = 5
    g.fill(234, y, 312, 329, y, 399, "polished_andesite")
    for f in range(floors):
        b = y + 4 * f
        g.fill(x1, b, z1, x2, b, z2, "smooth_stone")
        box_walls(g, x1, z1, x2, z2, b + 1, b + 4, "light_gray_concrete")
        windows(g, x1, z1, x2, z2, b + 2, 2, "gray_stained_glass", 5, 4, 1, "nesw")
        interior_lights(g, x1 + 1, z1 + 1, x2 - 1, z2 - 1, b + 4, 6, 13)
        for x in range(x1 + 6, x2, 5):
            g.set(x, b + 2, z1 - 1, "light_gray_concrete")
            g.set(x, b + 3, z1 - 1, "light_gray_concrete")
    top = y + 4 * floors
    box_walls(g, x1, z1, x2, z2, top - 1, top, "blue_concrete")
    g.fill(x1, top + 1, z1, x2, top + 1, z2, "gray_concrete")
    box_walls(g, x1, z1, x2, z2, top + 2, top + 2, "light_gray_concrete")
    # lobby: two-storey glazed entry on the north face with a canopy
    g.fill(262, y + 1, z1, 290, y + 7, z1, "glass")
    for x in range(262, 291, 4):
        g.fill(x, y + 1, z1, x, y + 7, z1, "light_gray_concrete")
    g.fill(263, y + 4, z1 + 1, 289, y + 4, z1 + 12, VOID)
    g.fill(273, y + 1, z1, 279, y + 3, z1, AIR)
    slabs(g, 260, y + 8, z1 - 5, 292, z1 - 1, "smooth_stone", "top")
    for x in (260, 292):
        g.fill(x, y + 1, z1 - 5, x, y + 7, z1 - 5, "light_gray_concrete")
    g.fill(263, y + 1, z1 + 9, 289, y + 1, z1 + 10, "polished_blackstone")
    g.fill(263, y + 2, z1 + 10, 289, y + 2, z1 + 10, "polished_blackstone_slab", type="bottom", waterlogged="false")
    g.fill(270, y, z1 + 2, 282, y, z1 + 7, "blue_terracotta")
    g.set(276, y + 1, z1 + 5, "grailwar:leyline_anchor")
    g.mark("leyline_police", 276, y + 1, z1 + 5)
    g.fill(260, y + 9, z1 - 1, 292, y + 11, z1 - 1, "blue_concrete")
    for x in (266, 276, 286):
        g.sign(x, y + 10, z1 - 2, ["スノーフィールド市警察", "SNOWFIELD POLICE"], facing="north", glow=True, color="white")
    # stairs core and roof
    g.fill(x2 - 6, y + 1, z2 - 6, x2 - 2, top, z2 - 2, "light_gray_concrete")
    g.fill(x2 - 5, y + 1, z2 - 5, x2 - 3, top, z2 - 3, VOID)
    g.fill(x2 - 4, y + 1, z2 - 5, x2 - 4, top + 1, z2 - 5, "ladder", facing="south", waterlogged="false")
    hx, hz = 258, 339
    for x in range(hx - 9, hx + 10):
        for z in range(hz - 9, hz + 10):
            r = math.hypot(x - hx, z - hz)
            if r <= 8.5:
                g.set(x, top + 1, z, "yellow_concrete" if 7.5 < r else "gray_concrete")
    for dz in range(-3, 4):
        g.set(hx - 2, top + 1, hz + dz, "white_concrete")
        g.set(hx + 2, top + 1, hz + dz, "white_concrete")
    for dx in (-1, 0, 1):
        g.set(hx + dx, top + 1, hz, "white_concrete")
    mx, mz = 300, 340
    g.fill(mx - 1, top + 2, mz - 1, mx + 1, top + 3, mz + 1, "light_gray_concrete")
    g.fill(mx, top + 4, mz, mx, top + 26, mz, "iron_bars")
    for yy in range(top + 6, top + 26, 5):
        g.fill(mx - 1, yy, mz, mx + 1, yy, mz, "iron_bars")
        g.fill(mx, yy, mz - 1, mx, yy, mz + 1, "iron_bars")
    g.set(mx, top + 27, mz, "redstone_block")
    g.fill(x1 + 30, top + 2, z2 - 8, x1 + 40, top + 4, z2 - 3, "light_gray_concrete")
    # flagpole and motor pool
    g.fill(318, y + 1, 330, 318, y + 14, 330, "iron_bars")
    g.set(318, y + 15, 330, "light_gray_concrete")
    for z in range(330, 334):
        g.set(319, y + 13, z, "blue_wool")
        g.set(320, y + 13, z, "white_wool")
    for x in range(238, 326, 3):
        for (za, zb) in ((366, 372), (380, 386), (390, 396)):
            g.fill(x, y, za, x, y, zb, "white_concrete")
    k = 0
    for x in range(239, 324, 3):
        for z in (367, 381, 391):
            k += 1
            if k % 5 == 0:
                continue
            cruiser(g, x, z, y + 1) if k % 2 else car(g, x, z, y + 1, "z", rng=rng)
    g.mark("police_hq", 276, y + 1, z1 - 7)
    g.reserved.append((234, 312, 329, 399))


def cruiser(g, x, z, y):
    """Black-and-white patrol car with a light bar."""
    for i in range(4):
        for j in range(2):
            g.set(x + j, y, z + i, "polished_blackstone" if i in (0, 3) else "smooth_quartz")
            if i in (1, 2):
                g.set(x + j, y + 1, z + i, "black_stained_glass")
            else:
                slab(g, x + j, y + 1, z + i, "polished_blackstone")
    g.set(x, y + 2, z + 1, "red_stained_glass")
    g.set(x + 1, y + 2, z + 1, "blue_stained_glass")


def high_school(g, rng):
    """Brick high school facing the north road, with a football field, bleachers and floodlights."""
    y = g.G
    x1, z1, x2, z2 = 470, 115, 548, 136
    g.fill(464, y, 110, 555, y, 179, "grass_block")
    for f in range(2):
        b = y + 5 * f
        g.fill(x1, b, z1, x2, b, z2, "smooth_stone")
        box_walls(g, x1, z1, x2, z2, b + 1, b + 5, "bricks")
        windows(g, x1, z1, x2, z2, b + 2, 2, "glass_pane", 4, 2, 1, "nesw")
        interior_lights(g, x1 + 1, z1 + 1, x2 - 1, z2 - 1, b + 4, 6, 13)
    top = y + 10
    flat_roof(g, x1, z1, x2, z2, top, "gray_concrete", "smooth_stone_slab")
    box_walls(g, x1, z1, x2, z2, top - 1, top - 1, "white_concrete")
    # entrance block with columns and name
    ex1, ex2 = 500, 518
    g.fill(ex1, y + 1, z1 - 4, ex2, y + 12, z1 - 1, "bricks")
    g.fill(ex1 + 1, y + 1, z1 - 4, ex2 - 1, y + 8, z1 - 4, AIR)
    for x in range(ex1 + 1, ex2, 4):
        g.fill(x, y + 1, z1 - 4, x, y + 8, z1 - 4, "quartz_pillar", axis="y")
    g.fill(ex1, y + 9, z1 - 4, ex2, y + 10, z1 - 4, "white_concrete")
    g.fill(506, y + 1, z1, 512, y + 3, z1, AIR)
    for x in range(506, 513):
        door(g, x, y + 1, z1, "birch", "north", "left" if x % 2 else "right")
    for x in (504, 509, 514):
        g.sign(x, y + 9, z1 - 5, ["スノーフィールド高校", "SNOWFIELD HIGH"], facing="north")
    g.fill(509, top, 125, 509, top + 9, 125, "iron_bars")
    g.set(509, top + 10, 125, "white_concrete")
    # football field
    fx1, fz1, fx2, fz2 = 474, 142, 548, 168
    fc = (fz1 + fz2) // 2
    g.fill(fx1 - 3, y, fz1 - 3, fx2 + 3, y, fz2 + 3, "red_terracotta")
    for x in range(fx1, fx2 + 1):
        for z in range(fz1, fz2 + 1):
            end = x < fx1 + 6 or x > fx2 - 6
            line = (x - fx1) % 7 == 6 and not end
            edge = z in (fz1, fz2) or x in (fx1, fx2)
            g.set(x, y, z, "white_concrete" if (line or edge) else ("blue_concrete" if end else
                                                                     ("grass_block" if (x // 7) % 2 else "moss_block")))
    for x in (fx1 - 1, fx2 + 1):
        g.fill(x, y + 1, fc, x, y + 3, fc, "yellow_concrete")
        g.fill(x, y + 4, fc - 3, x, y + 4, fc + 3, "yellow_concrete")
        g.fill(x, y + 5, fc - 3, x, y + 8, fc - 3, "yellow_concrete")
        g.fill(x, y + 5, fc + 3, x, y + 8, fc + 3, "yellow_concrete")
    for row in range(5):
        stairs(g, fx1 + 6, y + 1 + row, fz2 + 4 + row, fx2 - 6, fz2 + 4 + row, "smooth_quartz", "north") \
            if fz2 + 4 + row <= 179 else None
    for (x, z) in ((fx1 - 2, fz1 - 2), (fx2 + 2, fz1 - 2), (fx1 - 2, fz2 + 2), (fx2 + 2, fz2 + 2)):
        g.fill(x, y + 1, z, x, y + 16, z, "iron_bars")
        g.fill(x - 1, y + 17, z, x + 1, y + 18, z, "sea_lantern")
    g.mark("high_school", 509, y + 1, 106)
    g.reserved.append((464, 110, 555, 179))


def strip_mall(g, rng):
    """One-storey shopping strip behind a big parking lot, with a pylon sign and a drive-through diner."""
    y = g.G
    g.fill(464, y, 312, 555, y, 399, "gray_concrete")
    sx1, sz1, sx2, sz2 = 466, 314, 553, 332
    g.fill(sx1, y, sz1, sx2, y, sz2, "smooth_stone")
    box_walls(g, sx1, sz1, sx2, sz2, y + 1, y + 6, "smooth_sandstone")
    flat_roof(g, sx1, sz1, sx2, sz2, y + 7, "gray_concrete", "cut_sandstone_slab")
    names = [("ドラッグストア", "Drugstore"), ("ダイナー", "Diner"), ("ランドリー", "Laundromat"), ("書店", "Books"),
             ("金物店", "Hardware"), ("ピザ", "Pizza"), ("理髪店", "Barber"), ("食料品店", "Grocery")]
    colors = ("red", "blue", "green", "orange", "cyan", "yellow", "purple", "lime")
    for i, x in enumerate(range(sx1, sx2 - 8, 11)):
        g.fill(x, y + 1, sz1, x, y + 6, sz2, "smooth_sandstone")
        g.fill(x + 2, y + 1, sz2, x + 9, y + 3, sz2, "glass")
        g.fill(x + 5, y + 1, sz2, x + 6, y + 2, sz2, AIR)
        g.fill(x + 1, y + 5, sz2 + 1, x + 10, y + 6, sz2 + 1, f"{colors[i % 8]}_concrete")
        g.sign(x + 5, y + 5, sz2 + 2, [names[i % 8][0], names[i % 8][1]], facing="south", glow=True, color="white")
        slabs(g, x + 1, y + 4, sz2 + 1, x + 10, sz2 + 3, "smooth_stone", "top")
        light(g, x + 5, y + 5, (sz1 + sz2) // 2, 14)
    for x in range(468, 552, 3):
        for (za, zb) in ((340, 346), (354, 360), (368, 374)):
            g.fill(x, y, za, x, y, zb, "white_concrete")
            if rng.random() < 0.55:
                car(g, x + 1, za + 1, y + 1, "z", rng=rng)
    for x in range(466, 554, 12):
        g.set(x, y, 384, "grass_block")
        tree(g, x, 384, y + 1, "acacia", Random(x), 0.8)
    px, pz = 470, 392
    g.fill(px, y + 1, pz, px + 1, y + 10, pz, "smooth_sandstone")
    g.fill(px - 3, y + 11, pz, px + 4, y + 15, pz, "orange_concrete")
    g.fill(px - 2, y + 12, pz, px + 3, y + 14, pz, "white_concrete")
    g.sign(px, y + 13, pz + 1, ["レイクビュー・プラザ", "LAKEVIEW PLAZA"], facing="south")
    g.mark("lakeview_plaza", 510, y + 1, 336)
    g.reserved.append((464, 312, 555, 399))


# ============================================================================================ casinos
def casino(v, rng, names, palette, anchor=None, mark=None):
    """Casino hall: neon facade with a marquee, gaming floor with tables and slot rows, chandeliers."""
    w, d, y = v.w, v.d, v.y
    main, accent, glass = palette
    v.fill(0, y, 0, w - 1, y, d - 1, "polished_andesite")
    bv2 = d - 7
    box_walls(v, 1, 1, w - 2, bv2, y + 1, y + 15, main)
    v.fill(2, y, 2, w - 3, y, bv2 - 1, "red_terracotta")
    for u in range(2, w - 2):
        for vv in range(2, bv2):
            if (u + vv) % 3 == 0:
                v.set(u, y, vv, "yellow_terracotta")
    v.fill(1, y + 16, 1, w - 2, y + 16, bv2, "gray_concrete")
    box_walls(v, 1, 1, w - 2, bv2, y + 17, y + 17, accent)
    # facade: neon frame, marquee box and entrance
    v.fill(0, y + 1, bv2 + 1, w - 1, y + 20, bv2 + 1, accent)
    v.fill(2, y + 3, bv2 + 1, w - 3, y + 18, bv2 + 1, glass)
    for u in range(0, w, 2):
        v.set(u, y + 20, bv2 + 2, rng.choice(NEON))
    for yy in range(y + 1, y + 21, 2):
        v.set(0, yy, bv2 + 2, rng.choice(NEON))
        v.set(w - 1, yy, bv2 + 2, rng.choice(NEON))
    mu1, mu2 = w // 2 - 9, w // 2 + 8
    v.fill(mu1, y + 12, bv2 + 2, mu2, y + 19, bv2 + 3, accent)
    v.fill(mu1 + 1, y + 13, bv2 + 3, mu2 - 1, y + 18, bv2 + 3, "black_concrete")
    for u in range(mu1, mu2 + 1):
        v.set(u, y + 12, bv2 + 4, rng.choice(NEON))
        v.set(u, y + 19, bv2 + 4, rng.choice(NEON))
    for k, u in enumerate(range(mu1 + 3, mu2 - 1, 5)):
        v.sign(u, y + 16, bv2 + 4, [names[0], names[1]], facing="south", glow=True,
               color=("yellow", "orange", "pink", "light_blue")[k % 4])
    v.fill(w // 2 - 4, y + 1, bv2 + 1, w // 2 + 3, y + 5, bv2 + 1, AIR)
    v.fill(w // 2 - 4, y + 1, bv2, w // 2 + 3, y + 4, bv2, AIR)
    slabs(v, w // 2 - 7, y + 6, bv2 + 2, w // 2 + 6, d - 1, "smooth_quartz", "top")
    for u in range(w // 2 - 7, w // 2 + 7, 2):
        v.set(u, y + 5, d - 1, "end_rod", facing="down")
    for u in (w // 2 - 7, w // 2 + 6):
        v.fill(u, y + 1, d - 1, u, y + 5, d - 1, "gold_block")
    # gaming floor
    for u in range(5, w - 6, 8):
        for vv in range(6, bv2 - 6, 9):
            v.fill(u, y + 1, vv, u + 3, y + 1, vv + 1, "green_concrete")
            for (a, b) in ((u - 1, vv), (u + 4, vv), (u, vv - 1), (u + 3, vv + 2)):
                v.set(a, y + 1, b, "dark_oak_fence")
    for vv in (3, bv2 - 3):
        for u in range(3, w - 3):
            if u % 6 == 0:
                continue
            v.set(u, y + 1, vv, "jukebox")
            v.set(u, y + 2, vv, "lantern", hanging="false", waterlogged="false")
    for u in range(6, w - 6, 10):
        for vv in range(8, bv2 - 4, 12):
            v.fill(u, y + 12, vv, u, y + 15, vv, "chain", axis="y")
            for (a, b) in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
                v.set(u + a, y + 11, vv + b, "sea_lantern" if a == b == 0 else "gold_block")
    interior_lights(v, 1, 1, w - 2, bv2, y + 14, 6, 13)
    if anchor:
        cu, cv = w // 2, bv2 // 2
        v.fill(cu - 2, y, cv - 2, cu + 2, y, cv + 2, "gold_block")
        v.set(cu, y + 1, cv, "grailwar:leyline_anchor")
        v.mark(anchor, cu, y + 1, cv)
    if mark:
        v.mark(mark, w // 2, y + 1, d)


# ======================================================================================= roadside stop
def roadside(g, rng):
    """Gas station, diner and motel on the desert highway south of town (east of Central Avenue)."""
    y = g.G
    g.fill(354, y, 514, 452, y, 578, "gray_concrete")
    # canopy and pumps
    cx1, cz1, cx2, cz2 = 362, 520, 386, 534
    for x in (cx1 + 1, cx2 - 1):
        for z in (cz1 + 1, (cz1 + cz2) // 2, cz2 - 1):
            g.fill(x, y + 1, z, x, y + 5, z, "white_concrete")
    g.fill(cx1, y + 6, cz1, cx2, y + 6, cz2, "white_concrete")
    box_walls(g, cx1, cz1, cx2, cz2, y + 7, y + 7, "red_concrete")
    for x in range(cx1 + 2, cx2 - 1, 4):
        for z in range(cz1 + 2, cz2 - 1, 4):
            g.set(x, y + 5, z, "end_rod", facing="down")
    for x in range(cx1 + 4, cx2 - 3, 6):
        for z in (524, 530):
            g.set(x, y, z, "smooth_stone")
            g.set(x, y + 1, z, "red_concrete")
            g.set(x, y + 2, z, "white_concrete")
            g.set(x, y + 3, z, "light_gray_concrete")
    sx1, sz1, sx2, sz2 = 392, 518, 414, 534
    g.fill(sx1, y, sz1, sx2, y, sz2, "smooth_stone")
    box_walls(g, sx1, sz1, sx2, sz2, y + 1, y + 5, "white_concrete")
    g.fill(sx1 + 2, y + 1, sz1, sx2 - 2, y + 3, sz1, "glass")
    g.fill(402, y + 1, sz1, 403, y + 2, sz1, AIR)
    flat_roof(g, sx1, sz1, sx2, sz2, y + 6, "gray_concrete", "red_concrete")
    g.fill(sx1, y + 6, sz1 - 1, sx2, y + 7, sz1 - 1, "red_concrete")
    g.sign(403, y + 6, sz1 - 2, ["デザートスター", "DESERT STAR GAS"], facing="north", glow=True, color="white")
    for x in range(sx1 + 2, sx2 - 1, 3):
        g.fill(x, y + 1, sz1 + 3, x, y + 2, sz2 - 3, "barrel", facing="up", open="false")
    interior_lights(g, sx1, sz1, sx2, sz2, y + 5, 5, 14)
    px, pz = 356, 518
    g.fill(px, y + 1, pz, px, y + 13, pz, "iron_bars")
    g.fill(px - 2, y + 14, pz, px + 2, y + 18, pz, "red_concrete")
    g.fill(px - 1, y + 15, pz, px + 1, y + 17, pz, "yellow_concrete")
    g.sign(px, y + 16, pz - 1, ["GAS", "FOOD", "LODGING"], facing="north")
    # diner
    dx1, dz1, dx2, dz2 = 362, 542, 388, 556
    g.fill(dx1, y, dz1, dx2, y, dz2, "white_concrete")
    for x in range(dx1 + 1, dx2):
        for z in range(dz1 + 1, dz2):
            g.set(x, y, z, "black_concrete" if (x + z) % 2 else "white_concrete")
    box_walls(g, dx1, dz1, dx2, dz2, y + 1, y + 5, "light_blue_terracotta")
    box_walls(g, dx1, dz1, dx2, dz2, y + 4, y + 4, "iron_block")
    g.fill(dx1 + 1, y + 2, dz1, dx2 - 1, y + 3, dz1, "glass")
    g.fill(dx1, y + 2, dz1 + 1, dx1, y + 3, dz2 - 1, "glass")
    g.fill(375, y + 1, dz1, 376, y + 3, dz1, AIR)
    flat_roof(g, dx1, dz1, dx2, dz2, y + 6, "smooth_stone", "iron_block")
    g.fill(dx1 + 2, y + 1, dz2 - 4, dx2 - 2, y + 1, dz2 - 4, "smooth_quartz")
    for x in range(dx1 + 3, dx2 - 2, 2):
        g.set(x, y + 1, dz2 - 6, "red_wool")
    interior_lights(g, dx1, dz1, dx2, dz2, y + 5, 5, 14)
    g.fill(370, y + 7, dz1 + 2, 380, y + 10, dz1 + 2, "pink_concrete")
    for x in range(370, 381):
        g.set(x, y + 11, dz1 + 2, rng.choice(NEON))
    g.sign(375, y + 8, dz1 + 1, ["ダイナー", "DINER"], facing="north", glow=True, color="white")
    # motel: L-shaped row of rooms around a pool
    mx1, mz1, mx2, mz2 = 394, 544, 446, 574
    g.fill(mx1, y, mz1, mx2, y, mz2, "smooth_sandstone")
    rows = [(mx1, mz2 - 9, mx2, mz2, "n"), (mx2 - 9, mz1, mx2, mz2 - 10, "w")]
    room = 1
    for (a, b, c, d, face) in rows:
        box_walls(g, a, b, c, d, y + 1, y + 4, "white_terracotta")
        flat_roof(g, a, b, c, d, y + 5, "smooth_sandstone", None)
        if face == "n":
            slabs(g, a, y + 5, b - 3, c, b - 1, "spruce", "bottom")
            for x in range(a + 3, c - 1, 5):
                g.set(x, y + 1, b, VOID)
                g.set(x, y + 2, b, VOID)
                door(g, x, y + 1, b, "spruce", "south")
                g.fill(x + 2, y + 2, b, x + 2, y + 3, b, "glass_pane")
                g.sign(x - 1, y + 3, b - 1, [f"{room}"], facing="north")
                room += 1
            for x in range(a + 1, c, 10):
                g.fill(x, y + 1, b - 3, x, y + 4, b - 3, "spruce_fence")
        else:
            for z in range(b + 3, d - 1, 5):
                g.set(a, y + 1, z, VOID)
                g.set(a, y + 2, z, VOID)
                door(g, a, y + 1, z, "spruce", "east")
                g.fill(a, y + 2, z + 2, a, y + 3, z + 2, "glass_pane")
                g.sign(a - 1, y + 3, z - 1, [f"{room}"], facing="west")
                room += 1
        interior_lights(g, a, b, c, d, y + 4, 5, 12)
    g.fill(400, y, 550, 420, y, 556, "smooth_quartz")
    g.fill(401, y, 551, 419, y, 555, "water", level=0)
    g.fill(401, y - 1, 551, 419, y - 1, 555, "light_blue_concrete")
    sx, sz = 450, 544
    g.fill(sx, y + 1, sz, sx, y + 12, sz, "iron_bars")
    g.fill(sx - 1, y + 13, sz - 3, sx + 1, y + 19, sz + 3, "light_blue_concrete")
    for z in range(sz - 3, sz + 4):
        g.set(sx - 2, y + 19, z, rng.choice(NEON))
        g.set(sx - 2, y + 13, z, rng.choice(NEON))
    g.sign(sx - 2, y + 16, sz, ["MOTEL", "VACANCY"], facing="west", glow=True, color="pink")
    for x in range(396, 446, 4):
        if rng.random() < 0.5:
            car(g, x, 558 - 20, y + 1, "z", rng=rng)
    g.mark("desert_motel", 380, y + 1, 538)
    g.reserved.append((354, 514, 452, 578))


def billboard(g, x, z, facing, lines, color, rng):
    y = g.G
    along_x = facing in ("north", "south")
    for k in (-4, 4):
        px, pz = (x + k, z) if along_x else (x, z + k)
        g.fill(px, y + 1, pz, px, y + 7, pz, "spruce_fence")
    for k in range(-6, 7):
        px, pz = (x + k, z) if along_x else (x, z + k)
        g.fill(px, y + 8, pz, px, y + 13, pz, f"{color}_concrete")
        g.set(px, y + 14, pz, "white_concrete")
    sx, sz = {"north": (x, z - 1), "south": (x, z + 1), "west": (x - 1, z), "east": (x + 1, z)}[facing]
    g.sign(sx, y + 11, sz, lines, facing=facing, glow=True, color="white")


def warehouse(g, x1, z1, x2, z2, h, rng, label):
    y = g.G
    color = rng.choice(("light_gray_concrete", "white_concrete", "brown_terracotta", "light_gray_terracotta"))
    g.fill(x1, y, z1, x2, y, z2, "smooth_stone")
    box_walls(g, x1, z1, x2, z2, y + 1, y + h, color)
    for x in range(x1, x2 + 1, 2):
        g.fill(x, y + 2, z1, x, y + h, z1, "smooth_stone")
        g.fill(x, y + 2, z2, x, y + h, z2, "smooth_stone")
    for x in range(x1 + 4, x2 - 6, 10):
        g.fill(x, y + 1, z2, x + 5, y + 5, z2, "iron_block")
        g.fill(x + 1, y + 1, z2, x + 4, y + 5, z2, "smooth_stone")
    windows(g, x1, z1, x2, z2, y + h - 2, 1, "glass_pane", 4, 2, 1)
    interior_lights(g, x1, z1, x2, z2, y + h - 1, 8, 12)
    gable(g, x1, z1, x2, z2, y + h + 1, "polished_andesite", "x" if x2 - x1 >= z2 - z1 else "z", 1, color, pitch=0.5)
    g.sign((x1 + x2) // 2, y + 7, z2 + 1, label, facing="south")
    g.reserved.append((x1, z1, x2, z2))


def water_tower(g, x, z, label):
    y = g.G
    for (dx, dz) in ((-4, -4), (4, -4), (-4, 4), (4, 4)):
        g.fill(x + dx, y + 1, z + dz, x + dx, y + 18, z + dz, "light_gray_concrete")
    for yy in (y + 7, y + 13):
        for k in range(-4, 5):
            g.set(x + k, yy, z - 4, "iron_bars")
            g.set(x + k, yy, z + 4, "iron_bars")
            g.set(x - 4, yy, z + k, "iron_bars")
            g.set(x + 4, yy, z + k, "iron_bars")
    g.fill(x, y + 1, z, x, y + 18, z, "iron_bars")
    for dx in range(-6, 7):
        for dz in range(-6, 7):
            r = math.hypot(dx, dz)
            if r <= 6.2:
                g.set(x + dx, y + 19, z + dz, "light_gray_concrete")
                if r > 5.2:
                    g.fill(x + dx, y + 20, z + dz, x + dx, y + 27, z + dz, "white_concrete")
                for k in range(5):
                    if r <= 6.2 - k * 1.4:
                        g.set(x + dx, y + 28 + k, z + dz, "light_gray_concrete")
    for (sx, sz, face) in ((x, z - 7, "north"), (x, z + 7, "south"), (x - 7, z, "west"), (x + 7, z, "east")):
        g.sign(sx, y + 24, sz, label, facing=face)
    g.set(x, y + 33, z, "redstone_block")
