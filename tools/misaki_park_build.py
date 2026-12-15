"""Misaki amusement park as a full-scale district for /grailwar district misaki_park.

The abandoned park from Witch on the Holy Night at about one block per metre: a castle gate, a red-brick plaza with a
fountain and clock tower (where the park encounter echo stands), a 56 m Ferris wheel, a steel roller coaster with a
lift hill and vertical loop, a carousel, teacups, a drop tower, a haunted house and the mirror house (with the mirror
echo). It is closed and overgrown: lamps are dead or flickering, moss creeps over the paths and cobwebs fill the
gondolas. The rides are original designs; only the kinds of attraction and the night-time ruin come from the sources.

Run: python tools/misaki_park_build.py [--preview <png>] [--no-write]
"""
import math
import sys
from random import Random

from citylib import Grid

W, D, H, G = 256, 256, 96, 10
Y = G + 1
SEED = 2012


# ------------------------------------------------------------------------------------------------- helpers
def line(g, a, b, block, **props):
    """3D Bresenham-ish line of blocks from a to b inclusive."""
    (x1, y1, z1), (x2, y2, z2) = a, b
    n = max(abs(x2 - x1), abs(y2 - y1), abs(z2 - z1), 1)
    for i in range(n + 1):
        t = i / n
        g.set(round(x1 + (x2 - x1) * t), round(y1 + (y2 - y1) * t), round(z1 + (z2 - z1) * t), block, **props)


def disc(g, cx, y, cz, r, block, r0=-1.0, **props):
    for x in range(int(cx - r - 1), int(cx + r + 2)):
        for z in range(int(cz - r - 1), int(cz + r + 2)):
            d = math.hypot(x - cx, z - cz)
            if r0 < d <= r:
                g.set(x, y, z, block, **props)


def path(g, x1, z1, x2, z2, rng, mat="bricks", edge="polished_andesite"):
    """A paved walk with kerbs; patches of moss and cracks where the park has been left to rot."""
    g.fill(x1, G, z1, x2, G, z2, mat)
    for x in range(min(x1, x2), max(x1, x2) + 1):
        for z in range(min(z1, z2), max(z1, z2) + 1):
            on_edge = x in (x1, x2) or z in (z1, z2)
            r = rng.random()
            if on_edge:
                g.set(x, G, z, edge)
            elif r < 0.07:
                g.set(x, G, z, "moss_block")
            elif r < 0.11:
                g.set(x, G, z, "mossy_cobblestone")
            elif r < 0.14:
                g.set(x, G, z, "cracked_stone_bricks")
            if not on_edge and r > 0.985:
                g.set(x, Y, z, "moss_carpet")


def lamp(g, x, z, rng, height=5):
    g.fill(x, Y, z, x, Y + height - 1, z, "dark_oak_fence")
    # most lamps in the closed park are dead; a few still burn
    if rng.random() < 0.45:
        g.set(x, Y + height, z, "lantern", hanging="false")


def tree(g, x, z, rng, kind="oak"):
    h = rng.randint(5, 8)
    g.fill(x, Y, z, x, Y + h - 1, z, f"{kind}_log", axis="y")
    for dy in range(h - 3, h + 2):
        r = 2.6 if dy < h else 1.6
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                if dx * dx + dz * dz <= r * r and rng.random() > 0.12 and g.name(x + dx, Y + dy, z + dz) in (None, "void", "minecraft:air"):
                    g.set(x + dx, Y + dy, z + dz, f"{kind}_leaves", persistent="true")


def sign2(g, x, y, z, ja, en, facing="south"):
    g.sign(x, y, z, ["", ja, en, ""], facing=facing, wood="dark_oak", glow=True, color="white")


