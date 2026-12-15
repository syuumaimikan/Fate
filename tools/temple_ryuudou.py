"""Ryuudou Temple on Mount Enzou, outside Fuyuki: an original design in the manner of a Japanese mountain temple.

A long stone stair climbs the wooded mountainside to a two-storey gate on the rim of the temple's terrace, where the
gatekeeper waits. Inside the earthen walls lie a gravel court with an incense burner, stone lanterns and pines; the main
hall on its stone podium under a great hip-and-gable roof, with the gilded image in its sanctum; a three-storey pagoda;
a bell tower; the family's house; a storehouse; a purification font; a graveyard; and a pond garden behind the hall.
A cleft in the back of the mountain is roped off: the way down toward the cavern beneath is sealed."""

import json
import math

from castle_einzbern import PANE, candle, disc, door, fence, lantern, light, slab, stair
from gen_locations import Location, compound, list_of, string, tag

OX, OZ = 20, 20                       # the terrace's north-west corner in the template
W, D, G = 131, 129, 3
T = G + 24                            # the terrace's surface block
TW, TD = 90, 68                       # the terrace runs x 0..TW, z 0..TD in its own coordinates
ROOF = "deepslate_tile"
WOOD, BEAM, PLASTER = "stripped_dark_oak_log", "dark_oak_log", "calcite"
VERM = "stripped_mangrove_log"        # the pagoda's vermilion posts
CX = 45                               # the temple's axis
STONES = ["stone", "cobblestone", "andesite", "mossy_cobblestone", "stone", "tuff"]


class Terrace:
    """Draws in the terrace's own coordinates (x and z measured from its north-west corner)."""

    def __init__(self, m):
        self.m = m
        self.random = m.random

    def block(self, x, y, z, name, **p):
        self.m.block(x + OX, y, z + OZ, name, **p)

    def box(self, x1, y1, z1, x2, y2, z2, name, **p):
        self.m.box(min(x1, x2) + OX, min(y1, y2), min(z1, z2) + OZ, max(x1, x2) + OX, max(y1, y2), max(z1, z2) + OZ,
                   name, **p)

    def get(self, x, y, z):
        b = self.m.blocks.get((x + OX, y, z + OZ))
        return b[0].split(":")[1] if b else None

    def clear(self, x, y, z):
        self.m.blocks.pop((x + OX, y, z + OZ), None)

    def tile(self, x, y, z, nbt):
        self.m.tiles[x + OX, y, z + OZ] = nbt


# ------------------------------------------------------------------------------------------------------ helpers
def post(s, x, z, y1, y2, mat=WOOD):
    s.box(x, y1, z, x, y2, z, mat, axis="y")


def beam(s, x1, z1, x2, z2, y, mat=BEAM):
    s.box(x1, y, z1, x2, y, z2, mat, axis="x" if z1 == z2 else "z")


def wall_post(s, x, y, z, mat="stone_brick_wall"):
    s.block(x, y, z, mat, up="true", north="none", south="none", east="none", west="none", waterlogged="false")


def chest(s, x, y, z, facing):
    s.block(x, y, z, "chest", facing=facing, type="single", waterlogged="false")
    s.tile(x, y, z, {"id": "minecraft:chest", "LootTable": "grailwar:chests/ryuudou_temple"})


def wall_sign(s, x, y, z, facing, lines):
    s.block(x, y, z, "dark_oak_wall_sign", facing=facing, waterlogged="false")
    messages = tuple(lines) + ("",) * (4 - len(lines))
    face = compound(
        tag(9, "messages", list_of(8, [string(json.dumps({"text": t}, ensure_ascii=False)) for t in messages])),
        tag(8, "color", string("white")), tag(1, "has_glowing_text", b"\x01"))
    s.tile(x, y, z, compound(tag(8, "id", string("minecraft:sign")), tag(10, "front_text", face),
                             tag(10, "back_text", face)))


