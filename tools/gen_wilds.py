"""Structures that turn up on their own in the open world: a castle in the forest, ruined magus workshops and small
chapels of the Church. Every layout here is an original design."""

import json
import math
from random import Random

from gen_locations import Location
from gen_snowfield import ROOT

DATA = ROOT / "data/grailwar"


def chest(m, x, y, z, table, facing="south"):
    m.block(x, y, z, "chest", facing=facing, type="single", waterlogged="false")
    m.tiles[x, y, z] = {"id": "minecraft:chest", "LootTable": f"grailwar:chests/{table}"}


def ring(cx, cz, r):
    """Integer cells on a circle of radius r (a one-block-thick outline)."""
    cells = set()
    steps = max(24, int(r * 12))
    for i in range(steps):
        a = 2 * math.pi * i / steps
        cells.add((round(cx + r * math.cos(a)), round(cz + r * math.sin(a))))
    return cells


def disc(cx, cz, r):
    return {(x, z) for x in range(math.floor(cx - r), math.ceil(cx + r) + 1)
            for z in range(math.floor(cz - r), math.ceil(cz + r) + 1) if (x - cx) ** 2 + (z - cz) ** 2 <= r * r}


def gable_x(m, x1, z1, x2, z2, y, roof, fill):
    """A pitched roof whose ridge runs along x, with stair slopes and filled end walls."""
    half = (z2 - z1) // 2 + 1
    for k in range(half + 1):
        za, zb = z1 - 1 + k, z2 + 1 - k
        if za > zb:
            break
        yy = y + k
        if za == zb:
            m.box(x1 - 1, yy, za, x2 + 1, yy, za, roof)
            break
        m.box(x1 - 1, yy, za, x2 + 1, yy, za, f"{roof}_stairs", facing="south", half="bottom", shape="straight", waterlogged="false")
        m.box(x1 - 1, yy, zb, x2 + 1, yy, zb, f"{roof}_stairs", facing="north", half="bottom", shape="straight", waterlogged="false")
        if k > 0:
            for x in (x1, x2):
                m.box(x, yy, za + 1, x, yy, zb - 1, fill)
    return y + half


def round_tower(m, cx, cz, r, y0, height, wall, band, roof, rng, windows=True, skip=lambda x, y, z: False):
    """A round tower; cells for which skip(x, y, z) is true are left alone (where it is built into another wall)."""
    for y in range(y0, y0 + height):
        for x, z in ring(cx, cz, r):
            if not skip(x, y, z):
                m.block(x, y, z, band if (y - y0) % 7 == 6 else wall)
    # floors inside every seven blocks
    for y in range(y0 - 1, y0 + height, 7):
        for x, z in disc(cx, cz, r - 0.6):
            if (x, z) not in ring(cx, cz, r) and not skip(x, y, z):
                m.block(x, y, z, "spruce_planks")
    if windows:
        for y in range(y0 + 3, y0 + height - 2, 7):
            for a in (0, 90, 180, 270):
                x = round(cx + r * math.cos(math.radians(a)))
                z = round(cz + r * math.sin(math.radians(a)))
                if not skip(x, y, z):
                    m.box(x, y, z, x, y + 1, z, "light_gray_stained_glass")
    # crenellated ring then a tall conical cap
    top = y0 + height
    for i, (x, z) in enumerate(sorted(ring(cx, cz, r + 0.6))):
        m.block(x, top - 1, z, band)
    level = 0
    rr = r + 0.8
    while rr > 0.3:
        for x, z in ring(cx, cz, rr):
            m.block(x, top + level, z, roof)
        if level == 0:
            for x, z in disc(cx, cz, rr - 0.9):
                m.block(x, top + level, z, "spruce_planks")
        level += 1
        rr -= 0.55
    m.block(round(cx), top + level, round(cz), roof)
    m.block(round(cx), top + level + 1, round(cz), "lightning_rod", facing="up", powered="false", waterlogged="false")
    return top + level + 2


