"""Makes every Servant move like a body with joints: how they stand, walk, run, strike, flinch, fall and dodge, and gives
the motions written before the models had elbows and knees theirs.

    python tools/gen_motion.py [servant ...]

Standing, walking, running and the basic attacks are posed here (stances.py, strikes.py) and timed to the ticks at which
the code lands each blow. Every other motion keeps its own choreography: the straight limbs are given joints, the feet
are set on the ground, and it starts from and returns to the Servant's own stance instead of a blank one. A motion that
has been through here is marked "jointed" and is left alone the next time, so a new one can be written the old way by
the other generators and then passed through this. Run from the repository root.
"""
import glob
import json
import math
import os
import re
import sys

import numpy as np

import motion as m
import pose_view as pv
import stances
import strikes
from gen_combo_anims import snake
from motion import bake, pose

ROOT = os.path.join(os.path.dirname(__file__), '..')
ANIMS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'grailwar', 'animations', 'entity')
GEO = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'grailwar', 'geo', 'entity')
JAVA = os.path.join(ROOT, 'src', 'main', 'java', 'com', 'grailwar')
BODY = ('root', 'hips', 'torso', 'head', 'arm_r', 'arm_l', 'leg_r', 'leg_l', 'forearm_r', 'forearm_l', 'hand_r', 'hand_l',
        'shin_r', 'shin_l')
LOWER = ('forearm_r', 'forearm_l', 'hand_r', 'hand_l', 'shin_r', 'shin_l')
# gestures that may be made on the move: they leave the legs to the walk beneath them
OVERLAY = ('eat', 'fidget', 'emote')
ALIAS = {'alice': 'alice_kuonji', 'touko': 'touko_aozaki'}
HURTS = re.compile(r'\b(swing|slam|strike|shoot\w*|enemies\w*|fireVolley|magicBolt|fire|hurt)\(')


# ------------------------------------------------------------------------------------------------- what the code does
def attack_ticks():
    """Servant -> {attack: (duration, [ticks at which it hits])}."""
    out = {}
    for path in glob.glob(os.path.join(JAVA, '**', '*Entity.java'), recursive=True):
        q = path.replace('\\', '/')
        if q.endswith(('servant/EnkiduEntity.java', 'servant/RichardEntity.java')):
            continue
        src = open(path, encoding='utf-8').read()
        sid = snake(os.path.basename(path)[:-len('Entity.java')])
        sid = ALIAS.get(sid, sid)
        got = {}
        gensai = 'Kawakami' in path
        for k in ('attack1', 'attack2', 'attack3'):
            a = re.search(r'act\("' + k + r'",\s*(\d+)\)', src)
            if a:
                body = src[a.end():a.end() + 2600]
                n = re.search(r'\n    (private|public|protected|/\*\*)', body)
                body = body[:n.start()] if n else body
                hits = []
                for part in re.split(r'if \((?:t|tick)\s*==\s*', body)[1:]:
                    head = re.match(r'(\d+)((?:\s*\|\|\s*t\s*==\s*\d+)*)', part)
                    if HURTS.search(part):
                        hits += [int(head.group(1))] + [int(x) for x in re.findall(r'==\s*(\d+)', head.group(2))]
                for g in re.finditer(r'if \(t != (\d+)\) return', body):
                    hits.append(int(g.group(1)))
                got[k] = (int(a.group(1)), sorted(set(hits)) or [round(int(a.group(1)) * 0.36)])
                continue
            for kind, dur, hit in (('blade', 13, 5), ('bolt', 14, 7), ('attack', 11 if gensai else 13, 4 if gensai else 5)):
                if re.search(kind + r'\("' + k + '"', src):
                    got[k] = (dur, [hit])
            b = re.search(r'(?:basic|fireRune)\("' + k + r'",\s*(\d+),\s*(\d+)', src)
            if b:
                got[k] = (int(b.group(1)), [int(b.group(2))])
        if got:
            out[sid] = got
    return out


