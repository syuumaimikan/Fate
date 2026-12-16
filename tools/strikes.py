"""The basic attacks of every way of fighting, as the few poses that make each blow.

Each entry gives, from the Servant's own stance, the poses of one attack: drawn back, at the moment of contact (one pose
for each blow that lands) and carried through. gen_motion.py puts them on the ticks at which the code deals the damage.
"""
from motion import mirrored, pose

FAMILY = {
    'knight': 'longsword', 'tail': 'sword', 'heavy': 'heavy', 'fencer': 'rapier', 'nodachi': 'sword', 'iai': 'iai',
    'spear': 'spear', 'lancer': 'spear', 'twinspear': 'twinspear', 'banner': 'pole', 'staff': 'pole', 'twin': 'twin', 'prowl': 'claw',
    'knife': 'knife', 'still': 'knife', 'fists': 'fists', 'master': 'palms', 'claws': 'rake', 'brute': 'smash', 'mage': 'cast',
    'poise': 'cast', 'open': 'shade', 'book': 'cast', 'mirror': 'cast', 'king': 'king', 'cane': 'cane', 'bow': 'bow', 'shield': 'shield',
}

# ---------------------------------------------------------------------------------------------- where the body goes
# right side leading back, then driven through: the base of every cut from the right
BACK_R = dict(hp=(0, -2.2, 1.6), hr=(0, -36, 0), to=(-4, -22, 0), fl=(2.6, 0, -3.6), fr=(-3.0, 0, 4.6), kr=(36,), kl=(0,))
INTO_R = dict(hp=(0, -3.6, -2.6), hr=(0, 12, 0), to=(16, 22, 0), fl=(3.0, 0, -7.6), fr=(-2.6, 0, 5.6), kr=(10,), kl=(-10,))
PAST_R = dict(hp=(0, -3.9, -3.0), hr=(0, 20, 0), to=(24, 34, 0), fl=(3.0, 0, -7.6), fr=(-2.6, 0, 5.6), kr=(6,), kl=(-12,))
# wound the other way, the right foot passing through
BACK_L = dict(hp=(0, -2.8, 0.6), hr=(0, 24, 0), to=(14, 30, 0), fl=(2.8, 0, -3.0), fr=(-2.6, 0, 3.6), kr=(10,), kl=(-20,))
INTO_L = dict(hp=(0, -3.0, -2.4), hr=(0, -16, 0), to=(6, -24, 0), fr=(-3.0, 0, -6.6), fl=(2.8, 0, 5.0), kr=(16,), kl=(-16,))
PAST_L = dict(hp=(0, -3.0, -2.6), hr=(0, -28, 0), to=(0, -36, 0), fr=(-3.0, 0, -6.6), fl=(2.8, 0, 5.0), kr=(24,), kl=(-10,))
# everything overhead, then everything down
HIGH = dict(hp=(0, -0.2, 1.4), hr=(0, -10, 0), to=(-16, -4, 0), fl=(2.6, 1.6, -4.6), fr=(-2.8, 0, 3.2), kr=(18,), kl=(-8,))
DOWN = dict(hp=(0, -4.8, -2.8), hr=(0, -6, 0), to=(36, 4, 0), fl=(3.2, 0, -8.0), fr=(-3.0, 0, 5.4), kr=(20,), kl=(-10,))
LOW = dict(hp=(0, -5.6, -2.8), hr=(0, -4, 0), to=(46, 6, 0), fl=(3.2, 0, -8.0), fr=(-3.0, 0, 5.4), kr=(22,), kl=(-14,))
# a thrust: gathered behind the front foot, then the whole length of the body behind the point
COIL = dict(hp=(0, -3.0, 1.8), hr=(0, -54, 0), to=(10, -16, 0), fl=(2.0, 0, -4.4), fr=(-2.8, 0, 5.0), kr=(50,), kl=(4,))
LUNGE = dict(hp=(0, -4.8, -3.8), hr=(0, -6, 0), to=(22, 18, 0), fl=(2.6, 0, -9.0), fr=(-2.4, 0, 6.6), kr=(22,), kl=(-4,))

FREE_BACK = dict(al=(30, 0, 34), el=(40,))