# ======================================================================================================= castle
def einzbern_castle():
    """A white castle standing alone in a deep forest: a long three-storey keep, four round corner towers, a walled
    forecourt with a fountain, a great hall with a long table and a ritual chamber beneath the north tower."""
    W, D, G = 61, 70, 4
    m = Location("einzbern_castle", W, D, G, 9101)
    rng = m.random
    m.base("stone", "grass_block")
    for _ in range(90):
        x, z = rng.randrange(W), rng.randrange(D)
        m.block(x, G, z, rng.choice(["podzol", "coarse_dirt", "moss_block"]))

    # forecourt
    x1, x2, zf1, zf2 = 14, 46, 42, 62
    m.surface(x1, zf1, x2, zf2, "stone_bricks")
    m.surface(x1 + 1, zf1 + 1, x2 - 1, zf2 - 1, "polished_andesite")
    m.surface(28, zf1, 32, D - 1, "polished_diorite")
    for x in (x1 - 1, x2 + 1):
        m.box(x, G + 1, zf1, x, G + 2, zf2 + 1, "stone_brick_wall", up="true", north="tall", south="tall", east="none", west="none", waterlogged="false")
    for x in range(x1 - 1, x2 + 2):
        if 27 <= x <= 33:
            continue
        m.box(x, G + 1, zf2 + 1, x, G + 2, zf2 + 1, "stone_brick_wall", up="true", east="tall", west="tall", north="none", south="none", waterlogged="false")
    for x in (26, 34):
        m.box(x, G + 1, zf2 + 1, x, G + 5, zf2 + 1, "polished_diorite")
        m.block(x, G + 6, zf2 + 1, "lantern", hanging="false", waterlogged="false")
    # fountain
    fx, fz = 30, 53
    for x, z in disc(fx, fz, 3.6):
        m.block(x, G, z, "polished_diorite")
    for x, z in ring(fx, fz, 3.6):
        m.block(x, G + 1, z, "polished_diorite_slab", type="bottom", waterlogged="false")
    for x, z in disc(fx, fz, 2.8):
        m.block(x, G, z, "water", level="0")
    m.box(fx, G, fz, fx, G + 2, fz, "quartz_pillar", axis="y")
    m.block(fx, G + 3, fz, "lantern", hanging="false", waterlogged="false")
    # topiary along the forecourt
    for z in range(zf1 + 2, zf2 - 1, 4):
        for x in (x1 + 2, x2 - 2):
            m.box(x, G + 1, z, x, G + 2, z, "spruce_leaves", persistent="true", distance="1", waterlogged="false")

    # keep
    kx1, kz1, kx2, kz2 = 12, 10, 48, 38
    H = 17
    m.box(kx1, G, kz1, kx2, G, kz2, "stone_bricks")
    m.box(kx1 + 1, G, kz1 + 1, kx2 - 1, G, kz2 - 1, "dark_oak_planks")
    for y in range(G + 1, G + H + 1):
        mat = "stone_bricks" if y == G + 1 else "polished_andesite" if y in (G + 9, G + H) else "polished_diorite"
        m.box(kx1, y, kz1, kx2, y, kz1, mat)
        m.box(kx1, y, kz2, kx2, y, kz2, mat)
        m.box(kx1, y, kz1, kx1, y, kz2, mat)
        m.box(kx2, y, kz1, kx2, y, kz2, mat)
    # tall windows on both floors
    for x in range(kx1 + 3, kx2 - 2, 4):
        for z in (kz1, kz2):
            m.box(x, G + 3, z, x, G + 7, z, "white_stained_glass")
            m.box(x, G + 11, z, x, G + 15, z, "white_stained_glass")
    for z in range(kz1 + 4, kz2 - 3, 4):
        for x in (kx1, kx2):
            m.box(x, G + 3, z, x, G + 7, z, "white_stained_glass")
            m.box(x, G + 11, z, x, G + 15, z, "white_stained_glass")
    # entrance
    m.box(28, G + 1, kz2, 32, G + 6, kz2, "air")
    m.box(27, G + 7, kz2, 33, G + 7, kz2, "chiseled_stone_bricks")
    for x in (27, 33):
        m.box(x, G + 1, kz2 + 1, x, G + 6, kz2 + 1, "quartz_pillar", axis="y")
    m.box(27, G + 7, kz2 + 1, 33, G + 7, kz2 + 1, "quartz_slab", type="bottom", waterlogged="false")
    m.box(28, G, kz2 + 1, 32, G, zf1 - 1, "polished_diorite")
    # second floor over the side rooms; the middle (great hall) is open two storeys high
    m.box(kx1 + 1, G + 9, kz1 + 1, kx2 - 1, G + 9, kz2 - 1, "dark_oak_planks")
    m.box(20, G + 9, kz1 + 6, 40, G + 9, kz2 - 6, "air")
    for x in range(20, 41):
        for z in (kz1 + 5, kz2 - 5):
            m.block(x, G + 10, z, "dark_oak_fence", north="false", south="false", east="true", west="true", waterlogged="false")
    for z in range(kz1 + 5, kz2 - 4):
        for x in (19, 41):
            m.block(x, G + 10, z, "dark_oak_fence", north="true", south="true", east="false", west="false", waterlogged="false")
    # grand staircase up the west side of the hall
    for k in range(9):
        m.box(14, G + 1 + k, kz2 - 3 - k, 17, G + 1 + k, kz2 - 3 - k, "dark_oak_stairs", facing="north", half="bottom", shape="straight", waterlogged="false")
        m.box(14, G + 1, kz2 - 3 - k, 17, G + k, kz2 - 3 - k, "dark_oak_planks")
    m.box(14, G + 9, 28, 17, G + 9, 36, "air")  # the stairwell
    m.box(kx1 + 1, G + 17, kz1 + 1, kx2 - 1, G + 17, kz2 - 1, "dark_oak_planks")  # ceiling under the roof
    # red carpet from the door to the table, the long table and its chairs
    m.box(29, G + 1, 24, 31, G + 1, kz2 - 1, "red_carpet")
    m.box(25, G + 1, 15, 35, G + 1, 17, "dark_oak_planks")
    m.box(25, G + 2, 15, 35, G + 2, 17, "white_carpet")
    for x in range(25, 36, 2):
        m.block(x, G + 1, 14, "dark_oak_stairs", facing="north", half="bottom", shape="straight", waterlogged="false")
        m.block(x, G + 1, 18, "dark_oak_stairs", facing="south", half="bottom", shape="straight", waterlogged="false")
    for x in (26, 30, 34):
        m.block(x, G + 3, 16, "candle", candles="3", lit="false", waterlogged="false")
    # fireplace on the north wall
    m.box(27, G + 1, kz1 + 1, 33, G + 6, kz1 + 1, "bricks")
    m.box(29, G + 1, kz1 + 1, 31, G + 3, kz1 + 1, "air")
    m.block(30, G + 1, kz1 + 1, "campfire", facing="south", lit="true", signal_fire="false", waterlogged="false")
    m.box(28, G + 7, kz1 + 1, 32, G + 16, kz1 + 1, "bricks")
    # white banners and chandeliers
    for x in (22, 38):
        m.box(x, G + 4, kz1 + 1, x, G + 4, kz1 + 1, "white_wall_banner", facing="south")
    for x, z in ((25, 22), (35, 22), (30, 30)):
        m.box(x, G + 12, z, x, G + 16, z, "chain", axis="y", waterlogged="false")  # hung from the ceiling
        m.block(x, G + 11, z, "lantern", hanging="true", waterlogged="false")
    # library and the lady's room upstairs
    for x in range(kx1 + 1, 19):
        m.box(x, G + 10, kz1 + 1, x, G + 13, kz1 + 1, "bookshelf")
    m.block(15, G + 10, kz1 + 4, "lectern", facing="north", has_book="false", powered="false")
    chest(m, 13, G + 10, kz1 + 7, "einzbern_castle", facing="east")
    m.block(44, G + 10, kz1 + 3, "white_bed", facing="north", part="head", occupied="false")
    m.block(44, G + 10, kz1 + 4, "white_bed", facing="north", part="foot", occupied="false")
    m.block(46, G + 10, kz1 + 3, "white_carpet")
    m.block(42, G + 10, kz1 + 1, "white_wall_banner", facing="south")
    for x in range(kx1 + 2, kx2 - 1, 6):
        for z in (kz1 + 2, kz2 - 2):
            m.block(x, G + 15, z, "light", level="12", waterlogged="false")
            m.block(x, G + 6, z, "light", level="12", waterlogged="false")
    # ritual chamber on the ground floor, east wing
    m.box(42, G + 1, kz1 + 1, 42, G + 8, kz2 - 8, "polished_diorite")
    m.box(42, G + 1, 24, 42, G + 3, 25, "air")
    for x, z in ring(45, 18, 2.4):
        m.block(x, G, z, "red_nether_bricks")
    m.block(45, G + 1, 18, "grailwar:leyline_anchor")
    for x, z in ((43, 15), (47, 15), (43, 21), (47, 21)):
        m.block(x, G + 1, z, "candle", candles="2", lit="false", waterlogged="false")
    chest(m, 46, G + 1, kz1 + 1, "einzbern_castle", facing="south")

    top = gable_x(m, kx1, kz1, kx2, kz2, G + H + 1, "deepslate_tile", "polished_diorite")
    def in_keep(x, y, z):
        return kx1 < x < kx2 and kz1 < z < kz2 and y <= G + H + 1

    for x, z in ((kx1, kz1), (kx2, kz1), (kx1, kz2), (kx2, kz2)):
        round_tower(m, x, z, 3.6, G + 1, 32, "polished_diorite", "stone_bricks", "deepslate_tiles", rng, skip=in_keep)
    # spruce forest edging the clearing
    for _ in range(40):
        x, z = rng.randrange(3, W - 3), rng.randrange(3, D - 3)
        inside_keep = kx1 - 6 <= x <= kx2 + 6 and kz1 - 6 <= z <= kz2 + 4
        inside_court = x1 - 3 <= x <= x2 + 3 and zf1 - 2 <= z <= D - 1
        if inside_keep or inside_court:
            continue
        m.tree(x, z, kind="spruce")
    m.sign(35, G + 1, zf2 + 3, "アインツベルン城", "Einzbern Castle")
    m.save()
    return top


