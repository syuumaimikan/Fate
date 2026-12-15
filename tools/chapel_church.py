"""A Gothic chapel of the Church, standing alone in open country (an original design).

A single nave of four bays under a ribbed vault ends in a round apse with the altar. A bell tower with a tall spire
stands over the door; a sacristy leans against the east wall; a small churchyard of wooden crosses and headstones lies
behind a railing to the west. Buttresses between the bays, lancet windows of stained glass, a choir loft with organ
pipes over the door and a ladder up the tower to the bell."""

import math

from castle_einzbern import (PANE, candle, chandelier, disc, door, fence, lantern, light, ring, slab, stair)
from gen_locations import Location

W, D, G = 31, 48, 3
WALL, STONE, ROOF = "smooth_quartz", "stone_bricks", "deepslate_tile"
NAVE = (10, 15, 20, 37)       # outer walls
TOWER = (12, 37, 18, 43)
SACRISTY = (20, 16, 25, 21)
APSE = (15, 15, 5.5)          # centre and outer radius of the half-round apse, north of the nave
RIBS = (16, 21, 26, 31, 36)
GLASS = (("blue", "light_blue", "blue", "purple", "red", "yellow"),
         ("red", "orange", "red", "purple", "blue", "yellow"),
         ("green", "lime", "green", "blue", "purple", "yellow"),
         ("purple", "magenta", "purple", "blue", "red", "yellow"))


def chest(m, x, y, z, facing="south"):
    m.block(x, y, z, "chest", facing=facing, type="single", waterlogged="false")
    m.tiles[x, y, z] = {"id": "minecraft:chest", "LootTable": "grailwar:chests/church_chapel"}


def lancet(m, x, z, run, yb, colours, width=2):
    """A pointed window glazed in bands of colour, its first column at x (run 'z') or z (run 'x')."""
    lo, hi = ("north", "south") if run == "z" else ("west", "east")
    for i in range(width):
        cx, cz = (x, z + i) if run == "z" else (x + i, z)
        for k, c in enumerate(colours):
            m.block(cx, yb + k, cz, f"{c}_stained_glass_pane", **PANE)
    top = yb + len(colours)
    if width == 2:
        stair(m, *((x, top, z) if run == "z" else (x, top, z)), "quartz", lo, "top")
        stair(m, *((x, top, z + 1) if run == "z" else (x + 1, top, z)), "quartz", hi, "top")


def build():
    m = Location("church_chapel", W, D, G, 9305)
    rng = m.random
    m.base("dirt", "grass_block")
    grounds(m, rng)
    nave(m)
    apse(m)
    tower(m)
    sacristy(m)
    interior(m)
    m.sign(18, G + 1, 46, "聖堂教会 礼拝堂", "Chapel of the Holy Church")
    return m


def grounds(m, rng):
    for _ in range(60):
        x, z = rng.randrange(W), rng.randrange(D)
        m.block(x, G, z, rng.choice(["coarse_dirt", "podzol", "moss_block"]))
    m.box(14, G, 44, 16, G, D - 1, "gravel")
    for z in (45, 47):
        for x in (13, 17):
            m.box(x, G + 1, z, x, G + 2, z, "polished_blackstone_wall", up="true", north="none", south="none",
                  east="none", west="none", waterlogged="false")
            lantern(m, x, G + 3, z)
    # the churchyard: a railing on a low wall, rows of wooden crosses and headstones, a yew
    x1, z1, x2, z2 = 1, 18, 7, 42
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            edge = x in (x1, x2) or z in (z1, z2)
            if edge and not (x == x2 and 29 <= z <= 31):
                m.block(x, G + 1, z, "stone_brick_wall", up="true", north="none", south="none", east="none",
                        west="none", waterlogged="false")
                if (x + z) % 4 == 0:
                    m.block(x, G + 2, z, "stone_brick_wall", up="true", north="none", south="none", east="none",
                            west="none", waterlogged="false")
                    lantern(m, x, G + 3, z) if (x, z) in ((x1, z1), (x1, z2), (x2, z1), (x2, z2)) else None
                else:
                    m.block(x, G + 2, z, "iron_bars", **PANE)
    # graves in two rows, each a wooden cross or a headstone at the head of a mound facing the chapel
    for z in range(21, 41, 3):
        for x in (2, 5):
            if 28 <= z <= 32 and x == 5:
                continue
            m.block(x + 1, G, z, "coarse_dirt")
            m.block(x + 1, G + 1, z, rng.choice(["poppy", "white_tulip", "lily_of_the_valley", "short_grass"]))
            if (x + z) % 2:
                m.box(x, G + 1, z, x, G + 3, z, "dark_oak_fence", **PANE)
                m.block(x, G + 2, z - 1, "dark_oak_fence", **PANE)
                m.block(x, G + 2, z + 1, "dark_oak_fence", **PANE)
            else:
                m.block(x, G + 1, z, "chiseled_stone_bricks")
                slab(m, x, G + 2, z, "stone_brick")
    yew(m, 2, 30)
    yew(m, 26, 8)
    yew(m, 28, 40)


