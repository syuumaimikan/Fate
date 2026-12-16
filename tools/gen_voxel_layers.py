"""Turns each character's outer skin layer into real 3D voxels.

A humanoid model here is the usual two-layer skin: a base box per body part, and a slightly inflated second box whose
texture carries hair, collars, armour plates and so on. That second layer is flat. This tool reads the texture and
replaces every inflated overlay box with voxels: each opaque overlay pixel becomes a small block standing out from the
body, so hair has volume and armour has edges. Runs of pixels along a row are merged into one box to keep the cube count
down. Side faces of a run show the colours of the pixels they belong to.

Output goes to geo/entity/voxel/<name>.geo.json; the original models are left untouched so either can be used.
"""

import glob
import json
import os
import sys

from PIL import Image

import rig_joints

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "grailwar")
GEO = os.path.join(ROOT, "geo", "entity")
TEX = os.path.join(ROOT, "textures", "entity")
OUT = os.path.join(GEO, "voxel")

# how far voxels stand out, by how much the flat overlay was inflated
THICKNESS = {0.5: 1.0, 0.25: 0.75}
ALPHA = 100
# also give the hair on the head itself a shell of voxels
HAIR = True


def textures_for(name, size):
    """The model's own texture plus any variants of it drawn on the same sheet (helmets off, other forms)."""
    paths = [os.path.join(TEX, f"{name}.png")]
    paths += [p for p in glob.glob(os.path.join(TEX, f"{name}_*.png")) if not p.endswith("_glowmask.png")]
    images = []
    for p in paths:
        if not os.path.exists(p):
            continue
        im = Image.open(p).convert("RGBA")
        if im.size == size:
            images.append(im.load())
    return images


def opaque(images, u, v):
    return any(px[u, v][3] >= ALPHA for px in images)


def face_cells(face, X0, Y0, Z0, w, h, d, u0, v0):
    """For one face of a box-UV cube: (grid width, grid height, region origin, cell -> voxel box, axis info).

    Mapping follows GeckoLib's box UV: see BakedModelFactory.buildQuad and VertexSet.quad* (x in model JSON space)."""
    if face == "north":
        return w, h, (u0 + d, v0 + d)
    if face == "south":
        return w, h, (u0 + 2 * d + w, v0 + d)
    if face == "neg_x":  # GeckoLib's EAST quad
        return d, h, (u0, v0 + d)
    if face == "pos_x":  # GeckoLib's WEST quad
        return d, h, (u0 + d + w, v0 + d)
    if face == "up":
        return w, d, (u0 + d, v0)
    if face == "down":
        return w, d, (u0 + d + w, v0)
    raise ValueError(face)


def voxel_box(face, i0, i1, j, X0, Y0, Z0, w, h, d, t):
    """Box (origin, size) for cells i0..i1 (inclusive) in row j of a face, standing t pixels out from it."""
    if face == "north":
        return [X0 + i0, Y0 + h - 1 - j, Z0 - t], [i1 - i0 + 1, 1, t]
    if face == "south":
        return [X0 + w - 1 - i1, Y0 + h - 1 - j, Z0 + d], [i1 - i0 + 1, 1, t]
    if face == "neg_x":
        return [X0 - t, Y0 + h - 1 - j, Z0 + d - 1 - i1], [t, 1, i1 - i0 + 1]
    if face == "pos_x":
        return [X0 + w, Y0 + h - 1 - j, Z0 + i0], [t, 1, i1 - i0 + 1]
    if face == "up":
        return [X0 + i0, Y0 + h, Z0 + d - 1 - j], [i1 - i0 + 1, t, 1]
    if face == "down":
        return [X0 + i0, Y0 - t, Z0 + d - 1 - j], [i1 - i0 + 1, t, 1]
    raise ValueError(face)


# which GeckoLib face key a voxel's outward face is (GeckoLib's EAST quad sits on the model's -x side)
OUTER = {"north": "north", "south": "south", "neg_x": "east", "pos_x": "west", "up": "up", "down": "down"}


def faces_for(face, u_start, v, n, ext_i0, ext_i1, ext_up, ext_down):
    """Per-face UVs for a merged run. The outer face spans the run, the end caps use the end pixels, and the long thin
    sides use the run's strip where their texture u runs along the run (flipped where it runs backwards), or the
    first pixel where it runs across it."""
    out = {OUTER[face]: {"uv": [u_start, v], "uv_size": [n, 1]}}
    first = {"uv": [u_start, v], "uv_size": [1, 1]}
    last = {"uv": [u_start + n - 1, v], "uv_size": [1, 1]}
    strip = {"uv": [u_start, v], "uv_size": [n, 1]}
    flipped = {"uv": [u_start + n, v], "uv_size": [-n, 1]}
    # (end at i0, end at i1), (side toward row j-1, side toward row j+1), and the UVs for those two sides
    layout = {
        "north": (("east", "west"), ("up", "down"), strip, strip),       # i -> +x, j -> -y
        "south": (("west", "east"), ("up", "down"), flipped, flipped),   # i -> -x, j -> -y
        "neg_x": (("south", "north"), ("up", "down"), first, first),     # i -> -z, j -> -y
        "pos_x": (("north", "south"), ("up", "down"), first, first),     # i -> +z, j -> -y
        "up": (("east", "west"), ("south", "north"), flipped, strip),     # i -> +x, j -> -z
        "down": (("east", "west"), ("south", "north"), flipped, strip),
    }
    ends, rows, side_a, side_b = layout[face]
    if ext_i0:
        out[ends[0]] = first
    if ext_i1:
        out[ends[1]] = last
    if ext_up:
        out[rows[0]] = side_a
    if ext_down:
        out[rows[1]] = side_b
    return out


