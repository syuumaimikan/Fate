"""Voxel tools for the tiled Grail War district templates built by tools/gen_cities.py.

A district is a numpy grid of palette indices. Index 0 is "void" (never written, so the placer's
prepared terrain shows through), index 1 is explicit air. The grid is cut into 64x64 column tiles
that DistrictPlacer.java places one per tick.
"""
import gzip
import json
import math
import struct
from pathlib import Path
from random import Random

import numpy as np

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
DATA_VERSION = 3955
VOID, AIR = 0, 1
TILE = 64

FACINGS = ("north", "east", "south", "west")
WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped"}
FULL = {
    "deepslate_tile": "deepslate_tiles", "stone_brick": "stone_bricks", "brick": "bricks", "mud_brick": "mud_bricks",
    "nether_brick": "nether_bricks", "red_nether_brick": "red_nether_bricks", "prismarine_brick": "prismarine_bricks",
    "polished_blackstone_brick": "polished_blackstone_bricks", "deepslate_brick": "deepslate_bricks",
    "quartz": "quartz_block", "end_stone_brick": "end_stone_bricks", "tuff_brick": "tuff_bricks",
    "mossy_stone_brick": "mossy_stone_bricks",
}


def full(mat):
    if mat in WOODS:
        return mat + "_planks"
    return FULL.get(mat, mat)


def turn(facing, k):
    return FACINGS[(FACINGS.index(facing) + k) % 4]


# ---------------------------------------------------------------------------------------------- NBT
def _s(value):
    value = value.encode("utf-8")
    return struct.pack(">H", len(value)) + value


def tag(kind, name, payload):
    return bytes([kind]) + _s(name) + payload


def compound(*tags):
    return b"".join(tags) + b"\0"


def list_of(kind, values):
    return bytes([kind]) + struct.pack(">i", len(values)) + b"".join(values)


def integer(v):
    return struct.pack(">i", v)


def string(v):
    return _s(v)


REC_HEAD = np.frombuffer(b"\x09" + _s("pos") + b"\x03" + struct.pack(">i", 3), np.uint8)
REC_STATE = np.frombuffer(b"\x03" + _s("state"), np.uint8)


def sign_nbt(lines, color="black", glow=False):
    lines = (list(lines) + ["", "", "", ""])[:4]
    face = compound(
        tag(9, "messages", list_of(8, [_s(json.dumps({"text": line}, ensure_ascii=False)) for line in lines])),
        tag(8, "color", _s(color)),
        tag(1, "has_glowing_text", bytes([1 if glow else 0])),
    )
    return compound(tag(8, "id", _s("minecraft:sign")), tag(10, "front_text", face), tag(10, "back_text", face),
                    tag(1, "is_waxed", b"\x01"))