# ---------------------------------------------------------------------------------------------------------- standing
def idle(sid):
    """Breath in the chest and shoulders, weight drifting from one foot to the other, a glance that wanders."""
    s = stances.stance_of(sid)
    low = s['hp'][1] < -3.5
    n = 4.8 if not low else 4.0
    deep = 1.25 if low else 1.0

    def f(t):
        a = 2 * math.pi * t / n
        br, late = math.sin(2 * a), math.sin(2 * a - 0.7)
        sway = math.sin(a)
        return pose(s, hp=s['hp'] + (0.35 * sway, -0.16 + 0.2 * br, 0.12 * math.cos(a)), hr=s['hr'] + (0, 1.0 * sway, 0.6 * sway),
                    to=s['to'] + (-1.5 * deep * br, 0.9 * sway, -0.7 * sway), look=s['look'] + (0.9 * late, 2.2 * math.sin(a + 0.9), 0.5 * sway),
                    ar=s['ar'] + (-1.8 * late, 0, -1.3 * deep * br), al=s['al'] + (-1.8 * late, 0, 1.3 * deep * br),
                    er=s['er'] + 1.8 * late, el=s['el'] + 1.8 * late, wr=s['wr'] + (1.2 * late, 0, 0))

    return bake(f, n, loop=True, rate=20)


# ----------------------------------------------------------------------------------------------------------- walking
def hang(x, y, z, e, blade=None, roll=0):
    return ('hold', (x, y, z), e, blade, roll)


FREE, SMALL, STANCE = ('free', 1.0), ('free', 0.45), ('stance',)
LOW_BLADE = hang(12, 0, -18, 24, (-0.3, -0.42, -0.85))
# right arm, left arm walking; right arm, left arm running; how far the body leans into the run
CARRY = {
    'knight': (LOW_BLADE, FREE, hang(42, 0, -20, 26, (-0.3, -0.16, 0.94)), FREE, 20),
    'tail': (hang(16, 0, -22, 22, (-0.45, -0.5, -0.5)), FREE, hang(48, 0, -24, 22, (-0.35, -0.22, 0.9)), FREE, 24),
    'heavy': (STANCE, FREE, STANCE, FREE, 16),
    'fencer': (hang(-12, 0, -10, 34, (0.05, -0.3, -0.95)), FREE, hang(34, 0, -22, 26, (-0.3, -0.1, 0.95)), FREE, 18),
    'nodachi': (STANCE, SMALL, hang(40, 0, -22, 18, (-0.35, -0.18, 0.92)), FREE, 18),
    'iai': (hang(18, 0, -10, 46, (-0.1, -0.08, -0.99)), SMALL, hang(30, 0, -14, 62, (-0.12, 0.0, -0.99)), hang(-30, 20, 6, 70), 28),
    'spear': (hang(14, 0, -12, 40, (0.05, 0.14, -0.99)), FREE, hang(28, 0, -16, 56, (0.05, 0.06, -1)), FREE, 22),
    'lancer': (hang(20, 0, -16, 44, (0.06, -0.12, -0.99)), FREE, hang(40, 0, -20, 50, (0.06, -0.1, -0.99)), FREE, 32),
    'twinspear': (hang(10, 0, -16, 34, (0.0, 0.08, -1)), hang(10, 0, 16, 34, (0.0, 0.08, -1)),
                  hang(44, 0, -24, 22, (-0.2, 0.0, 0.98)), hang(44, 0, 24, 22, (0.2, 0.0, 0.98)), 26),
    'banner': (STANCE, SMALL, hang(-58, -4, -26, 50, (-0.05, 0.94, 0.34), 160), FREE, 16),
    'staff': (STANCE, SMALL, hang(22, 0, -18, 44, (0.0, 0.1, -0.99)), FREE, 14),
    'twin': (hang(8, 0, -16, 26, (-0.1, -0.3, -0.95)), hang(8, 0, 16, 26, (0.1, -0.3, -0.95)),
             hang(52, 0, -24, 16, (-0.3, -0.1, 0.95)), hang(52, 0, 24, 16, (0.3, -0.1, 0.95)), 28),
    'prowl': (hang(26, 0, -26, 24, (-0.3, -0.1, -0.95)), hang(26, 0, 26, 24, (0.3, -0.1, -0.95)),
              hang(66, 0, -22, 8, (-0.2, 0.0, 0.98)), hang(66, 0, 22, 8, (0.2, 0.0, 0.98)), 42),
    'knife': (hang(10, 0, -10, 52, (0.1, 0.0, -0.99)), FREE, hang(60, 0, -18, 10, (-0.2, 0.0, 0.98)), hang(60, 0, 18, 10), 36),
    'still': (SMALL, FREE, hang(50, 0, -18, 14, (-0.2, -0.1, 0.97)), FREE, 26),
    'fists': (FREE, FREE, FREE, FREE, 18), 'master': (SMALL, SMALL, FREE, FREE, 12), 'claws': (FREE, FREE, FREE, FREE, 24),
    'brute': (FREE, FREE, FREE, FREE, 30), 'mage': (FREE, FREE, FREE, FREE, 14), 'poise': (FREE, FREE, FREE, FREE, 14),
    'open': (SMALL, SMALL, SMALL, SMALL, 8), 'book': (SMALL, STANCE, FREE, STANCE, 12), 'mirror': (SMALL, STANCE, FREE, STANCE, 12),
    'king': (STANCE, STANCE, FREE, FREE, 8), 'cane': (STANCE, SMALL, STANCE, FREE, 18),
    'bow': (FREE, hang(-12, 0, 10, 24, (0.05, -0.45, -0.9)), FREE, hang(-20, 0, 14, 50, (0.1, -0.5, -0.86)), 18), 'shield': (FREE, STANCE, FREE, hang(-40, 10, 4, 70, (0.1, 0, -1)), 18),
}
POSTURE = {'brute': 20, 'cane': 24, 'prowl': 20, 'lancer': 10, 'iai': 10, 'king': -4, 'open': 5}