def longsword(n, s):
    if n == 1:   # from the right shoulder down across the body
        return [pose(s, **BACK_R, ar=(-146, -4, -26), er=(84,), blade=(-0.3, 0.72, 0.62), grip=1)], \
               [pose(s, **INTO_R, ar=(-58, 22, 6), er=(10,), blade=(0.12, -0.12, -0.98), grip=1)], \
               pose(s, **PAST_R, ar=(-14, 46, 16), er=(26,), blade=(0.72, -0.62, -0.2), grip=1)
    if n == 2:   # back up the way it came
        return [pose(s, **BACK_L, ar=(-6, 50, 18), er=(36,), blade=(0.85, -0.46, 0.2), grip=1)], \
               [pose(s, **INTO_L, ar=(-78, -2, -14), er=(10,), blade=(-0.2, 0.16, -0.96), grip=1)], \
               pose(s, **PAST_L, ar=(-128, -22, -48), er=(34,), blade=(-0.8, 0.55, 0.2), grip=0.2, al=(-40, 0, 30), el=(40,))
    return [pose(s, **HIGH, ar=(-158, 0, -8), er=(70,), blade=(0, 0.1, 1), grip=1)], \
           [pose(s, **DOWN, ar=(-62, 12, 6), er=(6,), blade=(0.02, -0.2, -0.98), grip=1)], \
           pose(s, **LOW, ar=(-34, 14, 8), er=(16,), blade=(0.04, -0.75, -0.66), grip=1)


def sword(n, s):
    if n == 1:
        return [pose(s, **BACK_R, ar=(-150, -10, -40), er=(78,), blade=(-0.45, 0.5, 0.74), al=(-58, 10, 14), el=(30,))], \
               [pose(s, **INTO_R, ar=(-62, 26, 4), er=(8,), blade=(0.08, -0.15, -0.98), al=(20, 0, 30), el=(48,))], \
               pose(s, **PAST_R, ar=(-8, 52, 18), er=(24,), blade=(0.75, -0.6, 0.1), al=(34, 0, 38), el=(40,))
    if n == 2:
        return [pose(s, **BACK_L, ar=(-22, 62, 22), er=(52,), blade=(0.92, 0.05, 0.38), al=(16, 0, 26), el=(50,))], \
               [pose(s, **INTO_L, ar=(-84, 0, -18), er=(8,), blade=(-0.12, 0.06, -0.99), al=(-30, 0, 30), el=(46,))], \
               pose(s, **PAST_L, ar=(-56, -20, -80), er=(16,), blade=(-0.94, 0.16, 0.3), al=(-44, 8, 24), el=(54,))
    return [pose(s, **HIGH, ar=(-166, 0, -14), er=(66,), blade=(-0.1, 0.16, 0.98), al=(-70, 6, 10), el=(24,))], \
           [pose(s, **DOWN, ar=(-66, 14, 4), er=(4,), blade=(0.02, -0.25, -0.97), al=(40, 0, 34), el=(34,))], \
           pose(s, **LOW, ar=(-30, 18, 6), er=(14,), blade=(0.06, -0.8, -0.6), al=(48, 0, 40), el=(26,))


def heavy(n, s):
    """The same cuts with more iron in them: longer drawn, and the weight dragging the body after it."""
    w, c, f = sword(n, s)
    w = [pose(w[0], hp=w[0]['hp'] + (0, 0.5, 1.0), to=w[0]['to'] + (-6, -10 if n == 1 else 8 if n == 2 else 0, 0), grip=0.9 if n != 2 else 0)]
    c = [pose(c[0], hp=c[0]['hp'] + (0, -0.6, -0.4), grip=0.9 if n != 2 else 0)]
    f = pose(f, to=f['to'] + (8, 12 if n == 1 else -12 if n == 2 else 0, 0), hp=f['hp'] + (0, -0.8, 0))
    return w, c, f


def rapier(n, s):
    lead = dict(hp=(0, -2.6, 1.8), hr=(0, 40, 0), to=(0, 6, 0), fr=(-1.4, 0, -4.2), fl=(2.6, 0, 4.4), kr=(0,), kl=(-44,))
    reach = dict(hp=(0, -4.4, -3.4), hr=(0, 50, 0), to=(14, 14, 0), fr=(-1.6, 0, -9.4), fl=(2.6, 0, 6.0), kr=(0,), kl=(-40,))
    if n == 1:
        return [pose(s, **lead, ar=(-30, 10, -20), er=(96,), blade=(0.12, 0.1, -0.99), al=(20, 0, 60), el=(60,))], \
               [pose(s, **reach, ar=(-92, 12, 0), er=(2,), blade=(0.04, 0.0, -1), al=(44, 0, 50), el=(14,))], \
               pose(s, **reach, ar=(-90, 16, 2), er=(6,), blade=(0.1, 0.06, -0.99), al=(48, 0, 54), el=(12,))
    w, c, f = sword(2 if n == 2 else 1, s)
    return w, c, f


