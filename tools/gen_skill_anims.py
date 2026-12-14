"""Gives every Servant's skills and Noble Phantasm a motion of their own.

Most Servants played one shared arm wave for all three skills and one shared stance for the Noble Phantasm, whatever
the skill did. This reads each skill from its entity class (what it calls, which effects it shows, what it is
named), sorts it into a kind of motion (a dash, a leap, a throw, a cast, a summoning, a war cry...), builds that
motion for the Servant's fighting style, and times its decisive frame to the tick where the skill takes effect.
Noble Phantasms get a choreography each, released on the tick the code fires them. Hand-made animations are left
alone. Run from the repository root:

    python tools/gen_skill_anims.py            # write the animations
    python tools/gen_skill_anims.py --table    # only print how each skill was read

Conventions are those of gen_combo_anims.py: arm X negative raises the arm forward, right arm Z negative swings it
out (left arm Z positive), arm Y positive swings the right arm across the body (left arm Y negative), torso X
positive leans forward, head X negative looks up, leg X negative steps forward, leg_r Z negative spreads the feet.
A weapon lies along the arm's forward axis: it points ahead when the arm hangs and straight up when the arm is
raised level.
"""
import glob
import hashlib
import json
import os
import re
import sys
from collections import Counter, OrderedDict

from gen_combo_anims import ANIMS, FIGHTERS, at, hip_drop, snake
from gen_maneuver_anims import dump_like

ROOT = os.path.join(os.path.dirname(__file__), "..")
JAVA = os.path.join(ROOT, "src", "main", "java", "com", "grailwar")
GEO = os.path.join(ROOT, "src", "main", "resources", "assets", "grailwar", "geo", "entity")
MANIFEST = os.path.join(os.path.dirname(__file__), "data", "generated_skill_anims.json")

W, S, H, B = "easeoutsine", "easeoutexpo", "easeoutquad", "easeinoutsine"
SKILLS = ("skill1", "skill2", "skill3")
BONES = ("root", "torso", "head", "arm_r", "arm_l", "leg_r", "leg_l")
# entity classes that are not the registered Servant of that id
SKIP_CLASSES = ("servant/EnkiduEntity.java", "servant/RichardEntity.java")
ALIAS = {"alice": "alice_kuonji", "touko": "touko_aozaki"}
STYLE = {sid: style for style, ids in FIGHTERS.items() for sid in ids}
STYLE["humbaba"] = "fists"


def mirror(move):
    swap = {"arm_r": "arm_l", "arm_l": "arm_r", "leg_r": "leg_l", "leg_l": "leg_r"}
    out = {}
    for b, frames in move.items():
        out[swap.get(b, b)] = [(f[0], f[1], -f[2], -f[3]) + tuple(f[4:]) for f in frames]
    return out


# ============================================================================================ skill motions
# A motion is {bone: [(t, x, y, z[, easing]), ...]} with t in 0..1 and its decisive frame at t = 0.45. Frame 0 and
# 1 are rest unless a track ends on its own frame at t = 1.

def power_up(style):
    """Drawn in over crossed arms, then thrown open with the chest up: mana bursting out."""
    return {
        "torso": [(0.28, 22, 0, 0, W), (0.45, -16, 0, 0, S), (0.8, -12, 0, 0, H)],
        "head": [(0.28, 18, 0, 0, W), (0.45, -24, 0, 0, S), (0.8, -18, 0, 0, H)],
        "arm_r": [(0.28, -70, 30, 35, W), (0.45, -15, 0, -65, S), (0.8, -12, 0, -55, H)],
        "arm_l": [(0.28, -70, -30, -35, W), (0.45, -15, 0, 65, S), (0.8, -12, 0, 55, H)],
        "leg_r": [(0.28, -14, 0, -4, W), (0.45, 0, 0, -16, S), (0.8, 0, 0, -14, H)],
        "leg_l": [(0.28, -14, 0, 4, W), (0.45, 0, 0, 16, S), (0.8, 0, 0, 14, H)],
    }


def roar(style):
    """Hunched, then a roar thrown forward with the arms flung back."""
    return {
        "torso": [(0.25, -14, 0, 0, W), (0.45, 26, 0, 0, S), (0.8, 22, 0, 0, H)],
        "head": [(0.25, -16, 0, 0, W), (0.45, -42, 0, 0, S), (0.8, -36, 0, 0, H)],
        "arm_r": [(0.25, -60, 0, -20, W), (0.45, 40, 0, -40, S), (0.8, 35, 0, -36, H)],
        "arm_l": [(0.25, -60, 0, 20, W), (0.45, 40, 0, 40, S), (0.8, 35, 0, 36, H)],
        "leg_r": [(0.25, 6, 0, -6, W), (0.45, 18, 0, -14, S), (0.8, 16, 0, -12, H)],
        "leg_l": [(0.25, -6, 0, 6, W), (0.45, -26, 0, 14, S), (0.8, -22, 0, 12, H)],
    }


def bless(style):
    """A hand brought to the heart with the head bowed, then lifted to the sky."""
    return {
        "torso": [(0.28, 8, 0, 0, W), (0.45, -10, 0, 0, S), (0.82, -8, 0, 0, H)],
        "head": [(0.28, 22, 0, 0, W), (0.45, -24, 0, 0, S), (0.82, -20, 0, 0, H)],
        "arm_r": [(0.28, -62, 24, 32, W), (0.45, -168, 0, -22, S), (0.82, -164, 0, -20, H)],
        "arm_l": [(0.28, -60, -24, -32, W), (0.45, -40, 0, 48, S), (0.82, -36, 0, 44, H)],
        "leg_r": [(0.45, 4, 0, -4, S)],
        "leg_l": [(0.45, -8, 0, 4, S)],
    }


def guard(style):
    """Braced low with the arms crossed in front; Mash plants her shield instead."""
    if style == "shield":
        return {
            "torso": [(0.3, 16, 0, 0, S), (0.82, 14, 0, 0, H)],
            "head": [(0.3, -12, 0, 0, S), (0.82, -10, 0, 0, H)],
            "arm_l": [(0.3, -88, -8, 4, S), (0.82, -85, -6, 4, H)],
            "arm_r": [(0.3, -70, 32, 10, S), (0.82, -66, 30, 10, H)],
            "leg_r": [(0.3, 24, 0, -10, S), (0.82, 22, 0, -10, H)],
            "leg_l": [(0.3, -30, 0, 10, S), (0.82, -28, 0, 10, H)],
        }
    return {
        "torso": [(0.3, 14, 0, 0, S), (0.82, 12, 0, 0, H)],
        "head": [(0.3, -8, 0, 0, S), (0.82, -6, 0, 0, H)],
        "arm_r": [(0.3, -88, 38, 6, S), (0.82, -84, 34, 6, H)],
        "arm_l": [(0.3, -80, -38, -6, S), (0.82, -76, -34, -6, H)],
        "leg_r": [(0.3, 22, 0, -10, S), (0.82, 20, 0, -10, H)],
        "leg_l": [(0.3, -26, 0, 10, S), (0.82, -24, 0, 10, H)],
    }