def gait(sid, run):
    """One full stride. Each foot is set down ahead, carried back under the body as the body passes over it, and swung
    through with the knee bent; the hips turn with the leading leg and the shoulders against it."""
    style = stances.STYLE[sid]
    s = stances.stance_of(sid)
    wr, wl, rr, rl, lean = CARRY[style]
    right, left = (rr, rl) if run else (wr, wl)
    n = 0.72 if run else 1.0
    down = 0.36 if run else 0.6            # how much of the stride a foot spends on the ground
    ahead, behind = (-6.2, 9.4) if run else (-4.6, 5.0)
    if style in ('prowl', 'lancer', 'knife') and run:
        ahead, behind = -7.6, 9.8
    lift = 5.6 if run else 2.0
    crouch = {'prowl': -2.6, 'lancer': -1.4, 'iai': -1.2, 'knife': -0.8, 'brute': -1.2, 'cane': -0.8}.get(style, 0)
    if style in ('open', 'king', 'cane', 'staff') and not run:
        ahead, behind, lift = ahead * 0.8, behind * 0.8, 1.6
    lean = lean if run else 4 + POSTURE.get(style, 0)

    def foot(u, side):
        u %= 1
        x = side * (1.3 if run else 1.5)
        if u < down:
            k = u / down
            heel = max(0.0, (k - 0.72) / 0.28)
            return x, heel * (0.9 if run else 0.7), ahead + (behind - ahead) * k
        k = (u - down) / (1 - down)
        e = k * k * (3 - 2 * k)
        z = behind + (ahead - behind) * e - (1.6 if run else 0.8) * math.sin(math.pi * k) * k
        y = lift * math.sin(math.pi * k ** 0.72) + (0.9 if run else 0.7) * (1 - k) ** 2
        return x, y, z

    def arm(spec, side, swing):
        key = 'r' if side < 0 else 'l'
        if spec[0] == 'stance':
            return {'a' + key: s['a' + key] + (1.6 * swing, 0, 0), 'e' + key: s['e' + key], 'w' + key: s['w' + key]}
        if spec[0] == 'free':
            k = spec[1] * (46 if run else 27)
            bent = (84 - 16 * swing) if run else (20 - 13 * swing)
            z = side * (13 if style == 'brute' else 7) * (1.2 if run else 1)
            return {'a' + key: (swing * k + (8 if run else 2), -side * (10 if run else 3) * max(0, -swing), z),
                    'e' + key: max(6, bent * (0.55 + 0.45 * spec[1]))}
        _, a, e, blade, roll = spec
        d = {'a' + key: (a[0] + (4 if run else 3) * swing, a[1], a[2]), 'e' + key: e}
        if blade:
            d['blade' if key == 'r' else 'blade_l'] = blade
            d['roll' if key == 'r' else 'roll_l'] = roll
        return d

    def f(t):
        u = t / n
        w = 2 * math.pi * u
        mid = down / 2
        # lowest with the weight on a bent knee, highest just as it leaves the ground (running) or passes over it (walking)
        y = -2.0 - 0.95 * math.cos(4 * math.pi * (u - mid)) if run else -0.95 + 0.5 * math.cos(4 * math.pi * (u - mid))
        lead = math.cos(w)                          # 1 as the right foot lands ahead
        over = math.cos(w - 2 * math.pi * mid)      # 1 with the weight on the right foot
        k = 1.5 if run else 1.0
        p = {'hp': (-0.55 * over * (0.6 if run else 1), y + crouch, -0.6 if run else 0), 'hr': (3 if run else 0, 6.5 * lead * k, 2.2 * over),
             'to': (lean + 1.6 * math.sin(2 * w), -11 * lead * k, -2.6 * over), 'look': (2 if run else 0, 0, 0),
             'fr': foot(u, -1), 'fl': foot(u + 0.5, 1), 'kr': (4,), 'kl': (-4,), 'grip': 0}
        p.update(arm(right, -1, lead))      # the arm goes back as its own leg goes forward
        p.update(arm(left, 1, -lead))
        return pose(m.REST, **p)

    return bake(f, n, loop=True, ground=False)