def iai(n, s):
    draw = dict(hp=(0, -4.4, 0.6), hr=(0, -46, 0), to=(26, -22, 0), fl=(2.4, 0, -5.6), fr=(-3.2, 0, 5.0), kr=(40,), kl=(0,))
    if n == 1:
        return [pose(s, **draw, ar=(30, 10, -6), er=(74,), blade=(0.2, 0.0, -0.98), al=(-30, 20, -4), el=(60,))], \
               [pose(s, **LUNGE, ar=(-84, 6, -16), er=(4,), blade=(-0.1, 0.02, -0.99), al=(36, 0, 22), el=(50,))], \
               pose(s, hp=(0, -4.6, -3.6), hr=(0, 24, 0), to=(14, 30, 0), fl=(2.6, 0, -8.6), fr=(-2.4, 0, 6.2), kr=(8,), kl=(-10,),
                    ar=(-88, -18, -78), er=(8,), blade=(-0.95, 0.2, 0.2), al=(30, 0, 26), el=(44,))
    return sword(n, s)


def spear(n, s):
    if n == 1:
        return [pose(s, **COIL, ar=(44, 0, -18), er=(82,), blade=(0.1, 0.05, -0.99), grip=0.8)], \
               [pose(s, **LUNGE, ar=(-78, 10, 0), er=(6,), blade=(0.02, -0.02, -1), al=(24, 0, 24), el=(50,), grip=0)], \
               pose(s, **LUNGE, ar=(-74, 12, 0), er=(12,), blade=(0.04, 0.02, -1), al=(28, 0, 26), el=(46,), grip=0)
    if n == 2:
        return [pose(s, **BACK_L, ar=(-30, 56, 20), er=(46,), blade=(0.9, 0.1, 0.42), al=(10, 0, 30), el=(60,), grip=0)], \
               [pose(s, **INTO_L, ar=(-80, 2, -18), er=(8,), blade=(-0.1, -0.02, -0.99), al=(-30, 0, 30), el=(50,), grip=0)], \
               pose(s, **PAST_L, ar=(-76, -26, -76), er=(16,), blade=(-0.97, 0.06, 0.22), al=(-40, 8, 22), el=(56,), grip=0)
    return [pose(s, **HIGH, ar=(-168, 0, -10), er=(40,), blade=(0, 0.5, 0.86), grip=0, al=(-150, 0, 14), el=(30,))], \
           [pose(s, **DOWN, ar=(-72, 12, 2), er=(6,), blade=(0.02, -0.3, -0.95), grip=0.9)], \
           pose(s, **LOW, ar=(-50, 14, 4), er=(14,), blade=(0.03, -0.55, -0.83), grip=0.9)


def twinspear(n, s):
    if n == 1:
        return spear(1, s)[0], [pose(spear(1, s)[1][0], blade_l=(0.4, 0.2, -0.9))], pose(spear(1, s)[2], blade_l=(0.4, 0.2, -0.9))
    if n == 2:
        a = dict(hp=(0, -4.2, -3.2), hr=(0, 34, 0), to=(18, 18, 0), fl=(2.8, 0, 5.6), fr=(-2.6, 0, -7.6), kr=(4,), kl=(-30,))
        m = dict(hp=(0, -4.2, -3.4), hr=(0, 40, 0), to=(16, -30, 0), fl=(2.8, 0, -7.0), fr=(-2.6, 0, 5.4), kr=(20,), kl=(-6,))
        return [pose(s, **BACK_L, al=(46, 0, 18), el=(84,), blade_l=(0, 0.05, -1), ar=(-50, 4, -14), er=(40,), blade=(-0.2, 0.2, -0.95))], \
               [pose(s, **m, hand_l=(1.0, 17.5, -11.5), blade_l=(-0.04, 0, -1), ar=(30, 0, -26), er=(50,), blade=(-0.3, 0.1, -0.95))], \
               pose(s, **m, hand_l=(0.6, 17.5, -11.2), blade_l=(-0.06, 0.04, -1), ar=(34, 0, -28), er=(46,), blade=(-0.3, 0.1, -0.95))
    w, c, f = spear(3, s)
    return [pose(w[0], grip=0, al=(-168, 0, 10), el=(40,), blade_l=(0, 0.5, 0.86))], \
           [pose(c[0], grip=0, al=(-72, -12, -2), el=(6,), blade_l=(-0.2, -0.3, -0.93))], \
           pose(f, grip=0, al=(-46, -14, -4), el=(14,), blade_l=(-0.3, -0.55, -0.8))