def cast(style):
    """A spell or a shot sent straight at the foe."""
    if style == "bow":
        return {
            "torso": [(0.3, 0, -42, 0, W), (0.45, -6, -40, 0, S), (0.8, -4, -36, 0, H)],
            "head": [(0.3, 0, 38, 0, W), (0.45, 0, 36, 0, S), (0.8, 0, 32, 0, H)],
            "arm_l": [(0.15, -60, 20, 0, W), (0.3, -94, 40, 0, W), (0.45, -94, 40, 0, S), (0.8, -90, 36, 0, H)],
            "arm_r": [(0.15, -60, 30, 0, W), (0.3, -94, 62, 0, W), (0.4, -94, 64, 0, H),
                      (0.45, -70, -20, -40, S), (0.8, -64, -16, -36, H)],
            "leg_r": [(0.3, 18, 0, -8, W), (0.8, 16, 0, -8, H)],
            "leg_l": [(0.3, -18, 0, 8, W), (0.8, -16, 0, 8, H)],
        }
    if style in ("sword", "spear"):
        # the point levelled at the foe, then driven forward on a long step
        return {
            "torso": [(0.3, -8, -34, 0, W), (0.45, 22, 14, 0, S), (0.8, 18, 10, 0, H)],
            "head": [(0.3, 6, 28, 0, W), (0.45, -18, -10, 0, S), (0.8, -14, -8, 0, H)],
            "arm_r": [(0.3, 22, 30, -18, W), (0.45, -34, -6, 0, S), (0.8, -30, -4, 0, H)],
            "arm_l": [(0.3, -40, 30, 20, W), (0.45, -58, -16, 6, S), (0.8, -52, -12, 6, H)],
            "leg_r": [(0.3, 12, 0, 0, W), (0.45, 26, 0, 0, S), (0.8, 22, 0, 0, H)],
            "leg_l": [(0.3, -10, 0, 0, W), (0.45, -46, 0, 0, S), (0.8, -40, 0, 0, H)],
        }
    # a palm drawn back past the hip and thrust out, the other hand bracing the wrist
    return {
        "torso": [(0.3, -6, -30, 0, W), (0.45, 12, 20, 0, S), (0.8, 10, 16, 0, H)],
        "head": [(0.3, 4, 24, 0, W), (0.45, -10, -16, 0, S), (0.8, -8, -12, 0, H)],
        "arm_r": [(0.3, 18, -10, -38, W), (0.45, -96, 6, -2, S), (0.8, -92, 6, -2, H)],
        "arm_l": [(0.3, -62, 24, 18, W), (0.45, -84, -22, 8, S), (0.8, -80, -20, 8, H)],
        "leg_r": [(0.3, 10, 0, 0, W), (0.45, 16, 0, 0, S), (0.8, 14, 0, 0, H)],
        "leg_l": [(0.3, -8, 0, 0, W), (0.45, -26, 0, 0, S), (0.8, -22, 0, 0, H)],
    }


def charge_cleave(style):
    """The weapon raised high in both hands while the light gathers, then brought down in one cleave."""
    if style not in ("sword", "spear"):
        return cast(style)
    return {
        "torso": [(0.15, 8, -20, 0, W), (0.36, -14, 0, 0, W), (0.45, 38, 0, 0, S), (0.8, 32, 0, 0, H)],
        "head": [(0.15, -4, 16, 0, W), (0.36, -20, 0, 0, W), (0.45, -30, 0, 0, S), (0.8, -26, 0, 0, H)],
        "arm_r": [(0.15, 20, 20, -20, W), (0.36, -172, 0, -10, W), (0.45, -18, 0, 6, S), (0.8, -12, 0, 6, H)],
        "arm_l": [(0.15, 10, 20, 20, W), (0.36, -172, 0, 10, W), (0.45, -18, 0, -6, S), (0.8, -12, 0, -6, H)],
        "leg_r": [(0.15, 14, 0, 0, W), (0.36, 18, 0, 0, W), (0.45, 32, 0, 0, S), (0.8, 28, 0, 0, H)],
        "leg_l": [(0.15, -14, 0, 0, W), (0.36, -20, 0, 0, W), (0.45, -48, 0, 0, S), (0.8, -42, 0, 0, H)],
    }


def dash(style):
    """Bent low and driving forward, the weapon trailing, cutting through at the end of the run."""
    if style == "spear":
        return {
            "torso": [(0.15, 34, 0, 0, W), (0.45, 30, 6, 0, S), (0.8, 28, 4, 0, H)],
            "head": [(0.15, -30, 0, 0, W), (0.45, -28, -4, 0, S), (0.8, -26, -4, 0, H)],
            "arm_r": [(0.15, 10, 10, -6, W), (0.45, -22, -4, 0, S), (0.8, -20, -4, 0, H)],
            "arm_l": [(0.15, -30, 20, 12, W), (0.45, -52, -10, 4, S), (0.8, -50, -10, 4, H)],
            "leg_r": [(0.15, 38, 0, 0, W), (0.3, -30, 0, 0, B), (0.45, 34, 0, 0, S), (0.8, 30, 0, 0, H)],
            "leg_l": [(0.15, -40, 0, 0, W), (0.3, 30, 0, 0, B), (0.45, -46, 0, 0, S), (0.8, -42, 0, 0, H)],
        }
    if style in ("knives",):
        return {
            "torso": [(0.15, 44, -10, 0, W), (0.45, 40, 26, 0, S), (0.8, 36, 22, 0, H)],
            "head": [(0.15, -38, 8, 0, W), (0.45, -34, -18, 0, S), (0.8, -30, -16, 0, H)],
            "arm_r": [(0.15, 60, 0, -24, W), (0.45, -60, 60, 20, S), (0.8, -54, 54, 18, H)],
            "arm_l": [(0.15, 60, 0, 24, W), (0.45, 30, 0, 40, S), (0.8, 26, 0, 36, H)],
            "leg_r": [(0.15, -44, 0, 0, W), (0.3, 30, 0, 0, B), (0.45, -50, 0, 0, S), (0.8, -46, 0, 0, H)],
            "leg_l": [(0.15, 36, 0, 0, W), (0.3, -30, 0, 0, B), (0.45, 40, 0, 0, S), (0.8, 36, 0, 0, H)],
        }
    if style in ("fists", "magecraft", "shield", "bow"):
        # a shoulder-first charge
        return {
            "torso": [(0.15, 32, -24, 0, W), (0.45, 36, -30, 0, S), (0.8, 30, -26, 0, H)],
            "head": [(0.15, -28, 20, 0, W), (0.45, -32, 26, 0, S), (0.8, -28, 22, 0, H)],
            "arm_r": [(0.15, -40, 30, 20, W), (0.45, -60, 40, 30, S), (0.8, -55, 36, 28, H)],
            "arm_l": [(0.15, 30, 0, 20, W), (0.45, 40, 0, 24, S), (0.8, 34, 0, 20, H)],
            "leg_r": [(0.15, 36, 0, 0, W), (0.3, -30, 0, 0, B), (0.45, 34, 0, 0, S), (0.8, 30, 0, 0, H)],
            "leg_l": [(0.15, -40, 0, 0, W), (0.3, 30, 0, 0, B), (0.45, -42, 0, 0, S), (0.8, -38, 0, 0, H)],
        }
    # sword: blade low behind, then a cut through on the last stride
    return {
        "torso": [(0.15, 36, -20, 0, W), (0.45, 30, 32, 0, S), (0.8, 26, 28, 0, H)],
        "head": [(0.15, -32, 16, 0, W), (0.45, -26, -22, 0, S), (0.8, -22, -18, 0, H)],
        "arm_r": [(0.15, 40, 26, -28, W), (0.45, -40, 56, 20, S), (0.8, -36, 50, 18, H)],
        "arm_l": [(0.15, 36, 0, 22, W), (0.45, 10, 0, 34, S), (0.8, 8, 0, 30, H)],
        "leg_r": [(0.15, -42, 0, 0, W), (0.3, 32, 0, 0, B), (0.45, -46, 0, 0, S), (0.8, -42, 0, 0, H)],
        "leg_l": [(0.15, 38, 0, 0, W), (0.3, -30, 0, 0, B), (0.45, 38, 0, 0, S), (0.8, 34, 0, 0, H)],
    }


