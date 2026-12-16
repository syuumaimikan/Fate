"""Gives every two-legged model elbows and knees.

The models were built like a Minecraft player: one box for a whole arm, one for a whole leg. This cuts each limb box in
two at the joint, hands the lower half to the forearm or shin bone, hangs the weapon from the hand, and puts a small
drum of the sleeve's own texture inside the joint so it stays closed however far it bends. The original box is kept
inside the cut one ("whole"), so the cut can be undone: gen_voxel_layers.py works on whole limbs.

    python tools/rig_joints.py            cut every model (a model already cut is left as it is)
    python tools/rig_joints.py --undo     put the limbs back together
"""
import copy
import glob
import json
import math
import os
import sys

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'grailwar')
GEO = os.path.join(ROOT, 'geo', 'entity')
# limb bone, lower bone, end bone, joint height, end height
LIMBS = (('arm_r', 'forearm_r', 'hand_r', 18.0, 13.0), ('arm_l', 'forearm_l', 'hand_l', 18.0, 13.0),
         ('leg_r', 'shin_r', None, 6.0, 0.0), ('leg_l', 'shin_l', None, 6.0, 0.0))
SKIP = ('artoria',)


def box_faces(c):
    """The six per-face UVs of a box-mapped cube, as GeckoLib lays them out."""
    u, v = c['uv']
    w, h, d = (int(s) for s in c['size'])
    return {'east': [u, v + d, d, h], 'north': [u + d, v + d, w, h], 'west': [u + d + w, v + d, d, h], 'south': [u + 2 * d + w, v + d, w, h],
            'up': [u + d, v, w, d], 'down': [u + d + w, v + d, w, -d]}


def uv(q):
    return {k: {'uv': [a, b], 'uv_size': [c, d]} for k, (a, b, c, d) in q.items()}


def cut(c, y):
    """Two cubes, above and below height y. An inflated box is written out at its real size so the halves only meet."""
    x0, y0, z0 = c['origin']
    w, h, d = c['size']
    i = c.get('inflate', 0)
    f = box_faces(c)
    k = (y0 + h - y) / h
    up, dn = {}, {}
    for n in ('north', 'south', 'east', 'west'):
        a, b, s, t = f[n]
        up[n] = [a, b, s, t * k]
        dn[n] = [a, b + t * k, s, t * (1 - k)]
    up['up'], dn['down'] = f['up'], f['down']
    # the cut faces only show as a sliver when the joint is bent: the row of cloth beside the cut covers them
    a, b, s, t = f['north']
    up['down'] = [a, b + t * k - 1, s, 1]
    dn['up'] = [a, b + t * k, s, 1]
    top = {'origin': [x0 - i, y, z0 - i], 'size': [w + 2 * i, y0 + h - y + i, d + 2 * i], 'uv': uv(up), 'whole': copy.deepcopy(c)}
    low = {'origin': [x0 - i, y0 - i, z0 - i], 'size': [w + 2 * i, y - y0 + i, d + 2 * i], 'uv': uv(dn), 'half': True}
    return top, low