def wand(n, s):
    """The staff is not for hitting people with. It is lifted, and pointed."""
    if n == 3:
        return [pose(s, hp=(0, -0.4, 0.8), hr=(0, -10, 0), to=(-12, -4, 0), ar=(-150, 4, -10), er=(30,), blade=(0, 1, 0.1), grip=1, look=(-16, 0, 0))], \
               [pose(s, hp=(0, -2.2, -1.2), hr=(0, 0, 0), to=(14, 4, 0), fl=(2.6, 0, -4.4), fr=(-2.6, 0, 3.6), ar=(-64, 16, 4), er=(30,), blade=(0.05, 0.5, -0.86), grip=1)], \
               pose(s, hp=(0, -2.0, -1.0), hr=(0, 0, 0), to=(8, 4, 0), fl=(2.6, 0, -4.4), fr=(-2.6, 0, 3.6), ar=(-72, 14, 4), er=(30,), blade=(0.05, 0.62, -0.78), grip=1)
    side = 1 if n == 1 else -1
    return [pose(s, hp=(0, -1.2, 0.8), hr=(0, -18 * side, 0), to=(-4, -16 * side, 0), ar=(-96, 10 - 14 * side, -14 * side), er=(86,), blade=(-0.4 * side, 0.9, 0.2), al=(-30, 0, 16), el=(50,))], \
           [pose(s, hp=(0, -2.0, -1.4), hr=(0, 12 * side, 0), to=(10, 14 * side, 0), fl=(2.4, 0, -4.2), fr=(-2.6, 0, 3.4), ar=(-84, 12, 0), er=(8,), blade=(0.1 * side, 0.3, -0.95), al=(20, 0, 26), el=(40,))], \
           pose(s, hp=(0, -1.9, -1.2), hr=(0, 12 * side, 0), to=(6, 12 * side, 0), fl=(2.4, 0, -4.2), fr=(-2.6, 0, 3.4), ar=(-90, 10, -2), er=(14,), blade=(0.1 * side, 0.5, -0.86), al=(24, 0, 28), el=(36,))


def pole(n, s):
    w, c, f = longsword(n, s)
    return w, c, f


def twin(n, s):
    if n == 1:
        return [pose(s, **BACK_R, ar=(-140, -10, -44), er=(84,), blade=(-0.5, 0.5, 0.7), al=(-50, 14, 4), el=(56,), blade_l=(-0.3, 0.6, -0.74))], \
               [pose(s, **INTO_R, ar=(-64, 24, 4), er=(8,), blade=(0.1, -0.1, -0.99), al=(24, 0, 34), el=(62,), blade_l=(0.4, 0.2, -0.9))], \
               pose(s, **PAST_R, ar=(-14, 48, 18), er=(26,), blade=(0.7, -0.6, 0.1), al=(34, 0, 40), el=(60,), blade_l=(0.6, 0.3, -0.7))
    if n == 2:
        return [mirrored(pose(mirrored(s), **BACK_R, ar=(-70, -10, -80), er=(60,), blade=(-0.7, 0.2, 0.68), al=(-20, 30, 10), el=(60,), blade_l=(-0.6, 0.3, -0.7)))], \
               [mirrored(pose(mirrored(s), **INTO_R, ar=(-80, 14, -4), er=(8,), blade=(0.0, 0.0, -1), al=(26, 0, 34), el=(56,), blade_l=(0.4, 0.1, -0.9)))], \
               mirrored(pose(mirrored(s), **PAST_R, ar=(-66, 60, 14), er=(28,), blade=(0.9, 0.0, -0.2), al=(34, 0, 40), el=(56,), blade_l=(0.5, 0.2, -0.8)))
    # both together, crossing
    return [pose(s, **HIGH, ar=(-152, -8, -34), er=(76,), blade=(-0.2, 0.3, 0.9), al=(-152, 8, 34), el=(76,), blade_l=(0.2, 0.3, 0.9))], \
           [pose(s, **DOWN, ar=(-70, 22, 8), er=(8,), blade=(0.25, -0.3, -0.92), al=(-70, -22, -8), el=(8,), blade_l=(-0.25, -0.3, -0.92))], \
           pose(s, **LOW, ar=(-24, 46, 20), er=(22,), blade=(0.75, -0.5, -0.2), al=(-24, -46, -20), el=(22,), blade_l=(-0.75, -0.5, -0.2))