def hover(sid):
    """Held up by nothing: the body hanging easily, one knee drawn up, the toes trailing."""
    s = stances.stance_of(sid)
    n = 3.2

    def f(t):
        a = 2 * math.pi * t / n
        return pose(s, hp=(0, 0.8 * math.sin(a), 0), hr=(6, s['hr'][1] * 0.4, 0), to=(4 + 1.5 * math.sin(a - 0.6), s['to'][1] * 0.5, 0),
                    fr=(-2.2, 2.6 + 0.5 * math.sin(a - 0.8), 3.4), fl=(2.0, 5.4 + 0.5 * math.sin(a - 1.1), -2.2), kr=(6,), kl=(-10,),
                    ar=s['ar'] + (0, 0, -8 - 3 * math.sin(a - 0.9)), al=s['al'] + (0, 0, 8 + 3 * math.sin(a - 0.9)))

    return bake(f, n, loop=True, ground=False, rate=20)


# ---------------------------------------------------------------------------------------------------------- striking
def attack(sid, n, ticks, hits):
    """Drawn back quickly, thrown at the foe on the tick the code says, carried through, and recovered to the stance."""
    s = stances.stance_of(sid)
    style = stances.STYLE[sid]
    wind, contact, through = strikes.blows(sid, style, n, s)
    length = ticks / 20
    first = (hits[0] + 0.5) / 20
    keys = [(0, s, 'line'), (first * 0.6, wind[0], 'out'), (first, contact[0], 'in')]
    t = first
    if len(hits) > 1:
        # blow after blow from alternate sides, each rebounding into the next
        other = strikes.blows(sid, style, 2 if n == 1 else 1, s)
        for i, h in enumerate(hits[1:], 1):
            w, c, f = other if i % 2 else (wind, contact, through)
            then = max((h + 0.5) / 20, t + 0.05)
            if then - t > 0.12:
                keys.append((t + (then - t) * 0.45, w[0], 'out'))
            keys.append((then, c[0], 'in'))
            through, t = f, then
    left = length - t
    keys.append((t + max(0.06, left * 0.24), through, 'out3'))
    keys.append((t + left * 0.5, pose(through, hp=through['hp'] * 0.94), 'line'))
    keys.append((length, s, 'soft'))
    return bake(keys, length)