def roof(s, x1, z1, x2, z2, y0, along="x", curve=4, hip=None, fill="dark_oak_planks", ornament=None, flick=True):
    """A tiled roof over the rectangle, its ridge running {along}. The eaves rise in half steps for {curve} rows before
    the slope steepens to stairs. {hip} rows of the ends are hipped before they stand up as gables filled with {fill}
    (a hip-and-gable roof); None hips them all the way, 0 gives plain gables. Returns the ridge's height."""
    if along == "x":
        at, u1, u2, v1, v2 = (lambda u, v: (u, v)), x1, x2, z1, z2
        fv, fu = ("south", "north"), ("east", "west")
    else:
        at, u1, u2, v1, v2 = (lambda u, v: (v, u)), z1, z2, x1, x2
        fv, fu = ("east", "west"), ("south", "north")

    def rise(i):
        return (i // 2, "bottom" if i % 2 == 0 else "top") if i < curve else (i - curve // 2, None)

    def put(u, v, i, face):
        dy, half = rise(i)
        x, z = at(u, v)
        if half:
            slab(s, x, y0 + dy, z, ROOF, half)
        else:
            stair(s, x, y0 + dy, z, ROOF, face)

    top = (v2 - v1) // 2
    H = top + 1 if hip is None else hip
    ridge_y = y0
    for i in range(top + 1):
        va, vb = v1 + i, v2 - i
        ua, ub = (u1 + i, u2 - i) if i < H else (u1 + max(H - 1, 0), u2 - max(H - 1, 0))
        dy, _ = rise(i)
        y = y0 + dy
        if ua > ub:
            break
        if va == vb:                                         # a single ridge row
            for u in range(ua, ub + 1):
                x, z = at(u, va)
                s.block(x, y, z, f"{ROOF}s")
            ridge_y = y
            break
        for u in range(ua, ub + 1):
            put(u, va, i, fv[0])
            put(u, vb, i, fv[1])
        if i < H:
            for v in range(va + 1, vb):
                put(ua, v, i, fu[0])
                put(ub, v, i, fu[1])
        else:                                                # the gables stand on the hips
            for ga in (ua + 1, ub - 1):
                for v in range(va + 1, vb):
                    for yy in range(y0 + rise(max(i - 1, 0))[0], y + 1):
                        x, z = at(ga, v)
                        s.block(x, yy, z, fill)
        ridge_y = y
        if va + 1 == vb:
            break
    # the ridge: a cap along it and ornaments standing at its ends
    ua, ub = (u1 + top, u2 - top) if H > top else (u1 + max(H - 1, 0), u2 - max(H - 1, 0))
    va, vb = v1 + top, v2 - top
    if ua <= ub:
        for u in range(ua, ub + 1):
            for v in range(va, vb + 1):
                x, z = at(u, v)
                slab(s, x, ridge_y + 1, z, ROOF)
        if ub > ua:
            for u in (ua, ub):
                x, z = at(u, (va + vb) // 2)
                s.block(x, ridge_y + 1, z, "polished_blackstone_bricks")
                wall_post(s, x, ridge_y + 2, z, "polished_blackstone_wall")
        else:
            x, z = at(ua, va)
            s.block(x, ridge_y + 1, z, "polished_blackstone_bricks")
    if ornament and H <= top:
        for ga in (ua + 1, ub - 1):
            x, z = at(ga, (va + vb) // 2)
            s.block(x, ridge_y - 1, z, ornament)
    # the corners of hipped eaves turn up
    if flick and H >= 1:
        for u, v, face in ((u1, v1, fv[0]), (u2, v1, fv[0]), (u1, v2, fv[1]), (u2, v2, fv[1])):
            x, z = at(u, v)
            stair(s, x, y0, z, ROOF, face)
    return ridge_y


def frieze(s, x1, z1, x2, z2, y1, y2, mat="dark_oak_planks"):
    """Fills the ring of a building's walls between its wall plate and its roof."""
    for y in range(y1, y2 + 1):
        for x in range(x1, x2 + 1):
            s.block(x, y, z1, mat)
            s.block(x, y, z2, mat)
        for z in range(z1, z2 + 1):
            s.block(x1, y, z, mat)
            s.block(x2, y, z, mat)


def brackets(s, x1, z1, x2, z2, y):
    """Bracket arms under the eaves: a ring of upturned stairs one block out from the walls."""
    for x in range(x1, x2 + 1):
        stair(s, x, y, z1 - 1, "dark_oak", "south", "top")
        stair(s, x, y, z2 + 1, "dark_oak", "north", "top")
    for z in range(z1, z2 + 1):
        stair(s, x1 - 1, y, z, "dark_oak", "east", "top")
        stair(s, x2 + 1, y, z, "dark_oak", "west", "top")


def toro(s, x, y, z, tall=True):
    """A stone lantern standing on the block below y: a base, a post, the lit fire box and an umbrella roof."""
    s.block(x, y, z, "polished_andesite")
    k = 1
    for _ in range(2 if tall else 1):
        wall_post(s, x, y + k, z, "andesite_wall")
        k += 1
    slab(s, x, y + k, z, "polished_andesite", "top")
    lantern(s, x, y + k + 1, z)
    r = y + k + 2
    s.block(x, r, z, "polished_andesite")
    for dx, dz, face in ((1, 0, "west"), (-1, 0, "east"), (0, 1, "north"), (0, -1, "south")):
        stair(s, x + dx, r, z + dz, "polished_andesite", face)
    wall_post(s, x, r + 1, z, "andesite_wall")


# ------------------------------------------------------------------------------------------------------ terrain
def noise(x, z):
    return (1.3 * math.sin(x * 0.19 + z * 0.11) + 0.9 * math.sin(z * 0.23 - x * 0.07 + 1.3)
            + 0.6 * math.sin((x + z) * 0.37 + 0.5) + 0.4 * math.sin(x * 0.53 - z * 0.47))


def stair_rows():
    """The great stair, top to bottom: (z, kind, y) in terrace coordinates, a step every block and two landings."""
    rows, z, y = [], TD + 1, T
    for n in range(T - G + 1):
        rows.append((z, "step", y))
        z += 1
        if n in (7, 15):
            for _ in range(3):
                rows.append((z, "landing", y - 1))
                z += 1
        y -= 1
    return rows


STAIRS = {z: (kind, y) for z, kind, y in stair_rows()}
FOOT = max(STAIRS) + 1


def ground(x, z):
    """The mountain's surface height over template column x, z."""
    lx, lz = x - OX, z - OZ
    dx = max(0, -lx, lx - TW)
    dz = max(0, -lz, lz - TD)
    if dx == 0 and dz == 0:
        return T
    d = math.hypot(dx, dz)
    h = min(T - 4, T - 5 - (d - 1) * 1.1 + noise(x, z))
    # the stair is cut into the slope: the ground rises to meet it on either side
    if lz > TD and abs(lx - CX) <= 12 and lz in STAIRS:
        h = max(h, STAIRS[lz][1] - 1 - max(0, abs(lx - CX) - 5) * 0.9)
    return max(G, round(h))


def terrain(m):
    """The mountain. Nothing is written below the surface of the land it stands on: the world's own ground stays."""
    rng = m.random
    for x in range(W):
        for z in range(D):
            h = ground(x, z)
            lx, lz = x - OX, z - OZ
            on = 0 <= lx <= TW and 0 <= lz <= TD
            edge = on and (lx in (0, TW) or lz in (0, TD))
            for y in range(G + 1, h):
                m.block(x, y, z, "dirt" if y >= h - 3 else ("stone" if (x + y * 3 + z) % 7 else "andesite"))
            if on:
                m.block(x, T, z, "grass_block")
                if edge:
                    # the retaining wall of rough stone round the terrace, capped with dressed stone
                    out = min(ground(x + dx, z + dz) for dx, dz in ((-1, 0), (1, 0), (0, -1), (0, 1))
                              if not (0 <= x + dx - OX <= TW and 0 <= z + dz - OZ <= TD))
                    for y in range(out, T):
                        m.block(x, y, z, rng.choice(STONES))
                    m.block(x, T, z, "stone_bricks")
                continue
            steep = h - min(ground(x + 1, z) if x + 1 < W else h, ground(x, z + 1) if z + 1 < D else h,
                            ground(x - 1, z) if x else h, ground(x, z - 1) if z else h)
            n = noise(x * 1.7, z * 1.3)
            if h > G and (steep >= 2 and n > 0.6):
                top = rng.choice(["stone", "andesite", "mossy_cobblestone", "tuff"])
            elif n > 1.4:
                top = "podzol"
            elif n < -1.6:
                top = "coarse_dirt"
            elif n < -1.1 and h > G:
                top = "moss_block"
            else:
                top = "grass_block"
            m.block(x, h, z, top)


def forest(m):
    """Tall cedars with some broadleaf trees on the slopes, undergrowth between them."""
    rng = m.random
    trunks = []
    cells = [(x, z) for x in range(2, W - 2) for z in range(2, D - 2)]
    rng.shuffle(cells)
    for x, z in cells:
        lx, lz = x - OX, z - OZ
        if -2 <= lx <= TW + 2 and -2 <= lz <= TD + 2:
            continue
        if lz > TD and abs(lx - CX) <= 7:                       # the stair and its lanterns
            continue
        if lz >= FOOT - 1 and abs(lx - CX) <= 12:              # the forecourt at its foot
            continue
        if abs(x - CLEFT[0]) <= 4 and z <= CLEFT[1] + 14:     # the cleft in the back of the mountain
            continue
        if any((x - tx) ** 2 + (z - tz) ** 2 < 15 for tx, tz in trunks):
            continue
        if rng.random() > 0.5:
            continue
        trunks.append((x, z))
        y0 = ground(x, z) + 1
        if m.blocks.get((x, y0 - 1, z), ("",))[0] in ("minecraft:stone", "minecraft:andesite", "minecraft:tuff",
                                                         "minecraft:mossy_cobblestone"):
            continue
        if rng.random() < 0.68:
            cedar(m, x, y0, z, rng.randint(11, 17))
        else:
            broadleaf(m, x, y0, z, rng.randint(5, 7), rng.choice(["dark_oak", "oak", "oak"]), rng)
    for x, z in cells[: len(cells) // 4]:
        lx, lz = x - OX, z - OZ
        if -1 <= lx <= TW + 1 and -1 <= lz <= TD + 1 or (lz > TD and abs(lx - CX) <= 6):
            continue
        y = ground(x, z) + 1
        if (x, y, z) in m.blocks or m.blocks.get((x, y - 1, z), ("",))[0] not in ("minecraft:grass_block",
                                                                                   "minecraft:podzol",
                                                                                   "minecraft:moss_block"):
            continue
        r = rng.random()
        if r < 0.35:
            m.block(x, y, z, "fern")
        elif r < 0.5:
            m.block(x, y, z, "short_grass")
        elif r < 0.56:
            m.block(x, y, z, "large_fern", half="lower")
            m.block(x, y + 1, z, "large_fern", half="upper")
        elif r < 0.6:
            m.block(x, y, z, "sweet_berry_bush", age="1")


def leaves(m, x, y, z, kind):
    if 0 <= x < W and 0 <= z < D and (x, y, z) not in m.blocks:
        m.block(x, y, z, f"{kind}_leaves", persistent="true", distance="1", waterlogged="false")


def cedar(m, x, y0, z, h):
    top = y0 + h
    for y in range(y0, top):
        m.block(x, y, z, "spruce_log", axis="y")
    for y in range(y0 + 4, top + 1):
        t = (top - y) / max(1, h - 4)
        r = 0.5 + t * (1.0 + h * 0.12)
        if (top - y) % 3 == 2:
            r *= 0.7
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                if dx * dx + dz * dz <= r * r and (dx or dz or y >= top):
                    leaves(m, x + dx, y, z + dz, "spruce")
    leaves(m, x, top + 1, z, "spruce")


def broadleaf(m, x, y0, z, h, kind, rng):
    for y in range(y0, y0 + h):
        m.block(x, y, z, f"{kind}_log", axis="y")
    cy = y0 + h
    for dx in range(-3, 4):
        for dy in range(-2, 3):
            for dz in range(-3, 4):
                d = dx * dx / 9.5 + dy * dy / 4.5 + dz * dz / 9.5
                if d <= 1 and rng.random() > 0.3 * d:
                    leaves(m, x + dx, cy + dy, z + dz, kind)


def pine(s, x, z, h, rng):
    """A garden pine: a leaning trunk and flat pads of needles held out on its branches."""
    y = T + 1
    lean = rng.choice([(1, 0), (-1, 0), (0, 1), (0, -1)])
    px, pz = x, z
    for k in range(h):
        if k in (h // 2, h - 2):
            px, pz = px + lean[0], pz + lean[1]
        s.block(px, y + k, pz, "spruce_log", axis="y")
    for (ox, oz, oy, r) in ((0, 0, h, 2.4), (lean[0] * 2 - lean[1] * 2, lean[1] * 2 + lean[0] * 2, h - 3, 1.8),
                            (-lean[1] * 2, lean[0] * 2, h - 5, 1.6)):
        for dx, dz in disc(0, 0, r):
            for dy in (0, 1) if r > 2 else (0,):
                cx, cy, cz = px + ox + dx, y + oy + dy - (1 if dy and dx * dx + dz * dz > (r - 1) ** 2 else 0), pz + oz + dz
                if s.get(cx, cy, cz) is None:
                    s.block(cx, cy, cz, "dark_oak_leaves", persistent="true", distance="1", waterlogged="false")
        if (ox, oz) != (0, 0):
            for k in range(1, 3):
                s.block(px + ox * k // 2, y + oy - 1, pz + oz * k // 2, "spruce_log",
                        axis="x" if ox and not oz else "z" if oz and not ox else "y")


# ----------------------------------------------------------------------------------------------------- precinct
def court(s):
    rng = s.random
    for x in range(1, TW):
        for z in range(1, TD):
            s.block(x, T, z, "gravel" if 3 <= x <= TW - 3 and 3 <= z <= 62 else "grass_block")
    for x in range(1, TW):                     # moss along the inner foot of the walls
        for z in (3, 62):
            s.block(x, T, z, "moss_block")
    for z in range(1, TD):
        for x in (3, TW - 3):
            s.block(x, T, z, "moss_block")
    # the approach: dressed paving from the gate to the hall's steps, round the incense burner
    for z in range(39, 59):
        for x in range(CX - 2, CX + 3):
            s.block(x, T, z, "stone_bricks" if x in (CX - 2, CX + 2) else
                    ("polished_andesite" if (x + z) % 2 else "smooth_stone"))
    # side ways of stepping stones to each building
    def stones(cells):
        for i, (x, z) in enumerate(cells):
            if i % 2 == 0:
                s.block(x, T, z, "smooth_stone")
            elif s.get(x, T, z) == "gravel":
                s.block(x, T, z, "moss_block" if rng.random() < 0.3 else "gravel")
    stones([(x, 40) for x in range(CX - 3, 26, -1)] + [(26, z) for z in range(39, 22, -1)] +
           [(x, 23) for x in range(25, 23, -1)])                                     # to the house
    stones([(x, 40) for x in range(CX + 3, 72)] + [(71, z) for z in range(39, 20, -1)])  # to the pagoda
    stones([(x, 47) for x in range(CX - 3, 18, -1)])                                   # to the bell tower
    stones([(x, 49) for x in range(CX + 3, 74)])                                       # to the storehouse
    for x, z in ((CX - 5, 42), (CX + 5, 42), (CX - 5, 54), (CX + 5, 54)):
        toro(s, x, T + 1, z)
    incense_burner(s, CX, 47)
    font(s, 57, 55)
    for x, z, h in ((33, 52, 6), (57, 44, 5), (28, 60, 5), (63, 60, 6), (24, 40, 5), (64, 45, 4)):
        pine(s, x, z, h, rng)
    for x, z in ((30, 42), (61, 40), (23, 54), (66, 56), (38, 50), (52, 52)):        # clipped azaleas
        for dx, dz in disc(0, 0, 1.2):
            if s.get(x + dx, T + 1, z + dz) is None:
                s.block(x + dx, T + 1, z + dz, "flowering_azalea_leaves" if (dx + dz) % 2 else "azalea_leaves",
                        persistent="true", distance="1", waterlogged="false")


def walls(s):
    """The earthen wall round the precinct: a stone footing, white plaster between posts and a tiled cap."""
    ring = [(x, 2) for x in range(2, TW - 1)] + [(x, 63) for x in range(2, TW - 1)] + \
           [(2, z) for z in range(3, 63)] + [(TW - 2, z) for z in range(3, 63)]
    for x, z in ring:
        if z == 63 and 37 <= x <= 53:
            continue
        s.block(x, T + 1, z, "stone_bricks")
        post_here = (x + z) % 6 == 0 or (x, z) in ((2, 2), (TW - 2, 2), (2, 63), (TW - 2, 63))
        for y in range(T + 2, T + 5):
            s.block(x, y, z, WOOD if post_here else PLASTER, **({"axis": "y"} if post_here else {}))
        s.block(x, T + 5, z, BEAM, axis="x" if z in (2, 63) else "z")
        s.block(x, T + 6, z, f"{ROOF}s")
        slab(s, x, T + 7, z, ROOF)
        if z in (2, 63):
            stair(s, x, T + 6, z - 1, ROOF, "south")
            stair(s, x, T + 6, z + 1, ROOF, "north")
        else:
            stair(s, x - 1, T + 6, z, ROOF, "east")
            stair(s, x + 1, T + 6, z, ROOF, "west")
    for x, z in ((2, 2), (TW - 2, 2), (2, 63), (TW - 2, 63), (36, 63), (54, 63)):
        s.block(x, T + 6, z, f"{ROOF}s")


def incense_burner(s, x, z):
    """The bronze incense burner before the hall, smoke curling out under its little roof."""
    s.box(x - 1, T + 1, z - 1, x + 1, T + 1, z + 1, "polished_andesite")
    for dx, dz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        s.block(x + dx, T + 2, z + dz, "oxidized_cut_copper")
        s.block(x + dx, T + 3, z + dz, "oxidized_copper_grate")
    for dx, dz in ((0, -1), (0, 1), (-1, 0), (1, 0)):
        slab(s, x + dx, T + 2, z + dz, "oxidized_cut_copper")
    s.block(x, T + 2, z, "campfire", facing="north", lit="true", signal_fire="false", waterlogged="false")
    for dx, dz, face in ((-1, -1, "south"), (0, -1, "south"), (1, -1, "south"), (-1, 1, "north"), (0, 1, "north"),
                         (1, 1, "north"), (-1, 0, "east"), (1, 0, "west")):
        stair(s, x + dx, T + 4, z + dz, "oxidized_cut_copper", face)
    s.block(x, T + 4, z, "oxidized_cut_copper")
    s.block(x, T + 5, z, "lightning_rod", facing="up", powered="false", waterlogged="false")


def font(s, x, z):
    """The purification font: a stone basin of water under a little gabled roof on four posts."""
    s.box(x - 2, T, z - 2, x + 2, T, z + 2, "smooth_stone")
    for dx in (-2, 2):
        for dz in (-2, 2):
            post(s, x + dx, z + dz, T + 1, T + 4)
    s.box(x - 1, T + 1, z, x + 1, T + 1, z, "polished_andesite")
    s.box(x - 1, T + 2, z - 1, x + 1, T + 2, z + 1, "polished_andesite")
    s.block(x, T + 2, z, "water")
    s.block(x + 1, T + 2, z, "water")
    s.block(x - 1, T + 3, z, "bamboo_block", axis="x")
    s.block(x, T + 3, z - 1, "bamboo_fence", **PANE)
    for dx in (-2, -1, 0, 1, 2):
        s.block(x + dx, T + 5, z, BEAM, axis="x")
    roof(s, x - 3, z - 3, x + 3, z + 3, T + 5, along="x", curve=2, hip=0, flick=False)


# ------------------------------------------------------------------------------------------------------- the gate
def gate(s):
    """The two-storey gate on the rim of the terrace: guardians behind lattice either side of the way through, a
    balcony round the upper storey and a great hip-and-gable roof."""
    xs, zs = (38, 42, 48, 52), (60, 63, 66)
    s.box(37, T + 1, 59, 53, T + 1, 67, "polished_andesite")
    for x in range(37, 54):
        s.block(x, T + 1, 59, "stone_bricks")
        s.block(x, T + 1, 67, "stone_bricks")
    for x in range(CX - 3, CX + 4):
        stair(s, x, T + 1, 68, "stone_brick", "north")
        stair(s, x, T + 1, 58, "stone_brick", "south")
    for x in xs:
        for z in zs:
            s.block(x, T + 1, z, "chiseled_stone_bricks")
            post(s, x, z, T + 2, T + 8)
    for z in zs:
        beam(s, 37, z, 53, z, T + 9)
    for x in xs:
        beam(s, x, 59, x, 67, T + 9)
    # the guardians' bays: a plaster screen across the middle, lattice to the front and to the way through
    for xa, xb, inner in ((39, 41, 42), (49, 51, 48)):
        s.box(xa, T + 2, 63, xb, T + 8, 63, PLASTER)
        for x in range(xa, xb + 1):
            for y in range(T + 2, T + 8):
                fence(s, x, y, 66)
            s.block(x, T + 8, 66, "dark_oak_planks")
        for z in (64, 65):
            for y in range(T + 2, T + 8):
                fence(s, inner, y, z)
            s.block(inner, T + 8, z, "dark_oak_planks")
        guardian(s, (xa + xb) // 2, 64, "red_terracotta" if xa < CX else "brown_terracotta")
        light(s, (xa + xb) // 2, T + 3, 65, 12)
    light(s, CX, T + 8, 61, 13)
    light(s, CX, T + 8, 65, 13)
    # a ladder up the east bay's back wall to the upper storey
    s.box(51, T + 2, 61, 51, T + 8, 62, PLASTER)
    s.block(51, T + 9, 62, "dark_oak_planks")
    for y in range(T + 2, T + 10):
        s.block(50, y, 62, "ladder", facing="west", waterlogged="false")
    # the lower roof round the gate, the balcony on top of it
    for x in range(34, 57):
        for z in range(56, 71):
            outer = x in (34, 56) or z in (56, 70)
            inner = x in (35, 55) or z in (57, 69)
            between = x in (36, 54) or z in (58, 68)
            if outer:
                slab(s, x, T + 9, z, ROOF)
            elif inner:
                slab(s, x, T + 9, z, ROOF, "top")
            elif between:
                stair(s, x, T + 10, z, ROOF, "north" if z == 68 else "south" if z == 58 else "west" if x == 54
                      else "east")
    brackets(s, 38, 60, 52, 66, T + 9)
    s.box(37, T + 10, 59, 53, T + 10, 67, "spruce_planks")
    s.block(50, T + 10, 62, "ladder", facing="west", waterlogged="false")
    for x in range(37, 54):
        for z in (59, 67):
            fence(s, x, T + 11, z)
    for z in range(59, 68):
        for x in (37, 53):
            fence(s, x, T + 11, z)
    # the upper storey: posts, plaster and lattice windows, a shrine inside
    ux, uz = (39, 42, 45, 48, 51), (61, 63, 65)
    for x in range(39, 52):
        for z in range(61, 66):
            if x in (39, 51) or z in (61, 65):
                for y in range(T + 11, T + 15):
                    if x in ux and z in (61, 65) or z in uz and x in (39, 51):
                        s.block(x, y, z, WOOD, axis="y")
                    elif y in (T + 12, T + 13):
                        fence(s, x, y, z)
                    else:
                        s.block(x, y, z, PLASTER)
    for x in range(CX - 1, CX + 2):                    # a door out to the balcony at the front
        for y in (T + 11, T + 12, T + 13):
            s.clear(x, y, 65)
    frieze(s, 39, 61, 51, 65, T + 15, T + 18)
    brackets(s, 39, 61, 51, 65, T + 15)
    s.box(40, T + 15, 62, 50, T + 15, 64, "spruce_planks")
    s.block(CX, T + 11, 62, "polished_blackstone")
    s.block(CX, T + 12, 62, "gold_block")
    s.block(CX, T + 13, 62, "gold_block")
    for x in (CX - 2, CX + 2):
        s.block(x, T + 11, 62, "dark_oak_planks")
        candle(s, x, T + 12, 62, 2, "white")
    light(s, CX, T + 14, 63, 11)
    wall_sign(s, CX, T + 16, 66, "south", ["柳洞寺", "", "Ryuudou-ji", ""])
    roof(s, 35, 57, 55, 69, T + 16, along="x", curve=2, hip=4, ornament="gold_block")
    for x, z in ((35, 57), (55, 57), (35, 69), (55, 69)):
        s.block(x, T + 8, z, "chain", axis="y", waterlogged="false")
        lantern(s, x, T + 7, z, hanging=True)


def guardian(s, x, z, skin):
    """A temple guardian glowering out through the lattice."""
    s.box(x - 1, T + 2, z, x + 1, T + 2, z, "polished_blackstone")
    for dx in (-1, 1):
        s.box(x + dx, T + 3, z, x + dx, T + 4, z, skin)
    s.box(x - 1, T + 5, z, x + 1, T + 6, z, skin)
    s.block(x, T + 5, z, "black_terracotta")                  # the loincloth's knot
    s.block(x, T + 7, z, skin)
    stair(s, x, T + 8, z, "polished_blackstone", "north")     # the topknot
    s.block(x - 1, T + 6, z + 1, skin)                        # a fist raised toward the passer-by


# ------------------------------------------------------------------------------------------------------ the stair
def great_stair(s):
    for z, (kind, y) in STAIRS.items():
        for x in range(CX - 3, CX + 4):
            s.box(x, G + 1, z, x, y - 1, z, "stone")
            if kind == "step":
                stair(s, x, y, z, "stone_brick", "north")
            else:
                s.block(x, y, z, "polished_andesite" if x in (CX - 3, CX + 3) else "stone_bricks")
        for x in (CX - 4, CX + 4):
            s.box(x, G + 1, z, x, y, z, "stone_bricks")
            wall_post(s, x, y + 1, z)
    # lanterns beside the landings and at the top
    for z, (kind, y) in STAIRS.items():
        if kind == "landing" and STAIRS.get(z - 1, ("",))[0] == "step" or z == TD + 2:
            for x in (CX - 6, CX + 6):
                toro(s, x, ground(x + OX, z + 1 + OZ) + 1, z + 1, tall=False)
    # the forecourt at the foot: gravel, a pair of lanterns and the stone that bears the temple's name
    for x in range(CX - 10, CX + 11):
        for z in range(FOOT, D - OZ):
            s.block(x, G, z, "gravel" if abs(x - CX) > 2 else "stone_bricks" if abs(x - CX) == 2 else "smooth_stone")
    for x in (CX - 6, CX + 6):
        toro(s, x, G + 1, FOOT + 2)
    s.box(CX - 4, G + 1, FOOT + 4, CX - 4, G + 1, FOOT + 4, "polished_andesite")
    s.box(CX - 4, G + 2, FOOT + 4, CX - 4, G + 6, FOOT + 4, "smooth_stone")
    wall_sign(s, CX - 4, G + 4, FOOT + 5, "south", ["円蔵山", "柳洞寺", "Ryuudou-ji", "Mt. Enzou"])


# ------------------------------------------------------------------------------------------------------ main hall
HX1, HZ1, HX2, HZ2 = 32, 16, 58, 32           # the hall's walls
F = T + 3                                     # its floor
PX, PZ = (32, 37, 42, 48, 53, 58), (16, 20, 24, 28, 32)


def window_cell(x, z):
    """Whether a cell of the hall's sides or back falls in the middle of a bay, where the lattice windows go."""
    u, posts = (x, PX) if z in (HZ1, HZ2) else (z, PZ)
    return all(abs(u - p) > 1 for p in posts)


def hall(s):
    # the stone podium, the veranda round it and the stairs up to it front and back
    s.box(HX1 - 3, T + 1, HZ1 - 3, HX2 + 3, T + 2, HZ2 + 3, "stone_bricks")
    for x in range(HX1 - 3, HX2 + 4):
        for z in range(HZ1 - 3, HZ2 + 4):
            edge = x in (HX1 - 3, HX2 + 3) or z in (HZ1 - 3, HZ2 + 3)
            s.block(x, T + 2, z, "polished_andesite" if edge else "stone_bricks")
            s.block(x, F, z, "dark_oak_planks" if not (HX1 < x < HX2 and HZ1 < z < HZ2) else "spruce_planks")
    for x in range(HX1 - 3, HX2 + 4):
        for z in (HZ1 - 3, HZ2 + 3):
            if not (CX - 3 <= x <= CX + 3 and z == HZ2 + 3) and not (CX - 1 <= x <= CX + 1 and z == HZ1 - 3):
                fence(s, x, F + 1, z)
    for z in range(HZ1 - 3, HZ2 + 4):
        for x in (HX1 - 3, HX2 + 3):
            fence(s, x, F + 1, z)
    for x in range(CX - 3, CX + 4):
        for k in range(3):
            stair(s, x, F - k, HZ2 + 4 + k, "stone_brick", "north")
    for x in (CX - 4, CX + 4):
        for k in range(3):
            s.box(x, T + 1, HZ2 + 4 + k, x, F - k, HZ2 + 4 + k, "stone_bricks")
        wall_post(s, x, F + 1, HZ2 + 4)
    for x in range(CX - 1, CX + 2):
        for k in range(3):
            stair(s, x, F - k, HZ1 - 4 - k, "stone_brick", "south")
    # walls: posts on a five-bay front, wainscot, lattice windows, a tie beam and plaster above
    for x in range(HX1, HX2 + 1):
        for z in range(HZ1, HZ2 + 1):
            if x not in (HX1, HX2) and z not in (HZ1, HZ2):
                continue
            is_post = (x in PX and z in (HZ1, HZ2)) or (z in PZ and x in (HX1, HX2))
            for y in range(F + 1, F + 9):
                if is_post:
                    s.block(x, y, z, WOOD, axis="y")
                elif y == F + 6:
                    s.block(x, y, z, BEAM, axis="x" if z in (HZ1, HZ2) else "z")
                elif z == HZ2:                                       # the front: lattice doors in every bay
                    if y <= F + 5:
                        if CX - 2 <= x <= CX + 2:
                            pass
                        else:
                            fence(s, x, y, z)
                    else:
                        s.block(x, y, z, PLASTER)
                elif y == F + 1:
                    s.block(x, y, z, "dark_oak_planks")
                elif y in (F + 3, F + 4) and window_cell(x, z):
                    fence(s, x, y, z)
                else:
                    s.block(x, y, z, PLASTER)
    for x in range(CX - 2, CX + 3):                     # a curtain across the open middle bay
        s.block(x, F + 5, HZ2, "purple_wool" if x != CX else "white_wool")
    door(s, CX, F + 1, HZ1, "south")
    # wall plate, ceiling, bracket arms and the frieze up to the roof
    frieze(s, HX1, HZ1, HX2, HZ2, F + 9, F + 12)
    frieze(s, HX1 - 1, HZ1 - 1, HX2 + 1, HZ2 + 1, F + 10, F + 11)
    for x in range(HX1, HX2 + 1):
        s.block(x, F + 9, HZ1, BEAM, axis="x")
        s.block(x, F + 9, HZ2, BEAM, axis="x")
    brackets(s, HX1, HZ1, HX2, HZ2, F + 9)
    brackets(s, HX1 - 1, HZ1 - 1, HX2 + 1, HZ2 + 1, F + 10)
    for x in range(HX1 + 1, HX2):
        for z in range(HZ1 + 1, HZ2):
            grid = (x - HX1) % 3 == 0 or (z - HZ1) % 3 == 0
            inner = 38 <= x <= 52 and z <= 23
            s.block(x, F + 10, z, "dark_oak_planks" if grid else ("birch_planks" if inner else "spruce_planks"))
    roof(s, HX1 - 5, HZ1 - 5, HX2 + 5, HZ2 + 5, F + 10, along="x", curve=4, hip=5, ornament="gold_block")
    # under the eaves: lanterns, and the offertory box at the top of the steps
    for x in (CX - 6, CX + 6):
        s.block(x, F + 10, HZ2 + 2, "chain", axis="y", waterlogged="false")
        lantern(s, x, F + 9, HZ2 + 2, hanging=True)
    s.block(CX, F + 1, HZ2 + 2, "composter", level="0")
    sanctum(s)
    nave(s)


def sanctum(s):
    """The inner sanctum at the back, one step up: the seated image on its lotus, its halo, two attendants, and the
    altar table before them."""
    s.box(38, F + 1, HZ1 + 1, 52, F + 1, 23, "dark_oak_planks")
    for x in range(38, 53):
        if CX - 2 <= x <= CX + 2:
            stair(s, x, F + 1, 24, "dark_oak", "north")
        else:
            s.block(x, F + 1, 24, "dark_oak_planks")
            if x not in PX:
                fence(s, x, F + 2, 24)
    for x in (37, 42, 48, 53):
        post(s, x, 24, F + 1, F + 9)
    for x in (37, 53):
        post(s, x, 20, F + 1, F + 9)
    # the image
    s.box(CX - 3, F + 2, 17, CX + 3, F + 2, 21, "polished_blackstone")
    s.box(CX - 2, F + 3, 18, CX + 2, F + 3, 20, "gold_block")
    s.box(CX - 2, F + 4, 19, CX + 2, F + 4, 20, "gold_block")
    s.box(CX - 1, F + 5, 19, CX + 1, F + 6, 19, "gold_block")
    s.block(CX, F + 5, 20, "gold_block")
    s.block(CX, F + 7, 19, "gold_block")
    s.block(CX, F + 8, 19, "gold_block")
    for k in range(20):
        a = 2 * math.pi * k / 20
        x, y = round(CX + 2.6 * math.cos(a)), round(F + 6.6 + 2.8 * math.sin(a))
        if y >= F + 3:
            s.block(x, y, 17, "honeycomb_block")
    s.block(CX, F + 9, 17, "honeycomb_block")
    s.block(CX - 2, F + 5, 20, "gold_block")                  # the hands resting in the lap
    s.block(CX + 2, F + 5, 20, "gold_block")
    for x in (CX - 6, CX + 6):
        s.block(x, F + 2, 19, "polished_blackstone")
        s.box(x, F + 3, 19, x, F + 5, 19, "gold_block")
        s.block(x, F + 6, 19, "raw_gold_block")
    # the altar table: candles, flowers and the incense bowl
    for x in range(CX - 2, CX + 3):
        slab(s, x, F + 2, 22, "dark_oak", "top")
    candle(s, CX - 2, F + 3, 22, 3, "white")
    candle(s, CX + 2, F + 3, 22, 3, "white")
    s.block(CX - 1, F + 3, 22, "potted_lily_of_the_valley")
    s.block(CX + 1, F + 3, 22, "potted_lily_of_the_valley")
    s.block(CX, F + 3, 22, "flower_pot")
    s.block(CX, F + 2, 23, "grailwar:leyline_anchor")
    # the canopy hung over the image
    for x, z in ((CX - 4, 18), (CX + 4, 18), (CX - 4, 22), (CX + 4, 22)):
        s.block(x, F + 9, z, "chain", axis="y", waterlogged="false")
        lantern(s, x, F + 8, z, hanging=True)
    for x in (39, 51):
        for z in (18, 22):
            candle(s, x, F + 2, z, 4, "white")


def nave(s):
    """The worshippers' hall in front of the sanctum: matting, cushions, the priest's desk and the great drum."""
    for x in range(HX1 + 1, HX2):
        for z in range(25, HZ2):
            s.block(x, F, z, "spruce_planks" if (x - HX1) % 6 == 0 or (z - 25) % 3 == 2 else "bamboo_mosaic")
    s.block(CX, F + 1, 26, "lectern", facing="north", has_book="false", powered="false")
    s.block(CX, F + 1, 27, "purple_carpet")
    s.block(CX - 1, F + 1, 26, "cauldron")
    s.block(CX + 1, F + 1, 26, "note_block", instrument="basedrum", note="0", powered="false")
    for x in range(38, 53, 2):
        for z in (29, 31):
            if abs(x - CX) > 1:
                s.block(x, F + 1, z, "purple_carpet")
    for x, face in ((34, "east"), (56, "west")):
        fence(s, x, F + 1, 26, "spruce_fence")
        s.block(x, F + 2, 26, "barrel", facing=face, open="false")
    for x in (35, 55):
        for z in (27, 30):
            s.block(x, F + 9, z, "chain", axis="y", waterlogged="false")
            lantern(s, x, F + 8, z, hanging=True)
    for x, z in ((40, 28), (50, 28), (CX, 30)):
        light(s, x, F + 8, z, 10)
    for x, z in ((33, 17), (57, 17)):
        s.block(x, F + 1, z, "barrel", facing="up", open="false")
        candle(s, x, F + 2, z, 2, "white")


# ------------------------------------------------------------------------------------------------------- pagoda
def pagoda(s, cx=71, cz=15):
    """A three-storey pagoda of vermilion posts and white plaster, each storey under its own wide roof, the
    spire of rings on the top."""
    s.box(cx - 4, T + 1, cz - 4, cx + 4, T + 1, cz + 4, "stone_bricks")
    for x in range(cx - 4, cx + 5):
        for z in range(cz - 4, cz + 5):
            if max(abs(x - cx), abs(z - cz)) == 4:
                s.block(x, T + 1, z, "polished_andesite")
    stair(s, cx, T + 1, cz + 5, "stone_brick", "north")
    inward = lambda x, z: "south" if z == cz - 2 else "north" if z == cz + 2 else "east" if x == cx - 2 else "west"
    for k in range(3):
        yb = T + 2 + 7 * k
        for x in range(cx - 2, cx + 3):
            for z in range(cz - 2, cz + 3):
                if abs(x - cx) < 2 and abs(z - cz) < 2:
                    if k:
                        s.block(x, yb - 1, z, "spruce_planks")
                    continue
                corner = abs(x - cx) == 2 and abs(z - cz) == 2
                for y in range(yb, yb + 4):
                    if corner:
                        s.block(x, y, z, VERM, axis="y")
                    elif y == yb + 3:
                        s.block(x, y, z, VERM, axis="x" if abs(z - cz) == 2 else "z")
                    elif x == cx or z == cz:
                        s.block(x, y, z, "spruce_trapdoor", facing=inward(x, z), half="bottom", open="true",
                                powered="false", waterlogged="false")
                    else:
                        s.block(x, y, z, PLASTER)
        frieze(s, cx - 2, cz - 2, cx + 2, cz + 2, yb + 4, yb + 5, "dark_oak_planks")
        brackets(s, cx - 2, cz - 2, cx + 2, cz + 2, yb + 4)
        corners = ((cx - 5, cz - 5, "south"), (cx + 5, cz - 5, "south"), (cx - 5, cz + 5, "north"),
                   (cx + 5, cz + 5, "north"))
        if k < 2:
            for i in range(3):
                r = 5 - i
                for x in range(cx - r, cx + r + 1):
                    for z in range(cz - r, cz + r + 1):
                        if max(abs(x - cx), abs(z - cz)) == r:
                            slab(s, x, yb + 4 + i // 2, z, ROOF, "bottom" if i % 2 == 0 else "top")
            for x, z, face in corners:
                stair(s, x, yb + 4, z, ROOF, face)
            for x in range(cx - 3, cx + 4):
                for z in range(cz - 3, cz + 4):
                    if max(abs(x - cx), abs(z - cz)) == 3:
                        fence(s, x, yb + 6, z, "mangrove_fence")
            s.box(cx - 2, yb + 6, cz - 2, cx + 2, yb + 6, cz + 2, "spruce_planks")
        else:
            top = roof(s, cx - 5, cz - 5, cx + 5, cz + 5, yb + 4, along="x", curve=4, hip=None)
            s.block(cx, top + 1, cz, "polished_blackstone_bricks")
            for y in range(top + 2, top + 9):
                wall_post(s, cx, y, cz, "polished_blackstone_wall")
            s.block(cx, top + 9, cz, "lightning_rod", facing="up", powered="false", waterlogged="false")
        for x, z, _ in corners:
            s.block(x, yb + 3, z, "chain", axis="y", waterlogged="false")
            lantern(s, x, yb + 2, z, hanging=True)
    # a small gilded image within the ground storey
    s.block(cx, T + 2, cz, "polished_blackstone")
    s.block(cx, T + 3, cz, "gold_block")
    candle(s, cx - 1, T + 2, cz + 1, 2, "white")
    candle(s, cx + 1, T + 2, cz + 1, 2, "white")
    light(s, cx, T + 5, cz, 10)


# --------------------------------------------------------------------------------------------------- bell tower
def bell_tower(s, cx=13, cz=47):
    s.box(cx - 4, T + 1, cz - 4, cx + 4, T + 1, cz + 4, "stone_bricks")
    for x in range(cx - 4, cx + 5):
        for z in range(cz - 4, cz + 5):
            if max(abs(x - cx), abs(z - cz)) == 4:
                s.block(x, T + 1, z, "polished_andesite")
    for z in range(cz - 1, cz + 2):
        stair(s, cx + 5, T + 1, z, "stone_brick", "west")
    for dx in (-2, 2):
        for dz in (-2, 2):
            post(s, cx + dx, cz + dz, T + 2, T + 8)
    for x in range(cx - 2, cx + 3):
        for z in (cz - 2, cz + 2):
            if abs(x - cx) < 2:
                fence(s, x, T + 2, z)
    for z in range(cz - 1, cz + 2):
        fence(s, cx - 2, T + 2, z)
    beam(s, cx - 2, cz - 2, cx + 2, cz - 2, T + 9)
    beam(s, cx - 2, cz + 2, cx + 2, cz + 2, T + 9)
    beam(s, cx - 2, cz - 2, cx - 2, cz + 2, T + 9)
    beam(s, cx + 2, cz - 2, cx + 2, cz + 2, T + 9)
    beam(s, cx - 2, cz, cx + 2, cz, T + 9)
    s.block(cx, T + 8, cz, "bell", attachment="ceiling", facing="east", powered="false")
    for x in (cx + 1,):
        s.block(x, T + 8, cz, "chain", axis="y", waterlogged="false")
        s.block(x, T + 7, cz, "chain", axis="y", waterlogged="false")
    s.block(cx + 1, T + 6, cz, "stripped_spruce_log", axis="x")
    s.block(cx + 2, T + 6, cz, "stripped_spruce_log", axis="x")
    frieze(s, cx - 2, cz - 2, cx + 2, cz + 2, T + 10, T + 11)
    brackets(s, cx - 2, cz - 2, cx + 2, cz + 2, T + 10)
    roof(s, cx - 5, cz - 5, cx + 5, cz + 5, T + 10, along="x", curve=2, hip=3)


# ---------------------------------------------------------------------------------------------- the family house
KX1, KZ1, KX2, KZ2 = 5, 5, 23, 27
K = T + 2                                      # its floor


def house(s):
    """The family's house on the west side of the court: a raised floor of matted rooms off a corridor, paper screens
    onto the veranda, and an earthen kitchen at the entrance."""
    s.box(KX1 - 1, T + 1, KZ1 - 1, KX2 + 1, T + 1, KZ2 + 1, "stone_bricks")
    s.box(KX1, K, KZ1, KX2, K, KZ2, "spruce_planks")
    for z in range(KZ1, 20):                                       # the veranda along the garden side
        s.block(KX2 + 1, K, z, "dark_oak_planks")
        if z % 3 == 1:
            slab(s, KX2 + 2, T + 1, z, "smooth_stone")
    # outer walls: posts every three blocks, wainscot, paper windows, plaster; the garden side all paper screens
    for x in range(KX1, KX2 + 1):
        for z in range(KZ1, KZ2 + 1):
            if x not in (KX1, KX2) and z not in (KZ1, KZ2):
                continue
            corner = x in (KX1, KX2) and z in (KZ1, KZ2)
            is_post = corner or (z in (KZ1, KZ2) and (x - KX1) % 3 == 0) or (x in (KX1, KX2) and (z - KZ1) % 3 == 0)
            for y in range(K + 1, K + 6):
                if is_post:
                    s.block(x, y, z, WOOD, axis="y")
                elif x == KX2 and z < 20 and y <= K + 4:
                    s.block(x, y, z, "white_stained_glass_pane", **PANE)
                elif y == K + 1:
                    s.block(x, y, z, "dark_oak_planks")
                elif y in (K + 2, K + 3):
                    s.block(x, y, z, "white_stained_glass_pane", **PANE)
                else:
                    s.block(x, y, z, PLASTER)

    def partition(cells, gaps=()):
        """Sliding paper screens with a lattice transom over them."""
        for x, z in cells:
            for y in range(K + 1, K + 6):
                if (x, z) in gaps and y <= K + 3:
                    continue
                if y == K + 4:
                    s.block(x, y, z, "spruce_fence", **PANE)
                else:
                    s.block(x, y, z, "white_wool" if y <= K + 3 else "spruce_planks")
    partition([(13, z) for z in range(KZ1 + 1, KZ2)], {(13, 9), (13, 10), (13, 21), (13, 22)})
    partition([(x, 13) for x in range(KX1 + 1, 13)])
    partition([(15, z) for z in range(KZ1 + 1, 20)], {(15, 9), (15, 10), (15, 16), (15, 17)})
    partition([(x, 13) for x in range(16, KX2)])
    partition([(x, 20) for x in range(15, KX2)])
    # matting in the rooms, boards in the corridor
    for x in range(KX1 + 1, KX2):
        for z in range(KZ1 + 1, KZ2):
            if x == 14:
                s.block(x, K, z, "dark_oak_planks")
            elif x != 13 and x != 15 and z not in (13, 20) and not (x >= 15 and z > 20):
                s.block(x, K, z, "spruce_planks" if (z - KZ1) % 4 == 0 else "bamboo_mosaic")
    s.box(KX1 + 1, K + 6, KZ1 + 1, KX2 - 1, K + 6, KZ2 - 1, "spruce_planks")
    frieze(s, KX1, KZ1, KX2, KZ2, K + 6, K + 7)
    roof(s, KX1 - 2, KZ1 - 2, KX2 + 3, KZ2 + 2, K + 7, along="z", curve=8, hip=2)
    # the earthen kitchen inside the entrance, a step down from the corridor
    for x in range(15, KX2):
        for z in range(21, KZ2):
            s.block(x, K, z, "air")
            s.block(x, T + 1, z, "packed_mud")
    for z in range(21, KZ2):
        slab(s, 15, K, z, "spruce")
    for z, hinge in ((23, "left"), (24, "right")):
        s.block(KX2, T + 2, z, "spruce_door", facing="west", half="lower", hinge=hinge, open="false", powered="false")
        s.block(KX2, T + 3, z, "spruce_door", facing="west", half="upper", hinge=hinge, open="false", powered="false")
        slab(s, KX2 + 1, T + 1, z, "smooth_stone")
    wall_sign(s, KX2 + 1, T + 4, 25, "east", ["柳洞", "", "Ryuudou", ""])
    for x, name in ((16, "furnace"), (17, "furnace"), (18, "smoker")):
        s.block(x, T + 2, KZ2 - 1, name, facing="north", lit="false")
    s.block(19, T + 2, KZ2 - 1, "water_cauldron", level="3")
    s.block(20, T + 2, KZ2 - 1, "barrel", facing="up", open="false")
    s.block(21, T + 2, KZ2 - 1, "decorated_pot", facing="north", cracked="false", waterlogged="false")
    s.block(22, T + 2, 21, "barrel", facing="up", open="false")
    s.block(22, T + 3, 21, "barrel", facing="up", open="false")
    for x in (16, 17, 18):
        slab(s, x, T + 4, 21, "spruce", "top")
    s.block(16, T + 5, 21, "flower_pot")
    s.block(18, K + 5, 24, "chain", axis="y", waterlogged="false")
    lantern(s, 18, K + 4, 24, hanging=True)

    def table(x, z):
        slab(s, x, K + 1, z, "dark_oak")
    # the family room: a low table with cushions, the family altar against the wall
    for x in range(8, 11):
        for z in (19, 20):
            table(x, z)
    for x, z in ((7, 19), (7, 20), (11, 19), (11, 20), (9, 18), (9, 21)):
        s.block(x, K + 1, z, "purple_carpet")
    s.box(KX1 + 1, K + 1, 23, KX1 + 1, K + 1, 25, "dark_oak_planks")
    s.block(KX1 + 1, K + 2, 23, "dark_oak_planks")
    s.block(KX1 + 1, K + 2, 25, "dark_oak_planks")
    s.block(KX1 + 1, K + 2, 24, "gold_block")
    s.box(KX1 + 1, K + 3, 23, KX1 + 1, K + 3, 25, "dark_oak_slab", type="bottom", waterlogged="false")
    candle(s, KX1 + 2, K + 1, 23, 1, "white")
    candle(s, KX1 + 2, K + 1, 25, 1, "white")
    # a chest of drawers by the screens, a paper floor lamp in the corner
    for z in (15, 16):
        s.block(12, K + 1, z, "dark_oak_planks")
        s.block(12, K + 2, z, "spruce_trapdoor", facing="west", half="bottom", open="true", powered="false",
                waterlogged="false")
    s.box(12, K + 3, 15, 12, K + 3, 16, "dark_oak_slab", type="bottom", waterlogged="false")
    fence(s, KX1 + 1, K + 1, 15, "spruce_fence")
    s.block(KX1 + 1, K + 2, 15, "lantern", hanging="false", waterlogged="false")
    # the guest room on the garden: an alcove with a flower, two bedrolls laid out, a table
    s.box(19, K + 1, KZ1 + 1, 21, K + 1, KZ1 + 1, "dark_oak_slab", type="bottom", waterlogged="false")
    s.block(20, K + 2, KZ1 + 1, "potted_azure_bluet")
    for x in (17, 19):
        s.block(x, K + 1, 9, "white_bed", facing="north", part="head", occupied="false")
        s.block(x, K + 1, 10, "white_bed", facing="north", part="foot", occupied="false")
    table(21, 11)
    s.block(21, K + 2, 11, "flower_pot")
    # the son's room: a desk with a lamp, a bookcase, a bedroll
    table(16, 14)
    table(17, 14)
    stair(s, 16, K + 1, 15, "spruce", "south")
    lantern(s, 17, K + 2, 14)
    s.box(KX2 - 1, K + 1, 14, KX2 - 1, K + 2, 14, "bookshelf")
    s.block(20, K + 1, 18, "white_bed", facing="west", part="head", occupied="false")
    s.block(21, K + 1, 18, "white_bed", facing="west", part="foot", occupied="false")
    # the lodgers' room at the back: bedrolls, a table of tea, and the chest
    for x in (7, 9):
        s.block(x, K + 1, 7, "white_bed", facing="north", part="head", occupied="false")
        s.block(x, K + 1, 8, "white_bed", facing="north", part="foot", occupied="false")
    table(11, 10)
    s.block(11, K + 2, 10, "flower_pot")
    chest(s, KX1 + 1, K + 1, 11, "east")
    s.block(KX1 + 1, K + 1, 12, "barrel", facing="up", open="false")
    for x, z in ((9, 10), (19, 8), (19, 16), (9, 22)):
        s.block(x, K + 5, z, "chain", axis="y", waterlogged="false")
        lantern(s, x, K + 4, z, hanging=True)


# ------------------------------------------------------------------------------------------------- the storehouse
def storehouse(s, x1=76, z1=46, x2=82, z2=52):
    """The storehouse: thick walls of white plaster over a base of tiles set in a lattice of plaster, iron-barred
    windows, a heavy door under its own hood and a plain gabled roof."""
    s.box(x1 - 1, T + 1, z1 - 1, x2 + 1, T + 1, z2 + 1, "stone_bricks")
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            if x not in (x1, x2) and z not in (z1, z2):
                continue
            for y in range(T + 2, T + 12):
                if y <= T + 4:
                    s.block(x, y, z, "calcite" if (x + y + z) % 2 else "deepslate_tiles")
                elif y == T + 5:
                    s.block(x, y, z, "polished_deepslate")
                else:
                    s.block(x, y, z, PLASTER)
    s.box(x1 + 1, T + 2, z1 + 1, x2 - 1, T + 2, z2 - 1, "spruce_planks")
    mid = (z1 + z2) // 2
    for x, z in (((x1 + x2) // 2, z1), ((x1 + x2) // 2, z2), (x2, mid)):
        s.block(x, T + 7, z, "iron_bars", **PANE)
    for z, hinge in ((mid - 1, "right"), (mid, "left")):
        s.block(x1, T + 3, z, "spruce_door", facing="east", half="lower", hinge=hinge, open="false", powered="false")
        s.block(x1, T + 4, z, "spruce_door", facing="east", half="upper", hinge=hinge, open="false", powered="false")
        slab(s, x1 - 1, T + 2, z, "stone_brick")
        stair(s, x1 - 2, T + 1, z, "stone_brick", "east")
    for z in range(mid - 2, mid + 2):
        stair(s, x1 - 1, T + 6, z, ROOF, "east")
    roof(s, x1 - 3, z1 - 1, x2 + 3, z2 + 1, T + 10, along="z", curve=2, hip=0, fill=PLASTER)
    s.block((x1 + x2) // 2, T + 13, z1, "chiseled_polished_blackstone")
    s.block((x1 + x2) // 2, T + 13, z2, "chiseled_polished_blackstone")
    s.box(x1 + 1, T + 9, z1 + 1, x2 - 1, T + 9, z2 - 1, "spruce_planks")
    chest(s, x2 - 1, T + 3, z1 + 1, "west")
    for z in range(z1 + 2, z2):
        s.block(x2 - 1, T + 3, z, "barrel", facing="west", open="false")
    s.block(x2 - 1, T + 4, mid, "barrel", facing="up", open="false")
    for x in range(x1 + 1, x2 - 1):
        s.block(x, T + 3, z2 - 1, "bookshelf")
    s.block(x1 + 2, T + 3, z1 + 1, "barrel", facing="up", open="false")
    s.block(x1 + 3, T + 8, mid, "chain", axis="y", waterlogged="false")
    lantern(s, x1 + 3, T + 7, mid, hanging=True)


# ---------------------------------------------------------------------------------------------- the graveyard
def graveyard(s, x1=75, z1=23, x2=86, z2=39):
    rng = s.random
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            s.block(x, T, z, "gravel")
    for z in range(z1 + 1, z2, 4):
        for x in range(x1 + 1, x2, 3):
            stone = rng.choice(["polished_andesite", "polished_andesite", "polished_deepslate", "polished_blackstone",
                                "polished_granite"])
            s.block(x, T, z, "stone_bricks")
            s.block(x + 1, T, z, "stone_bricks")
            s.block(x, T + 1, z, "polished_andesite")
            s.block(x, T + 2, z, stone)
            s.block(x, T + 3, z, stone)
            s.block(x, T + 1, z + 1, rng.choice(["potted_white_tulip", "potted_lily_of_the_valley", "potted_poppy",
                                                 "flower_pot"]))
            if rng.random() < 0.7:
                for y in range(T + 1, T + 4):
                    fence(s, x + 1, y, z - 1, "birch_fence") if s.get(x + 1, y, z - 1) is None else None
    for x in range(x1, x2 + 1):
        wall_post(s, x, T + 1, z1 - 1, "stone_brick_wall")
        wall_post(s, x, T + 1, z2 + 1, "stone_brick_wall")
    for z in range(z1, z2 + 1):
        if not 30 <= z <= 32:
            wall_post(s, x1 - 1, T + 1, z, "stone_brick_wall")


# ----------------------------------------------------------------------------------------------- the pond garden
def pond(s):
    """The pond garden behind the hall: still water under lily pads, a mossy bank set with rocks, lanterns and
    clipped azaleas."""
    rng = s.random
    cx, cz = 46, 6
    for x in range(28, 64):
        for z in range(3, 11):
            d = ((x - cx) / 14.0) ** 2 + ((z - cz) / 2.8) ** 2 + 0.06 * math.sin(x * 0.9)
            if d <= 1:
                s.block(x, T - 1, z, "mud")
                s.block(x, T, z, "water")
                if rng.random() < 0.08:
                    s.block(x, T + 1, z, "lily_pad")
            elif d <= 1.45:
                s.block(x, T, z, "moss_block")
                if rng.random() < 0.25 and not (CX - 2 <= x <= CX + 2 and z >= 8):
                    s.block(x, T + 1, z, rng.choice(["mossy_cobblestone", "andesite", "stone", "moss_carpet"]))
    for x, z in ((30, 9), (62, 4), (33, 3)):
        toro(s, x, T + 1, z, tall=False)
    for x, z in ((36, 10), (57, 10), (60, 9)):
        for dx, dz in disc(0, 0, 1.3):
            if s.get(x + dx, T + 1, z + dz) is None:
                s.block(x + dx, T + 1, z + dz, "azalea_leaves", persistent="true", distance="1", waterlogged="false")
    s.box(CX - 1, T, 9, CX + 1, T, 9, "smooth_stone")


CLEFT = (92, 9)


def cleft(m):
    """A cleft in the back of the mountain, roped off with a sacred rope and its paper streamers; a passage slopes
    down into the rock to an iron grate, beyond which the dark goes on."""
    x0, z0 = CLEFT
    y = ground(x0, z0) + 1
    for k in range(13):
        z, yy = z0 + k, y - k // 2
        for dx in (-1, 0, 1):
            m.block(x0 + dx, yy - 1, z, "stone" if k % 3 else "cobbled_deepslate")
            for h in range(4):
                m.block(x0 + dx, yy + h, z, "air")
            for h in (4, 5):
                m.block(x0 + dx, yy + h, z, "stone" if k > 1 else "mossy_cobblestone")
        for dx in (-2, 2):
            for h in range(-1, 6):
                m.block(x0 + dx, yy + h, z, "crying_obsidian" if k > 7 and (k + h) % 5 == 0 else
                        "deepslate" if (k + h) % 3 else "tuff")
        if k > 4 and k % 3 == 0:
            m.block(x0 - 1, yy - 1, z, "sculk")
    for dx in (-1, 0, 1):
        m.block(x0 + dx, y + 3, z0, "hay_block", axis="x")
        if dx:
            m.block(x0 + dx, y + 3, z0 - 1, "white_wall_banner", facing="north")
    for dx in (-2, 2):
        m.block(x0 + dx, y + 3, z0, "stripped_spruce_log", axis="x")
    end, yy = z0 + 12, y - 6
    for dx in (-1, 0, 1):
        for h in range(4):
            m.block(x0 + dx, yy + h, end, "iron_bars", **PANE)
    m.block(x0, yy, end - 1, "soul_lantern", hanging="false", waterlogged="false")


# ------------------------------------------------------------------------------------------------------- building
def build():
    m = Location("ryuudou_temple", W, D, G, 410)
    terrain(m)
    cleft(m)
    s = Terrace(m)
    court(s)
    walls(s)
    great_stair(s)
    gate(s)
    hall(s)
    pagoda(s)
    bell_tower(s)
    house(s)
    storehouse(s)
    graveyard(s)
    pond(s)
    forest(m)
    m.sign(OX + CX + 4, G + 1, OZ + FOOT + 4, "柳洞寺", "Ryuudou Temple")
    return m