LOWER = {'hp': (0, -1.6, -0.6)}


def claw(n, s):
    w, c, f = twin(n, s)
    low = lambda p: pose(p, hp=p['hp'] + LOWER['hp'], to=p['to'] + (14, 0, 0))
    return [low(x) for x in w], [low(x) for x in c], low(f)


def knife(n, s):
    if n == 1:
        return [pose(s, **BACK_R, ar=(-20, 50, 10), er=(100,), blade=(0.9, 0.2, 0.2), al=(-60, 10, 4), el=(40,))], \
               [pose(s, **INTO_R, ar=(-82, 14, -8), er=(10,), blade=(0.3, 0.0, -0.95), al=(16, 0, 18), el=(90,))], \
               pose(s, **PAST_R, ar=(-70, -10, -60), er=(24,), blade=(-0.7, 0.0, -0.7), al=(20, 0, 20), el=(94,))
    if n == 2:
        return [pose(s, **BACK_L, ar=(-70, -10, -70), er=(60,), blade=(-0.5, 0.3, -0.8), al=(-30, 10, 10), el=(80,))], \
               [pose(s, **INTO_R, ar=(-84, 24, 4), er=(8,), blade=(0.3, -0.1, -0.94), al=(24, 0, 20), el=(80,))], \
               pose(s, **PAST_R, ar=(-50, 60, 20), er=(40,), blade=(0.9, -0.2, 0.0), al=(28, 0, 24), el=(80,))
    return [pose(s, **COIL, ar=(30, 0, -16), er=(96,), blade=(0.1, 0.1, -0.99), al=(-70, 14, 0), el=(20,))], \
           [pose(s, **LUNGE, ar=(-92, 10, 2), er=(2,), blade=(0.02, 0.06, -1), al=(30, 0, 20), el=(80,))], \
           pose(s, **LUNGE, ar=(-96, 12, 2), er=(8,), blade=(0.02, 0.2, -0.98), al=(34, 0, 22), el=(76,))


def fists(n, s):
    guard_l = dict(hand_l=(2.2, 19.0, -4.8), pole_l=(0.7, -1, 0))
    if n == 1:
        j = dict(hp=(0, -2.8, -2.6), hr=(0, -44, 0), to=(12, -20, 0), fl=(2.2, 0, -6.4), fr=(-3.0, 0, 4.4), kr=(38,), kl=(0,))
        return [pose(s, hp=(0, -2.4, 0.8), to=(8, 2, 0), hand_l=(2.4, 18.6, -3.8), pole_l=(0.7, -1, 0))], \
               [pose(s, **j, al=(-92, 18, 4), el=(0,), ar=(-50, 24, 0), er=(112,))], \
               pose(s, **j, al=(-90, 16, 4), el=(10,), ar=(-50, 24, 0), er=(112,))
    if n == 2:
        return [pose(s, **BACK_R, ar=(24, 0, -12), er=(112,), **guard_l)], \
               [pose(s, **INTO_R, ar=(-94, 10, 2), er=(0,), **guard_l)], \
               pose(s, **PAST_R, ar=(-90, 18, 4), er=(14,), **guard_l)
    k = dict(hp=(1.6, -0.6, -1.4), hr=(0, 62, 8), to=(-14, 6, -16), fl=(2.2, 0, 0.6), fr=(-3.6, 13.5, -12.6), kl=(-70,), kr=(20,))
    return [pose(s, hp=(1.0, -2.4, 0.4), hr=(0, -20, 0), to=(16, -20, 0), fl=(2.4, 0, -2.0), fr=(-3.2, 2.6, 5.0), ar=(-40, 20, -10), er=(100,), **guard_l)], \
           [pose(s, **k, ar=(24, 0, -30), er=(40,), al=(-60, 10, 10), el=(90,))], \
           pose(s, **{**k, 'hr': (0, 84, 10), 'fr': (1.4, 12.6, -13.0)}, ar=(34, 0, -36), er=(40,), al=(-50, 10, 14), el=(90,))


