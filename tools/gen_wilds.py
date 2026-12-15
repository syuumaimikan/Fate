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
    """The Einzbern castle in its forest: see castle_einzbern for the design."""
    import castle_einzbern
    m = castle_einzbern.build()
    hang(m)
    m.save()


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
    hang(m)
    m.save()


# ======================================================================================================= chapel
def church_chapel():
    """A Gothic chapel of the Church: see chapel_church for the design."""
    import chapel_church
    m = chapel_church.build()
    hang(m)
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
    hang(m)
    m.save()


def emiya_residence():
    """The Emiya house: a samurai-style residence behind a plastered wall, with a dojo, a pond garden and the old
    storehouse where a circle still lies drawn on the floor. One of the storehouse's chests holds what was left."""
    import fuyuki_miyama as mi
    x1, z1 = 0, 468
    m = from_fuyuki("emiya_residence", mi.emiya_residence, (x1, z1, 119, 575), 41, 3, size=(128, 576))
    # the storehouse's first chest (94 + 1, 480 + 1 on the district grid) becomes the one with something in it
    chest(m, 95 - x1, mi.Y + 1 - (mi.G - 3), 481 - z1, "emiya_residence", facing="south")
    hang(m)
    m.save()


def tohno_residence(g):
    """The Tohno house in Misaki: a great western mansion with a dark green roof at the heart of its own forest,
    behind a high stone wall. A long gravel drive climbs from the gate; off in the trees stands the Japanese-style
    annex where the family keeps what it would rather not look at."""
    import fuyuki_miyama as mi
    import fuyuki_houses as fh
    from citylib import View, tree, lamp_post, conifer
    rng = Random(77)
    y = mi.G
    x1, z1, x2, z2 = 4, 4, 111, 117
    # forest floor
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            r = rng.random()
            g.set(x, y, z, "podzol" if r < 0.18 else "coarse_dirt" if r < 0.26 else "grass_block")
    # high stone wall with a gate in the south side
    gate = (x1 + x2) // 2
    for x in range(x1, x2 + 1):
        for z in (z1, z2):
            g.fill(x, y + 1, z, x, y + 4, z, "stone_bricks" if rng.random() > 0.2 else "mossy_stone_bricks")
            g.set(x, y + 5, z, "stone_brick_slab", type="bottom", waterlogged="false")
    for z in range(z1, z2 + 1):
        for x in (x1, x2):
            g.fill(x, y + 1, z, x, y + 4, z, "stone_bricks" if rng.random() > 0.2 else "mossy_stone_bricks")
            g.set(x, y + 5, z, "stone_brick_slab", type="bottom", waterlogged="false")
    g.fill(gate - 3, y + 1, z2, gate + 3, y + 5, z2, mi.VOID)
    g.fill(gate - 3, y + 1, z2, gate + 3, y + 4, z2, "iron_bars")
    g.fill(gate - 1, y + 1, z2, gate + 1, y + 3, z2, mi.VOID)
    for dx in (-4, 4):
        g.fill(gate + dx, y + 1, z2, gate + dx, y + 6, z2, "polished_andesite")
        g.set(gate + dx, y + 7, z2, "lantern", hanging="false", waterlogged="false")
    g.sign(gate - 6, y + 2, z2 + 1, ["遠野邸", "Tohno Residence"], facing="south")
    # the mansion itself, facing the drive
    style = {"wall": "smooth_sandstone", "trim": "dark_oak_planks", "roof": "dark_prismarine", "base": "stone_bricks",
             "floor": "dark_oak_planks", "carpet": "red_carpet", "chimney": "stone_bricks", "door": "dark_oak",
             "glass": "glass_pane", "rail": "stone_brick_wall", "step": "stone_brick",
             "tiles": ("polished_diorite", "polished_andesite"), "bed": "white"}
    v = View.lot(g, gate - 34, z1 + 6, gate + 34, z1 + 62, "s")
    bu1, bv1, bu2, bv2 = mi.mansion(v, rng, style)
    cu = (bu1 + bu2) // 2
    # a round lawn before the portico with the drive running round it
    fx, fz = v.to(cu, bv2 + 17)
    for dx in range(-7, 8):
        for dz in range(-7, 8):
            r = (dx * dx + dz * dz) ** 0.5
            if r <= 7.4:
                g.set(fx + dx, y, fz + dz, "gravel" if r > 4.6 else "grass_block")
                g.fill(fx + dx, y + 1, fz + dz, fx + dx, y + 8, fz + dz, mi.VOID)
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            g.set(fx + dx, y + 1, fz + dz, "red_tulip" if (dx + dz) % 2 else "white_tulip")
    g.set(fx, y + 1, fz, "rose_bush", half="lower")
    g.set(fx, y + 2, fz, "rose_bush", half="upper")
    # the long drive from the gate, lined with lamps
    _, front = v.to(cu, bv2 + 8)
    for z in range(front, z2):
        for x in range(gate - 2, gate + 3):
            if (x - fx) ** 2 + (z - fz) ** 2 > 5.0 ** 2:
                g.set(x, y, z, "gravel")
            g.fill(x, y + 1, z, x, y + 8, z, mi.VOID)
        if z % 8 == 0 and z > fz + 8:
            for dx in (-4, 4):
                lamp_post(g, gate + dx, z, y + 1, 3, "lantern")
    # the annex: a Japanese house in a clearing among the trees, joined by a stepping-stone path
    ax1, az1, ax2, az2 = x2 - 18, z1 + 70, x2 - 4, z1 + 90
    for x in range(ax1 - 2, ax2 + 2):
        for z in range(az1 - 2, az2 + 2):
            g.set(x, y, z, "grass_block")
    fh.jhouse(View.lot(g, ax1, az1, ax2, az2, "w"), rng)
    for x in range(gate + 3, ax1 - 1, 2):
        zz = (az1 + az2) // 2 + int(2 * math.sin(x * 0.3))
        g.set(x, y, zz, "stone_slab", type="double", waterlogged="false")
        g.fill(x, y + 1, zz, x, y + 3, zz, mi.VOID)
    # the forest: dense, old, broken only by the house, the drive and the annex clearing
    hx1, hz1 = v.to(bu1 - 3, bv1 - 3)
    hx2, hz2 = v.to(bu2 + 3, bv2 + 26)
    house = (min(hx1, hx2), min(hz1, hz2), max(hx1, hx2), max(hz1, hz2))
    for _ in range(260):
        x, z = rng.randint(x1 + 3, x2 - 3), rng.randint(z1 + 3, z2 - 3)
        if house[0] <= x <= house[2] and house[1] <= z <= house[3]:
            continue
        if gate - 6 <= x <= gate + 6 and z > house[3] - 2:
            continue
        if ax1 - 5 <= x <= ax2 + 3 and az1 - 5 <= z <= az2 + 4:
            continue
        if any(g.a[x + dx, y + 1, z + dz] > 1 for dx, dz in ((0, 0), (1, 0), (0, 1))):
            continue
        k = rng.random()
        if k < 0.15:
            conifer(g, x, z, y + 1, rng, rng.randint(9, 13))
        else:
            tree(g, x, z, y + 1, "dark_oak" if k < 0.55 else "oak" if k < 0.85 else "birch", rng, 1.1 + rng.random() * 0.4)
    g.reserved.append((x1, z1, x2, z2))