def yew(m, x, z):
    for y in range(G + 1, G + 5):
        m.block(x, y, z, "spruce_log", axis="y")
    for y in range(G + 2, G + 11):
        r = 1.6 if y < G + 8 else 1.0 if y < G + 10 else 0.4
        for dx, dz in disc(0, 0, r):
            px, pz = x + dx, z + dz
            if 0 <= px < W and 0 <= pz < D and (px, y, pz) not in m.blocks:
                m.block(px, y, pz, "spruce_leaves", persistent="true", distance="1", waterlogged="false")


def nave(m):
    x1, z1, x2, z2 = NAVE
    m.box(x1, G, z1, x2, G, z2, STONE)
    for y in range(G + 1, G + 12):
        mat = STONE if y == G + 1 else WALL
        m.box(x1, y, z1, x1, y, z2, mat)
        m.box(x2, y, z1, x2, y, z2, mat)
        m.box(x1, y, z2, x2, y, z2, mat)
    # lancets between the ribs, three-coloured bands, and buttresses at every rib
    bays = ((18, 0), (23, 1), (28, 2), (33, 3))
    for z, c in bays:
        lancet(m, x1, z, "z", G + 3, GLASS[c])
        if z != 18:
            lancet(m, x2, z, "z", G + 3, GLASS[(c + 1) % 4])
        for x in (x1 - 1, x2 + 1):
            slab(m, x, G + 2, z, "stone_brick", "top")
            slab(m, x, G + 2, z + 1, "stone_brick", "top")
    for z in RIBS:
        for side, (xi, xo, face) in (("w", (x1 - 1, x1 - 2, "east")), ("e", (x2 + 1, x2 + 2, "west"))):
            if side == "e" and z <= SACRISTY[3]:
                continue
            m.box(xi, G, z, xi, G + 9, z, STONE)
            stair(m, xi, G + 10, z, "stone_brick", face)
            m.box(xo, G, z, xo, G + 5, z, STONE)
            stair(m, xo, G + 6, z, "stone_brick", face)
    # a band of stone under the eaves
    for z in range(z1, z2 + 1):
        stair(m, x1 - 1, G + 11, z, "stone_brick", "east", "top")
        stair(m, x2 + 1, G + 11, z, "stone_brick", "west", "top")
    # the roof, ridge along z, with a gable over the apse
    for k in range(7):
        xa, xb, y = x1 - 1 + k, x2 + 1 - k, G + 12 + k
        for z in range(z1 - 1, z2 + 1):
            if xa == xb:
                m.block(xa, y, z, f"{ROOF}s")
            else:
                stair(m, xa, y, z, ROOF, "east")
                stair(m, xb, y, z, ROOF, "west")
        if xa < xb and k > 0:
            m.box(xa + 1, y, z1, xb - 1, y, z1, WALL)
    m.box(15, G + 19, z1, 15, G + 21, z1, "polished_blackstone_wall", up="true", north="none", south="none",
          east="none", west="none", waterlogged="false")
    m.block(14, G + 20, z1, "polished_blackstone_wall", up="false", east="low", west="none", north="none", south="none",
            waterlogged="false")
    m.block(16, G + 20, z1, "polished_blackstone_wall", up="false", west="low", east="none", north="none", south="none",
            waterlogged="false")


