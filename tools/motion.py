"""Posing a jointed body: where the hips, hands and feet are, and what every bone must turn to put them there.

A pose is a set of numbers (see REST). Feet are places on the ground, not angles: the hips move and the knees give, so
a planted foot stays planted. A hand can be placed the same way while a pose is written (hand_r / hand_l), and the left
hand can hold the weapon the right one swings (grip). The eyes stay on the foe however the body turns (look).

Model space is that of the geometry files: x to the model's left, y up, the face towards -z, 16 units to the block.
Angles are written as in the animation files: arm X negative raises an arm forward, torso X positive leans forward,
torso Y negative draws the right shoulder back, forearm X negative bends an elbow, shin X positive bends a knee.
"""
import math

import numpy as np

RAD = math.pi / 180
HIP = np.array([0.0, 12.0, 0.0])
NECK = np.array([0.0, 24.0, 0.0])
SHOULDER = {'r': np.array([-5.0, 22.0, 0.0]), 'l': np.array([5.0, 22.0, 0.0])}
ELBOW = {'r': np.array([-1.0, -4.0, 0.0]), 'l': np.array([1.0, -4.0, 0.0])}      # from the shoulder
FORE = np.array([0.0, -5.0, 0.0])                                                 # from the elbow to the grip
LEG = {'r': np.array([-2.0, 12.0, 0.0]), 'l': np.array([2.0, 12.0, 0.0])}
THIGH = SHIN = 6.0


def rot(x, y, z):
    a, b, c = -x * RAD, y * RAD, -z * RAD
    ca, sa, cb, sb, cc, sc = math.cos(a), math.sin(a), math.cos(b), math.sin(b), math.cos(c), math.sin(c)
    return np.array([[cc * cb, cc * sb * sa - sc * ca, cc * sb * ca + sc * sa],
                     [sc * cb, sc * sb * sa + cc * ca, sc * sb * ca - cc * sa],
                     [-sb, cb * sa, cb * ca]])


def euler(m, near=None):
    """The angles of a turn, of the two ways to write it the one closest to `near` (or the smaller one)."""
    b = math.asin(max(-1.0, min(1.0, -m[2][0])))
    if abs(m[2][0]) > 0.99999:
        a, c = math.atan2(-m[1][2], m[1][1]), 0.0
    else:
        a, c = math.atan2(m[2][1], m[2][2]), math.atan2(m[1][0], m[0][0])
    one = np.array([-a, b, -c]) / RAD
    two = np.array([-a - math.pi, math.pi - b, -c - math.pi]) / RAD
    ref = np.zeros(3) if near is None else np.asarray(near, float)

    def settle(v):
        return ref + (v - ref + 180) % 360 - 180

    one, two = settle(one), settle(two)
    return one if np.abs(one - ref).sum() <= np.abs(two - ref).sum() + 1e-6 else two


def unit(v):
    n = np.linalg.norm(v)
    return v / n if n > 1e-9 else v


def frame(along, toward):
    a = unit(along)
    p = toward - a * np.dot(toward, a)
    if np.linalg.norm(p) < 1e-6:
        p = np.array([0.0, 0.0, -1.0]) - a * -a[2]
    p = unit(p)
    return np.column_stack([a, p, np.cross(a, p)])


def limb(side, v, pole):
    """Shoulder turn and elbow bend that put the grip at v (from the shoulder, in the chest's space)."""
    d = min(max(np.linalg.norm(v), 2.2), 9.04)
    bend = math.acos(max(-1.0, min(1.0, (d * d - 42.0) / 40.0)))
    e = ELBOW[side]
    h = e + np.array([0.0, -5 * math.cos(bend), -5 * math.sin(bend)])
    return frame(v, pole) @ frame(h, e).T, bend / RAD


def leg(v, splay):
    """Thigh turn and knee bend that put the sole at v (from the hip joint, in the hips' space)."""
    d = min(max(np.linalg.norm(v), 2.5), 11.97)
    k = 2 * math.acos(d / 12.0)
    foot = np.array([0.0, -6 - 6 * math.cos(k), 6 * math.sin(k)])
    ahead = np.array([math.sin(splay * RAD), 0.0, -math.cos(splay * RAD)])
    return frame(v, ahead) @ frame(foot, np.array([0.0, 0.0, -1.0])).T, k / RAD