def tohno_mansion():
    """The Tohno house: the forest, the wall, the mansion and its annex. Whatever the family keeps of the night's
    trade is in a chest in the middle of the ground floor."""
    m = from_fuyuki("tohno_mansion", tohno_residence, (0, 0, 115, 121), 77, 3, size=(128, 128))
    cells, y = floor_cells(m, "red_carpet")
    cx = sum(x for x, _ in cells) / len(cells)
    cz = sum(z for _, z in cells) / len(cells)
    x, z = nearest(cells, cx, cz + 2)
    chest(m, x, y, z, "tohno_mansion", facing="south")
    hang(m)
    m.save()


def kuonji_residence(g):
    """The Kuonji house in Misaki: an old western mansion with a black slate roof and a corner tower, alone on top
    of a wooded hill. A gravel path winds up the slope from the gateposts at the foot; in the garden beside the
    house a white pavilion keeps a table laid for tea."""
    import fuyuki_miyama as mi
    from citylib import View, tree, lamp_post, conifer
    rng = Random(83)
    G = mi.G
    x1, z1, x2, z2 = 4, 4, 107, 107
    cx, cz = 55, 44
    RX, RZ, H, FALL = 40, 31, 6, 12

    def height(x, z):
        r = math.hypot((x - cx) / RX, (z - cz - 3) / RZ)
        if r <= 1:
            return H
        return max(0, H - int((r - 1) * min(RX, RZ) * H / FALL + 0.5))

    # the hill: forest floor below, a lawn on top
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            h = height(x, z)
            k = rng.random()
            top = "grass_block" if h == H else "podzol" if k < 0.14 else "coarse_dirt" if k < 0.2 else "grass_block"
            if h > 0:
                g.raise_column(x, z, h, top)
            else:
                g.set(x, G, z, top)
    yt = G + H
    style = {"wall": "calcite", "trim": "dark_oak_planks", "roof": "polished_blackstone_brick", "base": "polished_andesite",
             "floor": "dark_oak_planks", "carpet": "blue_carpet", "chimney": "stone_bricks", "door": "dark_oak",
             "glass": "glass_pane", "rail": "polished_blackstone_brick_wall", "step": "polished_andesite", "tower": True,
             "gramophone": True, "rug": ("light_blue_carpet", "white_carpet"), "bed": "blue",
             "tiles": ("polished_diorite", "polished_blackstone")}
    v = View.lot(g, cx - 30, cz - 24, cx + 30, cz + 24, "s", y=yt)
    bu1, bv1, bu2, bv2 = mi.mansion(v, rng, style)
    cu = (bu1 + bu2) // 2
    # a lawn before the door, the path round it
    fx, fz = v.to(cu, bv2 + 16)
    for dx in range(-7, 8):
        for dz in range(-7, 8):
            r = (dx * dx + dz * dz) ** 0.5
            if r <= 7.4:
                g.set(fx + dx, yt, fz + dz, "gravel" if r > 4.6 else "grass_block")
                g.fill(fx + dx, yt + 1, fz + dz, fx + dx, yt + 8, fz + dz, mi.VOID)
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            g.set(fx + dx, yt + 1, fz + dz, "allium" if (dx + dz) % 2 else "cornflower")
    g.set(fx, yt + 1, fz, "lilac", half="lower")
    g.set(fx, yt + 2, fz, "lilac", half="upper")
    _, front = v.to(cu, bv2 + 8)
    for z in range(front, fz - 4):
        for x in range(fx - 2, fx + 3):
            g.set(x, yt, z, "gravel")
            g.fill(x, yt + 1, z, x, yt + 8, z, mi.VOID)
    # the path winding down the slope to the gateposts at the foot of the hill
    path = []
    for z in range(fz + 5, z2 + 1):
        px = fx + int(round(7 * math.sin((z - fz - 5) * 0.11)))
        path.append((px, z))
        for x in range(px - 1, px + 2):
            h = height(x, z)
            g.set(x, G + h, z, "gravel" if h == H else "dirt_path" if rng.random() < 0.7 else "gravel")
            g.fill(x, G + h + 1, z, x, G + h + 6, z, mi.VOID)
        if z % 9 == 0 and z < z2 - 4:
            for dx in (-3, 3):
                lamp_post(g, px + dx, z, G + height(px + dx, z) + 1, 3, "lantern")
    gx, _ = path[-1]
    for dx in (-3, 3):
        g.fill(gx + dx, G + 1, z2, gx + dx, G + 4, z2, "polished_andesite")
        g.set(gx + dx, G + 5, z2, "lantern", hanging="false", waterlogged="false")
    g.sign(gx - 5, G + 2, z2, ["久遠寺邸", "Kuonji Residence"], facing="south")
    # the garden pavilion west of the house, its table laid for tea
    px, pz = cx - 33, cz + 2
    for dx in range(-6, 7):
        for dz in range(-6, 7):
            r = math.hypot(dx, dz)
            if r <= 6.2:
                g.fill(px + dx, yt + 1, pz + dz, px + dx, yt + 9, pz + dz, mi.VOID)
                g.set(px + dx, yt, pz + dz, "polished_diorite" if r <= 3.7 else "grass_block")
    for i in range(8):
        a = i * math.pi / 4
        qx, qz = px + int(round(3.2 * math.cos(a))), pz + int(round(3.2 * math.sin(a)))
        g.fill(qx, yt + 1, qz, qx, yt + 3, qz, "quartz_pillar", axis="y")
    for dx in range(-5, 6):
        for dz in range(-5, 6):
            r = math.hypot(dx, dz)
            if r <= 4.6:
                g.set(px + dx, yt + 4, pz + dz, "polished_blackstone_brick_slab", type="bottom", waterlogged="false")
            if r <= 3.0:
                g.set(px + dx, yt + 4, pz + dz, "polished_blackstone_bricks")
                g.set(px + dx, yt + 5, pz + dz, "polished_blackstone_brick_slab", type="bottom", waterlogged="false")
            if r <= 1.5:
                g.set(px + dx, yt + 5, pz + dz, "polished_blackstone_bricks")
                g.set(px + dx, yt + 6, pz + dz, "polished_blackstone_brick_slab", type="bottom", waterlogged="false")
    g.set(px, yt + 6, pz, "polished_blackstone_brick_wall", up="true", north="none", south="none", east="none", west="none",
          waterlogged="false")
    g.set(px, yt + 3, pz, "lantern", hanging="true", waterlogged="false")
    g.set(px, yt + 1, pz, "dark_oak_fence", waterlogged="false")
    g.set(px, yt + 2, pz, "white_carpet")
    for (dx, dz, f) in ((-1, 0, "west"), (1, 0, "east"), (0, -1, "north"), (0, 1, "south")):
        g.set(px + dx, yt + 1, pz + dz, "dark_oak_stairs", facing=f, half="bottom", shape="straight", waterlogged="false")
    # flower beds round the pavilion
    for i in range(14):
        a = i * 2 * math.pi / 14
        qx, qz = px + int(round(5.2 * math.cos(a))), pz + int(round(5.2 * math.sin(a)))
        if abs(qz - pz) <= 1 and qx > px:
            continue
        flower = ("rose_bush", "lilac", "peony")[i % 3]
        g.set(qx, yt + 1, qz, flower, half="lower")
        g.set(qx, yt + 2, qz, flower, half="upper")
    for x in range(px + 6, v.to(bu1, 0)[0] - 1):
        g.set(x, yt, pz, "gravel")
    # the wood: dense on the slope and below, thinning to a few old trees about the lawn on top
    hx1, hz1 = v.to(bu1 - 4, bv1 - 3)
    hx2, hz2 = v.to(bu2 + 6, bv2 + 24)
    house = (min(hx1, hx2), min(hz1, hz2), max(hx1, hx2), max(hz1, hz2))
    for _ in range(320):
        x, z = rng.randint(x1 + 3, x2 - 3), rng.randint(z1 + 3, z2 - 3)
        if house[0] <= x <= house[2] and house[1] <= z <= house[3]:
            continue
        if math.hypot(x - px, z - pz) < 9:
            continue
        if any(abs(x - qx) < 5 and abs(z - qz) < 3 for qx, qz in path):
            continue
        h = height(x, z)
        if h == H and rng.random() < 0.7:
            continue
        y = G + h + 1
        if any(g.a[x + dx, y, z + dz] > 1 for dx, dz in ((0, 0), (1, 0), (0, 1))):
            continue
        k = rng.random()
        if k < 0.12:
            conifer(g, x, z, y, rng, rng.randint(9, 13))
        else:
            tree(g, x, z, y, "dark_oak" if k < 0.45 else "oak" if k < 0.8 else "birch", rng, 1.1 + rng.random() * 0.4)
    g.reserved.append((x1, z1, x2, z2))