def leap(style):
    """A crouch, a spring with the arms swept up and the knees tucked, and a crouched landing."""
    return {
        "torso": [(0.2, 30, 0, 0, W), (0.38, -12, 0, 0, S), (0.7, 6, 0, 0, H), (0.86, 26, 0, 0, S)],
        "head": [(0.2, -22, 0, 0, W), (0.38, -16, 0, 0, S), (0.7, -8, 0, 0, H), (0.86, -20, 0, 0, S)],
        "arm_r": [(0.2, 50, 0, -14, W), (0.38, -165, 0, -30, S), (0.7, -120, 0, -50, H), (0.86, 30, 0, -40, S)],
        "arm_l": [(0.2, 50, 0, 14, W), (0.38, -165, 0, 30, S), (0.7, -120, 0, 50, H), (0.86, 30, 0, 40, S)],
        "leg_r": [(0.2, -26, 0, -4, W), (0.38, -70, 0, -6, S), (0.7, -50, 0, -6, H), (0.86, -30, 0, -8, S)],
        "leg_l": [(0.2, -26, 0, 4, W), (0.38, 24, 0, 6, S), (0.7, -20, 0, 6, H), (0.86, -24, 0, 8, S)],
    }


def leap_slam(style):
    """Up into the air with the weapon over the head, and down onto the foe with it."""
    return {
        "torso": [(0.18, 26, 0, 0, W), (0.36, -18, 0, 0, S), (0.5, -20, 0, 0, H), (0.62, 46, 0, 0, S),
                  (0.85, 40, 0, 0, H)],
        "head": [(0.18, -20, 0, 0, W), (0.36, -20, 0, 0, S), (0.5, -18, 0, 0, H), (0.62, -34, 0, 0, S),
                 (0.85, -30, 0, 0, H)],
        "arm_r": [(0.18, 46, 0, -14, W), (0.36, -170, 0, -14, S), (0.5, -176, 0, -10, H), (0.62, -16, 0, 6, S),
                  (0.85, -10, 0, 6, H)],
        "arm_l": [(0.18, 46, 0, 14, W), (0.36, -170, 0, 14, S), (0.5, -176, 0, 10, H), (0.62, -16, 0, -6, S),
                  (0.85, -10, 0, -6, H)],
        "leg_r": [(0.18, -24, 0, -4, W), (0.36, -64, 0, -6, S), (0.5, -60, 0, -6, H), (0.62, 30, 0, -10, S),
                  (0.85, 26, 0, -10, H)],
        "leg_l": [(0.18, -24, 0, 4, W), (0.36, 20, 0, 6, S), (0.5, 10, 0, 6, H), (0.62, -46, 0, 10, S),
                  (0.85, -40, 0, 10, H)],
    }


def slam(style):
    """Both arms raised over the head and brought down on the ground."""
    return {
        "torso": [(0.3, -18, 0, 0, W), (0.45, 48, 0, 0, S), (0.8, 42, 0, 0, H)],
        "head": [(0.3, -18, 0, 0, W), (0.45, -34, 0, 0, S), (0.8, -30, 0, 0, H)],
        "arm_r": [(0.3, -175, 0, -16, W), (0.45, -14, 0, 8, S), (0.8, -8, 0, 8, H)],
        "arm_l": [(0.3, -175, 0, 16, W), (0.45, -14, 0, -8, S), (0.8, -8, 0, -8, H)],
        "leg_r": [(0.3, 8, 0, -12, W), (0.45, 26, 0, -16, S), (0.8, 22, 0, -14, H)],
        "leg_l": [(0.3, -8, 0, 12, W), (0.45, -36, 0, 16, S), (0.8, -32, 0, 14, H)],
    }


def earth_call(style):
    """A hand pressed to the earth on a low lunge, then swept up as it answers."""
    return {
        "torso": [(0.3, 44, 0, 0, W), (0.45, -12, 0, 0, S), (0.8, -10, 0, 0, H)],
        "head": [(0.3, -24, 0, 0, W), (0.45, -26, 0, 0, S), (0.8, -22, 0, 0, H)],
        "arm_l": [(0.3, -38, 0, 10, W), (0.45, -160, 0, 34, S), (0.8, -154, 0, 30, H)],
        "arm_r": [(0.3, 24, 0, -26, W), (0.45, -20, 0, -50, S), (0.8, -16, 0, -46, H)],
        "leg_r": [(0.3, 36, 0, -6, W), (0.45, 18, 0, -10, S), (0.8, 16, 0, -10, H)],
        "leg_l": [(0.3, -52, 0, 6, W), (0.45, -24, 0, 10, S), (0.8, -20, 0, 10, H)],
    }


def raise_up(style):
    """Arms gathered low, then raised high and wide to call something down."""
    return {
        "torso": [(0.28, 10, 0, 0, W), (0.45, -16, 0, 0, S), (0.82, -12, 0, 0, H)],
        "head": [(0.28, 12, 0, 0, W), (0.45, -30, 0, 0, S), (0.82, -26, 0, 0, H)],
        "arm_r": [(0.28, -30, 22, 22, W), (0.45, -166, 0, -40, S), (0.82, -160, 0, -36, H)],
        "arm_l": [(0.28, -30, -22, -22, W), (0.45, -166, 0, 40, S), (0.82, -160, 0, 36, H)],
        "leg_r": [(0.45, 4, 0, -10, S), (0.82, 4, 0, -8, H)],
        "leg_l": [(0.45, -8, 0, 10, S), (0.82, -6, 0, 8, H)],
    }


def beckon(style):
    """One arm swept out to the side, palm up, calling a familiar to the hand."""
    return {
        "torso": [(0.3, 4, 16, 0, W), (0.45, -6, -22, 0, S), (0.8, -4, -18, 0, H)],
        "head": [(0.3, 6, -10, 0, W), (0.45, -8, 30, 0, S), (0.8, -6, 26, 0, H)],
        "arm_l": [(0.3, -40, -30, -20, W), (0.45, -96, -10, 62, S), (0.8, -92, -8, 58, H)],
        "arm_r": [(0.3, -20, 0, -10, W), (0.45, -10, 0, -24, S), (0.8, -8, 0, -20, H)],
        "leg_r": [(0.45, -6, 0, -6, S)],
        "leg_l": [(0.45, 10, 0, 6, S)],
    }