# --------------------------------------------------------------------------------------------- grid
class Grid:
    def __init__(self, name, width, depth, height, ground, seed):
        assert width % TILE == 0 and depth % TILE == 0
        self.label, self.W, self.D, self.H, self.G = name, width, depth, height, ground
        self.a = np.zeros((width, height, depth), np.uint16)
        self.pal = [("void", ()), ("minecraft:air", ())]
        self.ids = {self.pal[1]: AIR}
        self.nbt = {}
        self.marks = {}
        self.rng = Random(seed)
        self.top = np.full((width, depth), ground, np.int32)

    # -- palette
    def s(self, name, **props):
        if isinstance(name, (int, np.integer)):
            return int(name)
        if ":" not in name:
            name = "minecraft:" + name
        key = (name, tuple(sorted((k, str(v).lower()) for k, v in props.items())))
        index = self.ids.get(key)
        if index is None:
            index = len(self.pal)
            self.pal.append(key)
            self.ids[key] = index
        return index

    def name(self, x, y, z):
        return self.pal[self.a[x, y, z]][0] if self.inside(x, y, z) else None

    def inside(self, x, y, z):
        return 0 <= x < self.W and 0 <= y < self.H and 0 <= z < self.D

    # -- writing
    def set(self, x, y, z, block, **props):
        if 0 <= x < self.W and 0 <= y < self.H and 0 <= z < self.D:
            self.a[x, y, z] = self.s(block, **props)

    def fill(self, x1, y1, z1, x2, y2, z2, block, **props):
        x1, x2 = sorted((x1, x2))
        y1, y2 = sorted((y1, y2))
        z1, z2 = sorted((z1, z2))
        x1, y1, z1 = max(x1, 0), max(y1, 0), max(z1, 0)
        x2, y2, z2 = min(x2, self.W - 1), min(y2, self.H - 1), min(z2, self.D - 1)
        if x1 > x2 or y1 > y2 or z1 > z2:
            return
        self.a[x1:x2 + 1, y1:y2 + 1, z1:z2 + 1] = self.s(block, **props)

    def replace(self, x1, y1, z1, x2, y2, z2, block, only=(VOID,), **props):
        x1, x2 = sorted((x1, x2))
        y1, y2 = sorted((y1, y2))
        z1, z2 = sorted((z1, z2))
        x1, y1, z1 = max(x1, 0), max(y1, 0), max(z1, 0)
        x2, y2, z2 = min(x2, self.W - 1), min(y2, self.H - 1), min(z2, self.D - 1)
        if x1 > x2 or y1 > y2 or z1 > z2:
            return
        view = self.a[x1:x2 + 1, y1:y2 + 1, z1:z2 + 1]
        view[np.isin(view, [self.s(o) for o in only])] = self.s(block, **props)

    def sign(self, x, y, z, lines, facing=None, rotation=0, wood="dark_oak", glow=False, color="black"):
        if facing:
            self.set(x, y, z, f"{wood}_wall_sign", facing=facing, waterlogged="false")
        else:
            self.set(x, y, z, f"{wood}_sign", rotation=rotation, waterlogged="false")
        if self.inside(x, y, z):
            self.nbt[x, y, z] = sign_nbt(lines, color, glow)

    def mark(self, key, x, y, z):
        self.marks[key] = [int(x), int(y), int(z)]

    # -- terrain
    def raise_column(self, x, z, height, top="grass_block", under="dirt", core="stone"):
        """Raise the ground at (x, z) to height blocks above the base ground level."""
        if not (0 <= x < self.W and 0 <= z < self.D) or height <= 0:
            return
        g = self.G
        self.a[x, g + 1:g + height - 2, z] = self.s(core) if height > 3 else self.s(under)
        self.a[x, max(g + 1, g + height - 2):g + height, z] = self.s(under)
        self.a[x, g, z] = self.s(under)
        self.a[x, g + height, z] = self.s(top)
        self.top[x, z] = g + height

    # -- output
    def write(self, folder, manifest_extra=None):
        out = ROOT / "data/grailwar/structure" / folder
        out.mkdir(parents=True, exist_ok=True)
        for old in out.glob("*.nbt"):
            old.unlink()
        tiles = []
        nonzero_y = np.nonzero(self.a.any(axis=(0, 2)))[0]
        height = int(nonzero_y.max()) + 1
        for tx in range(self.W // TILE):
            for tz in range(self.D // TILE):
                sub = self.a[tx * TILE:(tx + 1) * TILE, :height, tz * TILE:(tz + 1) * TILE]
                if not sub.any():
                    continue
                self._write_tile(out / f"t_{tx}_{tz}.nbt", sub, tx * TILE, tz * TILE)
                tiles.append([tx, tz])
        manifest = {
            "structure": f"grailwar:{folder}/t_%d_%d", "tile": TILE, "size": [self.W, height, self.D],
            "ground": self.G, "tiles": tiles, "landmarks": self.marks,
        }
        manifest.update(manifest_extra or {})
        path = ROOT / "data/grailwar/districts" / f"{folder}.json"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(manifest, ensure_ascii=False, indent=1), encoding="utf-8")
        return manifest

    def _write_tile(self, path, sub, ox, oz):
        xs, ys, zs = np.nonzero(sub)
        values = sub[xs, ys, zs]
        used, local = np.unique(values, return_inverse=True)
        states = []
        for index in used:
            name, props = self.pal[index]
            entry = [tag(8, "Name", _s(name))]
            if props:
                entry.append(tag(10, "Properties", compound(*(tag(8, k, _s(v)) for k, v in props))))
            states.append(compound(*entry))
        special = [(x - ox, y, z - oz) for (x, y, z) in self.nbt if ox <= x < ox + TILE and oz <= z < oz + TILE
                   and y < sub.shape[1] and sub[x - ox, y, z - oz] != VOID]
        mask = np.ones(len(xs), bool)
        extra = []
        if special:
            lookup = {(int(x), int(y), int(z)): i for i, (x, y, z) in enumerate(zip(xs, ys, zs))}
            for pos in special:
                i = lookup[pos]
                mask[i] = False
                extra.append(compound(tag(9, "pos", list_of(3, [integer(v) for v in pos])),
                                      tag(3, "state", integer(int(local[i]))),
                                      tag(10, "nbt", self.nbt[pos[0] + ox, pos[1], pos[2] + oz])))
        n = int(mask.sum())
        rec = np.empty((n, 36), np.uint8)
        rec[:, 0:11] = REC_HEAD
        for col, arr in ((11, xs), (15, ys), (19, zs)):
            rec[:, col:col + 4] = arr[mask].astype(">i4").view(np.uint8).reshape(n, 4)
        rec[:, 23:31] = REC_STATE
        rec[:, 31:35] = local[mask].astype(">i4").view(np.uint8).reshape(n, 4)
        rec[:, 35] = 0
        blocks = b"\x0a" + struct.pack(">i", n + len(extra)) + rec.tobytes() + b"".join(extra)
        body = (tag(3, "DataVersion", integer(DATA_VERSION))
                + tag(9, "size", list_of(3, [integer(TILE), integer(sub.shape[1]), integer(TILE)]))
                + tag(9, "palette", list_of(10, states))
                + b"\x09" + _s("blocks") + blocks
                + tag(9, "entities", list_of(10, [])))
        nbt = b"\x0a" + _s("") + body + b"\0"
        path.write_bytes(gzip.compress(nbt, compresslevel=9, mtime=0))


# ------------------------------------------------------------------------------- rotated local frame
class View:
    """A rotated local frame on a lot. u runs along the street front, v runs from the back (0) to the front
    (d - 1). rot counts clockwise quarter turns: 0 = front faces south, 1 = west, 2 = north, 3 = east."""

    def __init__(self, grid, x, z, w, d, rot=0, y=None):
        self.g, self.x, self.z, self.w, self.d, self.rot = grid, x, z, w, d, rot % 4
        self.y = grid.G if y is None else y
        self.rng = grid.rng

    @staticmethod
    def lot(grid, x1, z1, x2, z2, front, y=None):
        rot = {"s": 0, "w": 1, "n": 2, "e": 3}[front]
        wx, dz = x2 - x1 + 1, z2 - z1 + 1
        w, d = (wx, dz) if rot % 2 == 0 else (dz, wx)
        return View(grid, x1, z1, w, d, rot, y)

    def to(self, u, v):
        r, w, d = self.rot, self.w, self.d
        if r == 0:
            return self.x + u, self.z + v
        if r == 1:
            return self.x + d - 1 - v, self.z + u
        if r == 2:
            return self.x + w - 1 - u, self.z + d - 1 - v
        return self.x + v, self.z + w - 1 - u

    def _props(self, props):
        if not props:
            return props
        props = dict(props)
        if "facing" in props and props["facing"] in FACINGS:
            props["facing"] = turn(props["facing"], self.rot)
        if "axis" in props and self.rot % 2 and props["axis"] in ("x", "z"):
            props["axis"] = "z" if props["axis"] == "x" else "x"
        if "rotation" in props:
            props["rotation"] = str((int(props["rotation"]) + 4 * self.rot) % 16)
        return props

    def set(self, u, y, v, block, **props):
        x, z = self.to(u, v)
        self.g.set(x, y, z, block, **self._props(props))

    def fill(self, u1, y1, v1, u2, y2, v2, block, **props):
        x1, z1 = self.to(u1, v1)
        x2, z2 = self.to(u2, v2)
        self.g.fill(x1, y1, z1, x2, y2, z2, block, **self._props(props))

    def replace(self, u1, y1, v1, u2, y2, v2, block, only=(VOID,), **props):
        x1, z1 = self.to(u1, v1)
        x2, z2 = self.to(u2, v2)
        self.g.replace(x1, y1, z1, x2, y2, z2, block, only, **self._props(props))

    def name(self, u, y, v):
        x, z = self.to(u, v)
        return self.g.name(x, y, z)

    def sign(self, u, y, v, lines, facing=None, rotation=0, **kw):
        x, z = self.to(u, v)
        self.g.sign(x, y, z, lines, turn(facing, self.rot) if facing else None, (rotation + 4 * self.rot) % 16, **kw)

    def mark(self, key, u, y, v):
        x, z = self.to(u, v)
        self.g.mark(key, x, y, z)

    def sub(self, u, v, w, d, rot=0):
        """A nested frame whose front faces local `rot` quarter turns from this frame's front."""
        corners = [self.to(u, v), self.to(u + w - 1, v + d - 1)]
        x1, x2 = sorted(c[0] for c in corners)
        z1, z2 = sorted(c[1] for c in corners)
        total = (self.rot + rot) % 4
        ww, dd = (w, d) if rot % 2 == 0 else (d, w)
        return View(self.g, x1, z1, ww, dd, total, self.y)


# ------------------------------------------------------------------------------ shared block helpers
def stair(c, x, y, z, mat, facing, half="bottom"):
    c.set(x, y, z, f"{mat}_stairs", facing=facing, half=half, shape="straight", waterlogged="false")


def slab(c, x, y, z, mat, kind="bottom"):
    c.set(x, y, z, f"{mat}_slab", type=kind, waterlogged="false")


def slabs(c, x1, y, z1, x2, z2, mat, kind="bottom"):
    c.fill(x1, y, z1, x2, y, z2, f"{mat}_slab", type=kind, waterlogged="false")


def stairs(c, x1, y, z1, x2, z2, mat, facing, half="bottom"):
    c.fill(x1, y, z1, x2, y, z2, f"{mat}_stairs", facing=facing, half=half, shape="straight", waterlogged="false")


def door(c, x, y, z, mat, facing, hinge="left", open_=False):
    for half, dy in (("lower", 0), ("upper", 1)):
        c.set(x, y + dy, z, f"{mat}_door", facing=facing, half=half, hinge=hinge, open=str(open_).lower(), powered="false")


def light(c, x, y, z, level=15):
    c.set(x, y, z, "light", level=level, waterlogged="false")


def leaves(kind):
    return f"{kind}_leaves"


def leaf(c, x, y, z, kind):
    c.set(x, y, z, f"{kind}_leaves", persistent="true", distance="1", waterlogged="false")


def log(c, x, y, z, kind, axis="y"):
    name = "mangrove_log" if kind == "mangrove" else ("cherry_log" if kind == "cherry" else f"{kind}_log")
    c.set(x, y, z, name, axis=axis)


# ------------------------------------------------------------------------------------------- roofs
def gable(c, x1, z1, x2, z2, y, mat, axis="x", over=1, wall=None, pitch=1.0, cap=True):
    """Gable roof whose ridge runs along `axis`; returns the ridge height."""
    if axis == "x":
        a1, a2, b1, b2 = x1 - over, x2 + over, z1 - over, z2 + over
    else:
        a1, a2, b1, b2 = z1 - over, z2 + over, x1 - over, x2 + over
    span = b2 - b1 + 1
    half = span // 2

    def put_row(b, yy, kind, facing=None):
        if axis == "x":
            if kind == "stairs":
                stairs(c, a1, yy, b, a2, b, mat, facing)
            elif kind == "slab":
                slabs(c, a1, yy, b, a2, b, mat)
            else:
                c.fill(a1, yy, b, a2, yy, b, full(mat))
        else:
            if kind == "stairs":
                stairs(c, b, yy, a1, b, a2, mat, facing)
            elif kind == "slab":
                slabs(c, b, yy, a1, b, a2, mat)
            else:
                c.fill(b, yy, a1, b, yy, a2, full(mat))

    lo, hi = ("north", "south") if axis == "x" else ("west", "east")
    top = y
    for i in range(half):
        if pitch >= 1:
            yy, kind = y + i, "stairs"
        else:
            yy, kind = y + i // 2, ("slab" if i % 2 == 0 else "stairs")
        put_row(b1 + i, yy, kind, hi)
        put_row(b2 - i, yy, kind, lo)
        top = yy
        if wall:
            for b in (b1 + i, b2 - i):
                if (z1 if axis == "x" else x1) <= b <= (z2 if axis == "x" else x2) and yy > y:
                    for end in ((x1, x2) if axis == "x" else (z1, z2)):
                        if axis == "x":
                            c.fill(end, y, b, end, yy - 1 if kind == "stairs" or pitch >= 1 else yy - 1, b, wall)
                        else:
                            c.fill(b, y, end, b, yy - 1, end, wall)
    if span % 2:
        mid = b1 + half
        if pitch >= 1:
            ridge = y + half - 1 if half else y
            put_row(mid, ridge, "full")
            if cap:
                put_row(mid, ridge + 1, "slab")
            top = ridge + 1
        else:
            ridge = y + (half - 1) // 2 if half else y
            put_row(mid, ridge + (1 if half % 2 == 0 else 0), "slab" if half % 2 == 0 else "full")
            top = ridge + 1
        if wall:
            for end in ((x1, x2) if axis == "x" else (z1, z2)):
                if axis == "x":
                    c.fill(end, y, mid, end, top - 1, mid, wall)
                else:
                    c.fill(mid, y, end, mid, top - 1, end, wall)
    elif cap and pitch >= 1 and half:
        put_row(b1 + half - 1, y + half, "slab")
        put_row(b2 - half + 1, y + half, "slab")
        top = y + half
    return top


def hip(c, x1, z1, x2, z2, y, mat, over=1, levels=None, fill_core=None):
    """Hipped roof built from rings of stairs facing inward; DistrictPlacer fixes the corner shapes."""
    a1, b1, a2, b2 = x1 - over, z1 - over, x2 + over, z2 + over
    k = 0
    while a1 <= a2 and b1 <= b2 and (levels is None or k < levels):
        yy = y + k
        if a2 - a1 >= 1 and b2 - b1 >= 1:
            stairs(c, a1, yy, b1, a2, b1, mat, "south")
            stairs(c, a1, yy, b2, a2, b2, mat, "north")
            if b2 - b1 >= 2:
                stairs(c, a1, yy, b1 + 1, a1, b2 - 1, mat, "east")
                stairs(c, a2, yy, b1 + 1, a2, b2 - 1, mat, "west")
            if fill_core and k > 0:
                c.fill(a1 + 1, yy - 1, b1 + 1, a2 - 1, yy - 1, b2 - 1, fill_core)
        else:
            slabs(c, a1, yy, b1, a2, b2, mat)
        a1, b1, a2, b2 = a1 + 1, b1 + 1, a2 - 1, b2 - 1
        k += 1
    return y + k, (a1, b1, a2, b2)


def irimoya(c, x1, z1, x2, z2, y, mat, over=2, hip_levels=2, gable_wall="dark_oak_planks"):
    """Hip-and-gable roof: a hipped skirt with a gabled upper part along the long axis."""
    top, (a1, b1, a2, b2) = hip(c, x1, z1, x2, z2, y, mat, over, levels=hip_levels)
    if a1 > a2 or b1 > b2:
        return top
    axis = "x" if (a2 - a1) >= (b2 - b1) else "z"
    # the gable sits one block inside the last hip ring so the eave line stays continuous
    ridge = gable(c, a1, b1, a2, b2, top, mat, axis, over=0, wall=gable_wall)
    return ridge


def flat_roof(c, x1, z1, x2, z2, y, mat="smooth_stone", parapet="smooth_stone_slab", rail=None):
    c.fill(x1, y, z1, x2, y, z2, mat)
    if parapet:
        for (a, b, cc, d) in ((x1, z1, x2, z1), (x1, z2, x2, z2), (x1, z1, x1, z2), (x2, z1, x2, z2)):
            c.fill(a, y + 1, b, cc, y + 1, d, parapet, **({"type": "bottom"} if parapet.endswith("_slab") else {}))
    if rail:
        for (a, b, cc, d) in ((x1, z1, x2, z1), (x1, z2, x2, z2), (x1, z1, x1, z2), (x2, z1, x2, z2)):
            c.fill(a, y + 1, b, cc, y + 2, d, rail)


def pyramid(c, x1, z1, x2, z2, y, mat, steep=1):
    """Steep spire: square rings of full blocks shrinking every `steep` levels, tipped by a rod."""
    k = 0
    while x1 + k <= x2 - k and z1 + k <= z2 - k:
        for s in range(steep):
            yy = y + k * steep + s
            a1, b1, a2, b2 = x1 + k, z1 + k, x2 - k, z2 - k
            c.fill(a1, yy, b1, a2, yy, b1, mat)
            c.fill(a1, yy, b2, a2, yy, b2, mat)
            c.fill(a1, yy, b1, a1, yy, b2, mat)
            c.fill(a2, yy, b1, a2, yy, b2, mat)
        k += 1
    return y + k * steep


# ------------------------------------------------------------------------------------------- walls
def box_walls(c, x1, z1, x2, z2, y1, y2, mat):
    c.fill(x1, y1, z1, x2, y2, z1, mat)
    c.fill(x1, y1, z2, x2, y2, z2, mat)
    c.fill(x1, y1, z1, x1, y2, z2, mat)
    c.fill(x2, y1, z1, x2, y2, z2, mat)


def windows(c, x1, z1, x2, z2, y, h, glass, period=3, width=1, offset=1, sides="nesw", margin=1):
    """Cuts window openings with `glass` into the walls of the box x1..x2/z1..z2."""
    for side in sides:
        if side in "ns":
            z = z1 if side == "n" else z2
            for x in range(x1 + margin + offset, x2 - margin + 1):
                if (x - x1 - margin - offset) % period < width and x <= x2 - margin:
                    c.fill(x, y, z, x, y + h - 1, z, glass)
        else:
            x = x1 if side == "w" else x2
            for z in range(z1 + margin + offset, z2 - margin + 1):
                if (z - z1 - margin - offset) % period < width:
                    c.fill(x, y, z, x, y + h - 1, z, glass)


def corner_posts(c, x1, z1, x2, z2, y1, y2, mat):
    for x in (x1, x2):
        for z in (z1, z2):
            c.fill(x, y1, z, x, y2, z, mat)


def interior_lights(c, x1, z1, x2, z2, y, step=6, level=14):
    for x in range(x1 + step // 2, x2, step):
        for z in range(z1 + step // 2, z2, step):
            light(c, x, y, z, level)


# ------------------------------------------------------------------------------------------- trees
def blob(c, cx, cy, cz, rx, ry, rz, kind, rng, holes=0.12, flat_bottom=False):
    for dx in range(-rx, rx + 1):
        for dz in range(-rz, rz + 1):
            for dy in range(-ry, ry + 1):
                if flat_bottom and dy < -1:
                    continue
                d = (dx / (rx + 0.5)) ** 2 + (dy / (ry + 0.5)) ** 2 + (dz / (rz + 0.5)) ** 2
                if d <= 1 and not (d > 0.6 and rng.random() < holes):
                    leaf(c, cx + dx, cy + dy, cz + dz, kind)


def tree(c, x, z, y, kind="oak", rng=None, size=1.0):
    rng = rng or Random(x * 31 + z)
    h = int(rng.randint(4, 6) * size)
    r = max(2, int(round(2.4 * size)))
    blob(c, x, y + h, z, r, max(2, r - 1), r, kind, rng)
    c.fill(x, y, z, x, y + h - 1, z, "mangrove_log" if kind == "mangrove" else f"{kind}_log", axis="y")
    if size > 1.2:
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if rng.random() < 0.6:
                log(c, x + dx * 2, y + h - 1, z + dz * 2, kind, "x" if dx else "z")
                log(c, x + dx, y + h - 2, z + dz, kind, "x" if dx else "z")


def sakura(c, x, z, y, rng=None, size=1.0):
    """A spreading cherry tree with a wide, flattened pink crown."""
    rng = rng or Random(x * 17 + z * 7)
    h = int(rng.randint(4, 5) * size)
    c.fill(x, y, z, x, y + h - 1, z, "cherry_log", axis="y")
    r = max(3, int(round(3.4 * size)))
    for dx, dz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        if rng.random() < 0.8:
            c.set(x + dx, y + h - 1, z + dz, "cherry_wood", axis="y")
            c.set(x + 2 * dx, y + h, z + 2 * dz, "cherry_wood", axis="y")
    blob(c, x, y + h + 1, z, r, 2, r, "cherry", rng, holes=0.18, flat_bottom=True)


def pine(c, x, z, y, rng=None):
    """Garden pine: a leaning trunk with flat, layered pads of needles."""
    rng = rng or Random(x * 13 + z * 5)
    h = rng.randint(5, 7)
    dx, dz = rng.choice(((1, 0), (-1, 0), (0, 1), (0, -1)))
    px, pz = x, z
    for i in range(h):
        if i in (2, 4):
            px, pz = px + dx, pz + dz
        c.set(px, y + i, pz, "spruce_log", axis="y")
    for i, (ox, oz, oy, r) in enumerate(((0, 0, h, 2), (-dx * 2 - dz, -dz * 2 - dx, h - 2, 2), (dz * 2, dx * 2, h - 3, 1))):
        cx, cz = px + ox, pz + oz
        if i:
            log(c, (px + cx) // 2, y + oy, (pz + cz) // 2, "spruce", "x" if ox else "z")
        for ax in range(-r - 1, r + 2):
            for az in range(-r - 1, r + 2):
                if ax * ax + az * az <= (r + 0.6) ** 2:
                    leaf(c, cx + ax, y + oy + 1, cz + az, "spruce")
                    if ax * ax + az * az <= r * r * 0.4:
                        leaf(c, cx + ax, y + oy + 2, cz + az, "spruce")


def conifer(c, x, z, y, rng=None, h=None):
    rng = rng or Random(x * 7 + z * 3)
    h = h or rng.randint(8, 12)
    c.fill(x, y, z, x, y + h - 1, z, "spruce_log", axis="y")
    for i in range(2, h + 1):
        r = max(0, int((h - i) / 3.2 + (0.8 if i % 2 else 0)))
        for ax in range(-r, r + 1):
            for az in range(-r, r + 1):
                if abs(ax) + abs(az) <= r + (1 if r > 1 else 0) and (ax or az or i >= h):
                    leaf(c, x + ax, y + i, z + az, "spruce")
    leaf(c, x, y + h, z, "spruce")


def bush(c, x, z, y, kind="azalea", r=1, rng=None):
    rng = rng or Random(x * 3 + z)
    for dx in range(-r, r + 1):
        for dz in range(-r, r + 1):
            if abs(dx) + abs(dz) <= r + 0.5:
                leaf(c, x + dx, y, z + dz, kind if kind != "azalea" or rng.random() < 0.7 else "flowering_azalea")
                if abs(dx) + abs(dz) == 0 and r > 1:
                    leaf(c, x, y + 1, z, kind)


def hedge(c, x1, z1, x2, z2, y, kind="oak", h=1):
    for yy in range(y, y + h):
        c.fill(x1, yy, z1, x2, yy, z2, f"{kind}_leaves", persistent="true", distance="1", waterlogged="false")


# --------------------------------------------------------------------------------------- furniture
def stone_lantern(c, x, z, y):
    c.set(x, y, z, "stone_brick_wall")
    c.set(x, y + 1, z, "stone_brick_wall")
    c.set(x, y + 2, z, "lantern", hanging="false", waterlogged="false")
    slab(c, x, y + 3, z, "stone_brick")


def street_light(c, x, z, y, facing="east", h=6, reach=2):
    """Pole with an arm over the road ending in a downward LED rod."""
    c.fill(x, y, z, x, y + h - 1, z, "polished_deepslate_wall")
    c.set(x, y + h, z, "polished_deepslate")
    dx, dz = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}[facing]
    for i in range(1, reach + 1):
        slab(c, x + dx * i, y + h, z + dz * i, "polished_deepslate", "top")
    c.set(x + dx * reach, y + h - 1, z + dz * reach, "end_rod", facing="down")


def lamp_post(c, x, z, y, h=3, head="lantern"):
    c.fill(x, y, z, x, y + h - 1, z, "dark_oak_fence")
    if head == "lantern":
        c.set(x, y + h, z, "lantern", hanging="false", waterlogged="false")
    else:
        c.set(x, y + h, z, head)


def utility_pole(c, x, z, y, axis="x", h=9):
    c.fill(x, y, z, x, y + h - 1, z, "andesite_wall")
    c.set(x, y + h - 2, z, "polished_andesite")
    if axis == "x":
        c.fill(x - 1, y + h - 2, z, x + 1, y + h - 2, z, "polished_andesite_slab", type="top", waterlogged="false")
    else:
        c.fill(x, y + h - 2, z - 1, x, y + h - 2, z + 1, "polished_andesite_slab", type="top", waterlogged="false")
    c.set(x, y + h - 2, z, "polished_andesite")
    c.set(x, y + h - 4, z, "iron_block" if (x + z) % 3 == 0 else "andesite_wall")


def bench(c, x, z, y, facing="north", length=2, axis="x"):
    for i in range(length):
        if axis == "x":
            stair(c, x + i, y, z, "spruce", facing)
        else:
            stair(c, x, y, z + i, "spruce", facing)


def vending(c, x, z, y, facing, color="red"):
    c.set(x, y, z, f"{color}_concrete")
    c.set(x, y + 1, z, "white_concrete")
    dx, dz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[facing]
    c.set(x + dx, y + 1, z + dz, "light_blue_stained_glass_pane")
    light(c, x + dx, y + 1, z + dz, 10)


def car(c, x, z, y, axis="x", color=None, rng=None):
    """A 4x2 parked car: body, tinted cabin, hood and boot slabs."""
    rng = rng or Random(x * 5 + z * 11)
    color = color or rng.choice(("white", "white", "black", "gray", "light_gray", "red", "blue", "silver", "cyan"))
    body = {"white": "smooth_quartz", "black": "polished_blackstone", "gray": "polished_andesite",
            "light_gray": "smooth_stone", "red": "red_nether_brick", "blue": "dark_prismarine",
            "silver": "polished_diorite", "cyan": "prismarine_brick", "yellow": "cut_sandstone"}[color]
    slabname = {"smooth_stone": "smooth_stone", "cut_sandstone": "cut_sandstone"}.get(body, body)
    full_body = full(body)
    for i in range(4):
        for j in range(2):
            px, pz = (x + i, z + j) if axis == "x" else (x + j, z + i)
            c.set(px, y, pz, full_body)
            if i in (1, 2):
                c.set(px, y + 1, pz, "black_stained_glass")
            else:
                slab(c, px, y + 1, pz, slabname)


def bus(c, x, z, y, axis="x", length=10, stripe="lime_concrete"):
    for i in range(length):
        for j in range(3):
            px, pz = (x + i, z + j) if axis == "x" else (x + j, z + i)
            c.set(px, y, pz, "white_concrete")
            c.set(px, y + 1, pz, stripe)
            c.set(px, y + 2, pz, "gray_stained_glass" if 0 < i < length - 1 and j != 1 else "white_concrete")
            c.set(px, y + 3, pz, "white_concrete" if j != 1 else "smooth_quartz")


def container(c, x, z, y, axis, color, length=6):
    body = f"{color}_concrete"
    rib = f"{color}_terracotta"
    for i in range(length):
        for j in range(3):
            for k in range(3):
                px, pz = (x + i, z + j) if axis == "x" else (x + j, z + i)
                c.set(px, y + k, pz, rib if i % 2 and 0 < i < length - 1 else body)


# ------------------------------------------------------------------------------------------ preview
COLORS = [
    ("red_sand", (190, 103, 40)), ("orange_terracotta", (162, 84, 38)), ("brown_terracotta", (77, 51, 36)),
    ("white_terracotta", (210, 178, 161)), ("cactus", (85, 127, 43)),
    ("water", (52, 94, 170)), ("cherry_leaves", (236, 170, 205)), ("flowering_azalea", (150, 120, 160)),
    ("leaves", (64, 120, 48)), ("grass_block", (98, 148, 66)), ("moss", (90, 120, 50)),
    ("gray_concrete_powder", (72, 74, 78)), ("gray_concrete", (62, 66, 70)), ("light_gray_concrete", (140, 140, 134)),
    ("white_concrete", (210, 214, 214)), ("yellow_concrete", (230, 180, 40)), ("red_concrete", (150, 36, 34)),
    ("black", (30, 30, 34)), ("deepslate_tile", (58, 58, 62)), ("deepslate", (80, 80, 84)),
    ("glass", (170, 210, 225)), ("quartz", (232, 228, 220)), ("smooth_stone", (160, 160, 160)),
    ("stone_brick", (122, 122, 122)), ("andesite", (136, 136, 136)), ("stone", (125, 125, 125)),
    ("gravel", (130, 124, 120)), ("sand", (218, 206, 160)), ("dirt", (134, 96, 67)), ("path", (148, 122, 72)),
    ("brick", (150, 90, 74)), ("spruce", (114, 84, 48)), ("dark_oak", (66, 43, 20)), ("oak", (162, 130, 78)),
    ("birch", (192, 175, 121)), ("bamboo", (196, 176, 90)), ("cherry", (226, 178, 172)), ("terracotta", (170, 110, 90)),
    ("prismarine", (60, 110, 100)), ("copper", (120, 160, 130)), ("blackstone", (42, 36, 40)),
    ("lantern", (250, 210, 120)), ("froglight", (250, 230, 170)), ("sea_lantern", (210, 230, 220)),
    ("rail", (120, 110, 100)), ("wool", (220, 220, 220)), ("iron", (200, 200, 200)), ("mud", (120, 100, 80)),
]


def color_of(name):
    for key, rgb in COLORS:
        if key in name:
            return rgb
    return (150, 150, 150)


def preview(grid, path, scale=2):
    """Top-down map with hill shading (debug aid for the generator)."""
    from PIL import Image
    colors = np.array([color_of(n) for n, _ in grid.pal], np.float32)
    colors[0] = colors[1] = 0
    solid = grid.a > AIR
    passable = np.isin(grid.a, [i for i, (n, p) in enumerate(grid.pal)
                                if n.endswith(("light", "air")) or n == "void"])
    solid &= ~passable
    H = grid.a.shape[1]
    top = H - 1 - np.argmax(solid[:, ::-1, :], axis=1)
    has = solid.any(axis=1)
    idx = np.take_along_axis(grid.a, top[:, None, :], axis=1)[:, 0, :]
    rgb = colors[idx]
    rgb[~has] = (20, 20, 20)
    shade = np.clip(0.75 + (top - grid.G) / 140.0, 0.6, 1.4)
    gx = np.zeros_like(top, dtype=np.float32)
    gx[1:, :] = top[1:, :] - top[:-1, :]
    gz = np.zeros_like(gx)
    gz[:, 1:] = top[:, 1:] - top[:, :-1]
    shade = shade * np.clip(1 - 0.06 * (gx + gz), 0.55, 1.35)
    rgb = np.clip(rgb * shade[:, :, None], 0, 255).astype(np.uint8)
    image = Image.fromarray(rgb.transpose(1, 0, 2))
    image = image.resize((grid.W * scale, grid.D * scale), Image.NEAREST)
    image.save(path)