# ================================================================================================ workshop ruin
def magus_workshop():
    """What is left of a magus's tower: a broken ring of wall, a chalk-and-iron ritual circle on the floor, shelves of
    books gone to mould and one chest nobody came back for."""
    W, D, G = 25, 25, 3
    m = Location("magus_workshop", W, D, G, 9203)
    rng = m.random
    m.base("stone", "grass_block")
    cx, cz, r = 12, 12, 5.5
    for x, z in disc(cx, cz, r + 0.4):
        m.block(x, G, z, rng.choice(["stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks", "polished_andesite"]))
    for x, z in disc(cx, cz, 2.6):
        m.block(x, G, z, "polished_deepslate")
    for x, z in ring(cx, cz, 2.6):
        m.block(x, G, z, "red_nether_bricks")
    m.block(cx, G, cz, "chiseled_stone_bricks")
    # the wall stands to different heights all round
    cells = sorted(ring(cx, cz, r), key=lambda p: math.atan2(p[1] - cz, p[0] - cx))
    for i, (x, z) in enumerate(cells):
        h = int(6 + 6 * (0.5 + 0.5 * math.sin(i * 0.31 + 1.2)) + rng.randint(-1, 1))
        if 3 <= (i % 40) <= 5:  # the doorway
            continue
        for y in range(G + 1, G + 1 + h):
            m.block(x, y, z, rng.choice(["stone_bricks", "stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks"]))
        if i % 9 == 4 and h > 5:
            m.box(x, G + 3, z, x, G + 4, z, "air")
    # rubble outside
    for _ in range(26):
        a, d = rng.random() * 2 * math.pi, r + 1 + rng.random() * 4
        x, z = round(cx + d * math.cos(a)), round(cz + d * math.sin(a))
        if 0 <= x < W and 0 <= z < D:
            m.block(x, G + 1, z, rng.choice(["cobblestone", "mossy_cobblestone", "mossy_cobblestone"]))
    # inside: shelves, a lectern, a cauldron, the chest, cobwebs
    for x, z in ((cx - 4, cz - 1), (cx - 4, cz), (cx - 4, cz + 1)):
        m.box(x, G + 1, z, x, G + 2, z, "bookshelf")
    m.block(cx + 3, G + 1, cz - 3, "lectern", facing="west", has_book="false", powered="false")
    m.block(cx + 3, G + 1, cz + 3, "cauldron")
    m.block(cx + 2, G + 1, cz + 4, "brewing_stand", has_bottle_0="false", has_bottle_1="false", has_bottle_2="false")
    chest(m, cx, G + 1, cz - 4, "magus_workshop", facing="south")
    for x, z in ((cx - 2, cz - 2), (cx + 2, cz - 2), (cx - 2, cz + 2), (cx + 2, cz + 2)):
        m.block(x, G + 1, z, "candle", candles=str(rng.randint(1, 4)), lit="false", waterlogged="false")
    for _ in range(6):
        a, d = rng.random() * 2 * math.pi, r - 1
        m.block(round(cx + d * math.cos(a)), G + rng.randint(4, 7), round(cz + d * math.sin(a)), "cobweb")
    # a fallen floor, half of it still hanging on
    for x, z in disc(cx + 1, cz + 1, 3.2):
        if rng.random() < 0.55:
            m.block(x, G + 6, z, "spruce_slab", type="bottom", waterlogged="false")
    m.tree(3, 3)
    m.tree(21, 20)
    m.sign(cx + 1, G + 1, D - 3, "魔術工房跡", "Ruined Magus Workshop")
    m.save()