def command(style):
    """A rallying call: the weapon or the hand raised toward the foe, the other hand on the hip."""
    return {
        "torso": [(0.3, -4, -10, 0, W), (0.45, -10, 12, 0, S), (0.8, -8, 10, 0, H)],
        "head": [(0.3, 4, 8, 0, W), (0.45, -16, -8, 0, S), (0.8, -12, -6, 0, H)],
        "arm_r": [(0.3, -40, 10, -28, W), (0.45, -128, -6, -14, S), (0.8, -122, -6, -12, H)],
        "arm_l": [(0.3, 6, 0, 22, W), (0.45, 18, -20, 34, S), (0.8, 16, -18, 30, H)],
        "leg_r": [(0.45, 10, 0, -6, S), (0.8, 8, 0, -6, H)],
        "leg_l": [(0.45, -20, 0, 6, S), (0.8, -18, 0, 6, H)],
    }


def volley(style):
    """Many shots at once: an arc of arrows loosed at the sky, or a hand swept across the front."""
    if style == "bow":
        return {
            "torso": [(0.3, -20, -38, 0, W), (0.45, -24, -34, 0, S), (0.8, -20, -30, 0, H)],
            "head": [(0.3, -26, 34, 0, W), (0.45, -28, 30, 0, S), (0.8, -24, 26, 0, H)],
            "arm_l": [(0.15, -90, 20, 0, W), (0.3, -150, 38, 0, W), (0.45, -150, 38, 0, S), (0.8, -146, 34, 0, H)],
            "arm_r": [(0.15, -90, 30, 0, W), (0.3, -150, 64, 0, W), (0.4, -150, 66, 0, H),
                      (0.45, -126, -16, -40, S), (0.8, -120, -12, -36, H)],
            "leg_r": [(0.3, 26, 0, -8, W), (0.8, 24, 0, -8, H)],
            "leg_l": [(0.3, -10, 0, 8, W), (0.8, -8, 0, 8, H)],
        }
    return {
        "torso": [(0.25, -6, 22, 0, W), (0.45, -8, -24, 0, S), (0.8, -6, -20, 0, H)],
        "head": [(0.25, 4, -16, 0, W), (0.45, -10, 18, 0, S), (0.8, -8, 14, 0, H)],
        "arm_r": [(0.25, -110, 48, 6, W), (0.45, -100, -52, -24, S), (0.8, -96, -48, -22, H)],
        "arm_l": [(0.25, -20, 0, 16, W), (0.45, 4, 0, 24, S), (0.8, 2, 0, 20, H)],
        "leg_r": [(0.45, 14, 0, -6, S), (0.8, 12, 0, -6, H)],
        "leg_l": [(0.45, -16, 0, 6, S), (0.8, -14, 0, 6, H)],
    }


def throw(style):
    """The arm cocked high behind the head and whipped through, the other arm aiming."""
    if style == "knives":
        # blades fanned out from both hands at once
        return {
            "torso": [(0.3, -6, 0, 0, W), (0.45, 18, 0, 0, S), (0.8, 14, 0, 0, H)],
            "head": [(0.3, -2, 0, 0, W), (0.45, -16, 0, 0, S), (0.8, -12, 0, 0, H)],
            "arm_r": [(0.3, -100, 40, 34, W), (0.45, -86, -40, -56, S), (0.8, -80, -36, -50, H)],
            "arm_l": [(0.3, -100, -40, -34, W), (0.45, -86, 40, 56, S), (0.8, -80, 36, 50, H)],
            "leg_r": [(0.3, 8, 0, -6, W), (0.45, 16, 0, -8, S), (0.8, 14, 0, -8, H)],
            "leg_l": [(0.3, -8, 0, 6, W), (0.45, -26, 0, 8, S), (0.8, -22, 0, 8, H)],
        }
    return {
        "torso": [(0.3, -12, -40, 0, W), (0.45, 24, 26, 0, S), (0.8, 20, 22, 0, H)],
        "head": [(0.3, 6, 34, 0, W), (0.45, -18, -20, 0, S), (0.8, -14, -16, 0, H)],
        "arm_r": [(0.3, -158, 22, -30, W), (0.45, -46, -10, 0, S), (0.8, -40, -8, 0, H)],
        "arm_l": [(0.3, -86, -20, 18, W), (0.45, 12, 0, 30, S), (0.8, 10, 0, 26, H)],
        "leg_r": [(0.3, 20, 0, -6, W), (0.45, 28, 0, -6, S), (0.8, 24, 0, -6, H)],
        "leg_l": [(0.3, -18, 0, 6, W), (0.45, -40, 0, 6, S), (0.8, -36, 0, 6, H)],
    }


def spin(style):
    """A full turn on the spot with the arms out: a whirlwind of a cut."""
    return {
        "root": [(0.25, 0, 20, 0, W), (0.62, 0, -360, 0, S), (1.0, 0, -360, 0)],
        "torso": [(0.25, 18, 24, 0, W), (0.45, 20, -10, 0, S), (0.8, 16, -6, 0, H)],
        "head": [(0.25, -12, -18, 0, W), (0.45, -14, 8, 0, S), (0.8, -12, 4, 0, H)],
        "arm_r": [(0.25, -40, 40, 10, W), (0.45, -86, -20, -70, S), (0.8, -60, -10, -50, H)],
        "arm_l": [(0.25, -20, 0, 20, W), (0.45, -60, 10, 72, S), (0.8, -40, 6, 50, H)],
        "leg_r": [(0.25, -16, 0, -8, W), (0.45, -10, 0, -14, S), (0.8, -8, 0, -12, H)],
        "leg_l": [(0.25, 16, 0, 8, W), (0.45, 10, 0, 14, S), (0.8, 8, 0, 12, H)],
    }


def flurry(style):
    """A storm of cuts too fast to follow, alternating from both sides."""
    # the right hand cuts across to the left, then the left hand across to the right, and again
    right = {"torso": (28, 26, 0), "head": (-22, -18, 0), "arm_r": (-62, 58, 24), "arm_l": (-26, 16, 34)}
    left = {"torso": (28, -26, 0), "head": (-22, 18, 0), "arm_r": (-26, -16, -34), "arm_l": (-62, -58, -24)}
    out = {b: [] for b in ("torso", "head", "arm_r", "arm_l", "leg_r", "leg_l")}
    for i, t in enumerate((0.14, 0.24, 0.34, 0.45, 0.56, 0.66)):
        pose = right if i % 2 == 0 else left
        e = S if i else W
        for b, v in pose.items():
            out[b].append((t, *v, e))
        out["leg_r"].append((t, -34, 0, -8, e))
        out["leg_l"].append((t, 26, 0, 8, e))
    for b, v in (("torso", (28, 0, 0)), ("head", (-22, 0, 0)), ("arm_r", (-30, 0, -20)), ("arm_l", (-30, 0, 20)),
                 ("leg_r", (-30, 0, -8)), ("leg_l", (22, 0, 8))):
        out[b].append((0.82, *v, H))
    return out