# ------------------------------------------------------------------------------------------------- grounds
def grounds(g, rng):
    g.fill(0, G - 4, 0, W - 1, G - 1, D - 1, "dirt")
    g.fill(0, G, 0, W - 1, G, D - 1, "grass_block")
    g.fill(0, Y, 0, W - 1, H - 1, D - 1, "air")
    # tall grass and weeds through the whole park
    for _ in range(9000):
        x, z = rng.randrange(W), rng.randrange(D)
        g.set(x, Y, z, rng.choice(["short_grass", "short_grass", "tall_grass", "fern", "dead_bush"]) if rng.random() > 0.2 else "air")
    # perimeter fence with a few broken gaps
    for x in range(W):
        for z in (2, D - 3):
            if rng.random() > 0.04:
                g.fill(x, Y, z, x, Y + 2, z, "iron_bars")
    for z in range(D):
        for x in (2, W - 3):
            if rng.random() > 0.04:
                g.fill(x, Y, z, x, Y + 2, z, "iron_bars")


# ------------------------------------------------------------------------------------------------- gate
def gate(g, rng):
    cx, z = 128, 12
    path(g, cx - 6, 3, cx + 6, 60, rng)
    for tx in (cx - 12, cx + 8):
        g.fill(tx, Y, z - 2, tx + 4, Y + 15, z + 2, "white_concrete")
        g.fill(tx + 1, Y + 1, z - 3, tx + 3, Y + 12, z - 3, "pink_terracotta")
        for y in range(Y + 3, Y + 13, 4):
            g.set(tx + 2, y, z - 3, "light_blue_stained_glass")
        # conical castle roofs
        for i, r in enumerate((3.6, 3.0, 2.3, 1.6, 1.0, 0.5)):
            disc(g, tx + 2, Y + 16 + i, z, r, "red_terracotta" if i % 2 == 0 else "pink_terracotta")
        g.set(tx + 2, Y + 22, z, "lightning_rod")
    # the arch and the name board
    for x in range(cx - 7, cx + 8):
        arc = int(round(3 * math.cos((x - cx) / 7.5 * math.pi / 2)))
        g.fill(x, Y + 9 + arc, z, x, Y + 11 + arc, z, "white_concrete")
        g.set(x, Y + 12 + arc, z, "pink_concrete")
        if x % 2 == 0:
            g.set(x, Y + 8 + arc, z, "sea_lantern" if rng.random() < 0.4 else "white_concrete")
    sign2(g, cx - 1, Y + 10, z - 1, "三咲の遊園地", "MISAKI LAND", "north")
    sign2(g, cx + 1, Y + 10, z - 1, "本日休園", "CLOSED", "north")
    # ticket booths and turnstiles
    for bx in (cx - 18, cx + 15):
        g.fill(bx, Y, z + 4, bx + 3, Y + 3, z + 7, "white_terracotta")
        g.fill(bx + 1, Y + 1, z + 4, bx + 2, Y + 2, z + 4, "glass_pane")
        g.fill(bx - 1, Y + 4, z + 3, bx + 4, Y + 4, z + 8, "red_terracotta")
    for x in range(cx - 5, cx + 6, 2):
        g.set(x, Y, z + 6, "iron_bars")
        g.set(x, Y + 1, z + 6, "polished_andesite_slab")
    g.mark("spawn", cx, Y, 20)