def kuonji_mansion():
    """The Kuonji house: the hill, the wood, the house and its garden. What the family keeps is in a chest in the
    middle of the ground floor."""
    m = from_fuyuki("kuonji_mansion", kuonji_residence, (0, 0, 111, 111), 83, 3, size=(128, 128))
    cells, y = floor_cells(m, "blue_carpet")
    cx = sum(x for x, _ in cells) / len(cells)
    cz = sum(z for _, z in cells) / len(cells)
    x, z = nearest(cells, cx, cz + 2)
    chest(m, x, y, z, "kuonji_mansion", facing="south")
    hang(m)
    m.save()


def matou_mansion():
    """The Matou house: a dark manor behind a high wall in an overgrown yard. A ladder through the floor goes down into
    the worm cellar, a deep vault of wet stone round a pit where the old man keeps his worms. On the walkway above the
    pit stand his desk and the chest of what the family still owns."""
    import fuyuki_miyama as mi
    below = 10
    m = from_fuyuki("matou_mansion", mi.matou_residence, (206, 118, 292, 189), 33, below)
    rng = m.random
    cells, y = floor_cells(m, "purple_carpet")
    cx = round(sum(x for x, _ in cells) / len(cells))
    cz = round(sum(z for _, z in cells) / len(cells))
    fy = y - 1                     # the floorboards the carpet lies on
    walk = 2                       # the walkway's blocks; the pit's floor is two below it
    x1, x2, z1, z2 = cx - 7, cx + 7, cz - 9, cz + 5
    pcx, pcz = cx, cz - 2
    bricks = ["deepslate_bricks", "deepslate_bricks", "cracked_deepslate_bricks", "deepslate_tiles", "cracked_deepslate_tiles"]
    # the vault: walls and ceiling of old deepslate, damp with moss low down
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            for yy in range(0, fy):
                edge = x in (x1, x2) or z in (z1, z2) or yy in (0, fy - 1)
                if edge:
                    m.block(x, yy, z, "moss_block" if yy <= 3 and rng.random() < 0.25 else rng.choice(bricks))
                else:
                    m.block(x, yy, z, "air")
    # the walkway round the walls and the pit within it
    for x in range(x1 + 1, x2):
        for z in range(z1 + 1, z2):
            d = (x - pcx) ** 2 + (z - pcz) ** 2
            if d <= 4.4 ** 2:
                m.block(x, 0, z, rng.choice(["sculk", "sculk", "mud", "soul_soil"]))
                if rng.random() < 0.45:
                    m.block(x, 1, z, "sculk_vein", down="true", up="false", north="false", south="false", east="false",
                            west="false", waterlogged="false")
            else:
                m.box(x, 0, z, x, walk, z, "deepslate_tiles" if d <= 5.3 ** 2 else rng.choice(bricks))
    for x in range(x1 + 1, x2):
        for z in range(z1 + 1, z2):
            if 4.4 ** 2 < (x - pcx) ** 2 + (z - pcz) ** 2 <= 5.3 ** 2:
                m.block(x, walk, z, "polished_deepslate")
                if (x + z) % 3 == 0:
                    m.block(x, walk + 1, z, "iron_bars", north="false", south="false", east="false", west="false",
                            waterlogged="false")
    # pillars at the pit's corners with chains hanging into it, lanterns of pale fire on some
    for dx, dz in ((-5, -5), (5, -5), (-5, 5), (5, 5)):
        px, pz = pcx + dx, pcz + dz
        if x1 < px < x2 and z1 < pz < z2:
            m.box(px, walk + 1, pz, px, fy - 2, pz, "polished_deepslate")
            m.block(px, walk + 1, pz, "chiseled_deepslate")
    for i, (dx, dz) in enumerate(((-2, -1), (1, -3), (3, 1), (-1, 2), (0, 0), (-3, -3), (2, 3))):
        length = 5 + (i * 3) % 6
        for yy in range(fy - length, fy):
            m.block(pcx + dx, yy, pcz + dz, "chain", axis="y", waterlogged="false")
        if i % 2 == 0:
            m.block(pcx + dx, fy - length - 1, pcz + dz, "soul_lantern", hanging="true", waterlogged="false")
    # dripstone hanging from the vault
    for _ in range(26):
        x, z = rng.randrange(x1 + 1, x2), rng.randrange(z1 + 1, z2)
        if (x, fy - 2, z) in m.blocks and m.blocks[x, fy - 2, z][0] != "minecraft:air":
            continue
        m.block(x, fy - 2, z, "pointed_dripstone", vertical_direction="down", thickness="tip", waterlogged="false")
    # the old man's corner on the west walkway: desk, lectern, candles, rotting shelves, skulls and bones
    wx = x1 + 1
    for z in range(pcz - 3, pcz + 4):
        m.box(wx, walk + 1, z, wx, walk + 3, z, "bookshelf" if z % 3 else "cobweb")
    m.block(wx + 2, walk + 1, pcz - 1, "dark_oak_slab", type="top", waterlogged="false")
    m.block(wx + 2, walk + 1, pcz, "dark_oak_slab", type="top", waterlogged="false")
    m.block(wx + 2, walk + 2, pcz - 1, "candle", candles="3", lit="true", waterlogged="false")
    m.block(wx + 2, walk + 2, pcz, "skeleton_skull", rotation="4")
    m.block(wx + 3, walk + 1, pcz - 1, "dark_oak_stairs", facing="east", half="bottom", shape="straight", waterlogged="false")
    m.block(wx + 1, walk + 1, pcz + 2, "lectern", facing="east", has_book="false", powered="false")
    chest(m, wx + 1, walk + 1, pcz - 3, "matou_mansion", facing="east")
    m.block(wx + 1, walk + 1, pcz + 4, "bone_block", axis="y")
    m.block(wx + 2, walk + 1, pcz + 4, "bone_block", axis="x")
    m.block(wx + 1, walk + 2, pcz + 4, "skeleton_skull", rotation="6")
    m.block(wx + 1, walk + 1, pcz - 5, "brewing_stand", has_bottle_0="true", has_bottle_1="false", has_bottle_2="true")
    m.block(wx + 2, walk + 1, pcz - 5, "cauldron")
    # cages on the north walkway
    for cx0 in (pcx - 4, pcx + 1):
        for dx in range(0, 3):
            for dz in range(0, 2):
                x, z = cx0 + dx, z1 + 1 + dz
                if dx in (0, 2) or dz == 1:
                    m.box(x, walk + 1, z, x, walk + 3, z, "iron_bars", north="false", south="false", east="false",
                          west="false", waterlogged="false")
        m.block(cx0 + 1, walk + 1, z1 + 1, "bone_block", axis="y")
        m.block(cx0 + 1, walk + 4, z1 + 1, "chain", axis="y", waterlogged="false")
    # candles on the walkway, cobwebs high in the corners
    for x, z in ((x1 + 1, z2 - 1), (x2 - 1, z2 - 1), (x2 - 1, z1 + 1), (pcx, z2 - 1)):
        m.block(x, walk + 1, z, "candle", candles="4", lit="true", waterlogged="false")
    for x, z in ((x1 + 1, z1 + 1), (x2 - 1, z1 + 1), (x1 + 1, z2 - 1), (x2 - 1, z2 - 1)):
        m.box(x, fy - 3, z, x, fy - 2, z, "cobweb")
    m.block(pcx, walk + 1, z2 - 1, "soul_campfire", facing="north", lit="true", signal_fire="false", waterlogged="false")
    # the way down: a ladder on the south wall through a gap in the floor
    lx, lz = cx + 3, z2 - 1
    for yy in range(walk + 1, fy + 1):
        m.block(lx, yy, lz, "ladder", facing="north", waterlogged="false")
    m.block(lx, y, lz, "air")
    hang(m)
    m.save()


