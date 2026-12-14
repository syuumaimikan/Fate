"""Gives each fighting style its own stance at rest and its own way of walking and running.

Sixty Servants stood with their arms hanging and walked and ran with the same stiff pendulum swing. Each style now
stands ready in its own way (a swordsman's guard, a lancer's levelled spear, a knife fighter's crouch, a magus at
ease, an archer with the bow lowered), breathes and glances about, walks with a bob of the hips and a turn of the
shoulders, and runs leaning into the stride: blade trailing, spear levelled, knife fighters low with their arms
swept back. A summoned Servant rises into its style's greeting, and a blow snaps the body back before the guard
recovers. Only the body's own bones are replaced; capes, hair and skirts keep their sway. Hand-made stances are
left alone. Run from the repository root:

    python tools/gen_stance_anims.py

Conventions are those of gen_combo_anims.py.
"""
import glob
import json
import math
import os
from collections import OrderedDict

from gen_combo_anims import ANIMS, FIGHTERS
from gen_maneuver_anims import dump_like

B = "easeinoutsine"
BODY = ("hips", "torso", "head", "arm_r", "arm_l", "leg_r", "leg_l")
STYLE = {sid: style for style, ids in FIGHTERS.items() for sid in ids}
STYLE["humbaba"] = "fists"
TEMPLATE_FROM = "achilles"   # a Servant still on the shared stance, to recognise it by

# ======================================================================================== stances at rest
# (base pose, breathing offset at the top of the breath). Each pose is {bone: (x, y, z)}.
IDLE = {
    "sword": {
        # blade held out in front and a little low, the off hand ready, weight on the back foot
        "torso": (2, -12, 0), "head": (-2, 10, 0),
        "arm_r": (-26, 14, -6), "arm_l": (-14, 0, 12),
        "leg_r": (8, 0, -5), "leg_l": (-10, 0, 4),
    },
    "spear": {
        # the shaft levelled across the body, the leading hand forward on it
        "torso": (4, -18, 0), "head": (-4, 16, 0),
        "arm_r": (-14, 8, -8), "arm_l": (-38, 24, 8),
        "leg_r": (10, 0, -6), "leg_l": (-12, 0, 5),
    },
    "fists": {
        # loose fists held low in front, side-on
        "torso": (4, -16, 0), "head": (-4, 14, 0),
        "arm_r": (-34, 18, 6), "arm_l": (-44, -12, -4),
        "leg_r": (9, 0, -6), "leg_l": (-11, 0, 6),
    },
    "knives": {
        # bent low, blades held out to the sides
        "torso": (14, 0, 0), "head": (-12, 0, 0),
        "arm_r": (-26, 0, -22), "arm_l": (-22, 0, 22),
        "leg_r": (-6, 0, -8), "leg_l": (-6, 0, 8),
    },
    "magecraft": {
        # at ease: one hand lifted a little at the waist, weight on one leg
        "torso": (-2, 4, 2), "head": (0, -6, -2),
        "arm_r": (-6, 0, -6), "arm_l": (-30, -18, 12),
        "leg_r": (2, 0, -4), "leg_l": (-4, 0, 3),
    },
    "bow": {
        # the bow hanging in the left hand, turned half away
        "torso": (0, -8, 0), "head": (0, 8, 0),
        "arm_r": (-4, 0, -6), "arm_l": (-14, 0, 8),
        "leg_r": (4, 0, -5), "leg_l": (-6, 0, 4),
    },
}
BREATH = {"torso": (-2, 0, 0), "head": (1.5, 0, 0), "arm_r": (-3, 0, -1.5), "arm_l": (-3, 0, 1.5)}
IDLE_LENGTH = 3.2

