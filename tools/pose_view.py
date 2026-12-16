"""Draws a model in the poses of its animations without starting the game: a strip of frames per animation.

python tools/pose_view.py <servant> <out.png> [anim ...] [--voxel] [--yaw 35] [--frames 8] [--geo DIR] [--anim DIR]
"""
import json
import math
import sys

import numpy as np
from PIL import Image, ImageDraw

R = 'src/main/resources/assets/grailwar/'


def rot(rx, ry, rz):
    """Bone rotation in model space (x to the model's left, y up, the face towards -z), as GeckoLib applies it."""
    a, b, c = math.radians(-rx), math.radians(ry), math.radians(-rz)
    X = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Z = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Z @ Y @ X


def vec(v):
    if isinstance(v, dict):
        v = v.get('post', v.get('vector', v.get('pre', [0, 0, 0])))
        if isinstance(v, dict):
            v = v.get('vector', [0, 0, 0])
    if isinstance(v, (int, float)):
        v = [v] * 3
    return [float(x) if not isinstance(x, str) else 0.0 for x in v]


EASE = {
    'linear': lambda t: t,
    'easeInSine': lambda t: 1 - math.cos(t * math.pi / 2), 'easeOutSine': lambda t: math.sin(t * math.pi / 2),
    'easeInOutSine': lambda t: -(math.cos(math.pi * t) - 1) / 2,
    'easeInQuad': lambda t: t * t, 'easeOutQuad': lambda t: 1 - (1 - t) ** 2,
    'easeInOutQuad': lambda t: 2 * t * t if t < .5 else 1 - (-2 * t + 2) ** 2 / 2,
    'easeInCubic': lambda t: t ** 3, 'easeOutCubic': lambda t: 1 - (1 - t) ** 3,
    'easeInOutCubic': lambda t: 4 * t ** 3 if t < .5 else 1 - (-2 * t + 2) ** 3 / 2,
    'easeInQuart': lambda t: t ** 4, 'easeOutQuart': lambda t: 1 - (1 - t) ** 4,
    'easeInExpo': lambda t: 0 if t == 0 else 2 ** (10 * t - 10), 'easeOutExpo': lambda t: 1 if t == 1 else 1 - 2 ** (-10 * t),
    'easeOutBack': lambda t: 1 + 2.70158 * (t - 1) ** 3 + 1.70158 * (t - 1) ** 2,
}


EASE = {k.lower(): f for k, f in EASE.items()}


def channel(ch, t):
    if not isinstance(ch, dict) or 'vector' in ch:
        return vec(ch)
    keys = sorted((float(k), v) for k, v in ch.items())
    if t <= keys[0][0]:
        return vec(keys[0][1])
    for (a, va), (b, vb) in zip(keys, keys[1:]):
        if t <= b:
            u = (t - a) / max(1e-6, b - a)
            e = vb.get('easing', 'linear').lower() if isinstance(vb, dict) else 'linear'
            u = EASE.get(e, EASE['linear'])(u)
            p, q = vec(va), vec(vb)
            return [p[i] + (q[i] - p[i]) * u for i in range(3)]
    return vec(keys[-1][1])


def length(anim):
    n = anim.get('animation_length')
    if n:
        return n
    m = 0.0
    for b in anim.get('bones', {}).values():
        for ch in b.values():
            if isinstance(ch, dict) and 'vector' not in ch:
                m = max(m, max(float(k) for k in ch))
    return m or 1.0


def pose(anim, t):
    out = {}
    for name, b in anim.get('bones', {}).items():
        out[name] = {c: channel(b[c], t) for c in b}
    return out