# ------------------------------------------------------------------------------------------------- being struck, falling
def damage(sid):
    s = stances.stance_of(sid)
    back = pose(s, hp=s['hp'] + (0, -0.9, 2.2), to=s['to'] + (-24, 14, 4), hr=s['hr'] + (0, 6, 0), look=(-16, 10, 8), fr=s['fr'] + (0, 0, 1.6),
                ar=s['ar'] + (22, 0, -26), al=s['al'] + (22, 0, 26), er=s['er'] * 0.7 + 12, el=s['el'] * 0.7 + 12, grip=0.0)
    over = pose(s, hp=s['hp'] + (0, -1.1, 1.0), to=s['to'] + (8, 2, 0), look=(8, 0, 0))
    # the legs are left to whatever they were doing: a blow does not stop a Servant who is running
    return bake([(0, s, 'line'), (0.08, back, 'out3'), (0.17, pose(back, hp=back['hp'] + (0, -0.2, 0.2)), 'line'), (0.31, over, 'soft'),
                 (0.5, s, 'soft')], 0.5, skip=('hips', 'leg_r', 'leg_l', 'shin_r', 'shin_l'))


def death(sid, n):
    """The knees go first, then the hands, and then there is nothing holding the rest up."""
    s = stances.stance_of(sid)
    jolt = pose(s, hp=s['hp'] + (0, -0.6, 1.6), to=s['to'] + (-18, 8, 0), look=(-20, 6, 6), ar=s['ar'] + (20, 0, -20), al=s['al'] + (20, 0, 20), grip=0)
    knees = pose(hp=(0.4, -6.6, 1.6), hr=(4, -8, 0), to=(14, 4, 2), look=(30, 0, 4), fr=(-2.6, 0.6, 7.0), fl=(2.4, 0.6, 6.6), kr=(10,), kl=(-10,),
                 ar=(2, 0, -14), er=(16,), al=(2, 0, 14), el=(20,), wr=s['wr'] * 0.4)
    sunk = pose(knees, hp=(0.4, -6.2, 1.5), to=(22, 4, 2))
    bowed = pose(knees, hp=(0.6, -7.2, 1.2), to=(44, 6, 4), look=(62, 0, 6), ar=(-34, 0, -10), al=(-30, 0, 12), er=(12,), el=(16,))
    fallen = pose(knees, hp=(1.2, -9.6, -0.6), hr=(58, 4, 6), to=(26, 8, 6), look=(86, 18, 20), fr=(-2.8, 1.0, 9.4), fl=(2.6, 1.0, 9.0),
                  ar=(-96, 0, -34), er=(20,), al=(-72, 0, 30), el=(40,))
    return bake([(0, s, 'line'), (n * 0.08, jolt, 'out3'), (n * 0.34, knees, 'in'), (n * 0.46, sunk, 'out'), (n * 0.66, bowed, 'soft'),
                 (n * 0.86, fallen, 'in'), (n, fallen, 'line')], n, ground=False)


# --------------------------------------------------------------------------------- giving older motions their joints
def keys_of(tr):
    if not isinstance(tr, dict) or 'vector' in tr:
        return [(0.0, np.array(pv.vec(tr)), 'linear')]
    out = []
    for k, v in sorted(((float(k), v) for k, v in tr.items()), key=lambda x: x[0]):
        out.append((k, np.array(pv.vec(v)), (v.get('easing', 'linear') if isinstance(v, dict) else 'linear').lower()))
    return out