def apse(m):
    cx, cz, r = APSE
    for x, z in disc(cx, cz, r):
        if z <= cz:
            m.block(x, G, z, STONE)
    shell = {c for c in ring(cx, cz, r) | ring(cx, cz, r - 0.5) if c[1] <= cz} - set(disc(cx, cz, r - 1.0))
    for y in range(G + 1, G + 12):
        for x, z in shell:
            m.block(x, y, z, STONE if y == G + 1 else WALL)
    # four lancets round the apse, a cross on the wall between them
    for a in (200, 240, 300, 340):
        x = round(cx + r * math.cos(math.radians(a)))
        z = round(cz + r * math.sin(math.radians(a)))
        for k, c in enumerate(("blue", "light_blue", "yellow", "light_blue", "blue", "red")):
            m.block(x, G + 3 + k, z, f"{c}_stained_glass_pane", **PANE)
    # the apse roof: a half cone of tiles
    level, rr = 0, r + 0.9
    while rr > 0.4:
        for x, z in ring(cx, cz, rr) | ring(cx, cz, rr - 0.4):
            if z <= cz:
                m.block(x, G + 12 + level, z, f"{ROOF}s")
        level += 1
        rr -= 0.95
    for x, z in disc(cx, cz, r - 0.6):
        if z <= cz:
            m.block(x, G + 12, z, "spruce_planks")


def tower(m):
    x1, z1, x2, z2 = TOWER
    m.box(x1, G, z1, x2, G, z2, STONE)
    m.box(x1 + 1, G, z1 + 1, x2 - 1, G, z2 - 1, "polished_andesite")
    top = G + 22
    for y in range(G + 1, top + 1):
        mat = STONE if y in (G + 1, G + 11, G + 16, top) else WALL
        for x in range(x1, x2 + 1):
            m.block(x, y, z1, mat)
            m.block(x, y, z2, mat)
        for z in range(z1, z2 + 1):
            m.block(x1, y, z, mat)
            m.block(x2, y, z, mat)
    for x, z in ((x1, z1), (x2, z1), (x1, z2), (x2, z2)):
        for y in range(G + 1, top + 1):
            m.block(x, y, z, "quartz_bricks" if y % 2 else STONE)
    # the door: a pointed arch in a stone surround, steps down to the path
    m.box(14, G + 1, z2, 16, G + 4, z2, "air")
    stair(m, 14, G + 5, z2, "quartz", "west", "top")
    stair(m, 16, G + 5, z2, "quartz", "east", "top")
    m.block(15, G + 5, z2, "air")
    m.block(15, G + 6, z2, "chiseled_quartz_block")
    for x in (13, 17):
        m.box(x, G + 1, z2 + 1, x, G + 5, z2 + 1, "quartz_pillar", axis="y")
    m.box(13, G + 6, z2 + 1, 17, G + 6, z2 + 1, "quartz_slab", type="bottom", waterlogged="false")
    for x in range(14, 17):
        stair(m, x, G, z2 + 1, "stone_brick", "north")
    # a round window over the door, slits higher up
    for x, z in ((15, z2),):
        for dy in (8, 9, 10):
            m.block(14, G + dy, z, "red_stained_glass_pane" if dy == 9 else "yellow_stained_glass_pane", **PANE)
            m.block(16, G + dy, z, "red_stained_glass_pane" if dy == 9 else "yellow_stained_glass_pane", **PANE)
        m.box(15, G + 8, z, 15, G + 10, z, "blue_stained_glass_pane", **PANE)
        m.block(15, G + 7, z, "yellow_stained_glass_pane", **PANE)
        m.block(15, G + 11, z, "yellow_stained_glass_pane", **PANE)
    for x, z in ((x1, 40), (x2, 40)):
        m.box(x, G + 13, z, x, G + 14, z, "glass_pane", **PANE)
    # inside: floors, a ladder up the east wall and the belfry with its bell
    m.box(x1 + 1, G + 6, z1 + 1, x2 - 1, G + 6, z2 - 1, "spruce_planks")
    m.box(x1 + 1, G + 16, z1 + 1, x2 - 1, G + 16, z2 - 1, "spruce_planks")
    for y in range(G + 1, G + 17):
        m.block(x2 - 1, y, 41, "ladder", facing="west", waterlogged="false")
    for y in (G + 6, G + 16):
        m.block(x2 - 1, y, 41, "ladder", facing="west", waterlogged="false")
    for side in ("n", "s", "w", "e"):
        for y in range(G + 17, G + 21):
            if side in ("n", "s"):
                m.box(14, y, z1 if side == "n" else z2, 16, y, z1 if side == "n" else z2, "air")
            else:
                m.box(x1 if side == "w" else x2, y, 39, x1 if side == "w" else x2, y, 41, "air")
        if side in ("n", "s"):
            z = z1 if side == "n" else z2
            stair(m, 14, G + 20, z, "quartz", "west", "top")
            stair(m, 16, G + 20, z, "quartz", "east", "top")
        else:
            x = x1 if side == "w" else x2
            stair(m, x, G + 20, 39, "quartz", "north", "top")
            stair(m, x, G + 20, 41, "quartz", "south", "top")
    m.box(x1 + 1, G + 21, z1 + 1, x2 - 1, G + 21, z2 - 1, "spruce_planks")
    m.block(15, G + 19, 40, "bell", attachment="ceiling", facing="north", powered="false")
    m.block(15, G + 20, 40, "dark_oak_log", axis="x")
    # corbelled parapet and a tall spire with a cross
    for x in range(x1 - 1, x2 + 2):
        for z in range(z1 - 1, z2 + 2):
            if x in (x1 - 1, x2 + 1) or z in (z1 - 1, z2 + 1):
                face = "south" if z == z1 - 1 else "north" if z == z2 + 1 else "east" if x == x1 - 1 else "west"
                stair(m, x, top, z, "stone_brick", face, "top")
                m.block(x, top + 1, z, STONE)
                if (x + z) % 2 == 0:
                    m.block(x, top + 2, z, STONE)
    m.box(x1, top, z1, x2, top, z2, STONE)
    level = 0
    while x1 + level <= x2 - level:
        lx1, lx2, lz1, lz2 = x1 + level, x2 - level, z1 + level, z2 - level
        for k in range(3):
            y = top + 1 + level * 3 + k
            for x in range(lx1, lx2 + 1):
                for z in range(lz1, lz2 + 1):
                    if x in (lx1, lx2) or z in (lz1, lz2):
                        if k < 2:
                            m.block(x, y, z, f"{ROOF}s")
                        else:
                            face = "south" if z == lz1 else "north" if z == lz2 else "east" if x == lx1 else "west"
                            stair(m, x, y, z, ROOF, face)
        level += 1
    peak = top + 1 + level * 3
    m.box(15, peak - 1, 40, 15, peak + 3, 40, "gold_block")
    m.box(14, peak + 2, 40, 16, peak + 2, 40, "gold_block")