def faces(cube, tw, th):
    x, y, z = cube['origin']
    w, h, d = cube['size']
    i = cube.get('inflate', 0)
    x0, y0, z0, x1, y1, z1 = x - i, y - i, z - i, x + w + i, y + h + i, z + d + i
    uv = cube.get('uv', [0, 0])
    # which way each face's picture runs, as GeckoLib draws it (its EAST face is the one on the model's -x side)
    P = {'north': [(x0, y1, z0), (x1, y1, z0), (x1, y0, z0), (x0, y0, z0)], 'south': [(x1, y1, z1), (x0, y1, z1), (x0, y0, z1), (x1, y0, z1)],
         'east': [(x0, y1, z1), (x0, y1, z0), (x0, y0, z0), (x0, y0, z1)], 'west': [(x1, y1, z0), (x1, y1, z1), (x1, y0, z1), (x1, y0, z0)],
         'up': [(x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)], 'down': [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)]}
    if isinstance(uv, dict):
        box = {k: (v['uv'][0], v['uv'][1], v.get('uv_size', [1, 1])[0], v.get('uv_size', [1, 1])[1]) for k, v in uv.items()}
    else:
        u, v = uv
        W, H, D = math.floor(w), math.floor(h), math.floor(d)
        box = {'east': (u, v + D, D, H), 'north': (u + D, v + D, W, H), 'west': (u + D + W, v + D, D, H), 'south': (u + D + W + D, v + D, W, H),
               'up': (u + D, v, W, D), 'down': (u + D + W, v, W, D)}
    for k, (u, v, uw, vh) in box.items():
        p = P[k]
        yield np.array(p, float), np.array([(u, v), (u + uw, v), (u + uw, v + vh), (u, v + vh)], float)


class Model:
    def __init__(self, geo_path, tex_path):
        g = json.load(open(geo_path, encoding='utf-8'))['minecraft:geometry'][0]
        self.bones = {b['name']: b for b in g['bones']}
        self.order = [b['name'] for b in g['bones']]
        self.tex = np.asarray(Image.open(tex_path).convert('RGBA')).astype(float)
        self.scale = self.tex.shape[1] / g['description']['texture_width']
        self.quads = {n: [q for c in b.get('cubes', []) for q in self.cube(c)] for n, b in self.bones.items()}

    def cube(self, c):
        qs = list(faces(c, 0, 0))
        if 'rotation' in c:
            m, pv = rot(*c['rotation']), np.array(c.get('pivot', [0, 0, 0]), float)
            qs = [((p - pv) @ m.T + pv, uv) for p, uv in qs]
        return qs

    def world(self, p):
        done = {}

        def get(n):
            if n in done:
                return done[n]
            b = self.bones[n]
            pv = np.array(b.get('pivot', [0, 0, 0]), float)
            a = p.get(n, {})
            r = [x + y for x, y in zip(b.get('rotation', [0, 0, 0]), a.get('rotation', [0, 0, 0]))]
            tr = np.array(a.get('position', [0, 0, 0]), float)
            s = np.diag(a.get('scale', [1, 1, 1]))
            m = rot(*r) @ s
            t = pv + tr - m @ pv
            if b.get('parent') in self.bones:
                pm, pt = get(b['parent'])
                m, t = pm @ m, pm @ t + pt
            done[n] = (m, t)
            return done[n]

        for n in self.order:
            get(n)
        return done

    def draw(self, p, size=(170, 200), yaw=35, pitch=8, zoom=4.2, centre=(0, 15, 0), hide=(), floor=True):
        w, h = size
        cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
        cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
        # camera in front of the model (which faces -z), turned by yaw about the vertical
        V = np.array([[1, 0, 0], [0, cp, sp], [0, -sp, cp]]) @ np.array([[-cy, 0, -sy], [0, 1, 0], [sy, 0, -cy]])
        img = np.full((h, w, 3), (46, 50, 60), float)
        zb = np.full((h, w), -1e9)
        C = np.array(centre, float)
        if floor:
            for gx in range(-24, 25, 8):
                for a, b in (((gx, 0, -24), (gx, 0, 24)), ((-24, 0, gx), (24, 0, gx))):
                    for s in np.linspace(0, 1, 160):
                        q = V @ ((1 - s) * np.array(a, float) + s * np.array(b, float) - C)
                        X, Y = int(w / 2 + q[0] * zoom), int(h / 2 - q[1] * zoom)
                        if 0 <= X < w and 0 <= Y < h:
                            img[Y, X] = (74, 80, 92)
        W = self.world(p)
        light = np.array([0.35, 0.8, 0.5])
        light /= np.linalg.norm(light)
        for n, qs in self.quads.items():
            if n in hide or not qs:
                continue
            m, t = W[n]
            for P, uv in qs:
                q = (P @ m.T + t - C) @ V.T
                e1, e2 = q[1] - q[0], q[3] - q[0]
                nrm = np.cross(e1, e2)
                ln = np.linalg.norm(nrm)
                if ln < 1e-9:
                    continue
                nrm = nrm / ln
                if nrm[2] < 0:
                    nrm = -nrm
                s = q[:, :2] * zoom * np.array([1, -1]) + np.array([w / 2, h / 2])
                x0, y0 = np.floor(s.min(0)).astype(int)
                x1, y1 = np.ceil(s.max(0)).astype(int)
                x0, y0, x1, y1 = max(0, x0), max(0, y0), min(w - 1, x1), min(h - 1, y1)
                if x0 > x1 or y0 > y1:
                    continue
                A = np.array([s[1] - s[0], s[3] - s[0]]).T
                det = A[0, 0] * A[1, 1] - A[0, 1] * A[1, 0]
                if abs(det) < 1e-6:
                    continue
                yy, xx = np.mgrid[y0:y1 + 1, x0:x1 + 1]
                dx, dy = xx + 0.5 - s[0, 0], yy + 0.5 - s[0, 1]
                a = (dx * A[1, 1] - dy * A[0, 1]) / det
                b = (dy * A[0, 0] - dx * A[1, 0]) / det
                ok = (a >= 0) & (a <= 1) & (b >= 0) & (b <= 1)
                if not ok.any():
                    continue
                zz = q[0, 2] + a * e1[2] + b * e2[2]
                u = np.clip(((uv[0, 0] + a * (uv[1, 0] - uv[0, 0])) * self.scale).astype(int), 0, self.tex.shape[1] - 1)
                v = np.clip(((uv[0, 1] + b * (uv[3, 1] - uv[0, 1])) * self.scale).astype(int), 0, self.tex.shape[0] - 1)
                texel = self.tex[v, u]
                sub = zb[y0:y1 + 1, x0:x1 + 1]
                ok &= (zz > sub) & (texel[..., 3] > 25)
                shade = 0.55 + 0.45 * max(0, float(nrm @ light))
                img[y0:y1 + 1, x0:x1 + 1][ok] = texel[ok][:, :3] * shade
                sub[ok] = zz[ok]
        # the geometry files count x to the model's left, so the picture comes out of this mirrored
        return Image.fromarray(np.clip(img, 0, 255).astype('uint8')[:, ::-1].copy())