def eased(ks, t):
    """The value at t of keys [(time, number, easing)]."""
    if t <= ks[0][0]:
        return ks[0][1]
    for (a, x, _), (b, y, e) in zip(ks, ks[1:]):
        if t <= b:
            return x + (y - x) * pv.EASE.get(e, pv.EASE['linear'])((t - a) / max(1e-6, b - a))
    return ks[-1][1]


def ramp_keys(tr):
    """How far into the motion a bone is: 0 where the old motion rested on the blank pose, 1 once it has begun."""
    ks = keys_of(tr)
    n = len(ks)
    return [(t, 0.0 if np.abs(v).max() < 0.01 and i in (0, n - 1) and n > 1 else 1.0, e) for i, (t, v, e) in enumerate(ks)]


def elbow_keys(tr):
    """How bent the arm is at each key: folded while it is drawn back, straight as the blow lands, easy otherwise."""
    ks = keys_of(tr)
    out = []
    for i, (t, v, e) in enumerate(ks):
        nxt = ks[i + 1] if i + 1 < len(ks) else None
        jump = np.abs(nxt[1] - v).max() if nxt else 0
        if e in ('easeoutexpo', 'easeinquad'):
            b = 12 if abs(v[2]) <= 60 else 20
        elif nxt and nxt[2] in ('easeoutexpo', 'easeinquad') and v[0] < -140:
            b = 34      # held high, not yet drawn back
        elif nxt and nxt[2] in ('easeoutexpo', 'easeinquad') and jump > 35:
            b = 74 if v[0] < -20 or v[0] > 15 else 56
        elif e == 'easeoutquad':
            b = 24
        else:
            b = 40
        out.append((t, float(b), e))
    return out


DRAG = {'longsword': 1, 'sword': 1, 'heavy': 1, 'rapier': 0.7, 'iai': 1, 'spear': 0.3, 'twinspear': 0.3, 'pole': 0.4, 'twin': 0.7, 'claw': 0.5,
        'knife': 0.4, 'cane': 0.4}