# ======================================================================================== gaits
# Each gait: leg swing, arm swing per arm (a fixed angle plus a swing), torso lean and shoulder turn, hip bob.
GAITS = {
    "walk": {
        "length": 1.0, "legs": 34, "lean": 3, "turn": 5, "bob": 1.2, "lift": 0.0, "head": -2,
        "arms": {
            "sword": ((-18, 8, -6, 8), (0, 0, 6, 26)),
            "spear": ((-12, 6, -8, 6), (-30, 20, 8, 8)),
            "fists": ((0, 0, -4, 28), (0, 0, 4, 28)),
            "knives": ((-12, 0, -14, 16), (-12, 0, 14, 16)),
            "magecraft": ((0, 0, -4, 24), (-12, -10, 8, 12)),
            "bow": ((0, 0, -4, 26), (-14, 0, 8, 6)),
        },
    },
    "run": {
        "length": 0.8, "legs": 50, "lean": 14, "turn": 9, "bob": 2.8, "lift": 0.4, "head": -12,
        "arms": {
            # blade trailing low behind, the free arm pumping
            "sword": ((34, 6, -14, 8), (0, 0, 8, 50)),
            # the spear levelled at the hip, both hands on it
            "spear": ((-14, 10, -8, 6), (-38, 24, 8, 6)),
            "fists": ((-20, 0, -4, 56), (-20, 0, 4, 56)),
            # arms swept straight back
            "knives": ((66, 0, -12, 6), (66, 0, 12, 6)),
            "magecraft": ((-6, 0, -6, 40), (-6, 0, 6, 40)),
            "bow": ((-6, 0, -6, 48), (-22, 0, 10, 6)),
        },
    },
}
RUN_LEAN = {"knives": 30, "spear": 18, "sword": 16}


# ======================================================================================== arrival on summoning
# Out of the light crouched with the head bowed, rising, and settling into the style's pose to meet the Master.
ARRIVAL = {
    # a knight's salute: the blade raised upright before the face
    "sword": {"torso": (-4, -8, 0), "head": (-6, 6, 0), "arm_r": (-98, 22, 4), "arm_l": (4, 0, 10),
              "leg_r": (6, 0, -6), "leg_l": (-6, 0, 6)},
    # the spear stood upright at the side, the free hand on the hip
    "spear": {"torso": (-4, 0, 0), "head": (-8, 0, 0), "arm_r": (-88, 0, -12), "arm_l": (16, -20, 30),
              "leg_r": (2, 0, -8), "leg_l": (-2, 0, 8)},
    # fist pressed to palm before the chest
    "fists": {"torso": (8, 0, 0), "head": (-2, 0, 0), "arm_r": (-74, 30, 10), "arm_l": (-74, -30, -10),
              "leg_r": (0, 0, -10), "leg_l": (0, 0, 10)},
    # still low, blades crossed in front
    "knives": {"torso": (20, 0, 0), "head": (-18, 0, 0), "arm_r": (-62, 40, 18), "arm_l": (-62, -40, -18),
               "leg_r": (-14, 0, -10), "leg_l": (-14, 0, 10)},
    # a courteous bow, hand to the heart
    "magecraft": {"torso": (16, 0, 0), "head": (6, 0, 0), "arm_r": (-58, 30, 30), "arm_l": (-14, 0, 28),
                  "leg_r": (4, 0, -3), "leg_l": (-6, 0, 3)},
    # the bow lifted high overhead (it lies along the arm, so the arm points it at the sky)
    "bow": {"torso": (-6, -10, 0), "head": (-14, 8, 0), "arm_l": (-148, -10, 40), "arm_r": (-4, 0, -10),
            "leg_r": (4, 0, -6), "leg_l": (-4, 0, 6)},
}
CROUCH = {"torso": (26, 0, 0), "head": (24, 0, 0), "arm_r": (-14, 0, -12), "arm_l": (-14, 0, 12),
          "leg_r": (-34, 0, -6), "leg_l": (-24, 0, 6)}
SUMMON_TICKS = 50