def vanish(style):
    """The arm drawn across the face like a cloak, a half turn, and gone."""
    return {
        "root": [(0.2, 0, 0, 0, W), (0.5, 0, 360, 0, S), (1.0, 0, 360, 0)],
        "torso": [(0.2, 24, 0, 0, W), (0.5, 30, 0, 0, S), (0.8, 26, 0, 0, H)],
        "head": [(0.2, 10, 0, 0, W), (0.5, -26, 0, 0, S), (0.8, -22, 0, 0, H)],
        "arm_l": [(0.2, -126, -46, -10, W), (0.5, 30, 0, 30, S), (0.8, 26, 0, 26, H)],
        "arm_r": [(0.2, -20, 0, -20, W), (0.5, 36, 0, -30, S), (0.8, 30, 0, -26, H)],
        "leg_r": [(0.2, -20, 0, -6, W), (0.5, -26, 0, -10, S), (0.8, -22, 0, -10, H)],
        "leg_l": [(0.2, -20, 0, 6, W), (0.5, -26, 0, 10, S), (0.8, -22, 0, 10, H)],
    }


def eyes(style):
    """A hand drawn across the eyes, then pulled away to a sharpened stare."""
    move = {
        "torso": [(0.3, 6, -8, 0, W), (0.45, 10, 10, 0, S), (0.8, 8, 8, 0, H)],
        "head": [(0.3, 16, 10, 0, W), (0.45, -10, -8, 0, S), (0.8, -8, -6, 0, H)],
        "arm_l": [(0.3, -142, -34, -26, W), (0.45, -60, 10, 52, S), (0.8, -54, 8, 48, H)],
        "arm_r": [(0.3, -20, 0, -10, W), (0.45, -30, 20, -16, S), (0.8, -26, 18, -14, H)],
        "leg_r": [(0.45, 8, 0, -6, S)],
        "leg_l": [(0.45, -14, 0, 6, S)],
    }
    return move


MOTIONS = {f.__name__: f for f in (power_up, roar, bless, guard, cast, charge_cleave, dash, leap, leap_slam, slam,
                                    earth_call, raise_up, beckon, command, volley, throw, spin, flurry, vanish, eyes)}

# what a skill is called says most about how it is performed
NAME_HINTS = [
    (r"leap|jump|hippogriff|dive|flight|wings", "leap"),
    (r"vanish|conceal|shadowShift|gaslight|smoke|escape|travel|disengage|fog|meld|clone|lark|faceless", "vanish"),
    (r"throw|javelin|keys|pelt|dagger", "throw"),
    (r"roar|terror|strength|madness|rage|rebellion|mastery|selfMod|galvanism|overload", "roar"),
    (r"eye|sight|discern|detection|observ|instinct|analysis", "eyes"),
    (r"charisma|tactics|privilege|rule|command|pride|crest|resolve|military|trueName|agent|lionheart|faith", "command"),
    (r"familiar|doll|dove|twins|attendant|giants|summon|worm|call|angels|horos|diddle", "beckon"),
    (r"shield|protection|camelot|curtain|iron|kavacha|armor|armament|guard|boundaryField|mirror", "guard"),
    (r"rain|volley|gate|starmine|phantasms|barrage", "volley"),
    (r"lances|kazik|stake|earth|thames|chateau", "earth_call"),
    (r"arts|dissection|boundaryOfEmptiness|bambooMastery|finis", "flurry"),
    (r"wheel|charge", "dash"),
    (r"heal|blessing|bless|faith|prayer|baptism|feast|holy|lay|virtue|ordinary|forest|dojo|transfiguration|"
     r"millennium|avalon|enlightenment|numeral|kosmos|nineTails|zohar|dream", "bless"),
]


def classify(sid, var, vfx, calls, flags):
    style = STYLE.get(sid, "fists")
    name = var
    if "fireVolley" in calls:
        return "volley"
    if ("dashTo" in calls or "lunge" in " ".join(calls)) and "rooted" not in flags:
        return "dash"
    if "setDeltaMovement" in calls and re.search(r"leap|jump|dive|charge|wheel", name, re.I):
        if re.search(r"leap|jump|dive", name, re.I) and ("SHOCKWAVE" in vfx or "GROUND_CRACK" in vfx):
            return "leap_slam"
        return "leap" if re.search(r"leap|jump|dive", name, re.I) else "dash"
    if "blinkTo" in calls or "teleportTo" in calls:
        return "vanish" if not re.search(r"arts", name, re.I) else "flurry"
    for pattern, kind in NAME_HINTS:
        if re.search(pattern, name, re.I):
            return kind
    if "BEAM" in vfx and "GATHER" in vfx:
        return "charge_cleave" if style in ("sword", "spear") else "cast"
    if "BEAM" in vfx:
        return "cast"
    if "GROUND_CRACK" in vfx or "SPIKE" in vfx:
        return "earth_call"
    if "SLASH" in vfx:
        return "flurry"
    if "SKY_PILLAR" in vfx or ("PILLAR" in vfx and "CIRCLE" in vfx):
        return "raise_up"
    if "heal" in calls or "DOME" in vfx:
        return "bless"
    if "SHOCKWAVE" in vfx:
        return "slam" if "GATHER" not in vfx else "roar"
    return "power_up"