def sacristy(m):
    x1, z1, x2, z2 = SACRISTY
    m.box(x1, G, z1, x2, G, z2, STONE)
    m.box(x1 + 1, G, z1 + 1, x2 - 1, G, z2 - 1, "spruce_planks")
    for y in range(G + 1, G + 7):
        mat = STONE if y == G + 1 else WALL
        for x in range(x1, x2 + 1):
            m.block(x, y, z1, mat)
            m.block(x, y, z2, mat)
        for z in range(z1, z2 + 1):
            m.block(x2, y, z, mat)
    for z in (18,):
        lancet(m, x2, z, "z", G + 2, ("light_blue", "blue", "yellow"))
    for k in range(7):
        x = x2 + 1 - k
        for z in range(z1 - 1, z2 + 2):
            stair(m, x, G + 7 + k, z, ROOF, "west")
    door(m, NAVE[2], G + 1, 20, "east")
    m.block(NAVE[2], G + 3, 20, "chiseled_quartz_block")
    # vestments, the chest and a small table with the oils
    m.block(24, G + 1, 17, "loom", facing="west")
    m.block(24, G + 1, 20, "barrel", facing="west", open="false")
    m.block(24, G + 2, 20, "barrel", facing="west", open="false")
    chest(m, 21, G + 1, 17, "south")
    slab(m, 22, G + 1, 20, "spruce", "top")
    candle(m, 22, G + 2, 20, 2, "white")
    m.block(23, G + 1, 17, "brewing_stand", has_bottle_0="false", has_bottle_1="false", has_bottle_2="false")
    m.block(22, G + 5, 18, "chain", axis="y", waterlogged="false")
    lantern(m, 22, G + 4, 18, hanging=True)