def arrival(style):
    n = SUMMON_TICKS / 20
    pose = ARRIVAL[style]
    tracks = OrderedDict()
    tracks["hips"] = OrderedDict(position=keyed(
        [(0, (0, -5, 0)), (0.28, (0, -4.6, 0)), (0.5, (0, 0.4, 0)), (0.6, (0, 0, 0)), (1, (0, 0, 0))], n))
    for bone in ("torso", "head", "arm_r", "arm_l", "leg_r", "leg_l"):
        c = CROUCH[bone]
        p = pose[bone]
        # straightening up with the head lifted, then the pose snaps in and is held
        rise = (c[0] * 0.2, c[1] * 0.2, c[2] * 0.2) if bone != "head" else (-10, 0, 0)
        out = OrderedDict()
        for t, v, e in ((0, c, B), (0.28, c, B), (0.48, rise, "easeoutsine"), (0.6, p, "easeoutexpo"),
                        (0.9, p, "easeoutquad"), (1, (0, 0, 0), B)):
            k, f = frame(t, n, v, e)
            out[k] = f
        tracks[bone] = OrderedDict(rotation=out)
    return n, tracks


# ======================================================================================== flinching from a blow
FLINCH_LENGTH = 0.5


def flinch(style):
    """Snapped back by the blow with the arms flung out, a half step back, and the guard recovered."""
    n = FLINCH_LENGTH
    hit = {"torso": (-16, 8, 0), "head": (-18, -6, 0), "arm_r": (24, 0, -28), "arm_l": (24, 0, 28),
           "leg_r": (14, 0, -4), "leg_l": (-6, 0, 4)}
    tracks = OrderedDict()
    tracks["hips"] = OrderedDict(position=keyed([(0, (0, 0, 0)), (0.1, (0, -0.8, 0)), (0.4, (0, -0.4, 0)),
                                                  (1, (0, 0, 0))], n))
    for bone, v in hit.items():
        out = OrderedDict()
        for t, vec, e in ((0, (0, 0, 0), B), (0.1, v, "easeoutexpo"), (0.4, tuple(c * 0.55 for c in v), "easeoutquad"),
                          (1, (0, 0, 0), B)):
            k, f = frame(t, n, vec, e)
            out[k] = f
        tracks[bone] = OrderedDict(rotation=out)
    return n, tracks


# ======================================================================================== after the foe falls
# A flourish to finish the fight, then the closing pose held a moment before the guard returns.
VICTORY = {
    # the blade flicked clean in a wide stroke and lowered at the side, a glance back over the shoulder
    "sword": ({"arm_r": (-60, -20, -64), "torso": (-2, -14, 0)},
              {"torso": (-2, 10, 0), "head": (-6, -12, 0), "arm_r": (8, 0, -22), "arm_l": (6, 0, 8),
               "leg_r": (4, 0, -6), "leg_l": (-4, 0, 6)}),
    # the spear spun overhead and stood upright beside, the free hand on the hip
    "spear": ({"arm_r": (-160, 20, -20), "torso": (-6, 0, 0)},
              {"torso": (-4, 0, 0), "head": (-12, 0, 0), "arm_r": (-84, 0, -14), "arm_l": (16, -20, 30),
               "leg_r": (2, 0, -9), "leg_l": (-2, 0, 9)}),
    # a last straight punch, then the fist raised high
    "fists": ({"arm_r": (-90, 0, 0), "torso": (6, -20, 0)},
              {"torso": (-6, 0, 0), "head": (-14, 0, 0), "arm_r": (-165, 0, -12), "arm_l": (10, 0, 14),
               "leg_r": (2, 0, -8), "leg_l": (-2, 0, 8)}),
    # blades swept out wide, then down low again with them held back along the forearms
    "knives": ({"arm_r": (-20, 0, -72), "arm_l": (-20, 0, 72), "torso": (6, 0, 0)},
               {"torso": (22, 0, 0), "head": (-20, 0, 0), "arm_r": (14, 0, -26), "arm_l": (14, 0, 26),
                "leg_r": (-14, 0, -10), "leg_l": (-14, 0, 10)}),
    # a sweep of the hand to close the circuit, then one palm lifted at the shoulder
    "magecraft": ({"arm_r": (-74, 40, 10), "torso": (0, 12, 0)},
                  {"torso": (-4, 10, 0), "head": (-8, -10, 0), "arm_r": (-62, -30, -22), "arm_l": (-30, -18, 12),
                   "leg_r": (2, 0, -4), "leg_l": (-4, 0, 3)}),
    # the bow raised once and lowered, the draw hand on the hip
    "bow": ({"arm_l": (-90, 0, 10), "torso": (0, -14, 0)},
            {"torso": (0, -10, 0), "head": (-6, 10, 0), "arm_l": (-20, 0, 14), "arm_r": (16, 20, -30),
             "leg_r": (4, 0, -5), "leg_l": (-4, 0, 5)}),
}
VICTORY_LENGTH = 2.0