# the paintings each house keeps on its walls (see gen_paintings.py)
PAINTINGS = {
    "einzbern_castle": [("einzbern_winter", 3, 2), ("flower_field", 3, 2), ("grail_altar", 2, 2)],
    "magus_workshop": [("clock_tower", 2, 2)],
    "church_chapel": [("grail_altar", 2, 2)],
    "tohsaka_mansion": [("hillside_mansion", 3, 3), ("clock_tower", 2, 2), ("crimson_moon", 2, 2)],
    "emiya_residence": [("harbour_bridge", 3, 2), ("sword_hill", 3, 2)],
    "tohno_mansion": [("crimson_moon", 2, 2), ("temple_stairs", 2, 3), ("flower_field", 3, 2)],
    "matou_mansion": [("grail_altar", 2, 2), ("harbour_bridge", 3, 2)],
    "kuonji_mansion": [("hillside_mansion", 3, 3), ("flower_field", 3, 2), ("clock_tower", 2, 2)],
}


def hang(m):
    """Hangs the house's paintings on its bare indoor walls."""
    wanted = PAINTINGS.get(m.name, [])
    # the chapel's nave is tall: its ceiling is far above the paintings on its walls
    got = m.hang_paintings([(f"grailwar:{v}", w, h) for v, w, h in wanted], seed=len(m.name) * 7919,
                           inside=16 if m.name == "church_chapel" else 6)
    print(f"{m.name}: hung {len(got)} of {len(wanted)} paintings")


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
        "tohno_mansion": dict(biomes=["minecraft:forest", "minecraft:birch_forest", "minecraft:dark_forest",
                                      "minecraft:old_growth_birch_forest"],
                              spacing=84, separation=34, salt=91017331, height=-3, reach=80),
        "matou_mansion": dict(biomes=["minecraft:dark_forest", "minecraft:forest", "minecraft:swamp", "minecraft:taiga",
                                      "minecraft:old_growth_spruce_taiga"],
                              spacing=80, separation=32, salt=91017323, height=-10, reach=80),
        "kuonji_mansion": dict(biomes=["minecraft:forest", "minecraft:birch_forest", "minecraft:flower_forest",
                                       "minecraft:old_growth_birch_forest", "minecraft:windswept_forest"],
                               spacing=84, separation=34, salt=91017337, height=-3, reach=80),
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
                                      "location": f"grailwar:{name}", "processors": "grailwar:hanging"},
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
    write_json(DATA / "loot_table/chests/tohno_mansion.json", {"type": "minecraft:chest", "pools": [
        # the knife of the clan that hunted demons, the glasses that keep the lines out of sight, a princess's ribbon
        {"rolls": 1, "entries": [item("nanaya_knife", 3), item("catalyst_shiki_tohno", 3), item("catalyst_arcueid", 1),
                                 item("catalyst_ciel", 1), item("master_grimoire", 1), item("mystic_eye_killer", 2)]},
        {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5}, "entries": [
            item("kohaku_medicine", 3, (1, 2)), item("black_tea", 3, (1, 2)), item("hisui_cooking", 3, (1, 2)),
            item("minecraft:gold_nugget", 3, (3, 8)),
            item("minecraft:book", 2, (1, 3)), item("minecraft:sweet_berries", 2, (2, 6)), item("seal_ink", 1),
            item("minecraft:emerald", 1, (1, 2))]},
    ]})
    write_json(DATA / "loot_table/chests/kuonji_mansion.json", {"type": "minecraft:chest", "pools": [
        # the mistress's old picture book, the lodger's school ribbon, the new boy's work gloves
        {"rolls": 1, "entries": [item("catalyst_alice_kuonji", 3), item("catalyst_aoko", 3), item("catalyst_soujuurou", 2),
                                 item("master_grimoire", 1)]},
        {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5}, "entries": [
            item("black_tea", 5, (1, 3)), item("minecraft:cookie", 3, (2, 6)), item("minecraft:book", 3, (1, 3)),
            item("minecraft:paper", 2, (2, 5)), item("minecraft:candle", 2, (1, 3)), item("seal_ink", 2),
            item("minecraft:amethyst_shard", 2, (1, 3)), item("minecraft:emerald", 1, (1, 2))]},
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
    tohno_mansion()
    kuonji_mansion()
    worldgen()
    print("castle, workshop, chapel and the Tohsaka, Matou, Emiya, Tohno and Kuonji houses written")