# Readings the rules get wrong, by (Servant, skill)
OVERRIDES = {
    ("arthur", "skill2"): "charge_cleave",        # Strike Air: the wind wrapped round the blade let loose
    ("artoria_alter", "skill2"): "roar",
    ("gawain", "skill2"): "charge_cleave",
    ("lancelot_saber", "skill1"): "charge_cleave",
    ("lancelot_berserker", "skill2"): "charge_cleave",
    ("lancelot_berserker", "skill1"): "power_up",
    ("karna", "skill2"): "throw",                 # the spear hurled as a blazing shot
    ("hippolyta", "skill1"): "throw",
    ("jeanne", "skill2"): "charge_cleave",
    ("jeanne", "skill1"): "raise_up",             # the banner held high
    ("iskandar", "skill3"): "raise_up",           # the army called across the sands
    ("iskandar", "skill2"): "command",
    ("gilgamesh", "skill1"): "volley",
    ("gilgamesh", "skill2"): "eyes",              # sha naqba imuru: the one who saw everything
    ("gilgamesh", "skill3"): "command",
    ("alcides", "skill1"): "volley",
    ("alcides", "skill3"): "power_up",            # the lion pelt drawn over the shoulders
    ("enkidu", "skill1"): "earth_call",           # Age of Babylon: weapons drawn up out of the earth
    ("enkidu", "skill2"): "eyes",
    ("enkidu", "skill3"): "power_up",
    ("dumas", "skill1"): "earth_call",
    ("dumas", "skill2"): "bless",
    ("dumas", "skill3"): "guard",
    ("mash", "skill1"): "guard",
    ("mash", "skill2"): "guard",
    ("mash", "skill3"): "raise_up",
    ("robin_hood", "skill2"): "cast",
    ("robin_hood", "skill1"): "earth_call",       # traps and poison laid in the grass
    ("orion", "skill1"): "cast",
    ("tamamo", "skill1"): "cast",
    ("tamamo", "skill3"): "raise_up",
    ("semiramis", "skill2"): "cast",
    ("sakura_alter", "skill2"): "cast",
    ("zouken", "skill3"): "cast",
    ("shinji", "skill2"): "command",
    ("aoko", "skill2"): "volley",
    ("prelati", "skill1"): "raise_up",
    ("watcher", "skill1"): "eyes",
    ("watcher", "skill3"): "raise_up",
    ("vlad_apocrypha", "skill2"): "roar",
    ("vlad_apocrypha", "skill3"): "bless",
    ("siegfried", "skill1"): "guard",
    ("siegfried", "skill3"): "charge_cleave",
    ("lord_logres", "skill3"): "bless",
    ("nero", "skill2"): "spin",                   # turning in a shower of petals
    ("taiga", "skill1"): "command",
    ("taiga", "skill3"): "roar",
    ("humbaba", "skill2"): "roar",
    ("hassan_true", "skill2"): "earth_call",
    ("ciel", "skill1"): "cast",
    ("araya_souren", "skill2"): "eyes",
    ("arcueid", "skill1"): "raise_up",            # marble phantasm: the world rewritten around her
    ("arcueid", "skill3"): "raise_up",
    ("lilith", "skill1"): "cast",
    ("metatron_jeanne", "skill1"): "command",
    ("metatron_jeanne", "skill2"): "raise_up",
    ("metatron_jeanne", "skill3"): "raise_up",
    ("u_olga_marie", "skill2"): "slam",
    ("touko_aozaki", "skill3"): "raise_up",
    ("touko_aozaki", "skill2"): "eyes",
    ("zelretch", "skill2"): "charge_cleave",
    ("zelretch", "skill1"): "raise_up",
    ("morgan", "skill2"): "raise_up",
    ("morgan", "skill3"): "raise_up",
    ("nemo_noah", "skill1"): "command",
    ("oberon", "skill1"): "raise_up",
    ("oberon", "skill3"): "raise_up",
    ("tsubaki", "skill2"): "cast",
    ("tsubaki", "skill1"): "beckon",
    ("shiki_ryougi", "skill2"): "eyes",
    ("shiki_ryougi", "skill3"): "power_up",
    ("shiki_tohno", "skill2"): "flurry",
    ("soujuurou", "skill1"): "guard",
    ("soujuurou", "skill2"): "power_up",
    ("astolfo", "skill2"): "beckon",              # the book that breaks magecraft
    ("astolfo", "skill3"): "cast",
    ("achilles", "skill1"): "power_up",
    ("achilles", "skill2"): "raise_up",
    ("altera", "skill2"): "power_up",
    ("alice_kuonji", "skill2"): "beckon",
    ("alice_kuonji", "skill3"): "earth_call",
    ("kirei_assassin", "skill2"): "bless",
    ("gilles", "skill2"): "raise_up",
    ("gilles", "skill3"): "earth_call",
    ("richard", "skill2"): "charge_cleave",
    ("richard", "skill3"): "command",
    ("mordred", "skill2"): "command",
    ("jack", "skill1"): "vanish",
    ("emiya_assassin", "skill3"): "eyes",
    ("diarmuid", "skill1"): "cast",
    ("diarmuid", "skill2"): "cast",
    ("diarmuid", "skill3"): "power_up",
    ("fran", "skill3"): "slam",
    ("taiga", "skill2"): "flurry",
    ("hippolyta", "skill2"): "power_up",          # the war god's girdle
    ("nemo_noah", "skill2"): "bless",
    ("altera", "skill3"): "raise_up",
    ("angra_mainyu", "skill3"): "raise_up",
    ("sakura_alter", "skill3"): "raise_up",
}


# ============================================================================================ Noble Phantasms
# Each entry: (motion, release tick). Ticks come from the code: the clash tick, or the tick the main blow fires.

def np_cleave(release, dur):
    """The sword raised high while the light gathers, then brought down along the beam's path."""
    r = release / dur
    c = min(r - 0.05, 0.15 + 0.6 * (r - 0.15))
    return {
        "torso": [(0.08, 6, -30, 0, W), (c, -12, 0, 0, W), (r - 0.04, -14, 0, 0, H), (r, 36, 0, 0, S),
                  (r + 0.35 * (1 - r), 32, 0, 0, H)],
        "head": [(0.08, -4, 24, 0, W), (c, -22, 0, 0, W), (r - 0.04, -22, 0, 0, H), (r, -30, 0, 0, S),
                 (r + 0.35 * (1 - r), -26, 0, 0, H)],
        "arm_r": [(0.08, 26, 24, -20, W), (c, -172, 0, -10, W), (r - 0.04, -176, 0, -8, H), (r, -20, 0, 6, S),
                  (r + 0.35 * (1 - r), -16, 0, 6, H)],
        "arm_l": [(0.08, 14, 24, 20, W), (c, -172, 0, 10, W), (r - 0.04, -176, 0, 8, H), (r, -20, 0, -6, S),
                  (r + 0.35 * (1 - r), -16, 0, -6, H)],
        "leg_r": [(0.08, 16, 0, -4, W), (c, 18, 0, -6, W), (r, 34, 0, -8, S), (r + 0.35 * (1 - r), 30, 0, -8, H)],
        "leg_l": [(0.08, -12, 0, 4, W), (c, -26, 0, 6, W), (r, -50, 0, 8, S), (r + 0.35 * (1 - r), -44, 0, 8, H)],
    }


def np_cast(release, dur):
    """Both hands drawn to the chest while the spell builds, then thrust out together on its release."""
    r = release / dur
    hold = r + 0.4 * (1 - r)
    return {
        "torso": [(r * 0.6, -10, 0, 0, W), (r - 0.03, -14, 0, 0, H), (r, 16, 0, 0, S), (hold, 12, 0, 0, H)],
        "head": [(r * 0.6, 8, 0, 0, W), (r - 0.03, -12, 0, 0, H), (r, -12, 0, 0, S), (hold, -10, 0, 0, H)],
        "arm_r": [(r * 0.6, -70, 30, 30, W), (r - 0.03, -150, 0, -30, H), (r, -96, 10, 0, S), (hold, -92, 10, 0, H)],
        "arm_l": [(r * 0.6, -70, -30, -30, W), (r - 0.03, -150, 0, 30, H), (r, -96, -10, 0, S), (hold, -92, -10, 0, H)],
        "leg_r": [(r * 0.6, 6, 0, -8, W), (r, 22, 0, -10, S), (hold, 20, 0, -10, H)],
        "leg_l": [(r * 0.6, -6, 0, 8, W), (r, -34, 0, 10, S), (hold, -30, 0, 10, H)],
    }


def np_raise(release, dur):
    """Arms gathered, then raised to the sky as the Noble Phantasm unfolds around the Servant."""
    r = release / dur
    hold = max(r + 0.5 * (1 - r), 0.8)
    return {
        "torso": [(r * 0.7, 14, 0, 0, W), (r, -16, 0, 0, S), (hold, -12, 0, 0, H)],
        "head": [(r * 0.7, 22, 0, 0, W), (r, -32, 0, 0, S), (hold, -28, 0, 0, H)],
        "arm_r": [(r * 0.7, -60, 26, 30, W), (r, -166, 0, -44, S), (hold, -160, 0, -40, H)],
        "arm_l": [(r * 0.7, -60, -26, -30, W), (r, -166, 0, 44, S), (hold, -160, 0, 40, H)],
        "leg_r": [(r, 4, 0, -12, S), (hold, 4, 0, -10, H)],
        "leg_l": [(r, -8, 0, 12, S), (hold, -6, 0, 10, H)],
    }