def triumph(style):
    n = VICTORY_LENGTH
    flourish, pose = VICTORY[style]
    tracks = OrderedDict()
    low = -2 if style == "knives" else -0.4
    tracks["hips"] = OrderedDict(position=keyed([(0, (0, 0, 0)), (0.12, (0, -0.6, 0)), (0.3, (0, low, 0)),
                                                  (0.85, (0, low, 0)), (1, (0, 0, 0))], n))
    for bone in ("torso", "head", "arm_r", "arm_l", "leg_r", "leg_l"):
        p = pose[bone]
        f = flourish.get(bone, tuple(c * 0.5 for c in p))
        out = OrderedDict()
        for t, vec, e in ((0, (0, 0, 0), B), (0.12, f, "easeoutquad"), (0.3, p, "easeoutexpo"), (0.85, p, "easeinoutsine"),
                          (1, (0, 0, 0), B)):
            k, fr = frame(t, n, vec, e)
            out[k] = fr
        tracks[bone] = OrderedDict(rotation=out)
    return n, tracks


# ======================================================================================== something to do at rest
# A gesture each style makes now and then while nothing is happening, so a Servant never stands like a statue.
# Each is a list of (time, {bone: rotation}) keys between the rest pose at 0 and 1; bones left out stay at rest.
# (On the left arm a positive turn about Y brings the hand inward; the right arm mirrors it with a negative turn.)
FIDGET = {
    # the blade brought up before the eyes and turned once in the light
    "sword": [(0.2, {"arm_r": (-84, -24, 0), "head": (-4, -8, 0), "torso": (0, -6, 0)}),
              (0.42, {"arm_r": (-88, -34, -12), "head": (-6, -10, 0), "torso": (0, -6, 0)}),
              (0.62, {"arm_r": (-84, -18, 8), "head": (-4, -6, 0), "torso": (0, -4, 0)}),
              (0.8, {"arm_r": (-30, 0, -6)})],
    # the spear spun round in front of the body and stood upright again
    "spear": [(0.14, {"arm_r": (-110, -30, -16), "torso": (0, -6, 0)}),
              (0.28, {"arm_r": (-120, 30, -24), "torso": (0, 6, 0)}),
              (0.42, {"arm_r": (-110, -30, -16), "torso": (0, -6, 0)}),
              (0.56, {"arm_r": (-120, 30, -24), "torso": (0, 6, 0)}),
              (0.72, {"arm_r": (-86, 0, -12), "head": (-6, 0, 0)})],
    # a long stretch with both arms overhead, then the neck rolled side to side
    "fists": [(0.28, {"arm_r": (-170, 0, -14), "arm_l": (-170, 0, 14), "torso": (-8, 0, 0), "head": (-12, 0, 0)}),
              (0.44, {"arm_r": (-176, 0, -10), "arm_l": (-176, 0, 10), "torso": (-10, 0, 0), "head": (-14, 0, 0)}),
              (0.6, {"head": (6, 0, 16)}),
              (0.74, {"head": (6, 0, -16)}),
              (0.86, {"head": (2, 0, 0)})],
    # a blade spun idly in the fingers, the eyes on it
    "knives": [(0.12, {"arm_r": (-40, -10, -30), "head": (10, -12, 0)}),
               (0.22, {"arm_r": (-44, -10, -12), "head": (10, -12, 0)}),
               (0.32, {"arm_r": (-40, -10, -30), "head": (10, -12, 0)}),
               (0.42, {"arm_r": (-44, -10, -12), "head": (10, -12, 0)}),
               (0.52, {"arm_r": (-40, -10, -30), "head": (10, -12, 0)}),
               (0.66, {"arm_r": (-30, 0, -20), "head": (0, 0, 0)})],
    # a hand run back through the hair, then a glance at the open palm
    "magecraft": [(0.22, {"arm_r": (-150, -10, -34), "head": (-8, 6, 0), "torso": (-2, 0, 0)}),
                  (0.4, {"arm_r": (-140, 0, -30), "head": (-10, 10, 4)}),
                  (0.62, {"arm_r": (-62, -26, 0), "head": (14, -10, 0)}),
                  (0.82, {"arm_r": (-50, -20, 0), "head": (10, -8, 0)})],
    # the bow raised and the string drawn half-way to test it, then let down slowly
    "bow": [(0.2, {"arm_l": (-88, 0, 8), "arm_r": (-88, -30, 0), "head": (0, 20, 0), "torso": (0, 20, 0)}),
            (0.45, {"arm_l": (-90, 0, 8), "arm_r": (-90, -46, 0), "head": (0, 22, 0), "torso": (0, 22, 0)}),
            (0.62, {"arm_l": (-80, 0, 8), "arm_r": (-60, -20, 0), "head": (0, 14, 0), "torso": (0, 14, 0)}),
            (0.82, {"arm_l": (-30, 0, 10)})],
}
FIDGET_LENGTH = 2.4