# ------------------------------------------------------------------------------------------------------------- poses
# root turn and shift, hips shift and turn, chest, gaze, arms (shoulder, elbow, wrist), how far the left hand is on the
# weapon and where along it, feet and how far the knees turn out
REST = {'rr': (0, 0, 0), 'rp': (0, 0, 0), 'hp': (0, 0, 0), 'hr': (0, 0, 0), 'to': (0, 0, 0), 'look': (0, 0, 0),
        'ar': (0, 0, 0), 'er': (4,), 'wr': (0, 0, 0), 'al': (0, 0, 0), 'el': (4,), 'wl': (0, 0, 0), 'grip': (0,), 'hold': (0, 0, 2.6),
        'fr': (-2, 0, 0), 'fl': (2, 0, 0), 'kr': (8,), 'kl': (-8,)}
PARTS = {'rr': 0, 'rp': 0, 'hp': 0, 'hr': -1, 'to': -0.6, 'look': 0, 'ar': 0, 'er': 0.5, 'al': 0, 'el': 0.5, 'wr': 1, 'wl': 1,
         'grip': 0, 'hold': 0, 'fr': 0, 'fl': 0, 'kr': 0, 'kl': 0}
POLE = {'r': np.array([-0.75, -0.55, 0.55]), 'l': np.array([0.75, -0.55, 0.55])}


def chest(p):
    """Turn and place of the chest's space, and of the hips'."""
    rr = rot(*p['rr'])
    hr = rr @ rot(*p['hr'])
    ht = rr @ (HIP + p['hp']) + np.asarray(p['rp'], float)
    return hr @ rot(*p['to']), ht, hr


def shoulder(p, side):
    c, t, _ = chest(p)
    return c @ (SHOULDER[side] - HIP) + t


def arm_world(p, side, sh, bend, wrist):
    c, t, _ = chest(p)
    a = c @ rot(*sh)
    s = c @ (SHOULDER[side] - HIP) + t
    f = a @ rot(-bend, 0, 0)
    return s + a @ ELBOW[side] + f @ FORE, f @ rot(*wrist), f


def pose(base=None, **k):
    """A pose from another with some numbers changed. Besides REST's own names:
    hand_r, hand_l: where a hand is, in model space (with pole_r, pole_l for where the elbow points, in the chest's space);
    blade, blade_l: which way that hand's weapon points, in model space (roll, roll_l: turned about its own length)."""
    p = {n: np.asarray(v, float).copy() for n, v in (base or REST).items()}
    for n, v in k.items():
        if n in REST:
            p[n] = np.atleast_1d(np.asarray(v, float))
    c, _, _ = chest(p)
    for side, sh, el, wr in (('r', 'ar', 'er', 'wr'), ('l', 'al', 'el', 'wl')):
        hand, blade = k.get('hand_' + side), k.get('blade' if side == 'r' else 'blade_l')
        if hand is not None:
            v = c.T @ (np.asarray(hand, float) - shoulder(p, side))
            m, b = limb(side, v, np.asarray(k.get('pole_' + side, POLE[side]), float))
            p[sh], p[el] = euler(m, np.array([-60, 0, 0])), np.array([b])
        if blade is not None:
            _, _, f = arm_world(p, side, p[sh], p[el][0], (0, 0, 0))
            d = unit(f.T @ np.asarray(blade, float))
            z = np.array([0.0, 0.0, -1.0])
            ax = np.cross(z, d)
            s, co = np.linalg.norm(ax), float(np.dot(z, d))
            if s < 1e-6:
                m = np.eye(3) if co > 0 else rot(180, 0, 0)
            else:
                ax = ax / s
                K = np.array([[0, -ax[2], ax[1]], [ax[2], 0, -ax[0]], [-ax[1], ax[0], 0]])
                m = np.eye(3) + s * K + (1 - co) * K @ K
            p[wr] = euler(m @ rot(0, 0, k.get('roll' if side == 'r' else 'roll_l', 0)))
    return p