def palms(n, s):
    if n == 1:
        return [pose(s, **BACK_R, ar=(30, 4, -10), er=(110,), hand_l=(1.0, 17.5, -8.4), pole_l=(0.5, -1, 0))], \
               [pose(s, **INTO_R, ar=(-84, 8, 2), er=(6,), wr=(-60, 0, 0), al=(20, 0, 12), el=(104,))], \
               pose(s, **PAST_R, ar=(-82, 10, 2), er=(12,), wr=(-60, 0, 0), al=(22, 0, 12), el=(104,))
    if n == 2:
        a, b, c = palms(1, mirrored(s))
        return [mirrored(a[0])], [mirrored(b[0])], mirrored(c)
    low = dict(hp=(0, -5.6, -1.0), hr=(0, -10, 0), to=(30, 10, 0), fl=(4.0, 0, -5.0), fr=(-4.0, 0, 4.0), kr=(40,), kl=(-30,))
    return [pose(s, **HIGH, ar=(-164, 0, -20), er=(40,), al=(-60, 0, 10), el=(60,))], \
           [pose(s, **low, ar=(-56, 14, 4), er=(10,), wr=(-60, 0, 0), al=(26, 0, 20), el=(100,))], \
           pose(s, **low, ar=(-50, 14, 4), er=(14,), wr=(-60, 0, 0), al=(28, 0, 20), el=(100,))


def rake(n, s):
    if n == 3:
        w, c, f = twin(3, s)
        return w, c, f
    w, c, f = sword(1, s) if n == 1 else sword(1, mirrored(s))
    strip = lambda p: pose(p, wr=(-20, 0, 0), wl=(-20, 0, 0))
    w, c, f = [strip(x) for x in w], [strip(x) for x in c], strip(f)
    return (w, c, f) if n == 1 else ([mirrored(x) for x in w], [mirrored(x) for x in c], mirrored(f))


def smash(n, s):
    if n == 3:
        return [pose(s, **HIGH, ar=(-166, 10, -14), er=(34,), al=(-166, -10, 14), el=(34,))], \
               [pose(s, **DOWN, ar=(-56, 18, 4), er=(10,), al=(-56, -18, -4), el=(10,))], \
               pose(s, **LOW, ar=(-40, 18, 4), er=(14,), al=(-40, -18, -4), el=(14,))
    w, c, f = rake(n, s)
    return [pose(x, hp=x['hp'] + (0, -0.6, 0.6)) for x in w], [pose(x, hp=x['hp'] + (0, -0.8, -0.6)) for x in c], f


def cast(n, s):
    if n == 1:   # the right palm thrown out
        return [pose(s, hp=(0.3, -1.2, 1.0), hr=(0, -26, 0), to=(-4, -16, 0), fl=(2.2, 0, -3.0), fr=(-2.6, 0, 3.0), kr=(26,), kl=(0,),
                     hand_r=(-4.0, 19.0, -2.4), al=(-10, 0, 14), el=(50,))], \
               [pose(s, hp=(0, -2.2, -1.8), hr=(0, 14, 0), to=(10, 14, 0), fl=(2.4, 0, -5.0), fr=(-2.6, 0, 4.0), kr=(10,), kl=(-6,),
                     ar=(-90, 8, 0), er=(6,), wr=(-50, 0, 0), al=(22, 0, 24), el=(52,))], \
               pose(s, hp=(0, -2.1, -1.5), hr=(0, 12, 0), to=(6, 12, 0), fl=(2.4, 0, -5.0), fr=(-2.6, 0, 4.0), kr=(10,), kl=(-6,),
                    ar=(-98, 6, -4), er=(14,), wr=(-60, 0, 0), al=(24, 0, 26), el=(48,))
    if n == 2:   # the left arm swept across
        return [pose(s, hp=(0, -1.6, 0.6), hr=(0, -18, 0), to=(8, -22, 0), fl=(2.2, 0, -2.6), fr=(-2.6, 0, 3.0), kr=(20,), kl=(0,),
                     al=(-50, 56, 10), el=(86,), ar=(-6, 0, -14), er=(40,))], \
               [pose(s, hp=(0, -1.9, -1.2), hr=(0, -2, 0), to=(4, 2, 0), fl=(2.6, 0, -4.4), fr=(-2.6, 0, 3.4), kr=(16,), kl=(-8,),
                     al=(-88, -6, 20), el=(8,), wl=(-40, 0, 0), ar=(14, 0, -22), er=(50,))], \
               pose(s, hp=(0, -1.7, -1.0), hr=(0, 8, 0), to=(-2, 16, 0), fl=(2.6, 0, -4.4), fr=(-2.6, 0, 3.4), kr=(10,), kl=(-14,),
                    al=(-84, -20, 70), el=(16,), wl=(-50, 0, 0), ar=(16, 0, -26), er=(46,))
    return [pose(s, hp=(0, -2.4, 1.2), hr=(0, -10, 0), to=(16, -4, 0), fl=(2.4, 0, -3.0), fr=(-2.8, 0, 3.4), kr=(24,), kl=(-8,),
                 hand_r=(-2.6, 17.0, -4.6), hand_l=(2.6, 17.0, -4.6))], \
           [pose(s, hp=(0, -2.4, -2.2), hr=(0, 0, 0), to=(12, 0, 0), fl=(2.8, 0, -5.6), fr=(-2.8, 0, 4.2), kr=(18,), kl=(-10,),
                 ar=(-92, 8, -4), er=(6,), wr=(-60, 0, 0), al=(-92, -8, 4), el=(6,), wl=(-60, 0, 0))], \
           pose(s, hp=(0, -2.0, -1.6), hr=(0, 0, 0), to=(2, 0, 0), fl=(2.8, 0, -5.6), fr=(-2.8, 0, 4.2), kr=(18,), kl=(-10,),
                ar=(-104, 0, -18), er=(18,), wr=(-70, 0, 0), al=(-104, 0, 18), el=(18,), wl=(-70, 0, 0))