def load(sid, voxel=False, geo=None):
    import glob
    import os
    p = (geo or R + 'geo/entity') + ('/voxel/' if voxel else '/') + sid + '.geo.json'
    tex = [q for q in (R + f'textures/entity/{sid}.png', R + f'textures/entity/{sid}/{sid}.png') if os.path.exists(q)]
    if not tex:
        tex = glob.glob(R + f'textures/entity/**/{sid}*.png', recursive=True)
    return Model(p, tex[0])


def strip(model, name, anim, frames=8, yaw=35, size=(150, 180), zoom=3.9, times=None, centre=(0, 15, 0)):
    n = length(anim)
    ts = times or [n * i / (frames - 1) for i in range(frames)]
    im = Image.new('RGB', (size[0] * len(ts), size[1] + 12), (20, 20, 26))
    d = ImageDraw.Draw(im)
    for i, t in enumerate(ts):
        im.paste(model.draw(pose(anim, t), size, yaw, zoom=zoom, centre=centre), (i * size[0], 12))
        d.text((i * size[0] + 3, 0), f'{name} {t:.2f}/{n:.2f}s' if i == 0 else f'{t:.2f}', fill=(230, 220, 160))
    return im


def stack(rows):
    im = Image.new('RGB', (max(r.width for r in rows), sum(r.height for r in rows)), (20, 20, 26))
    y = 0
    for r in rows:
        im.paste(r, (0, y))
        y += r.height
    return im


def main():
    args = [a for a in sys.argv[1:]]

    def opt(k, d):
        if k in args:
            i = args.index(k)
            v = args[i + 1]
            del args[i:i + 2]
            return type(d)(v) if d is not None else v
        return d

    yaw, frames = opt('--yaw', 35.0), opt('--frames', 8)
    geo, ad = opt('--geo', None), opt('--anim', None)
    voxel = '--voxel' in args
    if voxel:
        args.remove('--voxel')
    sid, out, names = args[0], args[1], args[2:]
    m = load(sid, voxel, geo)
    an = json.load(open((ad or R + 'animations/entity') + f'/{sid}.animation.json', encoding='utf-8'))['animations']
    stack([strip(m, n, an[n], frames, yaw) for n in names or ('idle', 'walk', 'run', 'attack1', 'attack2', 'attack3') if n in an]).save(out)


if __name__ == '__main__':
    main()
