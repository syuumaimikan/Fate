"""Reusable lot builders for the Fuyuki district: houses, apartments, shops, konbini, parks, shrine.

Every builder works in a View: u runs along the street, v from the back (0) to the street front (d - 1).
"""
from random import Random

from citylib import (AIR, VOID, View, bench, box_walls, bush, car, conifer, corner_posts, door, flat_roof, gable, hedge,
                     hip, interior_lights, light, pine, sakura, slab, slabs, stair, stairs, tree, vending, windows)

HOUSE_WALLS = ["white_concrete", "white_terracotta", "smooth_quartz", "light_gray_concrete", "calcite",
               "smooth_sandstone", "birch_planks", "white_concrete", "white_terracotta"]
HOUSE_ROOFS = ["deepslate_tile", "deepslate_tile", "deepslate_tile", "dark_prismarine", "brick", "mud_brick",
               "polished_blackstone", "nether_brick", "stone_brick", "deepslate_tile"]
BLOCK_WALLS = ["andesite_wall", "stone_brick_wall", "andesite_wall", "brick_wall", "tuff_wall"]


def hip_low(c, x1, z1, x2, z2, y, mat, over=1):
    """Low-pitched hip roof: alternating slab and stair rings."""
    a1, b1, a2, b2 = x1 - over, z1 - over, x2 + over, z2 + over
    k = 0
    while a1 <= a2 and b1 <= b2:
        yy = y + k // 2
        if a2 - a1 >= 1 and b2 - b1 >= 1:
            if k % 2 == 0:
                for (p, q, r, s_) in ((a1, b1, a2, b1), (a1, b2, a2, b2), (a1, b1, a1, b2), (a2, b1, a2, b2)):
                    slabs(c, p, yy, q, r, s_, mat)
            else:
                stairs(c, a1, yy, b1, a2, b1, mat, "south")
                stairs(c, a1, yy, b2, a2, b2, mat, "north")
                if b2 - b1 >= 2:
                    stairs(c, a1, yy, b1 + 1, a1, b2 - 1, mat, "east")
                    stairs(c, a2, yy, b1 + 1, a2, b2 - 1, mat, "west")
        else:
            slabs(c, a1, yy + (1 if k % 2 else 0), b1, a2, b2, mat)
        a1, b1, a2, b2 = a1 + 1, b1 + 1, a2 - 1, b2 - 1
        k += 1
    return y + k // 2


def lot_ground(v, kind="grass_block"):
    v.fill(0, v.y, 0, v.w - 1, v.y, v.d - 1, kind)