def shade(n, s):
    """The shadows do the striking; she only turns a hand."""
    lift = dict(hp=(0, -0.7, 0), to=(4, 0, 0))
    if n == 1:
        return [pose(s, **lift, ar=(-30, 10, -10), er=(70,))], [pose(s, **lift, ar=(-74, 6, -6), er=(20,), wr=(-50, 0, 0))], \
               pose(s, **lift, ar=(-84, 4, -16), er=(26,), wr=(-60, 0, 0))
    if n == 2:
        return [pose(s, **lift, al=(-30, -10, 10), el=(70,))], [pose(s, **lift, al=(-74, -6, 6), el=(20,), wl=(-50, 0, 0))], \
               pose(s, **lift, al=(-84, -4, 16), el=(26,), wl=(-60, 0, 0))
    return [pose(s, hp=(0, -0.9, 0), to=(10, 0, 0), ar=(-36, 16, 0), er=(90,), al=(-36, -16, 0), el=(90,), look=(16, 0, 0))], \
           [pose(s, hp=(0, -0.4, 0), to=(-8, 0, 0), ar=(-70, -6, -50), er=(20,), al=(-70, 6, 50), el=(20,), look=(-6, 0, 6))], \
           pose(s, hp=(0, -0.4, 0), to=(-10, 0, 0), ar=(-78, -10, -62), er=(24,), al=(-78, 10, 62), el=(24,), look=(-8, 0, 8))


def king(n, s):
    """Gates open at a gesture. It need not be a large one."""
    stand = dict(hp=(0.3, -0.5, 0), hr=(0, -4, 1), to=(-6, 4, 0))
    if n == 1:
        return [pose(s, **stand, ar=(-60, 20, -10), er=(100,), al=(10, 0, 10), el=(30,), look=(4, 0, 3))], \
               [pose(s, **stand, ar=(-86, 8, -6), er=(10,), wr=(0, 0, 0), al=(10, 0, 10), el=(30,), look=(3, 0, 2))], \
               pose(s, **stand, ar=(-92, 4, -10), er=(16,), al=(10, 0, 10), el=(30,), look=(3, 0, 2))
    if n == 2:
        return [pose(s, **stand, ar=(-70, 60, 10), er=(90,), al=(6, 0, 8), el=(24,))], \
               [pose(s, hp=(0.3, -0.5, 0), hr=(0, -4, 1), to=(-6, -8, 0), ar=(-88, 0, -34), er=(8,), al=(6, 0, 8), el=(24,))], \
               pose(s, hp=(0.3, -0.5, 0), hr=(0, -6, 1), to=(-6, -14, 0), ar=(-84, -20, -80), er=(14,), al=(6, 0, 8), el=(24,))
    return [pose(s, hp=(0.3, -0.2, 0), hr=(0, -4, 1), to=(-12, 0, 0), ar=(-164, 0, -16), er=(20,), al=(8, 0, 10), el=(30,), look=(8, 0, 2))], \
           [pose(s, hp=(0.2, -0.9, -0.4), hr=(0, -2, 1), to=(2, 8, 0), ar=(-78, 12, -2), er=(8,), al=(14, 0, 16), el=(40,), look=(4, 0, 2))], \
           pose(s, hp=(0.2, -0.9, -0.4), hr=(0, -2, 1), to=(0, 8, 0), ar=(-70, 14, -2), er=(14,), al=(14, 0, 16), el=(40,), look=(4, 0, 2))