def np_spread(release, dur):
    """Arms opened wide to either side: a world laid over this one."""
    r = release / dur
    hold = max(r + 0.5 * (1 - r), 0.8)
    return {
        "torso": [(r * 0.7, 10, 0, 0, W), (r, -10, 0, 0, S), (hold, -8, 0, 0, H)],
        "head": [(r * 0.7, 20, 0, 0, W), (r, -14, 0, 0, S), (hold, -12, 0, 0, H)],
        "arm_r": [(r * 0.7, -66, 30, 34, W), (r, -90, 0, -86, S), (hold, -84, 0, -82, H)],
        "arm_l": [(r * 0.7, -66, -30, -34, W), (r, -90, 0, 86, S), (hold, -84, 0, 82, H)],
        "leg_r": [(r, 0, 0, -12, S), (hold, 0, 0, -10, H)],
        "leg_l": [(r, 0, 0, 12, S), (hold, 0, 0, 10, H)],
    }


def np_bow(release, dur):
    """A long draw held on the mark, loosed on the release tick."""
    r = release / dur
    hold = r + 0.35 * (1 - r)
    return {
        "torso": [(0.12, 0, -40, 0, W), (r - 0.02, -8, -46, 0, H), (r, -16, -30, 0, S), (hold, -12, -28, 0, H)],
        "head": [(0.12, 0, 36, 0, W), (r - 0.02, -4, 42, 0, H), (r, -8, 28, 0, S), (hold, -6, 26, 0, H)],
        "arm_l": [(0.12, -96, 38, 0, W), (r - 0.02, -100, 44, 0, H), (r, -106, 30, 0, S), (hold, -100, 28, 0, H)],
        "arm_r": [(0.12, -96, 58, 0, W), (r - 0.02, -98, 72, 0, H), (r, -66, -24, -46, S), (hold, -60, -20, -42, H)],
        "leg_r": [(0.12, 18, 0, -8, W), (r, 30, 0, -8, S), (hold, 26, 0, -8, H)],
        "leg_l": [(0.12, -18, 0, 8, W), (r, -10, 0, 8, S), (hold, -10, 0, 8, H)],
    }


def np_shield(release, dur):
    """The shield set into the ground in front, the body braced behind it."""
    r = release / dur
    hold = 0.9
    return {
        "torso": [(r * 0.6, 4, 0, 0, W), (r, 18, 0, 0, S), (hold, 16, 0, 0, H)],
        "head": [(r * 0.6, 8, 0, 0, W), (r, -16, 0, 0, S), (hold, -14, 0, 0, H)],
        "arm_l": [(r * 0.6, -150, -10, 10, W), (r, -84, -6, 4, S), (hold, -82, -6, 4, H)],
        "arm_r": [(r * 0.6, -60, 20, 0, W), (r, -76, 34, 8, S), (hold, -74, 32, 8, H)],
        "leg_r": [(r * 0.6, 6, 0, -6, W), (r, 28, 0, -12, S), (hold, 26, 0, -12, H)],
        "leg_l": [(r * 0.6, -6, 0, 6, W), (r, -34, 0, 12, S), (hold, -32, 0, 12, H)],
    }


def np_lunge(release, dur):
    """Gathered almost to the ground, then one strike through the foe."""
    r = release / dur
    hold = r + 0.35 * (1 - r)
    return {
        "torso": [(r * 0.7, 40, -16, 0, W), (r - 0.04, 44, -20, 0, H), (r, 34, 26, 0, S), (hold, 30, 22, 0, H)],
        "head": [(r * 0.7, -34, 12, 0, W), (r - 0.04, -36, 16, 0, H), (r, -30, -18, 0, S), (hold, -26, -16, 0, H)],
        "arm_r": [(r * 0.7, 50, 0, -26, W), (r - 0.04, 56, 0, -30, H), (r, -90, 10, 0, S), (hold, -86, 8, 0, H)],
        "arm_l": [(r * 0.7, 50, 0, 26, W), (r - 0.04, 56, 0, 30, H), (r, 26, 0, 34, S), (hold, 22, 0, 30, H)],
        "leg_r": [(r * 0.7, -40, 0, 0, W), (r, 34, 0, 0, S), (hold, 30, 0, 0, H)],
        "leg_l": [(r * 0.7, -30, 0, 0, W), (r, -56, 0, 0, S), (hold, -50, 0, 0, H)],
    }


def np_dive(release, dur):
    """Spread like a bird of prey at the top of the leap, then stooping onto the foe."""
    r = release / dur
    hold = r + 0.3 * (1 - r)
    up = r * 0.45
    return {
        "torso": [(up * 0.6, 30, 0, 0, W), (up, -16, 0, 0, S), (r - 0.04, -10, 0, 0, H), (r, 62, 0, 0, S),
                  (hold, 54, 0, 0, H)],
        "head": [(up * 0.6, -20, 0, 0, W), (up, -20, 0, 0, S), (r - 0.04, -14, 0, 0, H), (r, -50, 0, 0, S),
                 (hold, -44, 0, 0, H)],
        "arm_r": [(up * 0.6, 50, 0, -14, W), (up, -40, 0, -96, S), (r - 0.04, -30, 0, -100, H), (r, -150, 0, -10, S),
                  (hold, -146, 0, -10, H)],
        "arm_l": [(up * 0.6, 50, 0, 14, W), (up, -40, 0, 96, S), (r - 0.04, -30, 0, 100, H), (r, -150, 0, 10, S),
                  (hold, -146, 0, 10, H)],
        "leg_r": [(up * 0.6, -26, 0, -4, W), (up, -60, 0, -6, S), (r, 10, 0, -4, S), (hold, 8, 0, -4, H)],
        "leg_l": [(up * 0.6, -26, 0, 4, W), (up, 20, 0, 6, S), (r, 14, 0, 4, S), (hold, 12, 0, 4, H)],
    }


def np_roar(release, dur):
    r = release / dur
    m = roar(None)
    return warp(m, r)


NP = {
    "arthur": (np_cleave, 58),            # Excalibur
    "artoria_alter": (np_cleave, 64),     # Excalibur Morgan
    "lancelot_saber": (np_cleave, 52),    # Arondight Overload
    "lord_logres": (np_cleave, 46),
    "siegfried": (np_cleave, 25),         # Balmung
    "gilgamesh": (np_cast, 35),           # Enuma Elish, Ea turned on the foe
    "enkidu": (np_cast, 28),              # Enuma Elish, the chains of the earth
    "prelati": (np_cast, 30),
    "touko_aozaki": (np_cast, 24),
    "ciel": (np_cast, 52),                # the Seventh Scripture driven home
    "alcides": (np_bow, 50),
    "mash": (np_shield, 25),              # Lord Camelot
    "assassin_alamut": (np_dive, 58),     # Eagle's Nest
    "hassan_true": (np_lunge, 28),        # Zabaniya
    "kirei_assassin": (np_lunge, 20),
    "arcueid": (np_raise, 30),            # the crimson moon
    "gilles": (np_raise, 22),
    "nero": (np_raise, 24),               # Aestus Domus Aurea rising around her
    "sakura_alter": (np_raise, 30),
    "shinji": (np_raise, 22),
    "zelretch": (np_raise, 40),
    "araya_souren": (np_spread, 35),
    "oberon": (np_spread, 30),
    "humbaba": (np_roar, 40),
}