# ======================================================================================================= chapel
def church_chapel():
    """A small white chapel of the Church with a bell tower over the door, pews, an altar and a cross."""
    W, D, G = 21, 31, 3
    m = Location("church_chapel", W, D, G, 9305)
    m.base("dirt", "grass_block")
    m.surface(9, 25, 11, D - 1, "gravel")
    nx1, nz1, nx2, nz2 = 4, 5, 16, 24
    H = 9
    m.box(nx1, G, nz1, nx2, G, nz2, "stone_bricks")
    m.box(nx1 + 1, G, nz1 + 1, nx2 - 1, G, nz2 - 1, "polished_andesite")
    for y in range(G + 1, G + H + 1):
        for z in (nz1, nz2):
            m.box(nx1, y, z, nx2, y, z, "smooth_quartz")
        for x in (nx1, nx2):
            m.box(x, y, nz1, x, y, nz2, "smooth_quartz")
    for x, z in ((nx1, nz1), (nx2, nz1), (nx1, nz2), (nx2, nz2)):
        m.box(x, G + 1, z, x, G + H, z, "quartz_pillar", axis="y")
    for z in range(nz1 + 3, nz2 - 2, 4):
        for x in (nx1, nx2):
            m.box(x, G + 3, z, x, G + 6, z, "blue_stained_glass")
            m.block(x, G + 7, z, "red_stained_glass")
    # roof, ridge along z
    for k in range((nx2 - nx1) // 2 + 2):
        xa, xb = nx1 - 1 + k, nx2 + 1 - k
        if xa > xb:
            break
        y = G + H + 1 + k
        if xa == xb:
            m.box(xa, y, nz1 - 1, xa, y, nz2 + 1, "deepslate_tiles")
            break
        m.box(xa, y, nz1 - 1, xa, y, nz2 + 1, "deepslate_tile_stairs", facing="east", half="bottom", shape="straight", waterlogged="false")
        m.box(xb, y, nz1 - 1, xb, y, nz2 + 1, "deepslate_tile_stairs", facing="west", half="bottom", shape="straight", waterlogged="false")
        if k > 0:
            for z in (nz1, nz2):
                m.box(xa + 1, y, z, xb - 1, y, z, "smooth_quartz")
    # pews, aisle and altar
    m.box(10, G + 1, nz1 + 4, 10, G + 1, nz2 - 1, "red_carpet")
    for z in range(nz1 + 6, nz2 - 2, 2):
        m.box(nx1 + 2, G + 1, z, 8, G + 1, z, "spruce_stairs", facing="north", half="bottom", shape="straight", waterlogged="false")
        m.box(12, G + 1, z, nx2 - 2, G + 1, z, "spruce_stairs", facing="north", half="bottom", shape="straight", waterlogged="false")
    m.box(7, G + 1, nz1 + 2, 13, G + 1, nz1 + 3, "polished_diorite")
    m.box(8, G + 2, nz1 + 2, 12, G + 2, nz1 + 2, "quartz_slab", type="bottom", waterlogged="false")
    for x in (8, 12):
        m.block(x, G + 3, nz1 + 2, "candle", candles="3", lit="false", waterlogged="false")
    m.block(10, G + 2, nz1 + 3, "lectern", facing="south", has_book="false", powered="false")
    # the cross on the east-facing wall behind the altar
    m.box(10, G + 3, nz1 + 1, 10, G + 8, nz1 + 1, "chiseled_quartz_block")
    m.box(9, G + 7, nz1 + 1, 11, G + 7, nz1 + 1, "chiseled_quartz_block")
    chest(m, 14, G + 1, nz1 + 1, "church_chapel", facing="south")
    for z in range(nz1 + 3, nz2, 5):
        for x in (nx1 + 1, nx2 - 1):
            m.block(x, G + 7, z, "light", level="12", waterlogged="false")
    # door and bell tower
    m.box(9, G + 1, nz2, 11, G + 4, nz2, "air")
    m.box(8, G + 1, nz2 + 1, 12, G + 1, nz2 + 1, "quartz_slab", type="bottom", waterlogged="false")
    tx1, tz1, tx2, tz2 = 8, nz2 - 2, 12, nz2 + 2
    for y in range(G + H + 1, G + H + 9):
        for x in (tx1, tx2):
            m.box(x, y, tz1, x, y, tz2, "smooth_quartz")
        for z in (tz1, tz2):
            m.box(tx1, y, z, tx2, y, z, "smooth_quartz")
    for x in (tx1, tx2):
        m.box(x, G + H + 5, tz1 + 1, x, G + H + 7, tz2 - 1, "air")
    for z in (tz1, tz2):
        m.box(tx1 + 1, G + H + 5, z, tx2 - 1, G + H + 7, z, "air")
    m.box(tx1, G + H + 9, tz1, tx2, G + H + 9, tz2, "deepslate_tiles")
    m.block(10, G + H + 7, nz2, "bell", attachment="ceiling", facing="north", powered="false")
    m.block(10, G + H + 8, nz2, "smooth_quartz")
    m.box(10, G + H + 10, nz2, 10, G + H + 12, nz2, "chiseled_quartz_block")
    m.box(9, G + H + 11, nz2, 11, G + H + 11, nz2, "chiseled_quartz_block")
    m.tree(2, 28)
    m.tree(18, 2)
    m.sign(13, G + 1, D - 2, "聖堂教会 礼拝堂", "Chapel of the Holy Church")
    m.save()


# ================================================================================================= data files
# ======================================================================================================= Fuyuki's old houses
def from_fuyuki(name, build, crop, seed, below, size=(320, 192)):
    """Builds one of Fuyuki's residences on a scratch grid, as the district does, and cuts it out as a structure of
    its own. {below} layers of ground are kept under the street level so a cellar has somewhere to go."""
    import numpy as np
    import fuyuki_miyama as mi
    from citylib import Grid
    g = Grid(name, size[0], size[1], 64, mi.G, seed)
    g.reserved = []
    build(g)
    x1, z1, x2, z2 = crop
    y0 = mi.G - below
    m = Location(name, x2 - x1 + 1, z2 - z1 + 1, below, seed)
    m.base("dirt", "grass_block")
    sub = g.a[x1:x2 + 1, y0:, z1:z2 + 1]
    for x, y, z in zip(*np.nonzero(sub)):
        m.blocks[int(x), int(y), int(z)] = g.pal[sub[x, y, z]]
    for (x, y, z), nbt in g.nbt.items():
        if x1 <= x <= x2 and z1 <= z <= z2 and y >= y0:
            m.tiles[x - x1, y - y0, z - z1] = nbt
    return m


def floor_cells(m, carpet):
    """The carpeted floor of the house's ground storey: its cells and the height the carpet lies at."""
    cells = [(x, y, z) for (x, y, z), (n, _) in m.blocks.items() if n == f"minecraft:{carpet}"]
    low = min(y for _, y, _ in cells)
    return [(x, z) for x, y, z in cells if y == low], low


def nearest(cells, cx, cz):
    return min(cells, key=lambda c: (c[0] - cx) ** 2 + (c[1] - cz) ** 2)


def tohsaka_mansion():
    """The Tohsaka house: a brick manor on a terrace behind an iron fence, rose hedges and a fountain before it. The
    family's jewels and papers are kept in a chest in the middle of the ground floor."""
    import fuyuki_miyama as mi
    m = from_fuyuki("tohsaka_mansion", mi.tohsaka_residence, (204, 14, 292, 112), 21, 3)
    cells, y = floor_cells(m, "red_carpet")
    cx = sum(x for x, _ in cells) / len(cells)
    cz = sum(z for _, z in cells) / len(cells)
    x, z = nearest(cells, cx, cz)
    chest(m, x, y, z, "tohsaka_mansion", facing="west")
    m.save()


def emiya_residence():
    """The Emiya house: a samurai-style residence behind a plastered wall, with a dojo, a pond garden and the old
    storehouse where a circle still lies drawn on the floor. One of the storehouse's chests holds what was left."""
    import fuyuki_miyama as mi
    x1, z1 = 0, 468
    m = from_fuyuki("emiya_residence", mi.emiya_residence, (x1, z1, 119, 575), 41, 3, size=(128, 576))
    # the storehouse's first chest (94 + 1, 480 + 1 on the district grid) becomes the one with something in it
    chest(m, 95 - x1, mi.Y + 1 - (mi.G - 3), 481 - z1, "emiya_residence", facing="south")
    m.save()


def matou_mansion():
    """The Matou house: a dark manor behind a high wall in an overgrown yard. Under the floor is the cellar where the
    old man keeps his worms, and the chest of what the family still owns."""
    import fuyuki_miyama as mi
    below = 7
    m = from_fuyuki("matou_mansion", mi.matou_residence, (206, 118, 292, 189), 33, below)
    rng = m.random
    cells, y = floor_cells(m, "purple_carpet")
    cx = round(sum(x for x, _ in cells) / len(cells))
    cz = round(sum(z for _, z in cells) / len(cells))
    fy = y - 1  # the floorboards the carpet lies on
    r = 4
    # the cellar: stone walls, a floor of soul soil and sculk, cobwebs in the corners and soul lanterns
    m.box(cx - r - 1, 0, cz - r - 1, cx + r + 1, fy - 1, cz + r + 1, "deepslate_bricks")
    m.box(cx - r, 1, cz - r, cx + r, fy - 1, cz + r, "air")
    for x in range(cx - r, cx + r + 1):
        for z in range(cz - r, cz + r + 1):
            m.block(x, 0, z, rng.choice(["soul_soil", "sculk", "sculk", "mud"]))
            if rng.random() < 0.12:
                m.block(x, 1, z, "sculk_vein", down="true", up="false", north="false", south="false", east="false", west="false",
                        waterlogged="false")
    for x, z in ((cx - r, cz - r), (cx + r, cz - r), (cx - r, cz + r)):
        m.block(x, fy - 1, z, "cobweb")
        m.block(x, 1, z, "soul_lantern", hanging="false", waterlogged="false")
    # the way down: a ladder on the south wall through a gap in the floor
    lx, lz = cx + r - 1, cz + r
    for yy in range(1, fy + 1):
        m.block(lx, yy, lz, "ladder", facing="north", waterlogged="false")
    m.block(lx, fy, lz + 1, "deepslate_bricks")
    m.block(lx, y, lz, "air")
    chest(m, cx - r + 1, 1, cz, "matou_mansion", facing="east")
    m.block(cx, 1, cz - r + 1, "candle", candles="3", lit="false", waterlogged="false")
    m.save()


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(value, f, indent=2, ensure_ascii=False)
        f.write("\n")


def item(name, weight=1, count=None):
    e = {"type": "minecraft:item", "name": name if ":" in name else f"grailwar:{name}", "weight": weight}
    if count:
        e["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": count[0], "max": count[1]}}]
    return e