def mirrored(p):
    """The same pose with left and right exchanged."""
    q = {}
    for n, v in p.items():
        m = {'ar': 'al', 'al': 'ar', 'er': 'el', 'el': 'er', 'wr': 'wl', 'wl': 'wr', 'fr': 'fl', 'fl': 'fr', 'kr': 'kl', 'kl': 'kr'}.get(n, n)
        v = np.array(v, float)
        if n in ('rp', 'hp', 'fr', 'fl'):
            v = v * (-1, 1, 1)
        elif n in ('kr', 'kl'):
            v = -v
        elif len(v) == 3 and n != 'hold':
            v = v * (1, -1, -1)
        q[m] = v
    return q


def solve(p, last=None, ground=True):
    """Bone channels for a pose: {(bone, 'rotation' | 'position'): values}."""
    last = last or {}
    out = {}

    def near(b, d=None):
        return last.get((b, 'rotation'), d)

    p = dict(p)
    hp = np.array(p['hp'], float)
    rr, hr = rot(*p['rr']), rot(*p['hr'])
    feet = {}
    # the hips come down until both feet can be where they should
    for _ in range(12):
        worst = 0.0
        for s, f in (('r', 'fr'), ('l', 'fl')):
            j = HIP + hp + hr @ (LEG[s] - HIP)
            v = np.asarray(p[f], float) - j
            feet[s] = hr.T @ v
            if p[f][1] < 3:     # a foot in the air reaches as far as it can
                worst = max(worst, np.linalg.norm(v) - 11.9)
        if worst <= 0.001 or not ground:
            break
        hp[1] -= worst * 1.02
    p['hp'] = hp
    out['root', 'rotation'], out['root', 'position'] = np.array(p['rr'], float), np.array(p['rp'], float)
    out['hips', 'position'], out['hips', 'rotation'] = hp, np.array(p['hr'], float)
    out['torso', 'rotation'] = np.array(p['to'], float)
    for s, f, k in (('r', 'fr', 'kr'), ('l', 'fl', 'kl')):
        m, b = leg(feet[s], float(p[k][0]) * (1 if s == 'l' else 1) * -1)
        out['leg_' + s, 'rotation'] = euler(m, near('leg_' + s))
        out['shin_' + s, 'rotation'] = np.array([b, 0.0, 0.0])
    c, t, hw = chest(p)
    gaze = euler((rot(*p['hr']) @ rot(*p['to'])).T @ rot(*p['look']), near('head'))
    out['head', 'rotation'] = np.clip(gaze * 0.92, (-50, -62, -30), (50, 62, 30))
    out['arm_r', 'rotation'], out['forearm_r', 'rotation'] = np.array(p['ar'], float), np.array([-p['er'][0], 0.0, 0.0])
    out['hand_r', 'rotation'] = np.array(p['wr'], float)
    al, el = np.array(p['al'], float), float(p['el'][0])
    g = float(p['grip'][0])
    if g > 0.01:
        at, w, _ = arm_world(p, 'r', p['ar'], p['er'][0], p['wr'])
        goal = at + w @ np.asarray(p['hold'], float)
        free, _, _ = arm_world(p, 'l', al, el, (0, 0, 0))
        v = c.T @ (free + (goal - free) * min(1.0, g) - shoulder(p, 'l'))
        m, b = limb('l', v, POLE['l'])
        al, el = euler(m, near('arm_l', al)), b
    out['arm_l', 'rotation'], out['forearm_l', 'rotation'] = al, np.array([-el, 0.0, 0.0])
    out['hand_l', 'rotation'] = np.array(p['wl'], float) * (1 - min(1.0, g))
    return out


# ------------------------------------------------------------------------------------------------------------- timing
def _out(n):
    return lambda u: 1 - (1 - u) ** n


CURVE = {'line': lambda u: u, 'in': lambda u: u * u, 'in3': lambda u: u ** 3, 'out': _out(2), 'out3': _out(3), 'out4': _out(4),
         'soft': lambda u: u * u * (3 - 2 * u), 'snap': lambda u: 1 - 2 ** (-9 * u) if u < 1 else 1.0,
         'back': lambda u: 1 + 2.2 * (u - 1) ** 3 + 1.2 * (u - 1) ** 2}