def jhouse(v, rng):
    """Two-storey Japanese suburban house with block wall, parking and garden."""
    w, d, y = v.w, v.d, v.y
    lot_ground(v)
    wallb = rng.choice(BLOCK_WALLS)
    hedge_front = rng.random() < 0.3
    v.fill(0, y + 1, 0, w - 1, y + 1, 0, wallb)
    v.fill(0, y + 1, 0, 0, y + 1, d - 1, wallb)
    v.fill(w - 1, y + 1, 0, w - 1, y + 1, d - 1, wallb)
    parking = w >= 14
    front_yard = 5 if not parking else rng.randint(3, 4)
    hu1, hu2 = 2, w - 3 - (4 if parking else 0)
    hv1, hv2 = 2, min(d - 1 - front_yard, 2 + 12)
    if hu2 - hu1 < 5 or hv2 - hv1 < 5:
        return garden_lot(v, rng)
    floors = 2 if rng.random() < 0.88 else 1
    wall = rng.choice(HOUSE_WALLS)
    lower = rng.choice((wall, wall, "bricks", "stone_bricks", "spruce_planks", "light_gray_concrete"))
    roof = rng.choice(HOUSE_ROOFS)
    # floor plate and walls
    v.fill(hu1, y, hv1, hu2, y, hv2, "smooth_stone")
    v.fill(hu1 + 1, y, hv1 + 1, hu2 - 1, y, hv2 - 1, rng.choice(("oak_planks", "birch_planks", "spruce_planks")))
    for f in range(floors):
        base = y + 4 * f
        box_walls(v, hu1, hv1, hu2, hv2, base + 1, base + 3, lower if f == 0 else wall)
        v.fill(hu1, base + 4, hv1, hu2, base + 4, hv2, "spruce_planks")
        # windows: pairs on the front, singles elsewhere
        windows(v, hu1, hv1, hu2, hv2, base + 2, 1, "glass_pane", rng.choice((3, 4)), rng.choice((1, 2)),
                rng.randint(0, 1), "nsew")
        light(v, (hu1 + hu2) // 2, base + 3, (hv1 + hv2) // 2)
    top = y + 4 * floors
    # garden-facing sliding windows on the ground floor back
    gu = (hu1 + hu2) // 2
    v.fill(gu - 1, y + 1, hv1, gu + 1, y + 2, hv1, "glass_pane")
    # front door with a little canopy and a path to the gate
    du = hu1 + 2 if not parking else hu2 - 2
    v.set(du, y + 1, hv2, VOID)
    v.set(du, y + 2, hv2, VOID)
    from citylib import door as mkdoor
    mkdoor(v, du, y + 1, hv2, rng.choice(("spruce", "dark_oak", "birch", "jungle")), "north")
    slabs(v, du - 1, y + 3, hv2 + 1, du + 1, hv2 + 1, "smooth_stone", "top")
    v.fill(du, y, hv2 + 1, du, y, d - 1, "smooth_stone")
    # front wall with gate
    for u in range(1, w - 1):
        if abs(u - du) <= 1 or (parking and u >= w - 6):
            continue
        if hedge_front:
            hedge(v, u, d - 1, u, d - 1, y + 1, "oak")
        else:
            v.set(u, y + 1, d - 1, wallb)
    if parking:
        v.fill(w - 6, y, hv1 + 1, w - 2, y, d - 1, "smooth_stone")
        slabs(v, w - 6, y + 4, hv2 - 4, w - 2, hv2 + 1, "smooth_stone", "top") if rng.random() < 0.4 else None
        if rng.random() < 0.7:
            from citylib import car as mkcar
            mkcar(v, w - 5, d - 5, y + 1, "z", rng=rng)
    else:
        if rng.random() < 0.5:
            from citylib import car as mkcar
            mkcar(v, hu1 + 4, d - 3, y + 1, "x", rng=rng)
    # balcony on the upper floor
    if floors == 2 and rng.random() < 0.65:
        bu1, bu2 = hu1 + 1, min(hu2 - 1, hu1 + 5)
        slabs(v, bu1, y + 4, hv2 + 1, bu2, hv2 + 1, "smooth_stone", "top")
        v.fill(bu1, y + 5, hv2 + 2, bu2, y + 5, hv2 + 2, rng.choice(("iron_bars", "white_stained_glass_pane")))
        v.fill(bu1, y + 5, hv2 + 1, bu1, y + 5, hv2 + 1, "iron_bars")
        v.fill(bu2, y + 5, hv2 + 1, bu2, y + 5, hv2 + 1, "iron_bars")
        v.fill(bu1 + 1, y + 5, hv2, bu1 + 2, y + 6, hv2, "glass_pane")
    # second floor plate opening with a ladder
    if floors == 2:
        v.set(hu2 - 1, y + 4, hv1 + 1, VOID)
        v.fill(hu2 - 1, y + 1, hv1 + 1, hu2 - 1, y + 4, hv1 + 1, "ladder", facing="south", waterlogged="false")
    # a few furnishings
    cu, cv = hu1 + 2, hv1 + 2
    v.set(cu, y + 1, cv, "spruce_fence")
    v.set(cu, y + 2, cv, "spruce_pressure_plate", powered="false")
    stair(v, cu + 1, y + 1, cv, "spruce", "west")
    stair(v, cu - 1, y + 1, cv, "spruce", "east") if cu - 1 > hu1 else None
    v.set(hu1 + 1, y + 1, hv2 - 1, "barrel", facing="up", open="false")
    if floors == 2:
        bed = rng.choice(("red", "blue", "white", "light_blue", "lime"))
        v.set(hu1 + 1, y + 5, hv1 + 1, f"{bed}_bed", part="head", facing="north", occupied="false")
        v.set(hu1 + 1, y + 5, hv1 + 2, f"{bed}_bed", part="foot", facing="north", occupied="false")
    # roof
    if rng.random() < 0.6:
        hip_low(v, hu1, hv1, hu2, hv2, top, roof, 1)
    else:
        gable(v, hu1, hv1, hu2, hv2, top, roof, "x" if hu2 - hu1 >= hv2 - hv1 else "z", 1, wall, pitch=0.5)
    # garden
    if hv1 >= 2:
        for u in range(1, w - 1, 4):
            if rng.random() < 0.35:
                bush(v, u, 1, y + 1, rng.choice(("azalea", "oak", "birch")), 0)
    if rng.random() < 0.45 and w > 8:
        if rng.random() < 0.3:
            sakura(v, 2, 1, y + 1, rng, 0.7)
        else:
            tree(v, 2, 1, y + 1, rng.choice(("oak", "birch")), rng, 0.7)
    for u in (hu1, hu2):
        if rng.random() < 0.5:
            v.set(u, y + 1, hv2 + 1, rng.choice(("potted_red_tulip", "potted_azure_bluet", "potted_fern",
                                                 "potted_oxeye_daisy", "potted_azalea_bush")))


def garden_lot(v, rng):
    lot_ground(v, "grass_block")
    for _ in range(max(1, v.w * v.d // 60)):
        u, vv = rng.randint(1, max(1, v.w - 2)), rng.randint(1, max(1, v.d - 2))
        if rng.random() < 0.5:
            tree(v, u, vv, v.y + 1, rng.choice(("oak", "birch")), rng, 0.8)
        else:
            bush(v, u, vv, v.y + 1, "azalea", 1, rng)


def parking_lot(v, rng):
    y = v.y
    lot_ground(v, "gray_concrete")
    for u in range(1, v.w - 1, 3):
        v.fill(u, y, 1, u, y, min(5, v.d - 2), "white_concrete")
        if u + 3 < v.w - 1 and rng.random() < 0.6:
            from citylib import car as mkcar
            mkcar(v, u + 1, 1, y + 1, "z", rng=rng)
    v.fill(0, y + 1, 0, v.w - 1, y + 1, 0, "stone_brick_wall")
    vending(v, v.w - 2, v.d - 2, y + 1, "south", rng.choice(("red", "blue", "white")))


def apartment(v, rng, floors=None):
    """Walk-up apartment block: open corridor on the street side, balconies at the back, ladder core."""
    w, d, y = v.w, v.d, v.y
    lot_ground(v, "grass_block")
    floors = floors or rng.randint(3, 5)
    wall = rng.choice(("white_concrete", "light_gray_concrete", "smooth_sandstone", "white_terracotta",
                       "bricks", "light_blue_terracotta"))
    hu1, hu2 = 2, w - 6
    hv1, hv2 = 4, min(d - 5, 4 + 10)
    if hu2 - hu1 < 9 or hv2 - hv1 < 6:
        return jhouse(v, rng)
    from citylib import door as mkdoor
    v.fill(hu1, y, hv1, hu2 + 3, y, hv2 + 2, "smooth_stone")
    for f in range(floors):
        base = y + 3 * f
        box_walls(v, hu1, hv1, hu2, hv2, base + 1, base + 2, wall)
        v.fill(hu1, base + 3, hv1, hu2 + 3, base + 3, hv2 + 2, "smooth_stone")
        if f:
            v.fill(hu1 + 1, base, hv1 + 1, hu2 - 1, base, hv2 - 1, "oak_planks")
        # corridor parapet, unit doors and the balconies behind
        v.fill(hu1, base + 1, hv2 + 2, hu2 + 2, base + 1, hv2 + 2, wall if f else VOID)
        for u in range(hu1 + 2, hu2 - 1, 5):
            v.set(u, base + 1, hv2, VOID)
            v.set(u, base + 2, hv2, VOID)
            mkdoor(v, u, base + 1, hv2, "iron", "north")
            v.set(u + 2, base + 2, hv2, "white_stained_glass_pane")
            light(v, u + 1, base + 2, hv2 + 1, 12)
            v.fill(u - 1, base + 1, hv1, u + 2, base + 2, hv1, "glass_pane")
            light(v, u, base + 2, (hv1 + hv2) // 2, 11)
            if f:
                slabs(v, u - 2, base, hv1 - 2, u + 2, hv1 - 1, "smooth_stone", "top")
                v.fill(u - 2, base + 1, hv1 - 2, u + 2, base + 1, hv1 - 2, "iron_bars")
    top = y + 3 * floors
    # stair core with a ladder at the end of the corridor
    v.fill(hu2 + 1, y + 1, hv1, hu2 + 3, top, hv1, wall)
    v.fill(hu2 + 3, y + 1, hv1, hu2 + 3, top, hv2 + 1, wall)
    for f in range(floors):
        v.fill(hu2 + 1, y + 3 * f + 1, hv1 + 1, hu2 + 2, y + 3 * f + 2, hv2 + 1, VOID)
    v.fill(hu2 + 2, y + 1, hv1 + 1, hu2 + 2, top, hv1 + 1, "ladder", facing="south", waterlogged="false")
    flat_roof(v, hu1, hv1, hu2 + 3, hv2 + 2, top, "smooth_stone", "smooth_stone_slab")
    v.fill(hu1 + 2, top + 1, hv1 + 2, hu1 + 4, top + 2, hv1 + 3, "light_gray_concrete")
    # bicycle shelter and planting
    v.fill(hu2 + 4, y, hv2 + 2, w - 2, y, d - 1, "smooth_stone")
    if w - 2 - (hu2 + 4) >= 1:
        slabs(v, hu2 + 4, y + 3, d - 4, w - 2, d - 2, "smooth_stone", "top")
    for u in range(hu1, hu2, 6):
        bush(v, u, d - 2, y + 1, "oak", 0)


def shophouse(v, rng, sign=None):
    """Two- or three-storey shop with living space above; shopfront, awning and sign on the street."""
    w, d, y = v.w, v.d, v.y
    floors = rng.randint(2, 3)
    wall = rng.choice(("white_concrete", "light_gray_concrete", "white_terracotta", "smooth_sandstone",
                       "bricks", "cyan_terracotta", "light_blue_terracotta", "yellow_terracotta"))
    awning = rng.choice(("red", "blue", "green", "orange", "yellow", "white", "lime", "cyan", "brown"))
    lot_ground(v, "smooth_stone")
    hv1, hv2 = 1, d - 2
    for f in range(floors):
        base = y + 4 * f
        box_walls(v, 0, hv1, w - 1, hv2, base + 1, base + 3, wall)
        v.fill(0, base + 4, hv1, w - 1, base + 4, hv2, "smooth_stone")
        if f:
            windows(v, 0, hv1, w - 1, hv2, base + 2, 1, "glass_pane", 3, 2, 0, "ns")
        light(v, w // 2, base + 3, (hv1 + hv2) // 2)
    v.fill(1, y + 1, hv2, w - 2, y + 2, hv2, "glass_pane")
    v.fill(w // 2, y + 1, hv2, w // 2, y + 2, hv2, VOID)
    v.fill(0, y + 3, hv2 + 1, w - 1, y + 3, hv2 + 1, f"{awning}_wool")
    v.fill(1, y + 4, hv2 + 1, w - 2, y + 4, hv2 + 1, VOID)
    flat_roof(v, 0, hv1, w - 1, hv2, y + 4 * floors, "smooth_stone", "smooth_stone_slab")
    goods = rng.choice((("barrel", "bookshelf"), ("flower_pot", "potted_red_tulip"), ("hay_block", "pumpkin"),
                        ("packed_ice", "blue_ice"), ("barrel", "smoker"), ("cake", "barrel"), ("bookshelf", "lectern")))
    for u in range(1, w - 1, 2):
        for vv in (hv1 + 1, hv1 + 3):
            if vv < hv2 - 1:
                name = goods[(u + vv) % 2]
                props = {"facing": "up", "open": "false"} if name == "barrel" else (
                    {"facing": "south", "has_book": "false", "powered": "false"} if name == "lectern" else (
                        {"facing": "south", "lit": "false"} if name == "smoker" else {}))
                v.set(u, y + 1, vv, name, **props)
    if sign:
        v.sign(w // 2, y + 3, hv2 + 2, sign, facing="south") if hv2 + 2 < d else None


def konbini(v, rng):
    """Convenience store: glass front, coloured band, parking with bays."""
    w, d, y = v.w, v.d, v.y
    lot_ground(v, "gray_concrete")
    band = rng.choice((("lime_concrete", "white_concrete"), ("blue_concrete", "white_concrete"),
                       ("orange_concrete", "green_concrete"), ("red_concrete", "white_concrete")))
    bw = min(w - 2, 22)
    u1, u2 = (w - bw) // 2, (w - bw) // 2 + bw - 1
    v1, v2 = 1, min(d - 9, 13)
    if v2 - v1 < 6:
        return shophouse(v, rng, ["コンビニ", "Convenience"])
    v.fill(u1, y, v1, u2, y, v2, "smooth_quartz")
    box_walls(v, u1, v1, u2, v2, y + 1, y + 4, "white_concrete")
    v.fill(u1 + 1, y + 1, v2, u2 - 1, y + 3, v2, "glass")
    v.fill(u1, y + 4, v2, u2, y + 4, v2, band[0])
    v.fill(u1, y + 5, v2, u2, y + 5, v2, band[1])
    v.fill(u1 + 3, y + 1, v2, u1 + 4, y + 2, v2, VOID)
    flat_roof(v, u1, v1, u2, v2, y + 5, "smooth_stone", None)
    for u in range(u1 + 2, u2 - 1, 3):
        v.fill(u, y + 1, v1 + 2, u, y + 2, v2 - 4, "white_concrete")
        for vv in range(v1 + 2, v2 - 3, 2):
            v.set(u, y + 3, vv, "light", level="15", waterlogged="false")
    v.fill(u2 - 5, y + 1, v2 - 2, u2 - 1, y + 1, v2 - 2, "smooth_quartz")
    v.fill(u1 + 1, y + 1, v1 + 1, u1 + 6, y + 2, v1 + 1, "white_stained_glass")
    for u in range(u1, u2 + 1, 3):
        v.fill(u, y, v2 + 2, u, y, d - 2, "white_concrete")
        if rng.random() < 0.5 and u + 2 <= u2:
            from citylib import car as mkcar
            mkcar(v, u + 1, v2 + 3, y + 1, "z", rng=rng)
    vending(v, u2 + 1 if u2 + 1 < w else u2, v2 - 1, y + 1, "south", "red") if u2 + 1 < w else None
    v.sign(u1 + 1, y + 2, v2 + 1, ["コンビニ", "Open 24h"], facing="south")


def kids_park(v, rng):
    w, d, y = v.w, v.d, v.y
    lot_ground(v, "grass_block")
    v.fill(2, y, 2, w - 3, y, d - 3, "coarse_dirt")
    v.fill(3, y, 3, min(w - 4, 9), y, min(d - 4, 8), "sand")
    # swing frame
    su = w // 2
    for u in (su - 3, su + 3):
        v.fill(u, y + 1, d - 6, u, y + 4, d - 6, "red_concrete")
    v.fill(su - 3, y + 5, d - 6, su + 3, y + 5, d - 6, "red_concrete")
    for u in (su - 1, su + 1):
        v.fill(u, y + 3, d - 6, u, y + 4, d - 6, "chain", axis="y")
        slab(v, u, y + 2, d - 6, "oak")
    # slide
    v.fill(w - 6, y + 1, 3, w - 5, y + 3, 4, "yellow_concrete")
    for i in range(4):
        stair(v, w - 7 - i, y + 3 - i if y + 3 - i > y else y + 1, 3, "smooth_quartz", "east")
    for u in range(1, w - 1, 6):
        bench(v, u, 1, y + 1, "south", 2)
    v.fill(0, y + 1, 0, w - 1, y + 1, 0, "spruce_fence")
    v.fill(0, y + 1, 0, 0, y + 1, d - 1, "spruce_fence")
    v.fill(w - 1, y + 1, 0, w - 1, y + 1, d - 1, "spruce_fence")
    for u, vv in ((1, d - 2), (w - 2, d - 2), (1, 1), (w - 2, 1)):
        (sakura if rng.random() < 0.5 else tree)(v, u, vv, y + 1, rng=rng)
    v.sign(2, y + 1, d - 1, ["児童公園", "Playground"], rotation=0)


def shrine(v, rng):
    """Neighbourhood shrine: torii, approach, purification pavilion and a copper-roofed hall."""
    w, d, y = v.w, v.d, v.y
    lot_ground(v, "grass_block")
    cu = w // 2
    v.fill(cu - 2, y, 4, cu + 2, y, d - 1, "gravel")
    v.fill(cu - 1, y, 4, cu + 1, y, d - 1, "stone_bricks")
    # torii at the street
    tv = d - 3
    for u in (cu - 3, cu + 3):
        v.fill(u, y + 1, tv, u, y + 6, tv, "red_concrete")
        v.set(u, y + 1, tv, "black_concrete")
    v.fill(cu - 4, y + 5, tv, cu + 4, y + 5, tv, "red_concrete")
    v.fill(cu - 4, y + 7, tv, cu + 4, y + 7, tv, "red_concrete")
    v.fill(cu - 5, y + 8, tv, cu + 5, y + 8, tv, "polished_blackstone_slab", type="bottom", waterlogged="false")
    stair(v, cu - 6, y + 8, tv, "polished_blackstone", "east", "top")
    stair(v, cu + 6, y + 8, tv, "polished_blackstone", "west", "top")
    v.set(cu, y + 6, tv, "red_concrete")
    # guardian lions
    for u in (cu - 3, cu + 3):
        v.fill(u, y + 1, 12, u, y + 1, 12, "stone_bricks")
        v.set(u, y + 2, 12, "chiseled_stone_bricks")
        stair(v, u, y + 3, 12, "stone_brick", "north")
    # purification pavilion
    pu = cu + 5
    if pu + 3 < w:
        for du in (0, 3):
            for dv in (0, 3):
                v.fill(pu + du, y + 1, 14 + dv, pu + du, y + 3, 14 + dv, "dark_oak_log", axis="y")
        v.set(pu + 1, y + 1, 15, "water_cauldron", level="3")
        v.set(pu + 2, y + 1, 16, "water_cauldron", level="3")
        gable(v, pu, 14, pu + 3, 17, y + 4, "dark_oak", "x", 1)
    # hall
    hw = min(11, w - 6)
    hu1 = cu - hw // 2
    hu2 = hu1 + hw - 1
    v.fill(hu1 - 1, y + 1, 2, hu2 + 1, y + 1, 10, "stone_bricks")
    v.fill(hu1, y + 2, 3, hu2, y + 2, 9, "dark_oak_planks")
    box_walls(v, hu1, 3, hu2, 9, y + 3, y + 6, "white_concrete")
    corner_posts(v, hu1, 3, hu2, 9, y + 3, y + 6, "dark_oak_log")
    for u in range(hu1 + 1, hu2, 2):
        v.fill(u, y + 3, 9, u, y + 5, 9, "dark_oak_fence")
    v.fill(cu - 1, y + 3, 9, cu + 1, y + 5, 9, VOID)
    stairs(v, cu - 2, y + 2, 10, cu + 2, 10, "dark_oak", "north")
    v.set(cu, y + 3, 4, "gold_block")
    v.set(cu, y + 4, 4, "candle", candles="3", lit="true", waterlogged="false")
    light(v, cu, y + 5, 6)
    v.fill(hu1, y + 7, 3, hu2, y + 7, 9, "dark_oak_planks")
    gable(v, hu1, 3, hu2, 9, y + 8, "oxidized_cut_copper", "x", 2, "dark_oak_planks")
    # crossed finials on the ridge ends
    for u in (hu1 - 2, hu2 + 2):
        v.set(u, y + 12, 6, "dark_oak_fence")
        v.set(u, y + 13, 6, "dark_oak_fence")
    # sacred grove
    for u, vv in ((2, 2), (w - 3, 2), (2, d // 2), (w - 3, d // 2)):
        tree(v, u, vv, y + 1, rng.choice(("oak", "dark_oak", "spruce")), rng, 1.3)
    v.sign(cu - 4, y + 1, d - 1, ["稲荷神社", "Shrine"], rotation=0)


def subdivide(x1, z1, x2, z2, rng, faces="ns", lot=(11, 16), depth=(16, 20)):
    """Split a block into street-facing lots. faces: which block sides front a road."""
    lots = []
    width, height = x2 - x1 + 1, z2 - z1 + 1
    if width >= height:
        rows = []
        row_d = min(rng.randint(*depth), height // 2 if "n" in faces and "s" in faces else height)
        if "n" in faces:
            rows.append((z1, z1 + row_d - 1, "n"))
        if "s" in faces:
            rows.append((z2 - row_d + 1, z2, "s"))
        for za, zb, front in rows:
            x = x1
            while x <= x2:
                lw = rng.randint(*lot)
                if x2 - (x + lw - 1) < lot[0]:
                    lw = x2 - x + 1
                lots.append((x, za, x + lw - 1, zb, front))
                x += lw
        inner = (x1, rows[0][1] + 1 if rows and rows[0][2] == "n" else z1,
                 x2, rows[-1][0] - 1 if rows and rows[-1][2] == "s" else z2)
    else:
        cols = []
        col_d = min(rng.randint(*depth), width // 2 if "w" in faces and "e" in faces else width)
        if "w" in faces:
            cols.append((x1, x1 + col_d - 1, "w"))
        if "e" in faces:
            cols.append((x2 - col_d + 1, x2, "e"))
        for xa, xb, front in cols:
            z = z1
            while z <= z2:
                lw = rng.randint(*lot)
                if z2 - (z + lw - 1) < lot[0]:
                    lw = z2 - z + 1
                lots.append((xa, z, xb, z + lw - 1, front))
                z += lw
        inner = (cols[0][1] + 1 if cols and cols[0][2] == "w" else x1, z1,
                 cols[-1][0] - 1 if cols and cols[-1][2] == "e" else x2, z2)
    return lots, inner


def fill_lots(g, lots, rng, mix=None):
    mix = mix or {"house": 0.82, "apartment": 0.08, "parking": 0.04, "garden": 0.06}
    keys, weights = zip(*mix.items())
    for (x1, z1, x2, z2, front) in lots:
        v = View.lot(g, x1, z1, x2, z2, front)
        kind = rng.choices(keys, weights)[0]
        if kind == "apartment" and v.w >= 18 and v.d >= 15:
            apartment(v, rng)
        elif kind == "parking" and v.w >= 8:
            parking_lot(v, rng)
        elif kind == "garden":
            garden_lot(v, rng)
        elif kind == "shop":
            shophouse(v, rng)
        else:
            jhouse(v, rng)