# ------------------------------------------------------------------------------------------------- plaza
def plaza(g, rng):
    cx, cz = 128, 92
    for x in range(cx - 26, cx + 27):
        for z in range(cz - 26, cz + 27):
            d = math.hypot(x - cx, z - cz)
            if d <= 26:
                r = rng.random()
                g.set(x, G, z, "moss_block" if r < 0.05 else "cracked_stone_bricks" if r < 0.08 else "bricks")
            if 25 <= d <= 26:
                g.set(x, G, z, "polished_andesite")
    # rings of chiseled stone where the sun runes were carved into the brick
    for r in (8, 14, 20):
        for a in range(0, 360, 3):
            x = int(round(cx + r * math.cos(math.radians(a))))
            z = int(round(cz + r * math.sin(math.radians(a))))
            g.set(x, G, z, "chiseled_stone_bricks")
    # fountain
    disc(g, cx, Y, cz, 6, "stone_bricks", 4.5)
    disc(g, cx, G, cz, 4.6, "water")
    disc(g, cx, G - 1, cz, 4.6, "stone_bricks")
    g.fill(cx - 1, G, cz - 1, cx + 1, Y + 2, cz + 1, "quartz_pillar", axis="y")
    disc(g, cx, Y + 3, cz, 2.2, "quartz_slab")
    g.set(cx, Y + 3, cz, "water")
    # clock tower on the north side of the plaza
    tx, tz = cx - 2, cz - 22
    g.fill(tx, Y, tz, tx + 4, Y + 20, tz + 4, "red_nether_bricks")
    g.fill(tx + 1, Y + 1, tz, tx + 3, Y + 18, tz + 4, "bricks")
    g.fill(tx, Y + 14, tz + 5, tx + 4, Y + 18, tz + 5, "white_concrete")
    g.set(tx + 2, Y + 16, tz + 5, "black_concrete")
    g.fill(tx + 2, Y + 16, tz + 5, tx + 2, Y + 18, tz + 5, "black_concrete")
    g.fill(tx + 3, Y + 16, tz + 5, tx + 4, Y + 16, tz + 5, "black_concrete")
    for i, r in enumerate((3.4, 2.6, 1.8, 1.0)):
        disc(g, tx + 2, Y + 21 + i, tz + 2, r, "dark_prismarine")
    g.set(tx + 2, Y + 25, tz + 2, "lightning_rod")
    # benches and planters around the ring
    for a in range(0, 360, 30):
        x = int(round(cx + 23 * math.cos(math.radians(a))))
        z = int(round(cz + 23 * math.sin(math.radians(a))))
        g.set(x, Y, z, "dark_oak_stairs", facing="north")
        lamp(g, int(round(cx + 24.5 * math.cos(math.radians(a + 15)))), int(round(cz + 24.5 * math.sin(math.radians(a + 15)))), rng)
    # the park encounter echo stands before the fountain
    g.set(cx, Y, cz + 9, "grailwar:park_marker", facing="north")
    sign2(g, cx + 1, Y, cz + 9, "遊園地の残響", "Park encounter")
    g.mark("plaza", cx, Y, cz + 12)
    g.mark("park_echo", cx, Y, cz + 9)


# ------------------------------------------------------------------------------------------------- ferris wheel
def ferris_wheel(g, rng):
    cx, cz = 196, 70
    axle = Y + 32
    R = 26
    path(g, 150, cz - 3, cx - 6, cz + 3, rng)
    g.fill(cx - 7, G, cz - 16, cx + 7, G, cz + 16, "polished_andesite")
    # A-frame legs on both sides of the wheel plane (the wheel turns in the z-y plane)
    for side in (-4, 4):
        for foot in (-15, 15):
            line(g, (cx + side, Y, cz + foot), (cx + side, axle, cz), "light_gray_concrete")
            line(g, (cx + side, Y, cz + foot + (1 if foot < 0 else -1)), (cx + side, axle - 1, cz), "light_gray_concrete")
        line(g, (cx + side, Y + 12, cz - 10), (cx + side, Y + 12, cz + 10), "iron_bars")
    g.fill(cx - 4, axle, cz, cx + 4, axle, cz, "iron_block")
    disc_hub = [(0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)]
    for side in (-2, 2):
        for dy, dz in disc_hub:
            g.set(cx + side, axle + dy, cz + dz, "iron_block")
        # rim and spokes
        steps = 720
        for i in range(steps):
            a = i / steps * math.tau
            for rr in (R, R - 1):
                g.set(cx + side, axle + round(rr * math.sin(a)), cz + round(rr * math.cos(a)), "white_concrete")
        for k in range(24):
            a = k / 24 * math.tau
            line(g, (cx + side, axle, cz), (cx + side, axle + round((R - 1) * math.sin(a)), cz + round((R - 1) * math.cos(a))), "iron_bars")
    # cross-braces between the two rims, and a few lamps that still flicker
    for k in range(48):
        a = k / 48 * math.tau
        y, z = axle + round(R * math.sin(a)), cz + round(R * math.cos(a))
        g.fill(cx - 1, y, z, cx + 1, y, z, "light_gray_concrete")
        if k % 2 == 0:
            g.set(cx - 2, y, z, "sea_lantern" if rng.random() < 0.35 else "white_concrete")
    # 24 gondolas hanging below their pins
    colours = ["red", "orange", "yellow", "lime", "light_blue", "magenta"]
    for k in range(24):
        a = k / 24 * math.tau
        py, pz = axle + round((R + 1) * math.sin(a)), cz + round((R + 1) * math.cos(a))
        c = colours[k % len(colours)]
        g.set(cx, py, pz, "chain", axis="y")
        top = py - 1
        g.fill(cx - 1, top - 3, pz - 1, cx + 1, top, pz + 1, f"{c}_terracotta")
        g.fill(cx - 1, top - 2, pz - 1, cx + 1, top - 1, pz + 1, "glass_pane")
        g.fill(cx, top - 2, pz, cx, top - 1, pz, "cobweb" if rng.random() < 0.5 else "air")
        g.set(cx, top, pz, f"{c}_concrete")
    # boarding platform and booth
    g.fill(cx - 3, Y, cz - 6, cx + 3, Y, cz + 6, "smooth_stone_slab")
    g.fill(cx + 6, Y, cz - 3, cx + 9, Y + 3, cz, "white_terracotta")
    sign2(g, cx - 4, Y + 1, cz + 7, "観覧車", "Ferris Wheel")
    g.mark("ferris_wheel", cx - 8, Y, cz)


