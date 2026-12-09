"""Tiny GeckoLib model + texture builder.

Builds bedrock-geometry (geo.json) models from code, packs box-UVs, and paints
the texture procedurally at `px` pixels per model unit (default 2 => HD pixel art).
Also emits a `_glowmask.png` for GeckoLib's AutoGlowingGeoLayer.

Conventions (match vanilla bedrock player): front = north (-Z), entity's right = -X.
Box-UV middle band = [right side, front, left side, back]; top row = [_, top, bottom, _].
"""
import json
import math
import os
import random

import numpy as np
from PIL import Image

RES = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "grailwar")


def hexc(c):
    if isinstance(c, (tuple, list)):
        return np.array(c[:3], np.float32)
    c = c.lstrip("#")
    return np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], np.float32)


def mix(a, b, t):
    return a * (1 - t) + b * t


# ----------------------------------------------------------------------------- materials
class Mat:
    """Procedural material. kind: cloth|metal|skin|hair|gold|leather|fur|flat|glow|scale|wood|stone|gem"""

    def __init__(self, color, kind="cloth", trim=None, trim_w=1, glow=False, glow_alpha=255, seed=0,
                 dark=None, light=None, noise=0.05, outline=0.22, pattern=None, alpha=255, glow_only=False):
        self.c = hexc(color)
        self.kind = kind
        self.trim = hexc(trim) if trim is not None else None
        self.trim_w = trim_w
        self.glow = glow
        self.glow_alpha = glow_alpha
        self.seed = seed
        self.dark = hexc(dark) if dark is not None else self.c * 0.55
        self.light = hexc(light) if light is not None else np.minimum(self.c * 1.25 + 18, 255)
        self.noise = noise
        self.outline = outline
        self.pattern = pattern
        self.alpha = alpha
        self.glow_only = glow_only

    def shade_face(self, w, h, face, rnd):
        """returns float RGB array (h,w,3)"""
        y = np.linspace(0, 1, h)[:, None] * np.ones((1, w))
        x = np.ones((h, 1)) * np.linspace(0, 1, w)[None, :]
        base = np.ones((h, w, 3), np.float32) * self.c
        k = self.kind
        if k in ("cloth", "leather"):
            folds = 0.5 + 0.5 * np.sin(x * math.pi * max(1, w / 5) + rnd.uniform(0, 6))
            t = (folds - 0.5) * 0.16
            base = base * (1 + t[..., None])
            base = mix(base, self.dark, (y ** 2 * 0.25)[..., None])
        elif k in ("metal", "gold"):
            # bevel plate
            bev = np.zeros((h, w), np.float32)
            e = max(1, min(w, h) // 6)
            bev[:e, :] += 0.35
            bev[:, :e] += 0.2
            bev[-e:, :] -= 0.35
            bev[:, -e:] -= 0.2
            spec = np.exp(-((x - y * 0.6 - 0.25) / 0.12) ** 2) * 0.35
            base = base * (1 + bev[..., None] * 0.5) + (spec[..., None] * (self.light - self.c))
            base = mix(base, self.dark, (y * 0.25)[..., None])
        elif k == "skin":
            base = mix(base, self.light, ((1 - y) * 0.15)[..., None])
            base = mix(base, self.dark, (y ** 3 * 0.25)[..., None])
        elif k == "hair":
            strands = np.zeros((h, w), np.float32)
            for i in range(w):
                strands[:, i] = rnd.uniform(-1, 1)
            strands = np.clip(strands, -1, 1) * 0.12
            base = base * (1 + strands[..., None])
            if face != "up":
                band = np.exp(-((y - 0.25) / 0.1) ** 2) * 0.25
                base = base + band[..., None] * (self.light - self.c)
            base = mix(base, self.dark, (y ** 1.5 * 0.35)[..., None])
        elif k == "fur":
            tuft = np.array([[rnd.uniform(-1, 1) for _ in range(w)] for _ in range(h)], np.float32)
            tuft = (tuft + np.roll(tuft, 1, 0)) * 0.1
            base = base * (1 + tuft[..., None])
            base = mix(base, self.dark, (y * 0.3)[..., None])
        elif k == "scale":
            yy, xx = np.mgrid[0:h, 0:w]
            sc = ((xx + (yy // 3 % 2) * 2) % 4 == 0) | (yy % 3 == 0)
            base = np.where(sc[..., None], base * 0.75, base)
        elif k == "wood":
            grain = np.sin(y * 30 + np.sin(x * 6) * 2)[..., None] * 0.1
            base = base * (1 + grain)
        elif k == "stone":
            n = np.array([[rnd.uniform(-1, 1) for _ in range(w)] for _ in range(h)], np.float32)
            base = base * (1 + n[..., None] * 0.08)
        elif k == "gem":
            base = mix(base, self.light, np.clip(1 - (x + y), 0, 1)[..., None] * 0.7)
            base = mix(base, self.dark, np.clip((x + y) - 1, 0, 1)[..., None] * 0.6)
        elif k == "glow":
            cx = np.abs(x - 0.5) * 2
            cy = np.abs(y - 0.5) * 2
            core = np.clip(1 - np.maximum(cx, cy), 0, 1)
            base = mix(base, self.light, core[..., None] * 0.6)
        # face direction tint (stylised, subtle; MC also shades)
        if face == "up":
            base = base * 1.08
        elif face == "down":
            base = base * 0.72
        # noise
        if self.noise > 0:
            n = np.array([[rnd.uniform(-1, 1) for _ in range(w)] for _ in range(h)], np.float32)
            base = base * (1 + n[..., None] * self.noise)
        # trim band
        if self.trim is not None and face not in ("up", "down"):
            tw = self.trim_w
            if h > tw * 2:
                tr = np.ones((tw, w, 3), np.float32) * self.trim
                tr[:max(1, tw // 2)] = np.minimum(self.trim * 1.25, 255)
                base[h - tw:, :] = tr
        # pattern hooks
        if self.pattern:
            base = self.pattern(base, w, h, face, rnd)
        # outline
        if self.outline > 0 and w >= 3 and h >= 3:
            o = 1 - self.outline
            base[0, :] *= o + (1 - o) * 0.5
            base[-1, :] *= o
            base[:, 0] *= o + (1 - o) * 0.3
            base[:, -1] *= o
        return np.clip(base, 0, 255)


# ----------------------------------------------------------------------------- model
class Cube:
    def __init__(self, bone, origin, size, mat, inflate=0.0, rotation=None, pivot=None, mirror=False,
                 faces=None, hide=None, name=None):
        self.bone = bone
        self.origin = list(origin)
        self.size = list(size)
        self.mat = mat
        self.inflate = inflate
        self.rotation = rotation
        self.pivot = pivot
        self.mirror = mirror
        self.faces = faces or {}  # face -> callable(img_rgb, glow, x, y, w, h, px) or pixel-art spec
        self.hide = set(hide or [])
        self.uv = (0, 0)
        self.name = name


class Bone:
    def __init__(self, model, name, parent, pivot, rotation=None):
        self.model = model
        self.name = name
        self.parent = parent
        self.pivot = list(pivot)
        self.rotation = rotation
        self.cubes = []

    def cube(self, origin, size, mat, **kw):
        c = Cube(self, origin, size, mat, **kw)
        self.cubes.append(c)
        return c

    def box(self, center_x, y0, center_z, sx, sy, sz, mat, **kw):
        """Convenience: x/z centered, y from bottom."""
        return self.cube([center_x - sx / 2, y0, center_z - sz / 2], [sx, sy, sz], mat, **kw)


class Model:
    def __init__(self, name, tex_w=128, tex_h=128, px=2, seed=1):
        self.name = name
        self.tw = tex_w
        self.th = tex_h
        self.px = px
        self.bones = []
        self.bone_map = {}
        self.rnd = random.Random(seed)
        self.locators = {}

    def bone(self, name, parent=None, pivot=(0, 0, 0), rotation=None):
        b = Bone(self, name, parent, pivot, rotation)
        self.bones.append(b)
        self.bone_map[name] = b
        return b

    def __getitem__(self, item):
        return self.bone_map[item]

    # ---- uv packing (shelf) in unit space
    def pack(self):
        cubes = [c for b in self.bones for c in b.cubes]
        def fp(c):
            w, h, d = [max(1, math.ceil(v)) for v in c.size]
            return (2 * (w + d), h + d)
        order = sorted(cubes, key=lambda c: -fp(c)[1] * 1000 - fp(c)[0])
        x = y = shelf_h = 0
        for c in order:
            fw, fh = fp(c)
            if x + fw > self.tw:
                x = 0
                y += shelf_h
                shelf_h = 0
            c.uv = (x, y)
            x += fw
            shelf_h = max(shelf_h, fh)
        if y + shelf_h > self.th:
            raise RuntimeError(f"{self.name}: texture too small, need height {y + shelf_h} > {self.th}")
        return y + shelf_h

    # ---- painting
    def paint(self):
        P = self.px
        W, H = self.tw * P, self.th * P
        rgb = np.zeros((H, W, 3), np.float32)
        alpha = np.zeros((H, W), np.float32)
        glow = np.zeros((H, W, 4), np.float32)
        for b in self.bones:
            for c in b.cubes:
                w, h, d = [max(1, math.ceil(v)) for v in c.size]
                u, v = c.uv
                rects = {
                    "right": (u, v + d, d, h),
                    "front": (u + d, v + d, w, h),
                    "left": (u + d + w, v + d, d, h),
                    "back": (u + 2 * d + w, v + d, w, h),
                    "up": (u + d, v, w, d),
                    "down": (u + d + w, v, w, d),
                }
                if c.mirror:
                    rects["right"], rects["left"] = rects["left"], rects["right"]
                for face, (fx, fy, fw, fh) in rects.items():
                    if face in c.hide:
                        continue
                    x0, y0, pw, ph = fx * P, fy * P, fw * P, fh * P
                    if pw <= 0 or ph <= 0:
                        continue
                    mat = c.mat
                    fr = random.Random(hash((self.name, b.name, id(c) % 9973, face)) & 0xffffffff)
                    shade = mat.shade_face(pw, ph, face, fr)
                    a = mat.alpha
                    if not mat.glow_only:
                        rgb[y0:y0 + ph, x0:x0 + pw] = shade
                        alpha[y0:y0 + ph, x0:x0 + pw] = a
                    if mat.glow:
                        glow[y0:y0 + ph, x0:x0 + pw, :3] = shade
                        glow[y0:y0 + ph, x0:x0 + pw, 3] = mat.glow_alpha
                    # face overrides
                    ov = c.faces.get(face)
                    if ov is not None:
                        ov(rgb, alpha, glow, x0, y0, pw, ph, P)
        self._rgb, self._alpha, self._glow = rgb, alpha, glow

    def geo(self):
        bones = []
        for b in self.bones:
            jb = {"name": b.name, "pivot": [round(v, 4) for v in b.pivot]}
            if b.parent:
                jb["parent"] = b.parent
            if b.rotation:
                jb["rotation"] = b.rotation
            cubes = []
            for c in b.cubes:
                jc = {"origin": [round(v, 4) for v in c.origin], "size": [round(v, 4) for v in c.size], "uv": list(c.uv)}
                if c.inflate:
                    jc["inflate"] = c.inflate
                if c.rotation:
                    jc["rotation"] = c.rotation
                    jc["pivot"] = c.pivot if c.pivot else [c.origin[0] + c.size[0] / 2, c.origin[1] + c.size[1] / 2, c.origin[2] + c.size[2] / 2]
                if c.mirror:
                    jc["mirror"] = True
                cubes.append(jc)
            if cubes:
                jb["cubes"] = cubes
            bones.append(jb)
        return {
            "format_version": "1.12.0",
            "minecraft:geometry": [{
                "description": {
                    "identifier": f"geometry.grailwar.{self.name}",
                    "texture_width": self.tw,
                    "texture_height": self.th,
                    "visible_bounds_width": 4,
                    "visible_bounds_height": 4,
                    "visible_bounds_offset": [0, 1.5, 0],
                },
                "bones": bones,
            }],
        }

    def save(self, kind="entity", glowmask=True):
        self.pack()
        self.paint()
        geo_dir = os.path.join(RES, "geo", kind)
        tex_dir = os.path.join(RES, "textures", kind)
        os.makedirs(geo_dir, exist_ok=True)
        os.makedirs(tex_dir, exist_ok=True)
        with open(os.path.join(geo_dir, f"{self.name}.geo.json"), "w") as f:
            json.dump(self.geo(), f, indent=1)
        img = np.dstack([self._rgb, self._alpha]).clip(0, 255).astype(np.uint8)
        Image.fromarray(img, "RGBA").save(os.path.join(tex_dir, f"{self.name}.png"))
        if glowmask and self._glow[..., 3].max() > 0:
            Image.fromarray(self._glow.clip(0, 255).astype(np.uint8), "RGBA").save(os.path.join(tex_dir, f"{self.name}_glowmask.png"))
        else:
            gp = os.path.join(tex_dir, f"{self.name}_glowmask.png")
            if os.path.exists(gp):
                os.remove(gp)
        return self


# ----------------------------------------------------------------------------- face overrides
def pixel_art(rows, palette, glow_keys="", flip=False):
    """Returns a face override that paints `rows` (list of strings) scaled to the face rect.
    '.' = keep underlying. Palette maps char -> hex color. glow_keys chars also go to glowmask."""
    def fn(rgb, alpha, glow, x0, y0, pw, ph, P):
        rh = len(rows)
        rw = len(rows[0])
        sy = ph / rh
        sx = pw / rw
        for j, row in enumerate(rows):
            r = row[::-1] if flip else row
            for i, ch in enumerate(r):
                if ch == "." or ch == " ":
                    continue
                col = hexc(palette[ch])
                ya, yb = y0 + int(round(j * sy)), y0 + int(round((j + 1) * sy))
                xa, xb = x0 + int(round(i * sx)), x0 + int(round((i + 1) * sx))
                if ch == "_":  # transparent hole
                    alpha[ya:yb, xa:xb] = 0
                    continue
                rgb[ya:yb, xa:xb] = col
                alpha[ya:yb, xa:xb] = 255
                if ch in glow_keys:
                    glow[ya:yb, xa:xb, :3] = col
                    glow[ya:yb, xa:xb, 3] = 255
    return fn


def stripe(color, pos, width, vertical=False, glow=False):
    """paints a stripe (relative pos 0..1) across a face."""
    col = hexc(color)
    def fn(rgb, alpha, glw, x0, y0, pw, ph, P):
        if vertical:
            xa = x0 + int(pos * pw)
            rgb[y0:y0 + ph, xa:xa + width] = col
            alpha[y0:y0 + ph, xa:xa + width] = 255
            if glow:
                glw[y0:y0 + ph, xa:xa + width, :3] = col
                glw[y0:y0 + ph, xa:xa + width, 3] = 255
        else:
            ya = y0 + int(pos * ph)
            rgb[ya:ya + width, x0:x0 + pw] = col
            alpha[ya:ya + width, x0:x0 + pw] = 255
            if glow:
                glw[ya:ya + width, x0:x0 + pw, :3] = col
                glw[ya:ya + width, x0:x0 + pw, 3] = 255
    return fn


def combine(*fns):
    def fn(*a):
        for f in fns:
            f(*a)
    return fn


def emblem(color, shape="diamond", glow=False, size=0.5):
    col = hexc(color)
    def fn(rgb, alpha, glw, x0, y0, pw, ph, P):
        cx, cy = x0 + pw / 2, y0 + ph / 2
        r = min(pw, ph) * size / 2
        for yy in range(y0, y0 + ph):
            for xx in range(x0, x0 + pw):
                dx, dy = (xx + 0.5 - cx) / r, (yy + 0.5 - cy) / r
                inside = False
                if shape == "diamond":
                    inside = abs(dx) + abs(dy) <= 1
                elif shape == "circle":
                    inside = dx * dx + dy * dy <= 1
                elif shape == "cross":
                    inside = (abs(dx) < 0.25 and abs(dy) <= 1) or (abs(dy) < 0.25 and abs(dx) <= 1)
                elif shape == "ring":
                    inside = 0.55 <= dx * dx + dy * dy <= 1
                if inside:
                    rgb[yy, xx] = col
                    alpha[yy, xx] = 255
                    if glow:
                        glw[yy, xx, :3] = col
                        glw[yy, xx, 3] = 255
    return fn