def fidget(style):
    n = FIDGET_LENGTH
    keys = FIDGET[style]
    bones = sorted({b for _, pose in keys for b in pose})
    tracks = OrderedDict()
    for bone in ("torso", "head", "arm_r", "arm_l", "leg_r", "leg_l"):
        if bone not in bones:
            continue
        out = OrderedDict()
        last = (0, 0, 0)
        k, f = frame(0, n, last, B)
        out[k] = f
        for t, pose in keys:
            v = pose.get(bone, last)
            k, f = frame(t, n, v, "easeinoutsine")
            out[k] = f
            last = v
        k, f = frame(1, n, (0, 0, 0), "easeinoutsine")
        out[k] = f
        tracks[bone] = OrderedDict(rotation=out)
    return n, tracks


# ======================================================================================== eating what the Master offers
EAT_LENGTH = 1.6


def eat(style):
    """The free hand brought up to the mouth, three bites with a nod each, and the hand lowered, content."""
    n = EAT_LENGTH
    # the bow sits in the left hand, so archers eat with the right; everyone else keeps the weapon hand free
    # (on the left arm a positive turn about Y brings the hand in toward the face; the right arm mirrors it)
    side, sign = ("arm_r", -1) if style == "bow" else ("arm_l", 1)
    up = (-118, 40 * sign, 0)
    bite = (-108, 34 * sign, 0)
    tracks = OrderedDict()
    hand = OrderedDict()
    head = OrderedDict()
    torso = OrderedDict()
    seq = [(0, (0, 0, 0), (0, 0, 0)), (0.16, up, (4, 0, 0))]
    for i in range(3):
        a = 0.26 + i * 0.17
        seq += [(a, bite, (12, 0, 0)), (a + 0.085, up, (2, 0, 0))]
    seq += [(0.86, (-30, 10 * sign, 0), (-6, 0, 0)), (1, (0, 0, 0), (0, 0, 0))]
    for t, v, h in seq:
        k, f = frame(t, n, v, "easeinoutsine")
        hand[k] = f
        k, f = frame(t, n, h, "easeinoutsine")
        head[k] = f
    for t, v in ((0, (0, 0, 0)), (0.2, (4, 0, 0)), (0.86, (2, 0, 0)), (1, (0, 0, 0))):
        k, f = frame(t, n, v, "easeinoutsine")
        torso[k] = f
    tracks["torso"] = OrderedDict(rotation=torso)
    tracks["head"] = OrderedDict(rotation=head)
    tracks[side] = OrderedDict(rotation=hand)
    return n, tracks