def drum(c, y, r, grow):
    """Four crossed slabs make an eight-sided drum about the joint's axis, wrapped in the cloth found at the joint."""
    x0, y0, z0 = c['origin']
    w, h, d = c['size']
    f = box_faces(c)
    row = int(y0 + h - y) - 1
    side = {n: [f[n][0], f[n][1] + row, f[n][2], 2] for n in ('north', 'south', 'east', 'west')}
    q = uv({'north': side['north'], 'south': side['south'], 'up': side['north'], 'down': side['south'], 'east': side['east'], 'west': side['west']})
    half = r * math.tan(math.pi / 8)
    out = []
    cz = z0 + d / 2
    for a in (0, 45, 90, 135):
        e = 0.015 * (a // 45)
        out.append({'origin': [round(x0 - grow + e, 4), round(y - half, 4), round(cz - r, 4)], 'size': [round(w + 2 * grow - 2 * e, 4), round(2 * half, 4), round(2 * r, 4)],
                    'pivot': [x0 + w / 2, y, cz], 'rotation': [a, 0, 0], 'uv': copy.deepcopy(q), 'half': True})
    return out


def bones_of(data):
    return {b['name']: b for b in data['minecraft:geometry'][0]['bones']}


def jointed(data):
    b = bones_of(data)
    return any('whole' in c or 'half' in c for n in ('arm_r', 'forearm_r') if n in b for c in b[n].get('cubes', []))


def covered(cubes, y, x0, w):
    """How much of the limb's way round, just above the joint, stands under voxels of the outer layer."""
    n = 0.0
    for c in cubes:
        if c['origin'][1] == y and c['size'][1] == 1:
            n += max(c['size'][0], c['size'][2]) if min(c['size'][0], c['size'][2]) < 1 else 1
    return n / 16


def split(data):
    bones = bones_of(data)
    if 'forearm_r' not in bones or jointed(data):
        return False
    for limb, lower, end, y, ey in LIMBS:
        a, b = bones[limb], bones[lower]
        base = next((c for c in a.get('cubes', []) if c['size'][1] == 12 and not c.get('inflate') and isinstance(c['uv'], list)), None)
        if base is None:
            return False
        cx = base['origin'][0] + base['size'][0] / 2
        keep, give = [], b.get('cubes', [])
        over = next((c for c in a['cubes'] if c['size'][1] == 12 and c.get('inflate') and isinstance(c['uv'], list)), None)
        voxels = covered(a['cubes'], y, base['origin'][0], base['size'][0]) + covered(a['cubes'], y - 1, base['origin'][0], base['size'][0])
        for c in a['cubes']:
            y0, y1 = c['origin'][1], c['origin'][1] + c['size'][1]
            if c['size'][1] == 12 and isinstance(c['uv'], list):
                top, low = cut(c, y)
                keep.append(top)
                give.append(low)
            elif (y0 + y1) / 2 < y:
                give.append(dict(c, moved=True))
            else:
                keep.append(c)
        keep += drum(base, y, 1.94, -0.03)
        if over is not None:
            keep += drum(over, y, 2.17, 0.2)
        elif voxels > 1.5:
            # the flat outer layer is gone from a voxel model, but its picture is still on the sheet
            o = OVER.get(limb)
            if o:
                keep += drum(dict(base, uv=o), y, 2.5, 0.5)
        a['cubes'], b['cubes'] = keep, give
        b['pivot_was'], b['pivot'] = b['pivot'], [cx, y, 0]
        if end:
            h = bones[end]
            h['pivot_was'], h['pivot'] = h['pivot'], [cx, ey, 0]
            for n in ('weapon_r', 'weapon_l'):
                if n in bones and bones[n].get('parent') == limb:
                    bones[n]['parent_was'], bones[n]['parent'] = limb, end
    order(data)
    return True


def join(data):
    """Undoes split()."""
    if not jointed(data):
        return False
    bones = bones_of(data)
    for limb, lower, end, y, ey in LIMBS:
        a, b = bones[limb], bones[lower]
        cubes = [c.pop('whole', c) for c in a['cubes'] if 'half' not in c]
        back = [c for c in b.get('cubes', []) if c.pop('moved', False)]
        a['cubes'] = cubes + back
        rest = [c for c in b.get('cubes', []) if 'half' not in c and c not in back]
        b.pop('cubes', None)
        if rest:
            b['cubes'] = rest
        b['pivot'] = b.pop('pivot_was', b['pivot'])
        if end:
            bones[end]['pivot'] = bones[end].pop('pivot_was', bones[end]['pivot'])
    for b in bones.values():
        if 'parent_was' in b:
            b['parent'] = b.pop('parent_was')
    order(data)
    return True


def order(data):
    """Parents before children, the order otherwise kept."""
    geo = data['minecraft:geometry'][0]
    left, done, names = list(geo['bones']), [], set()
    every = {b['name'] for b in left}
    while left:
        for b in left:
            if b.get('parent') not in every or b['parent'] in names:
                done.append(b)
                names.add(b['name'])
                left.remove(b)
                break
        else:
            raise ValueError('bones in a loop')
    geo['bones'] = done


OVER = {}


def main(undo):
    n = 0
    for p in sorted(glob.glob(os.path.join(GEO, '*.geo.json'))):
        name = os.path.basename(p)[:-9]
        if name in SKIP:
            continue
        raw = open(p, encoding='utf-8').read()
        data = json.loads(raw)
        OVER.clear()
        bones = bones_of(data)
        for limb, *_ in LIMBS:
            for c in bones.get(limb, {}).get('cubes', []):
                c = c.get('whole', c)
                if c.get('inflate') and isinstance(c['uv'], list) and c['size'][1] == 12:
                    OVER[limb] = c['uv']
        v = os.path.join(GEO, 'voxel', name + '.geo.json')
        for path in (p, v):
            if not os.path.exists(path):
                continue
            raw = open(path, encoding='utf-8').read()
            data = json.loads(raw)
            if (join if undo else split)(data):
                with open(path, 'w', encoding='utf-8', newline='\n') as f:
                    json.dump(data, f, separators=(',', ':'))
                n += 1
    print(n, 'models', 'joined' if undo else 'cut')


if __name__ == '__main__':
    main('--undo' in sys.argv)