# ============================================================================================ building
def warp(move, r):
    """Moves the decisive frame of a skill motion from t = 0.45 to t = r, stretching the frames around it."""
    def f(t):
        if t >= 1.0:
            return 1.0
        return t * r / 0.45 if t <= 0.45 else r + (t - 0.45) * (1 - r) / 0.55
    return {b: [(round(f(fr[0]), 4),) + tuple(fr[1:]) for fr in frames] for b, frames in move.items()}


def track(frames, length):
    keyed = OrderedDict()
    frames = list(frames)
    if frames[0][0] > 0:
        frames.insert(0, (0, 0, 0, 0))
    if frames[-1][0] < 1.0:
        frames.append((1.0, 0, 0, 0, B))
    for fr in frames:
        t, x, y, z = fr[:4]
        stamp = f"{round(t * length, 3):g}"
        key = stamp if "." in stamp else stamp + ".0"
        if key in keyed:
            continue
        frame = OrderedDict(vector=[round(x, 2), round(y, 2), round(z, 2)])
        if len(fr) > 4:
            frame["easing"] = fr[4]
        keyed[key] = frame
    return keyed


def build(move, ticks, has_hips=True):
    length = round(ticks / 20, 3)
    bones = OrderedDict()
    plain = {b: [fr[:4] for fr in frames] for b, frames in move.items()}
    drop = hip_drop(plain) if has_hips else []
    if drop:
        bones["hips"] = OrderedDict(position=track(drop, length))
    for bone in BONES:
        if move.get(bone):
            bones[bone] = OrderedDict(rotation=track(move[bone], length))
    anim = OrderedDict()
    anim["animation_length"] = length
    anim["bones"] = bones
    return anim


def bones_of(sid):
    path = os.path.join(GEO, sid + ".geo.json")
    if not os.path.exists(path):
        return set()
    with open(path, encoding="utf-8") as fh:
        d = json.load(fh)
    return {b["name"] for g in d["minecraft:geometry"] for b in g.get("bones", [])}


def read_actions():
    """(sid, key) -> (variable, ticks, flags, vfx kinds, calls, first effect tick) for each skill and NP."""
    out = {}
    for path in glob.glob(os.path.join(JAVA, "**", "*Entity.java"), recursive=True):
        if path.replace("\\", "/").endswith(SKIP_CLASSES):
            continue
        with open(path, encoding="utf-8") as fh:
            src = fh.read()
        sid = snake(os.path.basename(path)[:-len("Entity.java")])
        sid = ALIAS.get(sid, sid)
        for m in re.finditer(r'private final ServantAction (\w+) = act\("(skill\d|np)",\s*(\d+)\)([^\n]*)', src):
            var, key, ticks, rest = m.groups()
            body = src[m.end():m.end() + 3000]
            nxt = body.find("private final ServantAction")
            if nxt > 0:
                body = body[:nxt]
            ref = re.search(r"onTick\(this::(\w+)\)", rest)
            if ref:
                b = src.find("void " + ref.group(1) + "(")
                if b >= 0:
                    body = src[b:b + 3000]
            vfx = set(re.findall(r"VfxKind\.(\w+)", body))
            calls = set(re.findall(r"\b(\w+)\(", body))
            flags = {f for f in ("rooted", "cinematic", "clash") if "." + f + "(" in rest}
            effect = sorted({int(n) for n in re.findall(r"\b(?:t|tick)\s*==\s*(\d+)", body)} - {0})
            out[(sid, key)] = (var, int(ticks), flags, vfx, calls, effect)
    return out


def shared_hashes(anims):
    count = Counter()
    for a in anims.values():
        for k in SKILLS + ("np",):
            if k in a:
                count[(k, digest(a[k]))] += 1
    return {kh for kh, n in count.items() if n >= 5}


def digest(anim):
    return hashlib.md5(json.dumps(anim, sort_keys=True).encode()).hexdigest()


def main():
    table_only = "--table" in sys.argv
    files = {os.path.basename(p).replace(".animation.json", ""): p
             for p in glob.glob(os.path.join(ANIMS, "*.animation.json"))}
    raw = {}
    data = {}
    for sid, p in files.items():
        with open(p, "rb") as fh:
            raw[sid] = fh.read().decode("utf-8")
        data[sid] = json.loads(raw[sid], object_pairs_hook=OrderedDict)
    anims = {sid: d["animations"] for sid, d in data.items()}
    shared = shared_hashes(anims)
    done = set()
    if os.path.exists(MANIFEST):
        with open(MANIFEST, encoding="utf-8") as fh:
            done = {tuple(x) for x in json.load(fh)}
    actions = read_actions()
    targets = []
    for (sid, key), info in sorted(actions.items()):
        if sid not in anims or key not in anims[sid] or sid not in STYLE:
            continue
        if (key, digest(anims[sid][key])) in shared or (sid, key) in done:
            targets.append((sid, key, info))
    changed = set()
    kinds = Counter()
    for sid, key, (var, ticks, flags, vfx, calls, effect) in targets:
        bones = bones_of(sid)
        if not {"arm_r", "arm_l", "torso"} <= bones:
            continue
        style = "shield" if sid == "mash" else STYLE[sid]
        if key == "np":
            if sid not in NP:
                continue
            fn, release = NP[sid]
            move = fn(release, ticks)
            kind = fn.__name__
        else:
            kind = OVERRIDES.get((sid, key)) or classify(sid, var, vfx, calls, flags)
            move = MOTIONS[kind](style)
            # the decisive frame lands on the tick the skill first takes effect
            hit = next((n for n in effect if n <= ticks * 0.7), None)
            r = 0.45 if hit is None else min(max(hit / ticks, 0.22), 0.7)
            move = warp(move, r)
        kinds[kind] += 1
        if table_only:
            print(f"{sid:18} {key:6} {var:24} {ticks:4} {style:9} -> {kind}")
            continue
        anims[sid][key] = build(move, ticks, has_hips="hips" in bones)
        changed.add(sid)
        done.add((sid, key))
    if table_only:
        print(dict(kinds))
        return
    for sid in sorted(changed):
        with open(files[sid], "wb") as fh:
            fh.write(dump_like(raw[sid], data[sid]).encode("utf-8"))
    os.makedirs(os.path.dirname(MANIFEST), exist_ok=True)
    with open(MANIFEST, "w", encoding="utf-8", newline="\n") as fh:
        fh.write("[\n" + ",\n".join(json.dumps(list(pair)) for pair in sorted(done)) + "\n]\n")
    print(f"{sum(kinds.values())} motions written for {len(changed)} Servants: {dict(kinds)}")


if __name__ == "__main__":
    main()