# ======================================================================================== falling: the last blow
FALL_LENGTH = 1.5


def fall(style):
    """Struck, the knees give, and the Servant sinks to one knee with the head bowed while the body turns to light."""
    n = FALL_LENGTH
    struck = {"torso": (-14, 6, 0), "head": (-20, 0, 0), "arm_r": (20, 0, -24), "arm_l": (20, 0, 24),
              "leg_r": (10, 0, -4), "leg_l": (-6, 0, 4)}
    knelt = {"torso": (18, 0, 0), "head": (26, 0, 0), "arm_r": (-38, 0, -6), "arm_l": (10, 0, 14),
             "leg_r": (-64, 0, -6), "leg_l": (50, 0, 6)}
    slumped = {"torso": (26, 0, 4), "head": (40, 0, -6), "arm_r": (-30, 0, -4), "arm_l": (16, 0, 12),
               "leg_r": (-64, 0, -6), "leg_l": (50, 0, 6)}
    tracks = OrderedDict()
    tracks["hips"] = OrderedDict(position=keyed([(0, (0, 0, 0)), (0.12, (0, -0.6, 0)), (0.45, (0, -6, 0)),
                                                  (1, (0, -6.2, 0))], n))
    for bone in struck:
        out = OrderedDict()
        for t, vec, e in ((0, (0, 0, 0), B), (0.12, struck[bone], "easeoutexpo"), (0.45, knelt[bone], "easeinquad"),
                          (1, slumped[bone], "easeoutsine")):
            k, f = frame(t, n, vec, e)
            out[k] = f
        tracks[bone] = OrderedDict(rotation=out)
    return n, tracks


def frame(t, length, vec, ease=B):
    stamp = f"{round(t * length, 3):g}"
    key = stamp if "." in stamp else stamp + ".0"
    f = OrderedDict(vector=[round(v, 2) + 0.0 for v in vec])
    if ease:
        f["easing"] = ease
    return key, f


def keyed(points, length, ease=B):
    """Keyframes at the given points. A gait is sampled finely and played straight through (no easing), so the
    swing never pauses at a sample; a stance eases between its few poses."""
    out = OrderedDict()
    for t, vec in points:
        k, f = frame(t, length, vec, ease)
        out[k] = f
    return out


def idle(style):
    base = IDLE[style]
    n = IDLE_LENGTH
    tracks = OrderedDict()
    # weight settles as the breath fills
    tracks["hips"] = OrderedDict(position=keyed([(0, (0, 0, 0)), (0.5, (0, -0.4, 0)), (1, (0, 0, 0))], n))
    for bone in ("torso", "head", "arm_r", "arm_l", "leg_r", "leg_l"):
        b = base[bone]
        d = BREATH.get(bone, (0, 0, 0))
        top = tuple(p + q for p, q in zip(b, d))
        if bone == "head":
            # a glance one way and then the other
            pts = [(0, b), (0.3, (top[0], b[1] + 7, b[2])), (0.5, top), (0.75, (b[0], b[1] - 5, b[2])), (1, b)]
        else:
            pts = [(0, b), (0.5, top), (1, b)]
        tracks[bone] = OrderedDict(rotation=keyed(pts, n))
    return n, tracks