def joint(sid, name, anim):
    """An old straight-limbed motion, with elbows, knees, feet on the ground and the Servant's stance at either end."""
    s = stances.stance_of(sid)
    rest_head = m.solve(s)['head', 'rotation']
    length = pv.length(anim)
    bones = anim['bones']
    has = {b for b in bones if b in BODY}
    legs = ('leg_r' in has or 'leg_l' in has) and 'shin_r' not in has
    loose = name.startswith(OVERLAY)
    planted = not legs and not loose and 'shin_r' not in has      # the old motion forgot the legs: they brace where they stand
    fam = strikes.family(sid, stances.STYLE[sid])
    drag = DRAG.get(fam, 0)
    blade = {'twin': 2, 'twinspear': 2, 'claw': 2}.get(fam, 1) if fam in DRAG or fam in ('king', 'wand') else 0
    old = {b: bones[b].get('rotation') for b in has}
    pos = {b: bones[b].get('position') for b in has}
    bend = {b: elbow_keys(old[b]) for b in ('arm_r', 'arm_l') if old.get(b)}
    begun = {b: ramp_keys(old[b]) for b in has if old.get(b)}
    n = max(2, int(math.ceil(length * m.RATE)))
    ts = [length * i / n for i in range(n + 1)]

    def val(tr, t):
        return np.array(pv.channel(tr, t)) if tr else np.zeros(3)

    # both hands moving as one, on a weapon held in the right: keep them on it
    both = 0.0
    if old.get('arm_r') and old.get('arm_l') and fam in ('longsword', 'heavy', 'pole', 'spear', 'sword'):
        gap = max(np.abs(val(old['arm_r'], t) - val(old['arm_l'], t) * (1, -1, -1)).max() for t in ts)
        both = 1.0 if gap < 24 else 0.0

    def raw(t):
        p = {}
        w = {b: eased(begun[b], t) if b in begun else 1.0 for b in has}
        tor, wt = val(old.get('torso'), t), w.get('torso', 0.0)
        if 'torso' in has:
            if loose:
                p['to'] = s['to'] * (1 - wt) + tor - s['hr'] * (0, wt, 0)
            else:
                p['hr'] = s['hr'] * (1 - wt) + np.array([0, tor[1] * 0.34, 0])
                p['to'] = s['to'] * (1 - wt) + tor * (1, 0.66, 1)
        for k in 'rl':
            b = 'arm_' + k
            if not old.get(b):
                continue
            e = eased(bend[b], t) * w[b]
            p['a' + k] = s['a' + k] * (1 - w[b]) + val(old[b], t) + np.array([0.42 * e, 0, 0])
            p['e' + k] = s['e' + k] * (1 - w[b]) + e
            p['w' + k] = s['w' + k] * (1 - w[b])
        wa = w['arm_r'] if old.get('arm_r') else 0.0
        p['grip'] = s['grip'] * (1 - wa) + both * wa
        if both:
            p['hold'] = s['hold'] * (1 - wa) + np.array([0, 0, 2.6]) * wa
        hp = val(pos.get('hips'), t)
        p['rr'], p['rp'] = val(old.get('root'), t), val(pos.get('root'), t)
        if legs:
            wl = max(w.get('leg_r', 0.0), w.get('leg_l', 0.0))
            f = {k: np.array([x, 12.0, 0.0]) + hp + m.rot(*val(old.get('leg_' + k), t)) @ np.array([0, -12.0, 0]) for k, x in (('r', -2), ('l', 2))}
            air = max(0.0, min(f['r'][1], f['l'][1]) - 0.7)
            up = min(1.0, air / 2.0)
            for k, x in (('r', -2), ('l', 2)):
                q = f[k]
                y = q[1] - air
                y = 0.0 if y < 3.2 else y - 3.2 if y < 8 else y - 3.2 * (12 - y) / 4
                # off the ground the legs are drawn up under the body
                p['f' + k] = np.array([q[0], y + (air + 2.2 * up if air > 0 else 0), max(-9.5, min(9.0, q[2]))]) + (s['f' + k] - np.array([x, 0, 0])) * (1 - wl)
                p['k' + k] = s['k' + k] * (1 - wl) + np.array([6.0 if k == 'r' else -6.0]) * wl
            p['hp'] = s['hp'] * (1 - wl) + hp + np.array([0, -1.3 * wl * (1 - up), 0])
        else:
            p['hp'] = s['hp'] + hp
            if planted:
                p['hp'] = p['hp'] + np.array([0, -0.9 - 0.02 * abs(tor[0]), -0.07 * tor[0]]) * wt
        return pose(s, **p), w

    samples, last, prev, lag = [], None, None, 0.0
    for t in ts:
        p, w = raw(t)
        aim = p['ar'][0] - p['er'][0]
        if prev is not None and drag and old.get('arm_r'):
            # the blade trails the hand that swings it
            lag = 0.7 * lag + 0.3 * max(-42.0, min(42.0, -0.026 * drag * (aim - prev) / (ts[1] - ts[0])))
            p['wr'] = p['wr'] + np.array([lag, 0, 0])
        prev = aim
        if fam in ('bow', 'shield') and old.get('arm_l'):
            # a bow or a shield on an outstretched arm faces where the arm points
            out_ = min(1.0, max(0.0, (p['el'][0] - p['al'][0] - 35) / 45))
            p['wl'] = p['wl'] + np.array([90 * out_ * w['arm_l'], 0, 0])
        if blade:
            # raised overhead a blade stands up out of the hands, not back over the shoulders
            for k in ('r', 'l') if blade > 1 else ('r',):
                if old.get('arm_' + k):
                    p['w' + k] = p['w' + k] + np.array([62 * w['arm_' + k] * min(1.0, max(0.0, (p['e' + k][0] - p['a' + k][0] - 112) / 46)), 0, 0])
        q = m.solve(p, last)
        if old.get('head'):
            q['head', 'rotation'] = val(old['head'], t) + (1 - w['head']) * rest_head
        samples.append(q)
        last = q
    keep = set()
    if legs or pos.get('hips') or ('torso' in has and not loose):
        keep.add('hips')
    for b in ('root', 'torso', 'head'):
        if b in has:
            keep.add(b)
    for k in 'rl':
        if old.get('arm_' + k):
            keep |= {'arm_' + k, 'forearm_' + k, 'hand_' + k}
    if legs or planted:
        keep |= {'leg_r', 'leg_l', 'shin_r', 'shin_l'}
    for q in samples:
        if not (legs or planted or pos.get('hips')):
            q.pop(('hips', 'position'))
        for b in LOWER:
            if old.get(b):
                q.pop((b, 'rotation'))
    out = {}
    if 'loop' in anim:
        out['loop'] = anim['loop']
    out['animation_length'] = round(length, 3)
    out['bones'] = m.write(samples, ts, [b for b in BODY if b not in keep])
    for b, v in bones.items():
        if b not in BODY:
            out['bones'][b] = v
        elif b in LOWER:
            out['bones'].setdefault(b, {}).update(v)
        elif 'scale' in v:
            out['bones'].setdefault(b, {})['scale'] = v['scale']
    for k in anim:
        if k not in ('loop', 'animation_length', 'bones'):
            out[k] = anim[k]
    out['jointed'] = True
    return out