def worldgen():
    places = {
        "einzbern_castle": dict(biomes=["minecraft:forest", "minecraft:dark_forest", "minecraft:taiga", "minecraft:snowy_taiga",
                                        "minecraft:old_growth_spruce_taiga", "minecraft:old_growth_pine_taiga", "minecraft:birch_forest"],
                                spacing=72, separation=30, salt=91017311, height=-4, reach=80),
        "magus_workshop": dict(biomes=["minecraft:plains", "minecraft:forest", "minecraft:birch_forest", "minecraft:meadow",
                                       "minecraft:savanna", "minecraft:taiga", "minecraft:flower_forest", "minecraft:windswept_hills"],
                               spacing=34, separation=12, salt=91017313, height=-3, reach=40),
        "church_chapel": dict(biomes=["minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow", "minecraft:snowy_plains",
                                      "minecraft:cherry_grove"],
                              spacing=40, separation=14, salt=91017317, height=-3, reach=40),
        "tohsaka_mansion": dict(biomes=["minecraft:plains", "minecraft:meadow", "minecraft:forest", "minecraft:flower_forest",
                                        "minecraft:cherry_grove", "minecraft:birch_forest"],
                                spacing=80, separation=32, salt=91017319, height=-3, reach=80),
        "emiya_residence": dict(biomes=["minecraft:plains", "minecraft:meadow", "minecraft:cherry_grove", "minecraft:forest",
                                        "minecraft:sunflower_plains"],
                                spacing=80, separation=32, salt=91017327, height=-3, reach=80),
        "matou_mansion": dict(biomes=["minecraft:dark_forest", "minecraft:forest", "minecraft:swamp", "minecraft:taiga",
                                      "minecraft:old_growth_spruce_taiga"],
                              spacing=80, separation=32, salt=91017323, height=-7, reach=80),
    }
    for name, p in places.items():
        write_json(DATA / f"worldgen/structure/{name}.json", {
            "type": "minecraft:jigsaw", "biomes": f"#grailwar:has_structure/{name}",
            "step": "surface_structures", "spawn_overrides": {}, "terrain_adaptation": "beard_thin",
            "start_pool": f"grailwar:{name}", "size": 1, "start_height": {"absolute": p["height"]},
            "project_start_to_heightmap": "WORLD_SURFACE_WG", "max_distance_from_center": p["reach"],
            "use_expansion_hack": False,
        })
        write_json(DATA / f"worldgen/template_pool/{name}.json", {"fallback": "minecraft:empty", "elements": [{
            "weight": 1, "element": {"element_type": "minecraft:single_pool_element", "projection": "rigid",
                                      "location": f"grailwar:{name}", "processors": "minecraft:empty"},
        }]})
        write_json(DATA / f"worldgen/structure_set/{name}.json", {
            "structures": [{"structure": f"grailwar:{name}", "weight": 1}],
            "placement": {"type": "minecraft:random_spread", "salt": p["salt"], "spacing": p["spacing"], "separation": p["separation"]},
        })
        write_json(DATA / f"tags/worldgen/biome/has_structure/{name}.json", {"values": p["biomes"]})

    write_json(DATA / "loot_table/chests/einzbern_castle.json", {"type": "minecraft:chest", "pools": [
        {"rolls": 1, "entries": [item("catalyst_heracles", 4), item("catalyst_arthur", 2), item("catalyst_iskandar", 1),
                                 item("grail_fragment", 1)]},
        {"rolls": {"type": "minecraft:uniform", "min": 2, "max": 4}, "entries": [
            item("kings_wine", 3), item("minecraft:diamond", 2, (1, 2)), item("minecraft:emerald", 3, (1, 4)),
            item("minecraft:gold_ingot", 4, (2, 5)), item("seal_ink", 2), item("spirit_origin", 1), item("emiya_bento", 2)]},
        {"rolls": 1, "entries": [item("minecraft:book", 3, (1, 3)), item("minecraft:white_wool", 2, (2, 6))]},
        # the case the magus killer left behind in the castle
        {"rolls": 1, "entries": [item("contender", 1), item("contender_round", 3, (2, 5)), item("calico_m950", 1),
                                 item("parabellum_rounds", 3, (8, 24)), {"type": "minecraft:empty", "weight": 4}]},
    ]})
    write_json(DATA / "loot_table/chests/magus_workshop.json", {"type": "minecraft:chest", "pools": [
        {"rolls": {"type": "minecraft:uniform", "min": 1, "max": 2}, "entries": [
            item("master_grimoire", 2), item("mercury_chalk", 3), item("seal_ink", 2), item("kohaku_medicine", 3, (1, 2)),
            item("black_key", 2, (2, 5)), item("azoth_sword", 1)]},
        {"rolls": {"type": "minecraft:uniform", "min": 2, "max": 4}, "entries": [
            item("minecraft:amethyst_shard", 4, (1, 4)), item("minecraft:lapis_lazuli", 4, (2, 6)),
            item("minecraft:emerald", 2, (1, 2)), item("minecraft:diamond", 1), item("minecraft:redstone", 3, (2, 6)),
            item("minecraft:paper", 3, (1, 5))]},
        {"rolls": {"type": "minecraft:uniform", "min": 0, "max": 1}, "entries": [
            item("catalyst_medea", 1), item("catalyst_emiya", 1), item("catalyst_touko_aozaki", 1), item("catalyst_aoko", 1),
            item("catalyst_zouken", 1), item("catalyst_lord_logres", 1), item("spirit_origin", 1)]},
    ]})
    write_json(DATA / "loot_table/chests/tohsaka_mansion.json", {"type": "minecraft:chest", "pools": [
        # the pendant that called the Archer, the dagger from the priest, the old fossil that called the King
        # and, rarely, the jewel sword the family has been trying to make since the wizard's day
        {"rolls": 1, "entries": [item("catalyst_emiya", 3), item("azoth_sword", 2), item("catalyst_gilgamesh", 1), item("master_grimoire", 1),
                                 item("jewel_sword", 1)]},
        {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5}, "entries": [
            item("minecraft:diamond", 2, (1, 2)), item("minecraft:emerald", 3, (1, 3)), item("minecraft:amethyst_shard", 3, (2, 5)),
            item("minecraft:lapis_lazuli", 3, (2, 6)), item("minecraft:redstone", 3, (2, 6)), item("minecraft:gold_ingot", 2, (1, 3)),
            item("seal_ink", 2), item("mercury_chalk", 1)]},
    ]})
    write_json(DATA / "loot_table/chests/emiya_residence.json", {"type": "minecraft:chest", "pools": [
        # the sheath that lay in the boy's body, the old tiger's bamboo sword, and lunch for the road
        {"rolls": 1, "entries": [item("catalyst_arthur", 2), item("tiger_shinai", 3), item("catalyst_taiga", 1), item("master_grimoire", 1)]},
        {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5}, "entries": [
            item("emiya_bento", 4, (1, 2)), item("minecraft:iron_ingot", 3, (2, 5)), item("minecraft:redstone", 2, (2, 6)),
            item("minecraft:iron_sword", 1), item("minecraft:bread", 2, (2, 4)), item("seal_ink", 1), item("mercury_chalk", 1)]},
    ]})
    write_json(DATA / "loot_table/chests/matou_mansion.json", {"type": "minecraft:chest", "pools": [
        {"rolls": 1, "entries": [item("catalyst_medusa", 3), item("catalyst_zouken", 1), item("catalyst_shinji", 1),
                                 item("catalyst_lancelot_berserker", 1)]},
        {"rolls": {"type": "minecraft:uniform", "min": 2, "max": 4}, "entries": [
            item("minecraft:spider_eye", 3, (1, 3)), item("minecraft:rotten_flesh", 3, (2, 5)), item("minecraft:string", 2, (2, 6)),
            item("minecraft:book", 2, (1, 2)), item("seal_ink", 2), item("master_grimoire", 1), item("minecraft:emerald", 1, (1, 2))]},
    ]})
    write_json(DATA / "loot_table/chests/church_chapel.json", {"type": "minecraft:chest", "pools": [
        {"rolls": 1, "entries": [item("black_key", 1, (3, 8))]},
        {"rolls": {"type": "minecraft:uniform", "min": 1, "max": 3}, "entries": [
            item("mapo_tofu", 3), item("ciel_curry", 3), item("minecraft:bread", 4, (1, 3)), item("seal_ink", 1),
            item("minecraft:candle", 2, (1, 3))]},
        {"rolls": {"type": "minecraft:uniform", "min": 0, "max": 1}, "entries": [
            item("catalyst_ciel", 1), item("catalyst_kirei_assassin", 1), item("catalyst_jeanne", 1)]},
    ]})


if __name__ == "__main__":
    einzbern_castle()
    magus_workshop()
    church_chapel()
    tohsaka_mansion()
    matou_mansion()
    emiya_residence()
    worldgen()
    print("castle, workshop, chapel and the Tohsaka, Matou and Emiya houses written")