def gait(kind, style):
    g = GAITS[kind]
    n = g["length"]
    lean = RUN_LEAN.get(style, g["lean"]) if kind == "run" else g["lean"]
    arm_r, arm_l = g["arms"][style]
    steps = [i / 12 for i in range(13)]
    tracks = OrderedDict()
    # lowest when the legs are spread at each footfall, highest as one passes the other
    tracks["hips"] = OrderedDict(position=keyed(
        [(t, (0, -g["bob"] * abs(math.cos(2 * math.pi * t)) + g["lift"], 0)) for t in steps], n, None))
    torso, head, ar, al, lr, ll = [], [], [], [], [], []
    for t in steps:
        s = math.cos(2 * math.pi * t)          # +1 with the right leg forward
        torso.append((t, (lean, g["turn"] * s, 0)))
        head.append((t, (g["head"] - lean * 0.4, -g["turn"] * 0.8 * s, 0)))
        # each arm swings against its own leg
        ar.append((t, (arm_r[0] + arm_r[3] * s, arm_r[1], arm_r[2])))
        al.append((t, (arm_l[0] - arm_l[3] * s, arm_l[1], arm_l[2])))
        lr.append((t, (-g["legs"] * s, 0, 0)))
        ll.append((t, (g["legs"] * s, 0, 0)))
    for bone, pts in (("torso", torso), ("head", head), ("arm_r", ar), ("arm_l", al), ("leg_r", lr), ("leg_l", ll)):
        tracks[bone] = OrderedDict(rotation=keyed(pts, n, None))
    return n, tracks


def retime(track, length):
    """A cape's or hair's own sway, repeated or stretched to fill the new loop."""
    out = OrderedDict()
    for channel, frames in track.items():
        if not isinstance(frames, dict) or not frames:
            out[channel] = frames
            continue
        times = [float(k) for k in frames]
        src = max(times)
        if src <= 0:
            out[channel] = frames
            continue
        reps = max(1, round(length / src))
        per = length / reps
        keys = OrderedDict()
        for r in range(reps):
            for k, v in frames.items():
                t = r * per + float(k) * per / src
                stamp = f"{round(t, 3):g}"
                key = stamp if "." in stamp else stamp + ".0"
                if key not in keys:
                    keys[key] = v
        out[channel] = keys
    return out


def geo_bones(sid):
    path = os.path.join(os.path.dirname(ANIMS), "..", "geo", "entity", sid + ".geo.json")
    if not os.path.exists(path):
        return set()
    with open(path, encoding="utf-8") as fh:
        d = json.load(fh)
    return {b["name"] for g in d["minecraft:geometry"] for b in g.get("bones", [])}


def body_of(anim):
    return {b: anim.get("bones", {}).get(b) for b in BODY}