# ------------------------------------------------------------------------------------------------- roller coaster
def coaster(g, rng):
    """A steel coaster circling the east and north: station, lift hill, first drop, vertical loop, helix and return."""
    pts = []

    def seg(a, b, n=None):
        n = n or max(2, int(math.dist(a, b)))
        for i in range(n):
            t = i / n
            pts.append(tuple(a[k] + (b[k] - a[k]) * t for k in range(3)))

    st = Y + 4
    seg((150, st, 236), (190, st, 236))                 # station
    seg((190, st, 236), (232, Y + 34, 236))             # lift hill
    seg((232, Y + 34, 236), (240, Y + 34, 228))
    seg((240, Y + 34, 228), (240, Y + 3, 190))          # first drop
    loop_c = (240, Y + 14, 176)
    seg((240, Y + 3, 190), (240, Y + 3, 176))
    for i in range(72):                                 # vertical loop (in the y-z plane, drifting sideways)
        a = -math.pi / 2 + i / 72 * math.tau
        pts.append((loop_c[0] - i / 72 * 4, loop_c[1] + 11 * math.sin(a), loop_c[2] - 11 * math.cos(a)))
    seg((236, Y + 3, 176), (236, Y + 3, 150))
    for i in range(140):                                # helix
        a = i / 140 * math.tau * 1.5
        pts.append((214 + 18 * math.cos(a), Y + 4 + 10 * (1 - i / 140) + 2, 140 + 18 * math.sin(a)))
    seg((223, Y + 6, 155), (208, st + 6, 200))
    seg((208, st + 6, 200), (170, st + 3, 214))
    seg((170, st + 3, 214), (150, st, 236))
    prev = None
    for i, (x, y, z) in enumerate(pts):
        xi, yi, zi = round(x), round(y), round(z)
        if prev:
            dx, dz = xi - prev[0], zi - prev[2]
            sx, sz = (0, 1) if abs(dx) >= abs(dz) else (1, 0)
        else:
            sx, sz = 0, 1
        for s in (-1, 1):
            if prev:
                # continuous rails: join each sample to the last one so steep drops have no gaps
                line(g, (prev[0] + sx * s, prev[1], prev[2] + sz * s), (xi + sx * s, yi, zi + sz * s), "red_concrete")
            else:
                g.set(xi + sx * s, yi, zi + sz * s, "red_concrete")
        if i % 2 == 0:
            g.set(xi, yi - 1, zi, "gray_concrete")
        if i % 7 == 0 and yi - 2 > Y:
            in_loop = abs(xi - loop_c[0]) < 6 and abs(zi - loop_c[2]) < 13 and yi > Y + 5
            if not in_loop:
                g.fill(xi, Y, zi, xi, yi - 2, zi, "light_gray_concrete" if i % 14 == 0 else "iron_bars")
        prev = (xi, yi, zi)
    # station shed
    g.fill(150, Y, 232, 192, Y + 3, 240, "smooth_stone")
    g.fill(150, Y + 4, 232, 192, Y + 4, 233, "air")
    g.fill(148, Y + 9, 230, 194, Y + 9, 242, "red_terracotta")
    for x in range(150, 194, 6):
        for z in (231, 241):
            g.fill(x, Y + 4, z, x, Y + 8, z, "white_concrete")
    # a stalled train of three cars on the lift hill
    for k in range(3):
        x = 200 + k * 4
        y = st + round((x - 190) / 42 * (Y + 34 - st)) + 1
        g.fill(x, y, 235, x + 2, y + 1, 237, "orange_concrete")
        g.fill(x + 1, y + 1, 236, x + 1, y + 1, 236, "air")
    path(g, 150, 214, 160, 230, rng)
    sign2(g, 158, Y + 1, 229, "ジェットコースター", "Roller Coaster")
    g.mark("roller_coaster", 156, Y, 222)


