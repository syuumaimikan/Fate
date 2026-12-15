"""The Einzbern castle in the forest outside Fuyuki: an original design in the manner of a north-German schloss.

Three ranges of white stone round a court of honour: the main block with its great hall, the west wing of the household
and the east wing of guests, a projecting entrance pavilion with a portico and a balcony, a round tower with a conical
spire at each outer corner and a square donjon behind the hall, where the family keeps its ritual chamber. The grand
staircase climbs from the hall to a landing, divides, and turns up to a gallery on three sides; the landing's door opens
onto a balcony inside the donjon, over the summoning circle."""

import math

from gen_locations import Location

W, D, G = 97, 108, 4
F = G + 1           # the castle floor stands one step above the ground
UP = F + 8          # first-floor slab
CEIL = F + 16       # ceiling under the roofs
CX = 48
WALL, PLINTH, ROOF = "polished_diorite", "stone_bricks", "deepslate_tile"
OUT = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
OPP = {"north": "south", "south": "north", "east": "west", "west": "east"}
PANE = dict(north="false", south="false", east="false", west="false", waterlogged="false")


# --------------------------------------------------------------------------------------------------- small pieces
def stair(m, x, y, z, mat, facing, half="bottom"):
    m.block(x, y, z, f"{mat}_stairs", facing=facing, half=half, shape="straight", waterlogged="false")


def slab(m, x, y, z, mat, kind="bottom"):
    m.block(x, y, z, f"{mat}_slab", type=kind, waterlogged="false")


def fence(m, x, y, z, mat="dark_oak_fence"):
    m.block(x, y, z, mat, **PANE)


def balustrade(m, x, y, z, mat="diorite_wall"):
    m.block(x, y, z, mat, up="true", north="none", south="none", east="none", west="none", waterlogged="false")


def lantern(m, x, y, z, hanging=False, soul=False):
    m.block(x, y, z, "soul_lantern" if soul else "lantern", hanging=str(hanging).lower(), waterlogged="false")


def candle(m, x, y, z, n=3, color=None):
    m.block(x, y, z, f"{color}_candle" if color else "candle", candles=str(n), lit="true", waterlogged="false")


def light(m, x, y, z, level=13):
    m.block(x, y, z, "light", level=str(level), waterlogged="false")


def door(m, x, y, z, facing, hinge="left", mat="dark_oak"):
    for half, dy in (("lower", 0), ("upper", 1)):
        m.block(x, y + dy, z, f"{mat}_door", facing=facing, half=half, hinge=hinge, open="false", powered="false")


def bed(m, x, y, z, facing, color):
    """A bed with its head at x, y, z, the foot behind it."""
    dx, dz = OUT[facing]
    m.block(x, y, z, f"{color}_bed", facing=facing, part="head", occupied="false")
    m.block(x - dx, y, z - dz, f"{color}_bed", facing=facing, part="foot", occupied="false")


def chest(m, x, y, z, facing="south"):
    m.block(x, y, z, "chest", facing=facing, type="single", waterlogged="false")
    m.tiles[x, y, z] = {"id": "minecraft:chest", "LootTable": "grailwar:chests/einzbern_castle"}


def chandelier(m, x, ceiling, z, drop, arm=2, soul=False):
    """Hangs from the ceiling block at y=ceiling: a chain {drop} long, then a cross of fences {arm} long with lit
    candles on its ends and lanterns hanging beneath them."""
    for y in range(ceiling - drop, ceiling):
        m.block(x, y, z, "chain", axis="y", waterlogged="false")
    y = ceiling - drop - 1
    fence(m, x, y, z)
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for k in range(1, arm + 1):
            fence(m, x + dx * k, y, z + dz * k)
        candle(m, x + dx * arm, y + 1, z + dz * arm, 3)
        lantern(m, x + dx * arm, y - 1, z + dz * arm, hanging=True, soul=soul)
    lantern(m, x, y - 1, z, hanging=True, soul=soul)


def ring(cx, cz, r):
    cells = set()
    for i in range(max(24, int(r * 12))):
        a = 2 * math.pi * i / max(24, int(r * 12))
        cells.add((round(cx + r * math.cos(a)), round(cz + r * math.sin(a))))
    return cells


def disc(cx, cz, r):
    return {(x, z) for x in range(math.floor(cx - r), math.ceil(cx + r) + 1)
            for z in range(math.floor(cz - r), math.ceil(cz + r) + 1) if (x - cx) ** 2 + (z - cz) ** 2 <= r * r}


# ------------------------------------------------------------------------------------------------------ facades
def cell(run, fixed, u, y, out, k=0):
    """The block {k} out of a wall that runs along {run} ('x' or 'z') at {fixed}, at {u} along it."""
    ox, oz = OUT[out]
    return (u + ox * k, y, fixed + oz * k) if run == "x" else (fixed + ox * k, y, u + oz * k)