def main():
    with open(os.path.join(ANIMS, TEMPLATE_FROM + ".animation.json"), encoding="utf-8") as fh:
        template = json.load(fh)["animations"]
    shared = {k: json.dumps(body_of(template[k]), sort_keys=True) for k in ("idle", "walk", "run", "summon", "damage", "death", "victory")}
    changed = []
    for path in sorted(glob.glob(os.path.join(ANIMS, "*.animation.json"))):
        sid = os.path.basename(path).replace(".animation.json", "")
        style = STYLE.get(sid)
        if not style:
            continue
        with open(path, "rb") as fh:
            raw = fh.read().decode("utf-8")
        data = json.loads(raw, object_pairs_hook=OrderedDict)
        anims = data["animations"]
        model = geo_bones(sid)
        touched = False
        for key in ("idle", "walk", "run", "summon", "damage", "death", "victory"):
            anim = anims.get(key)
            if anim is None:
                continue
            # ours on a rerun: a set length and keyframes written as objects, where the shared stance has bare lists
            torso = anim.get("bones", {}).get("torso", {}).get("rotation", {})
            ours = anim.get("animation_length") is not None and isinstance(next(iter(torso.values()), None), dict)
            if json.dumps(body_of(anim), sort_keys=True) != shared[key] and not ours:
                continue
            if key == "idle":
                length, tracks = idle(style)
            elif key == "summon":
                length, tracks = arrival(style)
            elif key == "damage":
                length, tracks = flinch(style)
            elif key == "death":
                length, tracks = fall(style)
            elif key == "victory":
                length, tracks = triumph(style)
            else:
                length, tracks = gait(key, style)
            bones = OrderedDict()
            for b, tr in tracks.items():
                if b in model:
                    bones[b] = tr
            # capes, hair and skirts keep their own sway, fitted to the new loop
            for b, tr in anim.get("bones", {}).items():
                if b not in BODY:
                    bones[b] = retime(tr, length)
            out = OrderedDict()
            if key not in ("summon", "damage", "death", "victory"):
                out["loop"] = True
            out["animation_length"] = length
            out["bones"] = bones
            anims[key] = out
            touched = True
        if touched:
            with open(path, "wb") as fh:
                fh.write(dump_like(raw, data).encode("utf-8"))
            changed.append(sid)
    print(f"{len(changed)} Servants given stances, gaits, arrivals, flinches, falls and victories")
    fed = add_eating()
    print(f"{fed} Servants can eat what their Master offers")
    rested = add_fidgets()
    print(f"{rested} Servants have something to do at rest")


# the hand-made rigs keep their own stances but join in the gestures, each with the style its weapon suggests
FIDGET_EXTRA = {"emiya": "sword", "cu_chulainn": "spear", "medusa": "knives", "medea": "magecraft", "kojiro": "sword",
                "hassan": "knives", "heracles": "fists", "kawakami_gensai": "sword", "castoria": "magecraft"}


def add_fidgets():
    done = 0
    for sid, style in sorted({**STYLE, **FIDGET_EXTRA}.items()):
        path = os.path.join(ANIMS, sid + ".animation.json")
        model = geo_bones(sid)
        if not os.path.exists(path) or not {"torso", "head", "arm_l", "arm_r"} <= model:
            continue
        with open(path, "rb") as fh:
            raw = fh.read().decode("utf-8")
        data = json.loads(raw, object_pairs_hook=OrderedDict)
        length, tracks = fidget(style)
        out = OrderedDict()
        out["animation_length"] = length
        out["bones"] = OrderedDict((b, tr) for b, tr in tracks.items() if b in model)
        data["animations"]["fidget"] = out
        with open(path, "wb") as fh:
            fh.write(dump_like(raw, data).encode("utf-8"))
        done += 1
    return done


def add_eating():
    """Every Servant with hands gets the eating motion, the hand-made rigs included (with the free left hand)."""
    import re
    with open(os.path.join(os.path.dirname(__file__), "..", "src", "main", "java", "com", "grailwar", "core",
                           "ServantType.java"), encoding="utf-8") as fh:
        ids = re.findall(r'^    [A-Z_]+\("([a-z_]+)", ServantClass', fh.read(), re.M)
    done = 0
    for sid in ids:
        path = os.path.join(ANIMS, sid + ".animation.json")
        model = geo_bones(sid)
        if not os.path.exists(path) or not {"torso", "head", "arm_l", "arm_r"} <= model:
            continue
        with open(path, "rb") as fh:
            raw = fh.read().decode("utf-8")
        data = json.loads(raw, object_pairs_hook=OrderedDict)
        length, tracks = eat(STYLE.get(sid, "sword"))
        out = OrderedDict()
        out["animation_length"] = length
        out["bones"] = OrderedDict((b, tr) for b, tr in tracks.items() if b in model)
        if data["animations"].get("eat") == out:
            done += 1
            continue
        data["animations"]["eat"] = out
        with open(path, "wb") as fh:
            fh.write(dump_like(raw, data).encode("utf-8"))
        done += 1
    return done


if __name__ == "__main__":
    main()