def cane(n, s):
    if n == 3:
        w, c, f = cast(3, s)
        return w, c, f
    return [pose(s, hp=(0, -1.8, 0.8), to=(18, -10, 0), ar=(-110, 0, -20), er=(40,), blade=(0, 0.8, 0.6))], \
           [pose(s, hp=(0, -2.2, -0.6), to=(26, 8, 0), ar=(-76, 10, 0), er=(8,), blade=(0, 0.05, -1))], \
           pose(s, hp=(0, -2.2, -0.6), to=(28, 10, 0), ar=(-70, 14, 2), er=(14,), blade=(0.05, -0.1, -1))


AIM = dict(hp=(0, -1.6, 0.2), hr=(0, -60, 0), to=(0, -22, 0), fl=(1.6, 0, -4.4), fr=(-2.2, 0, 4.2), kr=(60,), kl=(16,))


def bow(n, s):
    draw = pose(s, **AIM, hand_l=(0.6, 21.4, -8.8), blade_l=(0, 0, -1), hand_r=(-1.6, 21.6, 1.2), pole_r=(-1, 0.3, 0.6), look=(0, 0, 4))
    loose = pose(draw, ar=(-60, -50, -70), er=(60,), to=(-2, -26, 0))
    if n == 3:
        draw = pose(draw, hp=(0, -3.4, 0.6))
        loose = pose(loose, hp=(0, -3.2, 0.8))
    return [draw], [pose(draw, hand_l=(0.6, 21.8, -9.0), blade_l=(0, 0.04, -1), ar=(-72, -30, -54), er=(80,))], loose


def shield(n, s):
    if n == 1:
        return [pose(s, hp=(0, -2.8, 1.6), hr=(0, 10, 0), to=(14, 10, 0), fl=(2.8, 0, -3.6), fr=(-3.2, 0, 4.4), al=(-40, 10, 4), el=(80,), blade_l=(0.1, 0, -1))], \
               [pose(s, hp=(0, -3.8, -3.4), hr=(0, -30, 0), to=(22, -18, 0), fl=(2.8, 0, -8.0), fr=(-3.2, 0, 5.4), kr=(34,), al=(-84, 20, 4), el=(12,), blade_l=(0, 0, -1), ar=(16, 0, -18), er=(60,))], \
               pose(s, hp=(0, -3.8, -3.4), hr=(0, -32, 0), to=(24, -20, 0), fl=(2.8, 0, -8.0), fr=(-3.2, 0, 5.4), kr=(34,), al=(-80, 20, 4), el=(18,), blade_l=(0, 0, -1), ar=(20, 0, -20), er=(56,))
    if n == 2:
        return [pose(s, **BACK_L, al=(-50, 50, 0), el=(70,), blade_l=(-0.9, 0, -0.4), ar=(-20, 10, -10), er=(80,))], \
               [pose(s, **PAST_R, al=(-76, -10, 30), el=(14,), blade_l=(0.4, 0.1, -0.9), ar=(16, 0, -18), er=(60,))], \
               pose(s, **PAST_R, al=(-66, -24, 62), el=(22,), blade_l=(0.9, 0.1, -0.4), ar=(20, 0, -20), er=(60,))
    return [pose(s, **HIGH, al=(-158, 0, 4), el=(30,), blade_l=(0, 0.6, -0.8), ar=(-150, 10, -6), er=(40,))], \
           [pose(s, **DOWN, al=(-64, 6, 0), el=(10,), blade_l=(0, 0.0, -1), ar=(-54, 20, 0), er=(40,))], \
           pose(s, **LOW, al=(-56, 6, 0), el=(14,), blade_l=(0, 0.05, -1), ar=(-46, 20, 0), er=(46,))


# Servants who do not fight the way they stand
OWN = {'castoria': 'wand'}


def family(sid, style):
    return OWN.get(sid, FAMILY[style])


def blows(sid, style, n, s):
    return globals()[family(sid, style)](n, s)