def interior(m):
    x1, z1, x2, z2 = NAVE
    cx, cz, r = APSE
    # floor: a stone border, chequered within, a red aisle; the chancel raised two steps in the apse
    for x in range(x1 + 1, x2):
        for z in range(z1, z2):
            m.block(x, G, z, "polished_andesite" if x in (x1 + 1, x2 - 1) else
                    "polished_diorite" if (x + z) % 2 else "smooth_stone")
    m.box(x1 + 1, G + 1, z1, x2 - 1, G + 1, z1, "air")
    for x, z in disc(cx, cz, r - 1.0):
        if z <= cz:
            m.block(x, G, z, "polished_andesite")
            m.block(x, G + 1, z, "smooth_quartz")
    for x in range(x1 + 1, x2):
        stair(m, x, G + 1, 16, "quartz", "north")
        m.block(x, G + 1, 15, "smooth_quartz")
    for z in range(17, 37):
        for x in (14, 15, 16):
            m.block(x, G + 1, z, "red_carpet")
    # the altar, the cross and the candles
    m.box(13, G + 2, 12, 17, G + 2, 12, "chiseled_quartz_block")
    for x in range(13, 18):
        slab(m, x, G + 3, 12, "quartz")
    for x in (13, 17):
        candle(m, x, G + 4, 12, 3, "white")
    m.block(15, G + 4, 12, "gold_block")
    m.box(15, G + 3, 11, 15, G + 9, 11, "gold_block")
    m.box(14, G + 7, 11, 16, G + 7, 11, "gold_block")
    for x, z in ((12, 13), (18, 13)):
        m.box(x, G + 2, z, x, G + 3, z, "quartz_pillar", axis="y")
        candle(m, x, G + 4, z, 4, "white")
    m.block(15, G + 2, 14, "white_carpet")
    # ribs: engaged columns and a pointed vault, the ribs white against grey webs
    for z in range(z1 + 1, z2):
        rib = z in RIBS
        for k in range(4):
            stair(m, x1 + 1 + k, G + 10 + k, z, "quartz" if rib else "stone_brick", "west", "top")
            stair(m, x2 - 1 - k, G + 10 + k, z, "quartz" if rib else "stone_brick", "east", "top")
            m.box(x1 + 1 + k, G + 11 + k, z, x1 + 1 + k, G + 14, z, STONE)
            m.box(x2 - 1 - k, G + 11 + k, z, x2 - 1 - k, G + 14, z, STONE)
        m.block(15, G + 14, z, "chiseled_quartz_block" if rib else "stone_bricks")
        if rib:
            for x in (x1 + 1, x2 - 1):
                m.block(x, G + 1, z, "polished_andesite")
                m.box(x, G + 2, z, x, G + 8, z, "quartz_pillar", axis="y")
                m.block(x, G + 9, z, "chiseled_quartz_block")
    # the apse's half dome
    for k in range(4):
        for x, z in ring(cx, cz, r - 1.0 - k):
            if z <= cz and (x, G + 10 + k, z) not in m.blocks:
                dx, dz = x - cx, z - cz
                face = ("east" if dx > 0 else "west") if abs(dx) >= abs(dz) else ("south" if dz > 0 else "north")
                stair(m, x, G + 10 + k, z, "stone_brick", face, "top")
    for x, z in disc(cx, cz, r - 1.0):
        if z <= cz:
            m.block(x, G + 14, z, "stone_bricks")
    # pews either side of the aisle, all turned to the altar
    for z in (19, 22, 24, 27, 29, 32):
        for x in (11, 12, 13, 17, 18, 19):
            stair(m, x, G + 1, z, "spruce", "south")
    # a pulpit by the chancel step
    m.box(11, G + 1, 17, 12, G + 1, 18, "spruce_planks")
    m.block(11, G + 2, 17, "lectern", facing="east", has_book="false", powered="false")
    stair(m, 13, G + 1, 18, "spruce", "west")
    # the choir loft over the door with the organ pipes against the south wall
    m.box(x1 + 1, G + 6, 34, x2 - 1, G + 6, 36, "spruce_planks")
    for x in range(x1 + 1, x2):
        fence(m, x, G + 7, 34, "spruce_fence")
    heights = {11: 2, 12: 3, 13: 4, 14: 5, 15: 6, 16: 5, 17: 4, 18: 3, 19: 2}
    for x, h in heights.items():
        m.box(x, G + 7, 36, x, G + 6 + h, 36, "lightning_rod", facing="up", powered="false", waterlogged="false")
    m.block(15, G + 7, 35, "note_block", instrument="bell", note="12", powered="false")
    m.box(15, G + 7, 37, 15, G + 8, 37, "air")
    # light: chandeliers from the vault, candles on the sills, a lamp in the porch
    for z in (23, 30):
        chandelier(m, 15, G + 14, z, drop=3, arm=2)
    for z in (20, 25, 30, 35):
        light(m, 15, G + 9, z, 11)
    light(m, 15, G + 8, 13, 12)
    # the porch under the tower: a font of holy water either side of the way in
    m.box(14, G + 1, 37, 16, G + 4, 37, "air")
    for x in (13, 17):
        m.block(x, G + 1, 39, "water_cauldron", level="3")
    m.block(15, G + 5, 40, "chain", axis="y", waterlogged="false")
    lantern(m, 15, G + 4, 40, hanging=True)