# ------------------------------------------------------------------------------------------------- carousel
def carousel(g, rng):
    cx, cz = 62, 92
    path(g, cx + 12, cz - 3, 102, cz + 3, rng)
    disc(g, cx, G, cz, 13, "polished_andesite")
    disc(g, cx, Y, cz, 11, "smooth_quartz_slab")
    disc(g, cx, Y, cz, 11, "gold_block", 10.3)
    g.fill(cx - 2, Y, cz - 2, cx + 2, Y + 7, cz + 2, "light_blue_stained_glass")
    g.fill(cx - 1, Y, cz - 1, cx + 1, Y + 7, cz + 1, "gold_block")
    # striped cone canopy
    for i in range(7):
        r = 12 - i * 1.7
        for x in range(cx - 13, cx + 14):
            for z in range(cz - 13, cz + 14):
                d = math.hypot(x - cx, z - cz)
                if r - 1.7 < d <= r:
                    stripe = int((math.degrees(math.atan2(z - cz, x - cx)) + 360) // 22.5) % 2
                    g.set(x, Y + 8 + i, z, "red_wool" if stripe else "white_wool")
    g.set(cx, Y + 15, cz, "gold_block")
    g.set(cx, Y + 16, cz, "lightning_rod")
    for a in range(0, 360, 15):
        x = int(round(cx + 11.6 * math.cos(math.radians(a))))
        z = int(round(cz + 11.6 * math.sin(math.radians(a))))
        if rng.random() < 0.3:
            g.set(x, Y + 7, z, "lantern", hanging="true")
        else:
            g.set(x, Y + 7, z, "gold_block")
    # horses on brass poles in two rings
    for ring, count in ((8.0, 12), (5.0, 8)):
        for k in range(count):
            a = k / count * math.tau
            x, z = int(round(cx + ring * math.cos(a))), int(round(cz + ring * math.sin(a)))
            g.fill(x, Y + 1, z, x, Y + 7, z, "chain", axis="y")
            g.set(x, Y + 2 + (k % 2), z, "white_terracotta" if k % 3 else "pink_terracotta")
            hx, hz = int(round(cx + ring * math.cos(a + 0.14))), int(round(cz + ring * math.sin(a + 0.14)))
            g.set(hx, Y + 3 + (k % 2), hz, "quartz_stairs", facing="north")
    sign2(g, cx + 12, Y, cz + 4, "メリーゴーランド", "Carousel")
    g.mark("carousel", cx + 14, Y, cz)


# ------------------------------------------------------------------------------------------------- mirror house
def mirror_house(g, rng):
    x1, z1, x2, z2 = 34, 150, 70, 178
    path(g, 50, 128, 56, 150, rng)
    g.fill(x1, Y, z1, x2, Y + 9, z2, "blue_terracotta")
    g.fill(x1 + 1, Y, z1 + 1, x2 - 1, Y + 8, z2 - 1, "air")
    g.fill(x1, G, z1, x2, G, z2, "polished_deepslate")
    g.fill(x1, Y + 9, z1, x2, Y + 9, z2, "dark_prismarine")
    # facade: columns, a pediment and a wide entrance
    for x in range(x1, x2 + 1, 4):
        g.fill(x, Y, z1 - 1, x, Y + 9, z1 - 1, "quartz_pillar", axis="y")
    g.fill(x1, Y + 10, z1 - 1, x2, Y + 11, z1 - 1, "white_concrete")
    g.fill(50, Y, z1, 54, Y + 4, z1, "air")
    # the maze: glass and tinted glass walls on a grid, with a clear lane to the echo
    for gx in range(x1 + 3, x2 - 1, 3):
        for gz in range(z1 + 3, z2 - 1, 3):
            if rng.random() < 0.62:
                vertical = rng.random() < 0.5
                mat = "light_blue_stained_glass" if rng.random() < 0.7 else "tinted_glass"
                if vertical:
                    g.fill(gx, Y, gz, gx, Y + 4, gz + 2, mat)
                else:
                    g.fill(gx, Y, gz, gx + 2, Y + 4, gz, mat)
    g.fill(51, Y, z1 + 1, 53, Y + 4, z2 - 6, "air")
    for x in range(x1 + 2, x2 - 1, 5):
        for z in range(z1 + 2, z2 - 1, 5):
            g.set(x, Y + 8, z, "sea_lantern" if rng.random() < 0.6 else "dark_prismarine")
    g.set(52, Y, z2 - 4, "grailwar:mirror_marker", facing="north")
    sign2(g, 50, Y + 5, z1 - 2, "ミラーハウス", "Mirror House", "north")
    g.mark("mirror_house", 52, Y, z1 - 4)
    g.mark("mirror_echo", 52, Y, z2 - 4)


# ------------------------------------------------------------------------------------------------- haunted house
def haunted_house(g, rng):
    x1, z1, x2, z2 = 30, 28, 64, 54
    path(g, 64, 38, 100, 44, rng)
    for storey in range(3):
        y = Y + storey * 5
        g.fill(x1, y, z1, x2, y + 4, z2, "dark_oak_planks" if storey else "deepslate_bricks")
        g.fill(x1 + 1, y, z1 + 1, x2 - 1, y + 3, z2 - 1, "air")
        for x in range(x1 + 2, x2 - 1, 4):
            for z in (z1, z2):
                g.set(x, y + 2, z, "glass_pane" if rng.random() < 0.5 else "air")
        for z in range(z1 + 2, z2 - 1, 4):
            g.set(x2, y + 2, z, "glass_pane" if rng.random() < 0.5 else "air")
        g.fill(x1 + 1, y + 4, z1 + 1, x2 - 1, y + 4, z2 - 1, "dark_oak_planks")
    # steep gables and a crooked tower
    for i in range(9):
        g.fill(x1 - 1 + i, Y + 15 + i, z1 - 1, x2 + 1 - i, Y + 15 + i, z2 + 1, "deepslate_tiles")
        if x1 - 1 + i >= x2 + 1 - i:
            break
    g.fill(x2 - 6, Y, z1 - 4, x2 - 1, Y + 26, z1 + 1, "deepslate_bricks")
    for i, r in enumerate((3.6, 2.8, 2.0, 1.2, 0.5)):
        disc(g, x2 - 3.5, Y + 27 + i * 2, z1 - 1.5, r, "deepslate_tiles")
        disc(g, x2 - 3.5, Y + 28 + i * 2, z1 - 1.5, r - 0.4, "deepslate_tiles")
    for _ in range(80):
        x, y, z = rng.randint(x1 + 1, x2 - 1), rng.randint(Y, Y + 13), rng.randint(z1 + 1, z2 - 1)
        if g.name(x, y, z) == "minecraft:air":
            g.set(x, y, z, "cobweb")
    for x, z in ((x2 + 2, z1 + 4), (x2 + 2, z2 - 4)):
        g.set(x, Y, z, "jack_o_lantern" if rng.random() < 0.5 else "carved_pumpkin", facing="east")
    g.fill(x2, Y, 39, x2, Y + 3, 43, "air")
    sign2(g, x2 + 1, Y + 4, 41, "おばけ屋敷", "Haunted House", "east")
    g.mark("haunted_house", x2 + 4, Y, 41)


# ------------------------------------------------------------------------------------------------- drop tower and teacups
def drop_tower(g, rng):
    cx, cz = 196, 150
    path(g, 150, cz - 2, cx - 5, cz + 2, rng)
    disc(g, cx, G, cz, 7, "polished_andesite")
    g.fill(cx - 1, Y, cz - 1, cx + 1, Y + 48, cz + 1, "white_concrete")
    g.fill(cx, Y, cz, cx, Y + 48, cz, "iron_block")
    for y in range(Y + 4, Y + 48, 6):
        g.set(cx - 2, y, cz, "red_concrete")
        g.set(cx + 2, y, cz, "red_concrete")
    disc(g, cx, Y + 49, cz, 3.2, "red_concrete")
    disc(g, cx, Y + 50, cz, 2.2, "white_concrete")
    g.set(cx, Y + 51, cz, "lightning_rod")
    # the seat ring stuck halfway up
    disc(g, cx, Y + 24, cz, 3.4, "yellow_concrete", 1.6)
    disc(g, cx, Y + 25, cz, 3.4, "black_concrete", 2.6)
    sign2(g, cx - 6, Y, cz + 3, "フリーフォール", "Drop Tower")
    g.mark("drop_tower", cx - 9, Y, cz)


def teacups(g, rng):
    cx, cz = 128, 160
    path(g, cx - 2, 118, cx + 2, cz - 10, rng)
    disc(g, cx, G, cz, 11, "pink_terracotta")
    disc(g, cx, G, cz, 11, "white_terracotta", 9.6)
    colours = ["light_blue", "pink", "yellow", "lime", "purple", "orange"]
    for k in range(6):
        a = k / 6 * math.tau
        x, z = cx + 6.2 * math.cos(a), cz + 6.2 * math.sin(a)
        c = colours[k]
        disc(g, x, Y, z, 1.9, f"{c}_terracotta")
        disc(g, x, Y + 1, z, 2.2, f"{c}_terracotta", 1.2)
        g.set(round(x), Y + 1, round(z), "dark_oak_stairs", facing="north")
    g.fill(cx - 1, Y, cz - 1, cx + 1, Y + 1, cz + 1, "white_concrete")
    disc(g, cx, Y + 2, cz, 2.4, "white_concrete")
    sign2(g, cx + 3, Y, cz - 10, "コーヒーカップ", "Teacups")
    g.mark("teacups", cx, Y, cz - 13)


# ------------------------------------------------------------------------------------------------- main paths and planting
def walks(g, rng):
    path(g, 102, 89, 154, 95, rng)       # plaza east
    path(g, 102, 89, 74, 95, rng)        # plaza west
    path(g, 125, 60, 131, 120, rng)      # gate - plaza - teacups
    path(g, 98, 118, 158, 124, rng)
    path(g, 50, 118, 104, 124, rng)
    path(g, 150, 60, 156, 240, rng)      # east walk
    path(g, 98, 40, 104, 124, rng)       # west walk
    for x in range(20, 236, 12):
        for z in (36, 120, 200):
            if g.name(x, G, z) == "minecraft:grass_block":
                lamp(g, x, z + 4, rng)
    for _ in range(140):
        x, z = rng.randint(8, W - 9), rng.randint(8, D - 9)
        if all(g.name(x + dx, G, z + dz) == "minecraft:grass_block" and g.name(x + dx, Y + 1, z + dz) in ("minecraft:air", None)
               for dx in (-3, 0, 3) for dz in (-3, 0, 3)):
            tree(g, x, z, rng, rng.choice(["oak", "oak", "birch", "dark_oak"]))


def build():
    rng = Random(SEED)
    g = Grid("misaki_park", W, D, H, G, SEED)
    grounds(g, rng)
    walks(g, rng)
    gate(g, rng)
    plaza(g, rng)
    ferris_wheel(g, rng)
    coaster(g, rng)
    carousel(g, rng)
    mirror_house(g, rng)
    haunted_house(g, rng)
    drop_tower(g, rng)
    teacups(g, rng)
    return g


if __name__ == "__main__":
    args = sys.argv[1:]
    park = build()
    if "--preview" in args:
        from gen_cities import preview
        out = args[args.index("--preview") + 1]
        preview(park, out)
        print("preview", out)
    if "--no-write" not in args:
        manifest = park.write("misaki_park", {"name": "misaki_park"})
        print("tiles", len(manifest["tiles"]), "size", manifest["size"], "palette", len(park.pal))