def voxelize(cube, keep, t):
    """Voxels for every face cell of a box-UV cube for which keep(face, i, j, u, v) is true, textured from the cube's
    own UV region."""
    X0, Y0, Z0 = cube["origin"]
    w, h, d = (int(s) for s in cube["size"])
    u0, v0 = cube["uv"]
    out = []
    for face in ("north", "south", "neg_x", "pos_x", "up", "down"):
        gw, gh, (ru, rv) = face_cells(face, X0, Y0, Z0, w, h, d, u0, v0)
        solid = [[keep(face, i, j, ru + i, rv + j) for i in range(gw)] for j in range(gh)]
        for j in range(gh):
            i = 0
            while i < gw:
                if not solid[j][i]:
                    i += 1
                    continue
                i0 = i
                while i + 1 < gw and solid[j][i + 1]:
                    i += 1
                i1 = i
                n = i1 - i0 + 1
                origin, size = voxel_box(face, i0, i1, j, X0, Y0, Z0, w, h, d, t)
                above = j > 0 and all(solid[j - 1][k] for k in range(i0, i1 + 1))
                below = j + 1 < gh and all(solid[j + 1][k] for k in range(i0, i1 + 1))
                faces = faces_for(face, ru + i0, rv + j, n, True, True, not above, not below)
                out.append({"origin": [round(c, 4) for c in origin], "size": [round(s, 4) for s in size], "uv": faces})
                i += 1
    return out


def overlay_cells(images):
    return lambda face, i, j, u, v: opaque(images, u, v)


def hair_cells(base, overlay, images, base_px):
    """Hair (or a hat) is whatever covers the top of the head. Pixels of those colours on the head's sides and back
    stand out as a shell; on the face only the fringe along the top rows and the outer columns do, so eyes and skin stay
    flat. Cells already covered by the outer layer are left to it."""
    X0, Y0, Z0 = base["origin"]
    w, h, d = (int(s) for s in base["size"])
    bu, bv = base["uv"]
    ou, ov = overlay["uv"]
    _, _, (tu, tv) = face_cells("up", X0, Y0, Z0, w, h, d, bu, bv)
    palette = {base_px[tu + i, tv + j][:3] for i in range(w) for j in range(d) if base_px[tu + i, tv + j][3] >= ALPHA}
    if not palette:
        return lambda *a: False

    def near(c):
        return any(abs(c[0] - p[0]) + abs(c[1] - p[1]) + abs(c[2] - p[2]) < 40 for p in palette)

    def keep(face, i, j, u, v):
        px = base_px[u, v]
        if px[3] < ALPHA or not near(px[:3]):
            return False
        if face == "down":
            return False
        if face == "north" and not (j <= 1 or i == 0 or i == w - 1):
            return False
        # the same cell on the outer layer, if it has something of its own, wins
        _, _, (ru, rv) = face_cells(face, X0, Y0, Z0, w, h, d, bu, bv)
        _, _, (su, sv) = face_cells(face, X0, Y0, Z0, w, h, d, ou, ov)
        return not opaque(images, su + (u - ru), sv + (v - rv))

    return keep


def convert(path):
    name = os.path.basename(path).replace(".geo.json", "")
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    cut = rig_joints.join(data)
    geo = data["minecraft:geometry"][0]
    desc = geo["description"]
    size = (int(desc["texture_width"]), int(desc["texture_height"]))
    images = textures_for(name, size)
    if not images:
        return None
    changed = 0
    for bone in geo.get("bones", []):
        cubes = bone.get("cubes", [])
        bases = [c for c in cubes if not c.get("inflate")]
        new = []
        for c in cubes:
            inflate = c.get("inflate")
            twin = next((b for b in bases if b["origin"] == c["origin"] and b["size"] == c["size"]), None)
            if inflate in THICKNESS and twin and isinstance(c.get("uv"), list) and not c.get("mirror"):
                new.extend(voxelize(c, overlay_cells(images), THICKNESS[inflate]))
                if HAIR and bone["name"] == "head" and isinstance(twin.get("uv"), list):
                    new.extend(voxelize(twin, hair_cells(twin, c, images, images[0]), THICKNESS[inflate]))
                changed += 1
            else:
                new.append(c)
        if cubes:
            bone["cubes"] = new
    if not changed:
        return None
    if cut:
        rig_joints.OVER.clear()
        for bone in json.load(open(path, encoding="utf-8"))["minecraft:geometry"][0]["bones"]:
            for c in bone.get("cubes", []):
                c = c.get("whole", c)
                if bone["name"][:3] in ("arm", "leg") and c.get("inflate") and isinstance(c["uv"], list):
                    rig_joints.OVER[bone["name"]] = c["uv"]
        rig_joints.split(data)
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, f"{name}.geo.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, separators=(",", ":"))
    return name, changed, sum(len(b.get("cubes", [])) for b in geo.get("bones", []))


def main(names):
    paths = [os.path.join(GEO, f"{n}.geo.json") for n in names] if names else sorted(glob.glob(os.path.join(GEO, "*.geo.json")))
    done = []
    for p in paths:
        r = convert(p)
        if r:
            done.append(r)
            print(f"{r[0]}: {r[1]} layers -> {r[2]} cubes")
    print(f"{len(done)} models voxelized")


if __name__ == "__main__":
    main(sys.argv[1:])