# ------------------------------------------------------------------------------------------------------------ writing
def visible(sid):
    g = json.load(open(os.path.join(GEO, sid + '.geo.json'), encoding='utf-8'))['minecraft:geometry'][0]
    return {b['name'] for b in g['bones'] if b.get('cubes')}


def stamp(t):
    k = f'{round(t, 3):g}'
    return k if '.' in k else k + '.0'


def keep_cloth(old, new, seen):
    """Capes, wings and the like go on swaying as they did, at the new length."""
    r = new['animation_length'] / pv.length(old)
    for bone, v in old['bones'].items():
        if bone in BODY or bone not in seen:
            continue
        new['bones'][bone] = {ch: {stamp(float(k) * r): x for k, x in tr.items()} if isinstance(tr, dict) and 'vector' not in tr else tr
                              for ch, tr in v.items()}
    return new


def dump(data):
    rows = [f'    {json.dumps(k)}: {json.dumps(v, separators=(",", ":"), ensure_ascii=False)}' for k, v in data['animations'].items()]
    return '{\n  "format_version": "1.8.0",\n  "animations": {\n' + ',\n'.join(rows) + '\n  }\n}\n'


def rework(sid, anims, timing):
    seen = visible(sid)
    out = {}
    for name, a in anims.items():
        if a.get('jointed'):
            out[name] = a
        elif name in ('idle', 'walk', 'run', 'fly'):
            new = idle(sid) if name == 'idle' else hover(sid) if name == 'fly' else gait(sid, name == 'run')
            out[name] = keep_cloth(a, new, seen)
        elif name in ('attack1', 'attack2', 'attack3') and name in timing:
            out[name] = attack(sid, int(name[-1]), *timing[name])
        elif name == 'damage':
            out[name] = damage(sid)
        elif name == 'death':
            out[name] = death(sid, pv.length(a))
        else:
            out[name] = joint(sid, name, a)
    return out


def main(ids):
    timing = attack_ticks()
    n = 0
    for sid in ids or sorted(stances.STYLE):
        path = os.path.join(ANIMS, sid + '.animation.json')
        data = json.load(open(path, encoding='utf-8'))
        if all(a.get('jointed') for a in data['animations'].values()):
            continue
        data['animations'] = rework(sid, data['animations'], timing.get(sid, {}))
        with open(path, 'w', encoding='utf-8', newline='\n') as f:
            f.write(dump(data))
        n += 1
        print(sid, os.path.getsize(path) // 1024, 'KB', flush=True)
    print(n, 'Servants moved')


if __name__ == '__main__':
    main(sys.argv[1:])