def at(keys, t):
    """The pose at time t of keys [(time, pose, curve)]; the chest leads the arms a little and the wrists trail them."""
    out = {}
    for n in REST:
        s = min(max(t - PARTS[n] * 0.018, keys[0][0]), keys[-1][0])
        for (a, pa, _), (b, pb, curve) in zip(keys, keys[1:]):
            if s <= b or b == keys[-1][0]:
                u = min(1.0, max(0.0, (s - a) / max(1e-6, b - a)))
                e = CURVE[curve](u)
                out[n] = pa[n] + (pb[n] - pa[n]) * e
                if n in ('fr', 'fl'):
                    step = math.hypot(pb[n][0] - pa[n][0], pb[n][2] - pa[n][2])
                    if step > 1.0 and pa[n][1] < 0.5 and pb[n][1] < 0.5:
                        out[n] = out[n] + np.array([0, min(2.4, 0.34 * step) * math.sin(math.pi * e), 0])
                break
    return out


def turn_keys(keys):
    return [(t, p, c) for t, p, c in keys]


RATE = 40
LIMIT = {'rotation': 0.7, 'position': 0.05}


def thin(ts, vs, tol):
    """The fewest samples that still draw the same curve within tol."""
    keep = {0, len(ts) - 1}
    todo = [(0, len(ts) - 1)]
    while todo:
        a, b = todo.pop()
        if b - a < 2:
            continue
        u = ((ts[a + 1:b] - ts[a]) / (ts[b] - ts[a]))[:, None]
        e = np.abs(vs[a + 1:b] - (vs[a] + (vs[b] - vs[a]) * u)).max(axis=1)
        i = int(e.argmax())
        if e[i] > tol:
            i += a + 1
            keep.add(i)
            todo += [(a, i), (i, b)]
    return sorted(keep)


def num(x):
    x = round(float(x), 2)
    return int(x) if x == int(x) else x


def write(samples, ts, skip=()):
    """Bone tracks for the animation file from channels sampled at times ts."""
    bones = {}
    ts = np.asarray(ts, float)
    names = sorted({k for s in samples for k in s})
    for bone, ch in names:
        if bone in skip:
            continue
        vs = np.array([s[bone, ch] for s in samples])
        if np.abs(vs).max() < 0.02 and bone in ('root',):
            continue
        if bone.startswith('hand_') and np.abs(vs).max() < 0.5:
            continue
        idx = thin(ts, vs, LIMIT[ch] * (1.5 if bone.startswith(('hand', 'forearm', 'shin')) else 1))
        if len(idx) == 2 and np.abs(vs[0] - vs[-1]).max() < 0.02:
            idx = [0]
        track = {}
        for i in idx:
            k = f'{round(ts[i], 3):g}'
            track[k if '.' in k else k + '.0'] = [num(x) for x in vs[i]]
        bones.setdefault(bone, {})[ch] = track
    order = ('root', 'hips', 'torso', 'head', 'arm_r', 'forearm_r', 'hand_r', 'arm_l', 'forearm_l', 'hand_l', 'leg_r', 'shin_r', 'leg_l', 'shin_l')
    return {b: bones[b] for b in sorted(bones, key=lambda b: order.index(b) if b in order else 99)}


def bake(keys, length, loop=False, ground=True, extra=None, rate=RATE, skip=()):
    """An animation from keys, or from a function of time."""
    n = max(2, int(math.ceil(length * rate)))
    ts = [length * i / n for i in range(n + 1)]
    last, samples = None, []
    for t in ts:
        p = keys(t) if callable(keys) else at(keys, t)
        s = solve(p, last, ground)
        samples.append(s)
        last = s
    out = {}
    if loop:
        out['loop'] = loop
    out['animation_length'] = round(length, 3)
    out['bones'] = write(samples, ts, skip)
    if extra:
        out['bones'].update(extra)
    out['jointed'] = True
    return out
