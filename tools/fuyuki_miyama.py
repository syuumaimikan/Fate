"""Miyama (west bank): samurai-style residence, two Western mansions, the academy, the shopping arcade and
residential blocks. Original designs at roughly 1 block = 1 m."""
import math
from random import Random

from citylib import (AIR, VOID, View, bench, box_walls, bush, car, conifer, corner_posts, door, flat_roof, full,
                     gable, hedge, hip, interior_lights, irimoya, lamp_post, leaf, light, log, pine, pyramid, sakura,
                     slab, slabs, stair, stairs, stone_lantern, tree, vending, windows)
from fuyuki_houses import (apartment, fill_lots, garden_lot, jhouse, kids_park, konbini, parking_lot, shophouse,
                           shrine, subdivide)

G = 10
Y = G + 1


# ======================================================================================== residence
def emiya_residence(g):
    """Large samurai-style residence: plastered wall, roofed gate, main house with veranda, dojo,
    storehouse and a pond garden."""
    rng = Random(1)
    x1, z1, x2, z2 = 18, 472, 111, 561
    g.fill(0, G, 468, 119, G, 575, "grass_block")
    g.fill(x1 + 1, G, z1 + 1, x2 - 1, G, z2 - 1, "moss_block")
    g.fill(x1 + 1, G, z1 + 1, x2 - 1, G, 487, "gravel")
    # ---- boundary wall with tiled coping
    for (a, b, c, d) in ((x1, z1, x2, z1), (x1, z2, x2, z2), (x1, z1, x1, z2), (x2, z1, x2, z2)):
        g.fill(a, Y, b, c, Y, d, "stone_bricks")
        g.fill(a, Y + 1, b, c, Y + 2, d, "white_concrete")
        slabs(g, a, Y + 3, b, c, d, "deepslate_tile")
    for x in range(x1, x2 + 1):
        stair(g, x, Y + 2, z1 - 1, "deepslate_tile", "south", "top")
        stair(g, x, Y + 2, z1 + 1, "deepslate_tile", "north", "top")
        stair(g, x, Y + 2, z2 - 1, "deepslate_tile", "south", "top")
        stair(g, x, Y + 2, z2 + 1, "deepslate_tile", "north", "top")
    for z in range(z1, z2 + 1):
        stair(g, x1 - 1, Y + 2, z, "deepslate_tile", "east", "top")
        stair(g, x1 + 1, Y + 2, z, "deepslate_tile", "west", "top")
        stair(g, x2 - 1, Y + 2, z, "deepslate_tile", "east", "top")
        stair(g, x2 + 1, Y + 2, z, "deepslate_tile", "west", "top")
    for x in range(x1, x2 + 1, 6):
        for z in (z1, z2):
            g.fill(x, Y, z, x, Y + 2, z, "dark_oak_log", axis="y")
    for z in range(z1, z2 + 1, 6):
        for x in (x1, x2):
            g.fill(x, Y, z, x, Y + 2, z, "dark_oak_log", axis="y")
    # ---- roofed gate on the north wall
    gx1, gx2 = 55, 65
    g.fill(gx1 + 1, Y, z1 - 1, gx2 - 1, Y + 3, z1 + 1, VOID)
    g.fill(gx1 + 1, G, z1 - 2, gx2 - 1, G, z1 + 2, "stone_bricks")
    for x in (gx1, gx2):
        g.fill(x, Y, z1 - 1, x, Y + 5, z1 + 1, "dark_oak_log", axis="y")
    g.fill(gx1, Y + 5, z1 - 1, gx2, Y + 5, z1 + 1, "dark_oak_log", axis="x")
    g.fill(gx1 + 1, Y + 6, z1 - 1, gx2 - 1, Y + 6, z1 + 1, "dark_oak_planks")
    gable(g, gx1, z1 - 1, gx2, z1 + 1, Y + 6, "deepslate_tile", "x", 1, "dark_oak_planks")
    for x in (gx1 + 1, gx2 - 1):
        g.fill(x, Y, z1 + 1, x, Y + 3, z1 + 1, "dark_oak_planks")
    g.sign(gx1 - 1, Y + 2, z1 - 2, ["衛宮邸", "Emiya Residence"], facing="north")
    g.mark("emiya_residence", 60, Y, z1 - 4)
    # approach of square stepping stones
    for z in range(z1 + 2, 488, 2):
        g.fill(59, G, z, 61, G, z, "smooth_stone")
    pine(g, 50, 478, Y, Random(5))
    pine(g, 72, 480, Y, Random(6))
    # ---- main house: raised floor, plaster and timber, shoji to the garden
    hx1, hz1, hx2, hz2 = 30, 488, 86, 509
    wx1, wz1, wx2, wz2 = 30, 510, 48, 530

    def house_box(a1, b1, a2, b2, garden_side):
        g.fill(a1, G, b1, a2, G, b2, "stone_bricks")
        g.fill(a1, Y, b1, a2, Y, b2, "stone_bricks")
        g.fill(a1 + 1, Y, b1 + 1, a2 - 1, Y, b2 - 1, "bamboo_mosaic")
        box_walls(g, a1, b1, a2, b2, Y + 1, Y + 4, "white_concrete")
        g.fill(a1, Y + 1, b1, a2, Y + 1, b1, "spruce_planks")
        g.fill(a1, Y + 1, b2, a2, Y + 1, b2, "spruce_planks")
        g.fill(a1, Y + 1, b1, a1, Y + 1, b2, "spruce_planks")
        g.fill(a2, Y + 1, b1, a2, Y + 1, b2, "spruce_planks")
        for x in range(a1, a2 + 1, 4):
            for z in (b1, b2):
                g.fill(x, Y + 1, z, x, Y + 4, z, "dark_oak_log", axis="y")
        for z in range(b1, b2 + 1, 4):
            for x in (a1, a2):
                g.fill(x, Y + 1, z, x, Y + 4, z, "dark_oak_log", axis="y")
        g.fill(a1, Y + 5, b1, a2, Y + 5, b2, "dark_oak_planks")
        windows(g, a1, b1, a2, b2, Y + 2, 2, "white_stained_glass_pane", 4, 2, 1, "nsew")
        if garden_side == "s":
            for x in range(a1 + 1, a2):
                if (x - a1) % 4:
                    g.fill(x, Y + 1, b2, x, Y + 3, b2, "white_stained_glass_pane")
        if garden_side == "e":
            for z in range(b1 + 1, b2):
                if (z - b1) % 4:
                    g.fill(a2, Y + 1, z, a2, Y + 3, z, "white_stained_glass_pane")
        interior_lights(g, a1, b1, a2, b2, Y + 4, 6, 13)

    house_box(hx1, hz1, hx2, hz2, "s")
    house_box(wx1, wz1, wx2, wz2, "e")
    g.fill(wx1 + 1, Y + 1, wz1, wx2 - 1, Y + 4, wz1, VOID)
    g.fill(wx1 + 1, Y, wz1, wx2 - 1, Y, wz1, "bamboo_mosaic")
    # corridor and rooms
    g.fill(hx1 + 1, Y, hz1 + 1, hx2 - 1, Y, hz1 + 3, "spruce_planks")
    for x in range(hx1 + 1, hx2):
        if x % 5:
            g.fill(x, Y + 1, hz1 + 4, x, Y + 3, hz1 + 4, "white_stained_glass_pane")
        else:
            g.fill(x, Y + 1, hz1 + 4, x, Y + 4, hz1 + 4, "spruce_planks")
    for x in (42, 54, 66, 76):
        g.fill(x, Y + 1, hz1 + 5, x, Y + 4, hz2 - 1, "white_wool")
        g.fill(x, Y + 1, hz1 + 9, x, Y + 2, hz1 + 10, VOID)
    for x in (44, 45, 60, 61, 70):
        g.fill(x, Y + 1, hz1 + 4, x, Y + 2, hz1 + 4, VOID)
    # living room: low table, cushions and a television
    g.fill(58, Y + 1, 498, 62, Y + 1, 500, "spruce_slab", type="bottom", waterlogged="false")
    for x, z in ((57, 499), (63, 499), (60, 497), (60, 501)):
        g.set(x, Y + 1, z, "red_carpet")
    g.fill(58, Y + 1, 506, 62, Y + 1, 506, "spruce_slab", type="bottom", waterlogged="false")
    g.fill(59, Y + 2, 506, 61, Y + 3, 506, "black_concrete")
    # kitchen
    g.fill(77, Y, hz1 + 5, hx2 - 1, Y, hz2 - 1, "spruce_planks")
    for x in range(77, hx2):
        g.set(x, Y + 1, hz1 + 5, ("smooth_stone", "smoker", "cauldron", "barrel", "smooth_stone", "iron_block")[x % 6]
              if x % 6 not in (1, 3) else ("smoker" if x % 6 == 1 else "barrel"),
              **({"facing": "south", "lit": "false"} if x % 6 == 1 else ({"facing": "up", "open": "false"} if x % 6 == 3 else {})))
    g.fill(hx2 - 1, Y + 1, hz2 - 3, hx2 - 1, Y + 2, hz2 - 3, "iron_block")
    g.fill(79, Y + 1, 502, 82, Y + 1, 504, "spruce_planks")
    # genkan porch on the north side
    g.fill(57, G, 484, 63, G, 487, "stone_bricks")
    g.fill(57, Y, 484, 63, Y, 487, "smooth_stone")
    for x in (57, 63):
        g.fill(x, Y + 1, 484, x, Y + 4, 487, "white_concrete")
        g.fill(x, Y + 1, 484, x, Y + 4, 484, "dark_oak_log", axis="y")
    g.fill(58, Y + 1, 484, 62, Y + 3, 484, "white_stained_glass_pane")
    g.fill(59, Y + 1, 484, 61, Y + 2, 484, VOID)
    g.fill(58, Y + 1, hz1, 62, Y + 2, hz1, VOID)
    gable(g, 57, 484, 63, 487, Y + 5, "deepslate_tile", "z", 1, "white_concrete")
    # veranda along the garden with eaves posts and stepping stones
    g.fill(hx1 + 19, Y, hz2 + 1, hx2, Y, hz2 + 2, "stripped_spruce_wood", axis="x")
    g.fill(wx2 + 1, Y, wz1, wx2 + 2, Y, wz2, "stripped_spruce_wood", axis="z")
    for x in range(hx1 + 20, hx2 + 1, 4):
        g.fill(x, Y + 1, hz2 + 2, x, Y + 4, hz2 + 2, "dark_oak_fence")
    for z in range(wz1 + 2, wz2 + 1, 4):
        g.fill(wx2 + 2, Y + 1, z, wx2 + 2, Y + 4, z, "dark_oak_fence")
    for x in range(hx1 + 22, hx2, 7):
        slab(g, x, Y, hz2 + 3, "smooth_stone")
    irimoya(g, hx1, hz1, hx2, hz2, Y + 6, "deepslate_tile", over=3, hip_levels=3)
    irimoya(g, wx1, wz1, wx2, wz2, Y + 6, "deepslate_tile", over=3, hip_levels=3)
    # ---- dojo, joined by a roofed corridor
    dx1, dz1, dx2, dz2 = 70, 528, 96, 548
    g.fill(dx1, G, dz1, dx2, G, dz2, "stone_bricks")
    g.fill(dx1, Y, dz1, dx2, Y, dz2, "stone_bricks")
    g.fill(dx1 + 1, Y, dz1 + 1, dx2 - 1, Y, dz2 - 1, "oak_planks")
    box_walls(g, dx1, dz1, dx2, dz2, Y + 1, Y + 6, "white_concrete")
    box_walls(g, dx1, dz1, dx2, dz2, Y + 1, Y + 2, "dark_oak_planks")
    for x in range(dx1, dx2 + 1, 4):
        for z in (dz1, dz2):
            g.fill(x, Y + 1, z, x, Y + 6, z, "dark_oak_log", axis="y")
    for z in range(dz1, dz2 + 1, 4):
        for x in (dx1, dx2):
            g.fill(x, Y + 1, z, x, Y + 6, z, "dark_oak_log", axis="y")
    windows(g, dx1, dz1, dx2, dz2, Y + 4, 1, "glass_pane", 2, 1, 1, "nsew")
    g.fill(dx1, Y + 1, 537, dx1, Y + 3, 539, VOID)
    stairs(g, dx1 - 1, Y, 537, dx1 - 1, 539, "oak", "east")
    g.fill(dx1 + 1, Y + 7, dz1 + 1, dx2 - 1, Y + 7, dz2 - 1, "dark_oak_planks")
    g.fill(80, Y + 4, dz1 + 1, 86, Y + 4, dz1 + 1, "spruce_slab", type="top", waterlogged="false")
    for x in (81, 83, 85):
        g.set(x, Y + 5, dz1 + 1, "candle", candles="2", lit="true", waterlogged="false")
    for z in range(dz1 + 3, dz2 - 1, 4):
        g.set(dx2 - 1, Y + 3, z, "spruce_trapdoor", facing="west", half="top", open="true", powered="false",
              waterlogged="false")
    interior_lights(g, dx1, dz1, dx2, dz2, Y + 6, 6, 14)
    irimoya(g, dx1, dz1, dx2, dz2, Y + 8, "deepslate_tile", over=2, hip_levels=3)
    g.fill(79, Y, hz2 + 1, 81, Y, dz1 - 1, "spruce_planks")
    for z in range(hz2 + 3, dz1, 3):
        for x in (79, 81):
            g.fill(x, Y + 1, z, x, Y + 4, z, "dark_oak_fence")
    gable(g, 79, hz2 + 3, 81, dz1 - 1, Y + 5, "deepslate_tile", "z", 1)
    # ---- storehouse: black diamond-lattice base, white walls, heavy tiled roof
    sx1, sz1, sx2, sz2 = 94, 480, 103, 494
    g.fill(sx1, G, sz1, sx2, G, sz2, "stone_bricks")
    for y in range(Y, Y + 9):
        for x in range(sx1, sx2 + 1):
            for z in range(sz1, sz2 + 1):
                if x in (sx1, sx2) or z in (sz1, sz2):
                    if y <= Y + 2:
                        u = x + z
                        lattice = (u + y) % 4 == 0 or (u - y) % 4 == 0
                        g.set(x, y, z, "white_concrete" if lattice else "black_concrete")
                    else:
                        g.set(x, y, z, "white_concrete")
    g.fill(sx1 + 1, Y, sz1 + 1, sx2 - 1, Y, sz2 - 1, "spruce_planks")
    g.fill(sx1 + 1, Y + 5, sz1 + 1, sx2 - 1, Y + 5, sz1 + 7, "spruce_planks")
    g.fill(sx2 - 1, Y + 1, sz1 + 8, sx2 - 1, Y + 5, sz1 + 8, "ladder", facing="north", waterlogged="false")
    for z in (sz1 + 4, sz1 + 10):
        for x in (sx1, sx2):
            g.set(x, Y + 6, z, "iron_bars")
    g.fill(98, Y + 1, sz2, 99, Y + 2, sz2, VOID)
    door(g, 98, Y + 1, sz2, "iron", "north", "left")
    door(g, 99, Y + 1, sz2, "iron", "north", "right")
    stairs(g, 97, Y, sz2 + 1, 100, sz2 + 1, "stone_brick", "north")
    for x, z, block in ((sx1 + 1, sz1 + 1, "chest"), (sx1 + 2, sz1 + 1, "barrel"), (sx2 - 1, sz1 + 1, "barrel"),
                        (sx1 + 1, sz1 + 3, "crafting_table"), (sx1 + 1, sz1 + 5, "anvil"), (sx2 - 1, sz2 - 2, "chest")):
        props = {"facing": "south", "type": "single", "waterlogged": "false"} if block == "chest" else (
            {"facing": "up", "open": "false"} if block == "barrel" else ({"facing": "north"} if block == "anvil" else {}))
        g.set(x, Y + 1, z, block, **props)
    g.set(98, Y + 1, 487, "grailwar:leyline_anchor")
    g.mark("leyline_emiya", 98, Y + 1, 487)
    light(g, 98, Y + 4, 490, 12)
    g.fill(sx1, Y + 9, sz1, sx2, Y + 9, sz2, "white_concrete")
    gable(g, sx1, sz1, sx2, sz2, Y + 10, "deepslate_tile", "z", 1, "white_concrete")
    # ---- pond garden
    for x in range(48, 74):
        for z in range(514, 552):
            d = ((x - 61) / 10.5) ** 2 + ((z - 532) / 12.5) ** 2 + 0.18 * math.sin(x * 0.7) * math.cos(z * 0.5)
            if d < 1:
                g.set(x, G, z, "water", level=0)
                g.set(x, G - 1, z, "water", level=0)
                g.set(x, G - 2, z, "mud" if d < 0.7 else "gravel")
                if rng.random() < 0.05:
                    g.set(x, Y, z, "lily_pad")
            elif d < 1.3:
                g.set(x, G, z, rng.choice(("mossy_cobblestone", "andesite", "stone", "moss_block")))
                if rng.random() < 0.18:
                    g.set(x, Y, z, rng.choice(("mossy_cobblestone", "andesite", "cobblestone")))
    for z in range(519, 547, 3):
        x = 61 + round(3 * math.sin(z * 0.4))
        g.set(x, G, z, "smooth_stone")
    g.fill(55, G, 531, 67, G, 532, "stone_bricks")
    g.fill(55, Y, 531, 67, Y, 532, "stone_brick_slab", type="bottom", waterlogged="false")
    for x, z in ((48, 518), (74, 520), (50, 548), (72, 550), (64, 556)):
        pine(g, x, z, Y, Random(x * 3 + z))
    for x, z in ((53, 516), (70, 545), (46, 540)):
        stone_lantern(g, x, z, Y)
    for x, z in ((76, 516), (44, 552)):
        g.fill(x, Y, z, x, Y + 3, z, "dark_oak_log", axis="y")
        for ddx in range(-2, 3):
            for ddz in range(-2, 3):
                for ddy in range(-1, 2):
                    if ddx * ddx + ddz * ddz + 2 * ddy * ddy <= 6 and rng.random() < 0.85:
                        g.set(x + ddx, Y + 4 + ddy, z + ddz, "nether_wart_block")
    for x in range(x1 + 2, x1 + 8):
        for z in range(512, z2 - 1):
            if rng.random() < 0.35:
                h = rng.randint(8, 13)
                g.fill(x, Y, z, x, Y + h - 2, z, "bamboo", age="1", leaves="none", stage="0")
                g.set(x, Y + h - 1, z, "bamboo", age="1", leaves="small", stage="0")
                g.set(x, Y + h, z, "bamboo", age="1", leaves="large", stage="1")
    # vegetable patch
    for x in range(26, 46):
        for z in range(540, 558):
            if x % 3 == 0:
                g.set(x, G, z, "dirt_path")
            else:
                g.set(x, G, z, "farmland", moisture="7")
                crop = ("carrots", "potatoes", "wheat", "beetroots")[(x // 3) % 4]
                g.set(x, Y, z, crop, age="3" if crop == "beetroots" else "7")
    g.reserved.append((0, 468, 119, 575))


# ========================================================================================= mansions
def mansion(v, rng, style):
    """Western two-storey mansion with a pedimented centre pavilion and portico. The facade has sills, hood
    mouldings, shutters, a band course between the storeys, a cornice under the eaves and dormers in the roof;
    inside, every room is furnished: a stair hall with an imperial staircase and a chandelier, a drawing room by the
    fireplace, a dining room, a kitchen and a library below, bedrooms, a study, a bathroom and a sitting room that
    opens onto the portico's balcony above."""
    w, d, y = v.w, v.d, v.y
    wall, trim, roof, base = style["wall"], style["trim"], style["roof"], style["base"]
    glass = style.get("glass", "glass_pane")
    floor = style.get("floor", "dark_oak_planks")
    wood = style.get("wood", style.get("door", "dark_oak"))
    detail = style.get("detail", style.get("step", "stone_brick"))
    shutter = style.get("shutter")
    runner = style.get("carpet", "red_carpet")
    rug, rug_edge = style.get("rug", ("brown_carpet", "black_carpet"))
    tower = bool(style.get("tower"))
    tiles = style.get("tiles", ("polished_diorite", "polished_deepslate"))
    bed = style.get("bed", "red")
    bw, bd = min(45, w - 10), min(20, d - 30)
    bu1 = (w - bw) // 2
    bu2 = bu1 + bw - 1
    bv1 = 6
    bv2 = bv1 + bd - 1
    cu = (bu1 + bu2) // 2
    pu1, pu2 = cu - 6, cu + 6
    wl, wr = bu1 + 9, bu2 - 9
    inner = pu1 - wl > 3

    def sw(name, **p):
        return dict(p, waterlogged="false")

    def chair(u, yy, vv, facing):
        v.set(u, yy, vv, f"{wood}_stairs", **sw({}, facing=facing, half="bottom", shape="straight"))

    def table_top(u, yy, vv):
        v.set(u, yy, vv, f"{wood}_slab", type="top", waterlogged="false")

    def candle(u, yy, vv, n=3):
        v.set(u, yy, vv, "candle", candles=str(n), lit="true", waterlogged="false")

    def lamp(u, yy_ceiling, vv, drop=1):
        """A lantern hanging on a chain from the ceiling block at yy_ceiling."""
        for k in range(drop):
            v.set(u, yy_ceiling - 1 - k, vv, "chain", axis="y", waterlogged="false")
        v.set(u, yy_ceiling - 1 - drop, vv, "lantern", hanging="true", waterlogged="false")

    def chandelier(u, yy_ceiling, vv, drop=2, arm=2):
        for k in range(drop):
            v.set(u, yy_ceiling - 1 - k, vv, "chain", axis="y", waterlogged="false")
        hub = yy_ceiling - 1 - drop
        v.set(u, hub, vv, f"{wood}_fence", waterlogged="false")
        for du, dv in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for k in range(1, arm + 1):
                v.set(u + du * k, hub, vv + dv * k, f"{wood}_fence", waterlogged="false")
            v.set(u + du * arm, hub - 1, vv + dv * arm, "lantern", hanging="true", waterlogged="false")
        v.set(u, hub - 1, vv, "lantern", hanging="true", waterlogged="false")

    def rug_at(u1, v1, u2, v2, yy, colour=None, edge=None):
        colour, edge = colour or rug, edge or rug_edge
        for u in range(u1, u2 + 1):
            for vv in range(v1, v2 + 1):
                v.set(u, yy, vv, edge if u in (u1, u2) or vv in (v1, v2) else colour)

    def windows_on(side, a1, a2):
        """The window columns the shell cuts into one wall, as (start, start + 1) pairs."""
        return [(a, a + 1) for a in range(a1 + 2, a2 - 1, 4)]

    def glazed(side, a):
        if side in "ns":
            return any(p <= a <= q for p, q in windows_on(side, bu1, bu2))
        return any(p <= a <= q for p, q in windows_on(side, bv1, bv2))

    # ------------------------------------------------------------------------------------------- the shell
    v.fill(bu1, y, bv1, bu2, y, bv2 + 4, base)
    v.fill(bu1 + 1, y, bv1 + 1, bu2 - 1, y, bv2 - 1, floor)
    for f in range(2):
        b = y + 6 * f
        box_walls(v, bu1, bv1, bu2, bv2, b + 1, b + 5, wall)
        box_walls(v, pu1, bv2, pu2, bv2 + 3, b + 1, b + 5, wall)
        if f == 0:
            v.fill(pu1 + 1, b + 1, bv2, pu2 - 1, b + 5, bv2, VOID)
            box_walls(v, bu1, bv1, bu2, bv2, b + 1, b + 1, base)
        corner_posts(v, bu1, bv1, bu2, bv2, b + 1, b + 6, trim)
        corner_posts(v, pu1, bv2, pu2, bv2 + 3, b + 1, b + 6, trim)
        for (a1, b1, a2, b2) in ((bu1, bv1, bu2, bv2), (pu1, bv2 + 3, pu2, bv2 + 3)):
            for u in range(a1 + 2, a2 - 1, 4):
                for vv in (b1, b2):
                    if a1 == pu1 or not (pu1 <= u <= pu2 and vv == bv2):
                        v.fill(u, b + 2, vv, u + 1, b + 4, vv, glass)
                        v.fill(u, b + 5, vv, u + 1, b + 5, vv, trim)
            for vv in range(b1 + 2, b2 - 1, 4):
                for u in (a1, a2):
                    v.fill(u, b + 2, vv, u, b + 4, vv + 1, glass)
                    v.fill(u, b + 5, vv, u, b + 5, vv + 1, trim)
        v.fill(bu1, b + 6, bv1, bu2, b + 6, bv2, trim if f else floor)
        v.fill(pu1, b + 6, bv2, pu2, b + 6, bv2 + 3, trim if f else floor)
        interior_lights(v, bu1, bv1, bu2, bv2, b + 5, 6, 13)

    # --------------------------------------------------------------------------------------- the facade
    for f in range(2):
        b = y + 6 * f
        # sills below, hood mouldings above, shutters folded back against the wall
        for side, out, face_in, face_out in (("n", bv1 - 1, "south", "north"), ("s", bv2 + 1, "north", "south")):
            for p, q in windows_on(side, bu1, bu2):
                if side == "s" and (pu1 - 1 <= p <= pu2 + 1 or pu1 - 1 <= q <= pu2 + 1):
                    continue
                v.fill(p, b + 1, out, q, b + 1, out, f"{detail}_slab", type="top", waterlogged="false")
                v.fill(p, b + 5, out, q, b + 5, out, f"{detail}_stairs", facing=face_in, half="bottom", shape="straight",
                       waterlogged="false")
                if shutter:
                    for su in (p - 1, q + 1):
                        v.fill(su, b + 2, out, su, b + 4, out, f"{shutter}_trapdoor", facing=face_out, half="bottom",
                               open="true", powered="false", waterlogged="false")
        for side, out, face_in, face_out in (("w", bu1 - 1, "east", "west"), ("e", bu2 + 1, "west", "east")):
            for p, q in windows_on(side, bv1, bv2):
                if side == "e" and tower and q >= bv2 - 5:
                    continue
                v.fill(out, b + 1, p, out, b + 1, q, f"{detail}_slab", type="top", waterlogged="false")
                v.fill(out, b + 5, p, out, b + 5, q, f"{detail}_stairs", facing=face_in, half="bottom", shape="straight",
                       waterlogged="false")
                if shutter:
                    for sv in (p - 1, q + 1):
                        v.fill(out, b + 2, sv, out, b + 4, sv, f"{shutter}_trapdoor", facing=face_out, half="bottom",
                               open="true", powered="false", waterlogged="false")
    # a band course between the storeys and a cornice under the eaves, all the way round the main block
    for yy, kind in ((y + 6, "band"), (y + 12, "cornice")):
        for u in range(bu1, bu2 + 1):
            for vv, face in ((bv1 - 1, "south"), (bv2 + 1, "north")):
                if vv == bv2 + 1 and pu1 <= u <= pu2:
                    continue
                if kind == "band":
                    v.set(u, yy, vv, f"{detail}_slab", type="top", waterlogged="false")
                else:
                    v.set(u, yy, vv, f"{detail}_stairs", facing=face, half="top", shape="straight", waterlogged="false")
        for vv in range(bv1, bv2 + 1):
            for u, face in ((bu1 - 1, "east"), (bu2 + 1, "west")):
                if u > bu2 and tower and vv >= bv2 - 4:
                    continue
                if kind == "band":
                    v.set(u, yy, vv, f"{detail}_slab", type="top", waterlogged="false")
                else:
                    v.set(u, yy, vv, f"{detail}_stairs", facing=face, half="top", shape="straight", waterlogged="false")
        for u, vv in ((bu1 - 1, bv1 - 1), (bu2 + 1, bv1 - 1), (bu1 - 1, bv2 + 1), (bu2 + 1, bv2 + 1)):
            v.set(u, yy, vv, full(detail))

    # ------------------------------------------------------------------------------------------ portico
    v.fill(pu1 + 1, y, bv2 + 4, pu2 - 1, y, bv2 + 7, base)
    for u in range(pu1 + 1, pu2, 3):
        v.fill(u, y + 1, bv2 + 7, u, y + 5, bv2 + 7, "quartz_pillar", axis="y")
    v.fill(pu1 + 1, y + 6, bv2 + 4, pu2 - 1, y + 6, bv2 + 7, trim)
    v.fill(pu1 + 1, y + 7, bv2 + 7, pu2 - 1, y + 7, bv2 + 7, style.get("rail", "diorite_wall"))
    v.fill(pu1 + 1, y + 7, bv2 + 4, pu1 + 1, y + 7, bv2 + 7, style.get("rail", "diorite_wall"))
    v.fill(pu2 - 1, y + 7, bv2 + 4, pu2 - 1, y + 7, bv2 + 7, style.get("rail", "diorite_wall"))
    v.fill(cu - 1, y + 1, bv2 + 3, cu + 1, y + 3, bv2 + 3, VOID)
    door(v, cu - 1, y + 1, bv2 + 3, wood, "north", "left")
    door(v, cu + 1, y + 1, bv2 + 3, wood, "north", "right")
    v.fill(cu, y + 1, bv2 + 3, cu, y + 3, bv2 + 3, VOID)
    v.fill(cu - 1, y + 4, bv2 + 3, cu + 1, y + 4, bv2 + 3, trim)
    v.fill(cu - 1, y + 7, bv2 + 3, cu + 1, y + 8, bv2 + 3, glass)
    stairs(v, pu1 + 2, y, bv2 + 8, pu2 - 2, bv2 + 8, style.get("step", "stone_brick"), "north")
    # lanterns under the portico, either side of the door
    for du in (-3, 3):
        v.set(cu + du, y + 5, bv2 + 5, "lantern", hanging="true", waterlogged="false")
    # a glazed door from the upstairs sitting room out onto the balcony over the portico
    door(v, cu, y + 7, bv2 + 3, wood, "south", "left")

    # ------------------------------------------------------------------------------------------- roofs
    ridge, _ = hip(v, bu1, bv1, bu2, bv2, y + 13, roof, over=1)
    v.fill(bu1, y + 12, bv1, bu2, y + 12, bv2, trim)
    gable(v, pu1, bv2 - 2, pu2, bv2 + 3, y + 12, roof, "z", 1, trim)
    v.set(cu, y + 14, bv2 + 3, glass)
    for u in (bu1 + 5, bu2 - 6):
        v.fill(u, y + 12, bv1 + 3, u + 1, ridge + 2, bv1 + 4, style.get("chimney", "bricks"))
        v.fill(u, ridge + 3, bv1 + 3, u + 1, ridge + 3, bv1 + 4, f"{detail}_slab", type="bottom", waterlogged="false")
    # dormers, front and back, each a little gabled window standing out of the slope
    rf = full(roof)
    for du, back in ((bu1 + 8, False), (bu2 - 8, False), (bu1 + 13, True), (bu2 - 13, True)):
        if pu1 - 2 <= du <= pu2 + 2 and not back:
            continue
        sgn = -1 if back else 1
        face = bv1 if back else bv2
        for k in range(0, 4):
            vv = face - sgn * k
            v.fill(du - 1, y + 14, vv, du - 1, y + 16, vv, wall)
            v.fill(du + 1, y + 14, vv, du + 1, y + 16, vv, wall)
            v.fill(du, y + 14, vv, du, y + 16, vv, AIR if k else glass)
        v.set(du, y + 16, face, wall)
        for k in range(-1, 5):
            vv = face - sgn * k
            stair(v, du - 1, y + 17, vv, roof, "east")
            stair(v, du + 1, y + 17, vv, roof, "west")
            v.set(du, y + 17, vv, rf)
            if k < 4:
                slab(v, du, y + 18, vv, roof)
    if style.get("tower"):
        tu1, tu2, tv1, tv2 = bu2 - 4, bu2 + 3, bv2 - 4, bv2 + 3
        box_walls(v, tu1, tv1, tu2, tv2, y + 1, y + 19, wall)
        corner_posts(v, tu1, tv1, tu2, tv2, y + 1, y + 19, trim)
        for b in range(y + 3, y + 19, 6):
            v.fill(tu1 + 3, b, tv2, tu1 + 4, b + 2, tv2, glass)
            v.fill(tu2, b, tv1 + 3, tu2, b + 2, tv1 + 4, glass)
        v.fill(tu1, y + 20, tv1, tu2, y + 20, tv2, trim)
        top = pyramid(v, tu1 - 1, tv1 - 1, tu2 + 1, tv2 + 1, y + 21, full(roof), 2)
        v.fill((tu1 + tu2) // 2, top, (tv1 + tv2) // 2, (tu1 + tu2) // 2, top + 2, (tv1 + tv2) // 2, "iron_bars")
        # a door from the library into the foot of the tower, and a lamp hanging in its shaft
        v.fill(tu1, y + 1, bv2 - 2, tu1, y + 2, bv2 - 2, AIR)
        door(v, tu1, y + 1, bv2 - 2, wood, "east", "left")
        lamp((tu1 + tu2) // 2, y + 20, (tv1 + tv2) // 2, 4)

    # ----------------------------------------------------------------------------- partitions and doors
    walls_at = [wl, wr] + ([pu1, pu2] if inner else [])
    for u in walls_at:
        v.fill(u, y + 1, bv1 + 1, u, y + 11, bv2 - 1, wall)
        v.fill(u, y + 6, bv1 + 1, u, y + 6, bv2 - 1, floor)
        # a wainscot along the foot of each partition
        for b in (y, y + 6):
            v.fill(u, b + 1, bv1 + 1, u, b + 1, bv2 - 1, trim)
        for b in (y, y + 6):
            v.fill(u, b + 1, bv2 - 3, u, b + 2, bv2 - 3, AIR)
            door(v, u, b + 1, bv2 - 3, wood, "east", "left")
            v.set(u, b + 3, bv2 - 3, trim)

    # ------------------------------------------------------------------- the stair hall, ground floor
    hu1, hu2 = (pu1 + 1, pu2 - 1) if inner else (wl + 1, wr - 1)
    t1, t2 = tiles
    for u in range(hu1, hu2 + 1):
        for vv in range(bv1 + 1, bv2 + 3):
            if vv >= bv2 and not (pu1 < u < pu2):
                continue
            v.set(u, y, vv, t1 if (u + vv) % 2 == 0 else t2)
    for u in range(cu - 1, cu + 2):
        for vv in range(bv1 + 10, bv2 + 3):
            v.set(u, y + 1, vv, runner)
    # the imperial staircase: a broad flight up to a landing at the back, two narrow ones turning back above it
    planks = f"{wood}_planks"
    # the landing rests on posts, open beneath
    v.fill(cu - 5, y + 3, bv1 + 1, cu + 5, y + 3, bv1 + 6, planks)
    for pu_ in (cu - 5, cu - 3, cu + 3, cu + 5):
        v.fill(pu_, y + 1, bv1 + 6, pu_, y + 2, bv1 + 6, trim)
    # the broad flight in stone, with a stepped balustrade either side
    for i, vv in enumerate((bv1 + 9, bv1 + 8, bv1 + 7)):
        stairs(v, cu - 2, y + 1 + i, vv, cu + 2, vv, detail, "north")
        if i:
            v.fill(cu - 2, y + 1, vv, cu + 2, y + i, vv, full(detail))
        for mid in (cu - 3, cu + 3):
            v.fill(mid, y + 1, vv, mid, y + 1 + i, vv, trim)
            v.set(mid, y + 2 + i, vv, f"{wood}_fence", waterlogged="false")
    for side in (-1, 1):
        a, bb = (cu - 5, cu - 4) if side < 0 else (cu + 4, cu + 5)
        mid = cu + 3 * side
        # the two return flights in wood, their undersides sloped
        for i, vv in enumerate((bv1 + 7, bv1 + 8, bv1 + 9)):
            stairs(v, a, y + 4 + i, vv, bb, vv, wood, "south")
            stairs(v, a, y + 3 + i, vv, bb, vv, wood, "north", half="top")
        # newel posts with a lamp at the foot of each flight
        v.set(mid, y + 1, bv1 + 10, f"{wood}_fence", waterlogged="false")
        v.set(mid, y + 2, bv1 + 10, "lantern", hanging="false", waterlogged="false")
    v.set(cu, y + 4, bv1 + 1, "potted_azalea_bush")
    # the upper floor opens over the hall: a gallery runs round three sides of it
    v.fill(cu - 2, y + 6, bv1 + 7, cu + 2, y + 6, bv2 - 1, AIR)
    v.fill(cu - 5, y + 6, bv1 + 7, cu - 4, y + 6, bv1 + 8, AIR)
    v.fill(cu + 4, y + 6, bv1 + 7, cu + 5, y + 6, bv1 + 8, AIR)
    v.fill(cu - 3, y + 7, bv1 + 10, cu - 3, y + 7, bv2 - 1, f"{wood}_fence", waterlogged="false")
    v.fill(cu + 3, y + 7, bv1 + 10, cu + 3, y + 7, bv2 - 1, f"{wood}_fence", waterlogged="false")
    v.fill(cu - 2, y + 7, bv1 + 6, cu + 2, y + 7, bv1 + 6, f"{wood}_fence", waterlogged="false")
    chandelier(cu, y + 12, (bv1 + 10 + bv2) // 2, drop=3, arm=2)
    for du in (-4, 4):
        v.set(cu + du, y + 1, bv2 - 1, "potted_fern" if du < 0 else "potted_azalea_bush")
    # benches along the hall's side walls
    if inner:
        for u, face in ((hu1, "west"), (hu2, "east")):
            for vv in (bv2 - 6, bv2 - 5):
                chair(u, y + 1, vv, face)

    # ------------------------------------------------------------------ west end: the drawing room
    a1, a2 = bu1 + 1, wl - 1
    rug_at(a1 + 1, bv1 + 3, a2 - 1, bv1 + 8, y + 1)
    chim = style.get("chimney", "bricks")
    v.fill(bu1 + 3, y + 1, bv1 + 1, bu1 + 6, y + 5, bv1 + 1, chim)
    v.set(bu1 + 4, y + 1, bv1 + 1, "campfire", facing="south", lit="true", signal_fire="false", waterlogged="false")
    v.set(bu1 + 5, y + 1, bv1 + 1, "campfire", facing="south", lit="true", signal_fire="false", waterlogged="false")
    v.fill(bu1 + 4, y + 2, bv1 + 1, bu1 + 5, y + 2, bv1 + 1, AIR)
    v.fill(bu1 + 3, y + 3, bv1 + 2, bu1 + 6, y + 3, bv1 + 2, f"{detail}_stairs", facing="north", half="top", shape="straight",
           waterlogged="false")
    v.fill(bu1 + 4, y, bv1 + 2, bu1 + 5, y, bv1 + 2, chim)
    v.fill(bu1 + 4, y + 1, bv1 + 2, bu1 + 5, y + 1, bv1 + 2, AIR)
    candle(bu1 + 3, y + 4, bv1 + 2, 2)
    candle(bu1 + 6, y + 4, bv1 + 2, 2)
    # a sofa facing the fire, a low table, armchairs either side
    for u in range(bu1 + 3, bu1 + 7):
        chair(u, y + 1, bv1 + 6, "south")
    v.set(bu1 + 2, y + 1, bv1 + 6, f"{wood}_trapdoor", facing="west", half="bottom", open="true", powered="false", waterlogged="false")
    v.set(bu1 + 7, y + 1, bv1 + 6, f"{wood}_trapdoor", facing="east", half="bottom", open="true", powered="false", waterlogged="false")
    for u in (bu1 + 4, bu1 + 5):
        v.set(u, y + 1, bv1 + 4, f"{wood}_trapdoor", facing="north", half="top", open="false", powered="false", waterlogged="false")
    chair(bu1 + 2, y + 1, bv1 + 4, "west")
    chair(bu1 + 7, y + 1, bv1 + 4, "east")
    v.fill(bu1 + 1, y + 1, bv1 + 1, bu1 + 1, y + 3, bv1 + 1, "bookshelf")
    v.fill(a2, y + 1, bv1 + 1, a2, y + 3, bv1 + 1, "bookshelf")
    # by the front windows, a small table laid for tea
    tu, tv = bu1 + 3, bv2 - 2
    v.set(tu, y + 1, tv, f"{wood}_fence", waterlogged="false")
    v.set(tu, y + 2, tv, "white_carpet")
    chair(tu - 1, y + 1, tv, "west")
    chair(tu + 1, y + 1, tv, "east")
    if style.get("gramophone"):
        v.set(a2, y + 1, bv2 - 1, "jukebox", has_record="false")
    v.set(bu1 + 1, y + 1, bv2 - 1, "potted_blue_orchid")
    chandelier((a1 + a2) // 2, y + 6, bv1 + 5, drop=0, arm=1)

    # ------------------------------------------------------------------- west inner: the dining room
    if inner:
        b1u, b2u = wl + 1, pu1 - 1
        mu = (b1u + b2u) // 2
        cols = [mu] if b2u - b1u < 5 else [mu, mu + 1]
        for vv in range(bv1 + 3, bv2 - 5):
            for u in cols:
                table_top(u, y + 1, vv)
            if (vv - bv1) % 2:
                chair(cols[0] - 1, y + 1, vv, "west")
                chair(cols[-1] + 1, y + 1, vv, "east")
        chair(cols[0], y + 1, bv1 + 2, "north")
        chair(cols[-1], y + 1, bv2 - 5, "south")
        for vv in range(bv1 + 4, bv2 - 5, 3):
            candle(cols[0], y + 2, vv, 3)
        v.set(cols[-1], y + 2, (bv1 + bv2) // 2, "potted_red_tulip" if bu1 % 2 == 0 else "potted_white_tulip")
        chandelier(mu, y + 6, (bv1 + bv2) // 2 - 1, drop=0, arm=1)
        v.fill(b1u, y + 1, bv1 + 1, b2u, y + 1, bv1 + 1, "barrel", facing="south", open="false")
        v.fill(b1u, y + 2, bv1 + 1, b2u, y + 2, bv1 + 1, f"{wood}_slab", type="bottom", waterlogged="false")

    # -------------------------------------------------------------------- east inner: the kitchen
    if inner:
        c1, c2 = pu2 + 1, wr - 1
        for u in range(c1, c2 + 1):
            for vv in range(bv1 + 1, bv2):
                v.set(u, y, vv, "smooth_stone" if (u + vv) % 2 else "polished_andesite")
        row = ["smoker", "furnace", "water_cauldron", "barrel", "crafting_table", "barrel", "furnace"]
        for i, u in enumerate(range(c1, c2 + 1)):
            kind = row[i % len(row)]
            if kind in ("smoker", "furnace"):
                v.set(u, y + 1, bv1 + 1, kind, facing="south", lit="false")
            elif kind == "water_cauldron":
                v.set(u, y + 1, bv1 + 1, kind, level="3")
            elif kind == "barrel":
                v.set(u, y + 1, bv1 + 1, kind, facing="up", open="false")
            else:
                v.set(u, y + 1, bv1 + 1, kind)
            v.set(u, y + 3, bv1 + 1, f"{wood}_trapdoor", facing="south", half="top", open="false", powered="false", waterlogged="false")
        for u in range(c1 + 1, c2):
            for vv in (bv1 + 6, bv1 + 7):
                v.set(u, y + 1, vv, "barrel", facing="up", open="false")
        lamp((c1 + c2) // 2, y + 6, bv1 + 6, 1)
        v.set(c2, y + 1, bv2 - 1, "composter", level="0")

    # -------------------------------------------------------------------- east end: the library
    d1, d2 = wr + 1, bu2 - 1
    for u in range(d1, d2 + 1):
        if not glazed("n", u):
            v.fill(u, y + 1, bv1 + 1, u, y + 4, bv1 + 1, "bookshelf")
    for vv in range(bv1 + 1, bv2):
        if not glazed("e", vv):
            v.fill(d2, y + 1, vv, d2, y + 4, vv, "bookshelf" if vv % 3 else "chiseled_bookshelf",
                   **({} if vv % 3 else dict(facing="west", slot_0_occupied="true", slot_1_occupied="true",
                                            slot_2_occupied="true", slot_3_occupied="false", slot_4_occupied="true",
                                            slot_5_occupied="true")))
    for vv in (bv1 + 6, bv1 + 7):
        v.fill(d1 + 1, y + 1, vv, d2 - 3, y + 2, vv, "bookshelf")
    rug_at(d1, bv2 - 7, d2 - 1, bv2 - 2, y + 1, "green_carpet", "brown_carpet")
    for u in (d1 + 2, d1 + 3):
        table_top(u, y + 1, bv2 - 5)
    v.set(d1 + 2, y + 2, bv2 - 5, "lantern", hanging="false", waterlogged="false")
    v.set(d1 + 3, y + 2, bv2 - 5, "candle", candles="1", lit="true", waterlogged="false")
    chair(d1 + 2, y + 1, bv2 - 4, "south")
    chair(d1 + 3, y + 1, bv2 - 6, "north")
    v.set(d2 - 1, y + 1, bv2 - 7 if tower else bv2 - 3, "lectern", facing="west", has_book="true", powered="false")
    chandelier((d1 + d2) // 2, y + 6, bv1 + 10, drop=0, arm=1)

    # ------------------------------------------------------------------------------- the upper floor
    up = y + 6
    # west end: the master bedroom
    for i, u in enumerate((bu1 + 4, bu1 + 5)):
        v.set(u, up + 1, bv1 + 1, f"{bed}_bed", facing="north", part="head", occupied="false")
        v.set(u, up + 1, bv1 + 2, f"{bed}_bed", facing="north", part="foot", occupied="false")
    for u in (bu1 + 3, bu1 + 6):
        v.set(u, up + 1, bv1 + 1, "barrel", facing="up", open="false")
        v.set(u, up + 2, bv1 + 1, "candle", candles="2", lit="true", waterlogged="false")
    rug_at(bu1 + 2, bv1 + 3, bu1 + 7, bv1 + 7, up + 1)
    for vv in range(bv1 + 4, bv1 + 8):
        v.set(bu1 + 1, up + 1, vv, "barrel", facing="east", open="false")
    v.fill(bu1 + 1, up + 2, bv1 + 4, bu1 + 1, up + 2, bv1 + 7, f"{wood}_slab", type="bottom", waterlogged="false")
    for u in (bu1 + 3, bu1 + 4):
        table_top(u, up + 1, bv2 - 2)
    v.set(bu1 + 3, up + 2, bv2 - 2, "lantern", hanging="false", waterlogged="false")
    chair(bu1 + 4, up + 1, bv2 - 3, "north")
    lamp((a1 + a2) // 2, up + 6, bv1 + 5, 1)
    if inner:
        # west inner: a second bedroom
        b1u, b2u = wl + 1, pu1 - 1
        v.set(b1u + 1, up + 1, bv1 + 1, f"{bed}_bed", facing="north", part="head", occupied="false")
        v.set(b1u + 1, up + 1, bv1 + 2, f"{bed}_bed", facing="north", part="foot", occupied="false")
        v.set(b1u, up + 1, bv1 + 1, "barrel", facing="up", open="false")
        v.set(b1u, up + 2, bv1 + 1, "candle", candles="1", lit="true", waterlogged="false")
        v.fill(b2u, up + 1, bv1 + 1, b2u, up + 3, bv1 + 2, "bookshelf")
        rug_at(b1u, bv1 + 4, b2u, bv1 + 8, up + 1, "light_gray_carpet", "gray_carpet")
        table_top(b2u, up + 1, bv2 - 6)
        chair(b2u - 1, up + 1, bv2 - 6, "west")
        lamp((b1u + b2u) // 2, up + 6, bv1 + 6, 1)
        # east inner: the study, where the family's craft is kept
        c1, c2 = pu2 + 1, wr - 1
        v.set((c1 + c2) // 2, up + 1, bv1 + 4, "enchanting_table")
        for u in range(c1, c2 + 1):
            if not glazed("n", u):
                v.fill(u, up + 1, bv1 + 1, u, up + 3, bv1 + 1, "bookshelf")
        v.set(c1, up + 1, bv1 + 3, "brewing_stand", has_bottle_0="true", has_bottle_1="false", has_bottle_2="true")
        v.set(c2, up + 1, bv1 + 3, "lectern", facing="west", has_book="true", powered="false")
        for u in range(c1 + 1, c2 + 1):
            table_top(u, up + 1, bv2 - 6)
        v.set(c1 + 1, up + 2, bv2 - 6, "amethyst_cluster", facing="up", waterlogged="false")
        v.set(c2, up + 2, bv2 - 6, "candle", candles="3", lit="true", waterlogged="false")
        chair((c1 + c2) // 2, up + 1, bv2 - 5, "south")
        rug_at(c1, bv1 + 6, c2, bv2 - 8, up + 1, "purple_carpet", "black_carpet")
        lamp((c1 + c2) // 2, up + 6, bv1 + 8, 1)
    # east end: the bathroom
    for u in range(d1, d2 + 1):
        for vv in range(bv1 + 1, bv1 + 9):
            v.set(u, up, vv, "smooth_quartz")
    for u in (d1 + 1, d1 + 2):
        v.set(u, up + 1, bv1 + 1, "water_cauldron", level="3")
    v.set(d2, up + 1, bv1 + 3, "water_cauldron", level="3")
    v.fill(d1, up + 1, bv1 + 8, d2, up + 5, bv1 + 8, wall)
    v.fill(d1 + 1, up + 1, bv1 + 8, d1 + 1, up + 2, bv1 + 8, AIR)
    door(v, d1 + 1, up + 1, bv1 + 8, wood, "south", "left")
    v.set(d2, up + 1, bv1 + 6, "potted_fern")
    # east end, front: a guest room
    gv = bv1 + 10 if tower else bv2 - 2
    v.set(d2 - 1, up + 1, gv, f"{bed}_bed", facing="east", part="head", occupied="false")
    v.set(d2 - 2, up + 1, gv, f"{bed}_bed", facing="east", part="foot", occupied="false")
    v.set(d2, up + 1, gv + 1, "barrel", facing="up", open="false")
    rug_at(d1, bv1 + 11 if tower else bv1 + 10, d2 - 1, bv2 - 5 if tower else bv2 - 4, up + 1, "light_blue_carpet", "blue_carpet")
    lamp((d1 + d2) // 2, up + 6, bv1 + 12, 1)
    # the pavilion over the porch: a sitting room opening onto the balcony
    if inner:
        v.fill(cu - 4, up + 1, bv2, cu - 4, up + 2, bv2, AIR)
        door(v, cu - 4, up + 1, bv2, wood, "south", "left")
    for u in (cu - 2, cu + 2):
        chair(u, up + 1, bv2 + 1, "west" if u < cu else "east")
    v.set(cu, up + 1, bv2 + 1, f"{wood}_trapdoor", facing="north", half="top", open="false", powered="false", waterlogged="false")
    v.set(pu1 + 1, up + 1, bv2 + 2, "potted_oxeye_daisy")
    v.set(pu2 - 1, up + 1, bv2 + 2, "potted_cornflower")
    # a lamp in the upper gallery
    lamp(cu - 4, up + 6, bv1 + 3, 1)
    lamp(cu + 4, up + 6, bv1 + 3, 1)
    return bu1, bv1, bu2, bv2


def tohsaka_residence(g):
    rng = Random(21)
    x1, z1, x2, z2 = 212, 16, 290, 110
    hgt = 5
    for x in range(x1 + 2, x2 - 1):
        for z in range(z1 + 2, z2 - 1):
            g.raise_column(x, z, hgt, "grass_block")
            edge = min(x - x1 - 2, x2 - 2 - x, z - z1 - 2, z2 - 2 - z)
            if edge == 0:
                g.fill(x, Y, z, x, G + hgt, z, "stone_bricks" if rng.random() > 0.25 else "mossy_stone_bricks")
    yt = G + hgt
    v = View.lot(g, x1 + 3, z1 + 3, x2 - 3, z2 - 3, "w", y=yt)
    style = {"wall": "bricks", "trim": "smooth_quartz", "roof": "deepslate_tile", "base": "stone_bricks",
             "floor": "dark_oak_planks", "carpet": "red_carpet", "chimney": "bricks", "door": "dark_oak",
             "tiles": ("smooth_quartz", "red_nether_bricks"), "bed": "red", "detail": "stone_brick"}
    # formal front garden: drive, hedges, fountain
    v.fill(0, yt, 0, v.w - 1, yt, v.d - 1, "grass_block")
    bu1, bv1, bu2, bv2 = mansion(v, rng, style)
    cu = (bu1 + bu2) // 2
    v.fill(cu - 2, yt, bv2 + 8, cu + 2, yt, v.d - 1, "gravel")
    for vv in range(bv2 + 10, v.d - 3, 6):
        for side in (-1, 1):
            hedge(v, cu + side * 5, vv, cu + side * 12, vv + 3, yt + 1, "oak")
            v.set(cu + side * 8, yt + 1, vv + 1, "rose_bush", half="lower")
            v.set(cu + side * 8, yt + 2, vv + 1, "rose_bush", half="upper")
            v.fill(cu + side * 8, yt + 1, vv + 1, cu + side * 8, yt + 1, vv + 1, "rose_bush", half="lower")
    fv = bv2 + 14
    for du in range(-4, 5):
        for dv in range(-4, 5):
            r = (du * du + dv * dv) ** 0.5
            if r <= 4.4:
                v.set(cu + du, yt, fv + dv, "quartz_block" if r > 3.4 else "water", **({} if r > 3.4 else {"level": "0"}))
                if r > 3.4:
                    v.set(cu + du, yt + 1, fv + dv, "smooth_quartz_slab", type="bottom", waterlogged="false")
    v.fill(cu, yt + 1, fv, cu, yt + 3, fv, "quartz_pillar", axis="y")
    v.set(cu, yt + 4, fv, "sea_lantern")
    for u in (cu - 4, cu + 4):
        for vv in (bv2 + 9, v.d - 4):
            lamp_post(v, u, vv, yt + 1, 3, "lantern")
    for u, vv in ((3, 3), (v.w - 4, 3), (3, v.d - 8), (v.w - 4, v.d - 8), (3, v.d // 2), (v.w - 4, v.d // 2)):
        conifer(v, u, vv, yt + 1, rng, 11)
    # iron fence on the terrace edge, gate pillars at the stairs
    for x in range(x1 + 2, x2 - 1):
        for z in (z1 + 2, z2 - 2):
            g.set(x, yt + 1, z, "bricks" if x % 6 == 0 else "iron_bars")
            g.set(x, yt + 2, z, "smooth_quartz_slab" if x % 6 == 0 else "iron_bars",
                  **({"type": "bottom", "waterlogged": "false"} if x % 6 == 0 else {}))
    for z in range(z1 + 2, z2 - 1):
        for x in (x1 + 2, x2 - 2):
            g.set(x, yt + 1, z, "bricks" if z % 6 == 0 else "iron_bars")
            g.set(x, yt + 2, z, "smooth_quartz_slab" if z % 6 == 0 else "iron_bars",
                  **({"type": "bottom", "waterlogged": "false"} if z % 6 == 0 else {}))
    gx, gzz = v.to(cu, v.d - 1)
    for dz in range(-3, 4):
        g.set(x1 + 2, yt + 1, gzz + dz, VOID)
        g.set(x1 + 2, yt + 2, gzz + dz, VOID)
    for dz in (-4, 4):
        g.fill(x1 + 2, yt + 1, gzz + dz, x1 + 2, yt + 3, gzz + dz, "bricks")
        g.set(x1 + 2, yt + 4, gzz + dz, "lantern", hanging="false", waterlogged="false")
    for i in range(hgt):
        stairs(g, x1 + 2 - i, yt - i, gzz - 3, x1 + 2 - i, gzz + 3, "stone_brick", "east")
        g.fill(x1 + 2 - i, G + 1, gzz - 3, x1 + 2 - i, yt - i - 1, gzz + 3, "stone_bricks")
    g.sign(x1 + 1, Y, gzz - 6, ["遠坂邸", "Tohsaka Residence"], rotation=4)
    g.mark("tohsaka_residence", x1 - 4, Y, gzz)
    g.reserved.append((x1 - 6, z1, x2, z2))


def matou_residence(g):
    rng = Random(33)
    x1, z1, x2, z2 = 212, 120, 290, 187
    v = View.lot(g, x1, z1, x2, z2, "w")
    y = G
    v.fill(0, y, 0, v.w - 1, y, v.d - 1, "coarse_dirt")
    for u in range(v.w):
        for vv in range(v.d):
            if rng.random() < 0.45:
                v.set(u, y, vv, "grass_block")
                if rng.random() < 0.3:
                    v.set(u, y + 1, vv, rng.choice(("short_grass", "fern", "dead_bush", "short_grass")))
    style = {"wall": "deepslate_bricks", "trim": "polished_blackstone", "roof": "polished_blackstone_brick",
             "base": "cobbled_deepslate", "floor": "dark_oak_planks", "carpet": "purple_carpet",
             "chimney": "deepslate_bricks", "glass": "gray_stained_glass_pane", "tower": True,
             "rail": "blackstone_wall", "door": "dark_oak", "step": "polished_blackstone",
             "tiles": ("polished_deepslate", "polished_blackstone"), "bed": "purple", "rug": ("gray_carpet", "black_carpet"),
             "shutter": "dark_oak"}
    bu1, bv1, bu2, bv2 = mansion(v, rng, style)
    cu = (bu1 + bu2) // 2
    v.fill(cu - 2, y, bv2 + 8, cu + 2, y, v.d - 1, "gravel")
    for _ in range(14):
        u, vv = rng.randint(2, v.w - 3), rng.randint(2, v.d - 3)
        if bu1 - 2 <= u <= bu2 + 4 and bv1 - 2 <= vv <= bv2 + 9:
            continue
        tree(v, u, vv, y + 1, "dark_oak", rng, 1.2)
    for u in range(bu1 + 1, bu2, 5):
        if rng.random() < 0.5:
            v.set(u, y + 9, bv2 + 1, "cobweb")
    # high wall all round
    for (a, b, c, d) in ((0, 0, v.w - 1, 0), (0, v.d - 1, v.w - 1, v.d - 1), (0, 0, 0, v.d - 1),
                         (v.w - 1, 0, v.w - 1, v.d - 1)):
        v.fill(a, y + 1, b, c, y + 3, d, "deepslate_bricks")
        v.fill(a, y + 4, b, c, y + 4, d, "polished_blackstone_brick_slab", type="bottom", waterlogged="false")
    v.fill(cu - 2, y + 1, v.d - 1, cu + 2, y + 3, v.d - 1, "iron_bars")
    for du in (-3, 3):
        v.fill(cu + du, y + 1, v.d - 1, cu + du, y + 5, v.d - 1, "polished_blackstone")
        v.set(cu + du, y + 6, v.d - 1, "soul_lantern", hanging="false", waterlogged="false")
    gx, gz = v.to(cu, v.d - 1)
    g.sign(gx - 1, Y + 1, gz - 5, ["間桐邸", "Matou Residence"], facing="west")
    g.mark("matou_residence", gx - 2, Y, gz)
    g.reserved.append((x1, z1, x2, z2))


# ========================================================================================== academy
def academy(g):
    """Four-storey school with clock tower, gym, pool, archery range and sports ground."""
    rng = Random(44)
    x1, z1, x2, z2 = 0, 212, 195, 329
    g.fill(x1, G, z1, x2, G, z2, "grass_block")
    # perimeter fence with a sakura line inside
    for (a, b, c, d) in ((x1 + 1, z1 + 2, x2 - 1, z1 + 2), (x1 + 1, z2 - 1, x2 - 1, z2 - 1),
                         (x1 + 1, z1 + 2, x1 + 1, z2 - 1), (x2 - 1, z1 + 2, x2 - 1, z2 - 1)):
        g.fill(a, Y, b, c, Y, d, "stone_bricks")
        g.fill(a, Y + 1, b, c, Y + 3, d, "iron_bars")
    for x in range(x1 + 6, x2 - 4, 10):
        sakura(g, x, z1 + 6, Y, Random(x), 0.9)
        sakura(g, x, z2 - 5, Y, Random(x + 9), 0.9)
    # main gate on the east road
    gz1, gz2 = 241, 249
    g.fill(x2 - 1, Y, gz1, x2 - 1, Y + 3, gz2, VOID)
    for z in (gz1 - 1, gz2 + 1):
        g.fill(x2 - 2, Y, z, x2 - 1, Y + 3, z, "polished_andesite")
        slab(g, x2 - 2, Y + 4, z, "polished_andesite")
        slab(g, x2 - 1, Y + 4, z, "polished_andesite")
    g.sign(x2, Y + 2, gz1 - 1, ["穂群原学園", "Homurahara Academy"], facing="east")
    g.fill(130, G, gz1, x2 - 1, G, gz2, "polished_andesite")
    g.mark("homurahara_academy", x2 + 3, Y, (gz1 + gz2) // 2)

    # ---- main building
    bx1, bz1, bx2, bz2 = 24, 220, 129, 238
    storeys, sh = 4, 5
    top = G + storeys * sh
    for f in range(storeys):
        b = G + f * sh
        g.fill(bx1, b, bz1, bx2, b, bz2, "smooth_stone")
        box_walls(g, bx1, bz1, bx2, bz2, b + 1, b + sh - 1, "white_concrete")
        # continuous window bands: classrooms south, corridor north
        for x in range(bx1 + 1, bx2):
            if (x - bx1) % 9 != 0:
                g.fill(x, b + 2, bz2, x, b + 3, bz2, "glass_pane")
                g.fill(x, b + 2, bz1, x, b + 3, bz1, "glass_pane")
        g.fill(bx1, b + sh - 1, bz2 + 1, bx2, b + sh - 1, bz2 + 1, "smooth_quartz_slab", type="top",
               waterlogged="false")
        # corridor wall and classrooms
        g.fill(bx1 + 1, b + 1, bz1 + 4, bx2 - 1, b + sh - 1, bz1 + 4, "white_concrete")
        for x in range(bx1 + 1, bx2):
            if (x - bx1) % 9 in (2, 7):
                g.fill(x, b + 1, bz1 + 4, x, b + 2, bz1 + 4, VOID)
            elif (x - bx1) % 9 in (4, 5):
                g.fill(x, b + 2, bz1 + 4, x, b + 3, bz1 + 4, "glass_pane")
        for x in range(bx1 + 9, bx2, 9):
            g.fill(x, b + 1, bz1 + 5, x, b + sh - 1, bz2 - 1, "white_concrete")
        for room in range(bx1, bx2 - 8, 9):
            g.fill(room + 2, b + 2, bz1 + 5, room + 7, b + 3, bz1 + 5, "green_terracotta")
            for x in range(room + 2, room + 8, 2):
                for z in range(bz1 + 8, bz2 - 1, 2):
                    g.set(x, b + 1, z, "birch_fence")
                    g.set(x, b + 2, z, "birch_pressure_plate", powered="false")
                    stair(g, x, b + 1, z + 1, "birch", "north")
            for x in range(room + 3, room + 8, 3):
                light(g, x, b + sh - 1, (bz1 + bz2) // 2 + 2, 14)
        for x in range(bx1 + 6, bx2, 8):
            light(g, x, b + sh - 1, bz1 + 2, 13)
    # stairwells at both ends
    for sx in (bx1 + 1, bx2 - 4):
        for f in range(storeys):
            b = G + f * sh
            g.fill(sx, b + 1, bz1 + 1, sx + 2, b + sh, bz1 + 3, VOID)
            for i in range(sh):
                stair(g, sx + (i % 3), b + 1 + i, bz1 + 1 + (1 if i >= 3 else 0), "smooth_quartz",
                      "east" if i < 3 else "west")
        g.fill(sx, G + 1, bz1 + 1, sx + 2, top, bz1 + 3, VOID)
        g.fill(sx + 1, G + 1, bz1 + 1, sx + 1, top, bz1 + 1, "ladder", facing="south", waterlogged="false")
    # entrance canopy and doors
    for x in range(72, 82):
        g.fill(x, G + 1, bz2, x, G + 3, bz2, "glass" if x % 3 else "white_concrete")
    g.fill(75, G + 1, bz2, 78, G + 2, bz2, VOID)
    slabs(g, 70, G + 4, bz2 + 1, 83, bz2 + 5, "smooth_quartz", "top")
    for x in (70, 83):
        g.fill(x, G + 1, bz2 + 5, x, G + 3, bz2 + 5, "white_concrete")
    # roof: parapet, fence, water tank, and the clock tower
    flat_roof(g, bx1, bz1, bx2, bz2, top, "smooth_stone", None, "iron_bars")
    g.fill(bx1 + 6, top + 1, bz1 + 4, bx1 + 11, top + 4, bz1 + 9, "light_gray_concrete")
    g.fill(bx2 - 8, top + 1, bz1 + 3, bx2 - 4, top + 3, bz1 + 7, "white_concrete")
    tx1, tx2 = 70, 83
    box_walls(g, tx1, bz1 + 3, tx2, bz2 - 2, top, top + 11, "white_concrete")
    g.fill(tx1, top + 12, bz1 + 3, tx2, top + 12, bz2 - 2, "smooth_quartz")
    hip(g, tx1, bz1 + 3, tx2, bz2 - 2, top + 13, "dark_prismarine", over=1)
    cx, cy = (tx1 + tx2) / 2, top + 6
    for x in range(tx1 + 1, tx2):
        for y in range(top + 1, top + 12):
            r = math.hypot(x - cx, y - cy)
            if r < 5.2:
                g.set(x, y, bz2 - 2, "quartz_block" if r > 4.2 else "white_concrete")
    for k in range(4):
        g.set(round(cx), cy + k, bz2 - 2, "black_concrete")
        if k < 3:
            g.set(round(cx) + k, cy, bz2 - 2, "black_concrete")
    g.set(round(cx), cy, bz2 - 2, "gold_block")
    # ---- forecourt
    g.fill(bx1, G, bz2 + 1, 135, G, 252, "polished_andesite")
    for x in range(30, 128, 12):
        hedge(g, x, Y, 246, x + 6, 247, "oak")
    slabs(g, 100, G + 3, 243, 126, 250, "smooth_stone", "top")
    for x in range(100, 127, 6):
        g.fill(x, Y, 250, x, G + 2, 250, "iron_bars")
    # ---- sports ground with track
    fx1, fz1, fx2, fz2 = 8, 255, 132, 324
    g.fill(fx1, G, fz1, fx2, G, fz2, "coarse_dirt")
    ccx, ccz, straight, radius = 70, 290, 30, 24
    for x in range(fx1, fx2 + 1):
        for z in range(fz1, fz2 + 1):
            dx = max(0, abs(x - ccx) - straight)
            r = math.hypot(dx, z - ccz)
            for lane in range(0, 8, 2):
                if abs(r - (radius - lane)) < 0.5:
                    g.set(x, G, z, "white_concrete")
            if radius - 8 < r < radius + 0.5 and g.name(x, G, z) != "minecraft:white_concrete":
                g.set(x, G, z, "packed_mud")
    for x in (ccx - straight - 10, ccx + straight + 10):
        g.fill(x, Y, ccz - 3, x, Y + 2, ccz + 3, "white_concrete")
        g.fill(x, Y, ccz - 2, x, Y + 1, ccz + 2, VOID)
        d = -1 if x < ccx else 1
        g.fill(x + d, Y + 2, ccz - 3, x + d * 2, Y + 2, ccz + 3, "white_stained_glass_pane")
    g.fill(fx1, Y, fz1, fx1, Y + 8, fz1 + 30, "iron_bars")
    # ---- gymnasium with a vaulted roof
    gx1, gz1_, gx2, gz2_ = 140, 216, 182, 256
    g.fill(gx1, G, gz1_, gx2, G, gz2_, "smooth_stone")
    g.fill(gx1 + 1, Y, gz1_ + 1, gx2 - 1, Y, gz2_ - 1, "oak_planks")
    box_walls(g, gx1, gz1_, gx2, gz2_, Y, Y + 10, "light_gray_concrete")
    box_walls(g, gx1, gz1_, gx2, gz2_, Y, Y + 2, "white_concrete")
    windows(g, gx1, gz1_, gx2, gz2_, Y + 5, 4, "glass_pane", 3, 2, 1, "ew")
    g.fill(gx1 + 4, Y + 1, gz1_ + 4, gx2 - 4, Y + 1, gz1_ + 4, "white_carpet")
    g.fill(gx1 + 4, Y + 1, gz2_ - 4, gx2 - 4, Y + 1, gz2_ - 4, "white_carpet")
    for z in (gz1_ + 3, gz2_ - 3):
        g.fill((gx1 + gx2) // 2, Y + 5, z, (gx1 + gx2) // 2, Y + 7, z, "white_concrete")
        g.set((gx1 + gx2) // 2, Y + 6, z + (1 if z < 236 else -1), "orange_concrete")
    span = gx2 - gx1
    for i in range(span + 1):
        t = (i - span / 2) / (span / 2 + 1)
        yy = Y + 11 + round(7 * (1 - t * t))
        g.fill(gx1 + i, Y + 11, gz1_, gx1 + i, yy, gz1_, "light_gray_concrete")
        g.fill(gx1 + i, Y + 11, gz2_, gx1 + i, yy, gz2_, "light_gray_concrete")
        g.fill(gx1 + i, yy, gz1_ - 1, gx1 + i, yy, gz2_ + 1, "cyan_terracotta" if i % 4 else "light_gray_concrete")
        if i in (0, span):
            g.fill(gx1 + i, Y + 11, gz1_, gx1 + i, yy - 1, gz2_, "light_gray_concrete")
    interior_lights(g, gx1, gz1_, gx2, gz2_, Y + 10, 6, 15)
    g.fill(gx1, Y, 234, gx1, Y + 2, 238, VOID)
    g.fill(bx2 + 1, Y, 228, gx1 - 1, Y, 231, "smooth_stone")
    slabs(g, bx2 + 1, Y + 3, 228, gx1 - 1, 231, "smooth_stone", "top")
    for x in range(bx2 + 2, gx1, 3):
        g.fill(x, Y, 231, x, Y + 2, 231, "iron_bars")
    # ---- pool
    px1, pz1, px2, pz2 = 140, 263, 182, 286
    g.fill(px1, G, pz1, px2, G, pz2, "smooth_quartz")
    for x in range(px1 + 4, px2 - 3):
        for z in range(pz1 + 4, pz2 - 3):
            g.set(x, G - 2, z, "light_blue_concrete" if (z - pz1) % 3 else "blue_concrete")
            g.set(x, G - 1, z, "water", level=0)
            g.set(x, G, z, "water", level=0)
    for (a, b, c, d) in ((px1, pz1, px2, pz1), (px1, pz2, px2, pz2), (px1, pz1, px1, pz2), (px2, pz1, px2, pz2)):
        g.fill(a, Y, b, c, Y + 2, d, "iron_bars")
    g.fill(px2 - 8, Y, pz1 + 1, px2 - 1, Y + 3, pz1 + 3, "white_concrete")
    # ---- archery range: shooting hall, lawn and target mound
    ax1, az1, ax2, az2 = 140, 292, 182, 322
    g.fill(ax1, G, az1, ax2, G, az2, "grass_block")
    g.fill(ax1, G, az1 + 4, ax1 + 8, G, az2 - 4, "stone_bricks")
    g.fill(ax1 + 1, Y, az1 + 4, ax1 + 7, Y, az2 - 4, "spruce_planks")
    g.fill(ax1 + 1, Y + 1, az1 + 4, ax1 + 1, Y + 4, az2 - 4, "white_concrete")
    for z in range(az1 + 4, az2 - 3, 4):
        g.fill(ax1 + 7, Y + 1, z, ax1 + 7, Y + 4, z, "dark_oak_log", axis="y")
    g.fill(ax1 + 1, Y + 5, az1 + 4, ax1 + 7, Y + 5, az2 - 4, "dark_oak_planks")
    gable(g, ax1 + 1, az1 + 4, ax1 + 7, az2 - 4, Y + 6, "deepslate_tile", "z", 1, "white_concrete")
    g.fill(ax2 - 4, Y, az1 + 6, ax2 - 1, Y + 2, az2 - 6, "dirt")
    g.fill(ax2 - 4, Y + 3, az1 + 6, ax2 - 1, Y + 3, az2 - 6, "coarse_dirt")
    for z in range(az1 + 8, az2 - 7, 3):
        g.set(ax2 - 5, Y + 1, z, "target", power="0")
    g.fill(ax2 - 5, Y + 5, az1 + 5, ax2, Y + 5, az2 - 5, "dark_oak_planks")
    for z in (az1 + 5, az2 - 5):
        g.fill(ax2 - 5, Y + 1, z, ax2 - 5, Y + 4, z, "dark_oak_fence")
    g.reserved.append((x1, z1, x2, z2))


# =========================================================================================== arcade
def arcade(g):
    """Covered shopping street between the main road and the river promenade."""
    rng = Random(55)
    x1, x2 = 210, 291
    sz1, sz2 = 262, 269
    g.fill(x1, G, sz1, x2, G, sz2, "stone_bricks")
    for x in range(x1, x2 + 1):
        for z in range(sz1, sz2 + 1):
            if (x + z) % 5 == 0:
                g.set(x, G, z, "polished_andesite")
    names = [("八百屋", "Greengrocer"), ("鮮魚店", "Fishmonger"), ("精肉店", "Butcher"), ("和菓子", "Sweets"),
             ("書店", "Books"), ("喫茶店", "Cafe"), ("花屋", "Florist"), ("薬局", "Pharmacy"), ("文具店", "Stationery"),
             ("パン屋", "Bakery"), ("中華料理", "Chinese Food"), ("時計店", "Watches"), ("酒店", "Liquor"),
             ("呉服店", "Kimono"), ("豆腐店", "Tofu"), ("ラーメン", "Ramen"), ("金物店", "Hardware"), ("米店", "Rice")]
    rng.shuffle(names)
    k = 0
    for zfront, front in ((sz1 - 1, "s"), (sz2 + 1, "n")):
        x = x1 + 2
        while x + 6 <= x2 - 1:
            wdt = rng.randint(7, 9)
            if x + wdt - 1 > x2 - 1:
                break
            if front == "s":
                v = View.lot(g, x, zfront - 15, x + wdt - 1, zfront, "s")
            else:
                v = View.lot(g, x, zfront, x + wdt - 1, zfront + 15, "n")
            ja, en = names[k % len(names)]
            shophouse(v, rng, None)
            # sign hung on the shopfront under the arcade roof
            v.sign(wdt // 2, G + 5, v.d - 1, [ja, en], facing="south")
            k += 1
            x += wdt
    # roof: steel arches and glazing
    for x in range(x1, x2 + 1):
        for z in range(sz1 - 1, sz2 + 2):
            t = (z - (sz1 + sz2) / 2) / 5.5
            yy = G + 9 + round(2 * (1 - t * t))
            g.set(x, yy, z, "glass" if x % 6 else "smooth_quartz")
        if x % 12 == 0:
            for z in (sz1, sz2):
                g.fill(x, Y, z, x, G + 9, z, "smooth_quartz")
    for x in range(x1, x2 + 1, 6):
        for z in range(sz1, sz2 + 1, 3):
            if (z - sz1) % 6 == 0:
                g.set(x, G + 9, z, "pearlescent_froglight")
    for x in range(x1 + 3, x2, 6):
        for z in (sz1 + 1, sz2 - 1):
            g.set(x, G + 9, z, "chain", axis="y")
            g.set(x, G + 8, z, "lantern", hanging="true", waterlogged="false")
    for x in (x1, x2):
        g.fill(x, Y, sz1 - 1, x, G + 12, sz1 - 1, "red_concrete")
        g.fill(x, Y, sz2 + 1, x, G + 12, sz2 + 1, "red_concrete")
        g.fill(x, G + 11, sz1 - 1, x, G + 13, sz2 + 1, "red_concrete")
        g.fill(x, G + 12, sz1, x, G + 12, sz2, "yellow_concrete")
    g.sign(x1 - 1, G + 10, (sz1 + sz2) // 2, ["深山商店街", "Miyama Shopping St."], facing="west")
    g.sign(x2 + 1, G + 10, (sz1 + sz2) // 2, ["深山商店街", "Miyama Shopping St."], facing="east")
    for x in range(x1 + 8, x2 - 4, 16):
        bench(g, x, (sz1 + sz2) // 2, Y, "north", 2)
        g.set(x + 4, Y, (sz1 + sz2) // 2, "potted_azalea_bush")
    vending(g, x1 + 1, sz1, Y, "east", "red")
    vending(g, x1 + 1, sz2, Y, "east", "blue")
    g.mark("miyama_shopping_street", x1 - 2, Y, (sz1 + sz2) // 2)
    g.reserved.append((x1, sz1 - 16, x2, sz2 + 16))


# ====================================================================================== residential
def miyama_blocks(g):
    rng = Random(66)
    # houses along the mountain foot facing the bridge street
    for (xa, xb) in ((2, 82), (108, 194)):
        lots, _ = subdivide(xa, 172, xb, 189, rng, "s", (11, 15), (18, 18))
        fill_lots(g, lots, rng)
    # around the arcade
    lots, _ = subdivide(210, 212, 291, 245, rng, "n", (11, 15), (16, 16))
    fill_lots(g, lots, rng, {"house": 0.5, "apartment": 0.35, "parking": 0.15})
    lots, _ = subdivide(210, 286, 291, 329, rng, "s", (11, 15), (20, 20))
    fill_lots(g, lots, rng)
    blocks = [
        (0, 344, 59, 399, "ns"), (66, 344, 119, 399, "ns"), (126, 344, 171, 399, "ns"), (210, 344, 249, 399, "we"),
        (256, 344, 291, 399, "we"), (0, 406, 119, 461, "ns"), (210, 406, 249, 461, "we"), (256, 406, 291, 461, "we"),
        (126, 468, 195, 539, "we"), (210, 468, 249, 575, "we"), (256, 468, 291, 575, "we"),
    ]
    for (xa, za, xb, zb, faces) in blocks:
        lots, inner = subdivide(xa, za, xb, zb, rng, faces)
        mix = None
        if xa >= 256:
            mix = {"house": 0.45, "apartment": 0.45, "parking": 0.1}
        fill_lots(g, lots, rng, mix)
        ix1, iz1, ix2, iz2 = inner
        if ix2 - ix1 >= 8 and iz2 - iz1 >= 8:
            v = View.lot(g, ix1, iz1, ix2, iz2, "s")
            garden_lot(v, rng)
    # special lots: shrine block, playground, convenience store at the main crossing
    shrine(View.lot(g, 140, 406, 181, 461, "s"), rng)
    lots, _ = subdivide(126, 406, 139, 461, rng, "we", (11, 14), (14, 14))
    fill_lots(g, lots, rng)
    lots, _ = subdivide(182, 406, 195, 461, rng, "we", (11, 14), (14, 14))
    fill_lots(g, lots, rng)
    konbini(View.lot(g, 172, 344, 195, 370, "n"), rng)
    kids_park(View.lot(g, 126, 540, 160, 575, "w"), rng)
    lots, _ = subdivide(161, 540, 195, 575, rng, "e", (11, 13), (16, 16))
    fill_lots(g, lots, rng)
    lots, _ = subdivide(172, 371, 195, 399, rng, "e", (11, 14), (16, 16))
    fill_lots(g, lots, rng)