def window(m, run, fixed, a, yb, h, out, glass="glass_pane", sill=True, width=3):
    """An arched window {width} wide whose first column is at {a}, glazed from {yb}, {h} tall with its arch, a
    keystone over the middle and a sill standing out under it."""
    lo, hi = ("west", "east") if run == "x" else ("north", "south")
    for u in range(a, a + width):
        for y in range(yb, yb + h - 1):
            m.block(*cell(run, fixed, u, y, out), glass, **(PANE if "pane" in glass else {}))
    top = yb + h - 1
    stair(m, *cell(run, fixed, a, top, out), "quartz", lo, "top")
    stair(m, *cell(run, fixed, a + width - 1, top, out), "quartz", hi, "top")
    for u in range(a + 1, a + width - 1):
        m.block(*cell(run, fixed, u, top, out), glass, **(PANE if "pane" in glass else {}))
    m.block(*cell(run, fixed, a + width // 2, top + 1, out), "chiseled_quartz_block")
    if sill:
        for u in range(a - 1, a + width + 1):
            slab(m, *cell(run, fixed, u, yb - 1, out, 1), "stone_brick", "top")


def pilaster(m, run, fixed, u, out, y1, y2):
    m.block(*cell(run, fixed, u, y1, out, 1), "polished_andesite")
    for y in range(y1 + 1, y2):
        m.block(*cell(run, fixed, u, y, out, 1), "quartz_pillar", axis="y")
    m.block(*cell(run, fixed, u, y2, out, 1), "chiseled_quartz_block")


def dress(m, run, fixed, lo, hi, out, windows, pilasters, storeys=((F + 2, 5), (UP + 2, 5)), band=UP, cornice=CEIL,
          plinth=True):
    """Windows on each storey, giant-order pilasters between them, a band course between the storeys, a cornice
    under the eaves and a battered plinth along the foot of the wall."""
    for a in windows:
        for i, (yb, h) in enumerate(storeys):
            window(m, run, fixed, a, yb, h, out, sill=(i == 0))
    for u in pilasters:
        pilaster(m, run, fixed, u, out, F + 1, cornice - 1)
    for u in range(lo, hi + 1):
        if u in pilasters:
            continue
        if band:
            stair(m, *cell(run, fixed, u, band, out, 1), "stone_brick", OPP[out], "top")
        if plinth:
            stair(m, *cell(run, fixed, u, F, out, 1), "stone_brick", OPP[out], "bottom")
    for u in range(lo, hi + 1):
        stair(m, *cell(run, fixed, u, cornice, out, 1), "stone_brick", OPP[out], "top")


def quoins(m, x, z, y1, y2):
    for y in range(y1, y2 + 1):
        m.block(x, y, z, "quartz_bricks" if (y - y1) % 2 == 0 else "smooth_quartz")


# -------------------------------------------------------------------------------------------------------- roofs
def gable(m, x1, z1, x2, z2, y, along, keep=lambda x, y, z: True, fill_ends=(True, True)):
    """A pitched roof over x1..x2, z1..z2 starting at {y} with its ridge {along} 'x' or 'z'; cells for which keep() is
    false are left alone. Returns the ridge height."""
    if along == "x":
        span, lo, hi, a1, a2 = z2 - z1, z1, z2, x1, x2
    else:
        span, lo, hi, a1, a2 = x2 - x1, x1, x2, z1, z2
    half = span // 2 + 1
    rise, fall = ("south", "north") if along == "x" else ("east", "west")

    def put(a, b, yy, name, **p):
        x, z = (a, b) if along == "x" else (b, a)
        if keep(x, yy, z):
            m.block(x, yy, z, name, **p)

    for k in range(half + 1):
        p, q = lo - 1 + k, hi + 1 - k
        if p > q:
            break
        yy = y + k
        for a in range(a1 - 1, a2 + 2):
            if p == q:
                put(a, p, yy, f"{ROOF}s")
            else:
                put(a, p, yy, f"{ROOF}_stairs", facing=rise, half="bottom", shape="straight", waterlogged="false")
                put(a, q, yy, f"{ROOF}_stairs", facing=fall, half="bottom", shape="straight", waterlogged="false")
        if p == q:
            return yy
        if k > 0:
            for end, a in zip(fill_ends, (a1, a2)):
                if end:
                    for b in range(p + 1, q):
                        put(a, b, yy, WALL)
    return y + half


def main_roof_top(z):
    """The height of the main block's roof surface over row z (its ridge runs along x over z=33)."""
    return CEIL + 1 + min(z - 21, 45 - z)


# ------------------------------------------------------------------------------------------------------- trees
def conifer(m, x, z, h, kind="spruce"):
    y0 = G + 1
    top = y0 + h
    for y in range(y0, top):
        m.block(x, y, z, f"{kind}_log", axis="y")
    for y in range(y0 + 3, top + 1):
        t = (top - y) / max(1, h - 3)
        r = 0.6 + t * (1.2 + h * 0.18)
        if (top - y) % 3 == 1:
            r *= 0.72
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                if dx * dx + dz * dz <= r * r and (dx or dz or y >= top):
                    px, pz = x + dx, z + dz
                    if 0 <= px < W and 0 <= pz < D and (px, y, pz) not in m.blocks:
                        m.block(px, y, pz, f"{kind}_leaves", persistent="true", distance="1", waterlogged="false")
    m.block(x, top + 1, z, f"{kind}_leaves", persistent="true", distance="1", waterlogged="false")


def broadleaf(m, x, z, h, kind, rng):
    y0 = G + 1
    for y in range(y0, y0 + h):
        m.block(x, y, z, f"{kind}_log", axis="y")
    cy = y0 + h
    for dx in range(-3, 4):
        for dy in range(-2, 3):
            for dz in range(-3, 4):
                d = dx * dx / 9.5 + dy * dy / 4.5 + dz * dz / 9.5
                if d <= 1 and rng.random() > 0.08 * d * 4:
                    px, py, pz = x + dx, cy + dy, z + dz
                    if 0 <= px < W and 0 <= pz < D and (px, py, pz) not in m.blocks:
                        m.block(px, py, pz, f"{kind}_leaves", persistent="true", distance="1", waterlogged="false")


# ------------------------------------------------------------------------------------------------------ towers
def roof_height(x, z):
    """How high the roofs reach over column x, z (-1 where there is no roof)."""
    hs = [-1]
    if 19 <= x <= 77 and 21 <= z <= 45:
        hs.append(main_roof_top(z))
    for x1, _, x2, z2 in WINGS:
        if x1 - 1 <= x <= x2 + 1 and 35 <= z <= z2 + 1:
            hs.append(CEIL + 1 + min(x - (x1 - 1), (x2 + 1) - x))
    if 39 <= x <= 57 and 26 <= z <= 50:
        hs.append(CEIL + 6 + min(x - 39, 57 - x))
    return max(hs)


def tower(m, cx, cz, r, height, rng):
    """A round tower: band courses, slit windows, a ring of corbels and a crenellated parapet under a conical spire.
    Where it stands into a building it leaves the building's rooms and roof alone."""
    def inside(x, y, z):
        return in_buildings(x, z) and y <= roof_height(x, z)

    top = F + height
    shell = ring(cx, cz, r)
    for y in range(G, top):
        for x, z in shell:
            if not inside(x, y, z):
                m.block(x, y, z, PLINTH if y <= F + 1 else "stone_bricks" if (y - F) % 8 == 0 else WALL)
    for y in (F, UP, CEIL, CEIL + 8):
        if y >= top:
            continue
        for x, z in disc(cx, cz, r - 0.6):
            if (x, z) not in shell and not inside(x, y, z) and not on_buildings(x, z):
                m.block(x, y, z, "dark_oak_planks")
    for i, a in enumerate((45, 135, 225, 315)):
        x = round(cx + r * math.cos(math.radians(a)))
        z = round(cz + r * math.sin(math.radians(a)))
        if on_buildings(x, z):
            continue
        for yb in (F + 3, UP + 3, CEIL + 2):
            if yb + 3 < top - 2:
                m.box(x, yb, z, x, yb + 2, z, "glass_pane", **PANE)
    # corbels, parapet with crenels, then the spire
    for x, z in ring(cx, cz, r + 1):
        dx, dz = cx - x, cz - z
        face = ("east" if dx > 0 else "west") if abs(dx) >= abs(dz) else ("south" if dz > 0 else "north")
        stair(m, x, top - 1, z, "stone_brick", face, "top")
    for x, z in disc(cx, cz, r + 1):
        m.block(x, top, z, "stone_bricks")
    for i, (x, z) in enumerate(sorted(ring(cx, cz, r + 1), key=lambda c: math.atan2(c[1] - cz, c[0] - cx))):
        if i % 2 == 0:
            m.block(x, top + 1, z, "stone_bricks")
    level, rr = 0, r + 0.5
    base = top + 1
    while rr > 0.3:
        for x, z in ring(cx, cz, rr):
            m.block(x, base + level, z, f"{ROOF}s")
        if level == 0:
            for x, z in disc(cx, cz, rr - 0.9):
                m.block(x, base + level, z, "dark_oak_planks")
        level += 1
        rr -= 0.42
    m.block(round(cx), base + level, round(cz), f"{ROOF}s")
    m.block(round(cx), base + level + 1, round(cz), "lightning_rod", facing="up", powered="false", waterlogged="false")
    return base + level + 2


# ========================================================================================================= build
MAIN = (20, 22, 76, 44)
WINGS = ((20, 44, 32, 72), (64, 44, 76, 72))
PAV = (40, 44, 56, 49)
DON = (42, 8, 54, 22)


def in_buildings(x, z):
    """Inside the walls (not on them) of the main block, the wings, the pavilion or the donjon."""
    for x1, z1, x2, z2 in (MAIN, *WINGS, PAV, DON):
        if x1 < x < x2 and z1 < z < z2:
            return True
    return False


def on_buildings(x, z):
    for x1, z1, x2, z2 in (MAIN, *WINGS, PAV, DON):
        if x1 <= x <= x2 and z1 <= z <= z2:
            return True
    return False


def build():
    m = Location("einzbern_castle", W, D, G, 9101)
    rng = m.random
    m.base("stone", "grass_block")
    grounds(m, rng)
    for x1, z1, x2, z2 in (MAIN, *WINGS, PAV, DON):
        m.box(x1, G, z1, x2, F, z2, "stone_bricks")
        m.box(x1 + 1, F, z1 + 1, x2 - 1, F, z2 - 1, "dark_oak_planks")
    shells(m)
    facades(m)
    roofs(m)
    for (cx, cz), h in (((20, 22), 30), ((76, 22), 30), ((20, 72), 24), ((76, 72), 24)):
        tower(m, cx, cz, 4.6, h, rng)
    donjon(m)
    hall(m)
    west_rooms(m)
    east_rooms(m)
    wings(m)
    portico(m)
    m.sign(53, G + 1, 80, "アインツベルン城", "Einzbern Castle", rotation="0")
    return m


def grounds(m, rng):
    """The forest round the clearing, the avenue up to the gate and the court of honour with its fountain."""
    for _ in range(700):
        x, z = rng.randrange(W), rng.randrange(D)
        m.block(x, G, z, rng.choice(["podzol", "coarse_dirt", "moss_block", "podzol", "rooted_dirt"]))
    # the clearing round the castle: lawn, with gravel walks along the ranges
    for x in range(12, 85):
        for z in range(2, 80):
            m.block(x, G, z, "grass_block")
    for x1, z1, x2, z2 in (MAIN, *WINGS, DON):
        m.box(x1 - 2, G, z1 - 2, x2 + 2, G, z2 + 2, "gravel")
    # court of honour
    m.box(33, G, 45, 63, G, 76, "polished_andesite")
    for x in range(33, 64):
        for z in (45, 76):
            m.block(x, G, z, "stone_bricks")
    for z in range(45, 77):
        for x in (33, 63):
            m.block(x, G, z, "stone_bricks")
    m.box(46, G, 50, 50, G, 107, "polished_diorite")
    m.box(44, G, 77, 45, G, 107, "gravel")
    m.box(51, G, 77, 52, G, 107, "gravel")
    # parterres either side of the fountain: box hedges round beds of white flowers
    flowers = ["white_tulip", "lily_of_the_valley", "oxeye_daisy", "allium", "azure_bluet"]
    for bx1, bz1, bx2, bz2 in ((35, 51, 42, 57), (54, 51, 61, 57), (35, 67, 42, 73), (54, 67, 61, 73)):
        for x in range(bx1, bx2 + 1):
            for z in range(bz1, bz2 + 1):
                edge = x in (bx1, bx2) or z in (bz1, bz2)
                m.block(x, G, z, "grass_block")
                if edge:
                    m.block(x, G + 1, z, "azalea_leaves", persistent="true", distance="1", waterlogged="false")
                elif (x + z) % 2 == 0:
                    m.block(x, G + 1, z, rng.choice(flowers))
        m.block((bx1 + bx2) // 2, G + 1, (bz1 + bz2) // 2, "flowering_azalea")
    # the fountain: a broad basin, a pedestal and an upper bowl
    fx, fz = CX, 62
    for x, z in disc(fx, fz, 5.4):
        m.block(x, G, z, "polished_diorite")
    for x, z in disc(fx, fz, 4.4):
        m.block(x, G - 1, z, "smooth_stone")
        m.block(x, G, z, "water", level="0")
    for x, z in ring(fx, fz, 4.9):
        m.block(x, G + 1, z, "quartz_bricks")
        m.block(x, G, z, "quartz_bricks")
    for x, z in disc(fx, fz, 1.0):
        m.box(x, G, z, x, G + 2, z, "quartz_pillar", axis="y")
    for x, z in disc(fx, fz, 2.0):
        m.block(x, G + 3, z, "smooth_quartz")
    for x, z in ring(fx, fz, 2.2):
        m.block(x, G + 4, z, "quartz_slab", type="bottom", waterlogged="false")
    for x, z in disc(fx, fz, 1.4):
        m.block(x, G + 4, z, "water", level="0")
    m.box(fx, G + 4, fz, fx, G + 5, fz, "quartz_pillar", axis="y")
    lantern(m, fx, G + 6, fz)
    # the railing that closes the court, the gate piers and lamps
    for x in range(25, 72):
        if 44 <= x <= 52:
            continue
        m.block(x, G + 1, 77, "stone_brick_wall", up="true", east="low", west="low", north="none", south="none", waterlogged="false")
        m.box(x, G + 2, 77, x, G + 3, 77, "iron_bars", **PANE)
    for x in range(25, 72, 6):
        if 44 <= x <= 52:
            continue
        m.box(x, G + 1, 77, x, G + 4, 77, "quartz_bricks")
        slab(m, x, G + 5, 77, "stone_brick")
    for x in (43, 53):
        m.box(x, G + 1, 77, x, G + 6, 77, "quartz_bricks")
        m.block(x, G + 7, 77, "chiseled_quartz_block")
        lantern(m, x, G + 8, 77)
    for x in (36, 60):
        for z in (47, 75):
            m.box(x, G + 1, z, x, G + 3, z, "polished_blackstone_wall", up="true", north="none", south="none", east="none",
                  west="none", waterlogged="false")
            lantern(m, x, G + 4, z)
    # the avenue: lamps and an allee of dark oaks
    for z in range(82, 106, 7):
        for x in (43, 53):
            m.box(x, G + 1, z, x, G + 3, z, "dark_oak_fence", **PANE)
            lantern(m, x, G + 4, z)
        for x in (40, 56):
            broadleaf(m, x, z + 3, rng.randint(5, 7), "dark_oak", rng)
    # the forest
    trunks = [(x, z + 3) for z in range(82, 106, 7) for x in (40, 56)]
    for _ in range(900):
        x, z = rng.randrange(2, W - 2), rng.randrange(2, D - 2)
        if 10 <= x <= 86 and 0 <= z <= 81:
            continue
        if 37 <= x <= 59 and z >= 76:
            continue
        if any(abs(x - bx) < 4 and abs(z - bz) < 4 for bx, bz in trunks):
            continue
        trunks.append((x, z))
        r = rng.random()
        if r < 0.6:
            conifer(m, x, z, rng.randint(9, 15), "spruce")
        elif r < 0.85:
            broadleaf(m, x, z, rng.randint(5, 8), "dark_oak", rng)
        else:
            broadleaf(m, x, z, rng.randint(6, 9), "birch", rng)
    for _ in range(500):
        x, z = rng.randrange(W), rng.randrange(D)
        if (10 <= x <= 86 and z <= 81) or (x, G + 1, z) in m.blocks:
            continue
        if m.blocks.get((x, G, z), ("",))[0].endswith(("grass_block", "podzol")):
            m.block(x, G + 1, z, rng.choice(["fern", "fern", "short_grass"]))


def shells(m):
    """The walls of every range, the floors between the storeys and the partitions."""
    def walls(x1, z1, x2, z2, top, sides=("n", "s", "w", "e")):
        for y in range(F + 1, top + 1):
            mat = PLINTH if y == F + 1 else WALL
            if "n" in sides:
                m.box(x1, y, z1, x2, y, z1, mat)
            if "s" in sides:
                m.box(x1, y, z2, x2, y, z2, mat)
            if "w" in sides:
                m.box(x1, y, z1, x1, y, z2, mat)
            if "e" in sides:
                m.box(x2, y, z1, x2, y, z2, mat)

    walls(*MAIN, CEIL)
    for wing in WINGS:
        walls(*wing, CEIL)
    walls(*PAV, CEIL + 5, sides=("s", "w", "e"))
    walls(*DON, F + 28)
    # floors and ceilings
    for x1, z1, x2, z2 in (MAIN, *WINGS):
        m.box(x1 + 1, UP, z1 + 1, x2 - 1, UP, z2 - 1, "dark_oak_planks")
        m.box(x1 + 1, CEIL, z1 + 1, x2 - 1, CEIL, z2 - 1, "dark_oak_planks")
    m.box(41, CEIL, 45, 55, CEIL, 48, "dark_oak_planks")
    m.box(41, CEIL + 5, 45, 55, CEIL + 5, 48, "dark_oak_planks")
    # the hall is open through both storeys, but for its gallery
    m.box(33, UP, 23, 63, UP, 43, "air")
    # partitions between the hall and the rooms either side, and across each wing
    for x in (32, 64):
        m.box(x, F + 1, 23, x, CEIL - 1, 43, WALL)
    for x1, x2 in ((21, 31), (65, 75)):
        m.box(x1, F + 1, 58, x2, UP - 1, 58, WALL)
        m.box(x1, UP + 1, 58, x2, CEIL - 1, 58, WALL)
    # the main block's front wall opens into the pavilion
    m.box(41, F + 1, 44, 55, CEIL - 1, 44, "air")
    # doors
    for (x, z, y, facing) in ((32, 30, F + 1, "west"), (32, 36, F + 1, "west"), (64, 33, F + 1, "east"),
                              (32, 37, UP + 1, "west"), (64, 37, UP + 1, "east"),
                              (26, 44, F + 1, "south"), (26, 44, UP + 1, "south"), (70, 44, F + 1, "south"),
                              (70, 44, UP + 1, "south"), (26, 58, F + 1, "south"), (26, 58, UP + 1, "south"),
                              (70, 58, F + 1, "south"), (70, 58, UP + 1, "south")):
        door(m, x, y, z, facing)
        m.block(x, y + 2, z, "dark_oak_planks")


def facades(m):
    # main block, back (north)
    dress(m, "x", 22, 25, 41, "north", (27, 33), (31,))
    dress(m, "x", 22, 55, 71, "north", (61, 67), (65,))
    # main block, the short stretches of front between the wings and the pavilion
    dress(m, "x", 44, 33, 39, "south", (35,), ())
    dress(m, "x", 44, 57, 63, "south", (59,), ())
    # the long west and east fronts, main block and wing in one
    dress(m, "z", 20, 27, 66, "west", (28, 36, 41, 47, 53, 61), (45, 51, 58, 65))
    dress(m, "z", 76, 27, 66, "east", (28, 36, 41, 47, 53, 61), (45, 51, 58, 65))
    # the wings facing the court
    dress(m, "z", 32, 45, 71, "east", (47, 53, 59, 65), (51, 57, 63, 69))
    dress(m, "z", 64, 45, 71, "west", (47, 53, 59, 65), (51, 57, 63, 69))
    # the wings' ends
    dress(m, "x", 72, 26, 31, "south", (28,), ())
    dress(m, "x", 72, 65, 70, "south", (66,), ())
    # chimney breasts on the west and east fronts, rising past the ridge
    for x, inner in ((19, 21), (77, 75)):
        for z in range(32, 35):
            for y in range(G, main_roof_top(z) + 3):
                m.block(x, y, z, "stone_bricks" if y % 6 else "polished_andesite")
        for z in range(32, 35):
            slab(m, x, main_roof_top(z) + 3, z, "stone_brick")
        m.block(x, main_roof_top(33) + 3, 33, "air")
    # the pavilion front: a portal under a pediment, windows either side and a balcony door above
    dress(m, "x", 49, 41, 55, "south", (42, 52), (46, 50), cornice=CEIL + 5,
          storeys=((F + 2, 5), (UP + 2, 5), (CEIL + 1, 3)))
    for x in (40, 56):
        quoins(m, x, 49, F + 1, CEIL + 5)
        quoins(m, x, 44, CEIL + 1, CEIL + 5)
    for x, z in ((42, 8), (54, 8)):
        quoins(m, x, z, F + 1, F + 28)
    # portal
    m.box(47, F + 1, 49, 49, F + 5, 49, "air")
    stair(m, 47, F + 6, 49, "quartz", "west", "top")
    stair(m, 49, F + 6, 49, "quartz", "east", "top")
    m.block(48, F + 6, 49, "air")
    m.block(48, F + 7, 49, "chiseled_quartz_block")
    # balcony door: a pair of glazed doors under a fanlight
    m.box(47, UP + 1, 49, 49, UP + 4, 49, "glass_pane", **PANE)
    door(m, 47, UP + 1, 49, "south", "left", "birch")
    door(m, 49, UP + 1, 49, "south", "right", "birch")


def roofs(m):
    def keep_main(x, y, z):
        return True

    gable(m, 20, 22, 76, 44, CEIL + 1, "x")

    def above_main(x, y, z):
        return z > 44 or y >= main_roof_top(z)

    for x1, z1, x2, z2 in WINGS:
        gable(m, x1, 36, x2, z2, CEIL + 1, "z", keep=above_main, fill_ends=(False, True))
    # the cross roof over the hall and the pavilion, with a pediment over the portal
    gable(m, 40, 27, 56, 49, CEIL + 6, "z", keep=above_main)
    for z in range(27, 45):
        for x in (40, 56):
            for y in range(main_roof_top(z) + 1, CEIL + 7):
                m.block(x, y, z, WALL)
    m.box(47, CEIL + 9, 49, 49, CEIL + 10, 49, "glass_pane", **PANE)
    stair(m, 47, CEIL + 11, 49, "quartz", "west", "top")
    stair(m, 49, CEIL + 11, 49, "quartz", "east", "top")
    m.block(48, CEIL + 11, 49, "glass_pane", **PANE)
    m.block(48, CEIL + 12, 49, "chiseled_quartz_block")
    # a fleche with a bell where the ridges cross
    ridge = CEIL + 15
    for x, z in ((47, 32), (49, 32), (47, 34), (49, 34)):
        m.box(x, ridge + 1, z, x, ridge + 4, z, "quartz_pillar", axis="y")
    m.box(47, ridge + 5, 32, 49, ridge + 5, 34, f"{ROOF}s")
    m.block(48, ridge + 4, 33, "bell", attachment="ceiling", facing="north", powered="false")
    for x, z, f in ((48, 31, "south"), (48, 35, "north"), (46, 33, "east"), (50, 33, "west")):
        stair(m, x, ridge + 5, z, ROOF, f)
    m.box(48, ridge + 6, 33, 48, ridge + 9, 33, "polished_blackstone_wall", up="true", north="none", south="none",
          east="none", west="none", waterlogged="false")
    m.block(48, ridge + 10, 33, "lightning_rod", facing="up", powered="false", waterlogged="false")
    # dormers on both slopes of the main roof
    for x, z, out in ((27, 26, "north"), (33, 26, "north"), (63, 26, "north"), (69, 26, "north"),
                      (36, 40, "south"), (60, 40, "south")):
        y = main_roof_top(z) - 1
        oz = OUT[out][1]
        m.box(x - 1, y, z, x + 1, y + 2, z, WALL)
        m.box(x, y, z, x, y + 1, z, "glass_pane", **PANE)
        for k in range(0, 3):
            zz = z - oz * k
            stair(m, x - 1, y + 3, zz, ROOF, "east")
            stair(m, x + 1, y + 3, zz, ROOF, "west")
            m.block(x, y + 3, zz, f"{ROOF}s")
            slab(m, x, y + 4, zz, ROOF)
        stair(m, x - 2, y + 2, z, ROOF, "east")
        stair(m, x + 2, y + 2, z, ROOF, "west")


def donjon(m):
    x1, z1, x2, z2 = DON
    top = F + 28
    for y in range(CEIL - 1, top):
        for x in range(x1, x2 + 1):
            m.block(x, y, z1, WALL)
            m.block(x, y, z2, WALL)
        for z in range(z1, z2 + 1):
            m.block(x1, y, z, WALL)
            m.block(x2, y, z, WALL)
    # windows: tall red glass on the ritual chamber, plain above
    for yb, h, glass in ((F + 3, 7, "red_stained_glass_pane"), (F + 14, 5, "glass_pane"), (F + 22, 4, "glass_pane")):
        window(m, "x", z1, 47, yb, h, "north", glass, sill=False)
        window(m, "z", x1, 13, yb, h, "west", glass, sill=False)
        window(m, "z", x2, 13, yb, h, "east", glass, sill=False)
    # floors inside
    m.box(x1 + 1, F + 12, z1 + 1, x2 - 1, F + 12, z2 - 1, "dark_oak_planks")
    m.box(x1 + 1, F + 20, z1 + 1, x2 - 1, F + 20, z2 - 1, "dark_oak_planks")
    m.box(x1 + 1, F + 1, z1 + 1, x2 - 1, F + 11, z2 - 1, "air")
    m.box(x1 + 1, F + 13, z1 + 1, x2 - 1, F + 19, z2 - 1, "air")
    m.box(x1 + 1, F + 21, z1 + 1, x2 - 1, top - 1, z2 - 1, "air")
    # corbels, a crenellated parapet and a steep pyramid roof
    for x in range(x1 - 1, x2 + 2):
        for z in range(z1 - 1, z2 + 2):
            edge = x in (x1 - 1, x2 + 1) or z in (z1 - 1, z2 + 1)
            if not edge:
                continue
            face = "south" if z == z1 - 1 else "north" if z == z2 + 1 else "east" if x == x1 - 1 else "west"
            stair(m, x, top, z, "stone_brick", face, "top")
            m.block(x, top + 1, z, "stone_bricks")
            if (x + z) % 2 == 0:
                m.block(x, top + 2, z, "stone_bricks")
    m.box(x1, top, z1, x2, top, z2, "stone_bricks")
    level = 0
    while x1 + level <= x2 - level and z1 + level <= z2 - level:
        lx1, lx2, lz1, lz2 = x1 + level, x2 - level, z1 + level, z2 - level
        y = top + 1 + level * 2
        for x in range(lx1, lx2 + 1):
            for z in range(lz1, lz2 + 1):
                if x in (lx1, lx2) or z in (lz1, lz2):
                    m.block(x, y, z, f"{ROOF}s")
                    face = "south" if z == lz1 else "north" if z == lz2 else "east" if x == lx1 else "west"
                    stair(m, x, y + 1, z, ROOF, face)
        level += 1
    peak = top + 1 + level * 2
    m.box(CX, peak - 1, 15, CX, peak + 2, 15, "polished_blackstone_wall", up="true", north="none", south="none",
          east="none", west="none", waterlogged="false")
    m.block(CX, peak + 3, 15, "lightning_rod", facing="up", powered="false", waterlogged="false")
    # the ritual chamber: a balcony from the landing door, a stair down, the circle round the anchor
    m.box(x1 + 1, F, z1 + 1, x2 - 1, F, z2 - 1, "polished_blackstone")
    for x, z in ring(CX, 13, 4.6) | ring(CX, 13, 2.6):
        m.block(x, F, z, "red_nether_bricks")
    for i in range(6):
        a = math.radians(i * 60 + 30)
        for t in (3.2, 3.6, 4.0):
            m.block(round(CX + t * math.cos(a)), F, round(13 + t * math.sin(a)), "crimson_planks")
    for x, z in ((48, 9), (48, 17), (44, 11), (52, 11), (44, 15), (52, 15)):
        candle(m, x, F + 1, z, 4, "red")
    m.block(CX, F + 1, 13, "grailwar:leyline_anchor")
    m.box(x1 + 1, F + 1, 19, x2 - 1, F + 3, 21, "polished_blackstone_bricks")
    m.box(x1 + 1, F + 4, 19, x2 - 1, F + 4, 21, "polished_deepslate")
    for x in range(45, x2):
        fence(m, x, F + 5, 19)
    for k, z in enumerate((18, 17, 16, 15)):
        for x in (43, 44):
            stair(m, x, F + 4 - k, z, "polished_blackstone_brick", "south")
            if F + 3 - k > F:
                m.box(x, F + 1, z, x, F + 3 - k, z, "polished_blackstone_bricks")
        m.box(45, F + 1, z, 45, F + 4 - k, z, "polished_blackstone_bricks")
        fence(m, 45, F + 5 - k, z)
    for x, z in ((43, 9), (53, 9), (53, 17)):
        m.box(x, F + 1, z, x, F + 11, z, "quartz_pillar", axis="y")
    for x, z in ((45, 11), (51, 11), (45, 15), (51, 15)):
        for y in range(F + 8, F + 12):
            m.block(x, y, z, "chain", axis="y", waterlogged="false")
        lantern(m, x, F + 7, z, hanging=True, soul=True)
    for x, z in ((46, 11), (50, 11), (46, 16), (50, 16)):
        light(m, x, F + 10, z, 11)
    m.block(52, F + 1, 10, "soul_campfire", facing="south", lit="true", signal_fire="false", waterlogged="false")
    m.block(44, F + 1, 10, "soul_campfire", facing="south", lit="true", signal_fire="false", waterlogged="false")
    chest(m, 52, F + 1, 16, "west")
    m.block(53, F + 1, 13, "lectern", facing="west", has_book="false", powered="false")
    # the door from the landing
    m.box(47, F + 5, 22, 49, F + 7, 22, "air")
    stair(m, 47, F + 7, 22, "quartz", "west", "top")
    stair(m, 49, F + 7, 22, "quartz", "east", "top")
    m.block(48, F + 8, 22, "chiseled_quartz_block")
    for x in (47, 48, 49):
        m.block(x, F + 5, 21, "red_carpet")


def hall(m):
    """The great hall: a chequered marble floor, the imperial staircase, the gallery on columns and the chandeliers."""
    for x in range(33, 64):
        for z in range(23, 49):
            if z >= 44 and not 41 <= x <= 55:
                continue
            m.block(x, F, z, "smooth_quartz" if (x + z) % 2 == 0 else "polished_deepslate")
    for z in range(35, 49):
        for x in range(47, 50):
            m.block(x, F + 1, z, "red_carpet")
    # main flight up to the landing, then the two flights turning outward up to the gallery
    for k, z in enumerate((35, 34, 33, 32)):
        for x in range(44, 53):
            stair(m, x, F + 1 + k, z, "quartz", "north")
            if k:
                m.box(x, F + 1, z, x, F + k, z, "smooth_quartz")
        for x in (43, 53):
            m.box(x, F + 1, z, x, F + 1 + k, z, "smooth_quartz")
            fence(m, x, F + 2 + k, z, "dark_oak_fence")
    m.box(44, F + 1, 23, 52, F + 4, 31, "smooth_quartz")
    for z in range(23, 32):
        for x in range(47, 50):
            m.block(x, F + 5, z, "red_carpet")
    for z in range(27, 32):
        for x in (44, 52):
            fence(m, x, F + 5, z)
    for k in range(4):
        for xw, xe in ((43 - k, 53 + k),):
            for z in range(23, 27):
                stair(m, xw, F + 5 + k, z, "quartz", "west")
                stair(m, xe, F + 5 + k, z, "quartz", "east")
                m.box(xw, F + 1, z, xw, F + 4 + k, z, "smooth_quartz")
                m.box(xe, F + 1, z, xe, F + 4 + k, z, "smooth_quartz")
            fence(m, xw, F + 6 + k, 27)
            fence(m, xe, F + 6 + k, 27)
            m.box(xw, F + 1, 27, xw, F + 5 + k, 27, "smooth_quartz")
            m.box(xe, F + 1, 27, xe, F + 5 + k, 27, "smooth_quartz")
    for x in (43, 53):
        m.box(x, F + 1, 36, x, F + 2, 36, "quartz_pillar", axis="y")
        lantern(m, x, F + 3, 36)
    # the gallery round three sides, on columns
    m.box(33, UP, 23, 39, UP, 43, "dark_oak_planks")
    m.box(57, UP, 23, 63, UP, 43, "dark_oak_planks")
    m.box(40, UP, 27, 40, UP, 43, "dark_oak_planks")
    m.box(56, UP, 27, 56, UP, 43, "dark_oak_planks")
    m.box(41, UP, 41, 55, UP, 48, "dark_oak_planks")
    for z in range(27, 41):
        fence(m, 40, UP + 1, z)
        fence(m, 56, UP + 1, z)
    for x in range(40, 57):
        fence(m, x, UP + 1, 41)
    for z in (28, 32, 36, 40, 43):
        for x in (40, 56):
            m.box(x, F + 1, z, x, UP - 2, z, "quartz_pillar", axis="y")
            m.block(x, UP - 1, z, "chiseled_quartz_block")
    for x in (44, 52):
        m.box(x, F + 1, 41, x, UP - 2, 41, "quartz_pillar", axis="y")
        m.block(x, UP - 1, 41, "chiseled_quartz_block")
    # lanterns under the gallery, chandeliers in the open hall
    for z in range(26, 44, 5):
        for x in (36, 60):
            m.block(x, UP - 1, z, "chain", axis="y", waterlogged="false")
            lantern(m, x, UP - 2, z, hanging=True)
    chandelier(m, CX, CEIL, 37, drop=4, arm=3)
    chandelier(m, CX, CEIL, 27, drop=3, arm=2)
    chandelier(m, CX, UP, 46, drop=1, arm=2)
    for x in (36, 60):
        for z in (30, 40):
            light(m, x, CEIL - 1, z, 14)
            light(m, x, UP - 1, z + 1, 12)
    # benches and plants along the aisles
    for z in (25, 34, 42):
        for x, f in ((33, "west"), (63, "east")):
            stair(m, x, F + 1, z, "dark_oak", f)
            stair(m, x, F + 1, z + 1, "dark_oak", f)
        m.block(34, F + 1, z - 1, "potted_azalea_bush")
        m.block(62, F + 1, z - 1, "potted_azalea_bush")
    # on the gallery: a runner round all three sides, bookcases against the walls, small tables with lamps and
    # crimson banners hung high between them
    for z in range(23, 44):
        for x in (36, 37, 59, 60):
            m.block(x, UP + 1, z, "red_carpet")
    for x in range(36, 61):
        m.block(x, UP + 1, 43, "red_carpet")
    for x in range(41, 56):
        for z in (44, 45):
            m.block(x, UP + 1, z, "red_carpet")
    for x, f in ((33, "east"), (63, "west")):
        for z in list(range(24, 30)) + list(range(40, 44)):
            m.box(x, UP + 1, z, x, UP + 2, z, "bookshelf")
        for z in (33, 34):
            stair(m, x, UP + 1, z, "dark_oak", f)
        for z in range(25, 44, 4):
            if z not in (37,):
                m.block(x, UP + 6, z, "red_wall_banner", facing=f)
    for x in (34, 62):
        for z in (31, 36):
            m.block(x, UP + 1, z, "dark_oak_slab", type="top", waterlogged="false")
            candle(m, x, UP + 2, z, 2)
    m.block(56, UP + 1, 47, "potted_white_tulip")
    m.block(40, UP + 1, 47, "potted_white_tulip")


def west_rooms(m):
    """Below, the dining hall; above, the young lady's bedroom. A fireplace in each, on the one chimney."""
    # dining hall
    for x in range(21, 32):
        for z in range(23, 44):
            m.block(x, F + 1, z, "red_carpet" if x in (22, 30) or z in (24, 42) else "air")
    for z in range(27, 40):
        for x in range(25, 28):
            slab(m, x, F + 1, z, "dark_oak", "top")
    for z in range(28, 39, 2):
        stair(m, 24, F + 1, z, "dark_oak", "west")
        stair(m, 28, F + 1, z, "dark_oak", "east")
    stair(m, 26, F + 1, 26, "dark_oak", "north")
    stair(m, 26, F + 1, 40, "dark_oak", "south")
    for z in (29, 33, 37):
        candle(m, 26, F + 2, z, 3)
    m.block(26, F + 2, 31, "cake", bites="0")
    m.block(26, F + 2, 35, "potted_lily_of_the_valley")
    for z in range(24, 30):
        m.block(31, F + 1, z, "barrel", facing="west", open="false")
        if z % 2:
            m.block(31, F + 2, z, "potted_white_tulip")
    chandelier(m, 26, UP, 30, drop=1, arm=2)
    chandelier(m, 26, UP, 36, drop=1, arm=2)
    fireplace(m, 21, 33, F + 1, "east")
    # the young lady's bedroom
    for x in range(21, 32):
        for z in range(23, 44):
            edge = x in (22, 30) or z in (24, 42)
            m.block(x, UP + 1, z, "pink_carpet" if edge else "white_carpet" if 23 <= z <= 41 and 22 <= x <= 30 else "air")
    bed(m, 25, UP + 1, 24, "north", "white")
    bed(m, 26, UP + 1, 24, "north", "white")
    for x, z in ((24, 23), (27, 23), (24, 26), (27, 26)):
        m.box(x, UP + 1, z, x, UP + 3, z, "birch_fence", **PANE)
    for x in range(24, 28):
        for z in range(23, 27):
            slab(m, x, UP + 4, z, "quartz")
    for x in (23, 28):
        m.block(x, UP + 1, 23, "birch_slab", type="top", waterlogged="false")
        candle(m, x, UP + 2, 23, 2, "pink")
    chest(m, 26, UP + 1, 27, "south")
    for z in (32, 33):
        m.block(30, UP + 1, z, "barrel", facing="west", open="false")
    m.block(30, UP + 2, 32, "potted_pink_tulip")
    m.block(30, UP + 2, 33, "amethyst_cluster", facing="up", waterlogged="false")
    slab(m, 24, UP + 1, 38, "birch", "top")
    slab(m, 25, UP + 1, 38, "birch", "top")
    stair(m, 24, UP + 1, 39, "birch", "south")
    m.block(25, UP + 2, 38, "potted_allium")
    candle(m, 24, UP + 2, 38, 1, "white")
    for z in (36, 40):
        stair(m, 29, UP + 1, z, "birch", "east")
    slab(m, 29, UP + 1, 38, "birch", "top")
    m.block(29, UP + 2, 38, "flower_pot")
    chandelier(m, 26, CEIL, 33, drop=2, arm=2)
    fireplace(m, 21, 33, UP + 1, "east")


def fireplace(m, x, z, y, facing):
    """A fireplace built against the outer wall at x, its hearth centred on z, its firebox one block deep."""
    d = 1 if facing == "east" else -1
    for dz in range(-2, 3):
        for dy in range(0, 5):
            m.block(x, y + dy, z + dz, "stone_bricks")
    m.box(x, y, z - 1, x, y + 1, z + 1, "air")
    m.block(x, y, z, "campfire", facing=facing, lit="true", signal_fire="false", waterlogged="false")
    m.block(x - d, y, z, "stone_bricks")
    for dz in range(-2, 3):
        stair(m, x + d, y + 2, z + dz, "stone_brick", OPP[facing], "top")
    for dz in (-2, 2):
        m.block(x + d, y, z + dz, "chiseled_stone_bricks")
        m.block(x + d, y + 1, z + dz, "chiseled_stone_bricks")
    candle(m, x + d, y + 3, z - 2, 3)
    candle(m, x + d, y + 3, z + 2, 3)
    m.block(x + d, y + 3, z, "potted_dead_bush")
    m.block(x + d, y - 1, z, "polished_andesite")
    for dz in (-1, 1):
        m.block(x + d, y - 1, z + dz, "polished_andesite")


def east_rooms(m):
    """Below, the library; above, the study where the family works its alchemy."""
    for x in range(65, 76):
        for z in range(23, 44):
            m.block(x, F + 1, z, "brown_carpet" if x in (66, 74) or z in (24, 42) else "air")
    for y in range(F + 1, UP - 1):
        for z in list(range(23, 32)) + list(range(35, 44)):
            m.block(65, y, z, "bookshelf")
        for x in (66, 70, 71, 72, 73, 74, 75):
            m.block(x, y, 23, "bookshelf")
    for z in (26, 29, 38, 41):
        for x in range(69, 74):
            for y in range(F + 1, F + 4):
                m.block(x, y, z, "chiseled_bookshelf" if (x + y + z) % 5 == 0 else "bookshelf",
                        **({"facing": "south"} if (x + y + z) % 5 == 0 else {}))
    for z in (41, 42):
        for x in (67, 68):
            slab(m, x, F + 1, z, "dark_oak", "top")
    stair(m, 67, F + 1, 40, "dark_oak", "north")
    stair(m, 68, F + 1, 43, "dark_oak", "south")
    lantern(m, 67, F + 2, 41)
    m.block(68, F + 2, 42, "lectern", facing="south", has_book="false", powered="false")
    fireplace(m, 75, 33, F + 1, "west")
    stair(m, 72, F + 1, 32, "dark_oak", "west")
    stair(m, 72, F + 1, 34, "dark_oak", "west")
    slab(m, 72, F + 1, 33, "dark_oak", "top")
    candle(m, 72, F + 2, 33, 2)
    chandelier(m, 70, UP, 30, drop=1, arm=2)
    chandelier(m, 70, UP, 37, drop=1, arm=2)
    # the alchemist's study
    for x in range(65, 76):
        for z in range(23, 44):
            m.block(x, UP + 1, z, "gray_carpet" if x in (66, 74) or z in (24, 42) else "air")
    for z in range(24, 31):
        m.block(65, UP + 1, z, "polished_andesite")
        slab(m, 65, UP + 2, z, "polished_andesite")
        m.box(65, UP + 3, z, 65, UP + 5, z, "bookshelf")
    for z in (25, 27, 29):
        m.block(65, UP + 2, z, "brewing_stand", has_bottle_0="false", has_bottle_1="false", has_bottle_2="false")
    # two glass vats where homunculi are grown, lit from below
    for vx, vz in ((69, 26), (72, 26)):
        m.block(vx, UP, vz, "sea_lantern")
        for y in range(UP + 1, UP + 4):
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                m.block(vx + dx, y, vz + dz, "glass")
            m.block(vx, y, vz, "water", level="0")
        for dx in (-1, 1):
            for dz in (-1, 1):
                m.box(vx + dx, UP + 1, vz + dz, vx + dx, UP + 3, vz + dz, "quartz_pillar", axis="y")
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                slab(m, vx + dx, UP + 4, vz + dz, "quartz")
    for x in (73, 74):
        m.block(x, UP + 1, 29, "water_cauldron", level="3")
    for z in (36, 37, 38):
        slab(m, 69, UP + 1, z, "dark_oak", "top")
    stair(m, 70, UP + 1, 37, "dark_oak", "east")
    lantern(m, 69, UP + 2, 36)
    m.block(69, UP + 2, 38, "amethyst_cluster", facing="up", waterlogged="false")
    m.block(72, UP + 1, 40, "enchanting_table")
    for x, z in ((71, 42), (73, 42), (74, 40)):
        m.box(x, UP + 1, z, x, UP + 2, z, "bookshelf")
    chest(m, 74, UP + 1, 37, "west")
    chandelier(m, 70, CEIL, 33, drop=2, arm=2, soul=True)
    fireplace(m, 75, 33, UP + 1, "west")


def wings(m):
    # west wing: servants' hall and kitchen below, the maids' rooms and the linen room above
    for x in range(21, 32):
        for z in range(45, 72):
            if z != 58:
                m.block(x, F + 1, z, "air")
    for z in range(48, 56):
        slab(m, 26, F + 1, z, "spruce", "top")
        stair(m, 25, F + 1, z, "spruce", "west")
        stair(m, 27, F + 1, z, "spruce", "east")
    for z in (49, 54):
        candle(m, 26, F + 2, z, 2)
    for z in range(46, 57, 2):
        m.block(31, F + 1, z, "barrel", facing="west", open="false")
        m.block(31, F + 2, z, "decorated_pot", facing="west", cracked="false", waterlogged="false")
    chandelier(m, 26, UP, 52, drop=1, arm=1)
    for x, name in zip(range(22, 31), ("smoker", "furnace", "furnace", "smoker", "water_cauldron", "barrel", "crafting_table",
                                         "barrel", "smoker")):
        props = {"facing": "north", "lit": "false"} if name in ("smoker", "furnace") else {"level": "3"} if name == "water_cauldron" \
            else {"facing": "up", "open": "false"} if name == "barrel" else {}
        m.block(x, F + 1, 71, name, **props)
        slab(m, x, F + 3, 71, "spruce", "top")
        if x % 2 == 0:
            m.block(x, F + 4, 71, "decorated_pot", facing="north", cracked="false", waterlogged="false")
    for z in range(62, 67):
        for x in (25, 26, 27):
            m.block(x, F + 1, z, "polished_andesite")
    m.block(26, F + 2, 64, "cake", bites="0")
    m.block(25, F + 2, 62, "potted_red_mushroom")
    m.block(27, F + 2, 66, "decorated_pot", facing="north", cracked="false", waterlogged="false")
    m.block(22, F + 1, 60, "composter", level="4")
    for x, z in ((23, 64), (29, 64)):
        m.block(x, UP - 1, z, "chain", axis="y", waterlogged="false")
        lantern(m, x, UP - 2, z, hanging=True)
    # maids' room and linen room
    for x in range(21, 32):
        for z in range(45, 72):
            if z != 58:
                m.block(x, UP + 1, z, "light_gray_carpet" if x in (22, 30) else "air")
    bed(m, 23, UP + 1, 46, "north", "white")
    bed(m, 29, UP + 1, 46, "north", "white")
    for x in (24, 28):
        m.block(x, UP + 1, 46, "barrel", facing="up", open="false")
        candle(m, x, UP + 2, 46, 1, "white")
    for z in (52, 53):
        m.block(22, UP + 1, z, "barrel", facing="east", open="false")
        m.block(30, UP + 1, z, "barrel", facing="west", open="false")
    m.block(26, UP + 1, 55, "white_carpet")
    for x in (25, 27):
        m.block(x, UP + 1, 55, "white_carpet")
    chandelier(m, 26, CEIL, 51, drop=2, arm=1)
    for x, z in ((23, 62), (29, 62)):
        m.block(x, UP + 1, z, "loom", facing="south")
    for z in range(65, 71):
        m.block(22, UP + 1, z, "white_wool" if z % 2 else "light_gray_wool")
        m.block(30, UP + 1, z, "barrel", facing="west", open="false")
    chandelier(m, 26, CEIL, 65, drop=2, arm=1)

    # east wing: salon and winter garden below, two guest rooms above
    for x in range(65, 76):
        for z in range(45, 72):
            if z != 58:
                m.block(x, F + 1, z, "air")
    for x in range(67, 74):
        for z in range(47, 56):
            m.block(x, F + 1, z, "light_blue_carpet" if x in (67, 73) or z in (47, 55) else "white_carpet")
    for z in (50, 51, 52):
        stair(m, 67, F + 1, z, "birch", "west")
        stair(m, 73, F + 1, z, "birch", "east")
    m.block(70, F + 1, 51, "birch_slab", type="top", waterlogged="false")
    m.block(70, F + 2, 51, "potted_cornflower")
    m.block(75, F + 1, 46, "jukebox", has_record="false")
    for x in (66, 68, 72, 74):
        m.block(x, F + 1, 57, "note_block", instrument="harp", note="0", powered="false")
    chandelier(m, 70, UP, 51, drop=1, arm=2)
    # winter garden
    for x in range(65, 76):
        for z in range(59, 72):
            m.block(x, F, z, "moss_block" if x in (65, 75) or z in (59, 71) else "polished_diorite")
    for x in range(65, 76, 2):
        for z in (59, 71):
            m.block(x, F + 1, z, "flowering_azalea" if x % 4 == 1 else "azalea")
    for z in range(61, 70, 2):
        m.block(65, F + 1, z, "potted_fern")
        m.block(75, F + 1, z, "potted_white_tulip")
    for x, z in disc(70, 65, 1.6):
        m.block(x, F, z, "water", level="0")
        m.block(x, F + 1, z, "lily_pad") if (x + z) % 2 else None
    for x, z in ring(70, 65, 2.4):
        if (x, F + 1, z) not in m.blocks or m.blocks[x, F + 1, z][0].endswith("air"):
            m.block(x, F + 1, z, "polished_diorite_slab", type="bottom", waterlogged="false")
    for x in (67, 73):
        stair(m, x, F + 1, 68, "stone_brick", "south")
    for x, z in ((67, 62), (73, 62), (67, 68), (73, 68)):
        light(m, x, UP - 1, z, 13)
    # guest rooms
    for x in range(65, 76):
        for z in range(45, 72):
            if z != 58:
                m.block(x, UP + 1, z, "air")
    for z0 in (46, 60):
        bed(m, 70, UP + 1, z0, "north", "light_gray")
        for x in (69, 71):
            m.block(x, UP + 1, z0, "dark_oak_slab", type="top", waterlogged="false")
            candle(m, x, UP + 2, z0, 2)
        for x in range(67, 74):
            for z in range(z0 + 3, z0 + 8):
                m.block(x, UP + 1, z, "gray_carpet" if x in (67, 73) or z in (z0 + 3, z0 + 7) else "light_gray_carpet")
        m.block(74, UP + 1, z0 + 9, "barrel", facing="west", open="false")
        m.block(74, UP + 1, z0 + 10, "barrel", facing="west", open="false")
        slab(m, 66, UP + 1, z0 + 9, "dark_oak", "top")
        lantern(m, 66, UP + 2, z0 + 9)
        stair(m, 67, UP + 1, z0 + 9, "dark_oak", "east")
        chandelier(m, 70, CEIL, z0 + 5, drop=2, arm=1)


def portico(m):
    """Steps up to the portal under a portico of four columns, a balcony on top."""
    m.box(41, G, 50, 55, F, 53, "polished_diorite")
    for x in range(41, 56):
        stair(m, x, F, 54, "polished_diorite", "north")
    for x in (41, 55):
        for z in (50, 51, 52, 53):
            pass
    for x in (41, 44, 52, 55):
        m.block(x, F + 1, 53, "polished_andesite")
        m.box(x, F + 2, 53, x, UP - 2, 53, "quartz_pillar", axis="y")
        m.block(x, UP - 1, 53, "chiseled_quartz_block")
    m.box(41, UP, 50, 55, UP, 53, "smooth_quartz")
    for x in range(41, 56):
        stair(m, x, UP, 54, "quartz", "north", "top")
        balustrade(m, x, UP + 1, 53)
    for z in range(50, 54):
        balustrade(m, 41, UP + 1, z)
        balustrade(m, 55, UP + 1, z)
    for x in (41, 55):
        lantern(m, x, UP + 2, 53)
    for x in (45, 51):
        m.block(x, UP - 1, 51, "chain", axis="y", waterlogged="false")
        lantern(m, x, UP - 2, 51, hanging=True)
    for x in (42, 54):
        m.block(x, UP + 1, 50, "potted_white_tulip")
